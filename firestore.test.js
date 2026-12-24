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
const CHARLIE_UID = "charlie_789";
const ROOM_CODE = "AB12CD";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeRoomPayload(hostUid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    roomCode: ROOM_CODE,
    hostUid,
    hostName: "Alice",
    mapId: "default_arena",
    maxPlayers: 2,
    playerCount: 1,
    memberUids: [hostUid],
    isPublic: true,
    friendsOnly: true,
    status: "waiting",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function makePlayerPayload(userId, roomCode = ROOM_CODE, overrides = {}) {
  return {
    userId,
    roomCode,
    name: userId === ALICE_UID ? "Alice" : "Bob",
    characterId: "crimson_knight",
    skinId: "molten_edge",
    colorTheme: "crimson",
    deathMessage: "Good fight!",
    botFaceIndex: 4,
    customFaceEnabled: true,
    faceIndex: 7,
    eyeIndex: 2,
    mouthIndex: 5,
    eyeScale: 1.05,
    eyeY: -0.05,
    mouthScale: 1.1,
    mouthY: 0.08,
    faceTint: "#FFAA00",
    x: 10.5,
    y: -25.0,
    vx: 1.2,
    vy: -0.5,
    aimAngle: 0.75,
    swordCount: 5,
    score: 120,
    kills: 1,
    alive: true,
    boosting: false,
    dashing: false,
    updatedAt: new Date(Date.now() - 1000),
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

test("Unauthenticated users cannot read or write rooms or players", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rooms").doc(ROOM_CODE).get());
  await assertFails(unauthDb.collection("rooms").where("isPublic", "==", true).get());
  await assertFails(unauthDb.collection("rooms").doc(ROOM_CODE).set(makeRoomPayload(ALICE_UID)));
  await assertFails(
    unauthDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(ALICE_UID).set(makePlayerPayload(ALICE_UID))
  );
});

test("Two accounts can create, join same room code, sync player states, and list each other", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice creates room AB12CD
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_CODE).set(makeRoomPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(ALICE_UID).set(makePlayerPayload(ALICE_UID))
  );

  // Bob discovers public room and joins same code AB12CD
  await assertSucceeds(
    bobDb.collection("rooms").where("isPublic", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      playerCount: 2,
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).set(makePlayerPayload(BOB_UID))
  );

  // Both accounts list players filtered by roomCode
  const aliceSeen = await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_CODE).collection("players").where("roomCode", "==", ROOM_CODE).get()
  );
  if (aliceSeen.size !== 2) {
    throw new Error(`Expected 2 players visible to Alice, got ${aliceSeen.size}`);
  }

  // Bob updates his own position
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).update({
      x: 42.0,
      y: 18.0,
      swordCount: 6,
      score: 200,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob leaves cleanly
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).delete()
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID],
      playerCount: 1,
      status: "waiting",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Security bounds: blocks spoofing, full-room overflow, ghost fields, and unfiltered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(aliceDb.collection("rooms").doc(ROOM_CODE).set(makeRoomPayload(ALICE_UID, { maxPlayers: 2 })));
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      playerCount: 2,
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Third player cannot join a 2/2 full room
  await assertFails(
    charlieDb.collection("rooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      playerCount: 3,
      status: "active",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bob cannot overwrite Alice's player document
  await assertFails(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(ALICE_UID).set(makePlayerPayload(ALICE_UID))
  );

  // Ghost field rejected on room creation
  await assertFails(
    aliceDb.collection("rooms").doc("XY99ZZ").set(makeRoomPayload(ALICE_UID, { roomCode: "XY99ZZ", isAdmin: true }))
  );

  // Invalid friendsOnly type rejected
  await assertFails(
    aliceDb.collection("rooms").doc("NO77BT").set(makeRoomPayload(ALICE_UID, { roomCode: "NO77BT", friendsOnly: "yes" }))
  );

  // Out-of-range customFace fields rejected
  await assertFails(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).set(
      makePlayerPayload(BOB_UID, ROOM_CODE, { faceIndex: 999 })
    )
  );
  await assertFails(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).set(
      makePlayerPayload(BOB_UID, ROOM_CODE, { eyeScale: 5.0 })
    )
  );

  // Tampered future timestamp rejected
  await assertFails(
    bobDb.collection("rooms").doc(ROOM_CODE).collection("players").doc(BOB_UID).set(
      makePlayerPayload(BOB_UID, ROOM_CODE, { updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Unfiltered list on rooms must fail
  await assertFails(aliceDb.collection("rooms").get());

  // Unfiltered list on players must fail
  await assertFails(aliceDb.collection("rooms").doc(ROOM_CODE).collection("players").get());
});
