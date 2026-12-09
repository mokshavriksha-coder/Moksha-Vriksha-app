import { initializeApp } from "https://www.gstatic.com/firebasejs/13.4.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
} from "https://www.gstatic.com/firebasejs/13.4.0/firebase-auth.js";
import {
  collection,
  collectionGroup,
  doc,
  getDoc,
  getDocs,
  getFirestore,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  updateDoc,
  where,
} from "https://www.gstatic.com/firebasejs/13.4.0/firebase-firestore.js";
import { firebaseConfig } from "./firebase-config.js";

const languageToggle = document.querySelector("#language-toggle");
const installHelp = document.querySelector("#install-help");
const installMessage = document.querySelector("#install-message");
const signInButton = document.querySelector("#sign-in");
const signOutButton = document.querySelector("#sign-out");
const authStatus = document.querySelector("#auth-status");
const donationSection = document.querySelector("#donation-history");
const donationList = document.querySelector("#donation-list");
const donationStatus = document.querySelector("#donation-status");
const adminSection = document.querySelector("#admin-review");
const adminStatus = document.querySelector("#admin-review-status");
const adminList = document.querySelector("#admin-review-list");
const eventsSection = document.querySelector("#events");
const eventsList = document.querySelector("#events-list");
const eventsStatus = document.querySelector("#events-status");
const blessingsSection = document.querySelector("#blessings");
const blessingsList = document.querySelector("#blessings-list");
const blessingsStatus = document.querySelector("#blessings-status");
const trustSection = document.querySelector("#trust-details");
const trustContent = document.querySelector("#trust-details-content");
let language = "kn";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
let stopDonationListener = null;
let donationHistoryRequest = 0;
let adminReviewRequest = 0;
let trustDetailsRequest = 0;
let communityContentRequest = 0;
const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

