"use strict";

(() => {
  const appRoot = new URL(".", document.currentScript.src);
  const callback = new URL(location.href);
  if (callback.pathname === appRoot.pathname && callback.searchParams.has("state") &&
      (callback.searchParams.has("code") || callback.searchParams.has("error"))) {
    history.replaceState(null, "", appRoot.pathname);
    if (window.opener) {
      window.opener.postMessage({ spotifyCallback: callback.href }, location.origin);
      window.close();
    }
    document.body.textContent = "Return to the Spotify Organiser tab to finish signing in.";
    return;
  }

  const databases = new Map();
  function database(name, store) {
    if (!databases.has(name)) databases.set(name, new Promise((resolve, reject) => {
      const req = indexedDB.open(name, 1);
      req.onupgradeneeded = () => req.result.createObjectStore(store);
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => { databases.delete(name); reject(req.error); };
    }));
    return databases.get(name);
  }

  async function transaction(mode, operation, name = "spotify-organiser-auth", storeName = "session") {
    const db = await database(name, storeName);
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, mode);
      let result;
      tx.oncomplete = () => resolve(result);
      tx.onabort = () => reject(tx.error || new Error("Storage unavailable"));
      operation(tx.objectStore(storeName), value => { result = value; });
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
      if (target.origin !== location.origin || target.pathname !== appRoot.pathname || target.searchParams.get("state") !== state) return;
      clean();
      done(target.href);
    }
    const timer = setInterval(() => { if (popup.closed) { clean(); closed(); } }, 500);
    cancelPrevious = () => { clean(); popup.close(); };
    window.addEventListener("message", message);
  }

  function readLibrary(account) {
    return transaction("readonly", (store, finish) => {
      const request = store.get(account);
      request.onsuccess = () => finish(request.result ?? null);
    }, "spotify-organiser-library", "collections");
  }

  function saveLibrary(account, value) {
    return transaction("readwrite", store => store.put(value, account), "spotify-organiser-library", "collections");
  }

  window.organiser = { redirectUri: appRoot.href, readSession, writeSession, readLibrary, saveLibrary, login };
  const app = document.createElement("script");
  app.src = "organiser.js";
  document.body.appendChild(app);
})();
