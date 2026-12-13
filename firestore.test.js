const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPrivateUserPayload(uid, ts) {
  return {
    userId: uid,
    username: "ApexSpotter",
    country: "Germany",
    city: "Stuttgart",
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
    unlockedCosmetics: ["carbon_std", "obsidian"],
    unlockedAchievements: [],
    followingUids: [],
    dailyStreak: 0,
    lastDailyClaimDay: "",
    lastSpotEpochMs: 0,
    shareLocationDefault: false,
    publicGarage: true,
    flagCount: 0,
    weeklyCaptureCount: 0,
    weeklyCaptureWeekKey: "2026-12-07",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPublicProfilePayload(uid, ts) {
  return {
    userId: uid,
    username: "ApexSpotter",
    country: "Germany",
    city: "Stuttgart",
    xp: 0,
    level: 1,
    totalSpots: 0,
    rareSpots: 0,
    legendarySpots: 0,
    activeTitle: "Street Spotter",
    activeFrame: "carbon_std",
    favoriteVehicle: "",
    publicGarage: true,
    followersCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSightingPayload(uid, ts) {
  return {
    userId: uid,
    manufacturer: "Mercedes-Benz",
    model: "CLS 63 AMG",
    generation: "C218",
    yearEstimate: "2012-2014",
    trim: "CLS 63 AMG S 4MATIC",
    rarity: "Epic",
    photoBase64: "abc123base64",
    studioPhotoBase64: "",
    perceptualHash: "a1b2c3d4e5f60718",
    photoQualityScore: 92,
    aiConfidenceModel: 96,
    aiConfidenceGeneration: 98,
    aiConfidenceVariant: 91,
    visualEvidence: "Quad trapezoidal exhausts, panamericana vents, V8 Biturbo badge",
    researchSources: "Mercedes-AMG Official Archive",
    userCorrected: false,
    locationCity: "Stuttgart",
    locationCountry: "Germany",
    favorite: false,
    imported: false,
    xpAwarded: 450,
    coinsAwarded: 120,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDiscoverPostPayload(uid, ts) {
  return {
    authorId: uid,
    authorUsername: "ApexSpotter",
    authorTitle: "Street Spotter",
    manufacturer: "Porsche",
    model: "911 GT3",
    generation: "992.1",
    yearEstimate: "2022-2024",
    trim: "GT3 Touring",
    rarity: "Legendary",
    photoBase64: "abc123base64",
    perceptualHash: "f1e2d3c4b5a69788",
    locationCity: "Munich",
    locationCountry: "Germany",
    likesCount: 0,
    commentsCount: 0,
    publicPost: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all CARING collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("player_profiles").where("publicGarage", "==", true).get());
  await assertFails(unauth.collection("discover_feed").where("publicPost", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validPrivateUserPayload(ALICE_UID, ts)));
});

test("Private user profile: owner create, bounded progression update, and anti-cheat / cross-user denials", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Create succeeds with valid initial state
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validPrivateUserPayload(ALICE_UID, ts))
  );

  // Legitimate spot progression update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 450,
      coins: 220,
      level: 2,
      totalSpots: 1,
      rareSpots: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: massive XP farming jump (+10000 in one write) fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 10500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ username: "Hijacked" })
  );
});

test("Personal garage sightings: create, list, partial update, cross-user isolation, and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_1").set(
      validSightingPayload(ALICE_UID, ts)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_1").update({
      favorite: true,
      trim: "CLS 63 AMG Performance Pack",
      studioPhotoBase64: "studioRenderedBase64",
      userCorrected: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Weekly capture quota: up to 250 succeeds, 251 is denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validPrivateUserPayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyCaptureCount: 250,
      weeklyCaptureWeekKey: "2026-12-07",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      weeklyCaptureCount: 251,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_2").set(
      validSightingPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Reject redundant @DocumentId `id` field
  const withId = validSightingPayload(ALICE_UID, ts);
  withId.id = "spot_3";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_3").set(withId)
  );

  // Bob cannot read Alice's garage
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("garage").get()
  );

  // Imported upload with 0 XP/coins succeeds, while imported upload claiming XP is denied
  const importedValid = {
    ...validSightingPayload(ALICE_UID, ts),
    manufacturer: "Imported",
    model: "Gallery Vehicle",
    generation: "Imported",
    yearEstimate: "N/A",
    trim: "Uploaded Photo",
    rarity: "Common",
    imported: true,
    xpAwarded: 0,
    coinsAwarded: 0,
  };
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("import_1").set(importedValid)
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("import_bad").set({
      ...importedValid,
      xpAwarded: 100,
    })
  );
});

