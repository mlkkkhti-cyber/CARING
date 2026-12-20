import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  onAuthStateChanged,
  signOut
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js";
import {
  getFirestore,
  doc,
  collection,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  writeBatch,
  query,
  orderBy,
  limit,
  where,
  onSnapshot,
  serverTimestamp
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";

import {
  FIREBASE_CONFIG,
  FIRESTORE_DATABASE_ID,
  ROBOFLOW_ENDPOINT,
  ROBOFLOW_CONFIDENCE_THRESHOLD,
  WEEKLY_CAPTURE_LIMIT,
  MAX_PHOTO_BASE64_LEN
} from "./firebase-config.js";

import {
  VEHICLE_CATALOG,
  RARITY_ORDER,
  MISSIONS,
  DEFAULT_COSMETICS,
  GERMAN_MAKES,
  rarityInfo,
  isRareOrHigher,
  isLegendaryOrHigher,
  levelFromXp,
  xpForLevel,
  leagueForLevel,
  estimateCatchRewards,
  formatUsd,
  currentUtcDayKey,
  currentMondayWeekKey,
  UsernameValidator,
  matchCatalogByLabel,
  randomSightingId
} from "./catalog.js";

// Initialize Firebase sharing exact backend + named database as Android app
const firebaseApp = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(firebaseApp);
const db = getFirestore(firebaseApp, FIRESTORE_DATABASE_ID);
const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

// Local storage keys
const LS_LOCAL_SESSION = "caring_local_session_v1";
const LS_LOCAL_DATA = "caring_local_data_v1";
const LS_ROBOFLOW_KEY = "caring_roboflow_api_key_v1";

// App State
const state = {
  mode: null, // "cloud" | "local" | null
  authUser: null,
  localSession: null, // { username, isGuest }
  profile: null,
  garage: [],
  missions: {},
  feed: [],
  leaderboard: [],
  activeTab: "garage",
  rivalsTab: "feed",
  cardexRarity: "All",
  pendingPhoto: null, // { base64, aiBase64, hash, quality, lat, lng, previewUrl, aiMatch, aiConfidence }
  unsubs: [],
  deferredInstallPrompt: null,
  toastTimer: null
};

// DOM shortcut
const $ = (id) => document.getElementById(id);

function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (k === "className") node.className = v;
    else if (k === "style" && typeof v === "string") node.setAttribute("style", v);
    else if (k.startsWith("on") && typeof v === "function") node.addEventListener(k.slice(2).toLowerCase(), v);
    else if (v !== undefined && v !== null && v !== false) node.setAttribute(k, v === true ? "" : String(v));
  }
  for (const child of children.flat()) {
    if (child === null || child === undefined || child === false) continue;
    node.appendChild(typeof child === "string" || typeof child === "number" ? document.createTextNode(String(child)) : child);
  }
  return node;
}

function showToast(msg, ms = 3200) {
  const t = $("toast");
  t.textContent = msg;
  t.classList.remove("hidden");
  clearTimeout(state.toastTimer);
  state.toastTimer = setTimeout(() => t.classList.add("hidden"), ms);
}

function showAuthError(msg) {
  const box = $("auth-error");
  if (!msg) {
    box.classList.add("hidden");
    box.textContent = "";
    return;
  }
  box.textContent = msg;
  box.classList.remove("hidden");
}

function toImgSrc(rawBase64) {
  if (!rawBase64 || typeof rawBase64 !== "string") return "";
  if (rawBase64.startsWith("data:image/")) return rawBase64;
  return `data:image/jpeg;base64,${rawBase64}`;
}

function clearSubscriptions() {
  for (const unsub of state.unsubs) {
    try { unsub(); } catch (_) {}
  }
  state.unsubs = [];
}

function defaultProfile(userId, username) {
  return {
    userId,
    username: (username || "Driver_00").slice(0, 30),
    country: "",
    city: "",
    xp: 0,
    coins: 100,
    level: 1,
    totalSpots: 0,
    rareSpots: 0,
    legendarySpots: 0,
    favoriteVehicle: "",
    activeTitle: "Street Spotter",
    activeFrame: "carbon_std",
    activeBackground: "obsidian",
    activeCardSkin: "skin_carbon",
    unlockedCosmetics: [...DEFAULT_COSMETICS],
    unlockedAchievements: [],
    followingUids: [],
    dailyStreak: 0,
    lastDailyClaimDay: "",
    lastSpotEpochMs: 0,
    shareLocationDefault: true,
    publicGarage: true,
    flagCount: 0,
    weeklyCaptureCount: 0,
    weeklyCaptureWeekKey: currentMondayWeekKey()
  };
}

function loadLocalData(username) {
  try {
    const raw = localStorage.getItem(LS_LOCAL_DATA);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (parsed && parsed.profile) return parsed;
    }
  } catch (_) {}
  return {
    profile: defaultProfile("local_user", username),
    garage: [],
    missions: {}
  };
}

function saveLocalData() {
  if (state.mode !== "local") return;
  try {
    localStorage.setItem(LS_LOCAL_DATA, JSON.stringify({
      profile: state.profile,
      garage: state.garage,
      missions: state.missions
    }));
  } catch (_) {
    // Strip photos on storage quota exhaustion so metadata always persists
    try {
      const slim = state.garage.map((g, i) => (i < 10 ? g : { ...g, photoBase64: "" }));
      localStorage.setItem(LS_LOCAL_DATA, JSON.stringify({
        profile: state.profile,
        garage: slim,
        missions: state.missions
      }));
    } catch (__) {}
  }
}

