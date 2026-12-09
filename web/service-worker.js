const CACHE_NAME = "moksha-vriksha-pwa-v8";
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
self.addEventListener("fetch", (event) => {
  const requestUrl = new URL(event.request.url);
  if (event.request.method !== "GET" || requestUrl.origin !== self.location.origin) return;

  if (event.request.mode === "navigate") {
    event.respondWith(fetch(event.request).then((response) => {
      if (response.ok) event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.put("/index.html", response.clone())));
      return response;
    }).catch(() => caches.match("/index.html")));
    return;
  }

  // Prefer current deployed assets; retain the cached copy as the offline fallback.
  event.respondWith(fetch(event.request).then((response) => {
    if (response.ok) {
      event.waitUntil(caches.open(CACHE_NAME).then((cache) => cache.put(event.request, response.clone())));
    }
    return response;
  }).catch(() => caches.match(event.request)));
});