test("Public profiles & Discover feed: filtered queries succeed; unfiltered scraping fails; likes & comments work", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("player_profiles").doc(ALICE_UID).set(validPublicProfilePayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("discover_feed").doc("post_1").set(validDiscoverPostPayload(ALICE_UID, ts))
  );

  // Filtered queries matching rules succeed
  await assertSucceeds(
    bobDb.collection("player_profiles").where("publicGarage", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("discover_feed").where("publicPost", "==", true).get()
  );

  // Unfiltered scraping fails
  await assertFails(bobDb.collection("player_profiles").get());
  await assertFails(bobDb.collection("discover_feed").get());

  // Bob can like & increment likesCount by +1
  await assertSucceeds(
    bobDb.collection("discover_feed").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("discover_feed").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot inflate likesCount by +100
  await assertFails(
    bobDb.collection("discover_feed").doc("post_1").update({
      likesCount: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can comment and increment commentsCount by +1
  await assertSucceeds(
    bobDb.collection("discover_feed").doc("post_1").collection("comments").doc("c_1").set({
      authorId: BOB_UID,
      authorUsername: "TrackHunter",
      text: "Unreal spec! Carbon ceramic brakes too.",
      publicPost: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("discover_feed").doc("post_1").update({
      commentsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Card skins, Grail wishlist, Streak freezes, Paint, GPS map coords, Crafting upgrade, and Crews", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // User with skins, wishlist, spotStreak, freezes, bounty, crew fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validPrivateUserPayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeCardSkin: "skin_prism",
      wishlistModels: ["porsche|911 gt3", "ferrari|f40"],
      spotStreak: 7,
      lastSpotDay: "2026-12-13",
      streakFreezes: 2,
      claimedBountyDay: "2026-12-13",
      xp: 3500,
      coins: 500,
      totalSpots: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Wishlist > 5 items fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wishlistModels: ["a|1", "a|2", "a|3", "a|4", "a|5", "a|6"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Streak freeze > 3 fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakFreezes: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Sighting with OEM paint + GPS coordinates + bounty 3x XP succeeds
  const richSighting = {
    ...validSightingPayload(ALICE_UID, ts),
    paintColor: "Oak Green Metallic",
    paintFinish: "Metallic",
    craftedFoil: false,
    latitude: 48.7758,
    longitude: 9.1829,
    xpAwarded: 3800,
    coinsAwarded: 900,
  };
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_rich").set(richSighting)
  );

  // Crafting duplicate upgrade (Epic -> Epic/craftedFoil or Rare -> Epic) succeeds once
  const commonSpot = {
    ...validSightingPayload(ALICE_UID, ts),
    rarity: "Common",
    craftedFoil: false,
    xpAwarded: 50,
    coinsAwarded: 15,
  };
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_craft").set(commonSpot)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_craft").update({
      rarity: "Uncommon",
      craftedFoil: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Second crafted upgrade on already-crafted card fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("garage").doc("spot_craft").update({
      rarity: "Rare",
      craftedFoil: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Crew create, Bob joins, Bob contributes stats, Bob leaves
  const crewPayload = {
    crewId: "crew_apex",
    name: "Apex Stuttgarters",
    tag: "APEX",
    ownerUid: ALICE_UID,
    ownerUsername: "ApexSpotter",
    memberUids: [ALICE_UID],
    weeklyValueUsd: 650000,
    weeklySpots: 1,
    weekKey: "2026-12-07",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertSucceeds(
    aliceDb.collection("crews").doc("crew_apex").set(crewPayload)
  );
  await assertSucceeds(
    bobDb.collection("crews").doc("crew_apex").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    bobDb.collection("crews").doc("crew_apex").update({
      weeklyValueUsd: 940000,
      weeklySpots: 2,
      weekKey: "2026-12-07",
      updatedAt: new Date(Date.now() - 600),
    })
  );
  // Non-member cannot update crew stats
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  await assertFails(
    charlieDb.collection("crews").doc("crew_apex").update({
      weeklyValueUsd: 9999999,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("crews").doc("crew_apex").update({
      memberUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

