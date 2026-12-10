# Moksha Vriksha — Project Memory

Last updated: 2026-12-10

## Product and distribution
- Repository: `mokshavriksha-coder/Moksha-Vriksha-app`, default branch `main`.
- Product includes a native Android app in `app/` and a Firebase-connected PWA in `web/`.
- Intended audience: Moksha Vriksha Matha devotees.
- Android distribution is direct APK circulation among devotees; Google Play publication is not planned.
- Preserve the existing visual identity, package identity, Firebase project, authentication flow, admin protections, and established workflows.
- Prefer useful, consolidated changes and commits over cosmetic churn or repeated tests.

## Developer attribution and PWA access
- Canonical developer attribution: **Developed by www.svanamsofts.com — Vijayapura**.
- Canonical developer website: `https://www.svanamsofts.com`.
- Use this exact spelling consistently in Android and PWA. Do not revert to the earlier misspelling `svanasofts.com` or `Svanamsofs.com`.
- Android Settings includes a clickable link to the live Moksha Vriksha PWA: `https://gen-lang-client-0934581569.web.app`.
- PWA source and Android attribution were updated in commit `dbcd25cfc8ef5b11515d17c1652389050086e012`.
- Current PWA Hosting URL: `https://gen-lang-client-0934581569.web.app`.
- User confirmed Firebase Hosting deployment completed successfully on 2026-12-10 after pulling commit `dbcd25c`; Firebase reported 9 files uploaded, version finalized, release complete, and deploy complete.
- Show the current app version in Settings. Keep native Settings version sourced from Android `BuildConfig.VERSION_NAME`; keep the PWA version display aligned with the Android release version.
- Current Android version recorded in `app/build.gradle.kts`: `versionCode = 1`, `versionName = 1.0`. Increment `versionCode` for every future Android release and update `versionName` and PWA version label together.

## Firebase, authentication, admin, and functionality boundaries
- Reuse the existing Firebase project `gen-lang-client-0934581569`; do not create a replacement project without an explicit decision.
- User explicitly chose to keep Google sign-in as-is; do not add email/password or forgot-password flows without a new request.
- User explicitly froze the admin/authentication area: do not modify admin, authentication, login, or access-control code unless specifically requested.
- Keep the PWA admin review queue fail-closed: if admin permission/query validation fails, keep the admin section hidden and clear the review list/status; never fail open.
- Do not weaken Firestore rules to make tests pass.
- Never claim that a payment is verified from a UPI return, screenshot, or donor statement.
- Payment reconciliation and trusted receipt numbering/issuance require an approved, secure workflow.
- Current known product limitations: donation payment initiation, trusted payment verification, and official receipt numbering/issuance are not implemented; admin review is read-only and does not verify payments or issue receipts.
- Live Firebase sign-in, permissions, Hosting deployment, and production rules deployment must be verified separately from source-level CI. Hosting deployment is confirmed as above; live authentication and full device/browser QA are not thereby confirmed.

## Android signing and release
- Preserve the existing permanent release keystore and alias `upload`; never generate a new keystore for routine releases.
- GitHub Actions release workflow expects repository secrets: `ANDROID_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD`.
- Never commit the keystore, Base64 keystore data, passwords, Firebase service-account credentials, or other secrets.
- Preserve the original keystore securely in at least two private backup locations.
- User explicitly requires a stable signing certificate/fingerprint across updates and logins. Signing fingerprints belong to the app signing certificate; they are not generated per login.
- Previously verified signing certificate fingerprints supplied for the existing release key:
  - SHA-256: `6727d8874dea7c77e769b2ebfbed31f47305f6851557392e91776d1802b2f998`
  - SHA-1: `eaa4b6258ad914cdc7d25620e164bea7a8db9c9e`
  - MD5: `9dd07b5beebde5650bc03173ca38b74d`
- Expected Android package ID: `com.aistudio.mokshavriksha.mvsksh`.
- A signed APK must pass signature and package verification before distribution. Sideloading may still trigger Android's normal unknown-app / Play Protect prompts; do not bypass or suppress platform security.
- GitHub Actions workflow `.github/workflows/release-apk.yml` supports manual dispatch and automatically runs on pushes to `main`. It validates signing secrets, restores the permanent keystore, builds the release APK, verifies signature/package, and uploads a 30-day artifact.
- Latest release workflow run at the time of this update: run `48501087041` (run #4), associated with commit `dbcd25cfc8ef5b11515d17c1652389050086e012`. User-facing status reported successful signed release build, signature/package verification, and artifact upload. Workflow: https://github.com/mokshavriksha-coder/Moksha-Vriksha-app/actions/runs/48501087041.
- Latest consolidated code/workflow commit: `dbcd25cfc8ef5b11515d17c1652389050086e012` — “Build signed APK automatically on main updates”.
- User ran `adb install -r "C:\\Users\\Administrator\\Desktop\\app-release.apk"` and received `Success` earlier in the session; that proves that particular local APK installed, not necessarily that it was the latest Build #4 artifact. For a fresh update, download the current Actions artifact and install that exact APK.
- Keep the same package ID and signing key so Android can update the installed app without uninstalling it or changing signing identity.

## PWA source and deployment
- PWA source includes a Kannada-first shell, English toggle, install manifest, service-worker app shell/offline fallback, Google sign-in integration, donor history, published trust/content views, material-offer enquiries, and a read-only admin review queue.
- PWA is hosted at `https://gen-lang-client-0934581569.web.app`.
- For a future local deployment from the cloned repository:
  ```powershell
  cd "$env:USERPROFILE\\Desktop\\Moksha-Vriksha-app"
  git pull
  firebase deploy --only hosting --project gen-lang-client-0934581569
  ```
- Do not describe the entire app as fully production-ready until live authentication, permissions, payment/receipt workflows, and real-device/browser QA are completed.
- User uses Firebase Spark (no-cost) plan; do not introduce Cloud Functions, Blaze billing, or paid services without explicit approval.

## Working conventions and next-step discipline
- Make related changes together in a small number of consolidated commits.
- Do not repeat already-passing test suites without a code change that makes them relevant. Reuse recorded CI evidence when applicable.
- Be clear about the difference between source changes, successful CI, Firebase Hosting deployment, APK artifact availability, and installation on the user's device.
- Never claim a command was run on the user's Windows machine; provide the exact PowerShell command when local execution is required.
- Do not invent trust credentials, privacy/security controls, live operational status, payment confirmations, or release artifacts.
- Update this memory whenever product scope, release/distribution decisions, versioning, security boundaries, or implementation status materially changes.
