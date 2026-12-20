import { VEHICLE_CATALOG } from "./catalog-data.js";

export { VEHICLE_CATALOG };

export const RARITY_TIERS = {
  "Common":     { label: "Common",     baseXp: 50,   baseCoins: 15,  estimatedValueUsd: 28000,   color: "#8B929E" },
  "Uncommon":   { label: "Uncommon",   baseXp: 100,  baseCoins: 30,  estimatedValueUsd: 58000,   color: "#38BDF8" },
  "Rare":       { label: "Rare",       baseXp: 220,  baseCoins: 65,  estimatedValueUsd: 125000,  color: "#22C55E" },
  "Epic":       { label: "Epic",       baseXp: 450,  baseCoins: 125, estimatedValueUsd: 290000,  color: "#A855F7" },
  "Legendary":  { label: "Legendary",  baseXp: 850,  baseCoins: 250, estimatedValueUsd: 650000,  color: "#F59E0B" },
  "Mythic":     { label: "Mythic",     baseXp: 1400, baseCoins: 420, estimatedValueUsd: 1850000, color: "#FB7185" },
  "Ultra Rare": { label: "Ultra Rare", baseXp: 2000, baseCoins: 650, estimatedValueUsd: 3600000, color: "#E11D48" }
};

export const RARITY_ORDER = ["Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare"];

export const LEAGUE_TIERS = [
  { name: "Bronze",   minLevel: 1,  color: "#CD7F32" },
  { name: "Silver",   minLevel: 4,  color: "#C0C7D4" },
  { name: "Gold",     minLevel: 8,  color: "#F59E0B" },
  { name: "Platinum", minLevel: 14, color: "#38BDF8" },
  { name: "Diamond",  minLevel: 20, color: "#60A5FA" },
  { name: "Titanium", minLevel: 32, color: "#A78BFA" },
  { name: "Obsidian", minLevel: 50, color: "#94A3B8" },
  { name: "Apex",     minLevel: 80, color: "#E11D48" }
];

export const GERMAN_MAKES = new Set([
  "Mercedes-Benz", "BMW", "Audi", "Porsche", "Volkswagen", "Cupra",
  "Alpina", "Brabus", "RUF", "Opel", "Maybach", "Smart"
]);

export const MISSIONS = [
  { key: "daily_spot_1",       title: "Daily Reconnaissance", description: "Capture any verified vehicle today", cadence: "Daily",  target: 1, rewardXp: 120, rewardCoins: 50 },
  { key: "daily_high_res",     title: "Sharp Lens",           description: "Capture a clean photo scoring 70+ quality", cadence: "Daily",  target: 1, rewardXp: 150, rewardCoins: 65 },
  { key: "weekly_german_trio", title: "Autobahn Patrol",      description: "Spot 3 German machines this week", cadence: "Weekly", target: 3, rewardXp: 450, rewardCoins: 180 },
  { key: "weekly_rare_hunter", title: "Exotic Stalker",       description: "Catch 2 Rare or higher vehicles this week", cadence: "Weekly", target: 2, rewardXp: 600, rewardCoins: 250 }
];

export const DEFAULT_COSMETICS = ["carbon_std", "obsidian", "skin_carbon", "Street Spotter"];

export function rarityInfo(label) {
  return RARITY_TIERS[label] || RARITY_TIERS["Common"];
}

export function isRareOrHigher(rarity) {
  return RARITY_ORDER.indexOf(rarity) >= RARITY_ORDER.indexOf("Rare");
}

export function isLegendaryOrHigher(rarity) {
  return RARITY_ORDER.indexOf(rarity) >= RARITY_ORDER.indexOf("Legendary");
}

export function levelFromXp(xp) {
  const safeXp = Math.max(0, Math.floor(Number(xp) || 0));
  return Math.max(1, Math.min(200, 1 + Math.floor(Math.sqrt(safeXp / 120))));
}

export function xpForLevel(level) {
  const l = Math.max(1, Math.min(200, Math.floor(Number(level) || 1)));
  return (l - 1) * (l - 1) * 120;
}

export function leagueForLevel(level) {
  let result = LEAGUE_TIERS[0];
  for (const tier of LEAGUE_TIERS) {
    if (level >= tier.minLevel) result = tier;
  }
  return result;
}

export function estimateCatchRewards({ rarity, photoQualityScore = 80, isFirstOfModel = false, isImported = false }) {
  if (isImported) return { xp: 0, coins: 0 };
  const tier = rarityInfo(rarity);
  const qualityMult = photoQualityScore >= 85 ? 1.2 : photoQualityScore >= 70 ? 1.0 : 0.85;
  const firstBonusXp = isFirstOfModel ? 60 : 0;
  const firstBonusCoins = isFirstOfModel ? 25 : 0;
  const xp = Math.min(6000, Math.max(10, Math.round(tier.baseXp * qualityMult) + firstBonusXp));
  const coins = Math.min(1500, Math.max(5, Math.round(tier.baseCoins * qualityMult) + firstBonusCoins));
  return { xp, coins };
}

