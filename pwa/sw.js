const CACHE_NAME = 'sheru-bhai-empire-v2';
const ASSETS = [
  './',
  './index.html',
  './styles.css',
  './audio.js',
  './data.js',
  './world.js',
  './game.js',
  './manifest.json',
  './assets/lobby.jpg',
  './assets/action.jpg',
  './assets/auction.jpg',
  './assets/palace.jpg',
  './assets/sheru_suv.jpg',
  './assets/sheru_walk.jpg',
  './assets/avatar.jpg',
  './assets/icon-192.png',
  './assets/icon-512.png'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(ASSETS)).catch(() => {})
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k))
      )
    )
  );
  self.clients.claim();
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  event.respondWith(
    caches.match(event.request).then((cached) => {
      if (cached) return cached;
      return fetch(event.request)
        .then((res) => {
          if (res && res.status === 200 && res.type === 'basic') {
            const copy = res.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy)).catch(() => {});
          }
          return res;
        })
        .catch(() => cached);
    })
  );
});
