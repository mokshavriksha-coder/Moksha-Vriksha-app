#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

MODE="${1:-all}"
if [[ "$MODE" != "all" && "$MODE" != "--android-only" && "$MODE" != "--pwa-only" ]]; then
  echo "Usage: bash scripts/verify.sh [--android-only|--pwa-only]" >&2
  exit 2
fi

echo "== Moksha Vriksha: verification pipeline =="
echo "Checks only: no source edits, commits, merges, deployments, or payment/admin actions."

run_pwa_checks() {
  command -v node >/dev/null 2>&1 || { echo "ERROR: Node.js is required for PWA smoke tests." >&2; exit 1; }
  echo
  echo "== PWA smoke tests =="
  node --test web/tests/pwa-smoke.test.js
  echo "== PWA JavaScript syntax checks =="
  node --check --input-type=module < web/app.js
  node --check --input-type=module < web/firebase-config.js
  node --check web/service-worker.js

  echo
  echo "== PWA required-file and manifest checks =="
  for file in web/index.html web/styles.css web/app.js web/service-worker.js web/manifest.webmanifest web/icon.svg; do
    test -f "$file" || { echo "ERROR: Missing $file" >&2; exit 1; }
  done
  node -e 'const fs=require("node:fs"); const m=JSON.parse(fs.readFileSync("web/manifest.webmanifest","utf8")); if (!m.name || !m.start_url || !Array.isArray(m.icons) || !m.icons.length) process.exit(1);'
  grep -q 'service-worker.js' web/app.js
  grep -q '#E87516' web/styles.css
  grep -q 'manifest.webmanifest' web/index.html
}

run_android_checks() {
  echo
  echo "== Android unit tests and debug build =="
  if [[ -x ./gradlew ]]; then
    ./gradlew --no-daemon testDebugUnitTest assembleDebug
  elif command -v gradle >/dev/null 2>&1; then
    echo "Gradle wrapper is not present; checking the installed Gradle version."
    installed_version="$(gradle --version | sed -nE 's/^Gradle ([^ ]+).*$/\\1/p' | head -n 1)"
    if [[ "$installed_version" != "9.3.1" ]]; then
      echo "ERROR: Gradle 9.3.1 is required; found ${installed_version:-unknown}. Install the pinned version or restore the wrapper." >&2
      exit 1
    fi
    gradle --no-daemon testDebugUnitTest assembleDebug
  else
    echo "ERROR: Neither executable ./gradlew nor an installed gradle command is available." >&2
    exit 1
  fi
}

case "$MODE" in
  --android-only) run_android_checks ;;
  --pwa-only) run_pwa_checks ;;
  all) run_android_checks; run_pwa_checks ;;
esac

echo
echo "PASS: requested verification checks completed."