export function formatUsd(amount) {
  const n = Math.max(0, Number(amount) || 0);
  if (n >= 1_000_000) return `$${(n / 1_000_000).toFixed(2)}M`;
  if (n >= 1_000) return `$${Math.round(n / 1_000)}K`;
  return `$${Math.round(n)}`;
}

export function currentUtcDayKey(date = new Date()) {
  const y = date.getUTCFullYear();
  const m = String(date.getUTCMonth() + 1).padStart(2, "0");
  const d = String(date.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export function currentMondayWeekKey(date = new Date()) {
  const utc = new Date(Date.UTC(date.getUTCFullYear(), date.getUTCMonth(), date.getUTCDate()));
  const day = utc.getUTCDay(); // 0=Sun..6=Sat
  const diffToMonday = day === 0 ? -6 : 1 - day;
  utc.setUTCDate(utc.getUTCDate() + diffToMonday);
  return currentUtcDayKey(utc);
}

// Mirrors Android UsernameValidator.kt (min 2 digits / chiffres, length 3..28)
export const UsernameValidator = {
  MIN_LENGTH: 3,
  MAX_LENGTH: 28,
  MIN_DIGITS: 2,
  sanitize(raw) {
    return String(raw || "").trim().replace(/\s+/g, " ");
  },
  digitCount(raw) {
    const m = String(raw || "").match(/\d/g);
    return m ? m.length : 0;
  },
  getError(raw) {
    const s = this.sanitize(raw);
    if (!s) return "Enter a username.";
    if (s.length < this.MIN_LENGTH) return `Username must be at least ${this.MIN_LENGTH} characters.`;
    if (s.length > this.MAX_LENGTH) return `Username must be ${this.MAX_LENGTH} characters or fewer.`;
    if (!/^[a-zA-Z0-9_\-\s]+$/.test(s)) return "Use only letters, numbers, spaces, _ or -.";
    if (this.digitCount(s) < this.MIN_DIGITS) {
      return "Username must include at least 2 digits (chiffres), e.g. Alex07.";
    }
    return null;
  },
  ensureTwoDigits(raw) {
    let base = this.sanitize(raw).replace(/[^a-zA-Z0-9_\-\s]/g, "").slice(0, this.MAX_LENGTH - 2);
    if (!base) base = "Driver";
    const missing = Math.max(0, this.MIN_DIGITS - this.digitCount(base));
    if (missing === 0 && base.length >= this.MIN_LENGTH) return base.slice(0, this.MAX_LENGTH);
    let suffix = "";
    for (let i = 0; i < missing; i++) {
      suffix += String(Math.floor(Math.random() * 10));
    }
    const combined = `${base}${suffix}`;
    return combined.length >= this.MIN_LENGTH ? combined : `${combined}0${Math.floor(Math.random() * 10)}`;
  },
  generateGuestUsername() {
    const prefixes = ["Guest", "Spotter", "Apex", "Racer", "Driver", "Track"];
    const p = prefixes[Math.floor(Math.random() * prefixes.length)];
    const num = Math.floor(10 + Math.random() * 899);
    return `${p}_${num}`;
  }
};

export function matchCatalogByLabel(label) {
  if (!label) return null;
  const cleaned = String(label).toLowerCase().replace(/[_-]+/g, " ").replace(/\s+/g, " ").trim();
  if (!cleaned) return null;

  let best = null;
  let bestScore = 0;
  for (const entry of VEHICLE_CATALOG) {
    const make = entry.make.toLowerCase();
    const model = entry.model.toLowerCase();
    const full = `${make} ${model}`;
    let score = 0;
    if (cleaned === full || cleaned.includes(full)) score = 100 + model.length;
    else if (cleaned.includes(make) && cleaned.includes(model)) score = 80 + model.length;
    else if (model.length >= 3 && cleaned.includes(model)) score = 50 + model.length;
    else {
      const tokens = model.split(/\s+/).filter((t) => t.length >= 2);
      const hits = tokens.filter((t) => cleaned.includes(t)).length;
      if (tokens.length > 0 && hits === tokens.length) score = 60 + hits * 4;
      else if (cleaned.includes(make) && hits > 0) score = 40 + hits * 5;
    }
    if (score > bestScore) {
      bestScore = score;
      best = entry;
    }
  }
  return bestScore >= 40 ? best : null;
}

export function randomSightingId() {
  const arr = new Uint8Array(9);
  crypto.getRandomValues(arr);
  return "spot_" + Array.from(arr, (b) => b.toString(16).padStart(2, "0")).join("");
}
