const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
const CHARLIE = "charlie_uid_03";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function basePlayerProfile(uid, displayName = "Amine") {
  const ts = pastDate(10000);
  return {
    userId: uid,
    displayName,
    rating: 1000,
    wins: 0,
    losses: 0,
    draws: 0,
    totalMatches: 0,
    rondaWins: 0,
    chkobaWins: 0,
    ramiWins: 0,
    winStreak: 0,
    bestStreak: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function baseRoom(hostId, roomCode = "RM4K9A", visibility = "PUBLIC") {
  const ts = pastDate(10000);
  return {
    roomCode,
    gameType: "RONDA",
    hostId,
    hostName: "Amine",
    memberUids: [hostId],
    visibility,
    status: "WAITING",
    targetScore: 21,
    rulesSummary: "21 نقطة • ميسة • استي",
    rulesConfig: { targetScore: 21, enableMissa: true, enableEsti: true },
    turnUserId: hostId,
    hostScore: 0,
    guestScore: 0,
    moveNumber: 0,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied on all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("players").doc(ALICE).get());
  await assertFails(db.collection("rooms").where("visibility", "==", "PUBLIC").where("status", "==", "WAITING").get());
  await assertFails(db.collection("leaderboard").where("rating", ">=", 0).get());
  await assertFails(db.collection("invitations").where("recipientId", "==", ALICE).get());
});

test("Player profile: owner can create/update; cross-user read/write and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(aliceDb.collection("players").doc(ALICE).set(basePlayerProfile(ALICE)));
  await assertSucceeds(aliceDb.collection("players").doc(ALICE).update({
    displayName: "Amine Casa",
    rating: 1020,
    wins: 1,
    totalMatches: 1,
    rondaWins: 1,
    winStreak: 1,
    bestStreak: 1,
    updatedAt: pastDate(1000),
  }));

  // Cross-user read & write blocked
  await assertFails(bobDb.collection("players").doc(ALICE).get());
  await assertFails(bobDb.collection("players").doc(ALICE).update({ displayName: "Hacked", updatedAt: pastDate(500) }));

  // Immutable createdAt mutation blocked
  await assertFails(aliceDb.collection("players").doc(ALICE).update({ createdAt: pastDate(200), updatedAt: pastDate(200) }));

  // Ghost field & DocumentId `id` blocked on create
  await assertFails(bobDb.collection("players").doc(BOB).set({
    ...basePlayerProfile(BOB, "Bob"),
    id: BOB,
  }));
  await assertFails(bobDb.collection("players").doc(BOB).set({
    ...basePlayerProfile(BOB, "Bob"),
    isAdmin: true,
  }));
});

