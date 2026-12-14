// Edge Function "rotas" — melhor rota (ordem de entregas) de uma carga da Expedição.
// POST JSON com o login do usuário:
//   {acao:'status'}                         -> {ok, configurado}
//   {acao:'otimizar', carga, fim:'cd'|'livre'} -> ordem sugerida, km/tempo atual x sugerido, traçado
// Usa Google Geocoding (com cache em staging.exp_geocode) e Google Routes API (optimizeWaypointOrder).
// Chave: secret GOOGLE_MAPS_API_KEY (nunca vai para o navegador).
import { createClient } from 'npm:@supabase/supabase-js@2.45.4';

const SB_URL = Deno.env.get('SUPABASE_URL')!;
const SRK = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
const ANON = Deno.env.get('SUPABASE_ANON_KEY')!;
const GKEY = (Deno.env.get('GOOGLE_MAPS_API_KEY') ?? '').trim();
const MAX_PARADAS = 25;

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
};
const json = (b: unknown, s = 200) => new Response(JSON.stringify(b), { status: s, headers: { ...CORS, 'Content-Type': 'application/json' } });
const sdb = createClient(SB_URL, SRK, { auth: { persistSession: false } }).schema('staging');

const norm = (s: unknown) => String(s ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').toUpperCase().replace(/\s+/g, ' ').trim();
const soDig = (s: unknown) => String(s ?? '').replace(/\D/g, '');
type End = { endereco?: string; bairro?: string; cidade?: string; uf?: string; cep?: string };
type Geo = { lat: number; lng: number; precisao: string };
const chaveDe = (p: End) => norm([p.endereco, p.bairro, p.cidade, p.uf, soDig(p.cep)].join('|'));
const txt = (p: End) => [p.endereco, p.bairro, p.cidade, p.uf, p.cep].filter(Boolean).join(', ');

class GErr extends Error { constructor(public motivo: string, public det?: unknown) { super(motivo); } }

async function google(p: End): Promise<Geo | null> {
  const tenta = async (address: string, comp: string) => {
    const u = new URL('https://maps.googleapis.com/maps/api/geocode/json');
    u.searchParams.set('address', address); u.searchParams.set('components', comp);
    u.searchParams.set('region', 'br'); u.searchParams.set('language', 'pt-BR'); u.searchParams.set('key', GKEY);
    const j = await (await fetch(u)).json();
    if (j.status === 'REQUEST_DENIED' || j.status === 'OVER_QUERY_LIMIT' || j.status === 'OVER_DAILY_LIMIT') throw new GErr('google_geocoding', j.error_message || j.status);
    const r = j.results?.[0];
    if (!r) return null;
    const lt = r.geometry?.location_type;
    const precisao = r.partial_match ? 'aproximado' : (lt === 'ROOFTOP' || lt === 'RANGE_INTERPOLATED') ? 'endereco' : 'aproximado';
    return { lat: r.geometry.location.lat, lng: r.geometry.location.lng, precisao };
  };
  const cep = soDig(p.cep);
  let g = p.endereco ? await tenta([p.endereco, p.bairro, p.cidade, p.uf].filter(Boolean).join(', '), 'country:BR') : null;
  if (!g && cep.length === 8) { g = await tenta(`${cep.slice(0, 5)}-${cep.slice(5)}`, 'country:BR'); if (g) g.precisao = 'cep'; }
  return g;
}
async function geocode(p: End): Promise<Geo | null> {
  const chave = chaveDe(p);
  const { data: c } = await sdb.from('exp_geocode').select('lat,lng,precisao').eq('chave', chave).maybeSingle();
  if (c) return { lat: +c.lat, lng: +c.lng, precisao: c.precisao };
  const g = await google(p);
  if (g) await sdb.from('exp_geocode').upsert({ chave, endereco: txt(p), lat: g.lat, lng: g.lng, precisao: g.precisao, fonte: 'google' });
  return g;
}

const ll = (g: { lat: number; lng: number }) => ({ location: { latLng: { latitude: g.lat, longitude: g.lng } } });
async function rota(origem: Geo, destino: Geo, meio: Geo[], otimizar: boolean) {
  const r = await fetch('https://routes.googleapis.com/directions/v2:computeRoutes', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json', 'X-Goog-Api-Key': GKEY,
      'X-Goog-FieldMask': 'routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline,routes.optimizedIntermediateWaypointIndex',
    },
    body: JSON.stringify({
      origin: ll(origem), destination: ll(destino), intermediates: meio.map(ll),
      travelMode: 'DRIVE', routingPreference: 'TRAFFIC_UNAWARE', optimizeWaypointOrder: otimizar && meio.length > 1,
      languageCode: 'pt-BR', units: 'METRIC',
    }),
  });
  const j = await r.json();
  if (!r.ok) throw new GErr('google_routes', j?.error?.message || r.status);
  const x = j.routes?.[0];
  if (!x) throw new GErr('sem_rota');
  return {
    km: Math.round((x.distanceMeters || 0) / 100) / 10,
    min: Math.round(parseInt(String(x.duration || '0')) / 60),
    polyline: x.polyline?.encodedPolyline || '',
    ordem: (x.optimizedIntermediateWaypointIndex as number[] | undefined) ?? meio.map((_, i) => i),
  };
}
const dist = (a: Geo, b: Geo) => Math.hypot(a.lat - b.lat, (a.lng - b.lng) * Math.cos(a.lat * Math.PI / 180));

