// PDFs no BOP (Google simulado): anexar, nomear, enviar, acrescentar depois na mesma pasta, renomear durante o envio. Servidor local na porta 8786.
const { chromium } = require('playwright');
let falhas = 0; const ok = (c, m) => { console.log((c ? 'OK   ' : 'FALHA ') + m); if (!c) falhas++; };
const fs = require('fs'), SAIDA = process.env.SAIDA || '/tmp';
// PDF A4 de verdade, com texto pequeno (6 a 9 pt), gerado pelo próprio navegador
async function fazPdf(br, name, n) {
  const g = await br.newPage(); const linha = 'Placa ABC1D23 · RENAVAM 01234567890 · chassi 9BWZZZ377VT004251 · 0O 1Il 5S 8B çãéí · R$ 1.234,56';
  await g.setContent(`<body style="font-family:Arial;margin:0">` + Array.from({ length: n }, (_, k) => `<div style="${k ? 'break-before:page' : ''}"><h2>Documento de teste, página ${k + 1} de ${n}</h2>` +
    [9, 8, 7, 6].map(pt => `<p style="font-size:${pt}pt">${pt} pt: ${linha}</p>`).join('') + `</div>`).join(''));
  const buffer = await g.pdf({ format: 'A4', margin: { top: '15mm', left: '15mm', right: '15mm', bottom: '15mm' } }); await g.close();
  return { name, mimeType: 'application/pdf', buffer };
}
(async () => {
  const b = await chromium.launch({ executablePath: process.env.CHROME || undefined });
  const ctx = await b.newContext({ viewport: { width: 390, height: 844 }, serviceWorkers: 'block' }); const civil = await fazPdf(b, 'Ocorrencia Civil.pdf', 5), doc = await fazPdf(b, 'doc.pdf', 1), crlvPdf = await fazPdf(b, 'CRLV.pdf', 2); const p = await ctx.newPage();
  const errs = []; p.on('pageerror', e => errs.push(e.message));
  await ctx.route('https://accounts.google.com/gsi/client', r => r.fulfill({ contentType: 'text/javascript', body: 'window.google={accounts:{oauth2:{initTokenClient:o=>({requestAccessToken:()=>setTimeout(()=>o.callback({access_token:"T",expires_in:3600}),10)})}}};' }));
  await ctx.route('https://servicos.dnit.gov.br/**', r => r.abort());
  const H = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Expose-Headers': 'Location, Range' }; let nid = 0, lento = 0;
  const nomes = {}, envios = [], pastas = [], renomeados = [];
  await ctx.route('https://www.googleapis.com/**', async r => { const u = r.request().url(), m = r.request().method(); const j = (s, h = {}) => r.fulfill({ status: 200, contentType: 'application/json', headers: { ...H, ...h }, body: s });
    if (u.includes('/upload/') && !u.includes('/sess/')) { const k = 'n' + (++nid); const meta = JSON.parse(r.request().postData() || '{}'); nomes[k] = { nome: meta.name, pai: (meta.parents || [])[0], tipo: (await r.request().allHeaders())['x-upload-content-type'] }; return j('', { Location: 'https://www.googleapis.com/upload/sess/' + k }); }
    if (u.includes('/upload/sess/')) { const k = u.split('/').pop(); if (lento && (nomes[k].nome || '').endsWith('.pdf')) await new Promise(s => setTimeout(s, lento)); envios.push(nomes[k]); if (nomes[k].tipo === 'text/markdown') resumo = r.request().postDataBuffer().toString('utf8'); return j(JSON.stringify({ id: 'f' + (++nid) })); }
    if (u.includes('/files?q=')) return j('{"files":[]}');
    if (u.includes('fields=trashed')) return j('{"trashed":false}');
    if (m === 'PATCH') { const body = JSON.parse(r.request().postData() || '{}'); if (body.name) renomeados.push(body.name); return j('{}'); }
    if (m === 'POST') { const meta = JSON.parse(r.request().postData()); const id = 'p' + (++nid); pastas.push(meta.name); return j(JSON.stringify({ id })); }
    return j('{}'); });
  let resumo = '';
  const itens = () => p.evaluate(() => new Promise(res => { const q = indexedDB.open('coleta-campo'); q.onsuccess = () => { const t = q.result.transaction('itens').objectStore('itens').getAll(); t.onsuccess = () => res(t.result.map(i => ({ ...i, blob: i.blob.size }))); }; }));
  const enviar = async (ms = 2500) => { await p.click('#tSync'); await p.waitForTimeout(ms); };
  await p.goto('http://localhost:8786/'); await p.waitForTimeout(1200);
  await p.click('#bNovaAc'); await p.waitForTimeout(600); ok(!(await p.isVisible('#bPdf')), 'Acidente não mostra o campo de PDF');
  await p.click('#bBack'); await p.click('#bNovaBop'); await p.waitForTimeout(600); ok(await p.isVisible('#bPdf'), 'BOP mostra o campo de PDF');
  const prontos = async () => { for (let k = 0; k < 120; k++) { if ((await itens()).every(i => i.cat !== 'pdf' || i.feito || i.falhou)) break; await p.waitForTimeout(500); } await p.waitForTimeout(800); };
  await p.setInputFiles('#fPdf', [civil, doc, { name: 'falso.pdf', mimeType: 'application/pdf', buffer: Buffer.from('nada') }, { name: 'quebrado.pdf', mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.4\nlixo') }]); await p.waitForTimeout(1500); await prontos();
  let its = await itens(); const docs = () => its.filter(i => i.cat === 'pdf'), pags = () => its.filter(i => i.cat === 'pdf-pag');
  ok(docs().length === 3 && docs().some(i => i.nome === 'PDF1_Ocorrencia-Civil.pdf'), 'anexa vários e recusa o que não é PDF: ' + docs().map(i => i.nome).join(', '));
  ok(docs().filter(i => i.falhou).length === 1, 'PDF defeituoso fica guardado e marcado como não convertido');
  ok(pags().length === 6 && pags().some(i => i.nome === 'PDF1_Ocorrencia-Civil_p05.jpg'), 'uma imagem por página: ' + pags().map(i => i.nome).join(', '));
  const img = await p.evaluate(async () => { const its = await new Promise(res => { const q = indexedDB.open('coleta-campo'); q.onsuccess = () => { const t = q.result.transaction('itens').objectStore('itens').getAll(); t.onsuccess = () => res(t.result); }; }); const i = its.find(i => i.nome === 'PDF1_Ocorrencia-Civil_p01.jpg'); const bm = await createImageBitmap(i.blob); const url = await new Promise(r => { const f = new FileReader(); f.onload = () => r(f.result); f.readAsDataURL(i.blob); }); return { w: bm.width, h: bm.height, kb: Math.round(i.blob.size / 1024), url }; });
  ok(img.w >= 1650 && img.w <= 1660 && img.h >= 2330, `página a ~200 dpi: ${img.w}x${img.h}, ${img.kb} KB`); fs.writeFileSync(SAIDA + '/pdf-pagina.jpg', Buffer.from(img.url.split(',')[1], 'base64'));
  await p.fill('.pdfl >> nth=1 >> input', 'DRV / moto'); await p.press('.pdfl >> nth=1 >> input', 'Tab'); await p.waitForTimeout(500); its = await itens();
  ok(its.some(i => i.nome === 'PDF2_DRV---moto.pdf') && its.some(i => i.nome === 'PDF2_DRV---moto_p01.jpg'), 'nome curto vale para o PDF e para as imagens');
  await p.evaluate(() => localStorage.setItem('jaEntrou', '1')); await enviar(4000); its = await itens();
  ok(envios.filter(e => e.tipo === 'application/pdf').length === 3 && envios.filter(e => e.tipo === 'image/jpeg').length === 6 && its.every(i => i.enviado), 'PDFs e imagens vão ao Drive');
  await p.setInputFiles('#fPdf', crlvPdf); await p.waitForTimeout(1500); await prontos(); its = await itens(); ok(pags().length === 8, 'acrescenta PDF depois do envio');
  lento = 800; await p.waitForTimeout(100); await p.click('#tSync').catch(() => {}); await p.waitForTimeout(300);
  await p.fill('.pdfl >> nth=3 >> input', 'CRLV novo'); await p.press('.pdfl >> nth=3 >> input', 'Tab'); await p.waitForTimeout(4000); lento = 0;
  await enviar(4000); its = await itens(); const meus = envios.filter(e => /^PDF|\.pdf$/.test(e.nome));
  ok(pastas.filter(x => x.startsWith('BOP')).length === 1 && new Set(meus.map(e => e.pai)).size === 1 && envios.filter(e => /CRLV/.test(e.nome)).length === 3, 'PDF novo vai para a mesma pasta, sem duplicar');
  ok(renomeados.includes('PDF4_CRLV-novo.pdf') && renomeados.includes('PDF4_CRLV-novo_p02.jpg') && its.every(i => i.enviado && !i.renomearDrive), 'renomear durante o envio é aplicado no Drive');
  await p.click('.pdfl >> nth=0 >> button'); await p.waitForTimeout(500); ok(await p.isVisible('#itBody a:has-text("Abrir")') && await p.locator('#itBody img').count() === 5, '"Ver" abre o PDF e mostra as páginas');
  await p.click('#itFecha'); await p.locator('#secPdf').screenshot({ path: SAIDA + '/pdf-lista.png' });
  ok(resumo.includes('## Documentos em PDF') && resumo.includes('PDF4_CRLV-novo_p02.jpg') && resumo.includes('0 foto(s), 4 PDF(s) e 0 áudio(s)'), 'resumo.md lista PDFs e imagens');
  // conversão interrompida (app fechado): retoma ao abrir
  await p.evaluate(() => new Promise(res => { const q = indexedDB.open('coleta-campo'); q.onsuccess = () => { const t = q.result.transaction('itens', 'readwrite'), st = t.objectStore('itens'); st.getAll().onsuccess = e => { const d = e.target.result.find(i => i.cat === 'pdf' && i.n === 1); d.feito = false; st.put(d); for (const x of e.target.result.filter(i => i.doc === d.id && i.pag > 2)) st.delete(x.id); }; t.oncomplete = () => res(); }; }));
  await p.reload(); await p.waitForTimeout(2500); await prontos(); its = await itens(); ok(pags().filter(i => i.nome.startsWith('PDF1_')).length === 5, 'conversão interrompida é retomada sem duplicar');
  await enviar(3000);
  if (!(await p.isVisible('#bPdf'))) { await p.click('.oc:has-text("BOP")'); await p.waitForTimeout(600); }
  await p.click('.pdfl >> nth=0 >> button'); await p.waitForTimeout(500); await p.click('#itDel'); await p.click('#confSim'); await p.waitForTimeout(300); await p.click('#confSim'); await p.waitForTimeout(3000); its = await itens();
  ok(!its.some(i => i.nome.startsWith('PDF1_')), 'excluir o PDF leva as imagens junto');
  await p.click('#bBack'); await p.waitForTimeout(400);
  ok(!errs.length, 'sem erros de página ' + errs.join(' | '));
  const g2 = await b.newPage(); await g2.setContent('<p>Teste sem sinal</p>'); const buf = await g2.pdf({ format: 'A4' }); await g2.close();
  const off = await b.newContext({ viewport: { width: 390, height: 844 } }); const q = await off.newPage(); const errsOff = []; q.on('pageerror', e => errsOff.push(e.message)); q.on('console', m => errsOff.push(m.text()));
  await off.route('https://servicos.dnit.gov.br/**', r => r.abort());
  await q.goto('http://localhost:8786/'); await q.evaluate(() => navigator.serviceWorker.ready); await q.waitForTimeout(4000);
  await off.setOffline(true); await q.reload(); await q.waitForTimeout(1500);
  await q.click('#bNovaBop'); await q.waitForTimeout(500); await q.setInputFiles('#fPdf', { name: 'a.pdf', mimeType: 'application/pdf', buffer: buf }); await q.waitForTimeout(4000);
  const r = await q.evaluate(() => new Promise(res => { const x = indexedDB.open('coleta-campo'); x.onsuccess = () => { const t = x.result.transaction('itens').objectStore('itens').getAll(); t.onsuccess = () => res(t.result.map(i => i.nome + (i.feito ? ' feito' : ''))); }; }));
  ok(r.includes('PDF1_a.pdf feito') && r.includes('PDF1_a_p01.jpg'), 'app aberto sem sinal anexa e converte: ' + r.join(', '));
  await off.close();
  await b.close(); process.exit(falhas ? 1 : 0);
})();
