#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

MODE="${1:-all}"
if [[ "$MODE" != "all" && "$MODE" != "--pwa-only" ]]; then
  echo "Usage: bash scripts/verify.sh [--pwa-only]" >&2
  exit 2
fi

echo "== Moksha Vriksha: verification pipeline =="
echo "Checks only: no source edits, commits, merges, deployments, or payment/admin actions."

if ! command -v node >/dev/null 2>&1; then
  echo "ERROR: Node.js is required for PWA smoke tests." >&2
  exit 1
fi

run_pwa_checks() {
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

if [[ "$MODE" == "--pwa-only" ]]; then
  run_pwa_checks
  echo
  echo "PASS: PWA checks completed. Android checks were intentionally skipped."
  exit 0
fi

if [[ ! -x ./gradlew ]]; then
  echo "ERROR: ./gradlew is missing or not executable." >&2
  echo "Run 'bash scripts/verify.sh --pwa-only' for PWA checks only." >&2
  echo "Android verification requires the Gradle wrapper scripts and wrapper JAR." >&2
  exit 1
fi

echo
echo "== Android unit tests and debug build =="
./gradlew --no-daemon testDebugUnitTest assembleDebug

run_pwa_checks

echo
echo "PASS: all configured local checks completed."
echo "Next: review the diff and inspect any GitHub Actions failures. This script does not auto-correct source."
