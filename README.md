# Moksha Vriksha

Moksha Vriksha contains a native Android application (`app/`) and a separate Firebase-connected Progressive Web App (`web/`). The two clients share the Firebase project and data model, but they are not yet feature-parity equivalents. A green CI run confirms automated source/build checks only; it does not certify production readiness or live Firebase behavior.

## Automated validation

GitHub Actions runs three independent jobs on pushes to `main` and `feat/**`, pull requests, and manual dispatch:

| Job | Automated coverage | What it does not prove |
| --- | --- | --- |
| Android build and unit tests | Debug APK assembly and JVM unit tests | Real-device behavior, release signing, Play Store readiness, live account/device integration |
| Firestore security rules | `firestore.test.js` against the Firebase Emulator Suite | That rules have been deployed to the production Firebase project or that live data is configured correctly |
| PWA static validation | Node smoke tests, JavaScript syntax, DOM selector integrity, labelled section landmarks, required assets and manifest validation | Live Google sign-in, Hosting deployment, installability, screen-reader/keyboard usability or real-browser offline behavior |

The Firestore test job installs isolated, version-pinned test dependencies in the CI runner. It does not add a package manifest or change dependencies used by the Android or PWA applications.

## Local checks

### Android

The repository currently has the Gradle wrapper properties file but does not include the wrapper scripts and wrapper JAR. CI therefore installs Gradle 9.3.1 directly. Until the wrapper is restored, run the same checks with a compatible local Gradle 9.3.1 installation:

```sh
gradle --no-daemon testDebugUnitTest assembleDebug
```

### PWA

```sh
bash scripts/verify.sh --pwa-only

# Or run only the Node smoke-test suite:
node --test web/tests/pwa-smoke.test.js
```

To preview the PWA, serve the `web/` directory over HTTP (service workers do not run from `file://`):

```sh
python3 -m http.server 8080 --directory web
```

Then open `http://localhost:8080`.

### Firestore security rules

Install the same isolated test dependencies used by CI and run the rules suite against the configured local emulator:

```sh
npm install --no-save --package-lock=false firebase@11.10.0 @firebase/rules-unit-testing@4.0.1 firebase-tools@14.22.0
npx --no-install firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
```

The emulator test suite uses the rules source in `firestore.rules`; it does not deploy those rules.

## Current implementation boundaries

- The PWA includes a Kannada-first responsive shell, English language toggle, install manifest, service-worker app-shell caching, Firebase Google sign-in integration, donor history, receipt preference controls, published trust/content views, material-offer enquiries and a read-only admin donation review queue.
- The PWA does not currently initiate monetary donations, verify payments, allocate official receipt numbers or issue official receipts. A UPI app return, screenshot or donor statement is not proof of payment.
- Android has a broader native feature set, including Firebase integration and app workflows. Automated build/unit tests do not replace real-device QA or verify every live Firebase workflow.
- The repository has Firebase Hosting configuration, but Hosting has not been deployed as part of this work. The live Hosting domain must be added to Firebase Authentication's authorised domains after an approved deployment.
- The production Firestore rules must be reviewed and explicitly deployed by an authorised maintainer. Emulator tests are not a production deployment.
- Release signing credentials are not configured in CI. Do not distribute a debug APK as a production release.

## Release-readiness work still required

1. Restore and verify the Gradle wrapper files so Windows and other developer machines can use a reproducible `gradlew` command.
2. Review Firestore emulator test results and resolve any failing rules/tests before considering a production rules deployment.
3. Complete live Google sign-in, account isolation, donor/admin permissions and content workflow checks against the intended Firebase project.
4. Complete PWA install/offline/browser/accessibility testing on representative mobile and desktop browsers.
5. Complete Android real-device QA for authentication, Firestore, account switching, media/audio, reminders/notifications, donation and admin workflows.
6. Design and implement trusted payment reconciliation and server-controlled, unique receipt allocation/issuance before treating monetary donations as verified or issuing official receipts.
7. Configure the owner's release signing key securely, build a signed release artifact, and complete release verification.
8. Deploy Hosting and any approved Firestore rules only after review and explicit operational approval.

Never place service-account credentials, private keys or signing secrets in the repository. Never weaken Firestore rules to make a test pass. Do not claim production readiness solely because CI is green.


## Project memory and contributor conventions

See [docs/PROJECT_MEMORY.md](docs/PROJECT_MEMORY.md) for the durable product scope, release decisions, implementation boundaries, and working conventions. Update that file when a material project decision changes; do not treat chat history as the only source of project requirements.
