{
'use strict';
const $ = s => document.querySelector(s);
const CATS = {
  'frente': 'Frente', 'traseira': 'Traseira', 'lateral-esquerda': 'Lateral esquerda', 'lateral-direita': 'Lateral direita',
  'cnh': 'Habilitação (CNH)', 'origem': 'Amarração: origem (0,0)', 'ref-a': 'Amarração: ponto A', 'ref-b': 'Amarração: ponto B', 'ponto': 'Amarração: ponto', 'galeria': 'Arquivo importado', 'doc-pessoal': 'Documento pessoal', 'pessoa': 'Foto da pessoa', 'consulta': 'Print de consulta', 'placa': 'Placa',
  'envolvido-outras': 'Outras fotos do envolvido', 'apreensao': 'Material apreendido', 'local': 'Fotos do local', 'senatran': 'Print da consulta SENATRAN', 'crlv': 'Documento do veículo (CRLV)', 'veiculo-outras': 'Outras fotos do veículo', 'mais-fotos': 'Fotos adicionais',
  'bicicleta': 'Bicicleta', 'animal': 'Animal (montaria)', 'pista-crescente': 'Pista sentido crescente', 'pista-decrescente': 'Pista sentido decrescente',
  'pdf': 'Documento PDF', 'pdf-pag': 'Página de PDF', 'outros': 'Outras fotos', 'foto': 'Foto (sequência, posição livre)', 'audio': 'Áudios', 'carro': 'Fotos dos carros', 'documento': 'Documentos'
};
const PESSOA = [['doc-pessoal', 'Documento'], ['pessoa', 'Foto']];
const PESSOA_BOP = [['doc-pessoal', 'Documento'], ['pessoa', 'Foto'], ['consulta', 'Print consulta']];
const TIPOS = {
  acidente: { nome: 'Acidente', dica: 'ponto do acidente', iniciais: { V: 1 },
    grupos: [
      { k: 'V', nome: 'veículo', titulo: 'V', veiculo: true, slots: [['frente', 'Frente'], ['traseira', 'Traseira'], ['lateral-esquerda', 'Lat. esquerda'], ['lateral-direita', 'Lat. direita'], ['crlv', 'Documento'], ['senatran', 'Print SENATRAN']],
        filhos: [{ fixo: 'condutor', titulo: 'Condutor', slots: [['cnh', 'Habilitação'], ['pessoa', 'Foto']] },
                 { k: 'pass', nome: 'passageiro', titulo: 'Passageiro', slots: PESSOA }] },
      { k: 'PED', nome: 'pedestre', titulo: 'Pedestre atropelado', slots: PESSOA },
      { k: 'CIC', nome: 'ciclista', titulo: 'Ciclista atropelado', slots: [...PESSOA, ['bicicleta', 'Bicicleta']] },
      { k: 'CAV', nome: 'cavaleiro', titulo: 'Cavaleiro atropelado', slots: [...PESSOA, ['animal', 'Animal']] },
      { k: 'OUT', nome: 'outro envolvido', titulo: 'Outro envolvido', slots: PESSOA },
      { k: 'T', nome: 'testemunha', titulo: 'Testemunha', slots: PESSOA }],
    local: [['pista-crescente', 'Pista crescente'], ['pista-decrescente', 'Pista decrescente'], ['outros', 'Outras fotos']] },
  bop: { nome: 'BOP', dica: 'local da ocorrência', iniciais: { A: 1 },
    grupos: [
      { k: 'A', nome: 'autor', titulo: 'Autor', slots: PESSOA_BOP },
      { k: 'VIT', nome: 'vítima', titulo: 'Vítima', slots: PESSOA_BOP },
      { k: 'T', nome: 'testemunha', titulo: 'Testemunha', slots: PESSOA_BOP },
      { k: 'V', nome: 'veículo', titulo: 'V', veiculo: true, slots: [['frente', 'Frente'], ['traseira', 'Traseira'], ['placa', 'Placa'], ['crlv', 'Documento'], ['consulta', 'Print consulta']] }],
    local: [['apreensao', 'Apreensões'], ['local', 'Fotos do local'], ['outros', 'Outras fotos']] }
};
const ESCOLHE = new Set(['senatran', 'consulta']); // prints: abrem a galeria; demais: câmera direto
const tipoDe = o => TIPOS[o.tipo] ? o.tipo : 'acidente';
const blocoDe = i => i.bloco || (i.veic ? 'V' + i.veic : null);
const reEsc = x => x.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
// quantos blocos "prefixo + número" existem (ex.: V -> V1,V2; V1-pass -> V1-pass1)
const contagem = (o, its, k) => { const re = new RegExp('^' + reEsc(k) + '(\\d+)$');
  return Math.max(o.blocos && k in o.blocos ? o.blocos[k] : (k === 'V' ? o.veiculos || 0 : 0),
    ...its.map(i => { const m = (blocoDe(i) || '').match(re); return m ? +m[1] : 0; })); };
const daFamilia = (b, id) => b === id || (b || '').startsWith(id + '-');
const pad = n => String(n).padStart(2, '0');
const localStamp = d => `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}`;
const hhmm = d => `${pad(d.getHours())}${pad(d.getMinutes())}`;
const hhmmss = d => `${pad(d.getHours())}${pad(d.getMinutes())}${pad(d.getSeconds())}`;
const fmtHora = iso => { const d = new Date(iso); return `${pad(d.getDate())}/${pad(d.getMonth()+1)} ${pad(d.getHours())}:${pad(d.getMinutes())}`; };
const isoLocal = d => { const o = -d.getTimezoneOffset(), s = o >= 0 ? '+' : '-';
  return `${localStamp(d)}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}${s}${pad(Math.floor(Math.abs(o)/60))}:${pad(Math.abs(o)%60)}`; };

const SVG = { cam: '<path d="M3 8h4l2-3h6l2 3h4v12H3z"/><circle cx="12" cy="13.5" r="4"/>', gal: '<rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="9" cy="10" r="2"/><path d="M21 16l-5-5-9 9"/>',
  mic: '<rect x="9" y="2.5" width="6" height="12" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3.5"/>', imp: '<path d="M12 3v12M7 10l5 5 5-5M4 20h16"/>', pes: '<circle cx="12" cy="8" r="4"/><path d="M4 21c1-4.5 4.5-6 8-6s7 1.5 8 6"/>', pin: '<path d="M12 21s-7-6.4-7-11a7 7 0 0 1 14 0c0 4.6-7 11-7 11z"/><circle cx="12" cy="10" r="2.5"/>' };
function ico(n) { const sp = document.createElement('span'); sp.className = 'ic'; sp.innerHTML = `<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${SVG[n]}</svg>`; return sp; }
function comIco(el, n, txt) { el.textContent = ''; el.append(ico(n), document.createTextNode(txt)); return el; }
function toast(t, ms = 1800) { const e = $('#toast'); e.textContent = t; e.style.display = 'block'; clearTimeout(toast.h); toast.h = setTimeout(() => e.style.display = 'none', ms); }
function confirma(txt, sim, nao) { return new Promise(r => { $('#confTxt').textContent = txt; $('#confSim').textContent = sim || 'Confirmar'; $('#confNao').textContent = nao || 'Cancelar'; $('#mConf').classList.add('show');
  $('#confSim').onclick = () => { $('#mConf').classList.remove('show'); r(true); };
  $('#confNao').onclick = () => { $('#mConf').classList.remove('show'); r(false); }; }); }

/* ---------- config ---------- */
const cfg = () => ({
  clientId: localStorage.getItem('clientId') || window.COLETA_CONFIG.clientId || '',
  pastaMae: localStorage.getItem('pastaMae') || localStorage.getItem('pastaMaeNome') || window.COLETA_CONFIG.pastaMae || 'Coletas de Campo',
  responsavel: localStorage.getItem('responsavel') || '',
  colegas: (localStorage.getItem('colegas') || '').split('\n').map(x => x.trim()).filter(Boolean)
});

/* ---------- IndexedDB ---------- */
let db; const DBN = 'coleta-campo';
// copia dados de um banco com nome antigo (versões anteriores) e apaga o antigo
async function migraDB() { if (!indexedDB.databases) return; const lst = (await indexedDB.databases()).filter(d => d.name && d.name.startsWith('coleta-') && d.name !== DBN);
  for (const v of lst) { const od = await new Promise((r, j) => { const q = indexedDB.open(v.name); q.onsuccess = () => r(q.result); q.onerror = () => j(q.error); });
    for (const st of ['ocorrencias', 'itens', 'meta']) { if (!od.objectStoreNames.contains(st)) continue;
      const all0 = await new Promise(r => { const q = od.transaction(st).objectStore(st).getAll(); q.onsuccess = () => r(q.result); });
      for (const x of all0) if (!(await get(st, st === 'meta' ? x.k : x.id))) await put(st, x); }
    od.close(); await new Promise(r => { const q = indexedDB.deleteDatabase(v.name); q.onsuccess = q.onerror = q.onblocked = () => r(); }); } }
function openDB() { return new Promise((res, rej) => { const r = indexedDB.open(DBN, 2);
  r.onupgradeneeded = () => { const d = r.result;
    if (!d.objectStoreNames.contains('ocorrencias')) d.createObjectStore('ocorrencias', { keyPath: 'id' });
    if (!d.objectStoreNames.contains('itens')) { const it = d.createObjectStore('itens', { keyPath: 'id' }); it.createIndex('oc', 'ocId'); }
    if (!d.objectStoreNames.contains('meta')) d.createObjectStore('meta', { keyPath: 'k' }); };
  r.onsuccess = () => res(r.result); r.onerror = () => rej(r.error); }); }
function tx(store, mode, fn) { return new Promise((res, rej) => { const t = db.transaction(store, mode); const s = t.objectStore(store);
  let out; const q = fn(s); if (q) q.onsuccess = () => out = q.result; t.oncomplete = () => res(out); t.onerror = () => rej(t.error); }); }
const put = (st, v) => { if (st === 'ocorrencias') { if (v.__sync) delete v.__sync; else if (v.dadosSujos) v.rev = (v.rev || 0) + 1; } return tx(st, 'readwrite', s => s.put(v)); };
const patchOc = async (id, f) => { const x = await get('ocorrencias', id); if (!x) return null; Object.assign(x, f); x.__sync = true; await put('ocorrencias', x); return x; };
const get = (st, k) => tx(st, 'readonly', s => s.get(k));
const del = (st, k) => tx(st, 'readwrite', s => s.delete(k));
const all = st => tx(st, 'readonly', s => s.getAll());
const itensDe = ocId => tx('itens', 'readonly', s => s.index('oc').getAll(ocId));

/* ---------- base de km (SNV/DNIT, BR-101 e BR-282 em SC) ---------- */
let baseKm = null;
const R_T = 6371000, rad = x => x * Math.PI / 180;
const distM = (a, b, c, d) => { const x = rad(d - b) * Math.cos(rad((a + c) / 2)), y = rad(c - a); return Math.sqrt(x * x + y * y) * R_T; };
async function carregaBaseKm() { try { const m = await get('meta', 'snv'); if (m) baseKm = m; } catch (e) {} return baseKm; }
async function baixaBaseKm(silencioso) {
  if (!navigator.onLine) { if (!silencioso) toast('Sem sinal para baixar a base de km.'); return; }
  try {
    if (!silencioso) toast('Baixando base de km do DNIT…', 8000);
    const hoje = localStamp(new Date());
    const q = encodeURIComponent(`Unidade_Federacao='SC' AND Codigo_BR IN ('101','282') AND dt_ini <= '${hoje}' AND dt_fim > '${hoje}'`);
    const r = await fetch('https://servicos.dnit.gov.br/dnitgeo/geoserver/ows?service=WFS&version=1.0.0&request=GetFeature&typeName=vgeo:vw_snv_rod&outputFormat=application/json&srsName=EPSG:4326&propertyName=Codigo_BR,Sigla_Tipo_Trecho,Quilometragem_Inicio,Quilometragem_Fim,Versao_SNV,geom&CQL_FILTER=' + q);
    if (!r.ok) throw new Error('DNIT ' + r.status);
    const j = await r.json(); if (!j.features || !j.features.length) throw new Error('base vazia');
    const tr = [];
    for (const f of j.features) {
      const P = f.properties, k0 = +P.Quilometragem_Inicio, k1 = +P.Quilometragem_Fim;
      const linhas = f.geometry.type === 'MultiLineString' ? f.geometry.coordinates : [f.geometry.coordinates];
      let tot = 0; const acum = linhas.map(l => { const a = [0]; for (let i = 1; i < l.length; i++) { tot += distM(l[i - 1][1], l[i - 1][0], l[i][1], l[i][0]); a.push(tot); } return a; });
      let base = 0; linhas.forEach((l, li) => {
        const pts = []; for (let i = 0; i < l.length; i++) pts.push(+l[i][1].toFixed(5), +l[i][0].toFixed(5), +(k0 + (k1 - k0) * (tot ? acum[li][i] / tot : 0)).toFixed(3));
        tr.push({ br: 'BR-' + P.Codigo_BR, t: P.Sigla_Tipo_Trecho, p: pts });
      });
    }
    baseKm = { k: 'snv', versao: j.features[0].properties.Versao_SNV, baixada: isoLocal(new Date()), tr };
    await put('meta', baseKm);
    if (!silencioso) toast(`Base de km atualizada (SNV ${baseKm.versao})`);
    if (ocAtual) telaOc(ocAtual.id);
  } catch (e) { if (!silencioso) toast('Não consegui baixar a base de km: ' + e.message, 5000); }
}
// ponto mais próximo do eixo: {br, km, dist, tipo, rumoCresc}
function sugereKm(lat, lon) {
  if (!baseKm) return null; let mel = null;
  const kx = Math.cos(rad(lat)) * R_T * Math.PI / 180, ky = R_T * Math.PI / 180;
  for (const t of baseKm.tr) { const p = t.p;
    for (let i = 0; i + 5 < p.length; i += 3) {
      const ax = (p[i + 1] - lon) * kx, ay = (p[i] - lat) * ky, bx = (p[i + 4] - lon) * kx, by = (p[i + 3] - lat) * ky;
      const dx = bx - ax, dy = by - ay, L2 = dx * dx + dy * dy; let u = L2 ? -(ax * dx + ay * dy) / L2 : 0; u = Math.max(0, Math.min(1, u));
      const px = ax + u * dx, py = ay + u * dy, d = Math.sqrt(px * px + py * py);
      if (!mel || d < mel.dist) { const km = p[i + 2] + u * (p[i + 5] - p[i + 2]); let rumo = (Math.atan2(dx, dy) * 180 / Math.PI + 360) % 360; if (p[i + 5] < p[i + 2]) rumo = (rumo + 180) % 360;
        const cr = dy * ax - dx * ay, inc = p[i + 5] >= p[i + 2];
        mel = { br: t.br, tipo: t.t, km, dist: d, rumoCresc: rumo, lado: (cr < 0) === inc ? 'Crescente' : 'Decrescente' }; }
    } }
  return mel;
}
const kmTxt = k => k.toFixed(1).replace('.', ',');
function sentidoPorRumo(sug, rumo) { if (rumo == null || !sug) return null; const d = Math.abs(((rumo - sug.rumoCresc) + 540) % 360 - 180); return d < 60 ? 'Crescente' : d > 120 ? 'Decrescente' : null; }

/* ---------- GPS ---------- */
let fix = null;
let gpsW = null;
function gpsStop() { if (gpsW != null) navigator.geolocation.clearWatch(gpsW); gpsW = null; $('#gps').textContent = 'GPS desligado'; $('#gps').className = 'pill'; }
function gpsStart() {
  if (!('geolocation' in navigator)) { $('#gps').textContent = 'Sem GPS'; return; }
  if (gpsW != null) return;
  gpsW = navigator.geolocation.watchPosition(p => {
    const c = p.coords;
    fix = { lat: +c.latitude.toFixed(6), lon: +c.longitude.toFixed(6), precisao_m: Math.round(c.accuracy),
      rumo: c.heading == null || isNaN(c.heading) ? null : Math.round(c.heading),
      velocidade_kmh: c.speed == null || isNaN(c.speed) ? null : Math.round(c.speed * 3.6), em: Date.now() };
    $('#gps').textContent = `GPS ±${fix.precisao_m} m`; $('#gps').className = 'pill ' + (fix.precisao_m <= 50 ? 'on' : '');
  }, e => { $('#gps').textContent = e.code === 1 ? 'GPS negado' : 'GPS sem sinal'; $('#gps').className = 'pill off'; },
  { enableHighAccuracy: true, maximumAge: 10000, timeout: 30000 });
}
// GPS só no toque (economia de bateria): pega uma posição e desliga
function gpsUmaVez(maxAge) { return new Promise(r => { if (!navigator.geolocation) return r(null);
  $('#gps').textContent = 'GPS buscando…'; $('#gps').className = 'pill';
  navigator.geolocation.getCurrentPosition(p => { const c = p.coords;
      fix = { lat: +c.latitude.toFixed(6), lon: +c.longitude.toFixed(6), precisao_m: Math.round(c.accuracy), rumo: null, velocidade_kmh: null, em: Date.now() };
      $('#gps').textContent = `GPS ±${fix.precisao_m} m`; $('#gps').className = 'pill ' + (fix.precisao_m <= 50 ? 'on' : ''); r(p); },
    e => { $('#gps').textContent = e.code === 1 ? 'GPS negado' : 'GPS sem sinal'; $('#gps').className = 'pill off'; r(null); },
    { enableHighAccuracy: true, timeout: 20000, maximumAge: maxAge || 3000 }); }); }
const fixAtual = () => fix && Date.now() - fix.em < 120000 ? { ...fix, em: undefined } : null;

/* ---------- estado/telas ---------- */
let ocAtual = null;
const abaAtual = {}; // ocorrência -> aba (local, veic, pess, amarr, equipe)
function mostraAba(id) { const a = abaAtual[id] || 'local';
  document.querySelectorAll('#vOc .aba').forEach(x => x.classList.toggle('on', x.dataset.aba === a)); document.querySelectorAll('#abas button').forEach(b => b.classList.toggle('on', b.dataset.a === a)); }
const vAberto = {}; // ocorrência -> bloco aberto (ex.: 'V1')
const urls = [];
function limpaUrls() { while (urls.length) URL.revokeObjectURL(urls.pop()); }

async function atualizaBarra() {
  const on = navigator.onLine; $('#net').textContent = on ? 'Com sinal' : 'Sem sinal'; $('#net').className = 'pill ' + (on ? 'on' : 'off');
  const ocs = await all('ocorrencias'), ids = new Set(ocs.map(o => o.id)); let its = await all('itens');
  // item sem ocorrência (sobrou de ocorrência excluída): apaga, não conta como pendência
  const orfaos = its.filter(i => !ids.has(i.ocId)); if (orfaos.length && !sincronizando) { for (const i of orfaos) await del('itens', i.id); its = its.filter(i => ids.has(i.ocId)); }
  const nLixo = JSON.parse(localStorage.getItem('lixoDrive') || '[]').length;
  const n = its.filter(i => !i.enviado).length + ocs.filter(o => o.dadosSujos).length + nLixo;
  // idade = desde que o item entrou no celular (salvoEm), NÃO a data da foto: foto da galeria ou importada pode ter data de dias atrás sem estar parada
  for (const i of its) if (!i.enviado && !i.salvoEm) { i.salvoEm = Date.now(); await put('itens', i); }
  const velho = its.filter(i => !i.enviado).reduce((m, i) => Math.min(m, i.salvoEm || Date.now()), Date.now());
  const horas = Math.floor((Date.now() - velho) / 3600000);
  $('#pend').textContent = `${n} pendente${n === 1 ? '' : 's'}`; $('#pend').className = 'pill' + (n && horas >= 6 ? ' off' : '');
  const ue = localStorage.getItem('ultimoEnvio'); $('#uenv').textContent = ue ? 'Último envio: ' + fmtHora(ue) : 'Nada enviado ainda';
  const AV = $('#alerta'); AV.textContent = '';
  if (n && horas >= 6) { const por = {}; its.filter(i => !i.enviado).forEach(i => { por[i.ocId] = (por[i.ocId] || 0) + 1; });
    const onde = Object.entries(por).map(([id, k]) => { const o = ocs.find(x => x.id === id); return `${o ? nomePasta(o) : id}: ${k}`; }).join('; ');
    AV.textContent = `Atenção: ${its.filter(i => !i.enviado).length} foto(s)/áudio(s) no celular há ${horas} h sem ir para o Drive${onde ? ' (' + onde + ')' : ''}. Se o celular for limpo, eles se perdem. Toque em "Enviar" quando tiver sinal.`; }
  else if (n && n === nLixo && syncEstado === 'falhou') AV.textContent = `Falta apagar ${nLixo} arquivo(s) no Drive.`;
  else if (n && syncEstado === 'falhou') AV.textContent = 'Salvo no celular. Falta enviar ao Drive.';
  AV.classList.toggle('fino', !(n && horas >= 6)); AV.classList.toggle('hide', !AV.textContent);
  { const ts = $('#tSync'); if (ts) { const N = $('#tSyncN'); N.textContent = n; N.classList.toggle('v', n > 0); ts.classList.toggle('alerta', !!n && horas >= 6);
    if (!sincronizando) $('#tSyncL').textContent = !n ? 'No Drive' : 'Enviar'; } }
  if (!sincronizando) { $('#bSync').textContent = !n ? 'Tudo no Drive ✓' : syncEstado === 'falhou' ? `Entrar e enviar (${n})` : `Enviar ao Drive (${n})`; $('#bSync').classList.toggle('alerta', !!n && horas >= 6); }
}

// versão nova do app: só recarrega na tela inicial e sem nada em andamento (câmera, áudio, envio, foto salvando)
let pendeReload = false;
function tentaReload() { if (pendeReload && !gravando && !sincronizando && !cs && !filaN && !convertendo && !ocAtual) location.reload(); }
async function telaHome() {
  ocAtual = null; limpaUrls(); gpsStop(); fix = null; try { localStorage.removeItem('ocAberta'); } catch (e) {}
  tentaReload();
  $('#vHome').classList.remove('hide'); $('#vOc').classList.add('hide'); $('#bBack').classList.add('hide'); $('#bInicio').classList.add('hide'); $('#abas').classList.add('hide'); $('.foot').classList.remove('emoc'); $('#uenv').classList.remove('hide');
  $('#ttl').textContent = 'COLETA DADOS';
  const ocs = (await all('ocorrencias')).sort((a, b) => b.criada.localeCompare(a.criada));
  const its = await all('itens'); const L = $('#lista'); L.textContent = '';
  if (!ocs.length) { const p = document.createElement('div'); p.className = 'vazio'; const b = document.createElement('b'); b.textContent = 'Nenhuma ocorrência no celular';
    const t = document.createElement('p'); t.textContent = 'Toque em "+ Acidente" ou "+ BOP" no local. Tudo fica salvo no celular, mesmo sem sinal, e vai para o Drive sozinho quando houver internet.'; p.append(b, t); L.append(p); }
  else { const p = document.createElement('p'); p.style.cssText = 'color:var(--mut);font-size:14px;margin:0'; p.textContent = 'Para excluir, arraste a ocorrência para o lado.'; L.append(p); }
  for (const o of ocs) {
    const mine = its.filter(i => i.ocId === o.id), pend = mine.filter(i => !i.enviado).length;
    const b = document.createElement('button'); b.className = 'oc';
    const t = document.createElement('b'); t.textContent = nomePasta(o);
    const s = document.createElement('small');
    const pf = mine.filter(i => !i.enviado && i.mime.startsWith('image/') && i.cat !== 'pdf-pag').length, pd = mine.filter(i => !i.enviado && i.cat === 'pdf').length, pg = mine.filter(i => !i.enviado && i.cat === 'pdf-pag').length, pa = pend - pf - pd - pg;
    const qt = (n, a, b) => `${n} ${n === 1 ? a : b}`;
    s.textContent = `${qt(mine.length, 'item', 'itens')} · ` + (pend ? `a enviar: ${[pf ? qt(pf, 'foto', 'fotos') : '', pa ? qt(pa, 'áudio', 'áudios') : '', pd ? qt(pd, 'PDF', 'PDFs') : '', pg ? qt(pg, 'página de PDF', 'páginas de PDF') : ''].filter(Boolean).join(' e ')}` : (o.pastaId ? 'tudo no Drive ✓' : 'vazio'));
    b.append(t, s); b.onclick = () => { if (!b.dataset.arrastou) telaOc(o.id); }; arrastaParaExcluir(b, o.id); L.append(b);
  }
  atualizaBarra();
}

const nomePasta = o => `${TIPOS[tipoDe(o)].nome.toUpperCase()} ${o.id}` + (o.br && o.br !== 'outra' ? ` ${o.br}` : '') + (o.km ? ` km ${o.km}` : '') + (o.com ? ` COM ${o.com}` : '') + (o.rotulo ? ` - ${o.rotulo.replace(/[\\/]/g, '-')}` : '');

// cadastro de pessoas (só no aparelho + config.json no Drive): itens "Nome Matrícula"
const separa = c => { const m = c.match(/^(.*?)\s*(\d{5,8})$/); return m ? [m[1], m[2]] : [c, '']; };
function linhaPessoa(nome, mat) {
  const d = document.createElement('div'); d.className = 'pesl';
  const n = document.createElement('input'); n.placeholder = 'Nome'; n.value = nome || ''; n.className = 'pn';
  const m = document.createElement('input'); m.placeholder = 'Matrícula'; m.inputMode = 'numeric'; m.value = mat || ''; m.className = 'pm';
  const x = document.createElement('button'); x.type = 'button'; x.textContent = '✕'; x.setAttribute('aria-label', 'Remover'); x.onclick = () => d.remove();
  d.append(n, m, x); return d;
}
function aprende(lista) { const col = cfg().colegas, resp = cfg().responsavel; const novos = lista.filter(c => /\d{5,8}$/.test(c) && !col.includes(c) && c !== resp);
  if (novos.length) { localStorage.setItem('colegas', [...col, ...novos].join('\n')); localStorage.setItem('cfgAtualizada', String(Date.now())); toast(`${novos.length} nome(s) salvo(s) na lista`); } }
async function novaOc(tipo) {
  const d = new Date(); let id = `${localStamp(d)}_${hhmm(d)}`;
  if (await get('ocorrencias', id)) id += '-' + pad(d.getSeconds());
  await put('ocorrencias', { id, tipo, criada: isoLocal(d), local_inicial: fixAtual(), blocos: { ...TIPOS[tipo].iniciais }, gps_local: fixAtual() ? { ...fixAtual(), hora: isoLocal(d) } : null, rotulo: '', obs: '', responsavel: cfg().responsavel, pastaId: null, dadosId: null, dadosSujos: true });
  telaOc(id);
}

async function telaOc(id) {
  if (ocAtual && ocAtual.id === id) { try { await salvaCampos(); } catch (e) {} }
  limpaUrls();
  const o = await get('ocorrencias', id); if (!o) return telaHome(); ocAtual = o; if (!fix) { $('#gps').textContent = 'GPS só no toque'; $('#gps').className = 'pill'; } try { localStorage.setItem('ocAberta', id); } catch (e) {}
  $('#vHome').classList.add('hide'); $('#vOc').classList.remove('hide'); $('#bBack').classList.remove('hide'); $('#bInicio').classList.remove('hide'); $('#abas').classList.remove('hide'); $('.foot').classList.add('emoc'); $('#uenv').classList.add('hide');
  $('#iRot').value = o.rotulo || ''; $('#iObs').value = o.obs || ''; $('#iBr').value = o.br || ''; $('#iKm').value = o.km || ''; $('#iSent').value = o.sentido || ''; $('#iApoio').value = o.apoio || ''; $('#iCom').value = o.com || ''; $('#iHora').value = o.hora_fato || ''; $('#iMun').value = o.municipio || ''; mostraSugMun(o); if (o.gps_local && o.municipio_gps === undefined) municipioGps(o.gps_local.lat, o.gps_local.lon).then(async mu => { const x = await patchOc(o.id, { municipio_gps: mu }); const aqui = ocAtual && ocAtual.id === o.id; if (x && mu && !x.municipio && !(aqui && $('#iMun').value.trim())) { x.municipio = mu.nome; if (aqui) $('#iMun').value = mu.nome; x.dadosSujos = true; await put('ocorrencias', x); } if (ocAtual && ocAtual.id === o.id) { ocAtual = await get('ocorrencias', o.id); $('#iMun').value = ocAtual.municipio || ''; mostraSugMun(ocAtual); } }).catch(() => {}); $('#wCom').classList.toggle('hide', tipoDe(o) !== 'acidente'); $('#resp').textContent = 'Responsável: ' + (o.responsavel || cfg().responsavel || 'não definido') + ' (muda em Config.)'; chipsApoio(o);
  all('ocorrencias').then(os => { const dl = $('#dlApoio'); dl.textContent = ''; [...new Set(os.map(x => x.apoio).filter(Boolean))].forEach(v => { const op = document.createElement('option'); op.value = v; dl.append(op); }); });
  const g = o.gps_local;
  $('#gpsLocal').textContent = g ? `Local marcado: ${g.lat}, ${g.lon} (±${g.precisao_m} m) às ${fmtHora(g.hora)}` : '';
  mostraSugKm(o);
  comIco($('#bGpsLocal'), 'pin', g ? 'Remarcar GPS do local' : 'Marcar GPS do local'); $('#bGpsLocal').className = g ? 'btn sec' : 'btn';
  const its = (await itensDe(id)).sort((a, b) => a.ts.localeCompare(b.ts));
  const T = TIPOS[tipoDe(o)];
  { const m = o.id.match(/^(\d{4})-(\d\d)-(\d\d)_(\d\d)(\d\d)/); $('#ttl').textContent = m ? `${T.nome} · ${m[3]}/${m[2]} ${m[4]}:${m[5]}` : T.nome; }
  if (!g) $('#gpsLocal').textContent = `GPS do local ainda não marcado (fique no ${T.dica} e toque acima).`;
  else { const xg = document.createElement('button'); xg.className = 'lnk'; xg.style.color = 'var(--bad)'; xg.textContent = 'Apagar GPS do local';
    xg.onclick = async () => { if (!await confirma('Apagar o GPS do local?', 'Apagar', 'Cancelar')) return; const oo = await get('ocorrencias', o.id); oo.gps_local = null; oo.dadosSujos = true; await put('ocorrencias', oo); telaOc(o.id); };
    $('#gpsLocal').append(document.createElement('br'), xg); }
  if (vAberto[o.id] === undefined) { const g0 = T.grupos[0]; const n = contagem(o, its, g0.k); vAberto[o.id] = n ? g0.k + n : null; }
  const BV = $('#blocosV'), BP = $('#blocosP'); BV.textContent = ''; BP.textContent = '';
  for (const gr of T.grupos) {
    const B = gr.veiculo ? BV : BP;
    const n = contagem(o, its, gr.k);
    for (let v = 1; v <= n; v++) {
      const id = gr.k + v, fam = its.filter(i => daFamilia(blocoDe(i), id));
      const card = document.createElement('div'); card.className = 'veic' + (vAberto[o.id] === id ? '' : ' fechado');
      const h = document.createElement('h3'); h.textContent = gr.veiculo ? id : `${gr.titulo} ${v}`;
      const nF = fam.filter(i => i.mime.startsWith('image/')).length, nA = fam.length - nF;
      const sm = document.createElement('small'); sm.textContent = `${nF} foto${nF === 1 ? '' : 's'} · ${nA} áudio${nA === 1 ? '' : 's'}`;
      const fv = (faltando(o, its).find(x => x.id === id) || { f: [] }).f;
      if (fv.length) { const w = document.createElement('em'); w.className = 'falta'; w.textContent = `falta ${fv.length}`; sm.append(' · ', w); }
      h.append(sm);
      { const x = document.createElement('button'); x.textContent = 'Remover'; x.onclick = ev => { ev.stopPropagation(); removeBloco(gr.k, v, gr.veiculo ? id : `${gr.titulo} ${v}`); }; h.append(x); }
      h.onclick = () => { vAberto[o.id] = vAberto[o.id] === id ? null : id; telaOc(o.id); };
      const corpo = document.createElement('div'); corpo.className = 'corpo';
      if (!gr.veiculo && gr.k !== 'T') corpo.append(campoEstado(o, id));
      corpo.append(...secao(id, gr.slots, its.filter(i => blocoDe(i) === id), !gr.veiculo, gr.slots.filter(([c]) => !ESCOLHE.has(c)).length > 1));
      for (const f of gr.filhos || []) {
        if (f.fixo) { const fid = `${id}-${f.fixo}`; corpo.append(caixaPessoa(subTitulo(`${f.titulo} do ${id}`), [campoEstado(o, fid), ...secao(fid, f.slots, its.filter(i => blocoDe(i) === fid), true)], 'cond')); continue; }
        const pk = `${id}-${f.k}`, np = contagem(o, its, pk);
        for (let q = 1; q <= np; q++) {
          const fid = pk + q, mine = its.filter(i => blocoDe(i) === fid);
          const st = subTitulo(`${f.titulo} ${romano(q)} de ${id}`);
          { const x = document.createElement('button'); x.textContent = 'Remover'; x.onclick = () => removeBloco(pk, q, `${f.titulo} ${romano(q)} de ${id}`); st.append(x); }
          corpo.append(caixaPessoa(st, [campoEstado(o, fid), ...secao(fid, f.slots, mine, true)], 'pass'));
        }
        const add = document.createElement('button'); add.className = 'btn sec addb sub'; add.textContent = `+ ${f.titulo} ${id}`;
        add.onclick = () => mudaBloco(pk, 1, id); corpo.append(add);
      }
      card.append(h, corpo); B.append(card);
    }
    const add = document.createElement('button'); add.className = 'btn sec addb'; add.textContent = `+ ${gr.titulo === 'V' ? 'Veículo' : gr.titulo}`;
    add.onclick = () => mudaBloco(gr.k, 1); B.append(add);
  }
  { const dl = $('#dlDest'); dl.textContent = ''; JSON.parse(localStorage.getItem('destinos') || '[]').forEach(v => { const op = document.createElement('option'); op.value = v; dl.append(op); }); }
  const AMR = $('#amarr'); AMR.textContent = ''; if (tipoDe(o) === 'acidente') { AMR.append(cardAmarracao(o, its)); }
  { const ac = tipoDe(o) === 'acidente', fl0 = faltando(o, its), soma = f => fl0.filter(f).reduce((n, x) => n + x.f.length, 0);
    $('#abas [data-a="amarr"]').classList.toggle('hide', !ac); $('#lPess').textContent = 'Pessoas'; $('#tPess').textContent = ac ? 'Pessoas fora dos veículos' : 'Pessoas'; $('#abas').style.gridTemplateColumns = `repeat(${ac ? 6 : 5},auto)`;
    const bd = { local: soma(x => x.id === 'Local'), veic: soma(x => /^V\d/.test(x.id)), pess: soma(x => x.id !== 'Local' && !/^V\d/.test(x.id)) };
    document.querySelectorAll('#abas button').forEach(b => { const i = b.querySelector('i'), v = bd[b.dataset.a] || 0; i.textContent = v; i.classList.toggle('v', v > 0); });
    mostraAba(o.id); }
  $('#resumoEq').textContent = o.apoio ? `${o.apoio.split(';').filter(x => x.trim()).length} de apoio` : '';
  const AV = $('#avisos'); AV.textContent = '';
  const fl = faltando(o, its);
  if (fl.length) { const ag = {}; fl.forEach(x => (ag[x.id] = ag[x.id] || []).push(...x.f));
    const t = document.createElement('summary'); t.textContent = `⚠ ${fl.reduce((n, x) => n + x.f.length, 0)} foto(s) faltando (toque para ver)`; AV.append(t);
    for (const [k, v] of Object.entries(ag)) { const d = document.createElement('div'); d.textContent = `${k}: ${v.join(', ')}`; d.style.cursor = 'pointer'; d.style.minHeight = '40px';
      if (k !== 'Local') { d.textContent += '  ›'; d.onclick = () => { abaAtual[o.id] = /^V\d/.test(k) ? 'veic' : 'pess'; vAberto[o.id] = k; telaOc(o.id); scrollTo(0, 0); }; } AV.append(d); }
    AV.classList.remove('hide'); } else AV.classList.add('hide');
  // local
  const gerais = its.filter(i => !blocoDe(i));
  
  { const SL = $('#seqLocal'); SL.textContent = ''; const bs = document.createElement('button'); bs.className = 'seqb'; comIco(bs, 'cam', 'Fotografar em sequência');
    bs.onclick = () => camSequencia(null, T.local, gerais); SL.append(bs); }
  const GL = $('#gCats'); GL.textContent = '';
  for (const [cat, rot] of T.local) {
    const w = document.createElement('div'); w.className = 'slotw';
    const b = document.createElement('button'); b.className = 'cap'; comIco(b, 'cam', rot);
    const sp = document.createElement('span'); sp.className = 'cnt'; const nn = gerais.filter(i => i.cat === cat).length; sp.textContent = nn ? `${nn} foto${nn > 1 ? 's' : ''}` : 'nenhuma'; b.append(sp); if (nn) b.classList.add('ok');
    b.onclick = () => tiraFoto(cat, null); w.append(b, galBtn(cat, null)); GL.append(w);
  }
  document.querySelector('#gLocal [data-aud="0"] .cnt').textContent = `${gerais.filter(i => i.cat === 'audio').length} áudios`;
  const S = $('#secoes'); S.textContent = '';
  const midia = gerais.filter(i => !ehPdf(i)); if (midia.length) S.append(miniaturas(midia));
  mostraPdfs(o, gerais.filter(ehPdf));
  if (gravando) { const b = document.querySelector(`[data-aud="${gravando.veic}"]`); b && b.classList.add('rec'); }
  atualizaBarra();
}
function chipsApoio(o) {
  const S = $('#sApoio'); S.textContent = ''; const resp = o.responsavel || cfg().responsavel;
  const atuais = $('#iApoio').value.split(';').map(x => x.trim()).filter(Boolean);
  const lista = cfg().colegas.filter(c => c !== resp && !atuais.includes(c));
  const op0 = document.createElement('option'); op0.value = ''; op0.textContent = lista.length ? '+ Adicionar apoio…' : (cfg().colegas.length ? 'Todos já adicionados' : 'Cadastre os colegas em Config.'); S.append(op0);
  for (const c of lista) { const op = document.createElement('option'); op.value = c; op.textContent = c; S.append(op); }
  const grava = async a => { $('#iApoio').value = a.join('; '); await salvaCampos(); chipsApoio(ocAtual); };
  S.onchange = () => { if (S.value) grava([...atuais, S.value]); };
  const L = $('#apoioLista'); L.textContent = '';
  atuais.forEach(c => { const d = document.createElement('div'); d.className = 'apl'; const t = document.createElement('span'); t.textContent = c;
    const x = document.createElement('button'); x.type = 'button'; x.textContent = '✕'; x.setAttribute('aria-label', 'Tirar ' + c); x.onclick = () => grava(atuais.filter(y => y !== c));
    d.append(t, x); L.append(d); });
  $('#oAdd').onclick = () => { const n = $('#oN').value.trim(), m = $('#oM').value.replace(/\D/g, ''); if (!n) return toast('Digite o nome');
    $('#oN').value = ''; $('#oM').value = ''; const c = [n, m].filter(Boolean).join(' '); if (!atuais.includes(c)) grava([...atuais, c]); };
}
function miniaturas(lst) {
  const g = document.createElement('div'); g.className = 'thumbs';
  for (const it of lst) {
    const b = document.createElement('button'); b.className = 'th';
    if (it.mime.startsWith('image/')) { const u = URL.createObjectURL(it.blob); urls.push(u); const im = document.createElement('img'); im.src = u; im.alt = it.nome; b.append(im); }
    else { b.classList.add('aud'); comIco(b, 'mic', it.nome.replace(/\.[a-z0-9]+$/, '')); }
    const dot = document.createElement('i'); if (it.enviado) dot.className = 'ok'; b.append(dot);
    b.onclick = () => verItem(it); g.append(b);
  }
  return g;
}
function faltando(o, its) {
  const tp = tipoDe(o), T = TIPOS[tp], out = [], tem = (b, c) => its.some(i => blocoDe(i) === b && i.cat === c);
  const EXIGE = tp === 'acidente' ? { V: null } : { A: ['doc-pessoal', 'pessoa'], VIT: ['doc-pessoal', 'pessoa'], T: ['doc-pessoal', 'pessoa'], V: ['frente', 'traseira', 'placa'] };
  for (const gr of T.grupos) {
    if (!(gr.k in EXIGE)) continue; const n = contagem(o, its, gr.k);
    for (let v = 1; v <= n; v++) {
      const id = gr.k + v, req = EXIGE[gr.k];
      const miss = gr.slots.filter(([c]) => (req ? req.includes(c) : true) && !tem(id, c)), fc = miss.filter(([c]) => !ESCOLHE.has(c)).map(([, r]) => r);
      fc.splice(0, its.filter(i => blocoDe(i) === id && i.cat === 'foto').length); // fotos em sequência (posição livre) contam como as que faltam
      let f = fc.concat(miss.filter(([c]) => ESCOLHE.has(c)).map(([, r]) => r));
      if (tp === 'acidente') f = f.concat(gr.filhos[0].slots.filter(([c]) => !tem(id + '-condutor', c)).map(([, r]) => r === 'Foto' ? 'Foto do condutor' : r));
      if (f.length) out.push({ id, f });
    }
  }
  if (tp === 'acidente') { const fl = ['pista-crescente', 'pista-decrescente'].filter(c => !its.some(i => !blocoDe(i) && i.cat === c)).map(c => c === 'pista-crescente' ? 'Pista crescente' : 'Pista decrescente'); fl.splice(0, its.filter(i => !blocoDe(i) && i.cat === 'foto').length);
    if (fl.length) out.push({ id: 'Local', f: fl }); }
  else if (!its.some(i => !blocoDe(i) && (i.cat === 'local' || i.cat === 'foto'))) out.push({ id: 'Local', f: ['Fotos do local'] });
  return out;
}
/* ---------- município pelo GPS (limites municipais IBGE 2022 de SC, simplificados; arquivo local, funciona sem sinal) ---------- */
let MUN = null;
async function carregaMun() { if (MUN) return MUN;
  try { const L = await (await fetch('municipios-sc.json')).json();
    MUN = L.map(([n, P]) => { let a = 180, b = 90, c = -180, d = -90; for (const r of P) for (const [x, y] of r) { if (x < a) a = x; if (y < b) b = y; if (x > c) c = x; if (y > d) d = y; } return { n, P, bb: [a, b, c, d], ar: (c - a) * (d - b) }; });
  } catch (e) { MUN = null; } return MUN; }
function dentro(x, y, r) { let k = false; for (let i = 0, j = r.length - 1; i < r.length; j = i++) { const [xi, yi] = r[i], [xj, yj] = r[j]; if ((yi > y) !== (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) k = !k; } return k; }
function distBorda(x, y, m) { // metros até a divisa do município m
  const kx = 111320 * Math.cos(y * Math.PI / 180), ky = 110540; let best = Infinity;
  for (const r of m.P) for (let i = 1; i < r.length; i++) { const ax = (r[i - 1][0] - x) * kx, ay = (r[i - 1][1] - y) * ky, bx = (r[i][0] - x) * kx, by = (r[i][1] - y) * ky, dx = bx - ax, dy = by - ay, l = dx * dx + dy * dy;
    let t = l ? -(ax * dx + ay * dy) / l : 0; t = Math.max(0, Math.min(1, t)); const px = ax + t * dx, py = ay + t * dy, dd = Math.hypot(px, py); if (dd < best) best = dd; }
  return best; }
async function municipioGps(lat, lon) {
  const L = await carregaMun(); if (!L) return null; const x = lon, y = lat, pad = 0.01;
  const perto = L.filter(m => x >= m.bb[0] - pad && x <= m.bb[2] + pad && y >= m.bb[1] - pad && y <= m.bb[3] + pad);
  const em = perto.filter(m => m.P.some(r => dentro(x, y, r))).sort((a, b) => a.ar - b.ar)[0];
  if (!em) return null;
  const db = distBorda(x, y, em); let divisa = null;
  if (db < 300) { const v = perto.filter(m => m !== em).map(m => [m, distBorda(x, y, m)]).sort((a, b) => a[1] - b[1])[0]; if (v && v[1] < 400) divisa = v[0].n; }
  return { nome: em.n, uf: 'SC', dist_divisa_m: Math.round(db), divisa_com: divisa };
}
function textoMun(m) { return m ? `${m.nome}/SC` + (m.divisa_com ? ` (a ${m.dist_divisa_m} m da divisa com ${m.divisa_com}: confira)` : '') : ''; }
function mostraSugMun(o) {
  const el = $('#munSug'); el.textContent = ''; const m = o.municipio_gps;
  if (!m) { el.classList.add('hide'); return; } el.classList.remove('hide');
  const t = document.createElement('span'); t.textContent = `Pelo GPS: ${textoMun(m)} `; el.append(t);
}
function mostraSugKm(o) {
  const el = $('#kmSug'); el.textContent = '';
  const g = o.gps_local || fixAtual(); const sug = g && sugereKm(g.lat, g.lon);
  if (!baseKm) { el.classList.remove('hide'); const b = document.createElement('button'); b.className = 'lnk'; b.className = 'lnk base'; b.textContent = 'Baixar base de km (sugere o km pelo GPS)'; b.onclick = () => baixaBaseKm(false); el.append(b); return; }
  if (!sug || sug.dist > 500) { el.classList.remove('hide'); el.textContent = g ? 'Fora da BR-101/BR-282 em SC (ou a mais de 500 m do eixo): preencha manualmente.' : 'Sem GPS ainda para sugerir o km.'; return; }
  let sent = sentidoPorRumo(sug, fix && fix.velocidade_kmh > 10 ? fix.rumo : null), pelo = 'movimento';
  if (!sent && sug.dist >= Math.max(3, (g && g.precisao_m) || 10)) { sent = sug.lado; pelo = 'lado da pista'; }
  el.classList.remove('hide');
  const t = document.createElement('span'); t.textContent = `Sugestão pelo GPS: ${sug.br} km ${kmTxt(sug.km)}${sent ? ' · sentido ' + sent + ' (pelo ' + pelo + ')' : ' · sentido: GPS muito perto do eixo, escolha manual'} (a ${Math.round(sug.dist)} m do eixo${sug.tipo !== 'B' ? ', trecho ' + sug.tipo : ''}; SNV ${baseKm.versao}) `;
  el.append(t);
}
const refaz = id => { if (ocAtual && ocAtual.id === id) telaOc(id); else atualizaBarra(); };
/* ---------- amarração (manual, cap. X, itens 203-223) ---------- */
const AM_TIPOS = ['Início marca de frenagem (antes do impacto)', 'Fim marca de frenagem (antes do impacto)', 'Obstáculo na trajetória',
  'Centro do sítio de colisão', 'Início marca pós-colisão', 'Fim marca pós-colisão', 'Posição final do veículo – ponto 1', 'Posição final do veículo – ponto 2',
  'Posição final – unidade acoplada', 'Corpo (centro/umbigo)', 'Corpo – extremidade', 'Animal', 'Rastro de fluido', 'Poça de fluido / material biológico',
  'Ponto fixo da via', 'Outro'];
function amDe(o) { return o.amarracao || { metodo: 'cartesiano', ref: '', dAB: '', pontos: [] }; }
async function amSalva(muda) { const o = await get('ocorrencias', ocAtual.id); if (!o) return; const a = amDe(o); muda(a); o.amarracao = a; o.dadosSujos = true; await put('ocorrencias', o); atualizaBarra(); }
function amAvisos(o, its) {
  const a = amDe(o), av = [], n = contagem(o, its, 'V');
  if (!a.pontos.length) return ['Nenhum ponto amarrado (recomendada em todo boletim; obrigatória com vítima fatal, senão justificar).'];
  if (!a.pontos.some(p => p.tipo === 'Centro do sítio de colisão')) av.push('Falta o centro do sítio de colisão.');
  for (let v = 1; v <= n; v++) { const k = a.pontos.filter(p => p.veic === 'V' + v && p.tipo.startsWith('Posição final do veículo')).length; if (k < 2) av.push(`V${v}: ${k} ponto(s) de posição final (manual: mínimo 2).`); }
  if (a.metodo === 'triangulacao' && a.dAB && parseFloat(String(a.dAB).replace(',', '.')) < 5) av.push('Distância A–B menor que 5 m (manual: mínimo 5 m).');
  if (a.pontos.some(p => !p.m1 || !p.m2)) av.push('Há ponto sem as duas medidas.');
  return av;
}
function cardAmarracao(o, its) {
  const a = amDe(o), tri = a.metodo === 'triangulacao', id = 'AM';
  const card = document.createElement('div'); card.className = 'veic' + (vAberto[o.id] === id ? '' : ' fechado');
  const h = document.createElement('h3'); h.textContent = 'Amarração';
  const sm = document.createElement('small'); sm.textContent = `${a.pontos.length} ponto${a.pontos.length === 1 ? '' : 's'}`; h.append(sm);
  h.onclick = () => { vAberto[o.id] = vAberto[o.id] === id ? null : id; telaOc(o.id); };
  const c = document.createElement('div'); c.className = 'corpo';
  // método
  const mt = document.createElement('div'); mt.className = 'chave';
  for (const [v, r] of [['cartesiano', 'Cartesiano (X, Y)'], ['triangulacao', 'Triangulação (A, B)']]) {
    const b = document.createElement('button'); b.textContent = r; b.className = a.metodo === v ? 'on' : '';
    b.onclick = async () => { await amSalva(x => x.metodo = v); telaOc(o.id); }; mt.append(b);
  }
  const dica = document.createElement('p'); dica.className = 'amdica';
  dica.textContent = tri ? 'Use na CURVA. Dois pontos fixos (A e B) e você mede de cada um até o que interessa.'
    : 'Use na RETA. É o mais fácil: uma trena no chão, ao longo da faixa, e outra de lado.'
  c.append(mt, dica);
  const como = document.createElement('details'); como.className = 'amck'; if (!a.pontos.length) como.open = true;
  const cs = document.createElement('summary'); cs.textContent = 'Como fazer (passo a passo, manual)'; como.append(cs);
  const passos = tri ? [
    'Pegue giz e trena.',
    'Na faixa do canto da pista, faça duas marcas de giz: A e B. Uma longe da outra, pelo menos 5 passos grandes (5 m).',
    'Meça de A até B e escreva no campo "Distância A–B". Tire foto de A e de B.',
    'Para cada coisa que quer guardar (roda, mancha, batida): meça de A até ela e de B até ela. Escreva os dois números.',
    'Pronto. Depois, no croqui, A e B aparecem desenhados.'
  ] : [
    'Pegue giz e trena (duas trenas é melhor).',
    'Ande para TRÁS do acidente, na faixa do canto da pista, no lado mais seguro. Faça um X de giz no chão. Esse X é o "zero".',
    'Tire foto do X com uma placa ou o marco de km aparecendo. Escreva onde ele está.',
    'Estique a trena do X para a frente, em cima da faixa, passando ao lado de tudo.',
    'Para cada coisa que quer guardar: X = o número da trena na altura da coisa. Y = com a outra trena, a distância da faixa até a coisa, em linha reta (de lado, formando um L). Escreva os dois números.',
    'Pronto. Depois, no croqui, o zero aparece desenhado.'
  ];
  passos.push('O que medir (o mínimo): onde os carros bateram; cada carro em 2 pontos do mesmo lado (roda da frente e roda de trás; reboque ganha mais 1); pessoa morta no chão, pelo umbigo; marcas de freada ou de óleo, no começo e no fim; um poste, placa ou marco perto.',
    'Em cada ponto, escolha o que ele é e de qual carro, e tire uma foto com a trena aparecendo. Se esquecer algo, o app só avisa; nada trava.');
  passos.forEach((t, k) => { const d = document.createElement('div'); d.textContent = (k + 1) + '. ' + t; como.append(d); });
  c.append(como);
  const ck = document.createElement('details'); ck.className = 'amck'; ck.open = true; const su = document.createElement('summary'); su.textContent = 'O que é obrigatório (manual, itens 205 a 211)'; ck.append(su);
  for (const t of [
    'QUANDO É OBRIGATÓRIO fazer a amarração: quando alguém morreu, ou quando foi acidente grave com servidor do órgão envolvido. Se não fizer, tem que explicar no boletim o porquê (item 206).',
    'Nos outros acidentes não é obrigatório, mas é bom fazer (item 205).',
    'SE FIZER, É OBRIGATÓRIO medir tudo isto que existir no local (itens 208 a 210):',
    '  • marca de freada antes da batida: onde começa e onde termina;',
    '  • buraco ou objeto que estava no caminho;',
    '  • o lugar onde os carros bateram;',
    '  • marca de arrasto depois da batida: onde começa e onde termina;',
    '  • onde cada carro parou: 2 pontos por carro (mais 1 para cada reboque);',
    '  • pessoa morta ou animal fora do carro: pelo umbigo (ou cabeça e pés); se já tiraram, a poça de sangue;',
    '  • rastro de óleo ou outro líquido.',
    'É BOM, mas não obrigatório: um poste, placa ou marco de km perto (item 211).',
    'O "zero" (ou A e B) tem de aparecer no croqui. A e B: pelo menos 5 m de distância.']) { const d = document.createElement('div'); d.textContent = t; ck.append(d); }
  c.append(ck);
  const ref = campo(tri ? 'Onde estão A e B (ex.: bordo direito, A no marco km 201)' : 'Onde está a origem (0,0) (ex.: bordo direito, alinhada ao marco km 201)', a.ref, v => amSalva(x => x.ref = v));
  c.append(ref);
  const gw = document.createElement('div'); gw.className = 'ammed';
  for (const [k, r] of tri ? [['A', 'GPS do ponto A'], ['B', 'GPS do ponto B']] : [['origem', 'GPS do zero (0,0)']]) {
    const g = (a.gps || {})[k], b = document.createElement('button'); b.className = 'amfoto';
    b.textContent = g ? `${r} ✓ ${g.lat.toFixed(6)}, ${g.lon.toFixed(6)} (±${g.precisao_m} m${g.km != null ? ', ' + g.br + ' km ' + kmTxt(g.km) : ''}) · toque para refazer` : `Marcar ${r}`;
    b.onclick = async () => { b.disabled = true; b.textContent = 'Obtendo posição…'; const ocId = o.id;
      const p = await gpsUmaVez(3000);
      const f = p ? { lat: +p.coords.latitude.toFixed(6), lon: +p.coords.longitude.toFixed(6), precisao_m: Math.round(p.coords.accuracy) } : fixAtual();
      if (!f) { toast('Sem sinal de GPS. Tente em área aberta.'); return refaz(ocId); }
      const sg = sugereKm(f.lat, f.lon), gg = { lat: f.lat, lon: f.lon, precisao_m: f.precisao_m, hora: isoLocal(new Date()) };
      if (sg && sg.dist <= 500) { gg.br = sg.br; gg.km = +sg.km.toFixed(3); }
      if (!ocAtual || ocAtual.id !== ocId) return; await amSalva(x => { x.gps = x.gps || {}; x.gps[k] = gg; });
      toast(`${r} marcado (±${gg.precisao_m} m)`); refaz(ocId); };
    gw.append(b);
    if (g) { const xg = document.createElement('button'); xg.className = 'amfoto'; xg.style.color = 'var(--bad)'; xg.style.borderColor = 'var(--bad)'; xg.textContent = `Apagar ${r}`;
      xg.onclick = async () => { if (!await confirma(`Apagar ${r}?`, 'Apagar', 'Cancelar')) return; await amSalva(x => { if (x.gps) delete x.gps[k]; }); refaz(o.id); }; gw.append(xg); }
  }
  c.append(gw);
  const gd = document.createElement('p'); gd.className = 'amdica'; gd.textContent = 'O GPS só ajuda a achar o lugar depois (erra uns 5 m). A medida de verdade é sempre a da trena, a partir da marca de giz.'; c.append(gd);
  if (tri) c.append(campo('Distância A–B (m)', a.dAB, v => amSalva(x => x.dAB = v), true));
  c.append(...secao(id, tri ? [['ref-a', 'Foto ponto A'], ['ref-b', 'Foto ponto B']] : [['origem', 'Foto origem (0,0)']], its.filter(i => blocoDe(i) === id), true));
  // pontos
  const nV = contagem(o, its, 'V');
  a.pontos.forEach((pt, k) => {
    const box = document.createElement('div'); box.className = 'ampt';
    const top = document.createElement('div'); top.className = 'amtop';
    const nm = document.createElement('b'); nm.textContent = `P${k + 1}`;
    const sel = document.createElement('select'); sel.setAttribute('aria-label', 'Tipo do ponto');
    for (const t of AM_TIPOS) { const op = document.createElement('option'); op.textContent = t; op.selected = pt.tipo === t; sel.append(op); }
    sel.onchange = () => amSalva(x => x.pontos[k].tipo = sel.value);
    const sv = document.createElement('select'); sv.setAttribute('aria-label', 'Veículo');
    for (const t of ['—', ...Array.from({ length: nV }, (_, i) => 'V' + (i + 1))]) { const op = document.createElement('option'); op.textContent = t; op.selected = (pt.veic || '—') === t; sv.append(op); }
    sv.onchange = () => amSalva(x => x.pontos[k].veic = sv.value === '—' ? '' : sv.value);
    const del = document.createElement('button'); del.className = 'amdel'; del.textContent = '✕'; del.setAttribute('aria-label', 'Remover ponto');
    del.onclick = async () => { if (await confirma(`Remover o ponto P${k + 1}?`)) { await amSalva(x => x.pontos.splice(k, 1)); telaOc(o.id); } };
    top.append(nm, sel, sv, del);
    const med = document.createElement('div'); med.className = 'ammed';
    med.append(campo(tri ? 'Dist. de A (m)' : 'X (m)', pt.m1, v => amSalva(x => x.pontos[k].m1 = v), true),
               campo(tri ? 'Dist. de B (m)' : 'Y (m)', pt.m2, v => amSalva(x => x.pontos[k].m2 = v), true));
    const fotos = its.filter(i => blocoDe(i) === `AM-P${pt.n}`);
    const fr = document.createElement('div'); fr.className = 'vrow';
    const bf = document.createElement('button'); comIco(bf, 'cam', `Foto do ponto (${fotos.length})`); bf.onclick = () => tiraFoto('ponto', `AM-P${pt.n}`);
    const bg = document.createElement('button'); comIco(bg, 'gal', 'Galeria'); bg.onclick = () => tiraFoto('ponto', `AM-P${pt.n}`, 'gal'); fr.append(bf, bg);
    box.append(top, med, fr); if (fotos.length) box.append(miniaturas(fotos)); c.append(box);
  });
  const add = document.createElement('button'); add.className = 'btn sec addb sub'; add.textContent = '+ Ponto amarrado';
  add.onclick = async () => { await amSalva(x => { const n = Math.max(0, ...x.pontos.map(p => p.n || 0)) + 1; x.pontos.push({ n, tipo: x.pontos.length ? 'Posição final do veículo – ponto 1' : 'Centro do sítio de colisão', veic: '', m1: '', m2: '' }); }); telaOc(o.id); };
  c.append(add);
  const av = amAvisos(o, its);
  if (av.length) { const w = document.createElement('div'); w.className = 'avisos'; const t = document.createElement('b'); t.textContent = 'Conferir (manual manual, não obrigatório):'; w.append(t);
    av.forEach(x => { const d = document.createElement('div'); d.textContent = x; w.append(d); }); c.append(w); }
  card.append(h, c); return card;
}
function campo(rot, val, salva, num) {
  const l = document.createElement('label'); l.className = 'amcampo'; const sp = document.createElement('span'); sp.textContent = rot;
  const i = document.createElement('input'); i.type = 'text'; i.value = val || ''; if (num) { i.inputMode = 'decimal'; i.placeholder = '0,00'; }
  i.onchange = () => salva(i.value.trim()); l.append(sp, i); return l;
}
const romano = n => { let r = ''; for (const [v, l] of [[1000,'M'],[900,'CM'],[500,'D'],[400,'CD'],[100,'C'],[90,'XC'],[50,'L'],[40,'XL'],[10,'X'],[9,'IX'],[5,'V'],[4,'IV'],[1,'I']]) while (n >= v) { r += l; n -= v; } return r; };
function subTitulo(t) { const h = document.createElement('h4'); h.className = 'subt'; h.append(ico('pes')); const sp = document.createElement('span'); sp.textContent = t; h.append(sp); return h; }
// estado da pessoa (ileso/ferido/óbito) e destino (hospital): campo rápido por bloco
const ESTADOS = ['Ileso', 'Ferido leve', 'Ferido grave', 'Óbito'];
function campoEstado(o, bid) {
  const p = (o.pessoas || {})[bid] || {}, d = document.createElement('div'); d.className = 'estado';
  const chips = document.createElement('div'); chips.className = 'chips';
  const dest = document.createElement('input'); dest.className = 'selc'; dest.placeholder = 'Destino / hospital (opcional)'; dest.value = p.destino || ''; dest.setAttribute('list', 'dlDest'); dest.dataset.bid = bid;
  const salva = async f => { const x = await get('ocorrencias', o.id); if (!x) return; x.pessoas = x.pessoas || {}; const a = { ...(x.pessoas[bid] || {}), ...f };
    if (!a.estado && !a.destino) delete x.pessoas[bid]; else x.pessoas[bid] = a; x.dadosSujos = true; await put('ocorrencias', x); ocAtual = x; };
  const mostra = e => { chips.querySelectorAll('button').forEach(b => b.classList.toggle('on', b.textContent === e)); dest.classList.toggle('hide', !e || e === 'Ileso'); };
  for (const e of ESTADOS) { const b = document.createElement('button'); b.type = 'button'; b.textContent = e;
    b.onclick = async () => { const cur = ((ocAtual.pessoas || {})[bid] || {}).estado, nv = cur === e ? '' : e; mostra(nv); await salva({ estado: nv }); }; chips.append(b); }
  let tm; dest.oninput = () => { clearTimeout(tm); tm = setTimeout(() => salva({ destino: dest.value.trim() }), 500); };
  dest.onchange = () => { const v = dest.value.trim(); if (v) { const L = JSON.parse(localStorage.getItem('destinos') || '[]').filter(x => x !== v); L.unshift(v); localStorage.setItem('destinos', JSON.stringify(L.slice(0, 15))); } salva({ destino: v }); };
  d.append(chips, dest); mostra(p.estado || ''); return d;
}
function caixaPessoa(h, partes, tipo) { const d = document.createElement('div'); d.className = 'pessoa ' + tipo; d.append(h, ...partes); return d; }
function secao(id, slots, mine, audio, seq) {
  const sl = document.createElement('div'); sl.className = 'slots';
  const pre = [];
  if (seq) { const bs = document.createElement('button'); bs.className = 'seqb'; comIco(bs, 'cam', 'Fotografar em sequência'); bs.onclick = () => camSequencia(id, slots, mine); pre.push(bs); }
  for (const [cat, rot] of [...slots, ['mais-fotos', 'Outras fotos']]) {
    const fs = mine.filter(i => i.cat === cat), print = ESCOLHE.has(cat);
    const w = document.createElement('div'); w.className = 'slotw';
    const b = document.createElement('button'); b.className = 'slot' + (fs.length ? ' ok' : '') + (cat === 'mais-fotos' ? ' mais' : '');
    if (fs.length && cat !== 'mais-fotos') { const u = URL.createObjectURL(fs[fs.length - 1].blob); urls.push(u); const im = document.createElement('img'); im.src = u; im.alt = ''; b.append(im); }
    else b.append(ico(print ? 'gal' : 'cam'));
    const t = document.createElement('b'); t.textContent = rot + (fs.length > 1 || (cat === 'mais-fotos' && fs.length) ? ` (${fs.length})` : ''); b.append(t);
    b.setAttribute('aria-label', (print ? 'Galeria: ' : 'Câmera: ') + rot);
    b.onclick = () => fs.length && cat !== 'mais-fotos' ? verItem(fs[fs.length - 1], { grupo: fs, nova: () => tiraFoto(cat, id) }) : tiraFoto(cat, id); w.append(b); if (!print) w.append(galBtn(cat, id)); sl.append(w);
  }
  const out = [...pre, sl];
  if (audio) { const row = document.createElement('div'); row.className = 'vrow';
    const ba = document.createElement('button'); ba.className = 'audio'; ba.dataset.aud = id;
    comIco(ba, 'mic', `Gravar áudio (${mine.filter(i => i.cat === 'audio').length})`); ba.onclick = () => gravarAudio(id);
    const bi = document.createElement('button'); bi.className = 'impaud'; comIco(bi, 'imp', 'Importar áudio'); bi.onclick = () => importaAudio(id); row.append(ba, bi); out.push(row); }
  const extra = mine.filter(i => !slots.some(([c]) => c === i.cat));
  if (extra.length) out.push(miniaturas(extra));
  return out;
}
// remove um bloco inteiro (veículo, pessoa, passageiro…) com fotos e áudios; renumera os seguintes (V3 vira V2)
async function removeBloco(k, num, rotulo) {
  const o = await get('ocorrencias', ocAtual.id); let its = await itensDe(o.id);
  const id = k + num, fam = its.filter(i => daFamilia(blocoDe(i), id)), env = fam.filter(i => i.enviado && i.driveId);
  if (!await confirma(fam.length ? `Remover ${rotulo} e ${fam.length} foto(s)/áudio(s) dele(a)?` + (fam.length > env.length ? `\n${fam.length - env.length} ainda NÃO foram enviados ao Drive e se perdem.` : '') : `Remover ${rotulo}?`, 'Remover', 'Cancelar')) return;
  let doDrive = false;
  if (env.length) doDrive = await confirma(`Remover também do Drive os ${env.length} arquivo(s) já enviados?\n\n"Do Drive também": vão para a lixeira do Drive (recupera em até 30 dias).\n"Só do celular": continuam no Drive.`, 'Do Drive também', 'Só do celular');
  if (doDrive) { const L = JSON.parse(localStorage.getItem('lixoDrive') || '[]'); env.forEach(i => L.push(i.driveId)); localStorage.setItem('lixoDrive', JSON.stringify(L)); }
  for (const i of fam) await del('itens', i.id);
  if (o.pessoas) for (const kk of Object.keys(o.pessoas)) if (daFamilia(kk, id)) delete o.pessoas[kk];
  const n = contagem(o, its, k); o.blocos = o.blocos || { V: o.veiculos || 0 }; for (const kk of Object.keys(o.blocos)) if (kk.startsWith(id + '-')) delete o.blocos[kk];
  for (let j = num + 1; j <= n; j++) { const ant = k + j, novo = k + (j - 1);
    for (const i of its.filter(x => daFamilia(blocoDe(x), ant))) {
      const b0 = blocoDe(i), b1 = novo + b0.slice(ant.length), nome = i.nome.startsWith(b0 + '_') ? b1 + i.nome.slice(b0.length) : i.nome;
      await del('itens', i.id); await put('itens', { ...i, id: `${o.id}/${nome}`, bloco: b1, veic: undefined, nome, renomearDrive: i.enviado ? true : i.renomearDrive });
    }
    const bl = o.blocos || {}; for (const kk of Object.keys(bl)) if (kk.startsWith(ant + '-')) { bl[novo + kk.slice(ant.length)] = bl[kk]; delete bl[kk]; }
    const ps = o.pessoas || {}; for (const kk of Object.keys(ps)) if (daFamilia(kk, ant)) { ps[novo + kk.slice(ant.length)] = ps[kk]; delete ps[kk]; }
    if (o.amarracao) o.amarracao.pontos.forEach(p => { if (p.veic === ant) p.veic = novo; });
  }
  if (o.amarracao) o.amarracao.pontos.forEach(p => { if (p.veic === id) p.veic = ''; });
  o.blocos = { ...(o.blocos || { V: o.veiculos || 0 }), [k]: Math.max(0, n - 1) };
  o.dadosSujos = true; vAberto[o.id] = k.includes('-') ? k.split('-')[0] : null; await put('ocorrencias', o);
  toast(`${rotulo} removido` + (doDrive ? '; sai do Drive na próxima sincronização' : ''), 4000); await telaOc(o.id); if (doDrive) sincroniza(true);
}
async function mudaBloco(k, d, abrir) {
  const o = await get('ocorrencias', ocAtual.id); const its = await itensDe(o.id);
  const n = contagem(o, its, k) + d; o.blocos = { ...(o.blocos || { V: o.veiculos || 0 }), [k]: Math.max(0, n) };
  if (d > 0) vAberto[o.id] = abrir || k + n; await put('ocorrencias', o); await telaOc(o.id);
  if (d > 0 && !abrir) { const c = document.querySelector('.veic:not(.fechado)'); c && c.scrollIntoView({ behavior: 'smooth', block: 'start' }); }
}
async function marcaGpsLocal() {
  const ocId = ocAtual && ocAtual.id; if (!ocId) return;
  const b = $('#bGpsLocal'); b.disabled = true; b.textContent = 'Obtendo posição…';
  const fr = fix && Date.now() - fix.em < 10000 && fix.precisao_m <= 30 ? fix : null;
  const p = fr ? { coords: { latitude: fr.lat, longitude: fr.lon, accuracy: fr.precisao_m } } : await gpsUmaVez(5000);
  b.disabled = false;
  const g = p ? { lat: +p.coords.latitude.toFixed(6), lon: +p.coords.longitude.toFixed(6), precisao_m: Math.round(p.coords.accuracy), hora: isoLocal(new Date()) }
    : (fixAtual() ? { ...fixAtual(), hora: isoLocal(new Date()) } : null);
  if (!g) { toast('Sem sinal de GPS. Tente em área aberta.'); return refaz(ocId); }
  const mu = await municipioGps(g.lat, g.lon).catch(() => null);
  const o = await get('ocorrencias', ocId); if (!o) return; o.gps_local = g; o.municipio_gps = mu; if (mu) $('#iMun').value = mu.nome;
  // preenche rodovia/km/sentido direto (sem "Usar"); Remarcar atualiza
  const sk = baseKm && sugereKm(g.lat, g.lon); let preencheu = false;
  if (sk && sk.dist <= 500) { let sent = sentidoPorRumo(sk, fix && fix.velocidade_kmh > 10 ? fix.rumo : null);
    if (!sent && sk.dist >= Math.max(3, g.precisao_m || 10)) sent = sk.lado;
    $('#iBr').value = sk.br; $('#iKm').value = kmTxt(sk.km); if (sent) $('#iSent').value = sent; preencheu = true; }
  o.dadosSujos = true; await put('ocorrencias', o); await salvaCampos();
  toast(`GPS do local marcado (±${g.precisao_m} m)` + (preencheu ? ` · ${$('#iBr').value} km ${$('#iKm').value}` : '') + (mu ? ` · ${mu.nome}` : '')); refaz(ocId);
}

async function salvaCampos() {
  if (!ocAtual) return; const o = await get('ocorrencias', ocAtual.id); if (!o) return;
  const r = $('#iRot').value.trim(), ob = $('#iObs').value.trim(), br = $('#iBr').value, se = $('#iSent').value, ap = $('#iApoio').value.trim(), cm = limpaCom($('#iCom').value), hf = (v => /^([01]\d|2[0-3]):[0-5]\d$/.test(v) ? v : '')($('#iHora').value.trim()), mu = $('#iMun').value.trim();
  let km = $('#iKm').value.trim().replace('.', ',');
  if (/^\d+(,\d*)?$/.test(km)) { const n = parseFloat(km.replace(',', '.')); km = n.toFixed(1).replace('.', ','); }
  $('#iKm').value = km;
  if (r === (o.rotulo || '') && ob === (o.obs || '') && br === (o.br || '') && km === (o.km || '') && se === (o.sentido || '') && ap === (o.apoio || '') && cm === (o.com || '') && hf === (o.hora_fato || '') && mu === (o.municipio || '')) return;
  const muda = r !== (o.rotulo || '') || br !== (o.br || '') || km !== (o.km || '') || cm !== (o.com || '');
  o.rotulo = r; o.obs = ob; o.br = br; o.km = km; o.sentido = se; o.apoio = ap; o.com = cm; o.hora_fato = hf; o.municipio = mu; aprende(ap.split(';').map(x => x.trim()).filter(Boolean)); $('#iCom').value = cm; o.dadosSujos = true; if (muda) o.renomear = !!o.pastaId; await put('ocorrencias', o); ocAtual = o; atualizaBarra(); $('#resumoEq').textContent = ap ? `${ap.split(';').filter(x => x.trim()).length} de apoio` : '';
}

/* ---------- captura ---------- */
async function comprime(file) {
  // 1º createImageBitmap; se o navegador (Safari antigo) recusar, decodifica por <img>, que já respeita a orientação da foto
  const abre = async () => { try { return await createImageBitmap(file, { imageOrientation: 'from-image' }); } catch (e) {}
    const u = URL.createObjectURL(file); try { const im = new Image(); im.src = u; await im.decode(); return im; } finally { setTimeout(() => URL.revokeObjectURL(u), 1000); } };
  try {
    const bmp = await abre(), W = bmp.naturalWidth || bmp.width, H = bmp.naturalHeight || bmp.height;
    const max = 2560, k = Math.min(1, max / Math.max(W, H));
    const cv = document.createElement('canvas'); cv.width = Math.round(W * k); cv.height = Math.round(H * k);
    cv.getContext('2d').drawImage(bmp, 0, 0, cv.width, cv.height); bmp.close && bmp.close();
    const b = await new Promise(r => cv.toBlob(r, 'image/jpeg', 0.86));
    return b && b.size < file.size ? b : file;
  } catch (e) { return file; }
}
// Lê data/hora e GPS do EXIF de um JPEG (fotos recebidas de colegas). Retorna {data, gps} ou {}.
async function leExif(file) {
  try {
    if (!/jpe?g/i.test(file.type) && !/\.jpe?g$/i.test(file.name)) return {};
    const v = new DataView(await file.slice(0, 256 * 1024).arrayBuffer());
    if (v.getUint16(0) !== 0xFFD8) return {};
    let o = 2;
    while (o < v.byteLength - 4) {
      const mk = v.getUint16(o), len = v.getUint16(o + 2);
      if (mk === 0xFFE1 && v.getUint32(o + 4) === 0x45786966) {
        const t = o + 10, le = v.getUint16(t) === 0x4949;
        const u16 = x => v.getUint16(t + x, le), u32 = x => v.getUint32(t + x, le);
        const ifd = x => { const n = u16(x), m = {}; for (let i = 0; i < n; i++) { const e = x + 2 + i * 12; m[u16(e)] = { tipo: u16(e + 2), n: u32(e + 4), off: e + 8 }; } return m; };
        const str = en => { const off = en.n > 4 ? u32(en.off) : en.off; let r = ''; for (let i = 0; i < en.n - 1; i++) r += String.fromCharCode(v.getUint8(t + off + i)); return r; };
        const rat = (en, k) => { const off = u32(en.off) + k * 8; return u32(off) / (u32(off + 4) || 1); };
        const i0 = ifd(u32(4)); const out = {};
        const ex = i0[0x8769] ? ifd(u32(i0[0x8769].off)) : {};
        const dt = (ex[0x9003] && str(ex[0x9003])) || (i0[0x0132] && str(i0[0x0132]));
        if (dt) { const m = dt.match(/(\d{4}):(\d\d):(\d\d) (\d\d):(\d\d):(\d\d)/); if (m) out.data = new Date(+m[1], m[2] - 1, +m[3], +m[4], +m[5], +m[6]); }
        if (i0[0x8825]) { const g = ifd(u32(i0[0x8825].off));
          if (g[2] && g[4]) { const dms = en => rat(en, 0) + rat(en, 1) / 60 + rat(en, 2) / 3600;
            let lat = dms(g[2]), lon = dms(g[4]); if (g[1] && str(g[1]) === 'S') lat = -lat; if (g[3] && str(g[3]) === 'W') lon = -lon;
            if (lat || lon) out.gps = { lat: +lat.toFixed(6), lon: +lon.toFixed(6), precisao_m: null, fonte: 'exif' }; } }
        return out;
      }
      if ((mk & 0xFF00) !== 0xFF00) break; o += 2 + len;
    }
  } catch (e) {}
  return {};
}
async function gpsDoLocal(ocId) { const o = await get('ocorrencias', ocId); const g = o && o.gps_local; return g ? { lat: g.lat, lon: g.lon, precisao_m: g.precisao_m, origem: 'local marcado' } : null; }
// nº da comunicação: aceita letras e números; se colar um texto maior, pega o trecho que parece o número
function limpaCom(t) { const u = (t || '').toUpperCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim();
  const cl = u.match(/\b\d{4,8}[A-Z]\d{1,4}\b/g); if (cl) return cl[0]; // formato da comunicação: números com letra no meio (ex.: 26072630B01)
  const m = u.match(/[0-9][0-9A-Z-]{3,}[0-9A-Z]/g); if (m) return m.sort((a, b) => b.length - a.length)[0];
  return u.replace(/[^A-Z0-9-]/g, ''); }
async function novoItem(cat, blob, mime, ext, quando, bloco, extra) {
  const ocId = (extra && extra.ocId) || (ocAtual && ocAtual.id); if (!ocId) return;
  if (!(await get('ocorrencias', ocId))) return; // ocorrência já excluída
  const d = quando || new Date(); const its = await itensDe(ocId); bloco = bloco || null;
  const seq = its.filter(i => i.cat === cat && blocoDe(i) === bloco).length + 1;
  let nome = `${bloco ? bloco + '_' : ''}${cat}_${pad(seq)}_${hhmmss(d)}.${ext}`;
  if (await get('itens', `${ocId}/${nome}`)) nome = nome.replace(`.${ext}`, `-${Date.now() % 1000}.${ext}`);
  await put('itens', { id: `${ocId}/${nome}`, ocId: ocId, bloco, cat, nome, mime, blob, ts: isoLocal(d), gps: extra && extra.importado ? (extra.gps || null) : (fixAtual() || await gpsDoLocal(ocId)), importado: !!(extra && extra.importado), enviado: false, driveId: null, salvoEm: Date.now() });
  const o = await get('ocorrencias', ocId); o.dadosSujos = true; await put('ocorrencias', o);
  try { navigator.vibrate && navigator.vibrate(40); } catch (e) {}
  return nome;
}
let catPendente = null;
const fonte = {}; // bloco raiz (ex.: 'V1') -> 'cam' | 'gal'
function tiraFoto(cat, veic, src, daSeq) { catPendente = { cat, veic: veic || null }; if (!daSeq) seqNat = null;
  const gal = ESCOLHE.has(cat) || src === 'gal';
  const inp = gal ? $('#fEsc') : $('#fCam'); inp.value = ''; inp.click(); }
function galBtn(cat, veic) { const g = document.createElement('button'); g.type = 'button'; g.className = 'sg'; g.append(ico('gal')); g.title = 'Da galeria'; g.setAttribute('aria-label', 'Da galeria');
  g.onclick = ev => { ev.stopPropagation(); tiraFoto(cat, veic, 'gal'); }; return g; }
function chaveFonte(id) {
  const w = document.createElement('div'); w.className = 'chave';
  for (const [v, r] of [['cam', 'Câmera'], ['gal', 'Galeria']]) {
    const b = document.createElement('button'); b.textContent = r; b.className = (fonte[id] || 'cam') === v ? 'on' : '';
    b.onclick = () => { fonte[id] = v; w.querySelectorAll('button').forEach(x => x.classList.toggle('on', x === b)); }; w.append(b);
  }
  return w;
}
async function recebeFotos(e) {
  const fs = [...e.target.files]; if (!fs.length || !catPendente || !ocAtual) return; const { cat, veic } = catPendente; const ocId = ocAtual.id;
  const camera = e.target.id === 'fCam';
  for (const f of fs) {
    const ex = camera ? {} : await leExif(f), quando = camera ? null : (ex.data || new Date(f.lastModified || Date.now()));
    const b = await comprime(f);
    const nm = await novoItem(cat, b, b.type || 'image/jpeg', (b.type || '').includes('png') ? 'png' : 'jpg', quando, veic, camera ? { ocId } : { ocId, importado: true, gps: ex.gps });
    if (camera) copiaCel(b, ocId, nm);
  }
  if (camera && seqNat && seqNat.ocId === ocId && cat === 'foto') { seqNat.i++; refaz(ocId);
    if (seqNat.i < seqNat.n) { $('#stN').textContent = `${seqNat.i + 1} de ${seqNat.n}`; $('#seqTela').classList.remove('hide'); }
    else { seqNat = null; toast('Sequência concluída'); }
    return; }
  toast(`${fs.length > 1 ? fs.length + ' fotos salvas' : 'Foto salva'}: ${veic ? veic + ' · ' : ''}${CATS[cat]}`); refaz(ocId);
}
$('#fCam').onchange = recebeFotos; $('#fEsc').onchange = recebeFotos;
let galVeic = null;
function abreGaleria(veic) { catPendente = { cat: veic ? 'galeria' : 'outros', veic: veic || null }; $('#fEsc').value = ''; $('#fEsc').click(); }
function importaAudio(veic) { galVeic = veic || null; $('#fGal').value = ''; $('#fGal').click(); }
$('#bAudImp').onclick = () => importaAudio(null);
$('#fGal').onchange = async e => {
  const fs = [...e.target.files]; if (!fs.length || !ocAtual) return; const ocId = ocAtual.id;
  for (const f of fs) {
    if (f.type.startsWith('audio/')) { const ext = (f.name.split('.').pop() || 'audio').toLowerCase(); await novoItem('audio', f, f.type, ext, new Date(f.lastModified || Date.now()), galVeic, { ocId, importado: true }); }
    else { const ex = await leExif(f); const b = await comprime(f); await novoItem(galVeic ? 'galeria' : 'outros', b, 'image/jpeg', 'jpg', ex.data || new Date(f.lastModified || Date.now()), galVeic, { ocId, importado: true, gps: ex.gps }); }
  }
  toast(`${fs.length} arquivo(s) importado(s)`); refaz(ocId);
};

/* ---------- PDFs recebidos (só no BOP) ---------- */
// cada PDF fica inteiro (cat 'pdf') e também vira uma imagem por página (cat 'pdf-pag'), para sistemas que só aceitam foto.
// Nomes: PDF1_nome.pdf e PDF1_nome_p01.jpg. A chave no banco não muda quando o nome muda.
const ehPdf = i => i.cat === 'pdf' || i.cat === 'pdf-pag';
const slugPdf = t => (t || '').replace(/[\u0000-\u001f\\/:*?"<>|]/g, '-').trim().replace(/\s+/g, '-').slice(0, 60);
const basePdf = x => `PDF${x.n}_${slugPdf(x.titulo) || x.hora}`;
const nomePag = (doc, p) => `${basePdf(doc)}_p${pad(p)}.jpg`;
const paginasDe = (its, doc) => its.filter(i => i.cat === 'pdf-pag' && i.doc === doc.id).sort((a, b) => a.pag - b.pag);
const mb = n => (n / 1048576).toFixed(1).replace('.', ',') + ' MB';
async function sujaOc(ocId) { const o = await get('ocorrencias', ocId); if (!o) return; o.dadosSujos = true; await put('ocorrencias', o); }

function mostraPdfs(o, its) {
  $('#secPdf').classList.toggle('hide', tipoDe(o) !== 'bop');
  const L = $('#pdfLista'); L.textContent = '';
  for (const it of its.filter(i => i.cat === 'pdf').sort((a, b) => a.n - b.n)) {
    const pags = paginasDe(its, it), tudo = it.enviado && pags.every(p => p.enviado);
    const d = document.createElement('div'); d.className = 'pdfl' + (tudo && (it.feito || it.falhou) ? ' ok' : ''); d.dataset.id = it.id;
    const i = document.createElement('input'); i.type = 'text'; i.value = it.titulo || ''; i.placeholder = 'Nome curto do documento'; i.setAttribute('aria-label', 'Nome do PDF'); i.autocomplete = 'off'; i.maxLength = 60;
    i.onchange = () => renomeiaPdf(it.id, i.value);
    const v = document.createElement('button'); v.type = 'button'; v.textContent = 'Ver'; v.onclick = async () => { const x = await get('itens', it.id); if (x) verItem(x); };
    const s = document.createElement('small');
    const est = it.falhou ? 'NÃO foi possível converter em imagem (PDF com senha ou com defeito); só o PDF vai ao Drive'
      : !it.feito ? (it.limpo ? 'sem imagens' : `convertendo… ${pags.length}${it.paginas ? ' de ' + it.paginas : ''}`) : `${it.paginas} página${it.paginas > 1 ? 's' : ''}`;
    s.textContent = `${est} · ${tudo ? 'No Drive ✓' : 'Falta enviar'}` + (it.limpo ? '' : ` · ${mb(it.blob.size)}`);
    if (it.falhou) s.style.color = 'var(--bad)';
    d.append(i, v, s); L.append(d);
  }
}
async function renomeiaPdf(id, valor) {
  const x = await get('itens', id); if (!x) return;
  x.titulo = valor.trim(); x.nome = basePdf(x) + '.pdf'; if (x.driveId) x.renomearDrive = true; await put('itens', x);
  for (const p of paginasDe(await itensDe(x.ocId), x)) { p.nome = nomePag(x, p.pag); if (p.driveId) p.renomearDrive = true; await put('itens', p); }
  await sujaOc(x.ocId); atualizaBarra();
}
// conversão em fila, uma página por vez (celular com pouca memória); o que já foi gravado não é refeito
let convertendo = 0, filaConv = Promise.resolve(), pdfjs = null;
async function carregaPdfjs() {
  if (!pdfjs) { pdfjs = await import('./vendor/pdfjs/pdf.min.js'); pdfjs.GlobalWorkerOptions.workerSrc = 'vendor/pdfjs/pdf.worker.min.js'; }
  return pdfjs;
}
function converte(id) { convertendo++; filaConv = filaConv.then(() => convertePdf(id)).catch(() => {}).then(() => { convertendo--; if (!convertendo) { tentaReload(); if (navigator.onLine) sincroniza(true); } }); }
async function retomaConversoes() { for (const i of await all('itens')) if (i.cat === 'pdf' && !i.feito && !i.falhou && !i.limpo) converte(i.id); }
async function atualizaPdfs(ocId) { // redesenha só a lista de PDFs (não mexe no resto da tela)
  if (!ocAtual || ocAtual.id !== ocId || (document.activeElement && document.activeElement.closest('#pdfLista'))) return;
  mostraPdfs(ocAtual, (await itensDe(ocId)).filter(ehPdf)); atualizaBarra(); }
async function convertePdf(id) {
  let doc = await get('itens', id); if (!doc || doc.feito || doc.limpo) return;
  let tarefa = null;
  try {
    const lib = await carregaPdfjs();
    const base = new URL('vendor/pdfjs/', location.href).href;
    tarefa = lib.getDocument({ data: new Uint8Array(await doc.blob.arrayBuffer()), wasmUrl: base + 'wasm/', standardFontDataUrl: base + 'fonts/', isEvalSupported: false });
    const pdf = await tarefa.promise, total = pdf.numPages;
    for (let p = 1; p <= total; p++) {
      doc = await get('itens', id); if (!doc) return; // excluído no meio
      if (doc.paginas !== total) { doc.paginas = total; await put('itens', doc); await atualizaPdfs(doc.ocId); }
      const pid = `${id}#p${p}`; if (await get('itens', pid)) continue;
      const page = await pdf.getPage(p), v1 = page.getViewport({ scale: 1 });
      // ~200 dpi (A4 = 1654 x 2339); folha muito grande é limitada a 2600 px no lado maior
      const vp = page.getViewport({ scale: Math.min(200 / 72, 2600 / Math.max(v1.width, v1.height)) });
      const cv = document.createElement('canvas'); cv.width = Math.round(vp.width); cv.height = Math.round(vp.height);
      const cx = cv.getContext('2d', { alpha: false }); cx.fillStyle = '#fff'; cx.fillRect(0, 0, cv.width, cv.height);
      await page.render({ canvas: cv, canvasContext: cx, viewport: vp }).promise;
      const blob = await new Promise(r => cv.toBlob(r, 'image/jpeg', 0.9)); cv.width = cv.height = 0; page.cleanup();
      if (!blob) throw new Error('sem memória');
      doc = await get('itens', id); if (!doc) return;
      await put('itens', { id: pid, ocId: doc.ocId, bloco: null, cat: 'pdf-pag', doc: id, pag: p, nome: nomePag(doc, p), mime: 'image/jpeg', blob, ts: doc.ts, gps: null, importado: true, enviado: false, driveId: null, salvoEm: Date.now() });
      await sujaOc(doc.ocId); await atualizaPdfs(doc.ocId);
    }
    doc = await get('itens', id); if (doc) { doc.feito = true; await put('itens', doc); await sujaOc(doc.ocId); await atualizaPdfs(doc.ocId); }
  } catch (e) {
    console.warn('PDF', e);
    doc = await get('itens', id); if (!doc) return;
    // PDF com senha ou defeituoso: marca. Outra falha (memória, app incompleto): tenta de novo na próxima abertura
    if (/Password|InvalidPDF|FormatError/.test(e && e.name)) { doc.falhou = true; await put('itens', doc); await sujaOc(doc.ocId); await atualizaPdfs(doc.ocId); }
    else toast('Não deu para converter o PDF agora. Feche e abra o app para tentar de novo.', 6000);
  } finally { if (tarefa) tarefa.destroy().catch(() => {}); }
}
$('#bPdf').onclick = () => { $('#fPdf').value = ''; $('#fPdf').click(); };
$('#fPdf').onchange = async e => {
  const fs = [...e.target.files]; if (!fs.length || !ocAtual) return; const ocId = ocAtual.id; const novos = [], ruins = [];
  for (const f of fs) {
    try {
      // copia o conteúdo para o app: o arquivo original pode sumir (download apagado, anexo temporário)
      const dados = await f.arrayBuffer();
      if (!new TextDecoder('latin1').decode(dados.slice(0, 1024)).includes('%PDF-')) { ruins.push(f.name); continue; }
      const n = Math.max(0, ...(await itensDe(ocId)).filter(i => i.cat === 'pdf').map(i => i.n || 0)) + 1, d = new Date(), hora = hhmmss(d);
      const x = { ocId, bloco: null, cat: 'pdf', n, hora, titulo: f.name.replace(/\.pdf$/i, '').trim().slice(0, 60), mime: 'application/pdf', blob: new Blob([dados], { type: 'application/pdf' }), ts: isoLocal(d), gps: null, importado: true, enviado: false, driveId: null, salvoEm: Date.now() };
      x.id = `${ocId}/pdf_${pad(n)}_${hora}.pdf`; if (await get('itens', x.id)) x.id += '-' + d.getMilliseconds();
      x.nome = basePdf(x) + '.pdf';
      await put('itens', x); await sujaOc(ocId); novos.push(x.id);
    } catch (er) { ruins.push(f.name); }
  }
  if (ruins.length) toast(`Não foi possível anexar (não é PDF ou não abriu): ${ruins.join(', ')}`, 6000); else toast(`${novos.length} PDF${novos.length > 1 ? 's' : ''} anexado${novos.length > 1 ? 's' : ''}`);
  await telaOc(ocId); novos.forEach(converte);
};

/* ---------- áudio ---------- */
let gravando = null;
document.querySelector('#gLocal [data-aud="0"]').onclick = () => gravarAudio(0);
async function gravarAudio(veic) {
  if (gravando) { if (gravando.veic !== veic) toast('Já há uma gravação em andamento; parando ela.'); gravando.rec.stop(); return; }
  if (!window.MediaRecorder || !navigator.mediaDevices) { toast('Gravação não suportada. Use "Da galeria".'); return; }
  try {
    const st = await navigator.mediaDevices.getUserMedia({ audio: true });
    const tipos = ['audio/webm;codecs=opus', 'audio/mp4', 'audio/ogg;codecs=opus', 'audio/webm'];
    const mime = tipos.find(t => MediaRecorder.isTypeSupported(t)) || '';
    const rec = new MediaRecorder(st, mime ? { mimeType: mime, audioBitsPerSecond: 48000 } : undefined);
    const partes = [], ini = new Date(), ocId = ocAtual && ocAtual.id; if (!ocId) { st.getTracks().forEach(t => t.stop()); return; }
    let nP = 0; await put('meta', { k: 'ra:info', ocId, veic: veic || null, ini: ini.toISOString(), mime: rec.mimeType || mime });
    rec.ondataavailable = ev => { if (!ev.data.size) return; partes.push(ev.data); put('meta', { k: 'ra:' + (nP++), b: ev.data }).catch(() => {}); };
    rec.onstop = async () => {
      st.getTracks().forEach(t => t.stop()); clearInterval(gravando.tm); gravando = null;
      wakeOff();
      const tipo = (rec.mimeType || mime || 'audio/webm').split(';')[0];
      const ext = tipo.includes('mp4') ? 'm4a' : tipo.includes('ogg') ? 'ogg' : 'webm';
      await novoItem('audio', new Blob(partes, { type: tipo }), tipo, ext, ini, veic || null, { ocId });
      await limpaRascunho();
      toast('Áudio salvo'); refaz(ocId);
    };
    rec.start(1000); wakeOn();
    gravando = { rec, veic, tm: setInterval(() => { const s = Math.round((Date.now() - ini) / 1000);
      const el = document.querySelector(`[data-aud="${veic}"]`); if (!el) return; el.classList.add('rec');
      const t = `Gravando ${veic ? veic + ' ' : ''}${Math.floor(s/60)}:${pad(s%60)} · parar`;
      const sp = el.querySelector('.cnt'); if (sp) sp.textContent = t; else comIco(el, 'mic', t); }, 500) };
  } catch (e) { toast('Microfone negado ou indisponível'); }
};
async function limpaRascunho() { const ks = (await all('meta')).filter(m => m.k.startsWith('ra:')).map(m => m.k); for (const k of ks) await del('meta', k); }
async function recuperaAudio() { // gravação interrompida (app fechado ou celular desligou): salva o que já tinha sido gravado
  const ms = await all('meta'), inf = ms.find(m => m.k === 'ra:info'); if (!inf) return;
  const ps = ms.filter(m => /^ra:\d+$/.test(m.k)).sort((a, b) => +a.k.slice(3) - +b.k.slice(3)).map(m => m.b);
  if (ps.length && await get('ocorrencias', inf.ocId)) { const tipo = (inf.mime || 'audio/webm').split(';')[0];
    await novoItem('audio', new Blob(ps, { type: tipo }), tipo, tipo.includes('mp4') ? 'm4a' : tipo.includes('ogg') ? 'ogg' : 'webm', new Date(inf.ini), inf.veic, { ocId: inf.ocId });
    toast('Áudio interrompido foi recuperado', 5000); }
  await limpaRascunho(); }
let wl = null;
async function wakeOn() { try { wl = await navigator.wakeLock.request('screen'); } catch (e) {} }
function wakeOff() { try { wl && wl.release(); } catch (e) {} wl = null; }

/* ---------- item ---------- */
async function gira90(blob, sentido) { try { const bm = await createImageBitmap(blob); const c = document.createElement('canvas'); c.width = bm.height; c.height = bm.width;
  const x = c.getContext('2d'); x.translate(c.width / 2, c.height / 2); x.rotate((sentido === -1 ? -1 : 1) * Math.PI / 2); x.drawImage(bm, -bm.width / 2, -bm.height / 2);
  return await new Promise(r => c.toBlob(r, 'image/jpeg', 0.9)); } catch (e) { return null; } }
async function verItem(it, op) {
  op = op || {}; const B = $('#itBody'); B.textContent = ''; const u = URL.createObjectURL(it.blob); urls.push(u);
  const foto = it.mime.startsWith('image/'), pdf = it.cat === 'pdf', oQue = foto ? 'foto' : pdf ? 'PDF' : 'áudio';
  if (pdf && !it.limpo) { const a = document.createElement('a'); a.className = 'btn sec'; a.style.textDecoration = 'none'; a.href = u; a.download = it.nome; a.textContent = 'Abrir / baixar PDF'; B.append(a);
    const pags = paginasDe(await itensDe(it.ocId), it); if (pags.length) { const q = document.createElement('p'); q.style.fontWeight = '700'; q.textContent = `${pags.length} página(s) em imagem:`; B.append(q);
      for (const pg of pags) { const im = document.createElement('img'); const u3 = URL.createObjectURL(pg.blob); urls.push(u3); im.src = u3; im.alt = pg.nome; B.append(im); } } }
  else if (!(it.limpo && !foto)) { const m = foto ? document.createElement('img') : document.createElement('audio');
    m.src = u; if (m.tagName === 'AUDIO') m.controls = true; B.append(m); }
  if (op.grupo && op.grupo.length > 1) { const g = document.createElement('div'); g.className = 'thumbs';
    op.grupo.forEach(x => { const t = document.createElement('button'); t.className = 'th' + (x.id === it.id ? ' sel' : ''); const u2 = URL.createObjectURL(x.blob); urls.push(u2);
      const im = document.createElement('img'); im.src = u2; im.alt = x.nome; t.append(im); t.onclick = () => verItem(x, op); g.append(t); }); B.append(g); }
  if (it.limpo) { const p = document.createElement('p'); p.style.fontWeight = '700'; p.textContent = pdf ? 'Espaço liberado: o PDF está só no Drive.' : 'Espaço liberado: no celular ficou só a miniatura. O original está no Drive.'; B.append(p); }
  const g = it.gps ? `${it.gps.lat}, ${it.gps.lon} (±${it.gps.precisao_m} m)` : 'sem GPS';
  for (const t of [it.nome + (it.importado ? ' (importado)' : ''), `${fmtHora(it.ts)} · ${g}`, it.enviado ? 'Enviado ao Drive' : 'Ainda não enviado']) { const p = document.createElement('p'); p.textContent = t; B.append(p); }
  if (foto && !it.limpo) { const gr = document.createElement('button'); gr.className = 'btn sec'; gr.style.marginTop = '8px'; gr.textContent = 'Girar 90° ↻';
    gr.onclick = async () => { gr.disabled = true; const nb = await gira90(it.blob); if (!nb) { gr.disabled = false; return toast('Não foi possível girar'); }
      const x = await get('itens', it.id); if (!x) return; x.blob = nb; x.enviado = false; x.limpo = false; await put('itens', x); const oo = await get('ocorrencias', x.ocId); oo.dadosSujos = true; await put('ocorrencias', oo);
      $('#mItem').classList.remove('show'); toast(x.driveId ? 'Foto girada; será substituída no Drive no próximo envio' : 'Foto girada'); await telaOc(x.ocId);
      verItem(x, op.grupo ? { ...op, grupo: op.grupo.map(y => y.id === x.id ? x : y) } : op); };
    B.append(gr); }
  if (op.nova) { const n = document.createElement('button'); n.className = 'btn sec'; n.style.marginTop = '8px'; comIco(n, 'cam', 'Tirar outra foto'); n.onclick = () => { $('#mItem').classList.remove('show'); op.nova(); }; B.append(n); }
  $('#itDel').textContent = `Excluir ${oQue}`;
  $('#mItem').classList.add('show');
  $('#itFecha').onclick = () => $('#mItem').classList.remove('show');
  $('#itDel').onclick = async () => {
    $('#mItem').classList.remove('show');
    const junto = pdf ? paginasDe(await itensDe(it.ocId), it) : []; // excluir o PDF leva as imagens das páginas
    const naDrive = (it.enviado && it.driveId) || junto.some(p => p.driveId);
    if (!await confirma(naDrive ? `Excluir este ${oQue} do app?\n${it.nome}` : `Este ${oQue} ainda NÃO foi enviado ao Drive. Excluindo, ele se perde.\n${it.nome}`, 'Excluir', 'Cancelar')) return;
    let tambemDrive = false;
    if (naDrive) tambemDrive = await confirma(`Excluir também do Drive?\n\n"Do Drive também": vai para a lixeira do Drive (recupera em até 30 dias).\n"Só do celular": a cópia no Drive continua lá.`, 'Do Drive também', 'Só do celular');
    if (tambemDrive) { const L = JSON.parse(localStorage.getItem('lixoDrive') || '[]'); [it, ...junto].forEach(x => { if (x.driveId) L.push(x.driveId); }); localStorage.setItem('lixoDrive', JSON.stringify(L)); }
    for (const p of junto) await del('itens', p.id);
    await del('itens', it.id); const o = await get('ocorrencias', it.ocId); o.dadosSujos = true; await put('ocorrencias', o);
    toast(foto && !it.importado ? `Foto excluída do app${tambemDrive ? ' (sai do Drive na próxima sincronização)' : ''}. Se houver cópia na Galeria, apague por lá.` : `${foto ? 'Foto' : pdf ? 'PDF' : 'Áudio'} excluído${tambemDrive ? '; sai do Drive na próxima sincronização' : ''}`, 5000);
    telaOc(it.ocId); if (tambemDrive) sincroniza(true);
  };
}
async function apagaOc(id) {
  const o = await get('ocorrencias', id); if (!o) return false;
  const its = await itensDe(id); const p = its.filter(i => !i.enviado).length;
  const nome = nomePasta(o);
  if (!await confirma(p ? `Excluir "${nome}" do celular?\n\nATENÇÃO: ${p} item(ns) ainda NÃO foram enviados ao Drive e serão perdidos.` : `Excluir "${nome}" do celular?\n\nO que já está no Drive continua lá.`)) return false;
  for (const i of its) await del('itens', i.id); await del('ocorrencias', id);
  try { const inf = await get('meta', 'ra:info'); if (inf && inf.ocId === id) await limpaRascunho(); } catch (e) {}
  toast('Ocorrência excluída do celular'); atualizaBarra(); return true;
}
$('#bApagaOc').onclick = async () => { if (await apagaOc(ocAtual.id)) telaHome(); };
// segurar e arrastar para a direita na lista = excluir (com confirmação)
function arrastaParaExcluir(el, id) {
  let x0 = null, y0 = 0, dx = 0, horiz = false;
  el.addEventListener('pointerdown', e => { x0 = e.clientX; y0 = e.clientY; dx = 0; horiz = false; });
  el.addEventListener('pointermove', e => {
    if (x0 === null) return; dx = e.clientX - x0;
    if (!horiz && Math.abs(dx) > 12 && Math.abs(dx) > Math.abs(e.clientY - y0)) { horiz = true; try { el.setPointerCapture(e.pointerId); } catch (er) {} }
    if (horiz) { el.style.transform = `translateX(${dx}px)`; el.classList.toggle('apagar', Math.abs(dx) > 90); }
  });
  const fim = async () => {
    if (x0 === null) return; const ok = horiz && Math.abs(dx) > 90; x0 = null;
    el.style.transition = 'transform .2s'; el.style.transform = ''; setTimeout(() => el.style.transition = '', 220);
    el.classList.remove('apagar');
    if (horiz) { el.dataset.arrastou = '1'; setTimeout(() => delete el.dataset.arrastou, 50); }
    if (ok && await apagaOc(id)) telaHome();
  };
  el.addEventListener('pointerup', fim); el.addEventListener('pointercancel', fim);
}

/* ---------- Google Drive ---------- */
let token = localStorage.getItem('tk') || null, tokenExp = +(localStorage.getItem('tkExp') || 0);
function carregaGIS() { return new Promise((res, rej) => { if (window.google && google.accounts) return res();
  const s = document.createElement('script'); s.src = 'https://accounts.google.com/gsi/client'; s.onload = res; s.onerror = () => rej(new Error('Falha ao carregar login Google')); document.head.append(s); }); }
async function pedeToken(auto) {
  if (token && Date.now() < tokenExp - 60000) return token;
  if (auto) throw new Error('precisa entrar'); // envio automático nunca abre o login do Google: coleta segue offline e o login é feito depois, no botão
  const { clientId } = cfg(); if (!clientId) throw new Error('Configure o Client ID em "Config."');
  await carregaGIS();
  return new Promise((res, rej) => {
    const tc = google.accounts.oauth2.initTokenClient({ client_id: clientId, scope: 'https://www.googleapis.com/auth/drive.file',
      login_hint: localStorage.getItem('loginHint') || undefined,
      callback: r => { if (r.error) return rej(new Error(r.error)); token = r.access_token; tokenExp = Date.now() + r.expires_in * 1000; try { localStorage.setItem('tk', token); localStorage.setItem('tkExp', String(tokenExp)); localStorage.setItem('jaEntrou', '1'); } catch (e) {} res(token); },
      error_callback: e => rej(new Error(e.type || 'login cancelado')) });
    tc.requestAccessToken({ prompt: '' });
  });
}
// fetch com prazo: no iPhone uma conexão pode ficar pendurada para sempre (app congelado, Wi-Fi trocou) e travar o envio inteiro
async function fetchT(url, opt = {}, ms = 30000) {
  const ac = new AbortController(), t = setTimeout(() => ac.abort(), ms);
  try { return await fetch(url, { ...opt, signal: ac.signal }); }
  catch (e) { if (ac.signal.aborted) throw new Error('Envio demorou demais (conexão travada); tente de novo'); throw e; }
  finally { clearTimeout(t); } }
async function api(url, opt = {}) {
  const r = await fetchT(url, { ...opt, headers: { Authorization: 'Bearer ' + token, ...(opt.headers || {}) } });
  if (r.status === 401) { token = null; localStorage.removeItem('tk'); throw new Error('Sessão Google expirou, toque em Sincronizar de novo'); }
  if (!r.ok) throw new Error(`Drive ${r.status}: ${(await r.text()).slice(0, 160)}`);
  return r;
}
const DRV = 'https://www.googleapis.com/drive/v3/files', UP = 'https://www.googleapis.com/upload/drive/v3/files';
const qEsc = s => s.replace(/\\/g, '\\\\').replace(/'/g, "\\'");
async function criaPasta(nome, pai) {
  const r = await api(`${DRV}?fields=id`, { method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name: nome, mimeType: 'application/vnd.google-apps.folder', parents: pai ? [pai] : undefined }) });
  return (await r.json()).id;
}
async function pastaMae() {
  const nome = cfg().pastaMae, id = localStorage.getItem('pastaMaeId');
  if (id && localStorage.getItem('pastaMaeNome') === nome) {
    try { const j = await (await api(`${DRV}/${id}?fields=id,trashed`)).json(); if (!j.trashed) return id; } catch (e) {}
  }
  const q = `name='${qEsc(nome)}' and mimeType='application/vnd.google-apps.folder' and 'root' in parents and trashed=false`;
  const j = await (await api(`${DRV}?q=${encodeURIComponent(q)}&fields=files(id)`)).json();
  const nid = j.files && j.files[0] ? j.files[0].id : await criaPasta(nome, null);
  localStorage.setItem('pastaMaeId', nid); localStorage.setItem('pastaMaeNome', nome); return nid;
}
// envio retomável: guarda a URL da sessão (st.sess) e retoma do ponto em que parou; se a sessão já tinha terminado, só pega o id (sem duplicar)
const PEDACO = 2 * 1024 * 1024; // múltiplo de 256 KiB
const fimRange = r => { const m = (r.headers.get('Range') || '').match(/bytes=0-(\d+)/); return m ? +m[1] + 1 : 0; };
async function upload(meta, blob, fileId, st, salva) {
  const tam = blob.size; let pos = 0, loc = st && st.sess;
  if (loc) { try {
      const r = await fetchT(loc, { method: 'PUT', headers: { 'Content-Range': `bytes */${tam}` } }, 20000);
      if (r.status === 200 || r.status === 201) { const id = (await r.json()).id; if (st) { st.sess = null; if (salva) await salva(); } return id; }
      if (r.status === 308) pos = fimRange(r); else loc = null;
    } catch (e) { loc = null; } }
  if (!loc) {
    const ini = await api(fileId ? `${UP}/${fileId}?uploadType=resumable` : `${UP}?uploadType=resumable&fields=id`, {
      method: fileId ? 'PATCH' : 'POST', headers: { 'Content-Type': 'application/json; charset=UTF-8', 'X-Upload-Content-Type': blob.type || 'application/octet-stream', 'X-Upload-Content-Length': String(tam) },
      body: JSON.stringify(fileId ? {} : meta) });
    loc = ini.headers.get('Location'); if (!loc) throw new Error('Drive não devolveu URL de envio');
    pos = 0; if (st && tam > PEDACO) { st.sess = loc; if (salva) await salva(); }
  }
  for (;;) {
    const fim = Math.min(pos + PEDACO, tam);
    const r = await fetchT(loc, { method: 'PUT', headers: tam ? { 'Content-Range': `bytes ${pos}-${fim - 1}/${tam}` } : {}, body: blob.slice(pos, fim) }, 120000);
    if (r.status === 308) { const np = fimRange(r); pos = np > pos ? np : fim; continue; }
    if (r.status === 404 || r.status === 410) { if (st) { st.sess = null; if (salva) await salva(); } throw new Error('Sessão de envio expirou; tente de novo'); }
    if (!r.ok) throw new Error(`Envio falhou (${r.status})`);
    const id = (await r.json()).id; if (st && st.sess) { st.sess = null; if (salva && tam > PEDACO) await salva(); } return id;
  }
}
async function montaDados(o) {
  const its = (await itensDe(o.id)).sort((a, b) => a.ts.localeCompare(b.ts));
  return {
    ocorrencia: o.id, identificacao: o.rotulo || null, criada_em: o.criada, observacao: o.obs || null, comunicacao: o.com || null, hora_fato: o.hora_fato || null, responsavel: o.responsavel || cfg().responsavel, apoio: o.apoio ? o.apoio.split(';').map(x => x.trim()).filter(Boolean) : [],
    gps_local: o.gps_local || o.local_inicial || null, gerado_em: isoLocal(new Date()), app: 'coleta-dados v81', formato_dados: 3,
    amarracao: o.amarracao ? { ...o.amarracao, pontos: o.amarracao.pontos.map((p, k) => ({ ponto: 'P' + (k + 1), tipo: p.tipo, veiculo: p.veic || null, [o.amarracao.metodo === 'triangulacao' ? 'dist_A_m' : 'x_m']: p.m1 || null, [o.amarracao.metodo === 'triangulacao' ? 'dist_B_m' : 'y_m']: p.m2 || null, fotos_bloco: 'AM-P' + p.n })) } : null,
    pessoas: Object.fromEntries(Object.entries(o.pessoas || {}).filter(([, v]) => v.estado || v.destino).map(([k, v]) => [k, { estado: v.estado || null, destino: v.destino || null }])),
    municipio: o.municipio ? o.municipio + '/SC' : null, municipio_gps: o.municipio_gps || null,
    rodovia: o.br || null, km: o.km || null, sentido: o.sentido || null,
    km_sugerido_gps: (() => { const g = o.gps_local; const s = g && sugereKm(g.lat, g.lon); return s && s.dist <= 500 ? { rodovia: s.br, km: kmTxt(s.km), distancia_eixo_m: Math.round(s.dist), sentido_pelo_lado: s.dist >= Math.max(3, g.precisao_m || 10) ? s.lado : null, base: 'SNV ' + baseKm.versao } : null; })(),
    tipo: tipoDe(o), blocos: [...new Set(its.map(blocoDe).filter(Boolean))].sort(),
    legenda_blocos: 'V1 = veículo 1; V1-condutor; V1-pass1 = passageiro 1 do V1; PED1 = pedestre atropelado; CIC1 = ciclista atropelado; CAV1 = cavaleiro atropelado; OUT1 = outro envolvido; T1 = testemunha; A1 = autor; VIT1 = vítima',
    itens: its.map(i => ({ arquivo: i.nome, bloco: blocoDe(i), categoria: i.cat, descricao: CATS[i.cat] || i.cat, hora: i.ts, gps: i.gps || null, importado: !!i.importado, drive_id: i.driveId || null, ...(i.cat === 'pdf' ? { titulo: i.titulo || null, paginas: i.paginas || null, paginas_em_imagem: !!i.feito } : {}), ...(i.cat === 'pdf-pag' ? (x => ({ documento: x ? x.nome : null, pagina: i.pag }))(its.find(x => x.id === i.doc)) : {}) }))
  };
}
// resumo legível (resumo.md) na pasta da ocorrência, gerado junto com o dados.json
function nomeBloco(b) { let m;
  if ((m = b.match(/^(V\d+)-condutor$/))) return `Condutor do ${m[1]}`;
  if ((m = b.match(/^(V\d+)-pass(\d+)$/))) return `Passageiro ${romano(+m[2])} de ${m[1]}`;
  if ((m = b.match(/^V(\d+)$/))) return `Veículo V${m[1]}`;
  if ((m = b.match(/^VIT(\d+)$/))) return `Vítima ${m[1]}`;
  if ((m = b.match(/^A(\d+)$/))) return `Autor ${m[1]}`;
  if ((m = b.match(/^T(\d+)$/))) return `Testemunha ${m[1]}`;
  if ((m = b.match(/^PED(\d+)$/))) return `Pedestre atropelado ${m[1]}`;
  if ((m = b.match(/^CIC(\d+)$/))) return `Ciclista atropelado ${m[1]}`;
  if ((m = b.match(/^CAV(\d+)$/))) return `Cavaleiro atropelado ${m[1]}`;
  if ((m = b.match(/^OUT(\d+)$/))) return `Outro envolvido ${m[1]}`;
  if ((m = b.match(/^AM-P(\d+)$/))) return `Amarração, ponto ${m[1]}`;
  return b; }
function montaMd(o, d) {
  const L = [], gps = g => g ? `${g.lat}, ${g.lon} (±${g.precisao_m} m) — https://maps.google.com/?q=${g.lat},${g.lon}` : 'não marcado';
  const hh = iso => iso ? iso.slice(11, 16) : '';
  const lista = its => its.map(i => `- ${i.descricao}${i.importado ? ' (importado)' : ''} · ${hh(i.hora)} · ${i.arquivo}`);
  L.push(`# ${nomePasta(o)}`, '', `- **Tipo:** ${TIPOS[tipoDe(o)].nome}`);
  if (tipoDe(o) === 'acidente') L.push(`- **Nº da comunicação:** ${d.comunicacao || '—'}`);
  L.push(`- **Hora do fato:** ${d.hora_fato || '—'}`, `- **Registro iniciado em:** ${fmtHora(d.criada_em)}`, `- **Responsável:** ${d.responsavel || '—'}`, `- **Apoio:** ${d.apoio.length ? d.apoio.join('; ') : '—'}`, '');
  L.push('## Local', '', `- **GPS do local:** ${gps(d.gps_local)}`, `- **Município:** ${d.municipio || '—'}${d.municipio_gps && d.municipio_gps.divisa_com ? ` (GPS a ${d.municipio_gps.dist_divisa_m} m da divisa com ${d.municipio_gps.divisa_com})` : ''}`, `- **Rodovia / km / sentido:** ${[d.rodovia, d.km ? 'km ' + d.km : '', d.sentido].filter(Boolean).join(' · ') || '—'}`);
  if (d.km_sugerido_gps) L.push(`- **Sugestão pelo GPS:** ${d.km_sugerido_gps.rodovia} km ${d.km_sugerido_gps.km}${d.km_sugerido_gps.sentido_pelo_lado ? ' · ' + d.km_sugerido_gps.sentido_pelo_lado : ''} (${d.km_sugerido_gps.distancia_eixo_m} m do eixo)`);
  const gerais = d.itens.filter(i => !i.bloco && !i.categoria.startsWith('pdf')); L.push('', ...(gerais.length ? lista(gerais) : ['- Sem fotos ou áudios do local.']), '');
  const pdfs = d.itens.filter(i => i.categoria === 'pdf'); if (pdfs.length) L.push('## Documentos em PDF', '', ...pdfs.map(i => { const p = d.itens.filter(x => x.documento === i.arquivo).map(x => x.arquivo).sort(); return `- ${i.titulo || 'Sem nome'} · ${i.arquivo}` + (p.length ? ` · ${p.length} imagem(ns): ${p.join(', ')}` : ' · sem imagens'); }), '');
  const blocos = [...new Set(d.itens.map(i => i.bloco).filter(b => b && !b.startsWith('AM-')))];
  const ordem = b => [/^A\d/, /^VIT/, /^V\d/, /^PED/, /^CIC/, /^CAV/, /^OUT/, /^T\d/].findIndex(re => re.test(b));
  const raizes = [...new Set([...blocos.map(b => b.split('-')[0]), ...Object.entries(o.blocos || {}).filter(([k]) => !k.includes('-')).flatMap(([k, n]) => Array.from({ length: n }, (_, j) => k + (j + 1)))])]
    .sort((a, b) => ordem(a) - ordem(b) || a.localeCompare(b, 'pt', { numeric: true }));
  if (raizes.length) L.push(tipoDe(o) === 'acidente' ? '## Veículos e pessoas' : '## Pessoas e veículos', '');
  for (const rz of raizes) {
    L.push(`### ${nomeBloco(rz)}`);
    const subs = [rz, ...blocos.filter(b => b.startsWith(rz + '-')).sort((a, b) => (a.includes('condutor') ? -1 : 0) - (b.includes('condutor') ? -1 : 0) || a.localeCompare(b, 'pt', { numeric: true }))];
    const est = b => { const p = (d.pessoas || {})[b]; return p ? [`- **Estado:** ${p.estado || '—'}${p.destino ? ' · **Destino:** ' + p.destino : ''}`] : []; };
    for (const b of [...new Set([...subs, ...Object.keys(d.pessoas || {}).filter(k => k.startsWith(rz + '-'))])]) { const its = d.itens.filter(i => i.bloco === b); if (b !== rz) L.push('', `**${nomeBloco(b)}**`); L.push(...est(b)); L.push(...(its.length ? lista(its) : ['- Sem fotos ou áudios.'])); }
    L.push('');
  }
  if (d.amarracao && (d.amarracao.pontos.length || d.amarracao.ref || d.amarracao.gps)) { const a = d.amarracao, tri = a.metodo === 'triangulacao';
    L.push('## Amarração', '', `- **Método:** ${tri ? 'Triangulação (A e B)' : 'Coordenadas cartesianas (X, Y)'}`, `- **Referência:** ${a.ref || '—'}`);
    if (tri && a.dAB) L.push(`- **Distância A–B:** ${a.dAB} m`);
    for (const [k, v] of Object.entries(a.gps || {})) L.push(`- **GPS ${k === 'origem' ? 'do zero (0,0)' : 'do ponto ' + k}:** ${gps(v)}`);
    if (a.pontos.length) { L.push('', tri ? '| Ponto | Tipo | Veículo | Dist. A (m) | Dist. B (m) |' : '| Ponto | Tipo | Veículo | X (m) | Y (m) |', '|---|---|---|---|---|');
      a.pontos.forEach(p => L.push(`| ${p.ponto} | ${p.tipo} | ${p.veiculo || '—'} | ${(tri ? p.dist_A_m : p.x_m) || '—'} | ${(tri ? p.dist_B_m : p.y_m) || '—'} |`)); }
    const fa = d.itens.filter(i => (i.bloco || '').startsWith('AM-')); if (fa.length) L.push('', ...lista(fa));
    L.push(''); }
  const nF = d.itens.filter(i => !/^audio/.test(i.categoria) && i.categoria !== 'audio' && !i.categoria.startsWith('pdf')).length, nPag = d.itens.filter(i => i.categoria === 'pdf-pag').length;
  L.push('---', `${nF} foto(s)${pdfs.length ? `, ${pdfs.length} PDF(s)` : ''} e ${d.itens.length - nF - pdfs.length - nPag} áudio(s). Gerado em ${fmtHora(d.gerado_em)}. Dados completos em dados.json.`);
  return L.join('\n') + '\n';
}
let sincronizando = false;
// configuração pessoal (responsável e colegas): fica no celular e em config.json na pasta mãe do Drive
async function sincConfig(mae) {
  const q = `name='config.json' and '${mae}' in parents and trashed=false`;
  const j = await (await api(`${DRV}?q=${encodeURIComponent(q)}&fields=files(id)`)).json();
  const id = j.files && j.files[0] ? j.files[0].id : null;
  let rem = null; if (id) { try { rem = await (await api(`${DRV}/${id}?alt=media`)).json(); } catch (e) {} }
  const locT = +(localStorage.getItem('cfgAtualizada') || 0), remT = rem ? +(rem.atualizada || 0) : 0;
  if (rem && remT > locT) {
    localStorage.setItem('responsavel', rem.responsavel || ''); localStorage.setItem('colegas', (rem.colegas || []).join('\n'));
    localStorage.setItem('cfgAtualizada', String(remT)); return 'baixada';
  }
  if (locT > remT) {
    const c = cfg(), body = new Blob([JSON.stringify({ atualizada: locT, responsavel: c.responsavel, colegas: c.colegas }, null, 1)], { type: 'application/json' });
    await upload({ name: 'config.json', parents: [mae] }, body, id); return 'enviada';
  }
  return null;
}
let syncEstado = '';
async function sincroniza(auto) {
  if (sincronizando) return; await salvaCampos();
  if (!navigator.onLine) { if (!auto) toast('Sem sinal. Tudo continua salvo no celular.'); return; }
  sincronizando = true; const t0 = Date.now(); const b = $('#bSync'); b.disabled = true; if ($('#tSyncL')) $('#tSyncL').textContent = 'Enviando'; if (!auto) toast('Enviando ao Drive…', 60000);
  try {
    b.textContent = 'Entrando no Google…'; await pedeToken(auto);
    const mae = await pastaMae();
    { const L = JSON.parse(localStorage.getItem('lixoDrive') || '[]');
      while (L.length) { b.textContent = 'Excluindo do Drive…'; const id = L[0];
        try { await api(`${DRV}/${id}`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ trashed: true }) }); }
        catch (e) { if (!/Drive 404/.test(e.message)) throw e; }
        L.shift(); localStorage.setItem('lixoDrive', JSON.stringify(L)); } }
    b.textContent = 'Configuração…'; const sc = await sincConfig(mae); if (sc === 'baixada') toast('Lista de nomes carregada do Drive');
    const ocs = await all('ocorrencias'); let n = 0, tot = 0, falhas = 0, bytes = 0;
    for (const o of ocs) tot += (await itensDe(o.id)).filter(i => !i.enviado).length;
    for (const o of ocs) {
      const its = (await itensDe(o.id)).filter(i => !i.enviado);
      if (!its.length && !o.dadosSujos) continue;
      if (o.pastaId) { // pasta da ocorrência foi para a lixeira ou apagada no Drive: cria outra e reenvia o que ainda está inteiro no celular
        let viva = true; try { const j = await (await api(`${DRV}/${o.pastaId}?fields=trashed`)).json(); viva = !j.trashed; } catch (e) { if (/Drive 404/.test(e.message)) viva = false; else throw e; }
        if (!viva) { o.pastaId = null; await patchOc(o.id, { pastaId: null, dadosId: null, mdId: null, dadosSujos: true });
          for (const x of await itensDe(o.id)) if (!x.limpo) { x.enviado = false; x.driveId = null; x.sess = null; x.renomearDrive = false; await put('itens', x); }
          o.dadosId = o.mdId = null; o.dadosSujos = true; tot += (await itensDe(o.id)).filter(i => !i.enviado).length; } }
      its.splice(0, its.length, ...(await itensDe(o.id)).filter(i => !i.enviado));
      if (!o.pastaId) { o.pastaId = await criaPasta(nomePasta(o), mae); await patchOc(o.id, { pastaId: o.pastaId, renomear: false }); }
      else if (o.renomear) { const f = await get('ocorrencias', o.id), rv = f.rev; await api(`${DRV}/${o.pastaId}`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name: nomePasta(f) }) }); const g = await get('ocorrencias', o.id); if (g.rev === rv) await patchOc(o.id, { renomear: false }); }
      for (const it of (await itensDe(o.id)).filter(i => i.enviado && i.renomearDrive && i.driveId)) {
        try { await api(`${DRV}/${it.driveId}`, { method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ name: it.nome }) }); } catch (e) { if (!/Drive 404/.test(e.message)) throw e; }
        it.renomearDrive = false; await put('itens', it); }
      // 3 envios ao mesmo tempo (bem mais rápido com 4G); erro de login expirado para tudo no fim
      let fila = its.slice(), fatal = null;
      const um = async it => {
        b.textContent = `Enviando ${++n} de ${tot}…`;
        try { if (!(await get('itens', it.id))) return; // apagado durante o envio: não ressuscita
        const enviadoComo = it.nome;
        const grava = async () => { if (ehPdf(it)) { const a = await get('itens', it.id); if (!a) return; for (const k of ['nome', 'titulo', 'paginas', 'feito', 'falhou']) if (k in a) it[k] = a[k]; if (it.nome !== enviadoComo) it.renomearDrive = true; } await put('itens', it); };
        it.driveId = await upload({ name: it.nome, parents: [o.pastaId], description: `${blocoDe(it) ? blocoDe(it) + ' · ' : ''}${CATS[it.cat]} · ${it.ts}` + (it.gps ? ` · ${it.gps.lat},${it.gps.lon}` : '') }, it.blob, it.driveId || null, it, grava);
        it.enviado = true; bytes += it.blob ? it.blob.size : 0; await grava(); } catch (e) { if (/expirou, toque/.test(e.message)) fatal = fatal || e; else falhas++; }
      };
      await Promise.all([0, 1, 2].map(async () => { while (fila.length && !fatal) await um(fila.shift()); }));
      if (fatal) throw fatal;
      const of = await get('ocorrencias', o.id); if (!of) continue; const rv = of.rev;
      try { const dd = await montaDados(of), dados = new Blob([JSON.stringify(dd, null, 2)], { type: 'application/json' });
        const dadosId = await upload({ name: 'dados.json', parents: [o.pastaId] }, dados, of.dadosId);
        const mdId = await upload({ name: 'resumo.md', parents: [o.pastaId] }, new Blob([montaMd(of, dd)], { type: 'text/markdown' }), of.mdId);
        const g = await get('ocorrencias', o.id); await patchOc(o.id, { dadosId, mdId, dadosSujos: !g || g.rev !== rv });
      } catch (e) { if (/expirou, toque/.test(e.message)) throw e; falhas++; }
    }
    if (falhas) toast(`${n - falhas} enviado(s); ${falhas} não foi(ram) (sinal fraco?). Toque em "Enviar" de novo.`, 6000);
    else if (!auto || n) toast(n ? `Enviado ao Drive: ${n} item(ns), ${(bytes / 1048576).toFixed(1).replace('.', ',')} MB em ${Math.max(1, Math.round((Date.now() - t0) / 1000))} s ✓` : 'Tudo já estava no Drive ✓', 5000); syncEstado = 'ok'; localStorage.setItem('ultimoEnvio', isoLocal(new Date()));
    { const dl = +(localStorage.getItem('limpaDias') || 0); if (dl > 0) await liberaEspaco(dl); }
  } catch (e) { syncEstado = 'falhou'; if (!auto) toast(e.message || String(e), 5000); }
  finally { sincronizando = false; b.disabled = false; b.textContent = 'Enviar ao Drive'; if (!(auto && ocAtual)) (ocAtual ? telaOc(ocAtual.id) : telaHome()); else { atualizaBarra(); atualizaPdfs(ocAtual.id).catch(() => {}); } }
}

