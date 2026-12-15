// Edge Function "telegram" — avisos de entrega da Expedição por um bot do Telegram (API oficial e gratuita).
//  • Webhook do Telegram: /start <código> vincula o gestor; /sair desvincula.
//  • {acao:'status'|'ativar'} — chamado pela tela da Expedição (login de gestor).
//  • {acao:'processar'} — chamado pelo banco (pg_net, header x-exp-diag) para enviar a fila.
// Secret: TELEGRAM_BOT_TOKEN (gerado no @BotFather). Nunca vai para o navegador.
import { createClient } from 'npm:@supabase/supabase-js@2.45.4';

const SB_URL = Deno.env.get('SUPABASE_URL')!;
const SRK = Deno.env.get('SUPABASE_SERVICE_ROLE_KEY')!;
const ANON = Deno.env.get('SUPABASE_ANON_KEY')!;
const BOT = (Deno.env.get('TELEGRAM_BOT_TOKEN') ?? '').trim();
const TG = `https://api.telegram.org/bot${BOT}`;
const WEBHOOK = `${SB_URL}/functions/v1/telegram`;
const db = createClient(SB_URL, SRK, { auth: { persistSession: false } }).schema('staging');

const CORS = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type', 'Access-Control-Allow-Methods': 'POST, OPTIONS' };
const json = (b: unknown, s = 200) => new Response(JSON.stringify(b), { status: s, headers: { ...CORS, 'Content-Type': 'application/json' } });

async function segredo() { // segredo do webhook derivado do token (sem guardar nada a mais)
  const h = await crypto.subtle.digest('SHA-256', new TextEncoder().encode('exp-webhook:' + BOT));
  return [...new Uint8Array(h)].map(b => b.toString(16).padStart(2, '0')).join('').slice(0, 48);
}
async function tg(metodo: string, corpo: unknown) {
  const r = await fetch(`${TG}/${metodo}`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(corpo) });
  const j = await r.json().catch(() => ({}));
  if (!j.ok) throw new Error(j.description || `HTTP ${r.status}`);
  return j.result;
}
const h = (s: unknown) => String(s ?? '-').replace(/\s+/g, ' ').trim().replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;') || '-';
function texto(tpl: string, p: string[]) {
  const v = (i: number) => h(p?.[i]);
  return tpl === 'entrega_realizada'
    ? `✅ <b>Entrega realizada</b>\nPedido DAV ${v(0)} – ${v(1)}\nRecebido por ${v(2)} em ${v(3)}\nCarga ${v(4)} · Motorista ${v(5)}`
    : `⚠️ <b>Entrega não realizada</b>\nPedido DAV ${v(0)} – ${v(1)}\nMotivo: ${v(2)} em ${v(3)}\nCarga ${v(4)} · Motorista ${v(5)}`;
}

async function webhook(u: any) {
  const m = u?.message; if (!m?.chat?.id || typeof m.text !== 'string') return;
  const chat = m.chat.id, txt = m.text.trim();
  const nomeTg = [m.from?.first_name, m.from?.last_name].filter(Boolean).join(' ') || m.from?.username || '';
  if (m.chat.type !== 'private') return;
  if (/^\/start\b/.test(txt)) {
    const cod = txt.split(/\s+/)[1] || '';
    if (!/^[a-f0-9]{8,32}$/.test(cod)) {
      await tg('sendMessage', { chat_id: chat, text: 'Olá! Para receber os avisos de entrega, use o link gerado na Expedição (Integrações → Notificações).' });
      return;
    }
    const { data: d } = await db.from('exp_notif_dest').select('id,nome').eq('telegram_codigo', cod).maybeSingle();
    if (!d) { await tg('sendMessage', { chat_id: chat, text: 'Link inválido ou já usado. Peça um link novo na Expedição.' }); return; }
    await db.from('exp_notif_dest').update({ telegram_chat_id: chat, telegram_nome: nomeTg, telegram_vinculado_em: new Date().toISOString(),
      telegram_codigo: crypto.randomUUID().replace(/-/g, '').slice(0, 12) }).eq('id', d.id); // link vale uma vez só
    await tg('sendMessage', { chat_id: chat, parse_mode: 'HTML', text: `✅ Pronto, <b>${h(d.nome)}</b>! Você vai receber aqui os avisos de entrega da Expedição — O Mundo das Embalagens.\n\nPara parar de receber, envie /sair.` });
    return;
  }
  if (/^\/(sair|stop)\b/.test(txt)) {
    await db.from('exp_notif_dest').update({ telegram_chat_id: null, telegram_nome: null, telegram_vinculado_em: null }).eq('telegram_chat_id', chat);
    await tg('sendMessage', { chat_id: chat, text: 'Você não vai mais receber os avisos. Para voltar, use de novo o link da Expedição.' });
    return;
  }
  await tg('sendMessage', { chat_id: chat, text: 'Este bot só envia avisos de entrega da Expedição. Para parar de receber, envie /sair.' });
}

