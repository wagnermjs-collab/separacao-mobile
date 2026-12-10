/* Leitor do PDF de Rascunho (impressão "insidesales/orders/drafts/.../print" da loja virtual).
 * Entrada: linhas de texto com posição, já em ordem de leitura (todas as páginas).
 *   rows = [{ page, y, its: [{ x, s }] }]   (its ordenados por x)
 * Saída: { num, data, cliente, email, telefone, endereco, envio, itens:[...], subtotal, qtdDeclarada, frete, total, avisos:[] }
 * "Referência" = código interno do produto (ERP). "Código" = código da loja virtual.
 */
(function (root) {
  const num = s => { if (s == null) return null; const v = String(s).replace(/[^\d,.-]/g, '').replace(/\.(?=\d{3}(\D|$))/g, '').replace(',', '.'); const n = parseFloat(v); return isNaN(n) ? null : n; };
  const txt = r => r.its.map(i => i.s).join(' ').replace(/\s+/g, ' ').trim();
  const RUIDO = [/^https?:\/\//i, /^O Mundo das Embalagens$/i, /^\d{2}\/\d{2}\/\d{4},? \d{2}:\d{2}$/, /^\d+\/\d+$/];
  const ruido = s => RUIDO.some(re => re.test(s.trim()));

  function parse(rows) {
    const out = { num: null, data: null, cliente: '', email: '', telefone: '', endereco: '', envio: '', itens: [], subtotal: null, qtdDeclarada: null, frete: null, total: null, avisos: [] };
    const linhas = rows.map(r => ({ ...r, t: txt(r) })).filter(r => r.t);

    // Cabeçalho
    for (const r of linhas) {
      const m = r.t.match(/Rascunho\s*#\s*(\d+)/i); if (m && !out.num) out.num = m[1];
    }
    const iNum = linhas.findIndex(r => /Rascunho\s*#/i.test(r.t));
    if (iNum >= 0) { const d = linhas.slice(iNum + 1, iNum + 3).find(r => /^\d{2}\/\d{2}\/\d{4}/.test(r.t)); if (d) out.data = d.t; }

    // Colunas: "Dados do cliente" (esquerda) e "Endereço de entrega" (direita)
    const iDados = linhas.findIndex(r => /Dados do cliente/i.test(r.t));
    const iProd = linhas.findIndex(r => /\bProduto\b/i.test(r.t) && /\bQtd/i.test(r.t));
    if (iDados >= 0) {
      const head = linhas[iDados];
      const xEnd = (head.its.find(i => /Endere/i.test(i.s)) || {}).x ?? 9999;
      const fim = iProd > iDados ? iProd : iDados + 8;
      const esq = [], dir = [];
      for (const r of linhas.slice(iDados + 1, fim)) {
        const e = r.its.filter(i => i.x < xEnd - 5).map(i => i.s).join(' ').trim();
        const d = r.its.filter(i => i.x >= xEnd - 5).map(i => i.s).join(' ').trim();
        if (e) esq.push(e); if (d) dir.push(d);
      }
      for (const l of esq) {
        if (/@/.test(l) && !out.email) out.email = l;
        else if (/^Telefone/i.test(l)) out.telefone = l.replace(/^Telefone:?\s*/i, '');
        else if (!out.cliente) out.cliente = l;
      }
      out.endereco = dir.join(' - ').replace(/\s+-\s+-\s+/g, ' - ');
    }

    // Itens
    const head = iProd >= 0 ? linhas[iProd] : null;
    const xQtd = head ? (head.its.find(i => /^Qtd/i.test(i.s)) || {}).x : null;
    const xTot = head ? (head.its.find(i => /^Total/i.test(i.s)) || {}).x : null;
    const xDireita = xQtd != null ? xQtd - 40 : 380;           // tudo à direita disto é qtd/total
    const iFim = linhas.findIndex((r, k) => k > iProd && /^Subtotal/i.test(r.t));
    const corpo = linhas.slice(iProd >= 0 ? iProd + 1 : 0, iFim >= 0 ? iFim : linhas.length)
      .filter(r => !ruido(r.t) && !(/\bProduto\b/i.test(r.t) && /\bQtd/i.test(r.t)));  // cabeçalho repetido em outra página

    let bloco = [];
    for (const r of corpo) {
      bloco.push(r);
      const m = r.t.match(/Refer[eê]ncia:?\s*([\d.]+)/i);
      if (!m) continue;
      const cod = m[1].replace(/\.0+$/, '').replace(/\D/g, '');
      const codLoja = (r.t.match(/C[oó]digo:?\s*(\d+)/i) || [])[1] || null;
      const ean = (r.t.match(/EAN:?\s*(\d+)/i) || [])[1] || null;
      const desc = [], direita = [];
      for (const b of bloco) {
        if (b === r) continue;
        for (const i of b.its) (i.x >= xDireita ? direita : desc).push(i.s);
      }
      const dtxt = direita.join(' ');
      const unit = num((dtxt.match(/\(R\$\s*([\d.,]+)\s*cada\)/i) || [])[1]);
      const semUnit = dtxt.replace(/\(R\$\s*[\d.,]+\s*cada\)/ig, ' ');
      const tot = num((semUnit.match(/R\$\s*([\d.,]+)/) || [])[1]);
      const qtdTok = semUnit.replace(/R\$\s*[\d.,]+/g, ' ').match(/(^|\s)(\d+(?:[.,]\d+)?)(?=\s|$)/);
      const qtd = qtdTok ? num(qtdTok[2]) : (unit && tot ? Math.round(tot / unit * 1000) / 1000 : null);
      out.itens.push({ seq: out.itens.length + 1, cod, codLoja, ean, descricao: desc.join(' ').replace(/\s+/g, ' ').trim(), qtd, unit, total: tot });
      bloco = [];
    }
    if (bloco.some(b => b.its.some(i => i.x < xDireita && i.s.trim())))
      out.avisos.push('Há texto de produto sem a linha "Código / Referência / EAN" no fim da lista — confira se algum item ficou de fora.');

    // Totais
    for (const r of linhas.slice(iFim >= 0 ? iFim : linhas.length)) {
      let m;
      if ((m = r.t.match(/^Subtotal\s*\((\d+)\)\s*R\$\s*([\d.,]+)/i))) { out.qtdDeclarada = +m[1]; out.subtotal = num(m[2]); }
      else if ((m = r.t.match(/^Valor do frete\s*R\$\s*([\d.,]+)/i))) out.frete = num(m[1]);
      else if ((m = r.t.match(/^Total do pedido\s*R\$\s*([\d.,]+)/i))) out.total = num(m[1]);
    }
    const iEnv = linhas.findIndex(r => /^Forma de envio/i.test(r.t));
    if (iEnv >= 0) { const e = linhas.slice(iEnv + 1).find(r => !ruido(r.t) && !/^(Subtotal|Valor do frete|Total do pedido)/i.test(r.t)); if (e) out.envio = e.t; }

    // Conferências: nada pode ficar de fora
    if (out.qtdDeclarada != null && out.qtdDeclarada !== out.itens.length)
      out.avisos.push(`O PDF diz ${out.qtdDeclarada} produto(s) e foram lidos ${out.itens.length}.`);
    const soma = Math.round(out.itens.reduce((s, i) => s + (i.total || 0), 0) * 100) / 100;
    if (out.subtotal != null && Math.abs(soma - out.subtotal) > 0.02)
      out.avisos.push(`A soma dos itens lidos (R$ ${soma.toFixed(2).replace('.', ',')}) não bate com o subtotal do PDF (R$ ${out.subtotal.toFixed(2).replace('.', ',')}).`);
    out.itens.forEach(i => {
      if (!i.cod) out.avisos.push(`Item ${i.seq}: sem Referência (código interno).`);
      if (!(i.qtd > 0)) out.avisos.push(`Item ${i.seq} (${i.descricao}): quantidade não encontrada.`);
      else if (i.unit != null && i.total != null && Math.abs(i.qtd * i.unit - i.total) > 0.05) out.avisos.push(`Item ${i.seq} (${i.descricao}): quantidade × preço não bate com o total da linha.`);
    });
    out.somaItens = soma;
    return out;
  }

  /** Extrai as linhas de um PDF com pdf.js (objeto pdfjsLib) e devolve parse(). */
  async function lerPDF(pdfjsLib, data) {
    const doc = await pdfjsLib.getDocument({ data, isEvalSupported: false }).promise;
    const rows = [];
    for (let p = 1; p <= doc.numPages; p++) {
      const tc = await (await doc.getPage(p)).getTextContent();
      const pg = [];
      for (const it of tc.items) {
        if (!it.str || !it.str.trim()) continue;
        const y = it.transform[5], x = it.transform[4];
        let r = pg.find(r => Math.abs(r.y - y) <= 2.5);
        if (!r) pg.push(r = { page: p, y, its: [] });
        r.its.push({ x, s: it.str });
      }
      pg.sort((a, b) => b.y - a.y).forEach(r => { r.its.sort((a, b) => a.x - b.x); rows.push(r); });
    }
    if (!rows.length) throw new Error('O PDF não tem texto (parece ser imagem/escaneado). Use a impressão original do pedido.');
    return parse(rows);
  }

  const api = { parse, lerPDF };
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  root.RascunhoPDF = api;
})(typeof window !== 'undefined' ? window : globalThis);
