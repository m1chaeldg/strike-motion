const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_bowler_123";
const BOB_UID = "bob_bowler_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  const epochDay = Math.floor(Date.now() / 86400000);
  return {
    userId: uid,
    displayName: "Strike Ace",
    bestScore: 215,
    careerMatches: 5,
    careerStrikes: 24,
    strikeCoins: 650,
    giftTokens: 2,
    rewardMeterPoints: 45,
    dailyStreak: 3,
    lastPlayEpochDay: epochDay,
    totalStars: 18,
    selectedLaneTheme: "SUNLIT_MAPLE",
    selectedPinSetTheme: "CLASSIC_RED",
    selectedBallTheme: "CORAL_SWIRL",
    loadoutHatId: "hat_arcade_cap",
    loadoutCostumeId: "costume_classic_polo",
    loadoutEyewearId: "eye_none",
    loadoutTitleId: "title_rookie",
    loadoutSkinTone: 1,
    loadoutHairColor: 2,
    ownedCosmeticIds: ["hat_arcade_cap"],
    giftBoardUnlockKeys: ["retro_lanes::hat_arcade_cap"],
    unlockedAchievementIds: ["FIRST_STRIKE", "CLUB_200"],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validMatchPayload(uid, playedAtMs, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    playerName: "Strike Ace",
    winnerName: "Strike Ace",
    winnerScore: 215,
    finalScore: 215,
    strikes: 6,
    spares: 3,
    totalStrikes: 6,
    playerCount: 1,
    bumpersUsed: false,
    ballThemeName: "CORAL_SWIRL",
    gameMode: "STANDARD",
    frameCount: 10,
    specialLaneId: "",
    playedAtMs,
    createdAt: now,
    ...overrides,
  };
}

function validLeaderboardPayload(uid, mode, sourceMatchId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Strike Ace",
    visibility: "PUBLIC",
    gameMode: mode,
    highScore: 215,
    strikes: 6,
    spares: 3,
    bumpersUsed: false,
    ballThemeName: "CORAL_SWIRL",
    specialLaneId: "",
    titleId: "title_rookie",
    hatId: "hat_arcade_cap",
    costumeId: "costume_classic_polo",
    eyewearId: "eye_none",
    skinToneIndex: 1,
    hairColorIndex: 0,
    sourceMatchId,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

// ---- 1. UNAUTHENTICATED ACCESS DENIED ----

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const playedAt = Date.now() - 20000;

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc(`m_${playedAt}`)
      .set(validMatchPayload(ALICE_UID, playedAt))
  );
  await assertFails(
    unauthDb
      .collection("leaderboard_entries")
      .where("visibility", "==", "PUBLIC")
      .get()
  );
});

// ---- 2. PROFILE ANTI-CHEAT, CATALOG ALLOWLISTS & ECONOMY CAPS ----

