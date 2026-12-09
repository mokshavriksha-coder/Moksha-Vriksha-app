# Moksha Vriksha

Moksha Vriksha contains a native Android application (`app/`) and a separate Firebase-connected Progressive Web App (`web/`). The two clients share the Firebase project and data model, but they are not yet feature-parity equivalents. A green CI run confirms automated source/build checks only; it does not certify production readiness or live Firebase behavior.

## Automated validation

GitHub Actions runs three independent jobs on pushes to `main` and `feat/**`, pull requests, and manual dispatch:

| Job | Automated coverage | What it does not prove |
| --- | --- | --- |
| Android build and unit tests | Debug APK assembly and JVM unit tests; uploads the debug APK and test reports as a short-lived CI artifact | Real-device behavior, release signing, Play Store readiness, live account/device integration |
| Firestore security rules | `firestore.test.js` against the Firebase Emulator Suite | That rules have been deployed to the production Firebase project or that live data is configured correctly |
| PWA static validation | Node smoke tests, required asset checks and manifest validation | Live Google sign-in, Hosting deployment, installability, accessibility or real-browser offline behavior |

The Android artifact is a **debug build for testing only**, retained by GitHub Actions for 14 days. It is not a signed production release. The Firestore test job installs isolated, version-pinned test dependencies in the CI runner and does not alter app dependencies.

## Local verification

Run the combined checks:

```sh
bash scripts/verify.sh
```

Run only one platform when needed:

```sh
bash scripts/verify.sh --android-only
bash scripts/verify.sh --pwa-only
```

For Android, the script prefers the Gradle wrapper if it exists and is executable. This repository currently contains only `gradle/wrapper/gradle-wrapper.properties`, not the wrapper scripts and JAR; until those are restored, it falls back to an installed Gradle command. CI uses Gradle 9.3.1 directly.

For PWA preview, serve the `web/` directory over HTTP (service workers do not run from `file://`):

```sh
python3 -m http.server 8080 --directory web
```

Then open `http://localhost:8080`.

### Firestore security rules (local emulator)

Install the same isolated test dependencies used by CI and run the rules suite:

```sh
npm install --no-save --package-lock=false firebase@11.10.0 @firebase/rules-unit-testing@4.0.1 firebase-tools@14.22.0
npx --no-install firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
```

The emulator suite uses `firestore.rules`; it does not deploy rules to the production project.

## Current implementation boundaries

- The PWA includes a Kannada-first responsive shell, English language toggle, install manifest, service-worker app-shell caching, Firebase Google sign-in integration, donor history, receipt preference controls, published trust/content views, material-offer enquiries and a read-only admin donation review queue.
- The PWA does not currently initiate monetary donations, verify payments, allocate official receipt numbers or issue official receipts. A UPI app return, screenshot or donor statement is not proof of payment.
- Android has a broader native feature set, including Firebase integration and app workflows. Automated build/unit tests do not replace real-device QA or verify every live Firebase workflow.
- Firebase Hosting is configured but has not been deployed as part of this work. The live Hosting domain must be added to Firebase Authentication's authorised domains after an approved deployment.
- Production Firestore rules must be reviewed and explicitly deployed by an authorised maintainer. Emulator tests are not a production deployment.
- Release signing credentials are not configured in CI. Do not distribute a debug APK as a production release.

## Release-readiness work still required

1. Restore and verify the Gradle wrapper files for reproducible Windows and cross-platform builds.
2. Review Firestore emulator test results and resolve any failures before considering a production rules deployment.
3. Complete live Google sign-in, account isolation, donor/admin permissions and content workflow checks against the intended Firebase project.
4. Complete PWA install/offline/browser/accessibility testing on representative mobile and desktop browsers.
5. Complete Android real-device QA for authentication, Firestore, account switching, media/audio, reminders/notifications, donation and admin workflows.
6. Implement trusted payment reconciliation and server-controlled, unique receipt allocation/issuance before treating monetary donations as verified or issuing official receipts.
7. Configure the owner's release signing key securely, build a signed release artifact, and complete release verification.
8. Deploy Hosting and any approved Firestore rules only after review and explicit operational approval.

Never place service-account credentials, private keys or signing secrets in the repository. Never weaken Firestore rules to make a test pass. Do not claim production readiness solely because CI is green.
