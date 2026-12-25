// Hors ligne : l'app est gardée en entier à l'installation. Version et liste des fichiers sont remplies par la tâche `site`.
const CACHE = 'cartel-app-__VERSION__';
const FILES = [/*__FILES__*/];

self.addEventListener('install', event => {
  event.waitUntil(caches.open(CACHE)
    .then(cache => cache.addAll(FILES.map(url => new Request(url, { cache: 'reload' }))))
    .then(() => self.skipWaiting()));
});

self.addEventListener('activate', event => {
  event.waitUntil(caches.keys()
    .then(keys => Promise.all(keys.filter(k => k.startsWith('cartel-app-') && k !== CACHE).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});

self.addEventListener('fetch', event => {
  const url = new URL(event.request.url);
  if (event.request.method !== 'GET' || url.origin !== location.origin) return;
  // Les packs ont leur propre cache, géré par l'app : ici, toujours le réseau.
  if (url.href.startsWith(new URL('./packs/', registration.scope).href)) return;
  event.respondWith((async () => {
    const cache = await caches.open(CACHE);
    const target = event.request.mode === 'navigate' ? new URL('./index.html', registration.scope).href : event.request;
    const cached = await cache.match(target, { ignoreSearch: true });
    if (cached) return cached;
    const response = await fetch(event.request);
    if (response.ok) await cache.put(event.request, response.clone());
    return response;
  })());
});