async function processar() {
  const { data: fila } = await db.from('exp_notif_fila').select('*').eq('canal', 'telegram')
    .in('status', ['pendente', 'sem_config']).lt('tentativas', 5)
    .gt('criado_em', new Date(Date.now() - 86400000).toISOString()).order('criado_em').limit(50);
  if (!fila?.length) return { ok: true, enviados: 0 };
  if (!BOT) {
    await db.from('exp_notif_fila').update({ status: 'sem_config', erro: 'Bot do Telegram ainda não configurado no Supabase' }).in('id', fila.map(f => f.id));
    return { ok: false, motivo: 'nao_configurado' };
  }
  let ok = 0, err = 0;
  for (const f of fila) {
    try {
      const r = await tg('sendMessage', { chat_id: f.chat_id, text: texto(f.template, f.params), parse_mode: 'HTML', disable_web_page_preview: true });
      await db.from('exp_notif_fila').update({ status: 'enviado', wa_id: String(r?.message_id ?? ''), enviado_em: new Date().toISOString(), erro: null, tentativas: f.tentativas + 1 }).eq('id', f.id);
      ok++;
    } catch (e) {
      const msg = String((e as Error).message);
      const t = /blocked|chat not found|deactivated/i.test(msg) ? 5 : f.tentativas + 1; // bloqueou o bot: não insiste
      await db.from('exp_notif_fila').update({ status: t >= 5 ? 'erro' : 'pendente', erro: msg.slice(0, 300), tentativas: t }).eq('id', f.id);
      err++;
    }
  }
  return { ok: true, enviados: ok, erros: err };
}

async function gestor(req: Request) {
  const uc = createClient(SB_URL, ANON, { global: { headers: { Authorization: req.headers.get('Authorization') || '' } }, auth: { persistSession: false } });
  const { data: u } = await uc.auth.getUser();
  if (!u?.user) return false;
  const { data } = await uc.schema('staging').rpc('fn_exp_gestor');
  return !!data;
}

Deno.serve(async (req) => {
  if (req.method === 'OPTIONS') return new Response('ok', { headers: CORS });
  if (req.method !== 'POST') return json({ ok: true, servico: 'telegram' });
  // 1) Telegram chamando o webhook
  const sec = req.headers.get('x-telegram-bot-api-secret-token');
  if (sec !== null) {
    if (!BOT || sec !== await segredo()) return json({ ok: false }, 401);
    try { await webhook(await req.json()); } catch (e) { console.error(e); }
    return json({ ok: true });
  }
  let b: any = {}; try { b = await req.json(); } catch { b = {}; }
  // 2) banco pedindo para enviar a fila
  const diag = req.headers.get('x-exp-diag');
  if (diag) {
    const { data } = await db.from('exp_diag').select('token').eq('token', diag).maybeSingle();
    if (!data) return json({ ok: false, motivo: 'nao_autorizado' }, 401);
    return json(await processar());
  }
  // 3) tela da Expedição (gestor)
  if (!(await gestor(req))) return json({ ok: false, motivo: 'sem_permissao' }, 403);
  if (!BOT) return json({ ok: true, configurado: false });
  try {
    if (b.acao === 'ativar') {
      await tg('setWebhook', { url: WEBHOOK, secret_token: await segredo(), allowed_updates: ['message'], drop_pending_updates: true });
      await tg('setMyCommands', { commands: [{ command: 'sair', description: 'Parar de receber os avisos' }] }).catch(() => {});
    }
    const me = await tg('getMe', {});
    const wh = await tg('getWebhookInfo', {});
    return json({ ok: true, configurado: true, usuario: me.username, nome: me.first_name, ativo: wh.url === WEBHOOK, erro_webhook: wh.last_error_message || null });
  } catch (e) {
    return json({ ok: false, configurado: true, motivo: 'telegram', detalhe: String((e as Error).message) });
  }
});
