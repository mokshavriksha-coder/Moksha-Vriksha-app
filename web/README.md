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

## Manual release-readiness checks

Run these checks in a browser after serving the PWA over HTTPS (or localhost):

1. Open the page in a fresh browser profile and confirm the initial language is Kannada.
2. Switch to English and back to Kannada; verify the page language and all visible bilingual content change together.
3. Use the browser's install option when available; confirm the installed app opens to the same page.
4. Load the page once online, then use the browser's offline mode and reload. Confirm the cached shell appears and no blank page is shown.
5. Restore connectivity and reload; confirm the page recovers normally.
6. Inspect the browser console for service-worker registration, asset, or accessibility errors.
7. Test keyboard-only navigation and a narrow mobile viewport; confirm controls remain reachable and text does not overflow.

These are manual checks, not automated browser coverage. The current smoke tests validate source structure and selected safeguards; they do not prove browser installability, offline behavior, or accessibility in real browsers.

## Before enabling live features

Keep donation flows, donor records, receipt generation, admin editing, authentication, and Firebase rules disabled until the data model, authorization boundaries, privacy notices, payment verification path, and operational ownership have been reviewed and approved. A client-side UPI return or success screen must not be treated as verified payment evidence.