const messages = {
  kn: {
    signedOut: "ಸೈನ್ ಇನ್ ಆಗಿಲ್ಲ.",
    signingIn: "Google ಮೂಲಕ ಸೈನ್ ಇನ್ ಆಗುತ್ತಿದೆ…",
    signedIn: (name) => `${name} ಆಗಿ ಸೈನ್ ಇನ್ ಆಗಿದ್ದೀರಿ.`,
    signingOut: "ಸೈನ್ ಔಟ್ ಆಗುತ್ತಿದೆ…",
    signInError: "ಸೈನ್ ಇನ್ ಆಗಲಿಲ್ಲ. Google sign-in ಅನ್ನು Firebase Authentication ನಲ್ಲಿ ಸಕ್ರಿಯಗೊಳಿಸಿ ಮತ್ತು ಅನುಮೋದಿತ domain ಪರಿಶೀಲಿಸಿ.",
    signOutError: "ಸೈನ್ ಔಟ್ ಆಗಲಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.",
    authStateError: "ಖಾತೆ ಸ್ಥಿತಿಯನ್ನು ಪರಿಶೀಲಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ. ಪುಟವನ್ನು ಮರುಲೋಡ್ ಮಾಡಿ.",
    donationsTitle: "ನಿಮ್ಮ ಸೇವಾ ದಾಖಲೆಗಳು",
    loadingDonations: "ದಾಖಲೆಗಳನ್ನು ಲೋಡ್ ಮಾಡಲಾಗುತ್ತಿದೆ…",
    noDonations: "ಇನ್ನೂ ಸೇವಾ ದಾಖಲೆಗಳಿಲ್ಲ.",
    donationError: "ದಾಖಲೆಗಳನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.",
    verified: "ಪರಿಶೀಲಿಸಲಾಗಿದೆ",
    pending: "ಪರಿಶೀಲನೆ ಬಾಕಿ",
    reported: "ನೀವು ಪಾವತಿ ವರದಿ ಮಾಡಿದ್ದೀರಿ — ಪರಿಶೀಲನೆ ಬಾಕಿ",
    failed: "ವಿಫಲವಾಗಿದೆ",
    cancelled: "ರದ್ದುಪಡಿಸಲಾಗಿದೆ",
    receipt: "ರಸೀದಿ ಸಂಖ್ಯೆ",
    eventsTitle: "ಕಾರ್ಯಕ್ರಮಗಳು ಮತ್ತು ಪ್ರಕಟಣೆಗಳು",
    eventsLoading: "ಕಾರ್ಯಕ್ರಮಗಳನ್ನು ಲೋಡ್ ಮಾಡಲಾಗುತ್ತಿದೆ…",
    eventsEmpty: "ಪ್ರಕಟಿತ ಕಾರ್ಯಕ್ರಮಗಳಿಲ್ಲ.",
    eventsError: "ಕಾರ್ಯಕ್ರಮಗಳನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ.",
    blessingsTitle: "ಗುರುಜಿಯ ಆಶೀರ್ವಚನಗಳು",
    blessingsLoading: "ಆಡಿಯೋ ಸಂದೇಶಗಳನ್ನು ಲೋಡ್ ಮಾಡಲಾಗುತ್ತಿದೆ…",
    blessingsEmpty: "ಪ್ರಕಟಿತ ಆಡಿಯೋ ಸಂದೇಶಗಳಿಲ್ಲ.",
    blessingsError: "ಆಡಿಯೋ ಸಂದೇಶಗಳನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ.",
    audioUnavailable: "ಈ ಸಂದೇಶಕ್ಕೆ ಆಡಿಯೋ ಇನ್ನೂ ಲಭ್ಯವಿಲ್ಲ.",
    adminTitle: "ಟ್ರಸ್ಟ್ ಪರಿಶೀಲನೆ",
    adminLoading: "ಪರಿಶೀಲನೆ ಬಾಕಿ ಇರುವ ದಾಖಲೆಗಳನ್ನು ಲೋಡ್ ಮಾಡಲಾಗುತ್ತಿದೆ…",
    adminEmpty: "ಪರಿಶೀಲನೆಗೆ ಯಾವುದೇ ದಾಖಲೆಗಳಿಲ್ಲ.",
    adminError: "ಪರಿಶೀಲನಾ ಪಟ್ಟಿಯನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ.",
    donor: "ದಾನಿ ಖಾತೆ",
    paymentReference: "ಪಾವತಿ ಉಲ್ಲೇಖ",
    category: "ವರ್ಗ",
    receiptRequested: "ರಸೀದಿ ಬೇಕಾಗಿದೆ", receiptNotRequested: "ರಸೀದಿ ಬೇಡ", donorHidden: "ರಸೀದಿಯಲ್ಲಿ ದಾನಿ ವಿವರ ಮರೆಮಾಡಲಾಗಿದೆ", receiptNameAdmin: "ರಸೀದಿ ಹೆಸರು",
    savePreferences: "ಆದ್ಯತೆಗಳನ್ನು ಉಳಿಸಿ", preferencesSaved: "ರಸೀದಿ ಆದ್ಯತೆಗಳನ್ನು ಉಳಿಸಲಾಗಿದೆ.", preferencesError: "ಆದ್ಯತೆಗಳನ್ನು ಉಳಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ.", receiptPreference: "ರಸೀದಿ ಬೇಕು", hideDonor: "ರಸೀದಿಯಲ್ಲಿ ನನ್ನ ವಿವರಗಳನ್ನು ಮರೆಮಾಡಿ", receiptName: "ರಸೀದಿಯಲ್ಲಿನ ಹೆಸರು (ಐಚ್ಛಿಕ)", verifiedPreferences: "ಪಾವತಿ ಪರಿಶೀಲನೆಯಾಗಿದೆ; ಆದ್ಯತೆಗಳನ್ನು ಬದಲಾಯಿಸಲಾಗುವುದಿಲ್ಲ.",
  },
  en: {
    signedOut: "You are not signed in.",
    signingIn: "Signing in with Google…",
    signedIn: (name) => `Signed in as ${name}.`,
    signingOut: "Signing out…",
    signInError: "Sign-in failed. Enable Google sign-in in Firebase Authentication and check the authorised domain.",
    signOutError: "Could not sign out. Please try again.",
    authStateError: "Could not confirm your account status. Please reload the page.",
    donationsTitle: "Your seva records",
    loadingDonations: "Loading records…",
    noDonations: "No seva records yet.",
    donationError: "Could not load records. Please try again.",
    verified: "Verified",
    pending: "Pending verification",
    reported: "Payment reported by you — awaiting verification",
    failed: "Failed",
    cancelled: "Cancelled",
    receipt: "Receipt number",
    eventsTitle: "Events and announcements",
    eventsLoading: "Loading events…",
    eventsEmpty: "There are no published events.",
    eventsError: "Could not load events.",
    blessingsTitle: "Guruji’s blessings and messages",
    blessingsLoading: "Loading audio messages…",
    blessingsEmpty: "There are no published audio messages.",
    blessingsError: "Could not load audio messages.",
    audioUnavailable: "Audio is not available for this message yet.",
    adminTitle: "Trust review queue",
    adminLoading: "Loading donations awaiting review…",
    adminEmpty: "There are no donations awaiting review.",
    adminError: "Could not load the review queue.",
    donor: "Donor account",
    paymentReference: "Payment reference",
    category: "Category",
    receiptRequested: "Receipt requested", receiptNotRequested: "No receipt requested", donorHidden: "Donor details hidden on receipt", receiptNameAdmin: "Receipt name",
    savePreferences: "Save preferences", preferencesSaved: "Receipt preferences saved.", preferencesError: "Could not save preferences.", receiptPreference: "I want a receipt", hideDonor: "Hide my details on the receipt", receiptName: "Name to show on receipt (optional)", verifiedPreferences: "Payment is verified; preferences can no longer be changed.",
  },
};

