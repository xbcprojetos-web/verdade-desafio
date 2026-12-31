const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_uid_alice";
const GUEST_BOB_UID = "guest_uid_bob";
const GUEST_CAROL_UID = "guest_uid_carol";
const OUTSIDER_EVE_UID = "outsider_uid_eve";
const ROOM_PIN = "482917";
const ROOM_INSTANCE_ID = "inst-sprint-a-001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function buildValidCreateRoomPayload(overrides = {}) {
  const ts = pastTimestamp(5000);
  return {
    roomCode: ROOM_PIN,
    roomInstanceId: ROOM_INSTANCE_ID,
    hostUid: HOST_UID,
    hostDeviceId: "DEV_HOST_1",
    memberUids: [HOST_UID],
    roomState: "LOBBY_WAITING",
    selectedPack: "🎲 Clássico",
    intensityLevel: 3,
    atmosphereTheme: "🎉 Festa",
    timeLimitSeconds: 60,
    countdownSeconds: 0,
    currentRoundNumber: 0,
    currentCardText: "",
    currentTurnPlayerName: "",
    currentTurnDeviceId: "",
    currentTurnPhase: "IDLE",
    currentTurnChoiceType: "",
    currentTargetPlayerName: "",
    truthLocked: false,
    dareLocked: false,
    chaosRemaining: 2,
    tvModeEnabled: false,
    latestNudgeTimestamp: 0,
    latestNudgeDeviceId: "",
    devicesJson:
      '[{"id":"DEV_HOST_1","name":"Alice","role":"HOST","avatarEmoji":"👑","ready":true,"score":0,"specialCardsCount":2,"gender":"Feminino","physicalPreference":"🟪","playerLevel":1,"connectionStatus":"CONNECTED"}]',
    reactionsJson: "[]",
    voteStateJson: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function buildValidHostStateUpdatePayload(overrides = {}) {
  return {
    roomState: "READY_TO_START",
    selectedPack: "🔥 Picante",
    intensityLevel: 4,
    atmosphereTheme: "🔥 Picante",
    timeLimitSeconds: 45,
    countdownSeconds: 3,
    currentRoundNumber: 1,
    currentCardText: "Conte um segredo engraçado.",
    currentTurnPlayerName: "Bob",
    currentTurnDeviceId: "CLOUD_guestuidbob",
    currentTurnPhase: "CONTENT_PRESENTATION",
    currentTurnChoiceType: "TRUTH",
    currentTargetPlayerName: "Alice",
    truthLocked: true,
    dareLocked: false,
    chaosRemaining: 1,
    tvModeEnabled: false,
    latestNudgeTimestamp: 1700000000000,
    latestNudgeDeviceId: "DEV_HOST_1",
    devicesJson:
      '[{"id":"DEV_HOST_1","name":"Alice","role":"HOST","ready":true},{"id":"CLOUD_guestuidbob","name":"Bob","role":"GUEST","ready":true}]',
    reactionsJson: '[{"id":"r1","senderName":"Bob","emoji":"🔥","timestamp":100}]',
    voteStateJson: "",
    updatedAt: pastTimestamp(1000),
    ...overrides,
  };
}

function buildValidRoomActionPayload(senderUid, overrides = {}) {
  return {
    senderUid,
    hostUid: HOST_UID,
    senderDeviceId: `CLOUD_${senderUid.slice(0, 12)}`,
    roomCode: ROOM_PIN,
    roomInstanceId: ROOM_INSTANCE_ID,
    actionType: "JOIN_ROOM",
    payloadJson: '{"name":"Bob","avatar":"🔥"}',
    createdAt: pastTimestamp(1000),
    ...overrides,
  };
}

async function seedRoom(pin = ROOM_PIN, overrides = {}) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("online_rooms")
      .doc(pin)
      .set(buildValidCreateRoomPayload({ roomCode: pin, ...overrides }));
  });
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

// =========================================================================
// 1. UNAUTHENTICATED & NON-PARTICIPANT ACCESS / PIN ENUMERATION PROTECTION
// =========================================================================

