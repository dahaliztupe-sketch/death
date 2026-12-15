const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function futureTimestamp() {
  return new Date(Date.now() + 120000);
}

function validUserProfile(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    displayNameAr: "طارق المؤسس",
    companyNameAr: "شركة الرمال التقنية",
    emblemId: "shield",
    specializationId: "STABILITY_ARCHITECT",
    activeSlotId: "slot_1",
    tutorialCompleted: false,
    totalTicketsSolved: 0,
    totalCampaignsCompleted: 0,
    bestCampaignScore: 0,
    bestEndlessWave: 0,
    unlockedAchievementIds: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSaveSlot(uid, slotNumber = 1, ts = pastTimestamp()) {
  return {
    userId: uid,
    slotNumber,
    companyNameAr: "شركة الرمال التقنية",
    seedCode: "بذرة-01",
    campaignMode: "STORY",
    difficulty: "STANDARD",
    month: 4,
    endlessWave: 0,
    cash: 145000,
    pmf: 36,
    clientUpdatedAtMs: 1700000000000,
    runData: { month: 4, cash: 145000, seedCode: "بذرة-01" },
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLeaderboardEntry(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    visibility: "PUBLIC",
    displayNameAr: "طارق المؤسس",
    companyNameAr: "شركة الرمال التقنية",
    emblemId: "shield",
    specializationId: "STABILITY_ARCHITECT",
    bestCampaignScore: 2450,
    bestEndlessWave: 5,
    achievementCount: 3,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saveSlots").get());
  await assertFails(
    unauthDb.collection("leaderboard").where("visibility", "==", "PUBLIC").limit(25).get()
  );
});

test("User profile create, partial update, immutable guards, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, created))
  );

  // Partial update succeeds while preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayNameAr: "طارق القائد",
      totalTicketsSolved: 12,
      unlockedAchievementIds: ["ach_first_ticket"],
      updatedAt: pastTimestamp(500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(100),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTimestamp(100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayNameAr: "اختبار",
      updatedAt: futureTimestamp(),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayNameAr: "مخترق",
      updatedAt: pastTimestamp(100),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validUserProfile(BOB_UID)));
});

test("SaveSlots support 3 bounded slots, partial updates, empty list, and deny invalid slot IDs or cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(10000);

  // Empty subcollection list succeeds cleanly
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").get());

  // Create slot_1
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1")
      .set(validSaveSlot(ALICE_UID, 1, created))
  );

  // Update slot_1
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1").update({
      month: 5,
      cash: 162000,
      clientUpdatedAtMs: 1700000050000,
      runData: { month: 5, cash: 162000, seedCode: "بذرة-01" },
      updatedAt: pastTimestamp(500),
    })
  );

  // Reject invalid slot_4
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_4")
      .set(validSaveSlot(ALICE_UID, 4, created))
  );

  // Cross-user isolation on saveSlots
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1").get()
  );
});

test("ArchiveEntries enforce ownership and schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("archiveEntries").doc("arch_1").set({
      userId: ALICE_UID,
      entryData: { id: "arch_1", wonCampaign: true },
      legacyScore: 3100,
      endlessWaveReached: 4,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("archiveEntries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("archiveEntries").get());
});

test("Global leaderboard enforces bounded filtered public queries and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardEntry(ALICE_UID, created))
  );

  // Filtered and bounded query succeeds for Bob
  await assertSucceeds(
    bobDb.collection("leaderboard")
      .where("visibility", "==", "PUBLIC")
      .orderBy("bestCampaignScore", "desc")
      .limit(25)
      .get()
  );

  // Unfiltered or unbounded query fails
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("leaderboard").where("visibility", "==", "PUBLIC").get());

  // Bob cannot overwrite Alice's leaderboard doc
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      bestCampaignScore: 999999,
      updatedAt: pastTimestamp(500),
    })
  );

  // Reject PII ghost field (email) on leaderboard
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      ...validLeaderboardEntry(BOB_UID, created),
      email: "leak@example.com",
    })
  );
});