function setLanguage(nextLanguage) {
  language = nextLanguage;
  document.documentElement.lang = language;
  document.querySelectorAll("[data-kn][data-en]").forEach((element) => {
    element.textContent = element.dataset[language];
  });
  languageToggle.textContent = language === "kn" ? "English" : "ಕನ್ನಡ";
  languageToggle.setAttribute("aria-label", language === "kn" ? "Switch language to English" : "ಭಾಷೆಯನ್ನು ಕನ್ನಡಕ್ಕೆ ಬದಲಿಸಿ");
  installMessage.textContent = "";
  if (auth.currentUser) {
    loadDonationHistory(auth.currentUser);
    loadCommunityContent();
    loadAdminReview(auth.currentUser);
    loadTrustDetails();
    authStatus.textContent = messages[language].signedIn(
      auth.currentUser.displayName || auth.currentUser.email || "Google account",
    );
  } else {
    authStatus.textContent = messages[language].signedOut;
  }
}

languageToggle?.addEventListener("click", () => setLanguage(language === "kn" ? "en" : "kn"));
installHelp?.addEventListener("click", () => {
  installMessage.textContent = language === "kn"
    ? "ಬ್ರೌಸರ್ ಮೆನು ತೆರೆಯಿರಿ ಮತ್ತು “Install app” ಅಥವಾ “Add to Home screen” ಆಯ್ಕೆ ಲಭ್ಯವಿದ್ದರೆ ಆರಿಸಿ."
    : "Open your browser menu and choose “Install app” or “Add to Home screen” if available.";
});

signInButton?.addEventListener("click", async () => {
  signInButton.disabled = true;
  authStatus.textContent = messages[language].signingIn;
  try {
    await signInWithPopup(auth, googleProvider);
  } catch (error) {
    console.error("Firebase Google sign-in failed:", error);
    authStatus.textContent = messages[language].signInError;
  } finally {
    signInButton.disabled = Boolean(auth.currentUser);
  }
});

signOutButton?.addEventListener("click", async () => {
  signOutButton.disabled = true;
  authStatus.textContent = messages[language].signingOut;
  try {
    await signOut(auth);
  } catch (error) {
    console.error("Firebase sign-out failed:", error);
    authStatus.textContent = messages[language].signOutError;
  } finally {
    signOutButton.disabled = false;
  }
});