test("Unauthenticated user: denied all reads and writes on online_rooms, actions, and users", async () => {
  await seedRoom();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("online_rooms").doc(ROOM_PIN).get());
  await assertFails(unauthDb.collection("online_rooms").get());
  await assertFails(
    unauthDb.collection("online_rooms").doc("918273").set(buildValidCreateRoomPayload({ roomCode: "918273" }))
  );
  await assertFails(
    unauthDb
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("actions")
      .doc("act_1")
      .set(buildValidRoomActionPayload(GUEST_BOB_UID))
  );
  await assertFails(unauthDb.collection("users").doc(HOST_UID).get());
});

test("PIN enumeration attack: authenticated non-participant cannot get active, in-progress, ended, or non-existent rooms", async () => {
  await seedRoom("1001", { roomState: "LOBBY_WAITING", memberUids: [HOST_UID] });
  await seedRoom("1002", { roomState: "GAME_IN_PROGRESS", memberUids: [HOST_UID, GUEST_BOB_UID] });
  await seedRoom("1003", { roomState: "ENDED", memberUids: [HOST_UID, GUEST_BOB_UID] });

  const eveDb = testEnv.authenticatedContext(OUTSIDER_EVE_UID).firestore();

  // Direct get on active waiting room -> DENIED
  await assertFails(eveDb.collection("online_rooms").doc("1001").get());
  // Direct get on in-progress room -> DENIED
  await assertFails(eveDb.collection("online_rooms").doc("1002").get());
  // Direct get on ended room -> DENIED
  await assertFails(eveDb.collection("online_rooms").doc("1003").get());
  // Direct get on non-existent PINs -> DENIED (no existence oracle!)
  await assertFails(eveDb.collection("online_rooms").doc("1004").get());
  await assertFails(eveDb.collection("online_rooms").doc("9999").get());

  // Unfiltered list -> DENIED
  await assertFails(eveDb.collection("online_rooms").get());

  // Filtered list for Eve returns empty set (never leaks other rooms)
  const eveRooms = await assertSucceeds(
    eveDb.collection("online_rooms").where("memberUids", "array-contains", OUTSIDER_EVE_UID).get()
  );
  assert.equal(eveRooms.size, 0);
});

