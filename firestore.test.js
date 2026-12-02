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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("posts").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "@alice",
      bio: "",
      visibility: "public",
      verifiedBadge: false,
      onlineStatus: "online",
      friendsCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("PublicProfile: owner create/update, public query alignment, and anti-spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Valid create (no @DocumentId id field, verifiedBadge = false)
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Khan",
      handle: "@alice",
      bio: "Connect & Chat",
      visibility: "public",
      verifiedBadge: false,
      onlineStatus: "online",
      friendsCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject self-assigned verifiedBadge=true or @DocumentId `id`
  await assertFails(
    bobDb.collection("public_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      handle: "@bob",
      bio: "",
      visibility: "public",
      verifiedBadge: true,
      onlineStatus: "online",
      friendsCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "Alice K.",
      bio: "Updated bio",
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot update Alice's profile
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(1000),
    })
  );

  // Filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("public_profiles").get());
});

test("PrivateAccount: strictly owner-isolated PII & settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      darkMode: false,
      notificationsEnabled: true,
      language: "English",
      blockedUserIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot read or write Alice's private PII
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").update({
      darkMode: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Posts, Likes & Comments: creation, public list query, engagement updates, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      authorHandle: "@alice",
      content: "Life is better with friends!",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unfiltered list fails; visibility-filtered list succeeds
  await assertFails(bobDb.collection("posts").get());
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );

  // Bob likes Alice's post (liked_posts + counter +1)
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_1").set({
      postId: "post_1",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot edit Alice's post content or delete Alice's post
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Hijacked content",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Bob can comment on post_1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      postVisibility: "public",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      text: "Awesome view!",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").where("postVisibility", "==", "public").get()
  );
});

test("Conversations & Messages: participant isolation and membership checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("dm_alice_bob").set({
      title: "",
      groupChat: false,
      participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      lastMessageText: "Hey!",
      lastMessageSenderId: ALICE_UID,
      lastMessageAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice and Bob can query their conversations; Charlie cannot access
  await assertSucceeds(
    bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("dm_alice_bob").get()
  );

  // Bob can send a message in dm_alice_bob and update typingUids
  await assertSucceeds(
    bobDb.collection("conversations").doc("dm_alice_bob").update({
      typingUids: [BOB_UID],
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("dm_alice_bob").collection("messages").doc("msg_1").set({
      conversationId: "dm_alice_bob",
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Hi! How are you?",
      messageType: "text",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("dm_alice_bob").collection("messages").doc("msg_voice").set({
      conversationId: "dm_alice_bob",
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Voice Message (0:03)",
      messageType: "voice_note",
      audioBase64: "AAAAIGZ0eXBNNEEg",
      durationSec: 3,
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(500),
    })
  );

  // Charlie cannot send a message or list messages in dm_alice_bob
  await assertFails(
    charlieDb.collection("conversations").doc("dm_alice_bob").collection("messages").doc("msg_2").set({
      conversationId: "dm_alice_bob",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      text: "Intruder",
      messageType: "text",
      participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: pastDate(1000),
    })
  );
  // Charlie cannot read msg_1, run an unfiltered list, or query Alice's messages
  await assertFails(
    charlieDb.collection("conversations").doc("dm_alice_bob").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("dm_alice_bob").collection("messages").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("dm_alice_bob").collection("messages").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Bob's aligned query succeeds
  await assertSucceeds(
    bobDb.collection("conversations").doc("dm_alice_bob").collection("messages").where("participantUids", "array-contains", BOB_UID).get()
  );
});

test("Calls: ringing, WebRTC offer/answer/ICE signaling, accept, end, and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      callerId: ALICE_UID,
      callerName: "Alice",
      calleeId: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "video",
      status: "ringing",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice sets WebRTC offerSdp; Bob cannot overwrite offerSdp
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      offerSdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    bobDb.collection("calls").doc("call_1").update({
      offerSdp: "tampered",
      updatedAt: pastDate(3500),
    })
  );

  // Charlie cannot read or update call_1 or write ICE candidates
  await assertFails(charlieDb.collection("calls").doc("call_1").get());
  await assertFails(
    charlieDb.collection("calls").doc("call_1").collection("candidates").doc("ice_bad").set({
      senderId: CHARLIE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.0.2.1 54400 typ host",
      createdAt: pastDate(3000),
    })
  );

  // Alice & Bob exchange ICE candidates; Charlie cannot read them
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").collection("candidates").doc("ice_1").set({
      senderId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.0.2.1 54400 typ host",
      createdAt: pastDate(2800),
    })
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").collection("candidates").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("calls").doc("call_1").collection("candidates").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Bob accepts and sends answerSdp; Alice cannot overwrite answerSdp
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      status: "accepted",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      answerSdp: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    aliceDb.collection("calls").doc("call_1").update({
      answerSdp: "tampered",
      updatedAt: pastDate(1200),
    })
  );

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      status: "ended",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: cannot update after ended
  await assertFails(
    bobDb.collection("calls").doc("call_1").update({
      status: "ringing",
      updatedAt: pastDate(500),
    })
  );
});

test("Friendships & Notifications: cross-user safety and constraints", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("friendships").doc("alice_123_bob_456").set({
      participantUids: [ALICE_UID, BOB_UID],
      requesterId: ALICE_UID,
      requesterName: "Alice",
      requesterHandle: "@alice",
      recipientId: BOB_UID,
      recipientName: "Bob",
      recipientHandle: "@bob",
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cannot self-accept her own request
  await assertFails(
    aliceDb.collection("friendships").doc("alice_123_bob_456").update({
      status: "accepted",
      updatedAt: pastDate(1000),
    })
  );

  // Bob accepts
  await assertSucceeds(
    bobDb.collection("friendships").doc("alice_123_bob_456").update({
      status: "accepted",
      updatedAt: pastDate(1000),
    })
  );

  // Alice sends notification to Bob; Bob marks read; Alice cannot read Bob's notifications
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("n_1").set({
      recipientId: BOB_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      type: "friend_request",
      title: "Friend Request",
      body: "Alice sent you a friend request",
      targetId: ALICE_UID,
      read: false,
      createdAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").get()
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("notifications").doc("n_1").update({
      read: true,
    })
  );
});