async function loadAdminReview(user) {
  const requestId = ++adminReviewRequest;
  if (!adminSection || !adminList || !adminStatus) return;
  adminSection.hidden = true;
  adminList.replaceChildren();
  try {
    const profile = await getDoc(doc(db, "admins", user.uid));
    const isBootstrapAdmin = user.emailVerified &&
      (user.email || "").toLowerCase() === "mokshavriksha@gmail.com";
    if (!isBootstrapAdmin && !profile.exists()) return;
    if (requestId !== adminReviewRequest) return;
    adminSection.hidden = false;
    adminStatus.textContent = messages[language].adminLoading;
    const reviewQuery = query(
      collectionGroup(db, "donations"),
      where("paymentStatus", "in", ["initiated", "pending_verification", "unverified_user_reported"]),
    );
    const snapshot = await getDocs(reviewQuery);
    if (requestId !== adminReviewRequest) return;
    adminList.replaceChildren();
    if (snapshot.empty) {
      adminStatus.textContent = messages[language].adminEmpty;
      return;
    }
    adminStatus.textContent = "";
    snapshot.forEach((donationDoc) => {
      const donation = donationDoc.data();
      const record = document.createElement("article");
      record.className = "donation-record";
      const amount = document.createElement("h3");
      amount.textContent = new Intl.NumberFormat(language === "kn" ? "kn-IN" : "en-IN", {
        style: "currency", currency: "INR", maximumFractionDigits: 0,
      }).format(Number(donation.amountInr) || 0);
      const state = document.createElement("p");
      state.className = "donation-record-status";
      state.textContent = donationStatusLabel(donation.paymentStatus);
      const donor = document.createElement("p");
      donor.className = "helper";
      donor.textContent = `${messages[language].donor}: ${donation.userId || donationDoc.ref.parent.parent?.id || "—"}`;
      const category = document.createElement("p");
      category.className = "helper";
      category.textContent = `${messages[language].category}: ${String(donation.category || "—")}`;
      record.append(amount, state, donor, category);
      const receiptPreference = document.createElement("p");
      receiptPreference.className = "helper";
      receiptPreference.textContent = donation.wantsReceipt === true
        ? messages[language].receiptRequested
        : messages[language].receiptNotRequested;
      record.append(receiptPreference);
      if (donation.wantsReceipt === true && donation.hideDonorDetailsOnReceipt === true) {
        const privacy = document.createElement("p"); privacy.className = "helper";
        privacy.textContent = messages[language].donorHidden; record.append(privacy);
      } else if (donation.wantsReceipt === true && donation.receiptDonorName) {
        const receiptName = document.createElement("p"); receiptName.className = "helper";
        receiptName.textContent = `${messages[language].receiptNameAdmin}: ${String(donation.receiptDonorName)}`;
        record.append(receiptName);
      }
      if (donation.transactionRef || donation.upiTxnRef || donation.referenceNote) {
        const reference = document.createElement("p");
        reference.className = "helper";
        reference.textContent = `${messages[language].paymentReference}: ${[donation.transactionRef, donation.upiTxnRef, donation.referenceNote].filter(Boolean).join(" · ")}`;
        record.append(reference);
      }
      adminList.append(record);
    });
  } catch (error) {
    if (requestId !== adminReviewRequest) return;
    console.error("Could not load admin donation review queue:", error);
    adminSection.hidden = false;
    adminStatus.textContent = messages[language].adminError;
  }
}

