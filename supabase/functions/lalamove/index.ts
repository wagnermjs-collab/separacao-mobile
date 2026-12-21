// Edge Function "lalamove" — integração da Expedição com a API v3 do Lalamove (mercado BR).
// Ações (POST JSON {acao, ...}) chamadas pelo app com o login do usuário:
//   status | cidades | cotar | criar | consultar | cancelar | webhook_config
// Endereços: Google Geocoding (GOOGLE_MAPS_API_KEY), cache em staging.exp_geocode (o mesmo da "Melhor rota").
// Webhook do Lalamove: POST com {apiKey, eventType, data} (sem login) — confirma o status consultando a API.
// Chaves: secrets LALAMOVE_API_KEY / LALAMOVE_API_SECRET (pk_test/sk_test = sandbox, pk_prod/sk_prod = produção).
import { createClient } from 'npm:@supabase/supabase-js@2.45.4';

const SB_URL = Deno.env.get('SUPABASE_URL')!;
const SRK = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
const ANON = Deno.env.get('SUPABASE_ANON_KEY')!;
const KEY = (Deno.env.get('LALAMOVE_API_KEY') ?? '').trim();
const SEC = (Deno.env.get('LALAMOVE_API_SECRET') ?? '').trim();
const PROD = KEY.startsWith('pk_prod');
const BASE = PROD ? 'https://rest.lalamove.com' : 'https://rest.sandbox.lalamove.com';

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type, x-exp-diag',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
};
const json = (b: unknown, s = 200) => new Response(JSON.stringify(b), { status: s, headers: { ...CORS, 'Content-Type': 'application/json' } });
const srv = createClient(SB_URL, SRK, { auth: { persistSession: false } });
const sdb = srv.schema('staging');

