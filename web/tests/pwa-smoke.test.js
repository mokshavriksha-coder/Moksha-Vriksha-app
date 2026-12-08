const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");

const root = path.resolve(__dirname, "..");
const read = (file) => fs.readFileSync(path.join(root, file), "utf8");

test("manifest is valid and declares an installable app shell", () => {
  const manifest = JSON.parse(read("manifest.webmanifest"));
  assert.equal(manifest.name, "Moksha Vriksha");
  assert.equal(manifest.lang, "kn");
  assert.equal(manifest.display, "standalone");
  assert.ok(manifest.icons.some((icon) => icon.src === "/icon.svg"));
});

test("HTML links the manifest, stylesheet, and app script", () => {
  const html = read("index.html");
  assert.match(html, /rel="manifest"/);
  assert.match(html, /href="\/styles\.css"/);
  assert.match(html, /src="\/app\.js"/);
});

test("service worker caches the app shell and only intercepts same-origin GETs", () => {
  const worker = read("service-worker.js");
  assert.match(worker, /caches\.open\(CACHE_NAME\)/);
  assert.match(worker, /event\.request\.method !== "GET"/);
  assert.match(worker, /url\.origin !== self\.location\.origin/);
});

test("brand palette tokens are present", () => {
  const css = read("styles.css");
  for (const color of ["#E87516", "#A94B08", "#FFFFFF", "#FFF4E8"]) {
    assert.ok(css.includes(color), `Missing brand color ${color}`);
  }
});