/* ---------- cópia no celular e ZIP ---------- */
const nomeArq = x => x.replace(/[\\/:*?"<>|]/g, '-');
function baixa(blob, nome) { const u = URL.createObjectURL(blob), a = document.createElement('a'); a.href = u; a.download = nome; a.style.display = 'none';
  document.body.append(a); a.click(); a.remove(); setTimeout(() => URL.revokeObjectURL(u), 60000); }
// iPhone/iPad: cada download abre a tela de visualização/compartilhar e interrompe a sequência; lá a cópia fica para o botão "Fotos na Galeria"
const IOS = /iPad|iPhone|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
async function copiaCel(blob, ocId, nome) { if (IOS || localStorage.getItem('copiaFoto') === '0' || !nome) return;
  try { const o = await get('ocorrencias', ocId); baixa(blob, nomeArq(`${o ? nomePasta(o) : ocId} - ${nome}`)); } catch (e) {} }
const CRCT = (() => { const t = new Uint32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
function crc32(u) { let c = 0xFFFFFFFF; for (let i = 0; i < u.length; i++) c = CRCT[(c ^ u[i]) & 255] ^ (c >>> 8); return (c ^ 0xFFFFFFFF) >>> 0; }
async function fazZip(arqs) { // ZIP sem compressão (fotos e áudios já são comprimidos)
  const enc = new TextEncoder(), loc = [], cen = []; let off = 0; const d0 = new Date();
  const T = (d0.getHours() << 11) | (d0.getMinutes() << 5) | (d0.getSeconds() >> 1), D = ((d0.getFullYear() - 1980) << 9) | ((d0.getMonth() + 1) << 5) | d0.getDate();
  for (const a of arqs) {
    const nm = enc.encode(a.nome), d = new Uint8Array(await a.blob.arrayBuffer()), c = crc32(d);
    const h = new DataView(new ArrayBuffer(30)); h.setUint32(0, 0x04034b50, true); h.setUint16(4, 20, true); h.setUint16(6, 0x0800, true);
    h.setUint16(10, T, true); h.setUint16(12, D, true); h.setUint32(14, c, true); h.setUint32(18, d.length, true); h.setUint32(22, d.length, true); h.setUint16(26, nm.length, true);
    const z = new DataView(new ArrayBuffer(46)); z.setUint32(0, 0x02014b50, true); z.setUint16(4, 20, true); z.setUint16(6, 20, true); z.setUint16(8, 0x0800, true);
    z.setUint16(12, T, true); z.setUint16(14, D, true); z.setUint32(16, c, true); z.setUint32(20, d.length, true); z.setUint32(24, d.length, true); z.setUint16(28, nm.length, true); z.setUint32(42, off, true);
    loc.push(h.buffer, nm, d); cen.push(z.buffer, nm); off += 30 + nm.length + d.length;
  }
  const tc = cen.reduce((n, x) => n + x.byteLength, 0), e = new DataView(new ArrayBuffer(22));
  e.setUint32(0, 0x06054b50, true); e.setUint16(8, arqs.length, true); e.setUint16(10, arqs.length, true); e.setUint32(12, tc, true); e.setUint32(16, off, true);
  return new Blob([...loc, ...cen, e.buffer], { type: 'application/zip' });
}
async function exportaZip() {
  if (!ocAtual) return; await salvaCampos(); const o = await get('ocorrencias', ocAtual.id); const its = await itensDe(o.id);
  const pasta = nomeArq(nomePasta(o)), ok = its.filter(i => !i.limpo), fora = its.length - ok.length;
  toast('Montando o arquivo…');
  const arqs = ok.map(i => ({ nome: `${pasta}/${i.nome}`, blob: i.blob }));
  const dd = await montaDados(o); arqs.push({ nome: `${pasta}/dados.json`, blob: new Blob([JSON.stringify(dd, null, 2)], { type: 'application/json' }) }, { nome: `${pasta}/resumo.md`, blob: new Blob([montaMd(o, dd)], { type: 'text/markdown' }) });
  baixa(await fazZip(arqs), pasta + '.zip');
  toast(`Arquivo salvo na pasta Download: ${ok.length} itens` + (fora ? ` (${fora} só no Drive)` : ''), 5000);
}
/* ---------- liberar espaço ---------- */
async function miniatura(blob) { try { const bmp = await createImageBitmap(blob); const k = Math.min(1, 480 / Math.max(bmp.width, bmp.height));
  const cv = document.createElement('canvas'); cv.width = Math.round(bmp.width * k); cv.height = Math.round(bmp.height * k); cv.getContext('2d').drawImage(bmp, 0, 0, cv.width, cv.height);
  return await new Promise(r => cv.toBlob(r, 'image/jpeg', 0.7)); } catch (e) { return null; } }
async function liberaEspaco(dias) {
  const lim = Date.now() - dias * 864e5; let n = 0;
  for (const it of await all('itens')) {
    if (!it.enviado || it.limpo || it.sess || (Date.parse(it.ts) || 0) > lim) continue;
    const nb = it.mime.startsWith('image/') ? await miniatura(it.blob) : new Blob([], { type: it.mime });
    if (!nb) continue; it.blob = nb; it.limpo = true; await put('itens', it); n++;
  }
  return n;
}
/* ---------- PIN ---------- */
async function hashPin(p) { const sal = localStorage.getItem('pinSal') || ''; const b = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(sal + ':' + p));
  return [...new Uint8Array(b)].map(x => x.toString(16).padStart(2, '0')).join(''); }
let pinErros = 0, ocultoEm = 0;
function trava() { if (!localStorage.getItem('pinHash')) return; $('#tPin').value = ''; $('#tMsg').textContent = ''; $('#trava').classList.remove('hide'); setTimeout(() => $('#tPin').focus(), 50); }
$('#tOk').onclick = async () => { const v = $('#tPin').value.trim(); if (!v) return;
  if (await hashPin(v) === localStorage.getItem('pinHash')) { pinErros = 0; $('#trava').classList.add('hide'); return; }
  pinErros++; $('#tPin').value = ''; $('#tMsg').textContent = pinErros >= 5 ? 'PIN errado. Aguarde 30 segundos.' : 'PIN errado.';
  if (pinErros >= 5) { $('#tOk').disabled = true; setTimeout(() => { $('#tOk').disabled = false; pinErros = 0; }, 30000); } };
$('#tPin').onkeydown = e => { if (e.key === 'Enter') $('#tOk').click(); };
/* ---------- câmera em sequência ---------- */
let cs = null, giroDisp = 0; // phone held sideways while the app is locked in portrait
let giroVisto = false; addEventListener('devicemotion', e => { const g = e.accelerationIncludingGravity; if (!g || g.x == null) return; giroVisto = true; const ax = Math.abs(g.x), ay = Math.abs(g.y); if (ax > 3 && ax > ay * 1.3) giroDisp = g.x > 0 ? 1 : -1; else if (ay > 3 && ay > ax * 1.3) giroDisp = 0; });
// sequência = câmera do próprio celular, aberta de novo a cada foto; entre uma e outra só aparece "2 de 4"
let seqNat = null;
async function camSequencia(id, slots, mine) {
  // toda sequência segue os quadros, com o nome de cada foto, e salva cada uma no quadro certo (veículo: frente, lat. esquerda, lat. direita, traseira)
  const ORD = ['frente', 'lateral-esquerda', 'lateral-direita', 'traseira'], pos = c => { const k = ORD.indexOf(c); return k < 0 ? 99 : k; };
  const base = slots.filter(([c]) => !ESCOLHE.has(c)).map((x, k) => [x, k]).sort((a, b) => pos(a[0][0]) - pos(b[0][0]) || a[1] - b[1]).map(([x]) => x);
  let lista = base.filter(([c]) => !mine.some(i => i.cat === c)); if (!lista.length) lista = base;
  if (!lista.length) return;
  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) return tiraFoto(lista[0][0], id);
  let st; try { st = await navigator.mediaDevices.getUserMedia({ video: { facingMode: { ideal: 'environment' }, width: { ideal: 3840 }, height: { ideal: 2160 }, aspectRatio: { ideal: 16 / 9 } }, audio: false }); }
  catch (e) { toast('Câmera negada; abrindo a câmera do celular'); return tiraFoto(lista[0][0], id); }
  cs = { st, id, lista, i: 0, ocId: ocAtual.id }; const v = $('#csV'); v.srcObject = st; $('#camSeq').classList.remove('hide'); v.play().catch(() => {}); wakeOn(); csMostra();
}
$('#stGo').onclick = () => { $('#seqTela').classList.add('hide'); if (seqNat) tiraFoto('foto', seqNat.id, 'cam', true); };
$('#stPara').onclick = () => { $('#seqTela').classList.add('hide'); seqNat = null; };
function csMostra() { const r = cs.lista[cs.i][1]; $('#csT').textContent = `${cs.i + 1} de ${cs.lista.length}`; $('#csN').textContent = r; }
function csFecha() { if (!cs) return; cs.st.getTracks().forEach(t => t.stop()); const ocId = cs.ocId; cs = null; $('#csV').srcObject = null; $('#camSeq').classList.add('hide'); wakeOff(); refaz(ocId); }
function csAvanca() { cs.i++; if (cs.i >= cs.lista.length) { toast('Sequência concluída'); csFecha(); } else csMostra(); }
$('#csX').onclick = csFecha; $('#csPula').onclick = () => cs && csAvanca();
// disparo imediato: pega o quadro na hora, avança para a próxima e salva em segundo plano (não trava o botão)
let filaFoto = Promise.resolve(), ultDisparo = 0, filaN = 0;
$('#csDisp').onclick = () => {
  const c0 = cs; if (!c0 || c0.i >= c0.lista.length || Date.now() - ultDisparo < 350) return; ultDisparo = Date.now();
  const v = $('#csV'); if (!v.videoWidth) { toast('Câmera ainda abrindo…', 1200); return; }
  // a foto é o próprio quadro da tela: o que aparece é o que fica salvo (mesmo enquadramento e mesma orientação)
  const cv = document.createElement('canvas'); cv.width = v.videoWidth; cv.height = v.videoHeight; cv.getContext('2d').drawImage(v, 0, 0, cv.width, cv.height);
  const gd = giroVisto ? giroDisp : 1; // sem sensor: assume celular deitado com o topo para a esquerda
  const [cat, r] = c0.lista[c0.i], n = c0.i + 1, tot = c0.lista.length, ocId = c0.ocId, id = c0.id;
  $('#camSeq').classList.add('flash'); setTimeout(() => $('#camSeq').classList.remove('flash'), 120); try { navigator.vibrate && navigator.vibrate(30); } catch (e) {}
  c0.i++; if (c0.i >= tot) { toast('Sequência concluída'); csFecha(); } else csMostra();
  filaN++; filaFoto = filaFoto.then(async () => {
    let blob = await new Promise(res => cv.toBlob(res, 'image/jpeg', 0.92));
    if (gd && cv.height > cv.width) { const g = await gira90(blob, -gd); if (g) blob = g; }
    const b = await comprime(blob), nm = await novoItem(cat, b, b.type || 'image/jpeg', 'jpg', null, id, { ocId }); copiaCel(b, ocId, nm);
    if (cs) toast(`Salva ${n} de ${tot}${r ? ' · ' + r : ''}`, 1000); else refaz(ocId);
  }).catch(() => toast('Não foi possível salvar a foto ' + n)).finally(() => { filaN--; tentaReload(); });
};

/* ---------- eventos ---------- */
$('#bZip').onclick = exportaZip;
$('#bInicio').onclick = () => $('#bBack').click();
document.querySelectorAll('#abas button').forEach(b => b.onclick = () => { if (b.dataset.a === 'enviar') { if (!sincronizando) sincroniza(false); return; } if (!ocAtual) return; $('#toast').style.display = 'none'; abaAtual[ocAtual.id] = b.dataset.a; mostraAba(ocAtual.id); scrollTo(0, 0); });
$('#bFotosCel').onclick = async () => { if (!ocAtual) return; const o = await get('ocorrencias', ocAtual.id);
  const fs = (await itensDe(o.id)).filter(i => i.mime.startsWith('image/') && !i.limpo && !i.importado);
  if (!fs.length) return toast('Nenhuma foto tirada pelo app nesta ocorrência');
  if (IOS) { const files = fs.map(i => new File([i.blob], nomeArq(`${nomePasta(o)} - ${i.nome}`), { type: i.mime }));
    if (navigator.canShare && navigator.canShare({ files })) { try { await navigator.share({ files }); } catch (e) {} return; } }
  if (!await confirma(`Salvar ${fs.length} foto(s) na pasta Download do celular?\nElas aparecem na Galeria. O Chrome mostra um aviso de download para cada uma.`, 'Salvar', 'Cancelar')) return;
  for (const i of fs) { baixa(i.blob, nomeArq(`${nomePasta(o)} - ${i.nome}`)); await new Promise(r => setTimeout(r, 400)); }
  toast(`${fs.length} foto(s) salvas na pasta Download`, 4000); };
$('#bNovaAc').onclick = () => novaOc('acidente');
$('#bNovaBop').onclick = () => novaOc('bop');
$('#bGpsLocal').onclick = marcaGpsLocal;
$('#bBack').onclick = async () => { if (gravando) gravando.rec.stop(); await salvaCampos();
  if (ocAtual) { const o = await get('ocorrencias', ocAtual.id); if (o) { const fl = faltando(o, await itensDe(o.id));
    if (fl.length) toast(`Atenção, fotos faltando: ${fl.map(x => x.id + ' (' + x.f.length + ')').join(', ')}`, 4500); } }
  telaHome(); };
$('#iRot').onchange = salvaCampos; $('#iObs').onchange = salvaCampos; $('#iBr').onchange = salvaCampos; $('#iKm').onchange = salvaCampos; $('#iSent').onchange = salvaCampos;  $('#iCom').onchange = salvaCampos; $('#iHora').onchange = salvaCampos; $('#iMun').onchange = salvaCampos;
let tCom = null; $('#iCom').addEventListener('input', () => { clearTimeout(tCom); tCom = setTimeout(salvaCampos, 500); });
$('#iHora').addEventListener('input', () => { const d = $('#iHora').value.replace(/\D/g, '').slice(0, 4); $('#iHora').value = d.length > 2 ? d.slice(0, 2) + ':' + d.slice(2) : d;
  if (d.length === 4) { if (+d.slice(0, 2) > 23 || +d.slice(2) > 59) { toast('Hora inválida'); return; } salvaCampos(); } });
$('#bHoraAgora').onclick = () => { const d = new Date(); $('#iHora').value = `${pad(d.getHours())}:${pad(d.getMinutes())}`; salvaCampos(); };
$('#bHoraLimpa').onclick = () => { $('#iHora').value = ''; salvaCampos(); };
$('#iCom').addEventListener('paste', () => setTimeout(() => { $('#iCom').value = limpaCom($('#iCom').value); salvaCampos(); }, 0));
$('#bColaCom').onclick = async () => { try { const t = await navigator.clipboard.readText(); const c = limpaCom(t); if (!c) return toast('Nada para colar');
  $('#iCom').value = c; await salvaCampos(); toast('Comunicação ' + c); } catch (e) { toast('Toque e segure no campo e escolha "Colar"'); } };
$('#bSync').onclick = () => sincroniza(false);
$('#bCfg').onclick = () => { if (IOS) { $('#cCopia').checked = false; $('#cCopia').disabled = true; $('#cCopia').parentElement.lastChild.textContent = ' No iPhone a cópia automática fica desligada (abriria uma tela a cada foto). Use "Fotos na Galeria" na aba Equipe.'; } (navigator.storage && navigator.storage.persisted ? navigator.storage.persisted() : Promise.resolve(false)).then(p => { $('#cArm').textContent = p ? 'Armazenamento do celular: protegido ✓' : 'Armazenamento do celular: NÃO protegido. Instale o app na tela inicial e sincronize sempre.'; }); $('#cBaseInfo').textContent = baseKm ? `Base de km: SNV ${baseKm.versao}, baixada em ${fmtHora(baseKm.baixada)}` : 'Base de km ainda não baixada'; const c = cfg(); $('#cId').value = c.clientId; $('#cCopia').checked = localStorage.getItem('copiaFoto') !== '0'; $('#cLimpa').value = localStorage.getItem('limpaDias') || '0'; $('#cPin').value = ''; $('#cPinInfo').textContent = localStorage.getItem('pinHash') ? 'PIN ativo. Digite outro para trocar.' : 'Sem PIN.'; $('#cPinOff').classList.toggle('hide', !localStorage.getItem('pinHash')); $('#cPasta').value = c.pastaMae; { const [rn, rm] = separa(c.responsavel); $('#cRespN').value = rn; $('#cRespM').value = rm; } const L = $('#cLista'); L.textContent = ''; c.colegas.forEach(x => L.append(linhaPessoa(...separa(x)))); if (!c.colegas.length) L.append(linhaPessoa()); $('#mCfg').classList.add('show'); };
$('#cAddPes').onclick = () => { const d = linhaPessoa(); $('#cLista').append(d); d.querySelector('input').focus(); };
$('#cFecha').onclick = () => $('#mCfg').classList.remove('show');
$('#cPinOff').onclick = () => { localStorage.removeItem('pinHash'); localStorage.removeItem('pinSal'); $('#cPinInfo').textContent = 'PIN retirado.'; $('#cPinOff').classList.add('hide'); };
$('#cLibera').onclick = async () => { if (!await confirma('Liberar espaço agora?\n\nFotos e áudios JÁ ENVIADOS ao Drive ficam só como miniatura no celular. O que não foi enviado não é tocado.')) return; const n = await liberaEspaco(0); toast(n ? `${n} item(ns) reduzidos a miniatura` : 'Nada para liberar'); if (ocAtual) telaOc(ocAtual.id); };
$('#cBase').onclick = () => { $('#mCfg').classList.remove('show'); baixaBaseKm(false); };
$('#cSalva').onclick = async () => {
  const pin = $('#cPin').value.trim(); if (pin && !/^\d{4,8}$/.test(pin)) return toast('O PIN deve ter de 4 a 8 números');
  if (pin) { localStorage.setItem('pinSal', [...crypto.getRandomValues(new Uint8Array(8))].map(x => x.toString(16)).join('')); localStorage.setItem('pinHash', await hashPin(pin)); }
  localStorage.setItem('copiaFoto', $('#cCopia').checked ? '1' : '0'); localStorage.setItem('limpaDias', $('#cLimpa').value);
  const id = $('#cId').value.trim(), p = $('#cPasta').value.trim();
  if (id) localStorage.setItem('clientId', id); if (p) localStorage.setItem('pastaMae', p); localStorage.setItem('responsavel', [$('#cRespN').value.trim(), $('#cRespM').value.trim()].filter(Boolean).join(' '));
  const col = [...new Set([...document.querySelectorAll('#cLista .pesl')].map(d => [d.querySelector('.pn').value.trim(), d.querySelector('.pm').value.replace(/\D/g, '')].filter(Boolean).join(' ')).filter(Boolean))];
  localStorage.setItem('colegas', col.join('\n')); localStorage.setItem('cfgAtualizada', String(Date.now())); if (ocAtual) telaOc(ocAtual.id);
  $('#mCfg').classList.remove('show'); toast('Configuração salva');
};
addEventListener('online', () => { atualizaBarra(); retomaConversoes().catch(() => {}); sincroniza(true); }); addEventListener('offline', atualizaBarra);
document.addEventListener('visibilitychange', () => { if (document.hidden) { ocultoEm = Date.now(); salvaCampos(); if (cs) csFecha(); } else { if (ocultoEm && Date.now() - ocultoEm > 5 * 60000) trava(); sincroniza(true); } });

(async () => {
  trava();
  try { db = await openDB(); } catch (e) { toast('Armazenamento do celular indisponível', 8000); return; }
  try { await migraDB(); } catch (e) {}
  try { await recuperaAudio(); } catch (e) {}
  if (!localStorage.getItem('md1')) { try { for (const o of await all('ocorrencias')) if (o.pastaId && !o.mdId) { o.dadosSujos = true; await put('ocorrencias', o); } localStorage.setItem('md1', '1'); } catch (e) {} }
  try { navigator.storage && navigator.storage.persist && await navigator.storage.persist(); } catch (e) {}
  if ('serviceWorker' in navigator) {
    const tinha = !!navigator.serviceWorker.controller;
    navigator.serviceWorker.register('sw.js').then(r => r.update()).catch(() => {});
    navigator.serviceWorker.addEventListener('controllerchange', () => { if (tinha) { pendeReload = true; tentaReload(); } });
  }
  retomaConversoes().catch(() => {});
  await carregaBaseKm(); if (!baseKm || Date.now() - Date.parse(baseKm.baixada) > 90 * 864e5) baixaBaseKm(true);
  if (location.hash.startsWith('#cfg=')) { try {
      const c = JSON.parse(decodeURIComponent(escape(atob(location.hash.slice(5).replace(/-/g, '+').replace(/_/g, '/')))));
      history.replaceState(null, '', location.pathname);
      if (await confirma(`Importar configuração?\nResponsável: ${c.responsavel || '—'}\nColegas: ${(c.colegas || []).length}`)) {
        if (c.responsavel) localStorage.setItem('responsavel', c.responsavel);
        localStorage.setItem('colegas', [...new Set([...cfg().colegas, ...(c.colegas || [])])].join('\n')); // soma à lista do celular, não apaga ninguém
        localStorage.setItem('cfgAtualizada', String(Date.now())); toast('Configuração importada. Ela vai para o Drive na próxima sincronização.', 5000);
      } } catch (e) { toast('Link de configuração inválido'); } }
  setTimeout(() => sincroniza(true), 2000);
  let ab = null; try { ab = localStorage.getItem('ocAberta'); } catch (e) {}
  if (ab && await get('ocorrencias', ab)) telaOc(ab); else telaHome();
})();
}
