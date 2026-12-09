# PWA

This is a static installable/offline-capable shell. Serve it over HTTPS in production or localhost for development; service workers do not run from `file://`.

## Current status

**Foundation stage — not production complete.**

| Area | Status |
| --- | --- |
| Static app shell, Kannada-first and English toggle | Implemented; source-level smoke tests pass |
| Web app manifest and icon | Implemented; verify installability in target browsers |
| Same-origin GET service-worker caching and offline shell fallback | Implemented; requires real-browser offline testing |
| Automated source smoke tests | 10 tests passed in the latest reported PWA CI run |
| Browser/device QA and accessibility verification | Not yet completed |
| Approved trust content and verified donation details | Awaiting confirmation |
| Live payment initiation and server-side payment verification | Not implemented; review required |
| Donor records, receipts, admin editing, authentication/shared data | Not implemented; design and security review required |

A passing source smoke test does not establish production readiness or prove browser installability, offline behavior, or accessibility.

## Local preview

From the repository root:
`python3 -m http.server 8080 --directory web`

Then open `http://localhost:8080`.

## Checks

Run `node --test web/tests/pwa-smoke.test.js`, or from the repository root run `bash scripts/verify.sh --pwa-only`.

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
