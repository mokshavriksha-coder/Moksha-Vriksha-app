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
  getFirestore,
  onSnapshot,
  orderBy,
  query,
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
let language = "kn";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
let stopDonationListener = null;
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
  },
  en: {
    signedOut: "You are not signed in.",
    signingIn: "Signing in with Google…",
    signedIn: (name) => `Signed in as ${name}.`,
    signingOut: "Signing out…",
    signInError: "Sign-in failed. Enable Google sign-in in Firebase Authentication and check the authorised domain.",
    signOutError: "Could not sign out. Please try again.",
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
  if (auth.currentUser) loadDonationHistory(auth.currentUser);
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

function loadDonationHistory(user) {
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
      if (donation.paymentStatus === "verified" && donation.receiptNumber) {
        const receipt = document.createElement("p");
        receipt.className = "helper";
        receipt.textContent = `${messages[language].receipt}: ${donation.receiptNumber}`;
        item.append(receipt);
      }
      donationList.append(item);
    });
  }, (error) => {
    console.error("Could not read this user's donation history:", error);
    donationStatus.textContent = messages[language].donationError;
  });
}

onAuthStateChanged(auth, (user) => {
  const signedIn = Boolean(user);
  if (!signedIn && stopDonationListener) {
    stopDonationListener();
    stopDonationListener = null;
  }
  if (donationSection) donationSection.hidden = !signedIn;
  if (signedIn) loadDonationHistory(user);
  signInButton.hidden = signedIn;
  signInButton.disabled = signedIn;
  signOutButton.hidden = !signedIn;
  authStatus.textContent = signedIn
    ? messages[language].signedIn(user.displayName || user.email || "Google account")
    : messages[language].signedOut;
});

if ("serviceWorker" in navigator && location.protocol !== "file:") {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("/service-worker.js").catch((error) => {
      console.warn("PWA offline support could not be enabled:", error);
    });
  });
}