async function loadCommunityContent() {
  const requestId = ++communityContentRequest;
  if (!eventsSection || !eventsList || !eventsStatus || !blessingsSection || !blessingsList || !blessingsStatus) return;
  eventsSection.hidden = false;
  blessingsSection.hidden = false;
  eventsStatus.textContent = messages[language].eventsLoading;
  blessingsStatus.textContent = messages[language].blessingsLoading;
  eventsList.replaceChildren();
  blessingsList.replaceChildren();
  try {
    const [eventSnapshot, blessingSnapshot] = await Promise.all([
      getDocs(query(collection(db, "events"), where("published", "==", true))),
      getDocs(query(collection(db, "blessings"), where("published", "==", true))),
    ]);
    if (requestId !== communityContentRequest || !auth.currentUser) return;
    const events = eventSnapshot.docs.map((item) => item.data()).sort((a, b) => {
      const left = a.createdAt?.toMillis?.() || 0;
      const right = b.createdAt?.toMillis?.() || 0;
      return right - left;
    });
    if (!events.length) eventsStatus.textContent = messages[language].eventsEmpty;
    else {
      eventsStatus.textContent = "";
      events.slice(0, 20).forEach((event) => {
        const card = document.createElement("article");
        card.className = "donation-record";
        const title = document.createElement("h3");
        title.textContent = language === "kn" ? (event.titleKn || event.titleEn || "") : (event.titleEn || event.titleKn || "");
        const date = document.createElement("p");
        date.className = "helper";
        date.textContent = [event.eventDateText, event.eventTimeText, language === "kn" ? event.locationKn : event.locationEn].filter(Boolean).join(" · ");
        const description = document.createElement("p");
        description.textContent = language === "kn" ? (event.descriptionKn || event.descriptionEn || "") : (event.descriptionEn || event.descriptionKn || "");
        card.append(title, date, description);
        if (event.cancelled === true) {
          const cancelled = document.createElement("p");
          cancelled.className = "donation-record-status";
          cancelled.textContent = language === "kn" ? "ಕಾರ್ಯಕ್ರಮ ರದ್ದಾಗಿದೆ" : "Event cancelled";
          card.append(cancelled);
        }
        eventsList.append(card);
      });
    }
    const blessings = blessingSnapshot.docs.map((item) => item.data()).sort((a, b) => {
      const left = a.createdAt?.toMillis?.() || 0;
      const right = b.createdAt?.toMillis?.() || 0;
      return right - left;
    });
    if (!blessings.length) blessingsStatus.textContent = messages[language].blessingsEmpty;
    else {
      blessingsStatus.textContent = "";
      blessings.slice(0, 20).forEach((blessing) => {
        const card = document.createElement("article");
        card.className = "donation-record";
        const title = document.createElement("h3");
        title.textContent = language === "kn" ? (blessing.titleKn || blessing.titleEn || "") : (blessing.titleEn || blessing.titleKn || "");
        const date = document.createElement("p");
        date.className = "helper";
        date.textContent = [blessing.dateText, blessing.category].filter(Boolean).join(" · ");
        const description = document.createElement("p");
        description.textContent = language === "kn" ? (blessing.descriptionKn || blessing.descriptionEn || "") : (blessing.descriptionEn || blessing.descriptionKn || "");
        card.append(title, date, description);
        if (typeof blessing.audioUrl === "string" && blessing.audioUrl.trim()) {
          try {
            const audioUrl = new URL(blessing.audioUrl);
            if (audioUrl.protocol === "https:") {
              const audio = document.createElement("audio");
              audio.controls = true;
              audio.preload = "none";
              audio.src = audioUrl.href;
              audio.setAttribute("aria-label", title.textContent);
              card.append(audio);
            }
          } catch { /* Ignore malformed media URLs from unpublished or legacy records. */ }
        } else {
          const unavailable = document.createElement("p");
          unavailable.className = "helper";
          unavailable.textContent = messages[language].audioUnavailable;
          card.append(unavailable);
        }
        blessingsList.append(card);
      });
    }
  } catch (error) {
    if (requestId !== communityContentRequest) return;
    console.error("Could not load published community content:", error);
    eventsStatus.textContent = messages[language].eventsError;
    blessingsStatus.textContent = messages[language].blessingsError;
  }
}

function donationStatusLabel(status) {
  const labels = {
    verified: messages[language].verified,
    pending_verification: messages[language].pending,
    initiated: messages[language].pending,
    unverified_user_reported: messages[language].reported,
    failed: messages[language].failed,
    cancelled: messages[language].cancelled,
  };
  return labels[status] || messages[language].pending;
}