// ============================================================
// AUTHENTICATION & LIVE SYNC SETUP
// ============================================================
async function enterCloudSession(user) {
  clearSubscriptions();
  state.mode = "cloud";
  state.authUser = user;
  state.localSession = null;
  localStorage.removeItem(LS_LOCAL_SESSION);

  $("auth-view").classList.add("hidden");
  $("app-shell").classList.remove("hidden");
  $("sync-pill").classList.add("live");
  $("sync-pill-text").textContent = "Live Sync";

  await ensureCloudUserDocs(user);

  const uid = user.uid;
  const userRef = doc(db, "users", uid);
  state.unsubs.push(onSnapshot(userRef, (snap) => {
    if (snap.exists()) {
      state.profile = { ...defaultProfile(uid, user.displayName || "Driver_00"), ...snap.data() };
      renderAll();
    }
  }, (err) => console.warn("user snap:", err.message)));

  const garageQuery = query(collection(db, "users", uid, "garage"), orderBy("createdAt", "desc"));
  state.unsubs.push(onSnapshot(garageQuery, (snap) => {
    state.garage = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    renderGarage();
    renderCardex();
  }, (err) => console.warn("garage snap:", err.message)));

  const missionsRef = collection(db, "users", uid, "missions");
  state.unsubs.push(onSnapshot(missionsRef, (snap) => {
    const map = {};
    snap.forEach((d) => { map[d.id] = d.data(); });
    state.missions = map;
    renderEvents();
  }, (err) => console.warn("missions snap:", err.message)));

  const feedQuery = query(
    collection(db, "discover_feed"),
    where("publicPost", "==", true),
    orderBy("createdAt", "desc"),
    limit(25)
  );
  state.unsubs.push(onSnapshot(feedQuery, (snap) => {
    state.feed = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    if (state.activeTab === "rivals" && state.rivalsTab === "feed") renderRivals();
  }, () => {
    // Fallback without orderBy if composite index missing
    const simpleFeed = query(collection(db, "discover_feed"), where("publicPost", "==", true), limit(25));
    state.unsubs.push(onSnapshot(simpleFeed, (snap) => {
      state.feed = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      if (state.activeTab === "rivals" && state.rivalsTab === "feed") renderRivals();
    }, (err2) => console.warn("feed snap:", err2.message)));
  }));

  const lbQuery = query(
    collection(db, "player_profiles"),
    where("publicGarage", "==", true),
    limit(50)
  );
  state.unsubs.push(onSnapshot(lbQuery, (snap) => {
    state.leaderboard = snap.docs
      .map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => (b.xp || 0) - (a.xp || 0))
      .slice(0, 30);
    if (state.activeTab === "rivals" && state.rivalsTab === "lb") renderRivals();
  }, (err) => console.warn("lb snap:", err.message)));

  renderAll();
  showToast("Synced live with CARING Cloud");
}

async function ensureCloudUserDocs(user) {
  const uid = user.uid;
  const userRef = doc(db, "users", uid);
  const snap = await getDoc(userRef);

  let chosenName = UsernameValidator.ensureTwoDigits(user.displayName || "Driver");
  const pendingLocal = localStorage.getItem(LS_LOCAL_SESSION);
  if (pendingLocal) {
    try {
      const parsed = JSON.parse(pendingLocal);
      if (parsed.username && !UsernameValidator.getError(parsed.username)) {
        chosenName = parsed.username;
      }
    } catch (_) {}
  }

  if (!snap.exists()) {
    const base = defaultProfile(uid, chosenName);
    await setDoc(userRef, {
      ...base,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    state.profile = base;
  } else {
    state.profile = { ...defaultProfile(uid, chosenName), ...snap.data() };
  }

  const pubRef = doc(db, "player_profiles", uid);
  const pubSnap = await getDoc(pubRef);
  if (!pubSnap.exists()) {
    const p = state.profile;
    await setDoc(pubRef, {
      userId: uid,
      username: (p.username || chosenName).slice(0, 30),
      country: (p.country || "").slice(0, 60),
      city: (p.city || "").slice(0, 60),
      xp: Math.max(0, Math.floor(p.xp || 0)),
      level: Math.max(1, Math.min(200, Math.floor(p.level || 1))),
      totalSpots: Math.max(0, Math.floor(p.totalSpots || 0)),
      rareSpots: Math.max(0, Math.floor(p.rareSpots || 0)),
      legendarySpots: Math.max(0, Math.floor(p.legendarySpots || 0)),
      activeTitle: (p.activeTitle || "Street Spotter").slice(0, 40),
      activeFrame: (p.activeFrame || "carbon_std").slice(0, 40),
      activeCardSkin: (p.activeCardSkin || "skin_carbon").slice(0, 40),
      favoriteVehicle: (p.favoriteVehicle || "").slice(0, 100),
      publicGarage: p.publicGarage !== false,
      followersCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  }
}

function enterLocalSession(username, isGuest) {
  clearSubscriptions();
  state.mode = "local";
  state.authUser = null;
  state.localSession = { username, isGuest };
  localStorage.setItem(LS_LOCAL_SESSION, JSON.stringify(state.localSession));

  const data = loadLocalData(username);
  data.profile.username = username;
  state.profile = data.profile;
  state.garage = data.garage || [];
  state.missions = data.missions || {};
  state.feed = [];
  state.leaderboard = [];
  saveLocalData();

  $("auth-view").classList.add("hidden");
  $("app-shell").classList.remove("hidden");
  $("sync-pill").classList.remove("live");
  $("sync-pill-text").textContent = isGuest ? "Guest (Local)" : "Local Mode";
  renderAll();
  showToast(`Welcome, ${username}`);
}

async function handleGoogleSignIn() {
  showAuthError("");
  try {
    const res = await signInWithPopup(auth, googleProvider);
    if (res && res.user) await enterCloudSession(res.user);
  } catch (err) {
    const code = err?.code || "";
    if (
      code === "auth/popup-blocked" ||
      code === "auth/operation-not-supported-in-this-environment" ||
      code === "auth/popup-closed-by-user"
    ) {
      if (code === "auth/popup-closed-by-user") {
        showAuthError("Sign-in window closed. Try again or use Guest / Username mode.");
        return;
      }
      try {
        await signInWithRedirect(auth, googleProvider);
        return;
      } catch (e2) {
        showAuthError(e2?.message || "Google Sign-In failed on this browser.");
        return;
      }
    }
    showAuthError(
      code === "auth/unauthorized-domain"
        ? "This hosting domain needs to be added to Firebase Console → Authentication → Settings → Authorized domains."
        : (err?.message || "Could not sign in with Google.")
    );
  }
}

// ============================================================
// IMAGE PROCESSING, PERCEPTUAL dHASH, ROBOFLOW AI
// ============================================================
function loadImageFromFile(file) {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      URL.revokeObjectURL(url);
      resolve(img);
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error("Could not read image."));
    };
    img.src = url;
  });
}

function resizeToJpegBase64(img, maxDim, quality) {
  const scale = Math.min(1, maxDim / Math.max(img.naturalWidth || 1, img.naturalHeight || 1));
  const w = Math.max(1, Math.round(img.naturalWidth * scale));
  const h = Math.max(1, Math.round(img.naturalHeight * scale));
  const canvas = document.createElement("canvas");
  canvas.width = w;
  canvas.height = h;
  const ctx = canvas.getContext("2d");
  ctx.drawImage(img, 0, 0, w, h);
  const dataUrl = canvas.toDataURL("image/jpeg", quality);
  return {
    dataUrl,
    raw: dataUrl.split(",")[1] || "",
    width: w,
    height: h
  };
}

