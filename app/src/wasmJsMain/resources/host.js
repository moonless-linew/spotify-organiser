"use strict";

(() => {
  const callback = new URL(location.href);
  if (callback.pathname === "/" && callback.searchParams.has("state") &&
      (callback.searchParams.has("code") || callback.searchParams.has("error"))) {
    history.replaceState(null, "", "/");
    if (window.opener) {
      window.opener.postMessage({ spotifyCallback: callback.href }, location.origin);
      window.close();
    }
    document.body.textContent = "Return to the Spotify Organiser tab to finish signing in.";
    return;
  }

  let opening;
  function database() {
    if (!opening) opening = new Promise((resolve, reject) => {
      const req = indexedDB.open("spotify-organiser-auth", 1);
      req.onupgradeneeded = () => req.result.createObjectStore("session");
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => { opening = null; reject(req.error); };
    });
    return opening;
  }

  async function transaction(mode, operation) {
    const db = await database();
    return new Promise((resolve, reject) => {
      const tx = db.transaction("session", mode);
      let result;
      tx.oncomplete = () => resolve(result);
      tx.onabort = () => reject(tx.error || new Error("Storage unavailable"));
      operation(tx.objectStore("session"), value => { result = value; });
    });
  }

  async function readSession() {
    const pair = await transaction("readonly", (store, finish) => {
      const key = store.get("key");
      const payload = store.get("payload");
      payload.onsuccess = () => finish([key.result, payload.result]);
    });
    const [key, payload] = pair;
    if (!payload) return null;
    const bytes = await crypto.subtle.decrypt({ name: "AES-GCM", iv: payload.iv }, key, payload.bytes);
    return new TextDecoder().decode(bytes);
  }

  async function writeSession(value) {
    if (value === null) {
      await transaction("readwrite", store => store.delete("payload"));
      return;
    }
    const candidate = await crypto.subtle.generateKey({ name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"]);
    const key = await transaction("readwrite", (store, finish) => {
      const req = store.get("key");
      req.onsuccess = () => {
        if (!req.result) store.add(candidate, "key");
        finish(req.result || candidate);
      };
    });
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const bytes = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, key, new TextEncoder().encode(value));
    await transaction("readwrite", store => store.put({ iv, bytes }, "payload"));
  }

  let cancelPrevious;
  function login(url, done, closed) {
    if (cancelPrevious) cancelPrevious();
    const popup = window.open(url, "organiser-spotify", "popup,width=520,height=740");
    if (!popup) { closed(); return; }
    const state = new URL(url).searchParams.get("state");
    function clean() {
      clearInterval(timer);
      window.removeEventListener("message", message);
      cancelPrevious = null;
    }
    function message(event) {
      if (event.source !== popup || event.origin !== location.origin || typeof event.data?.spotifyCallback !== "string") return;
      const target = new URL(event.data.spotifyCallback);
      if (target.origin !== location.origin || target.pathname !== "/" || target.searchParams.get("state") !== state) return;
      clean();
      done(target.href);
    }
    const timer = setInterval(() => { if (popup.closed) { clean(); closed(); } }, 500);
    cancelPrevious = () => { clean(); popup.close(); };
    window.addEventListener("message", message);
  }

  window.organiser = { readSession, writeSession, login };
  const app = document.createElement("script");
  app.src = "organiser.js";
  document.body.appendChild(app);
})();
