# Moksha Vriksha

Repository contains the existing native Android application (`app/`) and a separate Progressive Web App foundation (`web/`).

## Local checks
- Android: `./gradlew testDebugUnitTest assembleDebug`
- PWA: validate that `web/manifest.webmanifest` is valid JSON and that the static PWA files are present.

## PWA preview
Serve the `web/` directory from an HTTP server (service workers do not work from `file://`). For example, from the repository root:
`python3 -m http.server 8080 --directory web`
Then open `http://localhost:8080`.

## Important
The PWA currently provides an installable/offline-capable shell, not parity with the Android app. Feature parity, shared Firebase integration, authentication, donation verification, receipts, admin settings, and final branding assets require separate implementation and testing. Do not treat a client-side UPI response as payment verification.
