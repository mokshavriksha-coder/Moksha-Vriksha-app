# Moksha Vriksha PWA

The PWA is a Firebase-connected web client served from the `web/` directory. Serve it over HTTPS in production or localhost for development; service workers do not run from `file://`.

## Current implementation status

| Area | Status |
| --- | --- |
| Kannada-first page, English toggle, responsive shell | Implemented; visual and accessibility QA still required |
| Web app manifest, SVG app icon, install guidance | Implemented; verify installation on target browsers/devices |
| Service-worker app-shell caching and offline navigation fallback | Implemented; real-browser offline QA still required |
| Firebase web app configuration and Google sign-in | Client integration implemented; verify authorised Hosting domain and live sign-in |
| Donor history | Signed-in PWA reads the current user's donation subcollection |
| Donor receipt preferences | Donors can set receipt opt-in, receipt-name and hide-details preferences on unverified records; Firestore rules must be deployed and tested against the same Firebase project |
| Published trust details | Read-only display of the published `matha_config/main` fields |
| Events and Guruji blessings | Published event announcements and blessing audio are displayed to signed-in users |
| Hostel progress | Published hostel progress updates and available progress photos are displayed to signed-in users |
| Material requirements and offers | Active requirements are displayed; signed-in devotees can submit a material-offer enquiry under `material_pledges` |
| Admin review queue | Read-only queue for authorised admins; it displays receipt preferences but cannot verify payments or issue receipts |
| Automated checks | Node source-level smoke tests and Android build/unit tests run in GitHub Actions |
| Real-browser/device QA | Not yet completed |
| Live donation creation/payment initiation | Not implemented in this PWA |
| Trusted payment verification and official receipt numbering/issuance | Not implemented; must be handled by a trusted backend/admin process |
| Admin editing of trust settings or donation records | Not implemented in this PWA |

## Important payment and privacy boundaries

- A UPI app return, client-side status, screenshot or donor statement is not proof of payment.
- The PWA does not create monetary donation records, mark payments verified, allocate receipt numbers or issue official receipts. Material-offer enquiries are separate from monetary donations and do not confirm that goods have been received.
- Receipt preferences are donor instructions, not proof of payment or a generated receipt.
- The hide-details preference is respected in the PWA's admin queue when displaying the requested receipt name. It does not replace a reviewed privacy and receipt-handling policy.
- Do not publish trust details until the trust has confirmed the exact wording and publication approval.
- Firebase web configuration identifies the project; never place service-account credentials or private keys in this directory.
- Before enabling donation writes, review deployed Firestore rules, privacy notices, consent, retention, admin access, payment reconciliation and operational ownership.

## Firebase Hosting configuration

The repository's `firebase.json` serves the static PWA from `web/` and sets revalidation headers for the HTML, JavaScript, stylesheet, manifest and service-worker script. The `.firebaserc` default project is the Firebase project registered for this PWA.

After reviewing the Firebase project, Hosting configuration and approved content, a maintainer can deploy only Hosting from the repository root:

```sh
firebase deploy --only hosting --project gen-lang-client-0934581569
```

This command has **not** been run. No site has been published by this change. Before the first live sign-in test, add the actual Hosting domain shown by Firebase to Firebase Authentication's authorised domains. If a custom domain is configured later, add that exact domain too. Do not guess a Hosting URL or domain in advance.

## Local preview

From the repository root:

```sh
python3 -m http.server 8080 --directory web
```

Then open `http://localhost:8080`. Firebase authentication and Firestore require network access and the configured Firebase project.

## Automated checks

```sh
node --test web/tests/pwa-smoke.test.js
```

Or from the repository root:

```sh
bash scripts/verify.sh --pwa-only
```

For Android checks (with Gradle 9.3.1 available), run `bash scripts/verify.sh --android-only`.

These are source-level checks. They do not prove live Firebase authorization, installability, offline behavior, accessibility or payment correctness.

## Manual release-readiness checklist

Run over HTTPS (or localhost where supported) in a fresh browser profile and on representative Android/mobile and desktop browsers:

1. Confirm the initial language is Kannada; switch to English and back and verify all visible content updates.
2. Sign in and sign out with the intended Google account; verify the authorised domain and popup behavior.
3. Confirm a normal donor sees only their own donation history and can update receipt preferences only while a donation is unverified.
4. Confirm an unauthorised account cannot access the admin review queue; confirm the approved admin account can read it.
5. Confirm the admin queue does not show a receipt name when the donor selected hide-details.
6. Confirm trust information appears only when `trustDetailsPublished` is true and matches the approved trust wording.
7. Install the app where the browser offers installation; verify its icon, launch behavior and display mode.
8. Load once online, switch the browser offline and reload; confirm the cached shell appears. Restore connectivity and confirm recovery.
9. Test keyboard-only navigation, screen-reader labels, narrow mobile viewports and browser-console errors.
10. Test Firestore rules against the actual deployed Firebase project before relying on any account or data behavior.

A passing CI run does not replace these live checks. Do not describe the PWA as production-ready until they are completed and the payment/receipt workflow is separately approved and implemented.