/* ---------------- Lalamove HTTP (assinatura HMAC-SHA256) ---------------- */
const enc = new TextEncoder();
let hkey: CryptoKey | null = null;
async function hmacHex(msg: string) {
  hkey = hkey || await crypto.subtle.importKey('raw', enc.encode(SEC), { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const sig = await crypto.subtle.sign('HMAC', hkey, enc.encode(msg));
  return [...new Uint8Array(sig)].map(b => b.toString(16).padStart(2, '0')).join('');
}
class LLMError extends Error { constructor(public status: number, public body: unknown) { super('lalamove_' + status); } }
async function llm(method: string, path: string, body?: unknown) {
  if (!KEY || !SEC) throw new LLMError(0, { message: 'Chaves do Lalamove não configuradas nos secrets.' });
  const ts = Date.now().toString();
  const b = body === undefined ? '' : JSON.stringify(body);
  const sig = await hmacHex(`${ts}\r\n${method}\r\n${path}\r\n\r\n${b}`);
  const r = await fetch(BASE + path, {
    method,
    headers: { 'Authorization': `hmac ${KEY}:${ts}:${sig}`, 'Market': 'BR', 'Request-ID': crypto.randomUUID(), 'Content-Type': 'application/json', 'Accept': 'application/json' },
    body: b || undefined,
  });
  const t = await r.text();
  let j: any = null; try { j = t ? JSON.parse(t) : null; } catch { j = { raw: t }; }
  if (!r.ok) throw new LLMError(r.status, j);
  return j;
}

/* ---------------- Geocodificação (Google, com cache compartilhado com a "Melhor rota") ---------------- */
const GKEY = (Deno.env.get('GOOGLE_MAPS_API_KEY') ?? '').trim();
const norm = (s: unknown) => String(s ?? '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase().replace(/\s+/g, ' ').trim();
const soDig = (s: unknown) => String(s ?? '').replace(/\D/g, '');
async function google(address: string) {
  const u = new URL('https://maps.googleapis.com/maps/api/geocode/json');
  u.searchParams.set('address', address); u.searchParams.set('components', 'country:BR');
  u.searchParams.set('region', 'br'); u.searchParams.set('language', 'pt-BR'); u.searchParams.set('key', GKEY);
  const j = await (await fetch(u)).json();
  if (['REQUEST_DENIED', 'OVER_QUERY_LIMIT', 'OVER_DAILY_LIMIT'].includes(j.status)) throw new LLMError(-2, { message: 'Google recusou a busca de endereços: ' + (j.error_message || j.status) });
  const r = j.results?.[0]; if (!r) return null;
  const lt = r.geometry?.location_type;
  return { lat: r.geometry.location.lat, lng: r.geometry.location.lng, precisao: r.partial_match ? 'aproximado' : (lt === 'ROOFTOP' || lt === 'RANGE_INTERPOLATED') ? 'endereco' : 'aproximado' };
}
async function geocode(p: { endereco?: string; bairro?: string; cidade?: string; uf?: string; cep?: string }) {
  const chave = norm([p.endereco, p.bairro, p.cidade, p.uf, soDig(p.cep)].join('|'));
  const { data: c } = await sdb.from('exp_geocode').select('lat,lng,precisao').eq('chave', chave).maybeSingle();
  if (c) return { lat: +c.lat, lng: +c.lng, precisao: c.precisao };
  if (!GKEY) throw new LLMError(-2, { message: 'Falta a chave do Google Maps (GOOGLE_MAPS_API_KEY) para localizar os endereços.' });
  const cep = soDig(p.cep);
  let g = p.endereco ? await google([p.endereco, p.bairro, p.cidade, p.uf].filter(Boolean).join(', ')) : null;
  if (!g && cep.length === 8) { g = await google(`${cep.slice(0, 5)}-${cep.slice(5)}`); if (g) g.precisao = 'cep'; }
  if (!g) return null;
  await sdb.from('exp_geocode').upsert({ chave, endereco: [p.endereco, p.bairro, p.cidade, p.uf, p.cep].filter(Boolean).join(', '), lat: g.lat, lng: g.lng, precisao: g.precisao, fonte: 'google' });
  return g;
}

/* Veículo pelo peso da carga (capacidades do Lalamove em São Paulo) */
const SERVICOS = [
  { tipo: 'UV_FIORINO', nome: 'Fiorino', kg: 500 },
  { tipo: 'VAN', nome: 'Van', kg: 1000 },
  { tipo: 'TRUCK330', nome: 'Caminhão leve', kg: 1500 },
];
const servicoPorPeso = (kg: number) => (SERVICOS.find(s => kg <= s.kg) || SERVICOS[SERVICOS.length - 1]).tipo;

/* ---------------- Utilidades ---------------- */
function e164(t: unknown): string | null {
  let d = String(t ?? '').split(/[\/;]| - /)[0].replace(/\D/g, '');
  if (d.startsWith('55') && d.length >= 12) d = d.slice(2);
  if (d.length === 9) d = '11' + d;                      // sem DDD: assume 11 (Grande SP)
  return d.length === 11 && d[2] === '9' ? '+55' + d : null;   // Lalamove exige celular
}
const endTxt = (p: any) => [p.endereco, p.complemento, p.bairro, p.cidade && `${p.cidade}${p.uf ? ' - ' + p.uf : ''}`, p.cep].filter(Boolean).join(', ');
async function config() {
  const { data } = await sdb.from('exp_integracao').select('ativo,ambiente,config').eq('canal', 'lalamove').single();
  return data || { ativo: false, ambiente: 'sandbox', config: {} };
}
async function log(carga: string, tipo: string, detalhe: unknown, ator: string | null) {
  await sdb.from('exp_evento').insert({ carga_id: carga, tipo, detalhe, ator_id: ator });
}
const ATIVOS = ['ASSIGNING_DRIVER', 'ON_GOING', 'PICKED_UP'];

async function guardarPod(cargaId: string, listaId: string, url: string) {
  try {
    const r = await fetch(url); if (!r.ok) return null;
    const blob = new Uint8Array(await r.arrayBuffer());
    const path = `${cargaId}/${listaId}/lalamove-pod-${Date.now()}.jpg`;
    const { error } = await srv.storage.from('canhotos').upload(path, blob, { contentType: r.headers.get('content-type') || 'image/jpeg' });
    return error ? null : path;
  } catch { return null; }
}
async function aplicarStatus(cargaId: string, order: any, ator: string | null) {
  const { data: k } = await sdb.from('exp_carga').select('id,status,parceiro_status,parceiro_cotacao,parceiro_pedido').eq('id', cargaId).single();
  if (!k || !order) return;
  const st = order?.status as string, agora = new Date().toISOString();
  // motorista designado (nome, telefone, placa)
  let driver = k.parceiro_pedido?.driver || null;
  if (order.driverId && driver?.driverId !== order.driverId) {
    try { const d = await llm('GET', `/v3/orders/${encodeURIComponent(order.orderId)}/drivers/${encodeURIComponent(order.driverId)}`); driver = d?.data || null; } catch { /* sem motorista ainda */ }
  }
  const upd: Record<string, unknown> = { parceiro_status: st, parceiro_atualizado_em: agora, parceiro_pedido: { ...order, driver } };
  if (order?.shareLink) upd.parceiro_rastreio = order.shareLink;
  if (order?.priceBreakdown?.total) upd.custo_frete = +order.priceBreakdown.total;
  if (['ON_GOING', 'PICKED_UP', 'COMPLETED'].includes(st) && ['planejamento', 'carregando', 'carregada'].includes(k.status)) {
    upd.status = 'em_rota'; upd.saida_em = agora;
    await sdb.from('exp_carga_pedido').update({ status_entrega: 'em_rota', carregado_em: agora }).eq('carga_id', cargaId).is('carregado_em', null);
    await sdb.from('exp_carga_pedido').update({ status_entrega: 'em_rota' }).eq('carga_id', cargaId).eq('status_entrega', 'pendente');
  }
  await sdb.from('exp_carga').update(upd).eq('id', cargaId);
  if (st !== k.parceiro_status) await log(cargaId, 'lalamove_status', { de: k.parceiro_status, para: st, motorista: driver?.name ?? null }, ator);

  // baixa por parada (comprovante de entrega do motorista Lalamove)
  const porStop = new Map(((k.parceiro_cotacao?.stops || []) as any[]).filter(s => s.lista_id).map(s => [String(s.stopId), s.lista_id]));
  const { data: peds } = await sdb.from('exp_carga_pedido').select('lista_id,status_entrega').eq('carga_id', cargaId);
  const aberto = new Set((peds || []).filter((p: any) => ['pendente', 'em_rota'].includes(p.status_entrega)).map((p: any) => p.lista_id));
  for (const s of (order.stops || []) as any[]) {
    const lista = porStop.get(String(s.stopId)); if (!lista || !aberto.has(lista)) continue;
    const pod = s.POD || s.pod || {}, ps = String(pod.status || '').toUpperCase();
    if (!['DELIVERED', 'SIGNED', 'FAILED'].includes(ps)) continue;
    const ok = ps !== 'FAILED', em = pod.deliveredAt || agora;
    const foto = ok && pod.image ? await guardarPod(cargaId, lista, pod.image) : null;
    await sdb.from('exp_carga_pedido').update({
      status_entrega: ok ? 'entregue' : 'ocorrencia', entregue_em: em,
      recebedor: ok ? (pod.recipientName || 'Confirmado pelo motorista Lalamove') : null,
      ocorrencia_motivo: ok ? null : 'Lalamove: entrega não realizada', foto_path: foto,
    }).eq('carga_id', cargaId).eq('lista_id', lista);
    await sdb.from('exp_evento').insert({ carga_id: cargaId, lista_id: lista, tipo: ok ? 'baixa_entregue' : 'baixa_ocorrencia', detalhe: { por: 'lalamove', pod: ps } });
    aberto.delete(lista);
  }
  // corrida concluída: o que ainda estiver aberto fica entregue
  if (st === 'COMPLETED') {
    for (const lista of aberto) {
      await sdb.from('exp_carga_pedido').update({ status_entrega: 'entregue', entregue_em: agora, recebedor: 'Corrida concluída no Lalamove' }).eq('carga_id', cargaId).eq('lista_id', lista);
      await sdb.from('exp_evento').insert({ carga_id: cargaId, lista_id: lista, tipo: 'baixa_entregue', detalhe: { por: 'lalamove', pod: 'COMPLETED' } });
    }
    aberto.clear();
  }
  if (!aberto.size) {
    const { data: kk } = await sdb.from('exp_carga').select('status').eq('id', cargaId).single();
    if (kk?.status === 'em_rota') {
      await sdb.from('exp_carga').update({ status: 'finalizada', finalizada_em: agora, encerramento: 'lalamove' }).eq('id', cargaId);
      await log(cargaId, 'status', { de: 'em_rota', para: 'finalizada', por: 'lalamove' }, ator);
    }
  }
}

/* ---------------- Ações ---------------- */
async function carregarCarga(db: any, id: string) {
  const { data, error } = await db.rpc('fn_exp_carga', { p_id: id });
  if (error) throw error;
  if (!data) throw new LLMError(-1, { message: 'Carga não encontrada ou sem acesso.' });
  data.parceiro_status = data.parceiro_status ?? data.parceiro?.status ?? null;
  data.parceiro_cotacao = data.parceiro_cotacao ?? data.parceiro?.cotacao ?? null;
  return data;
}

async function cotar(db: any, cargaId: string, servico: string | undefined, ator: string | null) {
  const c = await carregarCarga(db, cargaId);
  if (c.modalidade !== 'lalamove') return { ok: false, motivo: 'A carga não está na modalidade Lalamove.' };
  if (['finalizada', 'cancelada'].includes(c.status)) return { ok: false, motivo: 'Carga encerrada.' };
  if (c.parceiro_ref && ATIVOS.includes(c.parceiro_status)) return { ok: false, motivo: 'Já existe uma corrida ativa para esta carga.' };
  const ps = (c.pedidos || []) as any[];
  if (!ps.length) return { ok: false, motivo: 'A carga não tem pedidos.' };
  const cfg = await config();
  const rem = c.remetente || {};
  const origem = rem.lat && rem.lng ? { lat: +rem.lat, lng: +rem.lng, precisao: 'manual' }
    : cfg.config?.origem_lat && cfg.config?.origem_lng ? { lat: +cfg.config.origem_lat, lng: +cfg.config.origem_lng, precisao: 'manual' }
    : await geocode({ endereco: rem.endereco, bairro: rem.bairro, cidade: rem.cidade, uf: rem.uf, cep: rem.cep });
  if (!origem) return { ok: false, motivo: 'Não consegui localizar o endereço de coleta (remetente). Informe a latitude/longitude da coleta na configuração.' };
  const pontos: any[] = [], falhas: any[] = [];
  for (const p of ps) {
    const g = await geocode(p);
    if (!g) falhas.push({ nrodav: p.nrodav, cliente: p.cliente, endereco: endTxt(p) });
    pontos.push({ p, g });
  }
  if (falhas.length) return { ok: false, motivo: 'Endereço não localizado no mapa.', falhas };
  const fmt = (n: number) => n.toFixed(6);
  const stops = [
    { coordinates: { lat: fmt(origem.lat), lng: fmt(origem.lng) }, address: [rem.nome, rem.endereco, rem.cidade, rem.uf, rem.cep].filter(Boolean).join(', ') },
    ...pontos.map(({ p, g }) => ({ coordinates: { lat: fmt(g.lat), lng: fmt(g.lng) }, address: endTxt(p) })),
  ];
  const pesoKg = Number(c.peso || 0);
  const tipo = servico || (pesoKg > 0 ? servicoPorPeso(pesoKg) : (cfg.config?.servico || 'UV_FIORINO'));
  const q = await llm('POST', '/v3/quotations', { data: { serviceType: tipo, specialRequests: [], language: 'pt_BR', stops, isRouteOptimized: false } });
  const d = q?.data || {};
  const cot = {
    quotationId: d.quotationId, expiresAt: d.expiresAt, serviceType: d.serviceType || tipo, ambiente: PROD ? 'producao' : 'sandbox', peso_kg: pesoKg || null,
    servico_nome: SERVICOS.find(x => x.tipo === (d.serviceType || tipo))?.nome || tipo,
    total: d.priceBreakdown?.total, moeda: d.priceBreakdown?.currency, preco: d.priceBreakdown, distancia: d.distance,
    stops: (d.stops || []).map((s: any, i: number) => ({ stopId: s.stopId, lista_id: i ? pontos[i - 1].p.lista_id : null, nrodav: i ? pontos[i - 1].p.nrodav : null, precisao: i ? pontos[i - 1].g.precisao : origem.precisao })),
    em: new Date().toISOString(),
  };
  await sdb.from('exp_carga').update({ parceiro_cotacao: cot, parceiro_atualizado_em: cot.em }).eq('id', cargaId);
  await log(cargaId, 'lalamove_cotacao', { total: cot.total, moeda: cot.moeda, servico: cot.serviceType, distancia: cot.distancia }, ator);
  return { ok: true, cotacao: cot };
}

async function criar(db: any, cargaId: string, ator: string | null) {
  const c = await carregarCarga(db, cargaId);
  const cot = c.parceiro_cotacao;
  if (!cot?.quotationId) return { ok: false, motivo: 'Faça a cotação antes.' };
  if (cot.expiresAt && Date.parse(cot.expiresAt) < Date.now() + 15000) return { ok: false, motivo: 'A cotação expirou (vale 5 minutos). Cote novamente.' };
  if (c.parceiro_ref && ATIVOS.includes(c.parceiro_status)) return { ok: false, motivo: 'Já existe uma corrida ativa para esta carga.' };
  const cfg = await config();
  const telColeta = e164(cfg.config?.telefone_coleta);
  if (!telColeta) return { ok: false, motivo: 'Configure um celular de coleta válido na integração Lalamove.' };
  const rem = c.remetente || {};
  const porLista = new Map((c.pedidos || []).map((p: any) => [p.lista_id, p]));
  const recipients = cot.stops.slice(1).map((s: any) => {
    const p: any = porLista.get(s.lista_id) || {};
    const tel = e164(p.telefone);
    const obs = [`DAV ${p.nrodav}`, p.nf ? `NF ${p.nf}` : null, `${p.volumes ?? 0} vol`, !tel && p.telefone ? `Tel. cliente: ${p.telefone}` : null, p.complemento].filter(Boolean).join(' · ');
    return { stopId: s.stopId, name: String(p.cliente || 'Cliente').slice(0, 80), phone: tel || telColeta, remarks: obs.slice(0, 1000) };
  });
  const body = { data: { quotationId: cot.quotationId, sender: { stopId: cot.stops[0].stopId, name: rem.nome || 'O Mundo das Embalagens', phone: telColeta }, recipients, isPODEnabled: true, metadata: { carga: c.codigo } } };
  const r = await llm('POST', '/v3/orders', body);
  const o = r?.data || {};
  await sdb.from('exp_carga').update({ parceiro_ref: o.orderId, parceiro_status: o.status, parceiro_rastreio: o.shareLink, custo_frete: o.priceBreakdown?.total ? +o.priceBreakdown.total : cot.total, parceiro_pedido: o, parceiro_atualizado_em: new Date().toISOString() }).eq('id', cargaId);
  await log(cargaId, 'lalamove_pedido', { orderId: o.orderId, status: o.status, total: o.priceBreakdown?.total }, ator);
  return { ok: true, pedido: o };
}

async function consultar(db: any, cargaId: string, ator: string | null) {
  const c = await carregarCarga(db, cargaId);
  if (!c.parceiro_ref) return { ok: false, motivo: 'Esta carga não tem corrida no Lalamove.' };
  const r = await llm('GET', `/v3/orders/${encodeURIComponent(c.parceiro_ref)}`);
  await aplicarStatus(cargaId, r?.data, ator);
  return { ok: true, pedido: r?.data };
}

async function cancelar(db: any, cargaId: string, ator: string | null) {
  const c = await carregarCarga(db, cargaId);
  if (!c.parceiro_ref) return { ok: false, motivo: 'Esta carga não tem corrida no Lalamove.' };
  await llm('DELETE', `/v3/orders/${encodeURIComponent(c.parceiro_ref)}`);
  await sdb.from('exp_carga').update({ parceiro_status: 'CANCELED', parceiro_atualizado_em: new Date().toISOString() }).eq('id', cargaId);
  await log(cargaId, 'lalamove_cancelado', { orderId: c.parceiro_ref }, ator);
  return { ok: true };
}

async function webhook(b: any) {
  if (b?.apiKey !== KEY) return json({ ok: true });                // ignora eventos de outra conta
  const orderId = b?.data?.order?.orderId || b?.data?.orderId;
  if (!orderId) return json({ ok: true });
  const { data: k } = await sdb.from('exp_carga').select('id').eq('parceiro_ref', orderId).maybeSingle();
  if (!k) return json({ ok: true });
  try { const r = await llm('GET', `/v3/orders/${encodeURIComponent(orderId)}`); await aplicarStatus(k.id, r?.data, null); }
  catch (e) { console.error('webhook', e); }
  return json({ ok: true });
}

/* ---------------- Entrada ---------------- */
Deno.serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: CORS });
  if (req.method !== 'POST') return json({ ok: true, servico: 'lalamove' });
  let b: any = {}; try { b = await req.json(); } catch { b = {}; }
  if (b && b.apiKey && b.eventType) return webhook(b);
  // teste de alcance do Lalamove ao cadastrar o webhook (sem login): só responde 200
  if (!req.headers.get('Authorization') && !req.headers.get('x-exp-diag')) return json({ ok: true });

  // Autenticação: usuário logado da Expedição, ou token interno de diagnóstico
  let db: any = null, ator: string | null = null;
  const diag = req.headers.get('x-exp-diag');
  if (diag) {
    const { data } = await sdb.from('exp_diag').select('token').eq('id', 1).single();
    if (!data || data.token !== diag) return json({ ok: false, motivo: 'nao_autorizado' }, 401);
    db = sdb;
  } else {
    const auth = req.headers.get('Authorization') || '';
    const uc = createClient(SB_URL, ANON, { global: { headers: { Authorization: auth } }, auth: { persistSession: false } });
    const { data: u } = await uc.auth.getUser();
    if (!u?.user) return json({ ok: false, motivo: 'nao_autenticado' }, 401);
    db = uc.schema('staging');
    const { data: ok } = await db.rpc('fn_exp_acesso');
    if (!ok) return json({ ok: false, motivo: 'sem_permissao' }, 403);
    ator = u.user.id;
  }

  try {
    switch (b.acao) {
      case 'status': return json({ ok: true, chaves: !!(KEY && SEC), ambiente: PROD ? 'producao' : 'sandbox', prefixo: KEY.slice(0, 8), google: !!GKEY, servicos: SERVICOS });
      case 'cidades': { const r = await llm('GET', '/v3/cities'); return json({ ok: true, cidades: r?.data }); }
      case 'cotar': return json(await cotar(db, b.carga_id, b.servico, ator));
      case 'criar': return json(await criar(db, b.carga_id, ator));
      case 'consultar': return json(await consultar(db, b.carga_id, ator));
      case 'cancelar': return json(await cancelar(db, b.carga_id, ator));
      case 'webhook_config': {
        if (!diag) { const { data: g } = await db.rpc('fn_exp_gestor'); if (!g) return json({ ok: false, motivo: 'Somente gestores podem ligar as atualizações automáticas.' }, 403); }
        const r = await llm('PATCH', '/v3/webhook', { data: { url: `${SB_URL}/functions/v1/lalamove` } });
        return json({ ok: true, r });
      }
      default: return json({ ok: false, motivo: 'acao_invalida' }, 400);
    }
  } catch (e) {
    if (e instanceof LLMError) {
      const m = (e.body as any)?.errors?.map?.((x: any) => [x.id, x.message, x.detail].filter(Boolean).join(': ')).join(' | ') || (e.body as any)?.message || JSON.stringify(e.body);
      return json({ ok: false, motivo: (e.status < 0 ? '' : 'Lalamove: ') + m, http: e.status, detalhe: e.body });
    }
    console.error(e);
    return json({ ok: false, motivo: String((e as Error)?.message || e) }, 500);
  }
});