async function loadTrustDetails() {
  const requestId = ++trustDetailsRequest;
  const displayLanguage = language;
  if (!trustSection || !trustContent) return;
  trustSection.hidden = true; trustContent.replaceChildren();
  try {
    const snap = await getDoc(doc(db, "matha_config", "main"));
    if (requestId !== trustDetailsRequest) return;
    if (!snap.exists()) return;
    const data = snap.data(); if (data.trustDetailsPublished !== true) return;
    const fields = displayLanguage === "kn"
      ? [["ಟ್ರಸ್ಟ್ ಹೆಸರು", data.trustNameKn], ["ವಿಳಾಸ", data.trustAddressKn], ["ಸಂಪರ್ಕ", data.trustContactKn], ["ರಸೀದಿ ಸೂಚನೆ", data.trustReceiptNotesKn]]
      : [["Trust name", data.trustNameEn], ["Address", data.trustAddressEn], ["Contact", data.trustContactEn], ["Receipt notes", data.trustReceiptNotesEn]];
    for (const [label, value] of fields) {
      if (typeof value !== "string" || !value.trim()) continue;
      const p = document.createElement("p"); const strong = document.createElement("strong"); strong.textContent = label + ": ";
      p.append(strong, document.createTextNode(value)); trustContent.append(p);
    }
    if (trustContent.childElementCount) trustSection.hidden = false;
  } catch (error) {
    if (requestId === trustDetailsRequest) console.error("Could not load published trust details:", error);
  }
}

function loadDonationHistory(user) {
  const requestId = ++donationHistoryRequest;
  if (stopDonationListener) stopDonationListener();
  if (!donationSection || !donationList || !donationStatus) return;
  donationSection.hidden = false;
  donationStatus.textContent = messages[language].loadingDonations;
  donationList.replaceChildren();
  const donationsQuery = query(
    collection(db, "users", user.uid, "donations"),
    orderBy("createdAt", "desc"),
  );
  stopDonationListener = onSnapshot(donationsQuery, (snapshot) => {
    if (requestId !== donationHistoryRequest) return;
    donationList.replaceChildren();
    if (snapshot.empty) {
      donationStatus.textContent = messages[language].noDonations;
      return;
    }
    donationStatus.textContent = "";
    snapshot.forEach((donationDoc) => {
      const donation = donationDoc.data();
      const item = document.createElement("article");
      item.className = "donation-record";
      const heading = document.createElement("h3");
      heading.textContent = new Intl.NumberFormat(language === "kn" ? "kn-IN" : "en-IN", {
        style: "currency", currency: "INR", maximumFractionDigits: 0,
      }).format(Number(donation.amountInr) || 0);
      const status = document.createElement("p");
      status.className = "donation-record-status";
      status.textContent = donationStatusLabel(donation.paymentStatus);
      const date = document.createElement("p");
      date.className = "helper";
      const createdAt = donation.createdAt?.toDate?.();
      date.textContent = createdAt
        ? new Intl.DateTimeFormat(language === "kn" ? "kn-IN" : "en-IN", { dateStyle: "medium" }).format(createdAt)
        : "";
      item.append(heading, status, date);
      if (donation.paymentStatus !== "verified") {
        const box = document.createElement("div"); box.className = "receipt-preferences";
        const wantLabel = document.createElement("label"); const want = document.createElement("input"); want.type = "checkbox"; want.checked = donation.wantsReceipt === true;
        wantLabel.append(want, document.createTextNode(" " + messages[language].receiptPreference));
        const hideLabel = document.createElement("label"); const hide = document.createElement("input"); hide.type = "checkbox"; hide.checked = donation.hideDonorDetailsOnReceipt === true;
        hideLabel.append(hide, document.createTextNode(" " + messages[language].hideDonor));
        const name = document.createElement("input"); name.type = "text"; name.maxLength = 100; name.value = donation.receiptDonorName || ""; name.placeholder = messages[language].receiptName; name.setAttribute("aria-label", messages[language].receiptName);
        const save = document.createElement("button"); save.type = "button"; save.textContent = messages[language].savePreferences;
        const feedback = document.createElement("p"); feedback.className = "helper"; feedback.setAttribute("role", "status");
        save.addEventListener("click", async () => {
          // Ignore controls left behind by a previous signed-in account.
          if (requestId !== donationHistoryRequest || auth.currentUser?.uid !== user.uid) return;
          save.disabled = true;
          try {
            await updateDoc(doc(db, "users", user.uid, "donations", donationDoc.id), { wantsReceipt: want.checked, hideDonorDetailsOnReceipt: hide.checked, receiptDonorName: name.value.trim(), updatedAt: serverTimestamp() });
            if (requestId !== donationHistoryRequest || auth.currentUser?.uid !== user.uid) return;
            feedback.textContent = messages[language].preferencesSaved;
          } catch (error) {
            console.error("Could not save receipt preferences:", error);
            if (requestId === donationHistoryRequest && auth.currentUser?.uid === user.uid) {
              feedback.textContent = messages[language].preferencesError;
            }
          } finally { save.disabled = false; }
        });
        box.append(wantLabel, hideLabel, name, save, feedback); item.append(box);
      }
      if (donation.paymentStatus === "verified" && donation.receiptNumber) {
        const receipt = document.createElement("p");
        receipt.className = "helper";
        receipt.textContent = `${messages[language].receipt}: ${donation.receiptNumber}`;
        item.append(receipt);
      }
      donationList.append(item);
    });
  }, (error) => {
    if (requestId !== donationHistoryRequest) return;
    console.error("Could not read this user's donation history:", error);
    donationStatus.textContent = messages[language].donationError;
  });
}