test("Owner profile supports legitimate gameplay progression and blocks coin/token/cosmetic cheating", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  // Fresh account (0 matches, starter 1 gift token, mid-match FIRST_STRIKE) succeeds
  await assertSucceeds(
    aliceRef.set(
      validProfilePayload(ALICE_UID, {
        bestScore: 0,
        careerMatches: 0,
        careerStrikes: 0,
        strikeCoins: 0,
        giftTokens: 1,
        rewardMeterPoints: 0,
        dailyStreak: 0,
        lastPlayEpochDay: 0,
        totalStars: 2,
        loadoutHatId: "hat_none",
        ownedCosmeticIds: [],
        giftBoardUnlockKeys: [],
        unlockedAchievementIds: ["FIRST_STRIKE"],
      })
    )
  );

  // Legitimate match completion update (+1 match, +180 coins, +1 gift token, unlocked cosmetic)
  await assertSucceeds(
    aliceRef.update({
      bestScore: 215,
      careerMatches: 1,
      careerStrikes: 6,
      strikeCoins: 180,
      giftTokens: 2,
      rewardMeterPoints: 40,
      dailyStreak: 1,
      lastPlayEpochDay: Math.floor(Date.now() / 86400000),
      totalStars: 10,
      ownedCosmeticIds: ["hat_arcade_cap"],
      loadoutHatId: "hat_arcade_cap",
      unlockedAchievementIds: ["FIRST_STRIKE", "CLUB_200"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Anti-cheat: block massive coin injection (+50,000 coins without playing matches)
  await assertFails(
    aliceRef.update({
      strikeCoins: 50000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: block massive gift token injection (+500 tokens)
  await assertFails(
    aliceRef.update({
      giftTokens: 500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: block equipping an unowned legendary hat
  await assertFails(
    aliceRef.update({
      loadoutHatId: "hat_royal_crown",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: block injecting fake/dummy cosmetic IDs or fake achievements
  await assertFails(
    aliceRef.update({
      ownedCosmeticIds: ["hat_arcade_cap", "hat_hacked_godmode"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceRef.update({
      unlockedAchievementIds: ["FIRST_STRIKE", "CLUB_200", "FAKE_ACHIEVEMENT"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: block fake lane theme or fake stars beyond formula
  await assertFails(
    aliceRef.update({
      selectedLaneTheme: "HACKED_LANE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceRef.update({
      totalStars: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: block deleting profile to reset economy/history, and block cross-user reads
  await assertFails(aliceRef.delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Anti-cheat: fresh account cannot start with hacked 10,000 coins or CLUB_200 at 0 matches
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(
      validProfilePayload(BOB_UID, {
        careerMatches: 0,
        careerStrikes: 0,
        bestScore: 0,
        dailyStreak: 0,
        strikeCoins: 10000,
        loadoutHatId: "hat_none",
        ownedCosmeticIds: [],
        giftBoardUnlockKeys: [],
        unlockedAchievementIds: [],
      })
    )
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(
      validProfilePayload(BOB_UID, {
        careerMatches: 0,
        careerStrikes: 0,
        bestScore: 0,
        dailyStreak: 0,
        strikeCoins: 0,
        loadoutHatId: "hat_none",
        ownedCosmeticIds: [],
        giftBoardUnlockKeys: [],
        unlockedAchievementIds: ["CLUB_200"],
      })
    )
  );
});

test("Arcade mini-games and Pro Shop wardrobe updates succeed with zero bowling careerMatches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);
  const epochDay = Math.floor(Date.now() / 86400000);

  // Player starts with arcade coins, gift tokens, and daily streak before playing bowling
  await assertSucceeds(
    aliceRef.set(
      validProfilePayload(ALICE_UID, {
        bestScore: 0,
        careerMatches: 0,
        careerStrikes: 0,
        strikeCoins: 600,
        giftTokens: 2,
        rewardMeterPoints: 75,
        dailyStreak: 2,
        lastPlayEpochDay: epochDay,
        totalStars: 0,
        loadoutHatId: "hat_none",
        selectedBallTheme: "CORAL_SWIRL",
        ownedCosmeticIds: [],
        giftBoardUnlockKeys: [],
        unlockedAchievementIds: [],
      })
    )
  );

  // Player earns more arcade rewards, buys/equips wardrobe cosmetics & ball/lane themes (matchDelta == 0)
  await assertSucceeds(
    aliceRef.update({
      strikeCoins: 950,
      giftTokens: 3,
      rewardMeterPoints: 20,
      dailyStreak: 3,
      selectedLaneTheme: "COSMIC_GLOW",
      selectedPinSetTheme: "NEON_CYBER",
      selectedBallTheme: "AQUA_WAVE",
      ownedCosmeticIds: ["hat_arcade_cap", "costume_retro_stripes", "ball_theme_AQUA_WAVE"],
      giftBoardUnlockKeys: ["retro_lanes::hat_arcade_cap"],
      loadoutHatId: "hat_arcade_cap",
      loadoutCostumeId: "costume_retro_stripes",
      loadoutSkinTone: 3,
      loadoutHairColor: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// ---- 3. IMMUTABLE MATCHES & MATHEMATICAL BOWLING SCORE PROOF ----

test("Matches enforce mathematical bowling scoring, valid modes, deterministic IDs, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceMatches = aliceDb.collection("users").doc(ALICE_UID).collection("matches");

  // Empty subcollection list succeeds
  await assertSucceeds(aliceMatches.limit(30).get());

  // Valid 10-frame STANDARD match succeeds
  const ts1 = Date.now() - 30000;
  await assertSucceeds(
    aliceMatches.doc(`m_${ts1}`).set(validMatchPayload(ALICE_UID, ts1))
  );

  // Valid 10-frame perfect 300 game (12 strikes, 0 spares) succeeds
  const tsPerfect = Date.now() - 25000;
  await assertSucceeds(
    aliceMatches.doc(`m_${tsPerfect}`).set(
      validMatchPayload(ALICE_UID, tsPerfect, {
        winnerScore: 300,
        finalScore: 300,
        strikes: 12,
        spares: 0,
        totalStrikes: 12,
      })
    )
  );

  // Valid 6-player 15-frame KNOCKOUT match (finalScore 390, 14 strikes) succeeds
  const tsKo = Date.now() - 20000;
  await assertSucceeds(
    aliceMatches.doc(`m_${tsKo}`).set(
      validMatchPayload(ALICE_UID, tsKo, {
        gameMode: "KNOCKOUT",
        playerCount: 6,
        frameCount: 15,
        winnerScore: 390,
        finalScore: 390,
        strikes: 14,
        spares: 0,
        totalStrikes: 38,
      })
    )
  );

  // Anti-cheat: impossible 300 score with 0 strikes and 0 spares -> BLOCKED
  const tsFake1 = Date.now() - 18000;
  await assertFails(
    aliceMatches.doc(`m_${tsFake1}`).set(
      validMatchPayload(ALICE_UID, tsFake1, {
        winnerScore: 300,
        finalScore: 300,
        strikes: 0,
        spares: 0,
        totalStrikes: 0,
      })
    )
  );

  // Anti-cheat: impossible perfect 300 with only 11 strikes -> BLOCKED
  const tsFake2 = Date.now() - 17000;
  await assertFails(
    aliceMatches.doc(`m_${tsFake2}`).set(
      validMatchPayload(ALICE_UID, tsFake2, {
        winnerScore: 300,
        finalScore: 300,
        strikes: 11,
        spares: 0,
        totalStrikes: 11,
      })
    )
  );

  // Anti-cheat: impossible low score (50) with 8 strikes -> BLOCKED
  const tsFake3 = Date.now() - 16000;
  await assertFails(
    aliceMatches.doc(`m_${tsFake3}`).set(
      validMatchPayload(ALICE_UID, tsFake3, {
        winnerScore: 50,
        finalScore: 50,
        strikes: 8,
        spares: 0,
        totalStrikes: 8,
      })
    )
  );

  // Anti-cheat: QUICK_5 score > 150 -> BLOCKED
  const tsFake4 = Date.now() - 15000;
  await assertFails(
    aliceMatches.doc(`m_${tsFake4}`).set(
      validMatchPayload(ALICE_UID, tsFake4, {
        gameMode: "QUICK_5",
        frameCount: 5,
        winnerScore: 220,
        finalScore: 220,
        strikes: 7,
        spares: 0,
        totalStrikes: 7,
      })
    )
  );

  // Anti-cheat: SPECIAL lane with missing or fake specialLaneId -> BLOCKED
  const tsFake5 = Date.now() - 14000;
  await assertFails(
    aliceMatches.doc(`m_${tsFake5}`).set(
      validMatchPayload(ALICE_UID, tsFake5, {
        gameMode: "SPECIAL",
        specialLaneId: "FAKE_LANE_99",
      })
    )
  );

  // Anti-cheat: non-deterministic doc ID or future playedAtMs -> BLOCKED
  const tsFuture = Date.now() + 99999999;
  await assertFails(
    aliceMatches.doc("arbitrary_fake_id").set(validMatchPayload(ALICE_UID, tsFake5))
  );
  await assertFails(
    aliceMatches.doc(`m_${tsFuture}`).set(validMatchPayload(ALICE_UID, tsFuture))
  );

  // Anti-cheat: match update and delete are permanently forbidden
  await assertFails(aliceMatches.doc(`m_${ts1}`).update({ finalScore: 300 }));
  await assertFails(aliceMatches.doc(`m_${ts1}`).delete());
});

// ---- 4. PUBLIC ONLINE LEADERBOARDS (CROSS-DOCUMENT MATCH & AVATAR VERIFICATION) ----

test("Leaderboard requires verified match proof and owned avatar, and blocks custom REST spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const entryId = `${ALICE_UID}_STANDARD`;

  // Empty filtered PUBLIC query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("leaderboard_entries").where("visibility", "==", "PUBLIC").limit(100).get()
  );
  await assertFails(bobDb.collection("leaderboard_entries").get());

  // Anti-cheat: uploading leaderboard score WITHOUT existing profile & match fails!
  const fakeMatchId = `m_${Date.now() - 50000}`;
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(entryId)
      .set(validLeaderboardPayload(ALICE_UID, "STANDARD", fakeMatchId))
  );

  // Create legitimate profile & immutable match first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  const ts1 = Date.now() - 40000;
  const matchId1 = `m_${ts1}`;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc(matchId1)
      .set(validMatchPayload(ALICE_UID, ts1, { finalScore: 215, winnerScore: 215, strikes: 6, spares: 3, bumpersUsed: true }))
  );

  // Anti-cheat: lying about highScore (claiming 290 when source match was 215) -> BLOCKED
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(entryId)
      .set(validLeaderboardPayload(ALICE_UID, "STANDARD", matchId1, { highScore: 290, bumpersUsed: true }))
  );

  // Anti-cheat: lying about bumpersUsed (claiming false when source match was true) -> BLOCKED
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(entryId)
      .set(validLeaderboardPayload(ALICE_UID, "STANDARD", matchId1, { highScore: 215, bumpersUsed: false }))
  );

  // Anti-cheat: equipping unowned cosmetic hat_royal_crown on leaderboard -> BLOCKED
  await assertFails(
    aliceDb
      .collection("leaderboard_entries")
      .doc(entryId)
      .set(validLeaderboardPayload(ALICE_UID, "STANDARD", matchId1, { highScore: 215, bumpersUsed: true, hatId: "hat_royal_crown" }))
  );

  // Legitimate leaderboard creation matching the verified match & owned cosmetics SUCCEEDS
  await assertSucceeds(
    aliceDb
      .collection("leaderboard_entries")
      .doc(entryId)
      .set(validLeaderboardPayload(ALICE_UID, "STANDARD", matchId1, { highScore: 215, bumpersUsed: true }))
  );

  // Another signed-in user (Bob) can read Alice's PUBLIC entry
  await assertSucceeds(bobDb.collection("leaderboard_entries").doc(entryId).get());

  // Legitimate Action 2: Avatar / displayName refresh without changing score or sourceMatchId SUCCEEDS
  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).update({
      displayName: "Golden Ace",
      hatId: "hat_none",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Anti-cheat: trying to bump score while reusing the same sourceMatchId -> BLOCKED
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(entryId).update({
      highScore: 260,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Legitimate Action 1: Record a better verified match, then update leaderboard with new sourceMatchId -> SUCCEEDS
  const ts2 = Date.now() - 10000;
  const matchId2 = `m_${ts2}`;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .doc(matchId2)
      .set(validMatchPayload(ALICE_UID, ts2, { finalScore: 268, winnerScore: 268, strikes: 9, spares: 1, totalStrikes: 9, bumpersUsed: false }))
  );
  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).update({
      displayName: "Golden Ace",
      highScore: 268,
      strikes: 9,
      spares: 1,
      bumpersUsed: false,
      ballThemeName: "CORAL_SWIRL",
      specialLaneId: "",
      sourceMatchId: matchId2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: Bob cannot overwrite or delete Alice's entry, and Alice cannot delete her entry
  await assertFails(bobDb.collection("leaderboard_entries").doc(entryId).update({ highScore: 300, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("leaderboard_entries").doc(entryId).delete());
  await assertFails(aliceDb.collection("leaderboard_entries").doc(entryId).delete());
});

// ---- 5. VETERAN INVENTORY EXPRESSION-BUDGET STRESS TEST ----

test("Veteran profile with large cosmetic inventory and all 15 achievements updates cleanly within rules expression budget", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  const manyCosmetics = [
    "hat_arcade_cap", "hat_retro_visor", "hat_headband", "hat_beanie", "hat_fedora",
    "hat_bucket", "hat_cyber_helm", "hat_party_cone", "hat_halo", "hat_royal_crown",
    "costume_retro_stripes", "costume_varsity", "costume_tracksuit", "costume_flame_hoodie",
    "costume_aloha", "costume_royal_blazer", "costume_gold_jersey", "costume_neon_vest",
    "costume_vintage_tux", "costume_cyber_jacket", "costume_resort_legend",
    "eye_aviators", "eye_sport_wrap", "eye_star_frames", "eye_pixel_visor",
    "eye_neon_goggles", "eye_monocle", "eye_heart_shades",
    "title_pin_crusher", "title_curve_wizard", "title_turkey_hunter", "title_cosmic_ace",
    "title_disco_roller", "title_glow_pro", "title_neon_vip", "title_lane_monarch",
    "title_golden_arm", "title_spare_doctor", "title_island_pro", "title_sun_chasers",
  ];
  const allAchievements = [
    "FIRST_STRIKE", "DOUBLE_STRIKE", "TURKEY", "SPARE_PICKUP", "OBSTACLE_CLEAR",
    "BOT_VICTORY", "SLIDE_STRIKE", "CLUB_150", "CLUB_200", "KNOCKOUT_CHAMP",
    "CHALLENGE_TURKEY", "CHALLENGE_SPARES", "CHALLENGE_CLEAN_140", "CHALLENGE_SLIDER",
    "CHALLENGE_STORM",
  ];
  const manyTiles = [
    "retro_lanes::hat_arcade_cap", "retro_lanes::hat_headband", "retro_lanes::hat_fedora",
    "retro_lanes::costume_retro_stripes", "retro_lanes::costume_varsity", "retro_lanes::eye_pixel_visor",
    "retro_lanes::title_pin_crusher", "retro_lanes::title_curve_wizard", "retro_lanes::title_turkey_hunter",
    "neon_nights::hat_beanie", "neon_nights::hat_cyber_helm", "neon_nights::costume_flame_hoodie",
    "neon_nights::costume_neon_vest", "neon_nights::eye_neon_goggles", "neon_nights::title_cosmic_ace",
    "neon_nights::title_disco_roller", "neon_nights::title_glow_pro", "neon_nights::title_neon_vip",
  ];

  await assertSucceeds(
    aliceRef.set(
      validProfilePayload(ALICE_UID, {
        careerMatches: 25,
        careerStrikes: 150,
        bestScore: 280,
        strikeCoins: 3000,
        giftTokens: 5,
        totalStars: 140,
        loadoutHatId: "hat_royal_crown",
        loadoutCostumeId: "costume_cyber_jacket",
        loadoutEyewearId: "eye_neon_goggles",
        loadoutTitleId: "title_lane_monarch",
        ownedCosmeticIds: manyCosmetics,
        giftBoardUnlockKeys: manyTiles,
        unlockedAchievementIds: allAchievements,
      })
    )
  );

  await assertSucceeds(
    aliceRef.update({
      careerMatches: 26,
      careerStrikes: 158,
      strikeCoins: 3250,
      ownedCosmeticIds: [...manyCosmetics, "title_wave_rider"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

