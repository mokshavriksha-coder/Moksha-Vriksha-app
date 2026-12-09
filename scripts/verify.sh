#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

MODE="${1:---all}"
case "$MODE" in
  --all|--pwa-only|--android-only) ;;
  *)
    echo "Usage: bash scripts/verify.sh [--all|--pwa-only|--android-only]" >&2
    exit 2
    ;;
esac

echo "== Moksha Vriksha: verification pipeline =="
echo "Checks only: no source edits, commits, merges, deployments, or payment/admin actions."

run_pwa_checks() {
  command -v node >/dev/null 2>&1 || { echo "ERROR: Node.js is required for PWA checks." >&2; exit 1; }
  echo
  echo "== PWA smoke tests =="
  node --test web/tests/pwa-smoke.test.js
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
    echo "NOTICE: Gradle wrapper is not present; using installed Gradle $(gradle --version | awk '/^Gradle / {print $2; exit}')."
    gradle --no-daemon testDebugUnitTest assembleDebug
  else
    echo "ERROR: Neither executable ./gradlew nor an installed Gradle command is available." >&2
    exit 1
  fi
}

case "$MODE" in
  --pwa-only)
    run_pwa_checks
    echo "PASS: PWA checks completed."
    ;;
  --android-only)
    run_android_checks
    echo "PASS: Android checks completed."
    ;;
  --all)
    run_android_checks
    run_pwa_checks
    echo
    echo "PASS: Android and PWA checks completed."
    ;;
esac
