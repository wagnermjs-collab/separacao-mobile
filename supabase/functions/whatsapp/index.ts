// Edge Function "whatsapp" — envia a fila staging.exp_notif_fila pela WhatsApp Cloud API (Meta).
// Chamada pelo banco (pg_net, header x-exp-diag) a cada baixa de entrega e a cada 5 min para reenvios.
// Secrets: WHATSAPP_TOKEN (token permanente do usuário do sistema), WHATSAPP_PHONE_ID (ID do número),
//          WHATSAPP_LANG (opcional, padrão pt_BR). Nada disso vai para o navegador.
// Alternativa: Evolution API (servidor próprio) — EVOLUTION_URL, EVOLUTION_APIKEY, EVOLUTION_INSTANCE.
//   Se os três existirem, a Evolution é usada no lugar da Meta (mensagem de texto montada aqui).
import { createClient } from 'npm:@supabase/supabase-js@2.45.4';

const SB_URL = Deno.env.get('SUPABASE_URL')!;
const SRK = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
const TOKEN = (Deno.env.get('WHATSAPP_TOKEN') ?? '').trim();
const PHONE_ID = (Deno.env.get('WHATSAPP_PHONE_ID') ?? '').trim();
const LANG = (Deno.env.get('WHATSAPP_LANG') ?? 'pt_BR').trim();
const GRAPH = 'https://graph.facebook.com/v23.0';
const EVO_URL = (Deno.env.get('EVOLUTION_URL') ?? '').trim().replace(/\/+$/, '');
const EVO_KEY = (Deno.env.get('EVOLUTION_APIKEY') ?? '').trim();
const EVO_INST = (Deno.env.get('EVOLUTION_INSTANCE') ?? '').trim();
const USA_EVO = !!(EVO_URL && EVO_KEY && EVO_INST);

// mesmo texto dos modelos aprovados na Meta
function texto(tpl: string, p: string[]) {
  const v = (i: number) => String(p?.[i] ?? '-').replace(/\s+/g, ' ').trim() || '-';
  return tpl === 'entrega_realizada'
    ? `*Entrega realizada* ✅\nPedido DAV ${v(0)} – ${v(1)}\nRecebido por ${v(2)} em ${v(3)}\nCarga ${v(4)} · Motorista ${v(5)}`
    : `*Entrega não realizada* ⚠️\nPedido DAV ${v(0)} – ${v(1)}\nMotivo: ${v(2)} em ${v(3)}\nCarga ${v(4)} · Motorista ${v(5)}`;
}
async function enviarEvo(f: any) {
  const r = await fetch(`${EVO_URL}/message/sendText/${encodeURIComponent(EVO_INST)}`, {
    method: 'POST',
    headers: { apikey: EVO_KEY, 'Content-Type': 'application/json' },
    body: JSON.stringify({ number: f.telefone, text: texto(f.template, f.params) }),
  });
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(String(j?.response?.message ?? j?.message ?? j?.error ?? `HTTP ${r.status}`).slice(0, 300));
  return j?.key?.id ?? null;
}
const db = createClient(SB_URL, SRK, { auth: { persistSession: false } }).schema('staging');
const json = (b: unknown, s = 200) => new Response(JSON.stringify(b), { status: s, headers: { 'Content-Type': 'application/json' } });

async function autorizado(req: Request) {
  const t = req.headers.get('x-exp-diag');
  if (!t) return false;
  const { data } = await db.from('exp_diag').select('token').eq('token', t).maybeSingle();
  return !!data;
}

async function enviar(f: any) {
  const r = await fetch(`${GRAPH}/${PHONE_ID}/messages`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${TOKEN}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({
      messaging_product: 'whatsapp', to: f.telefone, type: 'template',
      template: {
        name: f.template, language: { code: LANG },
        components: [{ type: 'body', parameters: (f.params || []).map((t: unknown) => ({ type: 'text', text: String(t ?? '-').replace(/\s+/g, ' ').slice(0, 300) || '-' })) }],
      },
    }),
  });
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(j?.error?.error_user_msg || j?.error?.message || `HTTP ${r.status}`);
  return j?.messages?.[0]?.id ?? null;
}

Deno.serve(async (req) => {
  if (req.method !== 'POST') return json({ ok: true, servico: 'whatsapp' });
  if (!(await autorizado(req))) return json({ ok: false, motivo: 'nao_autorizado' }, 401);
  const { data: fila } = await db.from('exp_notif_fila').select('*').eq('canal', 'whatsapp')
    .in('status', ['pendente', 'sem_config']).lt('tentativas', 5)
    .gt('criado_em', new Date(Date.now() - 86400000).toISOString())
    .order('criado_em').limit(50);
  if (!fila?.length) return json({ ok: true, enviados: 0 });
  if (!USA_EVO && (!TOKEN || !PHONE_ID)) {
    await db.from('exp_notif_fila').update({ status: 'sem_config', erro: 'WhatsApp ainda não configurado no Supabase' }).in('id', fila.map(f => f.id));
    return json({ ok: false, motivo: 'nao_configurado', pendentes: fila.length });
  }
  let ok = 0, err = 0;
  for (const f of fila) {
    try {
      const wa = USA_EVO ? await enviarEvo(f) : await enviar(f);
      if (USA_EVO) await new Promise(r => setTimeout(r, 1500)); // ritmo humano entre mensagens
      await db.from('exp_notif_fila').update({ status: 'enviado', wa_id: wa, enviado_em: new Date().toISOString(), erro: null, tentativas: f.tentativas + 1 }).eq('id', f.id);
      ok++;
    } catch (e) {
      const t = f.tentativas + 1;
      await db.from('exp_notif_fila').update({ status: t >= 5 ? 'erro' : 'pendente', erro: String((e as Error).message).slice(0, 300), tentativas: t }).eq('id', f.id);
      err++;
    }
  }
  return json({ ok: true, enviados: ok, erros: err });
});