function computeDHash(img) {
  const canvas = document.createElement("canvas");
  canvas.width = 9;
  canvas.height = 8;
  const ctx = canvas.getContext("2d");
  ctx.drawImage(img, 0, 0, 9, 8);
  const data = ctx.getImageData(0, 0, 9, 8).data;
  const gray = [];
  for (let i = 0; i < data.length; i += 4) {
    gray.push(data[i] * 0.299 + data[i + 1] * 0.587 + data[i + 2] * 0.114);
  }
  let bits = "";
  for (let y = 0; y < 8; y++) {
    for (let x = 0; x < 8; x++) {
      bits += gray[y * 9 + x] > gray[y * 9 + x + 1] ? "1" : "0";
    }
  }
  let hex = "";
  for (let i = 0; i < 64; i += 4) {
    hex += parseInt(bits.slice(i, i + 4), 2).toString(16);
  }
  return hex; // 16 hex chars (matches firestore.rules size 8..64)
}

function estimateQualityScore(img, base64Len) {
  const pixels = (img.naturalWidth || 0) * (img.naturalHeight || 0);
  let score = 60;
  if (pixels >= 1200000) score += 20;
  else if (pixels >= 400000) score += 12;
  if (base64Len >= 60000) score += 15;
  else if (base64Len >= 25000) score += 8;
  return Math.max(40, Math.min(98, score));
}

async function detectWithRoboflow(rawBase64) {
  const apiKey = (localStorage.getItem(LS_ROBOFLOW_KEY) || "").trim();
  if (!apiKey) return { status: "no_key" };

  try {
    const url = `${ROBOFLOW_ENDPOINT}?api_key=${encodeURIComponent(apiKey)}`;
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: rawBase64
    });
    if (!res.ok) return { status: "error", message: `AI returned HTTP ${res.status}` };
    const json = await res.json();
    const preds = Array.isArray(json.predictions) ? json.predictions : [];
    preds.sort((a, b) => (b.confidence || 0) - (a.confidence || 0));
    const best = preds[0];
    if (!best || (best.confidence || 0) < ROBOFLOW_CONFIDENCE_THRESHOLD) {
      return {
        status: "low_conf",
        label: best?.class || "",
        confidence: Math.round((best?.confidence || 0) * 100)
      };
    }
    const matched = matchCatalogByLabel(best.class);
    return {
      status: matched ? "match" : "unmapped",
      label: best.class,
      confidence: Math.round((best.confidence || 0) * 100),
      entry: matched
    };
  } catch (err) {
    return { status: "error", message: err?.message || "AI request failed" };
  }
}

function getCurrentLocation() {
  return new Promise((resolve) => {
    if (!navigator.geolocation) return resolve(null);
    navigator.geolocation.getCurrentPosition(
      (pos) => resolve({ lat: pos.coords.latitude, lng: pos.coords.longitude }),
      () => resolve(null),
      { timeout: 4500, maximumAge: 60000 }
    );
  });
}

async function handlePhotoSelected(file) {
  if (!file) return;
  const aiStatus = $("spot-ai-status");
  aiStatus.classList.remove("hidden", "match", "warn");
  aiStatus.textContent = "Processing photo...";

  try {
    const img = await loadImageFromFile(file);
    const aiImg = resizeToJpegBase64(img, 800, 0.80);

    // Ensure card photo fits safely under firestore.rules 450000 char cap
    let card = resizeToJpegBase64(img, 720, 0.72);
    for (const [dim, q] of [[680, 0.60], [600, 0.48], [520, 0.36], [420, 0.30]]) {
      if (card.raw.length <= MAX_PHOTO_BASE64_LEN) break;
      card = resizeToJpegBase64(img, dim, q);
    }

    const hash = computeDHash(img);
    const quality = estimateQualityScore(img, card.raw.length);

    $("spot-preview").src = card.dataUrl;
    $("spot-preview").classList.remove("hidden");
    $("spot-placeholder").classList.add("hidden");
    $("spot-catch-btn").disabled = false;

    state.pendingPhoto = {
      base64: card.raw,
      aiBase64: aiImg.raw,
      hash,
      quality,
      lat: null,
      lng: null,
      aiMatch: null,
      aiConfidence: 0,
      aiLabel: ""
    };

    // Location & AI run in parallel
    const [loc, ai] = await Promise.all([
      getCurrentLocation(),
      detectWithRoboflow(aiImg.raw)
    ]);

    if (loc && state.pendingPhoto) {
      state.pendingPhoto.lat = loc.lat;
      state.pendingPhoto.lng = loc.lng;
    }

    if (ai.status === "match" && ai.entry) {
      state.pendingPhoto.aiMatch = ai.entry;
      state.pendingPhoto.aiConfidence = ai.confidence;
      state.pendingPhoto.aiLabel = ai.label;
      aiStatus.classList.add("match");
      aiStatus.textContent = `AI Match: ${ai.entry.make} ${ai.entry.model} (${ai.confidence}% confidence)`;
      populateSpotSelect("");
      $("spot-vehicle-select").value = ai.entry.id;
      $("spot-trim").value = ai.entry.trims?.[0] || "Standard";
    } else if (ai.status === "no_key") {
      aiStatus.classList.add("warn");
      aiStatus.textContent = "Photo ready! Pick the car below (or paste your Roboflow key in Profile for auto-ID).";
    } else if (ai.status === "low_conf") {
      aiStatus.classList.add("warn");
      aiStatus.textContent = `Not confident enough (${ai.confidence}% ${ai.label}). Please confirm the vehicle below.`;
    } else if (ai.status === "unmapped") {
      aiStatus.classList.add("warn");
      aiStatus.textContent = `AI saw "${ai.label}" (${ai.confidence}%). Pick the closest catalog entry below.`;
    } else {
      aiStatus.classList.add("warn");
      aiStatus.textContent = `${ai.message || "AI unavailable"}. Pick the vehicle manually below.`;
    }
  } catch (err) {
    aiStatus.classList.add("warn");
    aiStatus.textContent = err?.message || "Failed to load image.";
  }
}

// ============================================================
// GAMEPLAY MUTATIONS (MATCHING firestore.rules EXACTLY)
// ============================================================
function computeMissionIncrements(entry, quality) {
  const updates = [];
  for (const m of MISSIONS) {
    const existing = state.missions[m.key];
    let hit = false;
    if (m.key === "daily_spot_1") hit = true;
    if (m.key === "daily_high_res" && quality >= 70) hit = true;
    if (m.key === "weekly_german_trio" && GERMAN_MAKES.has(entry.make)) hit = true;
    if (m.key === "weekly_rare_hunter" && isRareOrHigher(entry.rarity)) hit = true;
    if (!hit) continue;

    const prevProg = existing?.progress || 0;
    if (prevProg >= m.target) continue;
    const nextProg = Math.min(m.target, prevProg + 1);
    updates.push({
      missionKey: m.key,
      cadence: m.cadence,
      progress: nextProg,
      target: m.target,
      completed: nextProg >= m.target,
      claimed: existing?.claimed === true,
      exists: Boolean(existing)
    });
  }
  return updates;
}