async function otimizar(db: any, cargaId: string, fim: string) {
  const { data: c, error } = await db.rpc('fn_exp_carga', { p_id: cargaId });
  if (error) throw error;
  if (!c) return { ok: false, motivo: 'Carga não encontrada ou sem acesso.' };
  const ps = (c.pedidos || []) as any[];
  if (ps.length < 2) return { ok: false, motivo: 'A carga precisa de pelo menos 2 pedidos.' };
  const rem = c.remetente || {};
  const { data: cfg } = await sdb.from('pick_config').select('valor').eq('chave', 'remetente').maybeSingle();
  const v = (cfg?.valor || {}) as any;
  const origem: Geo | null = v.lat && v.lng ? { lat: +v.lat, lng: +v.lng, precisao: 'manual' } : await geocode(rem);
  if (!origem) return { ok: false, motivo: 'Não localizei o endereço do CD (remetente).' };

  // agrupa pedidos no mesmo endereço em uma única parada (na ordem atual da carga)
  const paradas: { chave: string; geo: Geo; pedidos: any[] }[] = [];
  const falhas: any[] = [];
  for (const p of ps) {
    const k = chaveDe(p);
    const ex = paradas.find(x => x.chave === k);
    if (ex) { ex.pedidos.push(p); continue; }
    const g = await geocode(p);
    if (!g) { falhas.push({ lista_id: p.lista_id, nrodav: p.nrodav, cliente: p.cliente, endereco: txt(p) }); continue; }
    paradas.push({ chave: k, geo: g, pedidos: [p] });
  }
  if (falhas.length) return { ok: false, motivo: 'Endereço não localizado no mapa.', falhas };
  if (paradas.length > MAX_PARADAS + 1) return { ok: false, motivo: `O Google otimiza até ${MAX_PARADAS} paradas por rota. Divida a carga.` };

  // rota atual (na ordem em que está)
  const atualDest = fim === 'cd' ? origem : paradas[paradas.length - 1].geo;
  const atualMeio = fim === 'cd' ? paradas.map(x => x.geo) : paradas.slice(0, -1).map(x => x.geo);
  const atual = await rota(origem, atualDest, atualMeio, false);

  // rota otimizada
  let ordemParadas: number[];
  let melhor;
  if (fim === 'cd') {
    melhor = await rota(origem, origem, paradas.map(x => x.geo), true);
    ordemParadas = melhor.ordem;
  } else {
    // termina na parada mais distante do CD; as demais são reordenadas pelo Google
    let u = 0; paradas.forEach((x, i) => { if (dist(origem, x.geo) > dist(origem, paradas[u].geo)) u = i; });
    const resto = paradas.map((_, i) => i).filter(i => i !== u);
    melhor = await rota(origem, paradas[u].geo, resto.map(i => paradas[i].geo), true);
    ordemParadas = [...melhor.ordem.map(i => resto[i]), u];
  }
  const seq = ordemParadas.map(i => paradas[i]);
  return {
    ok: true, fim,
    origem: { lat: origem.lat, lng: origem.lng },
    atual: { km: atual.km, min: atual.min },
    sugerida: { km: melhor.km, min: melhor.min, polyline: melhor.polyline },
    listas: seq.flatMap(x => x.pedidos.map((p: any) => p.lista_id)),
    paradas: seq.map(x => ({ lat: x.geo.lat, lng: x.geo.lng, precisao: x.geo.precisao, listas: x.pedidos.map((p: any) => p.lista_id) })),
  };
}

Deno.serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: CORS });
  if (req.method !== 'POST') return json({ ok: true, servico: 'rotas' });
  let b: any = {}; try { b = await req.json(); } catch { b = {}; }
  try {
    const auth = req.headers.get('Authorization') || '';
    const uc = createClient(SB_URL, ANON, { global: { headers: { Authorization: auth } }, auth: { persistSession: false } });
    const { data: u } = await uc.auth.getUser();
    if (!u?.user) return json({ ok: false, motivo: 'nao_autenticado' }, 401);
    const db = uc.schema('staging');
    const { data: ok } = await db.rpc('fn_exp_acesso');
    if (!ok) return json({ ok: false, motivo: 'sem_permissao' }, 403);
    if (b.acao === 'status') return json({ ok: true, configurado: !!GKEY });
    if (!GKEY) return json({ ok: false, motivo: 'nao_configurado' });
    if (b.acao === 'otimizar') return json(await otimizar(db, String(b.carga || ''), b.fim === 'livre' ? 'livre' : 'cd'));
    return json({ ok: false, motivo: 'acao_invalida' }, 400);
  } catch (e) {
    if (e instanceof GErr) return json({ ok: false, motivo: e.motivo, detalhe: e.det });
    console.error(e);
    return json({ ok: false, motivo: 'erro', detalhe: String((e as Error)?.message || e) }, 500);
  }
});
