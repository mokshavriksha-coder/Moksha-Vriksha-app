const languageToggle = document.querySelector("#language-toggle");
const installHelp = document.querySelector("#install-help");
const installMessage = document.querySelector("#install-message");
let language = "kn";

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

if ("serviceWorker" in navigator && location.protocol !== "file:") {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("/service-worker.js").catch((error) => {
      console.warn("PWA offline support could not be enabled:", error);
    });
  });
}
