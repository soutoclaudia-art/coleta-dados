// Envio ao Drive (Google simulado): falha isolada, pasta na lixeira, comunicação colada, girar miniatura. Servidor local na porta 8786.
const { chromium } = require('playwright');
const ok=(c,m)=>console.log((c?'OK   ':'FALHA ')+m);
(async()=>{ const b=await chromium.launch({executablePath:process.env.CHROME||undefined}); const ctx=await b.newContext({viewport:{width:390,height:844},permissions:['geolocation'],geolocation:{latitude:-27.645,longitude:-48.667,accuracy:6}}); const p=await ctx.newPage();
 const errs=[]; p.on('pageerror',e=>errs.push(e.message));
 await ctx.route('https://accounts.google.com/gsi/client', r=>r.fulfill({contentType:'text/javascript',body:'window.google={accounts:{oauth2:{initTokenClient:o=>({requestAccessToken:()=>setTimeout(()=>o.callback({access_token:"T",expires_in:3600}),10)})}}};'}));
 await ctx.route('https://servicos.dnit.gov.br/**', r=>r.abort());
 const H={'Access-Control-Allow-Origin':'*','Access-Control-Expose-Headers':'Location, Range'}; let nid=0; const nomes={}, enviados=[], pastas=[]; let lixo=false, falha='V1_traseira';
 await ctx.route('https://www.googleapis.com/**', async r=>{ const u=r.request().url(), m=r.request().method();
   if (u.includes('/upload/') && (m==='POST'||m==='PATCH')) { const k='n'+(++nid); let nm=''; try{nm=JSON.parse(r.request().postData()||'{}').name||u}catch(e){} nomes[k]=nm; return r.fulfill({status:200,headers:{...H,Location:'https://www.googleapis.com/upload/sess/'+k},body:''}); }
   if (u.includes('/upload/sess/')) { const k=u.split('/').pop(); if (falha && (nomes[k]||'').startsWith(falha)) return r.fulfill({status:500,headers:H,body:'x'}); enviados.push(nomes[k]); return r.fulfill({status:200,contentType:'application/json',headers:H,body:JSON.stringify({id:'f'+(++nid)})}); }
   if (u.includes('/files?q=')) return r.fulfill({status:200,contentType:'application/json',headers:H,body:'{"files":[]}'});
   if (u.includes('fields=trashed')) return r.fulfill({status:200,contentType:'application/json',headers:H,body:JSON.stringify({trashed: lixo && !u.includes('/mae')})});
   if (m==='POST' && /\/files(\?fields=id)?$/.test(u)) { const j=JSON.parse(r.request().postData()); const id=(j.parents?'p':'mae')+(++nid); pastas.push(j.name); return r.fulfill({status:200,contentType:'application/json',headers:H,body:JSON.stringify({id})}); }
   return r.fulfill({status:200,contentType:'application/json',headers:H,body:JSON.stringify({id:'d'+(++nid)})}); });
 const F=require('path').join(__dirname,'fixtures','foto.jpg');
 await p.goto('http://localhost:8786/'); await p.waitForTimeout(1200);
 // 6. comunicação
 ok(await p.evaluate(()=>limpaCom('Comunicação nº 26072630B01, tel 48999998888, CPF 12345678901'))==='26072630B01','6 colar texto pega a comunicação, não telefone/CPF');
 ok(await p.evaluate(()=>limpaCom('2607b1487'))==='2607B1487','6 número digitado continua igual');
 await p.click('#bNovaAc'); await p.waitForTimeout(800);
 await p.click('#abas [data-a="veic"]');
 await p.click('.veic .slotw >> nth=0 >> .slot'); await p.setInputFiles('#fCam',F); await p.waitForTimeout(900);
 await p.click('.veic .slotw >> nth=1 >> .slot'); await p.setInputFiles('#fCam',F); await p.waitForTimeout(900);
 await p.click('.veic .slotw >> nth=2 >> .slot'); await p.setInputFiles('#fCam',F); await p.waitForTimeout(900);
 await p.evaluate(()=>localStorage.setItem('jaEntrou','1')); await p.click(await p.isVisible('#bSync') ? '#bSync' : '#tSync'); await p.waitForTimeout(4000);
 const t1=await p.textContent('#toast');
 ok(enviados.some(x=>x.startsWith('V1_frente'))&&enviados.some(x=>x.startsWith('V1_lateral'))&&enviados.includes('dados.json')&&enviados.includes('resumo.md'),'2 falha da traseira não trava o resto nem o dados.json/resumo.md');
 ok(/não foi/.test(t1),'2 aviso de falha: '+t1);
 falha=null; await p.click(await p.isVisible('#bSync') ? '#bSync' : '#tSync'); await p.waitForTimeout(3000);
 ok(enviados.some(x=>x.startsWith('V1_traseira')),'2 traseira vai na tentativa seguinte');
 // 3. pasta na lixeira
 const antes=enviados.length; lixo=true; await p.click('.veic .slotw >> nth=3 >> .slot'); await p.setInputFiles('#fCam',F); await p.waitForTimeout(900);
 await p.click(await p.isVisible('#bSync') ? '#bSync' : '#tSync'); await p.waitForTimeout(4000); lixo=false;
 const novos=enviados.slice(antes);
 ok(pastas.filter(x=>x.startsWith('ACIDENTE')).length===2 && novos.filter(x=>/^V1_/.test(x)).length===4,'3 pasta na lixeira: cria outra e reenvia as 4 fotos ('+novos.join(',')+')');
 // 1. girar com miniatura
 await p.evaluate(()=>new Promise(res=>{const q=indexedDB.open('coleta-campo');q.onsuccess=()=>{const w=q.result.transaction('itens','readwrite');const s=w.objectStore('itens');const g=s.getAll();g.onsuccess=()=>g.result.forEach(i=>{i.limpo=true;s.put(i)});w.oncomplete=res}}));
 await p.reload(); await p.waitForTimeout(1500); await p.click('#abas [data-a="veic"]').catch(()=>{}); await p.waitForTimeout(300);
 await p.click('.veic .slotw >> nth=0 >> .slot'); await p.waitForTimeout(600);
 ok(!(await p.isVisible('#itBody button:has-text("Girar")')) && /miniatura/.test(await p.textContent('#itBody')),'1 foto com espaço liberado não tem "Girar"');
 console.log('ERR',errs); await b.close();})();
