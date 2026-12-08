const installHelp = document.querySelector("#install-help");
const installMessage = document.querySelector("#install-message");
installHelp?.addEventListener("click", () => {
  installMessage.textContent = "Open your browser menu and choose “Install app” or “Add to Home screen” if available.";
});
if ("serviceWorker" in navigator && location.protocol !== "file:") {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("/service-worker.js").catch((error) => {
      console.warn("PWA offline support could not be enabled:", error);
    });
  });
}
