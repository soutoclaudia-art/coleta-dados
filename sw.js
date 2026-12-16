const CACHE = 'coleta-dados-v77';
const SHELL = ['./', 'index.html', 'app.js', 'config.js', 'manifest.webmanifest', 'icons/icon-192.png', 'icons/icon-512.png', 'municipios-sc.json'];
self.addEventListener('install', e => { e.waitUntil(caches.open(CACHE).then(c => c.addAll(SHELL.map(u => new Request(u, { cache: 'reload' }))))); self.skipWaiting(); });
self.addEventListener('activate', e => { e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k))))); self.clients.claim(); });
self.addEventListener('fetch', e => {
  const u = new URL(e.request.url);
  if (e.request.method !== 'GET' || u.origin !== location.origin) return; // Google/Drive vão direto à rede
  // rede primeiro (pega atualizações), mas com sinal fraco não espera mais de 3 s: usa a cópia guardada no celular
  const rede = fetch(e.request, { cache: 'no-cache' }).then(r => { if (r.ok) { const c = r.clone(); return caches.open(CACHE).then(ca => ca.put(e.request, c)).then(() => r); } return r; });
  e.waitUntil(rede.catch(() => {}));
  e.respondWith(caches.match(e.request, { ignoreSearch: true }).then(guardada => {
    if (!guardada) return rede.catch(() => caches.match('index.html'));
    return Promise.race([rede.then(r => r.ok ? r : guardada).catch(() => guardada), new Promise(res => setTimeout(() => res(guardada), 3000))]);
  }));
});
