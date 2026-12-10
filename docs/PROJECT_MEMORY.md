# Moksha Vriksha — Project Memory

Last updated: 2026-12-10

## Product and distribution
- Repository: `mokshavriksha-coder/Moksha-Vriksha-app`.
- Product includes a native Android app in `app/` and a Firebase-connected PWA in `web/`.
- Intended audience: Moksha Vriksha Matha devotees.
- Android distribution is direct APK circulation among devotees; Google Play publication is not planned.
- Keep the app's existing visual identity and established workflows. Prefer useful, consolidated changes over cosmetic churn.

## Developer attribution and version display
- Display the linked attribution **Developed by www.Svanamsofs.com — Vijayapura** at the bottom of every native app screen and at the bottom of the PWA page.
- The website link must open `https://www.svanamsofs.com`.
- Show the current app version in Settings. Keep the native Settings version sourced from Android `BuildConfig.VERSION_NAME`; keep the PWA version display aligned with the Android release version.
- Current Android version: `versionCode = 1`, `versionName = 1.0` in `app/build.gradle.kts`.
- For every future Android release, increment `versionCode` and update `versionName`; update the PWA version label in the same consolidated release change.

## Firebase and functionality boundaries
- Reuse the existing Firebase project; do not create a replacement project without an explicit decision.
- Never claim that a payment is verified from a UPI return, screenshot, or donor statement.
- Payment reconciliation and trusted receipt numbering/issuance require an approved, secure workflow.
- Do not weaken Firestore rules to make tests pass.
- Live Firebase sign-in, permissions, Hosting deployment, and production rules deployment must be verified separately from source-level CI.

## Android signing and release
- A new permanent release keystore is being configured for direct APK distribution.
- GitHub Actions release workflow expects repository secrets: `ANDROID_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD`.
- Never commit the keystore, Base64 keystore data, passwords, Firebase service-account credentials, or other secrets.
- Preserve the original keystore securely in at least two private backup locations. Future updates must use the same keystore and alias (`upload`).
- A signed APK must pass signature and package verification before distribution. Sideloading may still trigger Android's normal unknown-app / Play Protect prompts; do not bypass or suppress platform security.

## PWA status and deployment
- PWA source includes a Kannada-first shell, English toggle, install manifest, service-worker app shell, Google sign-in integration, donor history, published trust/content views, material-offer enquiries, and a read-only admin review queue.
- PWA does not initiate monetary donations, verify payments, allocate official receipt numbers, or issue official receipts.
- Firebase Hosting has not been confirmed deployed. Add the approved Hosting domain to Firebase Authentication authorised domains after deployment.
- Complete real-browser/device, authentication, offline, accessibility, and live permission checks before describing the PWA as production-ready.

## Working conventions
- Make related changes together in a small number of consolidated commits.
- Do not repeat already-passing test suites without a code change that makes them relevant. Reuse recorded CI evidence when applicable.
- Do not invent trust credentials, privacy/security controls, live operational status, payment confirmations, or release artifacts.
- Update this memory whenever product scope, release/distribution decisions, versioning, security boundaries, or implementation status materially changes.