test("Non-participant write restrictions: cannot join GAME_IN_PROGRESS, ENDED, full (12), spoof UID, or mutate game fields", async () => {
  await seedRoom("2001", { roomState: "GAME_IN_PROGRESS", memberUids: [HOST_UID, GUEST_BOB_UID] });
  await seedRoom("2002", { roomState: "ENDED", memberUids: [HOST_UID] });
  const twelveMembers = [
    HOST_UID,
    "u2", "u3", "u4", "u5", "u6", "u7", "u8", "u9", "u10", "u11", "u12",
  ];
  await seedRoom("2003", { roomState: "LOBBY_WAITING", memberUids: twelveMembers });
  await seedRoom("2004", { roomState: "LOBBY_WAITING", memberUids: [HOST_UID] });

  const eveDb = testEnv.authenticatedContext(OUTSIDER_EVE_UID).firestore();

  // Cannot join GAME_IN_PROGRESS
  await assertFails(
    eveDb.collection("online_rooms").doc("2001").update({
      memberUids: [HOST_UID, GUEST_BOB_UID, OUTSIDER_EVE_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Cannot join ENDED
  await assertFails(
    eveDb.collection("online_rooms").doc("2002").update({
      memberUids: [HOST_UID, OUTSIDER_EVE_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Cannot exceed 12 members
  await assertFails(
    eveDb.collection("online_rooms").doc("2003").update({
      memberUids: [...twelveMembers, OUTSIDER_EVE_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Cannot add someone else's UID instead of own UID
  await assertFails(
    eveDb.collection("online_rooms").doc("2004").update({
      memberUids: [HOST_UID, GUEST_BOB_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Cannot add multiple UIDs at once
  await assertFails(
    eveDb.collection("online_rooms").doc("2004").update({
      memberUids: [HOST_UID, OUTSIDER_EVE_UID, GUEST_BOB_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Cannot piggyback state mutation during join
  await assertFails(
    eveDb.collection("online_rooms").doc("2004").update({
      memberUids: [HOST_UID, OUTSIDER_EVE_UID],
      currentCardText: "Hijacked card",
      updatedAt: pastTimestamp(500),
    })
  );

  // Cannot create actions without being in memberUids
  await assertFails(
    eveDb
      .collection("online_rooms")
      .doc("2004")
      .collection("actions")
      .doc("act_eve")
      .set(buildValidRoomActionPayload(OUTSIDER_EVE_UID, { roomCode: "2004" }))
  );
});

// =========================================================================
// 2. HOST PERMISSIONS & ANTI-OVERWRITE GUARDS
// =========================================================================

test("Host permissions: create, get, state publish (without memberUids), atomic kick, close, and delete", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const roomRef = hostDb.collection("online_rooms").doc(ROOM_PIN);

  // Valid create succeeds
  await assertSucceeds(roomRef.set(buildValidCreateRoomPayload()));

  // Host can read own room and query own rooms
  const snap = await assertSucceeds(roomRef.get());
  assert.equal(snap.exists, true);
  assert.equal(snap.data().hostUid, HOST_UID);

  const listSnap = await assertSucceeds(
    hostDb.collection("online_rooms").where("memberUids", "array-contains", HOST_UID).get()
  );
  assert.equal(listSnap.size, 1);

  // Shadow update with ghost field rejected
  await assertFails(
    hostDb.collection("online_rooms").doc("777777").set({
      ...buildValidCreateRoomPayload({ roomCode: "777777" }),
      isVerified: true,
    })
  );

  // Future timestamp rejected
  await assertFails(
    hostDb.collection("online_rooms").doc("777778").set(
      buildValidCreateRoomPayload({
        roomCode: "777778",
        createdAt: new Date(Date.now() + 120000),
        updatedAt: new Date(Date.now() + 120000),
      })
    )
  );

  // Routine Host state publish (WITHOUT memberUids) succeeds
  await assertSucceeds(roomRef.update(buildValidHostStateUpdatePayload()));

  // Host CANNOT mutate immutable fields
  await assertFails(roomRef.update({ hostUid: GUEST_BOB_UID, updatedAt: pastTimestamp(500) }));
  await assertFails(roomRef.update({ roomInstanceId: "tampered", updatedAt: pastTimestamp(500) }));
  await assertFails(roomRef.update({ createdAt: pastTimestamp(100), updatedAt: pastTimestamp(100) }));

  // Host can close room (ENDED) and terminal lock blocks all subsequent updates
  await assertSucceeds(
    roomRef.update({
      roomState: "ENDED",
      countdownSeconds: 0,
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(
    roomRef.update({
      roomState: "LOBBY_WAITING",
      updatedAt: pastTimestamp(200),
    })
  );

  // Host can delete room
  await assertSucceeds(roomRef.delete());
});

test("Host anti-race rules: routine publish cannot overwrite memberUids; bulk wipe denied; single kick allowed", async () => {
  await seedRoom(ROOM_PIN, {
    memberUids: [HOST_UID, GUEST_BOB_UID, GUEST_CAROL_UID],
  });
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const roomRef = hostDb.collection("online_rooms").doc(ROOM_PIN);

  // Host attempting to overwrite memberUids alongside game state publish -> DENIED!
  await assertFails(
    roomRef.update({
      ...buildValidHostStateUpdatePayload(),
      memberUids: [HOST_UID],
    })
  );

  // Host attempting to bulk-wipe 2 guests at once -> DENIED!
  await assertFails(
    roomRef.update({
      memberUids: [HOST_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Host attempting to remove themselves -> DENIED!
  await assertFails(
    roomRef.update({
      memberUids: [GUEST_BOB_UID, GUEST_CAROL_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Host explicit atomic single-member kick (removing ONLY Bob) -> ALLOWED!
  await assertSucceeds(
    roomRef.update({
      memberUids: [HOST_UID, GUEST_CAROL_UID],
      updatedAt: pastTimestamp(500),
    })
  );

  // Kicked Bob immediately loses read and action permissions
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();
  await assertFails(bobDb.collection("online_rooms").doc(ROOM_PIN).get());
  await assertFails(
    bobDb
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("actions")
      .doc("act_bob_after_kick")
      .set(buildValidRoomActionPayload(GUEST_BOB_UID))
  );

  // Carol remains authorized
  const carolDb = testEnv.authenticatedContext(GUEST_CAROL_UID).firestore();
  await assertSucceeds(carolDb.collection("online_rooms").doc(ROOM_PIN).get());
});

// =========================================================================
// 3. AUTHORIZED GUEST JOIN, ACTIONS, IDEMPOTENCY & SELF-LEAVE
// =========================================================================

test("Authorized guest flow: denied before join, allowed after atomic self-join, idempotent retry, and self-leave", async () => {
  await seedRoom();
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobRoomRef = bobDb.collection("online_rooms").doc(ROOM_PIN);

  // Before joining, Bob cannot read the room
  await assertFails(bobRoomRef.get());

  // Blind atomic self-join succeeds
  await assertSucceeds(
    bobRoomRef.update({
      memberUids: [HOST_UID, GUEST_BOB_UID],
      updatedAt: pastTimestamp(1000),
    })
  );

  // After joining, Bob can read the room
  const snap = await assertSucceeds(bobRoomRef.get());
  assert.deepEqual(snap.data().memberUids, [HOST_UID, GUEST_BOB_UID]);

  // Idempotent self-join retry when already in memberUids succeeds without error
  await assertSucceeds(
    bobRoomRef.update({
      memberUids: [HOST_UID, GUEST_BOB_UID],
      updatedAt: pastTimestamp(800),
    })
  );

  // Bob can create valid JOIN_ROOM action with matching roomInstanceId
  await assertSucceeds(
    bobRoomRef.collection("actions").doc("act_join_bob").set(buildValidRoomActionPayload(GUEST_BOB_UID))
  );

  // Action with stale/mismatched roomInstanceId is rejected
  await assertFails(
    bobRoomRef
      .collection("actions")
      .doc("act_stale")
      .set(buildValidRoomActionPayload(GUEST_BOB_UID, { roomInstanceId: "old-instance" }))
  );

  // Host can list and delete actions
  const hostActions = await assertSucceeds(
    hostDb
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("actions")
      .where("hostUid", "==", HOST_UID)
      .get()
  );
  assert.equal(hostActions.size, 1);
  await assertSucceeds(
    hostDb.collection("online_rooms").doc(ROOM_PIN).collection("actions").doc("act_join_bob").delete()
  );

  // Bob cannot modify game state
  await assertFails(
    bobRoomRef.update({
      currentCardText: "Tampered by guest",
      updatedAt: pastTimestamp(500),
    })
  );

  // Bob self-leaves atomically -> immediately loses read access
  await assertSucceeds(
    bobRoomRef.update({
      memberUids: [HOST_UID],
      updatedAt: pastTimestamp(400),
    })
  );
  await assertFails(bobRoomRef.get());
});

// =========================================================================
// 4. REAL EMULATOR CONCURRENCY: JOIN + HOST STATE PUBLISH
// =========================================================================

test("Concurrency on Emulator: JOIN_ROOM + simultaneous Host state publishes NEVER remove guest from memberUids", async () => {
  await seedRoom();
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();

  const hostRoomRef = hostDb.collection("online_rooms").doc(ROOM_PIN);
  const bobRoomRef = bobDb.collection("online_rooms").doc(ROOM_PIN);

  // Order 1: Simultaneous Guest join + Host state updates (partial updates without memberUids)
  await assertSucceeds(
    Promise.all([
      bobRoomRef.update({
        memberUids: [HOST_UID, GUEST_BOB_UID],
        updatedAt: pastTimestamp(1000),
      }),
      hostRoomRef.update(buildValidHostStateUpdatePayload({ currentRoundNumber: 1, roomState: "CONFIGURING" })),
      hostRoomRef.update(buildValidHostStateUpdatePayload({ currentRoundNumber: 2, roomState: "READY_TO_START" })),
    ])
  );

  // Verify Bob is STILL in memberUids and can read + send actions without PERMISSION_DENIED
  const bobSnap = await assertSucceeds(bobRoomRef.get());
  assert.equal(bobSnap.data().memberUids.includes(HOST_UID), true);
  assert.equal(bobSnap.data().memberUids.includes(GUEST_BOB_UID), true);
  assert.equal(bobSnap.data().memberUids.length, 2);

  await assertSucceeds(
    bobRoomRef
      .collection("actions")
      .doc("act_bob_ready")
      .set(buildValidRoomActionPayload(GUEST_BOB_UID, { actionType: "TOGGLE_READY", payloadJson: "{}" }))
  );

  // Order 2: Host publishes AGAIN after Bob joined -> Bob STILL preserved
  await assertSucceeds(
    hostRoomRef.update(
      buildValidHostStateUpdatePayload({
        roomState: "GAME_IN_PROGRESS",
        currentRoundNumber: 3,
      })
    )
  );

  const afterPublishSnap = await assertSucceeds(bobRoomRef.get());
  assert.deepEqual(afterPublishSnap.data().memberUids, [HOST_UID, GUEST_BOB_UID]);
  assert.equal(afterPublishSnap.data().roomState, "GAME_IN_PROGRESS");
  assert.equal(afterPublishSnap.data().currentRoundNumber, 3);
});

// =========================================================================
// 5. USER PROFILE REGRESSION CHECK
// =========================================================================

test("User profiles: owner CRUD succeeds and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();
  const ts = pastTimestamp(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(HOST_UID).set({
      userId: HOST_UID,
      displayName: "Alice",
      avatarEmoji: "👑",
      gender: "FEMALE",
      physicalPreference: "ANY_PARTICIPANT",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(HOST_UID).get());
  await assertFails(bobDb.collection("users").doc(HOST_UID).get());
  await assertFails(
    bobDb.collection("users").doc(HOST_UID).update({
      displayName: "Hacked",
      updatedAt: pastTimestamp(500),
    })
  );
});

// =========================================================================
// 6. TERMINAL ONLINE ROOM CLOSURE & POST-CLOSURE ACCESS REVOCATION
// =========================================================================

test("Terminal closure (Action 1C): Host MUST revoke all guest memberUids on ENDED; guests lose get, list, actions, secrets, and rejoin", async () => {
  await seedRoom(ROOM_PIN, {
    roomState: "GAME_IN_PROGRESS",
    memberUids: [HOST_UID, GUEST_BOB_UID, GUEST_CAROL_UID],
  });

  // Seed a secret card for Bob while room is active
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const ts = pastTimestamp(3000);
    await ctx
      .firestore()
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("secrets")
      .doc(GUEST_BOB_UID)
      .set({
        targetUid: GUEST_BOB_UID,
        hostUid: HOST_UID,
        roomCode: ROOM_PIN,
        cardId: "sec_1",
        targetPlayerId: "CLOUD_guestuidbob",
        targetPlayerName: "Bob",
        senderName: "Alice",
        title: "Missão Secreta",
        challengeText: "Faça todos rirem sem dizer a palavra sim.",
        secretType: "SECRET_MISSION",
        completed: false,
        revealed: false,
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(GUEST_CAROL_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OUTSIDER_EVE_UID).firestore();

  const hostRoomRef = hostDb.collection("online_rooms").doc(ROOM_PIN);
  const bobRoomRef = bobDb.collection("online_rooms").doc(ROOM_PIN);
  const carolRoomRef = carolDb.collection("online_rooms").doc(ROOM_PIN);
  const eveRoomRef = eveDb.collection("online_rooms").doc(ROOM_PIN);

  // Sanity: while active, Bob can read room and own secret
  await assertSucceeds(bobRoomRef.get());
  await assertSucceeds(bobRoomRef.collection("secrets").doc(GUEST_BOB_UID).get());

  // Host CANNOT close room while leaving guests inside memberUids (Action 1A & 1C both block this)
  await assertFails(
    hostRoomRef.update({
      roomState: "ENDED",
      countdownSeconds: 0,
      updatedAt: pastTimestamp(1000),
    })
  );

  // Host CANNOT close room with non-zero countdown
  await assertFails(
    hostRoomRef.update({
      roomState: "ENDED",
      countdownSeconds: 3,
      memberUids: [HOST_UID],
      updatedAt: pastTimestamp(1000),
    })
  );

  // Action 1C: Host atomic terminal closure succeeds and revokes all guests
  await assertSucceeds(
    hostRoomRef.update({
      roomState: "ENDED",
      countdownSeconds: 0,
      memberUids: [HOST_UID],
      updatedAt: pastTimestamp(800),
    })
  );

  const closedSnap = await assertSucceeds(hostRoomRef.get());
  assert.equal(closedSnap.data().roomState, "ENDED");
  assert.deepEqual(closedSnap.data().memberUids, [HOST_UID]);

  // Former guests IMMEDIATELY lose get, list, action create, rejoin, and secret access
  await assertFails(bobRoomRef.get());
  await assertFails(carolRoomRef.get());

  const bobList = await assertSucceeds(
    bobDb.collection("online_rooms").where("memberUids", "array-contains", GUEST_BOB_UID).get()
  );
  assert.equal(bobList.size, 0);

  await assertFails(
    bobRoomRef
      .collection("actions")
      .doc("act_after_close")
      .set(buildValidRoomActionPayload(GUEST_BOB_UID, { actionType: "SEND_REACTION", payloadJson: '{"emoji":"🔥"}' }))
  );
  await assertFails(
    carolRoomRef
      .collection("actions")
      .doc("act_carol_after_close")
      .set(buildValidRoomActionPayload(GUEST_CAROL_UID, { actionType: "TURN_ACTION", payloadJson: '{"action":"SELECT_TRUTH"}' }))
  );

  // Former guests and new outsiders CANNOT rejoin the closed room
  await assertFails(
    bobRoomRef.update({
      memberUids: [HOST_UID, GUEST_BOB_UID],
      updatedAt: pastTimestamp(400),
    })
  );
  await assertFails(
    eveRoomRef.update({
      memberUids: [HOST_UID, OUTSIDER_EVE_UID],
      updatedAt: pastTimestamp(400),
    })
  );

  // Former guest loses read and update access to room secrets after closure
  await assertFails(bobRoomRef.collection("secrets").doc(GUEST_BOB_UID).get());
  await assertFails(
    bobRoomRef.collection("secrets").doc(GUEST_BOB_UID).update({
      completed: true,
      updatedAt: pastTimestamp(300),
    })
  );

  // Terminal lock: even Host cannot re-open or mutate an ENDED room
  await assertFails(
    hostRoomRef.update({
      roomState: "LOBBY_WAITING",
      updatedAt: pastTimestamp(200),
    })
  );
  await assertFails(
    hostRoomRef.update({
      roomState: "ENDED",
      countdownSeconds: 0,
      memberUids: [HOST_UID],
      updatedAt: pastTimestamp(100),
    })
  );
});

test("Concurrency on Emulator: Host terminal closure racing with guest join/action converges to ENDED with all guests revoked", async () => {
  await seedRoom(ROOM_PIN, {
    roomState: "LOBBY_WAITING",
    memberUids: [HOST_UID, GUEST_BOB_UID],
  });

  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(GUEST_CAROL_UID).firestore();

  const hostRoomRef = hostDb.collection("online_rooms").doc(ROOM_PIN);
  const bobRoomRef = bobDb.collection("online_rooms").doc(ROOM_PIN);
  const carolRoomRef = carolDb.collection("online_rooms").doc(ROOM_PIN);

  // Race: Host closes room atomically while Carol attempts to join and Bob attempts an action
  const [closeOutcome] = await Promise.allSettled([
    hostRoomRef.update({
      roomState: "ENDED",
      countdownSeconds: 0,
      memberUids: [HOST_UID],
      updatedAt: pastTimestamp(500),
    }),
    carolRoomRef.update({
      memberUids: [HOST_UID, GUEST_BOB_UID, GUEST_CAROL_UID],
      updatedAt: pastTimestamp(500),
    }),
    bobRoomRef
      .collection("actions")
      .doc("act_race_bob")
      .set(buildValidRoomActionPayload(GUEST_BOB_UID, { actionType: "TOGGLE_READY", payloadJson: "{}" })),
  ]);

  assert.equal(closeOutcome.status, "fulfilled");

  // Regardless of interleaving, final persisted state MUST be ENDED with ONLY HOST_UID in memberUids
  const finalSnap = await assertSucceeds(hostRoomRef.get());
  assert.equal(finalSnap.data().roomState, "ENDED");
  assert.deepEqual(finalSnap.data().memberUids, [HOST_UID]);

  // Neither Bob nor Carol has any read or action access after the race
  await assertFails(bobRoomRef.get());
  await assertFails(carolRoomRef.get());
  await assertFails(
    bobRoomRef
      .collection("actions")
      .doc("act_bob_post_race")
      .set(buildValidRoomActionPayload(GUEST_BOB_UID, { actionType: "SEND_REACTION", payloadJson: "{}" }))
  );
  await assertFails(
    carolRoomRef
      .collection("actions")
      .doc("act_carol_post_race")
      .set(buildValidRoomActionPayload(GUEST_CAROL_UID, { actionType: "JOIN_ROOM", payloadJson: "{}" }))
  );
});

// =========================================================================
// 7. PRIVATE MEMBER DIGITAL CONSENTS (/online_rooms/{roomCode}/member_consents/{memberUid})
// =========================================================================

function buildValidMemberConsentPayload(memberUid, overrides = {}) {
  const ts = pastTimestamp(2000);
  return {
    memberUid,
    hostUid: HOST_UID,
    deviceId: `CLOUD_${memberUid.slice(0, 12)}`,
    roomCode: ROOM_PIN,
    roomInstanceId: ROOM_INSTANCE_ID,
    adultConfirmed18Plus: true,
    allowText: true,
    allowSendAudio: false,
    allowReceiveAudio: false,
    allowSendPhoto: false,
    allowReceivePhoto: false,
    allowSendRecordedVideo: false,
    allowReceiveRecordedVideo: false,
    allowVideoCall: false,
    revision: 1,
    confirmedRevision: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Member digital consents: owner create/update, host-only confirmation, no self-confirm, no host boolean tampering", async () => {
  await seedRoom(ROOM_PIN, {
    roomState: "GAME_IN_PROGRESS",
    memberUids: [HOST_UID, GUEST_BOB_UID, GUEST_CAROL_UID],
  });

  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();
  const bobConsentRef = bobDb
    .collection("online_rooms")
    .doc(ROOM_PIN)
    .collection("member_consents")
    .doc(GUEST_BOB_UID);
  const hostBobConsentRef = hostDb
    .collection("online_rooms")
    .doc(ROOM_PIN)
    .collection("member_consents")
    .doc(GUEST_BOB_UID);

  // Guest CANNOT self-confirm on create (confirmedRevision must be 0)
  await assertFails(
    bobConsentRef.set(buildValidMemberConsentPayload(GUEST_BOB_UID, { revision: 1, confirmedRevision: 1 }))
  );

  // Guest CANNOT inject extra fields (contacts, media URLs, external chat payloads)
  await assertFails(
    bobConsentRef.set({
      ...buildValidMemberConsentPayload(GUEST_BOB_UID),
      phoneNumber: "+5511999999999",
    })
  );

  // Guest valid create (revision=1, confirmedRevision=0) succeeds
  await assertSucceeds(bobConsentRef.set(buildValidMemberConsentPayload(GUEST_BOB_UID)));

  // Guest can read own private consent doc
  const ownSnap = await assertSucceeds(bobConsentRef.get());
  assert.equal(ownSnap.data().allowText, true);
  assert.equal(ownSnap.data().confirmedRevision, 0);

  // Host can list room consents filtered by hostUid and read Bob's consent
  const hostList = await assertSucceeds(
    hostDb
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("member_consents")
      .where("hostUid", "==", HOST_UID)
      .get()
  );
  assert.equal(hostList.size, 1);
  await assertSucceeds(hostBobConsentRef.get());

  // Host CANNOT tamper with guest's consent booleans
  await assertFails(
    hostBobConsentRef.update({
      allowSendPhoto: true,
      confirmedRevision: 1,
      updatedAt: pastTimestamp(1000),
    })
  );

  // Host CANNOT confirm beyond existing revision
  await assertFails(
    hostBobConsentRef.update({
      confirmedRevision: 2,
      updatedAt: pastTimestamp(1000),
    })
  );

  // Host confirms revision 1 (ONLY confirmedRevision + updatedAt) -> ALLOWED
  await assertSucceeds(
    hostBobConsentRef.update({
      confirmedRevision: 1,
      updatedAt: pastTimestamp(1000),
    })
  );

  // Guest CANNOT forge confirmedRevision on update
  await assertFails(
    bobConsentRef.update({
      allowSendAudio: true,
      revision: 2,
      confirmedRevision: 2,
      updatedAt: pastTimestamp(800),
    })
  );

  // Guest CANNOT update without incrementing revision
  await assertFails(
    bobConsentRef.update({
      allowText: false,
      revision: 1,
      updatedAt: pastTimestamp(800),
    })
  );

  // Guest revokes allowText with revision=2 (confirmedRevision stays 1) -> ALLOWED
  await assertSucceeds(
    bobConsentRef.update({
      adultConfirmed18Plus: true,
      allowText: false,
      allowSendAudio: false,
      allowReceiveAudio: false,
      allowSendPhoto: false,
      allowReceivePhoto: false,
      allowSendRecordedVideo: false,
      allowReceiveRecordedVideo: false,
      allowVideoCall: false,
      revision: 2,
      updatedAt: pastTimestamp(600),
    })
  );

  // Host confirms revocation revision 2 -> ALLOWED
  await assertSucceeds(
    hostBobConsentRef.update({
      confirmedRevision: 2,
      updatedAt: pastTimestamp(400),
    })
  );
  const confirmedSnap = await assertSucceeds(bobConsentRef.get());
  assert.equal(confirmedSnap.data().allowText, false);
  assert.equal(confirmedSnap.data().confirmedRevision, 2);
});

test("Member digital consents privacy isolation: other guests and outsiders DENIED get, list, create, update, delete; post-closure revoked", async () => {
  await seedRoom(ROOM_PIN, {
    roomState: "GAME_IN_PROGRESS",
    memberUids: [HOST_UID, GUEST_BOB_UID, GUEST_CAROL_UID],
  });

  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(GUEST_CAROL_UID).firestore();
  const eveDb = testEnv.authenticatedContext(OUTSIDER_EVE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    bobDb
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("member_consents")
      .doc(GUEST_BOB_UID)
      .set(buildValidMemberConsentPayload(GUEST_BOB_UID, { allowSendPhoto: true }))
  );

  const carolTargetBobRef = carolDb
    .collection("online_rooms")
    .doc(ROOM_PIN)
    .collection("member_consents")
    .doc(GUEST_BOB_UID);

  // Another active guest (Carol) CANNOT read, list, create for Bob, update, or delete Bob's preferences
  await assertFails(carolTargetBobRef.get());
  await assertFails(
    carolDb.collection("online_rooms").doc(ROOM_PIN).collection("member_consents").get()
  );
  await assertFails(
    carolDb
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("member_consents")
      .where("hostUid", "==", HOST_UID)
      .get()
  );
  await assertFails(
    carolTargetBobRef.update({
      allowSendPhoto: false,
      revision: 2,
      updatedAt: pastTimestamp(500),
    })
  );
  await assertFails(carolTargetBobRef.delete());

  // Outsider Eve and unauthenticated caller DENIED all operations
  await assertFails(
    eveDb.collection("online_rooms").doc(ROOM_PIN).collection("member_consents").doc(GUEST_BOB_UID).get()
  );
  await assertFails(
    eveDb
      .collection("online_rooms")
      .doc(ROOM_PIN)
      .collection("member_consents")
      .doc(OUTSIDER_EVE_UID)
      .set(buildValidMemberConsentPayload(OUTSIDER_EVE_UID))
  );
  await assertFails(
    unauthDb.collection("online_rooms").doc(ROOM_PIN).collection("member_consents").doc(GUEST_BOB_UID).get()
  );

  // After Host closes room (ENDED + memberUids=[HOST_UID]), Bob loses get/update/delete immediately
  await assertSucceeds(
    hostDb.collection("online_rooms").doc(ROOM_PIN).update({
      roomState: "ENDED",
      countdownSeconds: 0,
      memberUids: [HOST_UID],
      updatedAt: pastTimestamp(400),
    })
  );
  const bobSelfRef = bobDb
    .collection("online_rooms")
    .doc(ROOM_PIN)
    .collection("member_consents")
    .doc(GUEST_BOB_UID);
  await assertFails(bobSelfRef.get());
  await assertFails(
    bobSelfRef.update({
      allowText: false,
      revision: 2,
      updatedAt: pastTimestamp(200),
    })
  );
  await assertFails(bobSelfRef.delete());
});


