const test = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

let testEnv;

const pastTime = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureTime = () => new Date(Date.now() + 600_000);

function validUserProfile(uid, overrides = {}) {
  const now = pastTime();
  return {
    userId: uid,
    displayName: 'Jogador Teste',
    avatarEmoji: '🔥',
    gender: 'UNSPECIFIED',
    physicalPreference: 'NO_PHYSICAL',
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOnlineRoom(roomCode, hostUid, overrides = {}) {
  const now = pastTime();
  return {
    roomCode,
    roomInstanceId: 'inst-001',
    hostUid,
    hostDeviceId: 'dev-host-1',
    memberUids: [hostUid],
    roomState: 'LOBBY_WAITING',
    selectedPack: 'CASAL',
    intensityLevel: 3,
    atmosphereTheme: 'ROMANTIC',
    timeLimitSeconds: 60,
    countdownSeconds: 0,
    currentRoundNumber: 0,
    currentCardText: '',
    currentTurnPlayerName: '',
    currentTurnDeviceId: '',
    currentTurnPhase: 'IDLE',
    currentTurnChoiceType: '',
    currentTargetPlayerName: '',
    truthLocked: false,
    dareLocked: false,
    chaosRemaining: 1,
    tvModeEnabled: false,
    latestNudgeTimestamp: 0,
    latestNudgeDeviceId: '',
    devicesJson: '[]',
    reactionsJson: '[]',
    voteStateJson: '',
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validRoomAction(roomCode, hostUid, senderUid, overrides = {}) {
  return {
    senderUid,
    hostUid,
    senderDeviceId: 'dev-guest-1',
    roomCode,
    roomInstanceId: 'inst-001',
    actionType: 'TOGGLE_READY',
    payloadJson: '{"isReady":true}',
    createdAt: pastTime(),
    ...overrides,
  };
}

function validSecretDoc(roomCode, hostUid, targetUid, overrides = {}) {
  const now = pastTime();
  return {
    targetUid,
    hostUid,
    roomCode,
    cardId: 'sec-1',
    targetPlayerId: 'dev-guest-1',
    targetPlayerName: 'Convidado',
    senderName: 'Anfitrião',
    title: 'Missão Secreta',
    challengeText: 'Faça um elogio inesperado antes do fim da rodada.',
    secretType: 'SECRET_MISSION',
    completed: false,
    revealed: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: 'demo-no-project',
    firestore: {
      rules: fs.readFileSync('firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test.after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test('1. Unauthenticated access is denied across all collections', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection('users').doc('u1').get());
  await assertFails(unauthDb.collection('users').doc('u1').set(validUserProfile('u1')));
  await assertFails(unauthDb.collection('online_rooms').doc('4821').get());
  await assertFails(unauthDb.collection('online_rooms').doc('4821').set(validOnlineRoom('4821', 'host1')));
  await assertFails(unauthDb.collection('online_rooms').doc('4821').collection('actions').doc('a1').get());
  await assertFails(unauthDb.collection('online_rooms').doc('4821').collection('secrets').doc('g1').get());
});

test('2. User profile owner CRUD succeeds, cross-user and schema violations fail', async () => {
  const aliceDb = testEnv.authenticatedContext('alice').firestore();
  const bobDb = testEnv.authenticatedContext('bob').firestore();

  const created = validUserProfile('alice');
  await assertSucceeds(aliceDb.collection('users').doc('alice').set(created));
  await assertSucceeds(aliceDb.collection('users').doc('alice').get());

  // Owner update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb.collection('users').doc('alice').update({
      displayName: 'Alice Pro',
      updatedAt: pastTime(1000),
    })
  );

  // Changing createdAt fails
  await assertFails(
    aliceDb.collection('users').doc('alice').update({
      createdAt: pastTime(1000),
      updatedAt: pastTime(500),
    })
  );

  // Shadow field fails
  await assertFails(
    aliceDb.collection('users').doc('alice').update({
      isAdmin: true,
      updatedAt: pastTime(500),
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection('users').doc('alice').update({
      displayName: 'Future Alice',
      updatedAt: futureTime(),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection('users').doc('alice').get());
  await assertFails(bobDb.collection('users').doc('alice').update({ displayName: 'Hacked', updatedAt: pastTime(500) }));

  // Listing users collection denied
  await assertFails(aliceDb.collection('users').get());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection('users').doc('alice').delete());
});

test('3. Online room lifecycle: host create/update, guest join/leave, filtered list, terminal lock', async () => {
  const hostDb = testEnv.authenticatedContext('host1').firestore();
  const guestDb = testEnv.authenticatedContext('guest1').firestore();
  const intruderDb = testEnv.authenticatedContext('intruder1').firestore();

  const roomData = validOnlineRoom('4821', 'host1');
  await assertSucceeds(hostDb.collection('online_rooms').doc('4821').set(roomData));

  // Unfiltered list is denied
  await assertFails(guestDb.collection('online_rooms').get());

  // Filtered list for member succeeds
  await assertSucceeds(hostDb.collection('online_rooms').where('memberUids', 'array-contains', 'host1').get());

  // Guest can lookup room by exact PIN
  await assertSucceeds(guestDb.collection('online_rooms').doc('4821').get());

  // Guest can join by adding ONLY their own UID + updatedAt
  await assertSucceeds(
    guestDb.collection('online_rooms').doc('4821').update({
      memberUids: ['host1', 'guest1'],
      updatedAt: pastTime(1000),
    })
  );

  // Guest cannot mutate host-only fields like roomState or intensityLevel
  await assertFails(
    guestDb.collection('online_rooms').doc('4821').update({
      intensityLevel: 5,
      updatedAt: pastTime(500),
    })
  );

  // Intruder cannot remove another member while joining
  await assertFails(
    intruderDb.collection('online_rooms').doc('4821').update({
      memberUids: ['host1', 'intruder1'],
      updatedAt: pastTime(500),
    })
  );

  // Guest can leave by removing ONLY their own UID + updatedAt
  await assertSucceeds(
    guestDb.collection('online_rooms').doc('4821').update({
      memberUids: ['host1'],
      updatedAt: pastTime(500),
    })
  );

  // Host starts game -> guests can no longer join during GAME_IN_PROGRESS
  await assertSucceeds(
    hostDb.collection('online_rooms').doc('4821').update({
      roomState: 'GAME_IN_PROGRESS',
      currentRoundNumber: 1,
      updatedAt: pastTime(400),
    })
  );
  await assertFails(
    intruderDb.collection('online_rooms').doc('4821').update({
      memberUids: ['host1', 'intruder1'],
      updatedAt: pastTime(300),
    })
  );

  // Host closes room -> ENDED terminal lock prevents further updates
  await assertSucceeds(
    hostDb.collection('online_rooms').doc('4821').update({
      roomState: 'ENDED',
      updatedAt: pastTime(200),
    })
  );
  await assertFails(
    hostDb.collection('online_rooms').doc('4821').update({
      roomState: 'LOBBY_WAITING',
      updatedAt: pastTime(100),
    })
  );
});

test('4. Room actions subcollection enforces membership, senderUid, host-filtered list, and immutability', async () => {
  const hostDb = testEnv.authenticatedContext('host1').firestore();
  const guestDb = testEnv.authenticatedContext('guest1').firestore();
  const outsiderDb = testEnv.authenticatedContext('outsider1').firestore();

  await assertSucceeds(hostDb.collection('online_rooms').doc('7390').set(validOnlineRoom('7390', 'host1')));
  await assertSucceeds(
    guestDb.collection('online_rooms').doc('7390').update({
      memberUids: ['host1', 'guest1'],
      updatedAt: pastTime(1000),
    })
  );

  // Outsider cannot post actions
  await assertFails(
    outsiderDb.collection('online_rooms').doc('7390').collection('actions').doc('a-bad').set(
      validRoomAction('7390', 'host1', 'outsider1')
    )
  );

  // Member cannot spoof another senderUid
  await assertFails(
    guestDb.collection('online_rooms').doc('7390').collection('actions').doc('a-spoof').set(
      validRoomAction('7390', 'host1', 'host1')
    )
  );

  // Member posts valid action
  await assertSucceeds(
    guestDb.collection('online_rooms').doc('7390').collection('actions').doc('a-1').set(
      validRoomAction('7390', 'host1', 'guest1')
    )
  );

  // Actions are append-only (no update)
  await assertFails(
    guestDb.collection('online_rooms').doc('7390').collection('actions').doc('a-1').update({
      payloadJson: '{"tampered":true}',
    })
  );

  // Unfiltered list denied for guest & host; host filtered list by hostUid succeeds
  await assertFails(guestDb.collection('online_rooms').doc('7390').collection('actions').get());
  await assertSucceeds(
    hostDb.collection('online_rooms').doc('7390').collection('actions').where('hostUid', '==', 'host1').get()
  );

  // Host deletes processed action
  await assertSucceeds(
    hostDb.collection('online_rooms').doc('7390').collection('actions').doc('a-1').delete()
  );
});

test('5. Secrets subcollection restricts visibility until revealed and limits target updates', async () => {
  const hostDb = testEnv.authenticatedContext('host1').firestore();
  const targetDb = testEnv.authenticatedContext('guest1').firestore();
  const otherGuestDb = testEnv.authenticatedContext('guest2').firestore();

  await assertSucceeds(hostDb.collection('online_rooms').doc('9012').set(validOnlineRoom('9012', 'host1')));
  await assertSucceeds(
    targetDb.collection('online_rooms').doc('9012').update({
      memberUids: ['host1', 'guest1'],
      updatedAt: pastTime(2000),
    })
  );
  await assertSucceeds(
    otherGuestDb.collection('online_rooms').doc('9012').update({
      memberUids: ['host1', 'guest1', 'guest2'],
      updatedAt: pastTime(1500),
    })
  );

  // Only host can create secrets
  await assertFails(
    targetDb.collection('online_rooms').doc('9012').collection('secrets').doc('guest1').set(
      validSecretDoc('9012', 'host1', 'guest1')
    )
  );
  await assertSucceeds(
    hostDb.collection('online_rooms').doc('9012').collection('secrets').doc('guest1').set(
      validSecretDoc('9012', 'host1', 'guest1')
    )
  );

  // Target can read; other guest cannot read while unrevealed
  await assertSucceeds(targetDb.collection('online_rooms').doc('9012').collection('secrets').doc('guest1').get());
  await assertFails(otherGuestDb.collection('online_rooms').doc('9012').collection('secrets').doc('guest1').get());

  // Target cannot rewrite challengeText
  await assertFails(
    targetDb.collection('online_rooms').doc('9012').collection('secrets').doc('guest1').update({
      challengeText: 'Texto alterado',
      updatedAt: pastTime(1000),
    })
  );

  // Target marks completed & revealed -> now other member can read
  await assertSucceeds(
    targetDb.collection('online_rooms').doc('9012').collection('secrets').doc('guest1').update({
      completed: true,
      revealed: true,
      updatedAt: pastTime(800),
    })
  );
  await assertSucceeds(otherGuestDb.collection('online_rooms').doc('9012').collection('secrets').doc('guest1').get());
});
