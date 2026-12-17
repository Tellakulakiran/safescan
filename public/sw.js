const CACHE_NAME = 'safescan-v4';
const PRECACHE_ASSETS = [
  '/',
  '/create',
  '/manifest.json',
];

// Install: pre-cache fresh mobile app shell (bypass HTTP cache so old desktop pages cannot stick)
self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) =>
      Promise.all(
        PRECACHE_ASSETS.map((url) =>
          fetch(new Request(url, { cache: 'reload' }))
            .then((res) => (res && res.ok ? cache.put(url, res) : null))
            .catch(() => null)
        )
      )
    )
  );
  self.skipWaiting();
});

// Activate: purge all legacy caches (including safescan-v2) immediately
self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((cacheNames) =>
      Promise.all(
        cacheNames
          .filter((name) => name !== CACHE_NAME)
          .map((name) => caches.delete(name))
      )
    ).then(() => self.clients.claim())
  );
});

// Fetch: routing strategies
self.addEventListener('fetch', (event) => {
  const { request } = event;
  const url = new URL(request.url);

  // Only handle same-origin GET requests
  if (url.origin !== location.origin || request.method !== 'GET') return;

  // Never serve stale /sw.js
  if (url.pathname === '/sw.js') return;

  // Always network-first (no-store) for HTML/RSC page navigations so stale layouts are never trapped
  if (request.mode === 'navigate' || url.pathname === '/' || url.pathname === '/create' || url.pathname.startsWith('/p/')) {
    event.respondWith(networkFirst(request));
    return;
  }

  // Cache-first for fingerprinted static chunks & icons
  if (isStaticAsset(url.pathname)) {
    event.respondWith(cacheFirst(request));
    return;
  }

  event.respondWith(networkFirst(request));
});

// Network-first strategy: try fresh network, cache response, fall back only when offline
async function networkFirst(request) {
  try {
    const fetchReq = request.mode === 'navigate'
      ? new Request(request, { cache: 'no-store' })
      : request;
    const networkResponse = await fetch(fetchReq);
    if (networkResponse.ok) {
      const cache = await caches.open(CACHE_NAME);
      cache.put(request, networkResponse.clone());
    }
    return networkResponse;
  } catch (error) {
    const cachedResponse = await caches.match(request);
    if (cachedResponse) {
      return cachedResponse;
    }
    return new Response('Offline — please check your connection.', {
      status: 503,
      statusText: 'Service Unavailable',
      headers: new Headers({ 'Content-Type': 'text/plain' }),
    });
  }
}

// Cache-first strategy: serve from cache, fall back to network
async function cacheFirst(request) {
  const cachedResponse = await caches.match(request);
  if (cachedResponse) {
    return cachedResponse;
  }
  try {
    const networkResponse = await fetch(request);
    if (networkResponse.ok) {
      const cache = await caches.open(CACHE_NAME);
      cache.put(request, networkResponse.clone());
    }
    return networkResponse;
  } catch (error) {
    return new Response('Offline', {
      status: 503,
      headers: new Headers({ 'Content-Type': 'text/plain' }),
    });
  }
}

// Check if a path is a static asset
function isStaticAsset(pathname) {
  return /\.(css|js|woff2?|ttf|eot|otf|png|jpg|jpeg|gif|svg|webp|ico|avif)$/i.test(pathname)
    || pathname.startsWith('/_next/static/');
}
