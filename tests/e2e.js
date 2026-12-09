// Testes de ponta a ponta (Playwright + Chrome). Uso: na raiz do repo, `python3 -m http.server 8786` e depois `node tests/e2e.js`.
// Google (login e Drive) e a base de km são simulados; nada sai da máquina.
const { chromium } = require('playwright');
const path = require('path'); const FOTO = path.join(__dirname, 'fixtures', 'foto.jpg');
const URL0 = process.env.APP_URL || 'http://localhost:8786/';
let falhas = 0; const ok = (c, msg) => { console.log((c ? 'OK   ' : 'FALHA') + ' ' + msg); if (!c) falhas++; };
const idb = (p, fn) => p.evaluate(fn);
(async () => {
  const b = await chromium.launch({ executablePath: process.env.CHROME || undefined, args: ['--use-fake-device-for-media-stream', '--use-fake-ui-for-media-stream'] });
  const ctx = await b.newContext({ viewport: { width: 390, height: 844 }, acceptDownloads: true, permissions: ['camera', 'geolocation'], geolocation: { latitude: -27.6, longitude: -48.6005, accuracy: 6 } });
  const p = await ctx.newPage(); const errs = []; p.on('pageerror', e => errs.push(e.message));
  await ctx.route('https://accounts.google.com/gsi/client', r => r.fulfill({ contentType: 'text/javascript', body: 'window.google={accounts:{oauth2:{initTokenClient:o=>({requestAccessToken:()=>setTimeout(()=>o.callback({access_token:"T",expires_in:3600}),10)})}}};' }));
  await ctx.route('https://servicos.dnit.gov.br/**', r => r.abort());
  const H = { 'Access-Control-Allow-Origin': '*', 'Access-Control-Expose-Headers': 'Location, Range' }; let nid = 0; const log = [];
  await ctx.route('https://www.googleapis.com/**', async r => { const u = r.request().url(), m = r.request().method(), cr = (await r.request().allHeaders())['content-range'] || ''; log.push(m + ' ' + u);
    if (u.includes('/upload/sess/feito')) return r.fulfill({ status: 200, contentType: 'application/json', headers: H, body: '{"id":"jaFeito"}' });
    if (u.includes('/upload/sess/meio')) { if (cr.startsWith('bytes */')) return r.fulfill({ status: 308, headers: { ...H, Range: 'bytes=0-3' }, body: '' }); return r.fulfill({ status: 200, contentType: 'application/json', headers: H, body: '{"id":"retomado"}' }); }
    if (u.includes('/upload/') && (m === 'POST' || m === 'PATCH')) return r.fulfill({ status: 200, headers: { ...H, Location: 'https://www.googleapis.com/upload/sess/n' + (++nid) }, body: '' });
    if (u.includes('/upload/sess/')) return r.fulfill({ status: 200, contentType: 'application/json', headers: H, body: JSON.stringify({ id: 'f' + (++nid) }) });
    if (u.includes('/files?q=')) return r.fulfill({ status: 200, contentType: 'application/json', headers: H, body: '{"files":[]}' });
    return r.fulfill({ status: 200, contentType: 'application/json', headers: H, body: JSON.stringify({ id: 'd' + (++nid) }) }); });
  const dls = []; p.on('download', d => dls.push(d.suggestedFilename()));
  const itens = () => idb(p, () => new Promise(res => { const q = indexedDB.open('coleta-campo'); q.onsuccess = () => { const t = q.result.transaction('itens').objectStore('itens').getAll(); t.onsuccess = () => res(t.result); }; }));

  await p.goto(URL0); await p.waitForTimeout(1500);
  ok(await p.isVisible('.vazio'), 'início vazio mostra orientação');
  await p.click('#bNovaAc'); await p.waitForTimeout(800);
  ok((await p.textContent('#gps')) === 'GPS só no toque', 'GPS não liga sozinho (bateria)');
  await p.click('#bGpsLocal'); await p.waitForTimeout(1200); ok((await p.textContent('#gpsLocal')).startsWith('Local marcado'), 'GPS do local no toque');
  await p.click('#abas [data-a="veic"]'); await p.waitForTimeout(300); ok(await p.isVisible('.veic'), 'aba Veículos');
  await p.click('.veic .slotw >> nth=0 >> .slot'); await p.setInputFiles('#fCam', FOTO); await p.waitForTimeout(1500);
  ok(dls.some(n => n.includes('V1_frente_01')), 'cópia automática da foto no celular');
  await p.click('#abas [data-a="equipe"]'); await p.click('#bFotosCel'); await p.waitForTimeout(300); await p.click('#confSim'); await p.waitForTimeout(1200);
  ok(dls.some(n => n.includes('V1_frente_01')), 'botão Fotos na Galeria salva as fotos'); await p.click('#abas [data-a="veic"]');
  ok((await itens()).every(i => i.gps && i.gps.lat), 'foto leva a coordenada do local marcado');
  await p.click('.veic .seqb'); await p.setInputFiles('#fCam', FOTO); await p.waitForTimeout(1500);
  ok((await p.textContent('#stN')) === '2 de 4' && await p.isVisible('#seqTela'), 'sequência usa a câmera do celular e mostra só "2 de 4"');
  await p.click('#stGo'); await p.setInputFiles('#fCam', FOTO); await p.waitForTimeout(1200); await p.click('#stPara'); await p.waitForTimeout(500);
  ok((await itens()).filter(i => /^V1_foto_0[12]/.test(i.nome)).length === 2 && !(await p.isVisible('#seqTela')), 'fotos da sequência salvas com nome genérico; Parar encerra');
  await p.click('.veic .slot.ok'); await p.waitForTimeout(500); ok(await p.isVisible('#mItem'), 'tocar na foto abre a foto');
  await p.click('#itDel'); await p.waitForTimeout(300); await p.click('#confSim'); await p.waitForTimeout(1000);
  ok(!(await itens()).some(i => i.nome.startsWith('V1_frente')), 'excluir foto');
  await p.click('.veic .slotw >> nth=0 >> .slot'); await p.setInputFiles('#fCam', FOTO); await p.waitForTimeout(1200);
  dls.length = 0; await p.click('#abas [data-a="equipe"]'); await p.click('#bZip'); await p.waitForTimeout(2500); ok(dls.some(n => n.endsWith('.zip')), 'exporta ZIP');
  await p.click('#bBack'); await p.waitForTimeout(400);
  ok((await p.textContent('#gps')) === 'GPS desligado', 'GPS desliga no início');
  // envio retomável: um item já concluído no Drive e outro pela metade
  await idb(p, () => new Promise(res => { const q = indexedDB.open('coleta-campo'); q.onsuccess = () => { const t = q.result.transaction('itens', 'readwrite'); const s = t.objectStore('itens');
    s.getAll().onsuccess = e => { const [a, c] = e.target.result; a.sess = 'https://www.googleapis.com/upload/sess/feito'; c.sess = 'https://www.googleapis.com/upload/sess/meio'; s.put(a); s.put(c); }; t.oncomplete = () => res(); }; }));
  await p.evaluate(() => localStorage.setItem('jaEntrou', '1'));
  log.length = 0; await p.click('#bSync'); await p.waitForTimeout(3000);
  const its = await itens(); ok(its.every(i => i.enviado), 'tudo enviado');
  ok(its.some(i => i.driveId === 'jaFeito') && its.some(i => i.driveId === 'retomado'), 'retoma envio sem duplicar');
  // excluir do Drive também
  await p.click('.oc'); await p.waitForTimeout(800); await p.click('#abas [data-a="veic"]'); await p.click('.veic .slot.ok >> nth=0'); await p.waitForTimeout(400);
  await p.click('#itDel'); await p.waitForTimeout(300); await p.click('#confSim'); await p.waitForTimeout(300); await p.click('#confSim'); await p.waitForTimeout(2500);
  ok(log.some(l => l.startsWith('PATCH') && /files\/(jaFeito|retomado|f\d+)$/.test(l)), 'excluir do Drive manda para a lixeira');
  await p.click('#bBack'); await p.waitForTimeout(400);
  ok(log.some(l => l.includes('/upload/sess/meio')), 'sessão pela metade consultada');
  ok((await p.textContent('#uenv')).startsWith('Último envio'), 'mostra último envio');
  // PIN
  await p.click('#bCfg'); await p.waitForTimeout(300); await p.fill('#cPin', '1234'); await p.click('#cSalva'); await p.waitForTimeout(400);
  await p.reload(); await p.waitForTimeout(1200); ok(await p.isVisible('#trava'), 'PIN trava ao abrir');
  await p.fill('#tPin', '0000'); await p.click('#tOk'); await p.waitForTimeout(300); ok(await p.isVisible('#trava'), 'PIN errado não abre');
  await p.fill('#tPin', '1234'); await p.click('#tOk'); await p.waitForTimeout(300); ok(!(await p.isVisible('#trava')), 'PIN certo abre');
  // liberar espaço
  await p.click('#bCfg'); await p.waitForTimeout(300); await p.click('#cLibera'); await p.waitForTimeout(300); await p.click('#confSim'); await p.waitForTimeout(1500);
  ok((await itens()).every(i => i.limpo), 'liberar espaço deixa só miniaturas');
  // áudio interrompido
  await idb(p, () => new Promise(res => { const q = indexedDB.open('coleta-campo'); q.onsuccess = () => { const db = q.result; const t = db.transaction(['ocorrencias', 'meta'], 'readwrite');
    t.objectStore('ocorrencias').getAll().onsuccess = e => { const oc = e.target.result[0]; const m = t.objectStore('meta');
      m.put({ k: 'ra:info', ocId: oc.id, veic: 'V1-condutor', ini: new Date().toISOString(), mime: 'audio/webm' }); m.put({ k: 'ra:0', b: new Blob(['aaaa']) }); m.put({ k: 'ra:1', b: new Blob(['bbbb']) }); };
    t.oncomplete = () => { db.close(); res(); }; }; }));
  await p.reload(); await p.waitForTimeout(1500); await p.fill('#tPin', '1234'); await p.click('#tOk');
  await p.waitForTimeout(800); const ia = await itens(); ok(ia.some(i => i.cat === 'audio' && i.bloco === 'V1-condutor'), 'recupera áudio interrompido ' + ia.map(i => i.nome + ':' + i.blob.size).join(','));
  ok(!errs.length, 'sem erros de página ' + errs.join(' | '));
  await b.close(); console.log(falhas ? `${falhas} falha(s)` : 'Todos os testes passaram'); process.exit(falhas ? 1 : 0);
})();