async function handleCatchSubmit() {
  const photo = state.pendingPhoto;
  if (!photo) return showToast("Add a vehicle photo first.");

  const selectedId = $("spot-vehicle-select").value;
  const entry = VEHICLE_CATALOG.find((v) => v.id === selectedId);
  if (!entry) return showToast("Choose a vehicle from the catalog.");

  const p = state.profile;
  const weekKey = currentMondayWeekKey();
  const weeklyCount = p.weeklyCaptureWeekKey === weekKey ? (p.weeklyCaptureCount || 0) : 0;
  if (weeklyCount >= WEEKLY_CAPTURE_LIMIT) {
    return showToast(`Weekly capture limit reached (${WEEKLY_CAPTURE_LIMIT}/week).`);
  }

  const trim = ($("spot-trim").value.trim() || entry.trims?.[0] || "Standard").slice(0, 80);
  const paintColor = $("spot-color").value.trim().slice(0, 60);
  const city = ($("spot-city").value.trim() || p.city || "").slice(0, 60);
  const country = ($("spot-country").value.trim() || p.country || "").slice(0, 60);
  const sharePublic = $("spot-share-public").checked;

  const isFirstOfModel = !state.garage.some((g) => g.manufacturer === entry.make && g.model === entry.model);
  const { xp: gainXp, coins: gainCoins } = estimateCatchRewards({
    rarity: entry.rarity,
    photoQualityScore: photo.quality,
    isFirstOfModel,
    isImported: false
  });

  const nextXp = Math.max(0, Math.floor((p.xp || 0) + gainXp));
  const nextCoins = Math.max(0, Math.floor((p.coins || 0) + gainCoins));
  const nextLevel = levelFromXp(nextXp);
  const nextTotalSpots = Math.floor((p.totalSpots || 0) + 1);
  const nextRareSpots = Math.floor((p.rareSpots || 0) + (isRareOrHigher(entry.rarity) ? 1 : 0));
  const nextLegendSpots = Math.floor((p.legendarySpots || 0) + (isLegendaryOrHigher(entry.rarity) ? 1 : 0));
  const nextWeekly = weeklyCount + 1;
  const favVehicle = (p.favoriteVehicle || `${entry.make} ${entry.model}`).slice(0, 100);
  const sightingId = randomSightingId();
  const userCorrected = !(photo.aiMatch && photo.aiMatch.id === entry.id);
  const conf = photo.aiMatch && photo.aiMatch.id === entry.id ? photo.aiConfidence : 75;
  const missionUpdates = computeMissionIncrements(entry, photo.quality);

  const btn = $("spot-catch-btn");
  btn.disabled = true;
  btn.textContent = "Saving Catch...";

  try {
    if (state.mode === "cloud" && state.authUser) {
      const uid = state.authUser.uid;
      const batch = writeBatch(db);

      const sightingDoc = {
        userId: uid,
        manufacturer: entry.make.slice(0, 60),
        model: entry.model.slice(0, 80),
        generation: entry.gen.slice(0, 60),
        yearEstimate: entry.years.slice(0, 30),
        trim,
        rarity: entry.rarity,
        photoBase64: photo.base64,
        perceptualHash: photo.hash,
        photoQualityScore: Math.round(photo.quality),
        aiConfidenceModel: conf,
        aiConfidenceGeneration: Math.max(0, conf - 4),
        aiConfidenceVariant: Math.max(0, conf - 8),
        visualEvidence: (photo.aiLabel ? `Roboflow label: ${photo.aiLabel}` : "Web/iPhone PWA verified capture").slice(0, 800),
        researchSources: "CARING AutomotiveCatalog".slice(0, 800),
        userCorrected,
        locationCity: city,
        locationCountry: country,
        favorite: false,
        imported: false,
        xpAwarded: gainXp,
        coinsAwarded: gainCoins,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      if (paintColor) sightingDoc.paintColor = paintColor;
      if (typeof photo.lat === "number") sightingDoc.latitude = photo.lat;
      if (typeof photo.lng === "number") sightingDoc.longitude = photo.lng;

      batch.set(doc(db, "users", uid, "garage", sightingId), sightingDoc);

      batch.update(doc(db, "users", uid), {
        xp: nextXp,
        coins: nextCoins,
        level: nextLevel,
        totalSpots: nextTotalSpots,
        rareSpots: nextRareSpots,
        legendarySpots: nextLegendSpots,
        favoriteVehicle: favVehicle,
        lastSpotEpochMs: Date.now(),
        weeklyCaptureCount: nextWeekly,
        weeklyCaptureWeekKey: weekKey,
        updatedAt: serverTimestamp()
      });

      batch.update(doc(db, "player_profiles", uid), {
        xp: nextXp,
        level: nextLevel,
        totalSpots: nextTotalSpots,
        rareSpots: nextRareSpots,
        legendarySpots: nextLegendSpots,
        favoriteVehicle: favVehicle,
        updatedAt: serverTimestamp()
      });

      if (sharePublic) {
        const feedDoc = {
          authorId: uid,
          authorUsername: (p.username || "Driver_00").slice(0, 30),
          authorTitle: (p.activeTitle || "Street Spotter").slice(0, 40),
          manufacturer: entry.make.slice(0, 60),
          model: entry.model.slice(0, 80),
          generation: entry.gen.slice(0, 60),
          yearEstimate: entry.years.slice(0, 30),
          trim,
          rarity: entry.rarity,
          photoBase64: photo.base64,
          perceptualHash: photo.hash,
          locationCity: city,
          locationCountry: country,
          likesCount: 0,
          commentsCount: 0,
          publicPost: true,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        };
        if (paintColor) feedDoc.paintColor = paintColor;
        if (typeof photo.lat === "number") feedDoc.latitude = photo.lat;
        if (typeof photo.lng === "number") feedDoc.longitude = photo.lng;
        batch.set(doc(db, "discover_feed", sightingId), feedDoc);
      }

      for (const mu of missionUpdates) {
        const mRef = doc(db, "users", uid, "missions", mu.missionKey);
        if (mu.exists) {
          batch.update(mRef, {
            progress: mu.progress,
            completed: mu.completed,
            claimed: mu.claimed,
            updatedAt: serverTimestamp()
          });
        } else {
          batch.set(mRef, {
            userId: uid,
            missionKey: mu.missionKey,
            cadence: mu.cadence,
            progress: mu.progress,
            target: mu.target,
            completed: mu.completed,
            claimed: mu.claimed,
            updatedAt: serverTimestamp()
          });
        }
      }

      await batch.commit();
    } else {
      // Local mode
      state.garage.unshift({
        id: sightingId,
        manufacturer: entry.make,
        model: entry.model,
        generation: entry.gen,
        yearEstimate: entry.years,
        trim,
        rarity: entry.rarity,
        paintColor,
        photoBase64: photo.base64,
        locationCity: city,
        locationCountry: country,
        favorite: false,
        xpAwarded: gainXp,
        coinsAwarded: gainCoins,
        createdAtMs: Date.now()
      });
      state.profile = {
        ...p,
        xp: nextXp,
        coins: nextCoins,
        level: nextLevel,
        totalSpots: nextTotalSpots,
        rareSpots: nextRareSpots,
        legendarySpots: nextLegendSpots,
        favoriteVehicle: favVehicle,
        lastSpotEpochMs: Date.now(),
        weeklyCaptureCount: nextWeekly,
        weeklyCaptureWeekKey: weekKey
      };
      for (const mu of missionUpdates) {
        state.missions[mu.missionKey] = {
          missionKey: mu.missionKey,
          cadence: mu.cadence,
          progress: mu.progress,
          target: mu.target,
          completed: mu.completed,
          claimed: mu.claimed
        };
      }
      saveLocalData();
      renderAll();
    }

    // Reset spot form
    state.pendingPhoto = null;
    $("spot-preview").classList.add("hidden");
    $("spot-preview").src = "";
    $("spot-placeholder").classList.remove("hidden");
    $("spot-ai-status").classList.add("hidden");
    $("spot-camera-input").value = "";
    $("spot-gallery-input").value = "";
    $("spot-color").value = "";

    showToast(`Caught ${entry.make} ${entry.model}! +${gainXp} XP, +${gainCoins} coins`);
    switchTab("garage");
  } catch (err) {
    console.error("catch failed:", err);
    showToast(`Could not save catch: ${err?.message || "error"}`);
  } finally {
    btn.disabled = !state.pendingPhoto;
    btn.textContent = "Catch & Add to Garage";
  }
}

async function toggleFavorite(item) {
  const next = !item.favorite;
  if (state.mode === "cloud" && state.authUser) {
    try {
      await updateDoc(doc(db, "users", state.authUser.uid, "garage", item.id), {
        favorite: next,
        updatedAt: serverTimestamp()
      });
    } catch (err) {
      showToast(err?.message || "Could not update favorite.");
    }
  } else {
    item.favorite = next;
    saveLocalData();
    renderGarage();
  }
}

async function removeSighting(item) {
  if (!confirm(`Delete ${item.manufacturer} ${item.model} from your garage?`)) return;
  if (state.mode === "cloud" && state.authUser) {
    try {
      await deleteDoc(doc(db, "users", state.authUser.uid, "garage", item.id));
      try { await deleteDoc(doc(db, "discover_feed", item.id)); } catch (_) {}
      showToast("Removed from Garage");
    } catch (err) {
      showToast(err?.message || "Delete failed.");
    }
  } else {
    state.garage = state.garage.filter((g) => g.id !== item.id);
    saveLocalData();
    renderGarage();
    renderCardex();
    showToast("Removed from Garage");
  }
}

async function claimDailyReward() {
  const p = state.profile;
  const today = currentUtcDayKey();
  if (p.lastDailyClaimDay === today) return showToast("Already claimed today!");

  const nextStreak = (p.dailyStreak || 0) + 1;
  const rewardCoins = Math.min(200, 40 + nextStreak * 10);
  const rewardXp = 60;
  const nextXp = (p.xp || 0) + rewardXp;
  const nextCoins = (p.coins || 0) + rewardCoins;
  const nextLevel = levelFromXp(nextXp);

  if (state.mode === "cloud" && state.authUser) {
    try {
      const uid = state.authUser.uid;
      const batch = writeBatch(db);
      batch.update(doc(db, "users", uid), {
        xp: nextXp,
        coins: nextCoins,
        level: nextLevel,
        dailyStreak: nextStreak,
        lastDailyClaimDay: today,
        updatedAt: serverTimestamp()
      });
      batch.update(doc(db, "player_profiles", uid), {
        xp: nextXp,
        level: nextLevel,
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      showToast(`Daily Bonus: +${rewardXp} XP, +${rewardCoins} coins!`);
    } catch (err) {
      showToast(err?.message || "Claim failed.");
    }
  } else {
    state.profile = { ...p, xp: nextXp, coins: nextCoins, level: nextLevel, dailyStreak: nextStreak, lastDailyClaimDay: today };
    saveLocalData();
    renderAll();
    showToast(`Daily Bonus: +${rewardXp} XP, +${rewardCoins} coins!`);
  }
}

async function claimMission(mission) {
  const existing = state.missions[mission.key];
  if (!existing || !existing.completed || existing.claimed) return;

  const p = state.profile;
  const nextXp = (p.xp || 0) + mission.rewardXp;
  const nextCoins = (p.coins || 0) + mission.rewardCoins;
  const nextLevel = levelFromXp(nextXp);

  if (state.mode === "cloud" && state.authUser) {
    try {
      const uid = state.authUser.uid;
      const batch = writeBatch(db);
      batch.update(doc(db, "users", uid, "missions", mission.key), {
        progress: existing.progress,
        completed: true,
        claimed: true,
        updatedAt: serverTimestamp()
      });
      batch.update(doc(db, "users", uid), {
        xp: nextXp,
        coins: nextCoins,
        level: nextLevel,
        updatedAt: serverTimestamp()
      });
      batch.update(doc(db, "player_profiles", uid), {
        xp: nextXp,
        level: nextLevel,
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      showToast(`Claimed ${mission.title}: +${mission.rewardXp} XP, +${mission.rewardCoins} coins`);
    } catch (err) {
      showToast(err?.message || "Could not claim mission.");
    }
  } else {
    state.missions[mission.key] = { ...existing, claimed: true };
    state.profile = { ...p, xp: nextXp, coins: nextCoins, level: nextLevel };
    saveLocalData();
    renderAll();
    showToast(`Claimed ${mission.title}: +${mission.rewardXp} XP, +${mission.rewardCoins} coins`);
  }
}

async function saveProfileSettings() {
  const newName = UsernameValidator.sanitize($("p-username").value);
  const err = UsernameValidator.getError(newName);
  if (err) return showToast(err);
  const city = $("p-city").value.trim().slice(0, 60);
  const country = $("p-country").value.trim().slice(0, 60);

  if (state.mode === "cloud" && state.authUser) {
    try {
      const uid = state.authUser.uid;
      const batch = writeBatch(db);
      batch.update(doc(db, "users", uid), { username: newName, city, country, updatedAt: serverTimestamp() });
      batch.update(doc(db, "player_profiles", uid), { username: newName, city, country, updatedAt: serverTimestamp() });
      await batch.commit();
      showToast("Profile updated & synced live!");
    } catch (e) {
      showToast(e?.message || "Update failed.");
    }
  } else {
    state.profile = { ...state.profile, username: newName, city, country };
    state.localSession = { ...(state.localSession || {}), username: newName };
    localStorage.setItem(LS_LOCAL_SESSION, JSON.stringify(state.localSession));
    saveLocalData();
    renderAll();
    showToast("Profile saved locally");
  }
}

// ============================================================
// RENDERING (Safe DOM API — no raw innerHTML with user strings)
// ============================================================
function renderAll() {
  if (!state.profile) return;
  renderGarage();
  renderCardex();
  renderEvents();
  renderRivals();
  renderProfile();
  const weekKey = currentMondayWeekKey();
  const count = state.profile.weeklyCaptureWeekKey === weekKey ? (state.profile.weeklyCaptureCount || 0) : 0;
  $("spot-weekly-cap").textContent = `${count} / ${WEEKLY_CAPTURE_LIMIT} this week`;
}

function renderGarage() {
  const p = state.profile;
  if (!p) return;

  const xp = Math.max(0, Math.floor(p.xp || 0));
  const lvl = levelFromXp(xp);
  const curLvlXp = xpForLevel(lvl);
  const nextLvlXp = xpForLevel(Math.min(200, lvl + 1));
  const span = Math.max(1, nextLvlXp - curLvlXp);
  const pct = Math.max(0, Math.min(100, Math.round(((xp - curLvlXp) / span) * 100)));
  const league = leagueForLevel(lvl);
  const totalValue = state.garage.reduce((sum, g) => sum + rarityInfo(g.rarity).estimatedValueUsd, 0);

  $("g-username").textContent = p.username || "Driver_00";
  $("g-subtitle").textContent = `${p.activeTitle || "Street Spotter"} • ${state.mode === "cloud" ? "Synced with Android" : "Local Device"}`;
  $("g-league").textContent = league.name;
  $("g-league").style.color = league.color;
  $("g-level-label").textContent = `Level ${lvl}`;
  $("g-xp-label").textContent = `${xp - curLvlXp} / ${span} XP`;
  $("g-xp-bar").style.width = `${pct}%`;
  $("g-spots").textContent = String(state.garage.length || p.totalSpots || 0);
  $("g-coins").textContent = String(p.coins || 0);
  $("g-value").textContent = formatUsd(totalValue);
  $("g-count").textContent = `${state.garage.length} vehicle${state.garage.length === 1 ? "" : "s"}`;

  const list = $("garage-list");
  list.innerHTML = "";
  if (state.garage.length === 0) {
    list.appendChild(el("div", { className: "empty-state", style: "grid-column:1/-1;" },
      el("strong", {}, "Your garage is empty"),
      el("span", {}, "Tap the Spot button to snap a car photo and add your first catch!")
    ));
    return;
  }

  for (const item of state.garage) {
    const r = rarityInfo(item.rarity);
    const thumb = item.photoBase64
      ? el("img", { className: "car-thumb", src: toImgSrc(item.photoBase64), alt: `${item.manufacturer} ${item.model}`, loading: "lazy" })
      : el("div", { className: "car-thumb-placeholder" }, "No Photo");
    const locText = [item.locationCity, item.locationCountry].filter(Boolean).join(", ");
    const subParts = [item.generation, item.trim, locText].filter(Boolean).join(" • ");

    list.appendChild(el("article", { className: "car-card", style: `border-top: 3px solid ${r.color};` },
      thumb,
      el("div", { className: "car-body" },
        el("div", { className: "car-head" },
          el("div", {},
            el("div", { className: "car-make" }, item.manufacturer || "Unknown"),
            el("div", { className: "car-model" }, item.model || "Vehicle")
          ),
          el("span", { className: "rarity-pill", style: `color:${r.color};` }, r.label)
        ),
        el("div", { className: "car-sub" }, subParts || item.yearEstimate || ""),
        el("div", { className: "car-actions" },
          el("button", {
            type: "button",
            className: item.favorite ? "btn-primary" : "btn-ghost",
            onClick: () => toggleFavorite(item)
          }, item.favorite ? "★ Favorite" : "☆ Favorite"),
          el("button", {
            type: "button",
            className: "btn-danger",
            onClick: () => removeSighting(item)
          }, "Delete")
        )
      )
    ));
  }
}

function renderCardex() {
  const caughtSet = new Set(state.garage.map((g) => `${g.manufacturer}::${g.model}`.toLowerCase()));
  const search = ($("cardex-search").value || "").trim().toLowerCase();

  const chips = $("cardex-chips");
  if (!chips.hasChildNodes()) {
    for (const r of ["All", ...RARITY_ORDER]) {
      chips.appendChild(el("button", {
        type: "button",
        className: `chip${state.cardexRarity === r ? " active" : ""}`,
        onClick: () => {
          state.cardexRarity = r;
          chips.querySelectorAll(".chip").forEach((c) => c.classList.toggle("active", c.textContent === r));
          renderCardex();
        }
      }, r));
    }
  }

  let totalCaught = 0;
  for (const v of VEHICLE_CATALOG) {
    if (caughtSet.has(`${v.make}::${v.model}`.toLowerCase())) totalCaught++;
  }
  $("cx-count").textContent = `${totalCaught} / ${VEHICLE_CATALOG.length} caught`;

  const filtered = VEHICLE_CATALOG.filter((v) => {
    if (state.cardexRarity !== "All" && v.rarity !== state.cardexRarity) return false;
    if (search && !`${v.make} ${v.model} ${v.gen}`.toLowerCase().includes(search)) return false;
    return true;
  });

  const list = $("cardex-list");
  list.innerHTML = "";
  if (filtered.length === 0) {
    list.appendChild(el("div", { className: "empty-state" }, "No vehicles match your search."));
    return;
  }

  for (const v of filtered.slice(0, 120)) {
    const isCaught = caughtSet.has(`${v.make}::${v.model}`.toLowerCase());
    const r = rarityInfo(v.rarity);
    list.appendChild(el("div", { className: `catalog-item${isCaught ? " caught" : ""}` },
      el("div", {},
        el("div", { style: "font-size:11px; color:var(--muted); font-weight:700; text-transform:uppercase;" }, `${v.make} • ${v.years}`),
        el("div", { style: "font-weight:800; font-size:15px;" }, `${v.model}${isCaught ? "  ✓" : ""}`),
        el("div", { style: "font-size:12px; color:var(--silver);" }, `${v.gen} • ${formatUsd(r.estimatedValueUsd)}`)
      ),
      el("span", { className: "rarity-pill", style: `color:${r.color};` }, r.label)
    ));
  }
}

function renderEvents() {
  const p = state.profile;
  if (!p) return;
  const today = currentUtcDayKey();
  const claimedToday = p.lastDailyClaimDay === today;
  const streak = p.dailyStreak || 0;
  $("daily-streak-lbl").textContent = `Streak: ${streak} day${streak === 1 ? "" : "s"}`;
  $("claim-daily-btn").disabled = claimedToday;
  $("claim-daily-btn").textContent = claimedToday ? "Claimed" : "Claim";
  $("daily-reward-desc").textContent = claimedToday
    ? "Come back tomorrow for your next streak reward."
    : `Next reward: +60 XP & +${Math.min(200, 40 + (streak + 1) * 10)} coins`;

  const list = $("missions-list");
  list.innerHTML = "";
  for (const m of MISSIONS) {
    const st = state.missions[m.key] || { progress: 0, target: m.target, completed: false, claimed: false };
    const pct = Math.max(0, Math.min(100, Math.round(((st.progress || 0) / m.target) * 100)));
    const canClaim = st.completed && !st.claimed;
    list.appendChild(el("div", { className: "mission-card" },
      el("div", { className: "mission-top" },
        el("div", { className: "mission-title" }, m.title),
        el("span", { className: "rarity-pill", style: "color:var(--cyan);" }, m.cadence)
      ),
      el("div", { className: "mission-desc" }, `${m.description} (+${m.rewardXp} XP, +${m.rewardCoins} coins)`),
      el("div", { className: "progress-track", style: "margin-bottom:10px;" },
        el("div", { className: "progress-fill", style: `width:${pct}%;` })
      ),
      el("div", { style: "display:flex; justify-content:space-between; align-items:center;" },
        el("span", { style: "font-size:12px; color:var(--silver);" }, `${st.progress || 0} / ${m.target}`),
        el("button", {
          type: "button",
          className: canClaim ? "btn-primary" : "btn-ghost",
          disabled: !canClaim,
          style: "min-height:42px; padding:0 14px; font-size:12.5px;",
          onClick: () => claimMission(m)
        }, st.claimed ? "Claimed ✓" : canClaim ? "Claim Reward" : "In Progress")
      )
    ));
  }
}

function renderRivals() {
  const box = $("rivals-content");
  box.innerHTML = "";
  $("seg-feed-btn").classList.toggle("active", state.rivalsTab === "feed");
  $("seg-lb-btn").classList.toggle("active", state.rivalsTab === "lb");

  if (state.mode !== "cloud") {
    box.appendChild(el("div", { className: "empty-state" },
      el("strong", {}, "Sign in with Google for Live Feed & Leaderboard"),
      el("span", {}, "Local/Guest mode keeps your garage on this device. Connect Google in Profile to see live catches from Android & iPhone players.")
    ));
    return;
  }

  if (state.rivalsTab === "feed") {
    if (state.feed.length === 0) {
      box.appendChild(el("div", { className: "empty-state" }, "No public catches yet. Spot a car and share it live!"));
      return;
    }
    const grid = el("div", { className: "car-grid" });
    for (const post of state.feed) {
      const r = rarityInfo(post.rarity);
      const loc = [post.locationCity, post.locationCountry].filter(Boolean).join(", ");
      const img = post.photoBase64
        ? el("img", { className: "car-thumb", src: toImgSrc(post.photoBase64), alt: `${post.manufacturer} ${post.model}`, loading: "lazy" })
        : el("div", { className: "car-thumb-placeholder" }, "Shared Spot");
      grid.appendChild(el("article", { className: "car-card", style: `border-top: 3px solid ${r.color};` },
        img,
        el("div", { className: "car-body" },
          el("div", { className: "car-head" },
            el("div", {},
              el("div", { className: "car-make" }, post.manufacturer || ""),
              el("div", { className: "car-model" }, post.model || "")
            ),
            el("span", { className: "rarity-pill", style: `color:${r.color};` }, r.label)
          ),
          el("div", { className: "car-sub" }, `Spotted by ${post.authorUsername || "Driver"}${loc ? " • " + loc : ""}`)
        )
      ));
    }
    box.appendChild(grid);
  } else {
    if (state.leaderboard.length === 0) {
      box.appendChild(el("div", { className: "empty-state" }, "Leaderboard is warming up."));
      return;
    }
    state.leaderboard.forEach((row, i) => {
      box.appendChild(el("div", { className: "lb-row" },
        el("div", { className: "lb-rank" }, `#${i + 1}`),
        el("div", { className: "lb-info" },
          el("div", { className: "lb-name" }, row.username || "Driver"),
          el("div", { className: "lb-meta" }, `Lv ${row.level || 1} • ${row.totalSpots || 0} spots`)
        ),
        el("div", { className: "lb-score" }, `${(row.xp || 0).toLocaleString()} XP`)
      ));
    });
  }
}

function renderProfile() {
  const p = state.profile;
  if (!p) return;
  $("p-username").value = p.username || "";
  $("p-city").value = p.city || "";
  $("p-country").value = p.country || "";
  updateDigitHint($("p-username"), $("p-username-hint"), $("p-digit-count"));
  $("p-roboflow-key").value = localStorage.getItem(LS_ROBOFLOW_KEY) || "";

  if (state.mode === "cloud" && state.authUser) {
    $("p-sync-title").textContent = "Live Cloud Sync Active";
    $("p-sync-desc").textContent = `Signed in as ${state.authUser.email || state.authUser.displayName || "Google Account"}. Every catch syncs live with the CARING Android app.`;
    $("p-google-btn").classList.add("hidden");
  } else {
    $("p-sync-title").textContent = "Local Device Mode";
    $("p-sync-desc").textContent = "Connect with the same Google account you use on Android to sync your garage & feed live.";
    $("p-google-btn").classList.remove("hidden");
  }
}

function populateSpotSelect(filterText) {
  const sel = $("spot-vehicle-select");
  const prevVal = sel.value;
  const q = (filterText || "").trim().toLowerCase();
  const list = q
    ? VEHICLE_CATALOG.filter((v) => `${v.make} ${v.model} ${v.gen}`.toLowerCase().includes(q))
    : VEHICLE_CATALOG;

  sel.innerHTML = "";
  for (const v of list) {
    sel.appendChild(el("option", { value: v.id }, `${v.make} ${v.model} (${v.rarity})`));
  }
  if (prevVal && list.some((v) => v.id === prevVal)) sel.value = prevVal;
}

function updateDigitHint(input, hintEl, countEl) {
  const val = input.value;
  const d = UsernameValidator.digitCount(val);
  countEl.textContent = `${d}/2 digits`;
  const err = UsernameValidator.getError(val);
  if (!val.trim()) {
    hintEl.textContent = "Requires at least 2 digits (0–9)";
    hintEl.className = "";
  } else if (err) {
    hintEl.textContent = err;
    hintEl.className = "bad";
  } else {
    hintEl.textContent = "Valid username!";
    hintEl.className = "ok";
  }
}

function switchTab(tab) {
  state.activeTab = tab;
  document.querySelectorAll(".view-panel").forEach((s) => s.classList.toggle("active", s.id === `tab-${tab}`));
  document.querySelectorAll(".nav-item").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
  if (tab === "rivals") renderRivals();
  if (tab === "profile") renderProfile();
}

// ============================================================
// INSTALL BANNER (iOS Safari + Chrome PWA)
// ============================================================
function setupInstallPrompt() {
  const isStandalone = window.matchMedia("(display-mode: standalone)").matches || window.navigator.standalone === true;
  if (isStandalone) return;

  const isIos = /iphone|ipad|ipod/i.test(navigator.userAgent);
  const isSafari = /safari/i.test(navigator.userAgent) && !/crios|fxios|edgios/i.test(navigator.userAgent);

  if (isIos && isSafari) {
    $("install-banner-text").textContent = "On iPhone: tap Share (↑) then \"Add to Home Screen\" to install CARING.";
    $("install-banner-btn").textContent = "Got it";
    $("install-banner").classList.remove("hidden");
    $("install-banner-btn").onclick = () => $("install-banner").classList.add("hidden");
  }

  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    $("install-banner-text").textContent = "Install CARING on your home screen for full-screen app mode.";
    $("install-banner-btn").textContent = "Install";
    $("install-banner").classList.remove("hidden");
    $("install-banner-btn").onclick = async () => {
      if (!state.deferredInstallPrompt) return;
      state.deferredInstallPrompt.prompt();
      await state.deferredInstallPrompt.userChoice;
      state.deferredInstallPrompt = null;
      $("install-banner").classList.add("hidden");
    };
  });
}

// ============================================================
// WIRE EVENTS & BOOT
// ============================================================
function wireEvents() {
  $("google-signin-btn").addEventListener("click", handleGoogleSignIn);
  $("p-google-btn").addEventListener("click", handleGoogleSignIn);

  $("auth-username").addEventListener("input", () => {
    updateDigitHint($("auth-username"), $("auth-username-hint"), $("auth-digit-count"));
  });
  $("p-username").addEventListener("input", () => {
    updateDigitHint($("p-username"), $("p-username-hint"), $("p-digit-count"));
  });

  $("suggest-name-btn").addEventListener("click", () => {
    $("auth-username").value = UsernameValidator.generateGuestUsername();
    updateDigitHint($("auth-username"), $("auth-username-hint"), $("auth-digit-count"));
  });

  $("username-login-btn").addEventListener("click", () => {
    const clean = UsernameValidator.sanitize($("auth-username").value);
    const err = UsernameValidator.getError(clean);
    if (err) return showAuthError(err);
    showAuthError("");
    enterLocalSession(clean, false);
  });

  $("guest-login-btn").addEventListener("click", () => {
    showAuthError("");
    enterLocalSession(UsernameValidator.generateGuestUsername(), true);
  });

  document.querySelectorAll(".nav-item").forEach((btn) => {
    btn.addEventListener("click", () => switchTab(btn.dataset.tab));
  });

  $("cardex-search").addEventListener("input", renderCardex);
  $("spot-search-filter").addEventListener("input", (e) => populateSpotSelect(e.target.value));
  $("spot-vehicle-select").addEventListener("change", (e) => {
    const entry = VEHICLE_CATALOG.find((v) => v.id === e.target.value);
    if (entry && entry.trims?.[0]) $("spot-trim").value = entry.trims[0];
  });
  $("spot-camera-input").addEventListener("change", (e) => handlePhotoSelected(e.target.files?.[0]));
  $("spot-gallery-input").addEventListener("change", (e) => handlePhotoSelected(e.target.files?.[0]));
  $("spot-catch-btn").addEventListener("click", handleCatchSubmit);

  $("claim-daily-btn").addEventListener("click", claimDailyReward);
  $("seg-feed-btn").addEventListener("click", () => { state.rivalsTab = "feed"; renderRivals(); });
  $("seg-lb-btn").addEventListener("click", () => { state.rivalsTab = "lb"; renderRivals(); });

  $("p-save-btn").addEventListener("click", saveProfileSettings);
  $("p-save-key-btn").addEventListener("click", () => {
    const key = $("p-roboflow-key").value.trim();
    if (key) {
      localStorage.setItem(LS_ROBOFLOW_KEY, key);
      showToast("AI API key saved on this device");
    } else {
      localStorage.removeItem(LS_ROBOFLOW_KEY);
      showToast("AI API key cleared");
    }
  });

  $("signout-btn").addEventListener("click", async () => {
    clearSubscriptions();
    localStorage.removeItem(LS_LOCAL_SESSION);
    state.mode = null;
    state.profile = null;
    state.localSession = null;
    if (auth.currentUser) {
      try { await signOut(auth); } catch (_) {}
    }
    $("app-shell").classList.add("hidden");
    $("auth-view").classList.remove("hidden");
    showToast("Signed out");
  });
}

async function boot() {
  populateSpotSelect("");
  wireEvents();
  setupInstallPrompt();

  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }

  try {
    await getRedirectResult(auth);
  } catch (err) {
    showAuthError(err?.message || "Redirect sign-in did not complete.");
  }

  onAuthStateChanged(auth, (user) => {
    if (user) {
      enterCloudSession(user).catch((err) => {
        console.error("enterCloudSession error:", err);
        showAuthError(err?.message || "Could not load your synced profile.");
      });
    } else if (!state.mode) {
      const saved = localStorage.getItem(LS_LOCAL_SESSION);
      if (saved) {
        try {
          const parsed = JSON.parse(saved);
          if (parsed?.username) {
            enterLocalSession(parsed.username, Boolean(parsed.isGuest));
          }
        } catch (_) {}
      }
    }
  });
}

boot();
