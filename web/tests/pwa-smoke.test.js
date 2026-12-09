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

test("HTML links manifest, icon, stylesheet, and app script", () => {
  const html = read("index.html");
  assert.match(html, /rel="manifest"/);
  assert.match(html, /rel="icon"/);
  assert.match(html, /href="\/styles\.css"/);
  assert.match(html, /src="\/app\.js"/);
  assert.match(html, /data-kn=/);
  assert.match(html, /data-en=/);
  assert.match(html, /<html lang="kn">/);
});

test("language toggle updates language, translated content, and accessible name", () => {
  const script = read("app.js");
  assert.match(script, /setLanguage\(language === "kn" \? "en" : "kn"\)/);
  assert.match(script, /document\.documentElement\.lang = language/);
  assert.match(script, /element\.dataset\[language\]/);
  assert.match(script, /languageToggle\.setAttribute\("aria-label"/);
});

test("service worker caches app shell and limits fetch handling to same-origin GETs", () => {
  const worker = read("service-worker.js");
  assert.match(worker, /caches\.open\(CACHE_NAME\)/);
  assert.match(worker, /event\.request\.method !== "GET"/);
  assert.match(worker, /requestUrl\.origin !== self\.location\.origin/);
  assert.match(worker, /networkFirst\(event\.request, "\/index\.html"\)/);
  assert.match(worker, /event\.waitUntil\(caches\.open\(CACHE_NAME\)\.then/);
});

test("service worker version changes when the shell cache is revised", () => {
  const worker = read("service-worker.js");
  assert.match(worker, /const CACHE_NAME = "moksha-vriksha-pwa-v\d+"/);
});

test("brand palette tokens are present", () => {
  const css = read("styles.css");
  for (const color of ["#E87516", "#A94B08", "#FFFFFF", "#FFF4E8"]) {
    assert.ok(css.includes(color), `Missing brand color ${color}`);
  }
  assert.match(css, /button\s*\{[^}]*color:\s*var\(--ink\)/);
  assert.match(css, /\.brand-mark\s*\{[^}]*color:\s*var\(--ink\)/);
});

test("starter page keeps accessible landmarks and named controls", () => {
  const html = read("index.html");
  assert.match(html, /<header\b/);
  assert.match(html, /<main\b/);
  assert.match(html, /<footer\b/);
  assert.match(html, /<h1\b/);
  assert.match(html, /id="language-toggle"[^>]*aria-label=/);
  assert.match(html, /id="install-help"[^>]*type="button"/);
  assert.match(html, /id="install-message"[^>]*aria-live="polite"/);
});

test("every bilingual content node provides both language values", () => {
  const html = read("index.html");
  const bilingualNodes = [...html.matchAll(/<[^>]+data-kn="[^"]*"[^>]*>/g)];
  assert.ok(bilingualNodes.length > 0, "Expected bilingual content nodes");
  assert.match(html, /<footer[^>]*data-kn="[^"]*"[^>]*data-en="[^"]*"/);
  for (const [node] of bilingualNodes) {
    assert.match(node, /data-en="/, `Missing English translation on: ${node}`);
  }
});

test("starter shell does not present an unverified payment as successful", () => {
  const html = read("index.html");
  const script = read("app.js");
  const combined = `${html}\n${script}`;
  assert.doesNotMatch(combined, /payment\s+(?:verified|successful|successfully\s+completed)/i);
  assert.doesNotMatch(combined, /receipt\s+(?:generated|issued)/i);
});

test("service worker precaches every required local shell asset", () => {
  const worker = read("service-worker.js");
  for (const asset of ["/", "/index.html", "/styles.css", "/app.js", "/firebase-config.js", "/manifest.webmanifest", "/icon.svg"]) {
    assert.match(worker, new RegExp(`["']${asset.replace(/[.*+?^${}()|[\\]\\\\]/g, "\\\\$&")}["']`), `Missing app-shell asset: ${asset}`);
  }
});

test("PWA uses the registered Moksha Vriksha Firebase web app and Google sign-in", () => {
  const config = read("firebase-config.js");
  const script = read("app.js");
  const html = read("index.html");
  assert.match(config, /projectId: "gen-lang-client-0934581569"/);
  assert.match(config, /messagingSenderId: "143555625416"/);
  assert.match(config, /appId: "1:143555625416:web:7b8b461b15f19624e400fd"/);
  assert.match(script, /signInWithPopup\(auth, googleProvider\)/);
  assert.match(script, /signInWithRedirect\(auth, googleProvider\)/);
  assert.match(script, /getRedirectResult\(auth\)\.catch/);
  assert.ok(script.includes('error?.code === "auth/popup-blocked"'));
  assert.ok(script.includes('error?.code === "auth/operation-not-supported-in-this-environment"'));
  assert.match(script, /onAuthStateChanged\(auth/);
  assert.match(html, /id="sign-in"/);
  assert.match(html, /id="sign-out"/);
});

test("redirect-result error handling runs only after localized authentication messages are initialized", () => {
  const script = read("app.js");
  const messagesDeclaration = script.indexOf("const messages = {");
  const redirectResultHandler = script.indexOf("getRedirectResult(auth).catch");
  assert.ok(messagesDeclaration >= 0, "Localized messages must be declared");
  assert.ok(redirectResultHandler > messagesDeclaration, "Redirect handler must run after messages initialization");
  const redirectHandler = script.slice(redirectResultHandler, script.indexOf("function setLanguage", redirectResultHandler));
  assert.match(redirectHandler, /if \(!auth\.currentUser && authStatus\)/);
  assert.match(redirectHandler, /messages\[language\]\.signInError/);
});

test("signed-in PWA reads only the current user's donation subcollection and never creates or verifies payments", () => {
  const script = read("app.js");
  const html = read("index.html");
  assert.match(script, /collection\(db, "users", user\.uid, "donations"\)/);
  assert.match(script, /onSnapshot\(donationsQuery/);
  assert.match(script, /donation\.paymentStatus === "verified" && donation\.receiptNumber/);
  assert.match(script, /stopDonationListener\(\)/);
  assert.match(html, /id="donation-history"/);
  assert.match(script, /updateDoc\(doc\(db, "users", user\.uid, "donations", donationDoc\.id\)/);
  assert.match(script, /donation\.paymentStatus !== "verified"/);
  assert.doesNotMatch(script, /addDoc\(collection\(db, "users"/);
  assert.doesNotMatch(script, /setDoc\(/);
  assert.doesNotMatch(script, /paymentStatus\s*[:=]\s*["']verified/);
});

test("admin review queue is restricted to authorised admins and remains read-only", () => {
  const script = read("app.js");
  const html = read("index.html");
  assert.match(script, /collectionGroup\(db, "donations"\)/);
  assert.match(script, /where\("paymentStatus", "in", \["initiated", "pending_verification", "unverified_user_reported"\]\)/);
  assert.match(script, /user\.emailVerified/);
  assert.match(script, /doc\(db, "admins", user\.uid\)/);
  assert.match(html, /id="admin-review"/);
  assert.match(html, /does not verify payments or issue receipts/);
  const adminLoader = script.slice(script.indexOf("async function loadAdminReview"), script.indexOf("async function loadCommunityContent"));
  assert.doesNotMatch(adminLoader, /addDoc\(|setDoc\(|updateDoc\(/);
});

test("donor receipt preferences are limited to unverified own donation records", () => {
  const script = read("app.js");
  const rules = fs.readFileSync(path.resolve(root, "..", "firestore.rules"), "utf8");
  assert.match(script, /donation\.paymentStatus !== "verified"/);
  assert.match(script, /wantsReceipt: want\.checked/);
  assert.match(script, /hideDonorDetailsOnReceipt: hide\.checked/);
  assert.match(script, /receiptDonorName: name\.value\.trim\(\)/);
  assert.match(script, /updatedAt: serverTimestamp\(\)/);
  assert.match(rules, /existing\(\)\.paymentStatus != 'verified'/);
});

test("published trust details are read-only in the PWA", () => {
  const script = read("app.js"); const html = read("index.html");
  assert.match(script, /doc\(db, "matha_config", "main"\)/);
  assert.match(script, /data\.trustDetailsPublished !== true/);
  assert.match(html, /id="trust-details"/);
  assert.doesNotMatch(script, /updateDoc\(doc\(db, "matha_config"/);
});


test("admin review displays donor receipt choice without exposing a hidden receipt name", () => {
  const script = read("app.js");
  assert.match(script, /donation\.wantsReceipt === true/);
  assert.match(script, /donation\.hideDonorDetailsOnReceipt === true/);
  assert.match(script, /messages\[language\]\.donorHidden/);
  assert.match(script, /else if \(donation\.wantsReceipt === true && donation\.receiptDonorName\)/);
});


test("PWA release documentation matches implemented features and outstanding blockers", () => {
  const readme = read("README.md");
  assert.match(readme, /Google sign-in/);
  assert.match(readme, /Donor history/);
  assert.match(readme, /Donor receipt preferences/);
  assert.match(readme, /Published trust details/);
  assert.match(readme, /Admin review queue/);
  assert.match(readme, /Trusted payment verification and official receipt numbering\/issuance\s*\| Not implemented/);
  assert.match(readme, /Real-browser\/device QA\s*\| Not yet completed/);
  assert.match(readme, /A passing CI run does not replace these live checks/);
});


test("Firebase Hosting serves the PWA from web with revalidation for update-sensitive assets", () => {
  const config = JSON.parse(fs.readFileSync(path.resolve(root, "..", "firebase.json"), "utf8"));
  const project = JSON.parse(fs.readFileSync(path.resolve(root, "..", ".firebaserc"), "utf8"));
  assert.equal(config.hosting.public, "web");
  assert.equal(project.projects.default, "gen-lang-client-0934581569");
  const headers = config.hosting.headers;
  for (const source of ["/service-worker.js", "/index.html", "/manifest.webmanifest", "/app.js", "/styles.css", "/firebase-config.js"]) {
    const entry = headers.find((item) => item.source === source);
    assert.ok(entry, `Missing Hosting cache policy for ${source}`);
    assert.ok(entry.headers.some((header) => header.key.toLowerCase() === "cache-control" && header.value === "no-cache"));
  }
  assert.ok(config.firestore, "Existing Firestore deployment configuration must be preserved");
});

test("PWA deployment instructions do not imply the site has already been published", () => {
  const readme = read("README.md");
  assert.match(readme, /firebase deploy --only hosting/);
  assert.ok(readme.includes("This command has **not** been run"));
  assert.match(readme, /authorised domains/);
});


test("PWA admin bootstrap identity matches the Firestore admin authorization rule", () => {
  const script = read("app.js");
  const rules = fs.readFileSync(path.resolve(root, "..", "firestore.rules"), "utf8");
  assert.match(script, /user\.emailVerified[\s\S]*?mokshavriksha@gmail\.com/);
  assert.match(rules, /request\.auth\.token\.email_verified == true[\s\S]*?request\.auth\.token\.email == 'mokshavriksha@gmail\.com'/);
  assert.match(rules, /exists\(\/databases\/\$\(database\)\/documents\/admins\/\$\(request\.auth\.uid\)\)/);
});


test("language changes refresh signed-in dynamic sections and authentication status", () => {
  const script = read("app.js");
  const languageFunction = script.slice(script.indexOf("function setLanguage"), script.indexOf("languageToggle?.addEventListener"));
  assert.match(languageFunction, /loadDonationHistory\(auth\.currentUser\)/);
  assert.match(languageFunction, /loadAdminReview\(auth\.currentUser\)/);
  assert.match(languageFunction, /loadTrustDetails\(\)/);
  assert.match(languageFunction, /messages\[language\]\.signedIn/);
  assert.match(languageFunction, /messages\[language\]\.signedOut/);
});


test("trust-detail requests cannot render after a newer request or sign-out", () => {
  const script = read("app.js");
  assert.match(script, /let trustDetailsRequest = 0/);
  assert.match(script, /const requestId = \+\+trustDetailsRequest/);
  assert.match(script, /if \(requestId !== trustDetailsRequest\) return/);
  assert.match(script, /trustDetailsRequest \+= 1/);
});

test("authentication observer errors clear account data and restore sign-in", () => {
  const script = read("app.js");
  assert.match(script, /onAuthStateChanged\(auth, \(user\) => \{[\s\S]*?\}, \(error\) => \{/);
  assert.match(script, /authStateError:/);
  assert.match(script, /signInButton\.disabled = false/);
  assert.match(script, /if \(donationList\) donationList\.replaceChildren\(\)/);
  assert.match(script, /if \(adminList\) adminList\.replaceChildren\(\)/);
});


test("PWA theme uses defined admin border colour and accessible interactive focus states", () => {
  const css = read("styles.css");
  assert.match(css, /#admin-review\s*\{\s*border-color:\s*var\(--primary\)/);
  assert.doesNotMatch(css, /var\(--brand\)/);
  assert.match(css, /button:hover\s*\{[^}]*color:\s*var\(--white\)/);
  assert.match(css, /button:focus-visible\s*\{[^}]*outline:/);
  assert.match(css, /input:focus-visible, a:focus-visible/);
  assert.match(css, /prefers-reduced-motion:\s*reduce/);
});


test("donation history ignores stale snapshots and errors after account changes", () => {
  const script = read("app.js");
  assert.match(script, /let donationHistoryRequest = 0/);
  assert.match(script, /function loadDonationHistory\(user\) \{\s*const requestId = \+\+donationHistoryRequest/);
  assert.match(script, /onSnapshot\(donationsQuery, \(snapshot\) => \{\s*if \(requestId !== donationHistoryRequest\) return/);
  assert.match(script, /\}, \(error\) => \{\s*if \(requestId !== donationHistoryRequest\) return;\s*console\.error\("Could not read this user's donation history:/);
  assert.match(script, /if \(!signedIn\) donationHistoryRequest \+= 1/);
  assert.match(script, /donationHistoryRequest \+= 1;[\s\S]*?adminReviewRequest \+= 1;/);
});


test("service worker refreshes same-origin assets and preserves network responses if caching fails", () => {
  const worker = read("service-worker.js");
  assert.match(worker, /moksha-vriksha-pwa-v10/);
  assert.match(worker, /Only cache the known static app assets/);
  assert.match(worker, /async function networkFirst\(request, fallbackKey\)/);
  assert.match(worker, /const response = await fetch\(request\)/);
  assert.match(worker, /await cache\.put\(fallbackKey, response\.clone\(\)\)/);
  assert.match(worker, /cache write failure must not discard a valid network response/);
  assert.match(worker, /return \(await caches\.match\(fallbackKey\)\) \|\| Response\.error\(\)/);
  assert.match(worker, /event\.request\.mode === "navigate"/);
  assert.match(worker, /networkFirst\(event\.request, "\/index\.html"\)/);
  assert.match(worker, /networkFirst\(event\.request, event\.request\)/);
});


test("receipt preference actions ignore stale account controls and feedback", () => {
  const script = read("app.js");
  const handler = script.slice(script.indexOf('save.addEventListener("click"'), script.indexOf("box.append(wantLabel"));
  assert.match(handler, /requestId !== donationHistoryRequest \|\| auth\.currentUser\?\.uid !== user\.uid/);
  assert.match(handler, /if \(requestId !== donationHistoryRequest \|\| auth\.currentUser\?\.uid !== user\.uid\) return/);
  assert.match(handler, /if \(requestId === donationHistoryRequest && auth\.currentUser\?\.uid === user\.uid\)/);
});


test("service worker caches only known static assets and skips query or dynamic routes", () => {
  const worker = read("service-worker.js");
  assert.match(worker, /const CACHEABLE_ASSETS = new Set\(APP_SHELL\.filter\(\(asset\) => asset !== "\/"\)\)/);
  assert.match(worker, /!requestUrl\.search && CACHEABLE_ASSETS\.has\(requestUrl\.pathname\)/);
  assert.ok(worker.includes("if (!requestUrl.search && CACHEABLE_ASSETS.has(requestUrl.pathname))"));
  assert.ok(worker.includes("event.respondWith(networkFirst(event.request, event.request));"));
});


test("signed-in PWA displays only published events and blessings with safe audio URLs", () => {
  const script = read("app.js");
  const html = read("index.html");
  assert.match(script, /collection\(db, "events"\), where\("published", "==", true\)/);
  assert.match(script, /collection\(db, "blessings"\), where\("published", "==", true\)/);
  assert.match(script, /audioUrl\.protocol === "https:"/);
  assert.match(script, /requestId !== communityContentRequest/);
  assert.match(html, /id="events-list"/);
  assert.match(html, /id="blessings-list"/);
});


test("material offer history is owner-scoped and owners can cancel only submitted offers", () => {
  const script = read("app.js");
  const html = read("index.html");
  assert.match(script, /collection\(db, "material_pledges"\), where\("userId", "==", user\.uid\)/);
  assert.match(script, /updateDoc\(doc\(db, "material_pledges", offer\.id\), \{/);
  assert.match(script, /if \(offer\.enquiryStatus === "submitted"\)/);
  assert.match(script, /requestId !== hostelMaterialsRequest/);
  assert.match(html, /id="my-material-offers-list"/);
  const rules = fs.readFileSync(path.resolve(root, "..", "firestore.rules"), "utf8");
  const pledgeRules = rules.slice(rules.indexOf("match /material_pledges"), rules.indexOf("// --- 7. HOSTEL PROGRESS UPDATES"));
  assert.match(pledgeRules, /isOwner\(existing\(\)\.userId\)/);
  assert.match(pledgeRules, /existing\(\)\.enquiryStatus == 'submitted'/);
  assert.match(pledgeRules, /incoming\(\)\.enquiryStatus == 'cancelled'/);
  assert.match(pledgeRules, /hasOnly\(\['enquiryStatus', 'updatedAt'\]\)/);
  assert.match(pledgeRules, /isAdmin\(\)[\s\S]*?incoming\(\)\.enquiryStatus != 'confirmed_received'/);
});

test("hostel progress and active material requirements are published-only and material offers follow pledge rules", () => {
  const script = read("app.js");
  const html = read("index.html");
  assert.match(script, /collection\(db, "hostel_updates"\), where\("published", "==", true\)/);
  assert.match(script, /collection\(db, "material_requirements"\), where\("active", "==", true\)/);
  assert.match(script, /collection\(db, "material_pledges"\)/);
  assert.match(script, /enquiryStatus: "submitted"/);
  assert.match(script, /requestId !== hostelMaterialsRequest/);
  assert.match(html, /id="hostel-updates-list"/);
  assert.match(html, /id="material-requirements-list"/);
});
test("events and blessings section markup contains real line breaks, not escaped slash-n text", () => {
  const html = read("index.html");
  assert.equal(html.includes("\\n"), false);
  assert.match(html, /<section id="events"[\s\S]*?<section id="blessings"/);
});


test("all static DOM IDs queried by the PWA script exist exactly once in the HTML", () => {
  const html = read("index.html");
  const script = read("app.js");
  const selectorIds = [...script.matchAll(/querySelector\(\s*["']#([A-Za-z][A-Za-z0-9_-]*)["']\s*\)/g)]
    .map((match) => match[1]);
  const htmlIds = [...html.matchAll(/\bid=["']([^"']+)["']/g)].map((match) => match[1]);
  assert.ok(selectorIds.length > 0, "Expected the PWA script to bind to HTML controls");
  for (const id of new Set(selectorIds)) {
    assert.equal(htmlIds.filter((htmlId) => htmlId === id).length, 1, `Expected exactly one HTML element with id="${id}"`);
  }
  assert.equal(new Set(htmlIds).size, htmlIds.length, "HTML must not contain duplicate IDs");
});




test("PWA document has accessible landmarks, a skip link, and labelled sections", () => {
  const html = read("index.html");
  assert.ok(html.includes('<html lang="kn">'));
  assert.ok(html.includes('<meta name="viewport" content="width=device-width, initial-scale=1">'));
  assert.ok(html.includes('class="skip-link" href="#main-content"'));
  assert.ok(html.includes('<main id="main-content"'));
  assert.ok(html.includes("<h1"));
  const lines = html.split("\n");
  const sectionLines = lines.filter((line) => line.trim().startsWith("<section"));
  assert.ok(sectionLines.length > 0);
  for (const sectionLine of sectionLines) {
    const label = sectionLine.match(/aria-labelledby="([^"]+)"/);
    assert.ok(label, `Section must have an accessible name: ${sectionLine}`);
    assert.ok(lines.some((line) => line.trim().startsWith("<h") && line.includes(`id="${label[1]}"`)), `Missing labelled heading: ${label[1]}`);
  }
});
