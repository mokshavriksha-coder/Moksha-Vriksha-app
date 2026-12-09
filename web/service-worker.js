const CACHE_NAME = "moksha-vriksha-pwa-v9";
const APP_SHELL = ["/", "/index.html", "/styles.css", "/app.js", "/firebase-config.js", "/manifest.webmanifest", "/icon.svg"];

self.addEventListener("install", (event) => {
  event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.addAll(APP_SHELL)));
  self.skipWaiting();
});
self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) => Promise.all(keys.filter((key) => key.startsWith("moksha-vriksha-pwa-") && key !== CACHE_NAME).map((key) => caches.delete(key))))
  );
  self.clients.claim();
});

async function networkFirst(request, fallbackKey) {
  try {
    const response = await fetch(request);
    if (response.ok) {
      try {
        const cache = await caches.open(CACHE_NAME);
        await cache.put(fallbackKey, response.clone());
      } catch (cacheError) {
        // A cache write failure must not discard a valid network response.
        console.warn("PWA cache update failed:", cacheError);
      }
    }
    return response;
  } catch {
    return (await caches.match(fallbackKey)) || Response.error();
  }
}

self.addEventListener("fetch", (event) => {
  const requestUrl = new URL(event.request.url);
  if (event.request.method !== "GET" || requestUrl.origin !== self.location.origin) return;

  if (event.request.mode === "navigate") {
    event.respondWith(networkFirst(event.request, "/index.html"));
    return;
  }

  // Prefer current deployed assets; keep a cached copy for offline use.
  event.respondWith(networkFirst(event.request, event.request));
});
