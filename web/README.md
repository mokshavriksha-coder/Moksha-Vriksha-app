# PWA

This is a static installable/offline-capable shell. Serve it over HTTPS in production or localhost for development; service workers do not run from `file://`.

## Local preview
From the repository root:
`python3 -m http.server 8080 --directory web`
Then open `http://localhost:8080`.

## Checks
Run `node --test web/tests/pwa-smoke.test.js`.

## Current boundary
No live donor data, Firebase client configuration, payment initiation, payment verification, receipts, or admin editing are included. Those require an approved shared-data/auth design and security review before implementation.
