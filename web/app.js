import { initializeApp } from "https://www.gstatic.com/firebasejs/13.4.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
} from "https://www.gstatic.com/firebasejs/13.4.0/firebase-auth.js";
import { firebaseConfig } from "./firebase-config.js";

const languageToggle = document.querySelector("#language-toggle");
const installHelp = document.querySelector("#install-help");
const installMessage = document.querySelector("#install-message");
const signInButton = document.querySelector("#sign-in");
const signOutButton = document.querySelector("#sign-out");
const authStatus = document.querySelector("#auth-status");
let language = "kn";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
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
  },
  en: {
    signedOut: "You are not signed in.",
    signingIn: "Signing in with Google…",
    signedIn: (name) => `Signed in as ${name}.`,
    signingOut: "Signing out…",
    signInError: "Sign-in failed. Enable Google sign-in in Firebase Authentication and check the authorised domain.",
    signOutError: "Could not sign out. Please try again.",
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

onAuthStateChanged(auth, (user) => {
  const signedIn = Boolean(user);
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