test("Private PII account & match history are strictly owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = pastDate(8000);

  await assertSucceeds(aliceDb.collection("players").doc(ALICE).collection("private").doc("account").set({
    userId: ALICE,
    email: "alice@example.com",
    soundEnabled: true,
    hapticsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertFails(bobDb.collection("players").doc(ALICE).collection("private").doc("account").get());

  await assertSucceeds(aliceDb.collection("players").doc(ALICE).collection("matches").doc("m_1").set({
    gameType: "RONDA",
    mode: "AI_HARD",
    opponentName: "الذكي (صعب)",
    playerScore: 21,
    opponentScore: 14,
    result: "WIN",
    ratingDelta: 18,
    createdAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("players").doc(ALICE).collection("matches").get());
  await assertFails(bobDb.collection("players").doc(ALICE).collection("matches").get());
});

test("Rooms: create, public list, join, turn move, and security enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();

  await assertSucceeds(aliceDb.collection("rooms").doc("RM4K9A").set(baseRoom(ALICE, "RM4K9A", "PUBLIC")));
  await assertSucceeds(aliceDb.collection("rooms").doc("PRV77Z").set(baseRoom(ALICE, "PRV77Z", "PRIVATE")));

  // Exact Kotlin public lobby query succeeds
  await assertSucceeds(bobDb.collection("rooms").where("visibility", "==", "PUBLIC").where("status", "==", "WAITING").get());
  // Unfiltered query on rooms fails
  await assertFails(bobDb.collection("rooms").get());
  // Bob can directly look up private room by exact code
  await assertSucceeds(bobDb.collection("rooms").doc("PRV77Z").get());

  // Bob joins RM4K9A
  await assertSucceeds(bobDb.collection("rooms").doc("RM4K9A").update({
    guestId: BOB,
    guestName: "Youssef",
    memberUids: [ALICE, BOB],
    status: "PLAYING",
    gameStateMap: { phase: "PLAYING", round: 1 },
    turnUserId: ALICE,
    moveNumber: 1,
    updatedAt: pastDate(3000),
  }));

  // Bob cannot move out of turn
  await assertFails(bobDb.collection("rooms").doc("RM4K9A").update({
    gameStateMap: { phase: "PLAYING", round: 1, hack: true },
    turnUserId: ALICE,
    hostScore: 0,
    guestScore: 5,
    status: "PLAYING",
    moveNumber: 2,
    updatedAt: pastDate(2000),
  }));

  // Charlie (outsider) cannot mutate room
  await assertFails(charlieDb.collection("rooms").doc("RM4K9A").update({
    status: "CANCELLED",
    updatedAt: pastDate(2000),
  }));

  // Alice makes valid turn move
  await assertSucceeds(aliceDb.collection("rooms").doc("RM4K9A").update({
    gameStateMap: { phase: "PLAYING", round: 1, lastMove: "5_COINS" },
    turnUserId: BOB,
    hostScore: 2,
    guestScore: 0,
    status: "PLAYING",
    moveNumber: 2,
    updatedAt: pastDate(1000),
  }));

  // Alice finishes match -> terminal lock prevents further edits
  await assertSucceeds(aliceDb.collection("rooms").doc("RM4K9A").update({
    status: "FINISHED",
    winnerUserId: ALICE,
    updatedAt: pastDate(500),
  }));
  await assertFails(bobDb.collection("rooms").doc("RM4K9A").update({
    status: "PLAYING",
    updatedAt: pastDate(100),
  }));
});

test("Invitations: sender creates, recipient accepts/declines, outsider denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const ts = pastDate(8000);

  await assertSucceeds(aliceDb.collection("rooms").doc("INV123").set(baseRoom(ALICE, "INV123", "PRIVATE")));
  await assertSucceeds(aliceDb.collection("invitations").doc("inv_001").set({
    senderId: ALICE,
    senderName: "Amine",
    recipientId: BOB,
    recipientName: "Youssef",
    roomId: "INV123",
    roomCode: "INV123",
    gameType: "RONDA",
    status: "PENDING",
    message: "تحدي روندا!",
    createdAt: ts,
    updatedAt: ts,
  }));

  await assertSucceeds(bobDb.collection("invitations").where("recipientId", "==", BOB).get());
  await assertFails(charlieDb.collection("invitations").doc("inv_001").get());
  await assertSucceeds(bobDb.collection("invitations").doc("inv_001").update({
    status: "ACCEPTED",
    updatedAt: pastDate(1000),
  }));
});

test("Leaderboard: owner writes, signed-in queries with rating filter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();

  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE).set({
    userId: ALICE,
    displayName: "Amine",
    city: "الدار البيضاء",
    rating: 1050,
    wins: 5,
    losses: 2,
    totalMatches: 7,
    rondaWins: 3,
    chkobaWins: 1,
    ramiWins: 1,
    updatedAt: pastDate(2000),
  }));
  await assertFails(bobDb.collection("leaderboard").doc(ALICE).update({ rating: 100, updatedAt: pastDate(500) }));
  await assertSucceeds(bobDb.collection("leaderboard").where("rating", ">=", 0).orderBy("rating", "desc").get());
});