onAuthStateChanged(auth, (user) => {
  const signedIn = Boolean(user);
  if (!signedIn) donationHistoryRequest += 1;
  if (!signedIn && stopDonationListener) {
    stopDonationListener();
    stopDonationListener = null;
  }
  if (donationSection) donationSection.hidden = !signedIn;
  if (signedIn) {
    loadDonationHistory(user);
    loadCommunityContent();
    loadAdminReview(user);
    loadTrustDetails();
  } else {
    adminReviewRequest += 1;
    communityContentRequest += 1;
    trustDetailsRequest += 1;
    if (eventsSection) eventsSection.hidden = true;
    if (eventsList) eventsList.replaceChildren();
    if (blessingsSection) blessingsSection.hidden = true;
    if (blessingsList) blessingsList.replaceChildren();
    if (adminSection) adminSection.hidden = true;
    if (adminList) adminList.replaceChildren();
    if (trustSection) trustSection.hidden = true;
    if (trustContent) trustContent.replaceChildren();
    if (donationList) donationList.replaceChildren();
  }
  signInButton.hidden = signedIn;
  signInButton.disabled = signedIn;
  signOutButton.hidden = !signedIn;
  authStatus.textContent = signedIn
    ? messages[language].signedIn(user.displayName || user.email || "Google account")
    : messages[language].signedOut;
}, (error) => {
  console.error("Firebase authentication state could not be resolved:", error);
  donationHistoryRequest += 1;
  if (stopDonationListener) {
    stopDonationListener();
    stopDonationListener = null;
  }
  adminReviewRequest += 1;
  communityContentRequest += 1;
  trustDetailsRequest += 1;
  if (eventsSection) eventsSection.hidden = true;
  if (eventsList) eventsList.replaceChildren();
  if (blessingsSection) blessingsSection.hidden = true;
  if (blessingsList) blessingsList.replaceChildren();
  if (donationSection) donationSection.hidden = true;
  if (donationList) donationList.replaceChildren();
  if (adminSection) adminSection.hidden = true;
  if (adminList) adminList.replaceChildren();
  if (trustSection) trustSection.hidden = true;
  if (trustContent) trustContent.replaceChildren();
  signInButton.hidden = false;
  signInButton.disabled = false;
  signOutButton.hidden = true;
  authStatus.textContent = messages[language].authStateError;
});

if ("serviceWorker" in navigator && location.protocol !== "file:") {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("/service-worker.js").catch((error) => {
      console.warn("PWA offline support could not be enabled:", error);
    });
  });
}
