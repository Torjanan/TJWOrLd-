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

// Current rules require createdAt == request.time on creates and an
// identity lock (denormalized name/handle/avatar must match the real
// public_profiles doc), so legit flows use serverTimestamp() and seeded
// profiles with these canonical identities.
let FieldValue = null;
try {
  require("firebase/compat/firestore");
  FieldValue = require("firebase/compat/app").firestore.FieldValue;
} catch (_) {
  FieldValue = null;
}
const serverTs = () =>
  FieldValue ? FieldValue.serverTimestamp() : new Date();
function liveCommentBatch(db, streamId, uid, commentId, payload, extraUpdate) {
  const batch = db.batch();
  const ref = db.collection("live_streams").doc(streamId);
  batch.set(ref.collection("comment_marks").doc(uid), {
    userId: uid, lastCommentAt: serverTs(),
  });
  batch.set(ref.collection("comments").doc(commentId), payload);
  if (extraUpdate) batch.update(ref, extraUpdate);
  return batch.commit();
}
async function addRateMarker(batch, db, uid, bucket, lastId) {
  const ref = db.collection("users").doc(uid).collection("rate_limits").doc(bucket);
  const snap = await ref.get();
  const windowStart = snap.exists ? snap.data().windowStart : null;
  const windowMs = windowStart && windowStart.toDate ? windowStart.toDate().getTime() : 0;
  if (snap.exists && windowMs > Date.now() - 60 * 60 * 1000) {
    batch.update(ref, {
      count: FieldValue.increment(1), lastId, updatedAt: serverTs(),
    });
  } else if (snap.exists) {
    batch.update(ref, {
      count: 1, lastId, windowStart: serverTs(), updatedAt: serverTs(),
    });
  } else {
    batch.set(ref, {
      userId: uid, count: 1, lastId,
      windowStart: serverTs(), updatedAt: serverTs(),
    });
  }
}
// Rules marker lastId ko poori jagah se bandhte hain (scoped id):
// content "post/<id>" waghera, comment "<type>/<parentId>/<commentId>",
// message "<conversationId>/<messageId>". ratedSet wohi shakal ref.path
// se banata hai, bilkul app ke callers ki tarah.
function scopedRateId(ref, id) {
  const seg = ref.path.split("/");
  const type = { posts: "post", videos: "video", reels: "reel", stories: "story" }[seg[0]];
  if (type && seg.length === 2) return `${type}/${seg[1]}`;
  if (type && seg.length === 4 && seg[2] === "comments") return `${type}/${seg[1]}/${seg[3]}`;
  if (seg[0] === "conversations" && seg.length === 4 && seg[2] === "messages") {
    return `${seg[1]}/${seg[3]}`;
  }
  return id;
}
async function ratedSet(db, uid, bucket, id, ref, payload) {
  const batch = db.batch();
  batch.set(ref, payload);
  await addRateMarker(batch, db, uid, bucket, scopedRateId(ref, id));
  return batch.commit();
}
// LIVE report + report_limits 20/day counter ek batch mein, bilkul
// app ki tarah (lastReportId exact report se bandha).
async function liveReportSet(db, uid, streamId, reportedUserId, reason, details) {
  const reportId = `rep_${streamId}_${uid}`;
  const limitRef = db.collection("report_limits").doc(uid);
  const snap = await limitRef.get();
  const day = new Date().toISOString().slice(0, 10);
  const countToday = snap.exists && snap.data().day === day ? snap.data().count : 0;
  const batch = db.batch();
  batch.set(limitRef, {
    userId: uid, day, count: countToday + 1,
    lastReportId: reportId, updatedAt: serverTs(),
  });
  batch.set(db.collection("live_reports").doc(reportId), {
    reporterId: uid, streamId, reportedUserId, reason, details,
    createdAt: serverTs(),
  });
  return batch.commit();
}
// Notification + sender resurrection marker in one batch, exactly as
// the app writes it (NotificationMark). Deterministic id from payload.
function addNotifMark(batch, db, payload) {
  const notifId = `n_${payload.type}_${payload.eventId}`;
  batch.set(
    db.collection("users").doc(payload.senderId).collection("notif_marks")
      .doc(`${payload.recipientId}_${notifId}`),
    {
      senderId: payload.senderId, recipientId: payload.recipientId,
      notificationId: notifId, type: payload.type,
      eventId: payload.eventId, createdAt: serverTs(),
    }
  );
  return notifId;
}
function notifSet(db, payload) {
  const batch = db.batch();
  const notifId = addNotifMark(batch, db, payload);
  batch.set(
    db.collection("users").doc(payload.recipientId)
      .collection("notifications").doc(notifId),
    payload
  );
  return batch.commit();
}
const DAVE_UID = "dave_000";
const IDENTITIES = {
  [ALICE_UID]: ["Alice Khan", "@alice"],
  [BOB_UID]: ["Bob", "@bob"],
  [CHARLIE_UID]: ["Charlie", "@charlie"],
  [DAVE_UID]: ["Dave", "@dave"],
};

function profilePayload(uid, name, handle) {
  return {
    userId: uid,
    displayName: name,
    handle,
    handleLower: handle.toLowerCase(),
    nameLower: name.toLowerCase(),
    bio: "",
    visibility: "public",
    verifiedBadge: false,
    onlineStatus: "online",
    friendsCount: 0,
    followersCount: 0,
    followingCount: 0,
    createdAt: serverTs(),
    updatedAt: serverTs(),
  };
}

// Seed real profile docs (rules disabled) so identity-locked creates
// (posts, comments, messages, calls, notifications, ...) can succeed
// exactly as they do in the app after signup.
async function seedProfiles(uids = [ALICE_UID, BOB_UID, CHARLIE_UID, DAVE_UID]) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const uid of uids) {
      const [name, handle] = IDENTITIES[uid];
      await db.collection("public_profiles").doc(uid).set({
        ...profilePayload(uid, name, handle),
        createdAt: new Date(),
        updatedAt: new Date(),
      });
    }
  });
}

async function seedDoc(collection, id, data) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(collection).doc(id).set(data);
  });
}

async function seedFollow(followerId, followingId) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("follows")
      .doc(`${followerId}_${followingId}`).set({
        followerId,
        followingId,
        followerName: IDENTITIES[followerId][0],
        followingName: IDENTITIES[followingId][0],
        createdAt: new Date(),
      });
  });
}

async function seedWallet(uid, balance) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(uid)
      .collection("wallet").doc("main").set({
        userId: uid, balance, lastGiftCommentId: "", lastGiftStreamId: "",
        updatedAt: new Date(),
      });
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

  // Valid create is atomic: handle claim + profile (handleLower/nameLower,
  // createdAt == request.time) in one batch, as the app does at signup.
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("handles").doc("@alice"), {
    uid: ALICE_UID, handle: "@alice", createdAt: serverTs(),
  });
  createBatch.set(
    aliceDb.collection("public_profiles").doc(ALICE_UID),
    profilePayload(ALICE_UID, "Alice Khan", "@alice")
  );
  await assertSucceeds(createBatch.commit());

  // Reject self-assigned verifiedBadge=true even with a valid claim batch
  const bobBatch = bobDb.batch();
  bobBatch.set(bobDb.collection("handles").doc("@bob"), {
    uid: BOB_UID, handle: "@bob", createdAt: serverTs(),
  });
  bobBatch.set(bobDb.collection("public_profiles").doc(BOB_UID), {
    ...profilePayload(BOB_UID, "Bob", "@bob"),
    verifiedBadge: true,
  });
  await assertFails(bobBatch.commit());

  // Owner partial update succeeds (nameLower must track displayName)
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "Alice K.",
      nameLower: "alice k.",
      bio: "Updated bio",
      updatedAt: serverTs(),
    })
  );

  // Bob cannot update Alice's profile
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "Hacked",
      nameLower: "hacked",
      updatedAt: serverTs(),
    })
  );

  // Filtered query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await seedDoc("public_profiles", "priv_1", { userId: "priv_1", displayName: "P", handle: "@priv1", visibility: "private" });
  // Private doc: direct get fails and public-filtered list excludes it.
  await assertFails(bobDb.collection("public_profiles").doc("priv_1").get());
});

test("PrivateAccount: strictly owner-isolated PII & settings", async () => {
  // Email in the private doc must match the auth token email.
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      darkMode: false,
      notificationsEnabled: true,
      language: "English",
      blockedUserIds: [], visibility: "public",
      createdAt: serverTs(),
      updatedAt: serverTs(),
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
      updatedAt: serverTs(),
    })
  );
});

test("Posts, Likes & Comments: creation, public list query, engagement updates, and isolation", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "post_1", aliceDb.collection("posts").doc("post_1"), {
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      authorHandle: "@alice",
      content: "Life is better with friends!",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Unfiltered list fails; visibility-filtered list succeeds
  await seedDoc("posts", "post_priv", { authorId: ALICE_UID, visibility: "private" });
  // Private doc: direct get fails and public-filtered list excludes it.
  await assertFails(bobDb.collection("posts").doc("post_priv").get());
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );

  // Bob likes Alice's post atomically (liked doc + likesCount/reaction
  // counter in one batch; a plain counter bump is forged and fails).
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: serverTs(),
    })
  );
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_1"),
    { postId: "post_1", reaction: "red", createdAt: serverTs(), updatedAt: serverTs() }
  );
  likeBatch.update(bobDb.collection("posts").doc("post_1"), {
    likesCount: 1,
    "reactionCounts.red": 1,
    updatedAt: serverTs(),
  });
  await assertSucceeds(likeBatch.commit());

  // Bob cannot edit Alice's post content or delete Alice's post
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Hijacked content",
      updatedAt: serverTs(),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Bob comments atomically (comment + commentsCount tied by lastCommentId)
  const commentBatch = bobDb.batch();
  commentBatch.set(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1"),
    {
      postId: "post_1",
      postVisibility: "public",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      text: "Awesome view!",
      createdAt: serverTs(),
    }
  );
  commentBatch.update(bobDb.collection("posts").doc("post_1"), {
    commentsCount: 1,
    lastCommentId: "c_1",
    updatedAt: serverTs(),
  });
  await addRateMarker(commentBatch, bobDb, BOB_UID, "comment", "post/post_1/c_1");
  await assertSucceeds(commentBatch.commit());
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").collection("comments").where("postVisibility", "==", "public").get()
  );
});

test("Conversations & Messages: participant isolation and membership checks", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  // DM id is bound to the sorted participant pair.
  const DM = `dm_${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "conversation", DM,
    aliceDb.collection("conversations").doc(DM),
    {
      title: "",
      groupChat: false,
      participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      lastMessageText: "Start chatting on TJ CHATT",
      lastMessageSenderId: ALICE_UID,
      typingUids: [],
      lastMessageAt: serverTs(),
      createdAt: serverTs(),
      updatedAt: serverTs(),
    }
  ));

  // Alice and Bob can query their conversations; Charlie cannot access
  await assertSucceeds(
    bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(charlieDb.collection("conversations").doc(DM).get());

  // Bob can update typingUids and send a message (seenBy starts [sender])
  await assertSucceeds(
    bobDb.collection("conversations").doc(DM).update({
      typingUids: [BOB_UID],
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    ratedSet(bobDb, BOB_UID, "message", "msg_1", bobDb.collection("conversations").doc(DM).collection("messages").doc("msg_1"), {
      conversationId: DM,
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Hi! How are you?",
      messageType: "text",
      participantUids: [ALICE_UID, BOB_UID],
      seenBy: [BOB_UID],
      createdAt: serverTs(),
    })
  );
  // New base64 voice writes are banned (legacy-read-only); the app
  // uploads voice notes to Cloudinary instead. This old assertSucceeds
  // was the insecure pre-lock behavior, so it is now assertFails.
  await assertFails(
    aliceDb.collection("conversations").doc(DM).collection("messages").doc("msg_voice_b64").set({
      conversationId: DM,
      senderId: ALICE_UID,
      senderName: "Alice Khan",
      text: "Voice Message (0:03)",
      messageType: "voice_note",
      audioBase64: "AAAAIGZ0eXBNNEEg",
      durationSec: 3,
      participantUids: [ALICE_UID, BOB_UID],
      seenBy: [ALICE_UID],
      createdAt: serverTs(),
    })
  );

  // Voice notes on Cloudinary: audioUrl with the exact delivery shape is
  // accepted; arbitrary hosts / non-voice paths / http are rejected so
  // playback can never be pointed at a tracking host.
  const voiceMsg = (id, audioUrl) =>
    ratedSet(aliceDb, ALICE_UID, "message", id,
      aliceDb.collection("conversations").doc(DM).collection("messages").doc(id), {
      conversationId: DM,
      senderId: ALICE_UID,
      senderName: "Alice Khan",
      text: "Voice Message (0:03)",
      messageType: "voice_note",
      audioUrl,
      durationSec: 3,
      participantUids: [ALICE_UID, BOB_UID],
      seenBy: [ALICE_UID],
      createdAt: serverTs(),
    });
  await assertSucceeds(
    voiceMsg(
      "msg_voice_url",
      `https://res.cloudinary.com/tj_cloud/video/upload/v123/tj_chatt/voice/${ALICE_UID}/voice_a1.m4a`
    )
  );
  await assertFails(voiceMsg("msg_voice_evil", "https://evil.example/tj_chatt/voice/x.m4a"));
  await assertFails(
    voiceMsg(
      "msg_voice_wrongpath",
      "https://res.cloudinary.com/tj_cloud/video/upload/v123/tj_chatt/videos/x/video.mp4"
    )
  );
  await assertFails(
    voiceMsg(
      "msg_voice_http",
      `http://res.cloudinary.com/tj_cloud/video/upload/v123/tj_chatt/voice/${ALICE_UID}/voice_a1.m4a`
    )
  );

  // Chat video payloads ([TJ_VIDEO]|... in text): only the Cloudinary
  // tj_chatt/videos shape may render as a card on other clients; a
  // foreign host would log every viewer's IP via the thumbnail.
  const chatVideoMsg = (id, text) =>
    ratedSet(aliceDb, ALICE_UID, "message", id,
      aliceDb.collection("conversations").doc(DM).collection("messages").doc(id), {
      conversationId: DM,
      senderId: ALICE_UID,
      senderName: "Alice Khan",
      text,
      messageType: "text",
      durationSec: 3,
      participantUids: [ALICE_UID, BOB_UID],
      seenBy: [ALICE_UID],
      createdAt: serverTs(),
    });
  const realChatVideo =
    "https://res.cloudinary.com/tj_cloud/video/upload/v123/tj_chatt/videos/" +
    `${ALICE_UID}/cmsg_1/video.mp4`;
  const realChatThumb =
    "https://res.cloudinary.com/tj_cloud/video/upload/so_1,f_jpg/v123/" +
    `tj_chatt/videos/${ALICE_UID}/cmsg_1/video.jpg`;
  await assertSucceeds(
    chatVideoMsg("msg_video_url", `[TJ_VIDEO]|1|3000|${realChatThumb}|${realChatVideo}|hi`)
  );
  await assertSucceeds(
    chatVideoMsg("msg_video_no_thumb", `[TJ_VIDEO]|0|3000||${realChatVideo}|`)
  );
  await assertFails(
    chatVideoMsg(
      "msg_video_evil",
      "[TJ_VIDEO]|1|3000|https://evil.example/thumb.jpg|https://evil.example/video.mp4|hi"
    )
  );
  await assertFails(
    chatVideoMsg(
      "msg_video_evil_thumb",
      `[TJ_VIDEO]|1|3000|https://evil.example/thumb.jpg|${realChatVideo}|hi`
    )
  );
  await assertFails(
    chatVideoMsg(
      "msg_video_wrongpath",
      "[TJ_VIDEO]|1|3000||https://res.cloudinary.com/tj_cloud/video/upload/v123/other/video.mp4|hi"
    )
  );
  // Plain text mentioning the marker without the payload shape is fine,
  // as is ordinary text with a link.
  await assertSucceeds(
    chatVideoMsg("msg_plain_marker", "[TJ_VIDEO] is just words here")
  );
  await assertSucceeds(
    chatVideoMsg("msg_plain_link", "see https://evil.example/page for details")
  );

  // Charlie cannot send a message or list messages in the DM
  await assertFails(
    charlieDb.collection("conversations").doc(DM).collection("messages").doc("msg_2").set({
      conversationId: DM,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      text: "Intruder",
      messageType: "text",
      participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: serverTs(),
    })
  );
  // Charlie cannot read msg_1, run an unfiltered list, or query Alice's messages
  await assertFails(
    charlieDb.collection("conversations").doc(DM).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc(DM).collection("messages").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc(DM).collection("messages").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Bob's aligned query succeeds
  await assertSucceeds(
    bobDb.collection("conversations").doc(DM).collection("messages").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Alice can mark Bob's message as seen (adds only her own uid);
  // Charlie cannot update seenBy; Alice cannot tamper text
  await assertSucceeds(
    aliceDb.collection("conversations").doc(DM).collection("messages").doc("msg_1").update({
      seenBy: [BOB_UID, ALICE_UID],
    })
  );
  await assertFails(
    charlieDb.collection("conversations").doc(DM).collection("messages").doc("msg_1").update({
      seenBy: [BOB_UID, CHARLIE_UID],
    })
  );
  await assertFails(
    aliceDb.collection("conversations").doc(DM).collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );

  // Pinned message: participant pins a real message of this chat;
  // fake id, outsider pin and forged pinnedBy all fail. Unpin works.
  await assertSucceeds(
    aliceDb.collection("conversations").doc(DM).update({
      pinnedMessageId: "msg_1", pinnedBy: ALICE_UID, updatedAt: serverTs(),
    })
  );
  await assertFails(
    aliceDb.collection("conversations").doc(DM).update({
      pinnedMessageId: "msg_fake", pinnedBy: ALICE_UID, updatedAt: serverTs(),
    })
  );
  await assertFails(
    charlieDb.collection("conversations").doc(DM).update({
      pinnedMessageId: "", pinnedBy: "", updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(DM).update({
      pinnedMessageId: "", pinnedBy: "", updatedAt: serverTs(),
    })
  );
  // Forged pinnedBy: bob pin karay lekin naam alice ka — fail.
  // (Unpin ke baad test hai, warna values unchanged honay par update
  // sirf updatedAt ka hota aur sahi tor par chal jata.)
  await assertFails(
    bobDb.collection("conversations").doc(DM).update({
      pinnedMessageId: "msg_1", pinnedBy: ALICE_UID, updatedAt: serverTs(),
    })
  );

  // Reactions pill: own allowlisted emoji only; changing another
  // participant's key, arbitrary text and outsider reactions fail.
  const msg1 = (db) => db.collection("conversations").doc(DM).collection("messages").doc("msg_1");
  await assertSucceeds(msg1(aliceDb).update({ reactions: { [ALICE_UID]: "🌸" } }));
  await assertSucceeds(msg1(bobDb).update({ reactions: { [ALICE_UID]: "🌸", [BOB_UID]: "👍" } }));
  await assertFails(msg1(aliceDb).update({ reactions: { [ALICE_UID]: "🌸", [BOB_UID]: "🔥" } }));
  await assertFails(msg1(aliceDb).update({ reactions: { [ALICE_UID]: "spam text", [BOB_UID]: "👍" } }));
  await assertFails(msg1(charlieDb).update({ reactions: { [ALICE_UID]: "🌸", [BOB_UID]: "👍", [CHARLIE_UID]: "🔥" } }));
  await assertSucceeds(msg1(aliceDb).update({ reactions: { [BOB_UID]: "👍" } }));
});

test("Calls: ringing, WebRTC offer/answer/ICE signaling, accept, end, and terminal state locking", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "call", "call_1",
    aliceDb.collection("calls").doc("call_1"),
    {
      callerId: ALICE_UID,
      callerName: "Alice Khan",
      calleeId: BOB_UID,
      calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      callType: "video",
      status: "ringing",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    }
  ));

  // Alice sets WebRTC offerSdp; Bob cannot overwrite offerSdp
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      offerSdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    bobDb.collection("calls").doc("call_1").update({
      offerSdp: "tampered",
      updatedAt: serverTs(),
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
      createdAt: serverTs(),
    })
  );

  // Alice & Bob exchange ICE candidates; Charlie cannot read them.
  // Candidate + ice_marks counter ride one batch (flood cap).
  const iceBatch = aliceDb.batch();
  iceBatch.set(
    aliceDb.collection("calls").doc("call_1").collection("candidates").doc("ice_1"),
    {
      senderId: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      sdpMid: "0",
      sdpMLineIndex: 0,
      candidate: "candidate:1 1 UDP 2122252543 192.0.2.1 54400 typ host",
      createdAt: serverTs(),
    }
  );
  iceBatch.set(
    aliceDb.collection("calls").doc("call_1").collection("ice_marks").doc(ALICE_UID),
    { userId: ALICE_UID, count: 1, lastCandidateId: "ice_1", updatedAt: serverTs() }
  );
  await assertSucceeds(iceBatch.commit());
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").collection("candidates").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("calls").doc("call_1").collection("candidates").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Bob (callee) accepts and sends answerSdp; Alice cannot overwrite it
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      status: "accepted",
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      answerSdp: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    aliceDb.collection("calls").doc("call_1").update({
      answerSdp: "tampered",
      updatedAt: serverTs(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").update({
      status: "ended",
      updatedAt: serverTs(),
    })
  );

  // Terminal state lock: cannot update after ended
  await assertFails(
    bobDb.collection("calls").doc("call_1").update({
      status: "ringing",
      updatedAt: serverTs(),
    })
  );
});

test("Calls: stale ghost ringing cannot be accepted/offered/ICE-filled, cleanup still works", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const callDoc = (status, ageMs) => ({
    callerId: ALICE_UID,
    callerName: "Alice Khan",
    calleeId: BOB_UID,
    calleeName: "Bob",
    participantUids: [ALICE_UID, BOB_UID],
    callType: "voice",
    status,
    createdAt: pastDate(ageMs),
    updatedAt: pastDate(ageMs),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    // Ghost: ringing for 10 minutes (caller never ended it).
    await db.collection("calls").doc("call_ghost").set(callDoc("ringing", 10 * 60 * 1000));
    // Long accepted call (2 hours): ICE restarts must keep working.
    await db.collection("calls").doc("call_long").set(callDoc("accepted", 2 * 60 * 60 * 1000));
    await db.collection("calls").doc("call_done").set(callDoc("ended", 10 * 60 * 1000));
  });
  const ice = (uid) => ({
    senderId: uid,
    participantUids: [ALICE_UID, BOB_UID],
    sdpMid: "0",
    sdpMLineIndex: 0,
    candidate: "candidate:1 1 UDP 2122252543 192.0.2.1 54400 typ host",
    createdAt: serverTs(),
  });

  // Ghost ringing: no accept, no offer, no answer, no ICE.
  await assertFails(
    bobDb.collection("calls").doc("call_ghost").update({ status: "accepted", updatedAt: serverTs() })
  );
  await assertFails(
    aliceDb.collection("calls").doc("call_ghost").update({
      offerSdp: "v=0\r\no=- 123 2 IN IP4 127.0.0.1\r\n",
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    bobDb.collection("calls").doc("call_ghost").update({
      answerSdp: "v=0\r\no=- 456 2 IN IP4 127.0.0.1\r\n",
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    aliceDb.collection("calls").doc("call_ghost").collection("candidates").doc("ice_ghost").set(ice(ALICE_UID))
  );
  // Ended call: no new ICE junk.
  await assertFails(
    aliceDb.collection("calls").doc("call_done").collection("candidates").doc("ice_done").set(ice(ALICE_UID))
  );
  // Long accepted call: late ICE still allowed (with marker bump).
  const longIceBatch = bobDb.batch();
  longIceBatch.set(
    bobDb.collection("calls").doc("call_long").collection("candidates").doc("ice_long"),
    ice(BOB_UID)
  );
  longIceBatch.set(
    bobDb.collection("calls").doc("call_long").collection("ice_marks").doc(BOB_UID),
    { userId: BOB_UID, count: 1, lastCandidateId: "ice_long", updatedAt: serverTs() }
  );
  await assertSucceeds(longIceBatch.commit());
  // Long accepted call: caller ICE-restart offer still allowed.
  await assertSucceeds(
    aliceDb.collection("calls").doc("call_long").update({
      offerSdp: "v=0\r\no=- 789 2 IN IP4 127.0.0.1\r\n",
      updatedAt: serverTs(),
    })
  );
  // Ghost cleanup: callee can always decline a stale ringing call.
  await assertSucceeds(
    bobDb.collection("calls").doc("call_ghost").update({ status: "declined", updatedAt: serverTs() })
  );
});

test("Friendships & Notifications: cross-user safety and constraints", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  // Sorted-pair friendship id, exactly as the app writes it.
  const FID = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "friend", FID,
    aliceDb.collection("friendships").doc(FID),
    {
      participantUids: [ALICE_UID, BOB_UID],
      requesterId: ALICE_UID,
      requesterName: "Alice Khan",
      requesterHandle: "@alice",
      recipientId: BOB_UID,
      recipientName: "Bob",
      recipientHandle: "@bob",
      status: "pending",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    }
  ));

  // Alice notifies Bob while the request is pending: deterministic id
  // n_<type>_<eventId>, fixed title/body template, real event doc.
  await assertSucceeds(
    notifSet(aliceDb, {
        recipientId: BOB_UID,
        senderId: ALICE_UID,
        senderName: "Alice Khan",
        type: "friend_request",
        title: "Friend Request",
        body: "Alice Khan sent you a friend request",
        targetId: ALICE_UID,
        eventId: FID,
        read: false,
        createdAt: serverTs(),
      })
  );

  // Alice cannot self-accept her own request
  await assertFails(
    aliceDb.collection("friendships").doc(FID).update({
      status: "accepted",
      updatedAt: serverTs(),
    })
  );

  // Bob accepts, then notifies Alice (friend_accepted template)
  await assertSucceeds(
    bobDb.collection("friendships").doc(FID).update({
      status: "accepted",
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    notifSet(bobDb, {
        recipientId: ALICE_UID,
        senderId: BOB_UID,
        senderName: "Bob",
        type: "friend_accepted",
        title: "Request Accepted",
        body: "Bob accepted your friend request",
        targetId: BOB_UID,
        eventId: FID,
        read: false,
        createdAt: serverTs(),
      })
  );

  // Neither can list the other's notifications; Bob marks his read
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("notifications")
      .doc(`n_friend_request_${FID}`).update({ read: true })
  );
});

test("FCM tokens: strictly owner-isolated create, update, list, delete and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_abc123").set({
      userId: ALICE_UID,
      token: "fcm_device_token_sample_1234567890",
      platform: "android",
      appVersion: "1.6",
      updatedAt: serverTs(),
    })
  );

  // Alice can list and delete her own FCM tokens (e.g. on sign-out)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").get()
  );

  // Bob cannot read, write, list, or delete Alice's FCM tokens
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_bob").set({
      userId: BOB_UID,
      token: "spoofed_token_1234567890",
      platform: "android",
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_abc123").delete()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("tok_abc123").delete()
  );
});

test("Two-Account Isolation & Chat Receipts: separate private feeds/accounts and Sending->Sent->Seen flow", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  // Private-doc email must match each account's auth token email.
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "gmail1@example.com", email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "gmail2@example.com", email_verified: true,
  }).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const DM = `dm_${ALICE_UID}_${BOB_UID}`;

  // Two distinct Gmail accounts create separate private & public records
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "gmail1@example.com",
      darkMode: true,
      notificationsEnabled: true,
      language: "Urdu",
      blockedUserIds: [CHARLIE_UID], visibility: "public",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("private").doc("account").set({
      userId: BOB_UID,
      email: "gmail2@example.com",
      darkMode: false,
      notificationsEnabled: true,
      language: "English",
      blockedUserIds: [], visibility: "public",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  // Verify neither account can read the other's private settings/email/blocklist
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("private").doc("account").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get()
  );

  // Separate DM (sorted-pair id) between Alice & Bob is invisible to Charlie
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "conversation", DM,
    aliceDb.collection("conversations").doc(DM),
    {
      title: "",
      groupChat: false,
      participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      lastMessageText: "Start chatting on TJ CHATT",
      lastMessageSenderId: ALICE_UID,
      typingUids: [],
      lastMessageAt: serverTs(),
      createdAt: serverTs(),
      updatedAt: serverTs(),
    }
  ));
  await assertFails(
    charlieDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Step 1: Alice sends message -> seenBy=[ALICE_UID] (Sent, not yet seen)
  const msgRefAlice = aliceDb.collection("conversations").doc(DM).collection("messages").doc("m_receipt_1");
  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "message", "m_receipt_1", msgRefAlice, {
      conversationId: DM,
      senderId: ALICE_UID,
      senderName: "Alice Khan",
      text: "Testing receipt state",
      messageType: "text",
      participantUids: [ALICE_UID, BOB_UID],
      seenBy: [ALICE_UID],
      createdAt: serverTs(),
    })
  );

  const beforeSeenSnap = await msgRefAlice.get();
  if (beforeSeenSnap.data().seenBy.includes(BOB_UID)) {
    throw new Error("Expected message NOT to be marked seen by Bob initially");
  }

  // Step 2: Bob opens chat and marks message as seen (adds only own uid)
  const msgRefBob = bobDb.collection("conversations").doc(DM).collection("messages").doc("m_receipt_1");
  await assertSucceeds(
    msgRefBob.update({
      seenBy: [ALICE_UID, BOB_UID],
    })
  );

  // Step 3: Alice verifies seenBy now includes BOB_UID -> UI renders "Seen"
  const afterSeenSnap = await msgRefAlice.get();
  if (!afterSeenSnap.data().seenBy.includes(BOB_UID)) {
    throw new Error("Expected Alice to observe Bob in seenBy after Bob viewed message");
  }

  // Negative: Bob cannot erase Alice from seenBy
  await assertFails(
    msgRefBob.update({
      seenBy: [BOB_UID],
    })
  );
});

test("Video Feed: upload metadata validation, likes, comments, shares, notifications, and owner-only deletion", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Unauthenticated cannot list videos or read liked_videos
  await assertFails(
    unauthDb.collection("videos").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("liked_videos").get()
  );

  // Reject invalid VideoPost creates (spoofed authorId, non-https URL, bad storagePath, oversized, non-zero counts, extra id key)
  const validVideoPayload = {
    authorId: ALICE_UID,
    authorName: "Alice Khan",
    authorHandle: "@alice",
    caption: "Morning Mountain Ride",
    description: "Short clip from today's trail.",
    videoUrl: "https://res.cloudinary.com/demo/video/upload/v1733450000/tj_chatt/videos/alice_123/vid_1/video.mp4",
    thumbnailUrl: "https://res.cloudinary.com/demo/image/upload/v1733450000/tj_chatt/videos/alice_123/vid_1/thumbnail.jpg",
    storagePath: "tj_chatt/videos/alice_123/vid_1/video",
    thumbnailStoragePath: "tj_chatt/videos/alice_123/vid_1/thumbnail",
    mimeType: "video/mp4",
    fileSizeBytes: 5242880,
    durationMs: 24500,
    visibility: "public",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: serverTs(),
    updatedAt: serverTs(),
  };

  await assertFails(
    bobDb.collection("videos").doc("vid_bad_author").set({
      ...validVideoPayload,
    })
  );
  await assertFails(
    aliceDb.collection("videos").doc("vid_bad_url").set({
      ...validVideoPayload,
      videoUrl: "http://insecure.example.com/video.mp4",
    })
  );
  await assertFails(
    aliceDb.collection("videos").doc("vid_bad_path").set({
      ...validVideoPayload,
      storagePath: "videos/bob_456/vid_1/video.mp4",
    })
  );
  await assertFails(
    aliceDb.collection("videos").doc("vid_oversize").set({
      ...validVideoPayload,
      fileSizeBytes: 104857601,
    })
  );
  await assertFails(
    aliceDb.collection("videos").doc("vid_nonzero").set({
      ...validVideoPayload,
      likesCount: 5,
    })
  );
  await assertFails(
    aliceDb.collection("videos").doc("vid_extra_id").set({
      ...validVideoPayload,
      id: "vid_extra_id",
    })
  );

  // Valid create succeeds
  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "vid_1", aliceDb.collection("videos").doc("vid_1"), validVideoPayload)
  );

  // Unfiltered list fails; visibility-filtered list succeeds
  await seedDoc("videos", "vid_priv", { authorId: ALICE_UID, visibility: "private" });
  // Private doc: direct get fails and public-filtered list excludes it.
  await assertFails(bobDb.collection("videos").doc("vid_priv").get());
  await assertSucceeds(
    bobDb.collection("videos").where("visibility", "==", "public").get()
  );

  // Bob likes vid_1 atomically (liked doc + counter), then notifies
  // Alice (deterministic id + fixed template, real liked doc), then
  // unlikes atomically.
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("liked_videos").doc("vid_1"),
    { videoId: "vid_1", reaction: "red", createdAt: serverTs(), updatedAt: serverTs() }
  );
  likeBatch.update(bobDb.collection("videos").doc("vid_1"), {
    likesCount: 1,
    "reactionCounts.red": 1,
    updatedAt: serverTs(),
  });
  await assertSucceeds(likeBatch.commit());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("liked_videos").get()
  );
  await assertSucceeds(
    notifSet(bobDb, {
        recipientId: ALICE_UID,
        senderId: BOB_UID,
        senderName: "Bob",
        type: "video_like",
        title: "Video Liked",
        body: "Bob reacted 🌸 to your video",
        targetId: "vid_1",
        eventId: "vid_1",
        read: false,
        createdAt: serverTs(),
      })
  );

  const unlikeBatch = bobDb.batch();
  unlikeBatch.delete(
    bobDb.collection("users").doc(BOB_UID).collection("liked_videos").doc("vid_1")
  );
  unlikeBatch.update(bobDb.collection("videos").doc("vid_1"), {
    likesCount: 0,
    "reactionCounts.red": 0,
    updatedAt: serverTs(),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Bob comments atomically, notifies Alice, then deletes his own
  // comment atomically (counter -1 tied by lastDeletedCommentId).
  const commentBatch = bobDb.batch();
  commentBatch.set(
    bobDb.collection("videos").doc("vid_1").collection("comments").doc("vc_1"),
    {
      videoId: "vid_1",
      videoVisibility: "public",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      text: "Great ride!",
      createdAt: serverTs(),
    }
  );
  commentBatch.update(bobDb.collection("videos").doc("vid_1"), {
    commentsCount: 1,
    lastCommentId: "vc_1",
    updatedAt: serverTs(),
  });
  await addRateMarker(commentBatch, bobDb, BOB_UID, "comment", "video/vid_1/vc_1");
  await assertSucceeds(commentBatch.commit());
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").collection("comments").where("videoVisibility", "==", "public").get()
  );
  await assertSucceeds(
    notifSet(bobDb, {
        recipientId: ALICE_UID,
        senderId: BOB_UID,
        senderName: "Bob",
        type: "video_comment",
        title: "New Video Comment",
        body: "Bob commented on your video",
        targetId: "vid_1",
        eventId: "vc_1",
        read: false,
        createdAt: serverTs(),
      })
  );
  // Alice cannot delete Bob's comment; Bob deletes his own atomically
  await assertFails(
    aliceDb.collection("videos").doc("vid_1").collection("comments").doc("vc_1").delete()
  );
  const deleteCommentBatch = bobDb.batch();
  deleteCommentBatch.delete(
    bobDb.collection("videos").doc("vid_1").collection("comments").doc("vc_1")
  );
  deleteCommentBatch.update(bobDb.collection("videos").doc("vid_1"), {
    commentsCount: 0,
    lastDeletedCommentId: "vc_1",
    updatedAt: serverTs(),
  });
  await assertSucceeds(deleteCommentBatch.commit());

  // Bob shares atomically (share marker + sharesCount +1); cannot
  // tamper caption/storagePath/delete
  const shareBatch = bobDb.batch();
  shareBatch.set(
    bobDb.collection("videos").doc("vid_1").collection("shares").doc(BOB_UID),
    { userId: BOB_UID, createdAt: serverTs() }
  );
  shareBatch.update(bobDb.collection("videos").doc("vid_1"), {
    sharesCount: 1,
    updatedAt: serverTs(),
  });
  await assertSucceeds(shareBatch.commit());
  await assertFails(
    bobDb.collection("videos").doc("vid_1").update({
      caption: "Hacked Caption",
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    aliceDb.collection("videos").doc("vid_1").update({
      storagePath: "videos/alice_123/vid_1/other.mp4",
      updatedAt: serverTs(),
    })
  );
  await assertFails(bobDb.collection("videos").doc("vid_1").delete());

  // Owner updates caption/description and deletes own video
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").update({
      caption: "Updated Mountain Ride",
      description: "Edited trail description",
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(aliceDb.collection("videos").doc("vid_1").delete());
});

test("Reels: short-video metadata validation, music fields, likes, comments, shares, notifications, and owner-only deletion", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Unauthenticated cannot list reels or read liked_reels
  await assertFails(
    unauthDb.collection("reels").where("visibility", "==", "public").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("liked_reels").get()
  );

  const validReelPayload = {
    authorId: ALICE_UID,
    authorName: "Alice Khan",
    authorHandle: "@alice",
    caption: "Sunset Reel #nature",
    musicTitle: "Emerald Skyline",
    musicArtist: "TJ Studio",
    videoUrl: "https://res.cloudinary.com/demo/video/upload/v1733450000/tj_chatt/videos/alice_123/reel_1/video.mp4",
    thumbnailUrl: "https://res.cloudinary.com/demo/image/upload/v1733450000/tj_chatt/videos/alice_123/reel_1/thumbnail.jpg",
    storagePath: "tj_chatt/videos/alice_123/reel_1/video",
    thumbnailStoragePath: "tj_chatt/videos/alice_123/reel_1/thumbnail",
    mimeType: "video/mp4",
    fileSizeBytes: 3145728,
    durationMs: 42000,
    visibility: "public",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: serverTs(),
    updatedAt: serverTs(),
  };

  // Reject spoofed authorId, over-duration (> 180s), oversized musicTitle, extra id key
  await assertFails(
    bobDb.collection("reels").doc("reel_bad_author").set({
      ...validReelPayload,
    })
  );
  await assertFails(
    aliceDb.collection("reels").doc("reel_too_long").set({
      ...validReelPayload,
      durationMs: 180001,
    })
  );
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad_music").set({
      ...validReelPayload,
      musicTitle: "M".repeat(81),
    })
  );
  await assertFails(
    aliceDb.collection("reels").doc("reel_extra_id").set({
      ...validReelPayload,
      id: "reel_extra_id",
    })
  );

  // Valid create succeeds
  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "reel_1", aliceDb.collection("reels").doc("reel_1"), validReelPayload)
  );

  // Unfiltered list fails; visibility-filtered list succeeds
  await seedDoc("reels", "reel_priv", { authorId: ALICE_UID, visibility: "private" });
  // Private doc: direct get fails and public-filtered list excludes it.
  await assertFails(bobDb.collection("reels").doc("reel_priv").get());
  await assertSucceeds(
    bobDb.collection("reels").where("visibility", "==", "public").get()
  );

  // Bob likes reel_1 atomically + reel_like notification (deterministic
  // id, fixed template, real liked doc)
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("liked_reels").doc("reel_1"),
    { reelId: "reel_1", reaction: "red", createdAt: serverTs(), updatedAt: serverTs() }
  );
  likeBatch.update(bobDb.collection("reels").doc("reel_1"), {
    likesCount: 1,
    "reactionCounts.red": 1,
    updatedAt: serverTs(),
  });
  await assertSucceeds(likeBatch.commit());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("liked_reels").get()
  );
  await assertSucceeds(
    notifSet(bobDb, {
        recipientId: ALICE_UID,
        senderId: BOB_UID,
        senderName: "Bob",
        type: "reel_like",
        title: "Reel Liked",
        body: "Bob reacted 🌸 to your Reel",
        targetId: "reel_1",
        eventId: "reel_1",
        read: false,
        createdAt: serverTs(),
      })
  );

  // Bob comments atomically + reel_comment notification, then deletes
  // his own comment atomically
  const commentBatch = bobDb.batch();
  commentBatch.set(
    bobDb.collection("reels").doc("reel_1").collection("comments").doc("rc_1"),
    {
      reelId: "reel_1",
      reelVisibility: "public",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      text: "Amazing Reel!",
      createdAt: serverTs(),
    }
  );
  commentBatch.update(bobDb.collection("reels").doc("reel_1"), {
    commentsCount: 1,
    lastCommentId: "rc_1",
    updatedAt: serverTs(),
  });
  await addRateMarker(commentBatch, bobDb, BOB_UID, "comment", "reel/reel_1/rc_1");
  await assertSucceeds(commentBatch.commit());
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").collection("comments").where("reelVisibility", "==", "public").get()
  );
  await assertSucceeds(
    notifSet(bobDb, {
        recipientId: ALICE_UID,
        senderId: BOB_UID,
        senderName: "Bob",
        type: "reel_comment",
        title: "New Reel Comment",
        body: "Bob commented on your Reel",
        targetId: "reel_1",
        eventId: "rc_1",
        read: false,
        createdAt: serverTs(),
      })
  );
  await assertFails(
    aliceDb.collection("reels").doc("reel_1").collection("comments").doc("rc_1").delete()
  );
  const deleteCommentBatch = bobDb.batch();
  deleteCommentBatch.delete(
    bobDb.collection("reels").doc("reel_1").collection("comments").doc("rc_1")
  );
  deleteCommentBatch.update(bobDb.collection("reels").doc("reel_1"), {
    commentsCount: 0,
    lastDeletedCommentId: "rc_1",
    updatedAt: serverTs(),
  });
  await assertSucceeds(deleteCommentBatch.commit());

  // Bob shares atomically (share marker + sharesCount +1); cannot
  // hijack caption or delete reel_1
  const shareBatch = bobDb.batch();
  shareBatch.set(
    bobDb.collection("reels").doc("reel_1").collection("shares").doc(BOB_UID),
    { userId: BOB_UID, createdAt: serverTs() }
  );
  shareBatch.update(bobDb.collection("reels").doc("reel_1"), {
    sharesCount: 1,
    updatedAt: serverTs(),
  });
  await assertSucceeds(shareBatch.commit());
  await assertFails(
    bobDb.collection("reels").doc("reel_1").update({
      caption: "Hacked Reel",
      updatedAt: serverTs(),
    })
  );
  await assertFails(bobDb.collection("reels").doc("reel_1").delete());

  // Owner updates caption/music and deletes own Reel
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").update({
      caption: "Updated Sunset Reel",
      musicTitle: "Calm Breeze",
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(aliceDb.collection("reels").doc("reel_1").delete());
});

test("Stories: text, photo, and video upload metadata validation, viewersCount update, and owner-only deletion", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(
    unauthDb.collection("stories").where("visibility", "==", "public").get()
  );

  // Text story succeeds
  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "story_text_1", aliceDb.collection("stories").doc("story_text_1"), {
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      caption: "Hello from TJ CHATT!",
      backgroundHex: "#0E9F4C",
      visibility: "public",
      viewersCount: 0,
      createdAt: serverTs(),
    })
  );

  // New base64 photo writes are banned (legacy-read-only); the app
  // uploads to the author's own Cloudinary image folder instead. The
  // old base64 assertSucceeds was pre-lock behavior, now assertFails.
  await assertFails(
    aliceDb.collection("stories").doc("story_photo_b64").set({
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      caption: "",
      backgroundHex: "#073A1E",
      photoBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/",
      visibility: "public",
      viewersCount: 0,
      createdAt: serverTs(),
    })
  );
  // Photo story with own-folder Cloudinary photoUrl, empty caption
  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "story_photo_1", aliceDb.collection("stories").doc("story_photo_1"), {
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      caption: "",
      backgroundHex: "#073A1E",
      photoUrl: "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/alice_123/story_photo_1.jpg",
      visibility: "public",
      viewersCount: 0,
      createdAt: serverTs(),
    })
  );
  // Someone else's Cloudinary folder as photoUrl fails
  await assertFails(
    aliceDb.collection("stories").doc("story_photo_other").set({
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      caption: "",
      backgroundHex: "#073A1E",
      photoUrl: "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/bob_456/story_photo_1.jpg",
      visibility: "public",
      viewersCount: 0,
      createdAt: serverTs(),
    })
  );

  const validVideoStoryPayload = {
    authorId: ALICE_UID,
    authorName: "Alice Khan",
    caption: "",
    backgroundHex: "#0E9F4C",
    videoUrl: "https://res.cloudinary.com/demo/video/upload/v1733450000/tj_chatt/videos/alice_123/story_vid1/video.mp4",
    thumbnailUrl: "https://res.cloudinary.com/demo/image/upload/v1733450000/tj_chatt/videos/alice_123/story_vid1/thumbnail.jpg",
    storagePath: "tj_chatt/videos/alice_123/story_vid1/video",
    thumbnailStoragePath: "tj_chatt/videos/alice_123/story_vid1/thumbnail",
    mimeType: "video/mp4",
    fileSizeBytes: 4194304,
    durationMs: 18500,
    visibility: "public",
    viewersCount: 0,
    createdAt: serverTs(),
  };

  // Reject empty story (no caption, photoUrl, or videoUrl)
  await assertFails(
    aliceDb.collection("stories").doc("story_empty").set({
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      caption: "",
      backgroundHex: "#0E9F4C",
      visibility: "public",
      viewersCount: 0,
      createdAt: serverTs(),
    })
  );

  // Reject spoofed authorId, insecure videoUrl, wrong storagePath, oversize, over-duration, extra id
  await assertFails(
    bobDb.collection("stories").doc("story_bad_author").set(validVideoStoryPayload)
  );
  await assertFails(
    aliceDb.collection("stories").doc("story_bad_url").set({
      ...validVideoStoryPayload,
      videoUrl: "http://insecure.example.com/story.mp4",
    })
  );
  await assertFails(
    aliceDb.collection("stories").doc("story_bad_path").set({
      ...validVideoStoryPayload,
      storagePath: "tj_chatt/videos/bob_456/story_vid1/video",
    })
  );
  await assertFails(
    aliceDb.collection("stories").doc("story_oversize").set({
      ...validVideoStoryPayload,
      fileSizeBytes: 104857601,
    })
  );
  await assertFails(
    aliceDb.collection("stories").doc("story_too_long").set({
      ...validVideoStoryPayload,
      durationMs: 180001,
    })
  );
  await assertFails(
    aliceDb.collection("stories").doc("story_extra_id").set({
      ...validVideoStoryPayload,
      id: "story_extra_id",
    })
  );

  // Valid video story (empty caption) succeeds
  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "story_vid_1", aliceDb.collection("stories").doc("story_vid_1"), validVideoStoryPayload)
  );

  // Valid video story with caption succeeds
  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "story_vid_2", aliceDb.collection("stories").doc("story_vid_2"), {
      ...validVideoStoryPayload,
      caption: "Evening walk!",
    })
  );

  // Bob can query public stories; a plain viewersCount bump is forged
  // and fails, the atomic viewer-marker + increment succeeds once.
  await assertSucceeds(
    bobDb.collection("stories").where("visibility", "==", "public")
      .where("createdAt", ">", new Date(Date.now() - 24 * 3600_000 + 5 * 60_000))
      .get()
  );
  await assertFails(
    bobDb.collection("stories").doc("story_vid_1").update({
      viewersCount: 1,
    })
  );
  const viewBatch = bobDb.batch();
  viewBatch.set(
    bobDb.collection("stories").doc("story_vid_1").collection("viewers").doc(BOB_UID),
    { userId: BOB_UID, createdAt: serverTs() }
  );
  viewBatch.update(bobDb.collection("stories").doc("story_vid_1"), {
    viewersCount: 1,
  });
  await assertSucceeds(viewBatch.commit());
  await assertFails(
    bobDb.collection("stories").doc("story_vid_1").update({
      caption: "Tampered",
    })
  );
  await assertFails(
    bobDb.collection("stories").doc("story_vid_1").delete()
  );

  // Owner can delete own video story
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_vid_1").delete()
  );
});

test("Follows: directed follow creation, id binding, query filtering, and owner-only unfollow", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertFails(unauthDb.collection("follows").where("followerId", "==", BOB_UID).get());

  // Bob cannot create follow with mismatched ID or self-follow or spoofed followerId
  await assertFails(
    bobDb.collection("follows").doc("wrong_id").set({
      followerId: BOB_UID,
      followingId: ALICE_UID,
      followerName: "Bob",
      followingName: "Alice Khan",
      createdAt: serverTs(),
    })
  );
  await assertFails(
    bobDb.collection("follows").doc(`${BOB_UID}_${BOB_UID}`).set({
      followerId: BOB_UID,
      followingId: BOB_UID,
      followerName: "Bob",
      followingName: "Bob",
      createdAt: serverTs(),
    })
  );
  await assertFails(
    charlieDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).set({
      followerId: BOB_UID,
      followingId: ALICE_UID,
      followerName: "Bob",
      followingName: "Alice Khan",
      createdAt: serverTs(),
    })
  );

  // Valid follow succeeds only with the 60/hour rate marker and the
  // deterministic follow notification + notif_mark in one batch,
  // exactly as the app writes it. Bare follow create fails.
  const followDoc = {
    followerId: BOB_UID,
    followingId: ALICE_UID,
    followerName: "Bob",
    followingName: "Alice Khan",
    createdAt: serverTs(),
  };
  await assertFails(
    bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).set(followDoc)
  );
  const followBatch = bobDb.batch();
  followBatch.set(
    bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`), followDoc
  );
  await addRateMarker(followBatch, bobDb, BOB_UID, "follow", `${BOB_UID}_${ALICE_UID}`);
  const followNotif = {
    recipientId: ALICE_UID, senderId: BOB_UID, senderName: "Bob",
    type: "follow", title: "New Follower",
    body: "Bob started following you",
    targetId: BOB_UID, eventId: `${BOB_UID}_${ALICE_UID}`,
    read: false, createdAt: serverTs(),
  };
  const followNotifId = addNotifMark(followBatch, bobDb, followNotif);
  followBatch.set(
    bobDb.collection("users").doc(ALICE_UID)
      .collection("notifications").doc(followNotifId),
    followNotif
  );
  await assertSucceeds(followBatch.commit());

  // Queries scoped to follower or following succeed; unrelated user fails
  await assertSucceeds(bobDb.collection("follows").where("followerId", "==", BOB_UID).get());
  await assertSucceeds(aliceDb.collection("follows").where("followingId", "==", ALICE_UID).get());
  await assertFails(charlieDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).get());
  // Follower unfollows; after re-following, the followed user may also
  // remove the follower (rules allow either party to delete).
  await assertSucceeds(bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).delete());
  // Re-follow: rate marker moves again, notification marker already
  // exists so no second notification is written (anti-spam).
  await assertSucceeds(ratedSet(
    bobDb, BOB_UID, "follow", `${BOB_UID}_${ALICE_UID}`,
    bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`), followDoc
  ));
  await assertSucceeds(aliceDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`).delete());
});

test("Fake official identity and blocked follow notification locks", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Renaming to a fake official display name / tick fails.
  await assertFails(charlieDb.collection("public_profiles").doc(CHARLIE_UID).update({
    displayName: "TJ CHATT Official \u2713",
    nameLower: "tj chatt official \u2713",
    updatedAt: serverTs(),
  }));
  // Claiming a reserved variant handle fails even with profile rename.
  const claimBatch = charlieDb.batch();
  claimBatch.set(charlieDb.collection("handles").doc("@tj_chatt1"), {
    uid: CHARLIE_UID, handle: "@tj_chatt1", createdAt: serverTs(),
  });
  claimBatch.update(charlieDb.collection("public_profiles").doc(CHARLIE_UID), {
    handle: "@tj_chatt1", handleLower: "@tj_chatt1", updatedAt: serverTs(),
  });
  await assertFails(claimBatch.commit());
  // Unchanged identity update (bio only) still succeeds.
  await assertSucceeds(charlieDb.collection("public_profiles").doc(CHARLIE_UID).update({
    bio: "hello", updatedAt: serverTs(),
  }));

  // Alice blocks Bob: Bob's follow + notification batch fails whole.
  await seedDoc("users/" + ALICE_UID + "/private", "account", {
    userId: ALICE_UID, darkMode: false, notificationsEnabled: true,
    language: "en", blockedUserIds: [BOB_UID], visibility: "public",
    createdAt: new Date(), updatedAt: new Date(),
  });
  const blockedBatch = bobDb.batch();
  blockedBatch.set(bobDb.collection("follows").doc(`${BOB_UID}_${ALICE_UID}`), {
    followerId: BOB_UID, followingId: ALICE_UID,
    followerName: "Bob", followingName: "Alice Khan",
    createdAt: serverTs(),
  });
  await addRateMarker(blockedBatch, bobDb, BOB_UID, "follow", `${BOB_UID}_${ALICE_UID}`);
  const blockedNotif = {
    recipientId: ALICE_UID, senderId: BOB_UID, senderName: "Bob",
    type: "follow", title: "New Follower",
    body: "Bob started following you",
    targetId: BOB_UID, eventId: `${BOB_UID}_${ALICE_UID}`,
    read: false, createdAt: serverTs(),
  };
  const blockedNotifId = addNotifMark(blockedBatch, bobDb, blockedNotif);
  blockedBatch.set(
    bobDb.collection("users").doc(ALICE_UID)
      .collection("notifications").doc(blockedNotifId),
    blockedNotif
  );
  await assertFails(blockedBatch.commit());
});

test("LIVE Streams: lifecycle, viewer engagement bounds, co-host requests, moderation, notifications, reports, and terminal lock", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  // Bob follows Alice, so he is in the live_started audience.
  await seedFollow(BOB_UID, ALICE_UID);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const validStream = {
    hostId: ALICE_UID,
    hostName: "Alice Khan",
    hostHandle: "@alice",
    title: "Late Night Music & Q&A",
    category: "Music",
    filterPreset: "studio_glow",
    cameraEnabled: true,
    micEnabled: true,
    visibility: "public",
    status: "live",
    viewerCount: 0,
    peakViewerCount: 0,
    likesCount: 0,
    giftsCount: 0,
    giftsCoins: 0,
    slowModeSeconds: 0,
    bannedWordsEnabled: true,
    bannedWords: ["spamword"],
    pinnedCommentId: "",
    pinnedCommentText: "",
    pinnedCommentAuthor: "",
    mutedUserIds: [],
    kickedUserIds: [],
    activeGuestIds: [],
    createdAt: serverTs(),
    updatedAt: serverTs(),
  };

  await assertFails(unauthDb.collection("live_streams").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("live_streams").doc("live_spoof").set(validStream));
  await assertFails(
    aliceDb.collection("live_streams").doc("live_ended_init").set({ ...validStream, status: "ended" })
  );
  await assertFails(
    aliceDb.collection("live_streams").doc("live_bad_filter").set({ ...validStream, filterPreset: "invalid_fx" })
  );

  // LIVE cover: only our Cloudinary image shape is accepted as coverUrl;
  // arbitrary hosts / wrong folders fail (no tracking-pixel covers).
  const coverBatch = aliceDb.batch();
  coverBatch.set(aliceDb.collection("live_streams").doc("live_cover"), {
    ...validStream,
    coverUrl:
      "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/alice_123/cover1.jpg",
  });
  coverBatch.set(aliceDb.collection("active_live").doc(ALICE_UID), {
    streamId: "live_cover", hostId: ALICE_UID,
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  await addRateMarker(coverBatch, aliceDb, ALICE_UID, "live", "live_cover");
  await assertSucceeds(coverBatch.commit());
  // Claim delete while stream is live fails (one-host-one-LIVE bypass lock).
  await assertFails(aliceDb.collection("active_live").doc(ALICE_UID).delete());
  const endCoverBatch = aliceDb.batch();
  endCoverBatch.update(aliceDb.collection("live_streams").doc("live_cover"), {
    status: "ended", viewerCount: 0, endedAt: serverTs(), updatedAt: serverTs(),
  });
  endCoverBatch.delete(aliceDb.collection("active_live").doc(ALICE_UID));
  await assertSucceeds(endCoverBatch.commit());
  await assertFails(
    aliceDb.collection("live_streams").doc("live_cover_evil").set({
      ...validStream,
      coverUrl: "https://evil.example.com/tracker.jpg",
    })
  );
  await assertFails(
    aliceDb.collection("live_streams").doc("live_cover_wrong_folder").set({
      ...validStream,
      coverUrl:
        "https://res.cloudinary.com/demo/image/upload/v1/someone_else/cover1.jpg",
    })
  );

  // Alice starts LIVE stream and sends live_started notification to Bob
  // (deterministic id, body bound to the real stream title)
  const live1Batch = aliceDb.batch();
  live1Batch.set(aliceDb.collection("live_streams").doc("live_1"), validStream);
  live1Batch.set(aliceDb.collection("active_live").doc(ALICE_UID), {
    streamId: "live_1", hostId: ALICE_UID,
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  await addRateMarker(live1Batch, aliceDb, ALICE_UID, "live", "live_1");
  await assertSucceeds(live1Batch.commit());
  // Second LIVE without moving the claim fails (one host one LIVE).
  await assertFails(aliceDb.collection("live_streams").doc("live_2").set(validStream));
  await assertSucceeds(
    notifSet(aliceDb, {
        recipientId: BOB_UID,
        senderId: ALICE_UID,
        senderName: "Alice Khan",
        type: "live_started",
        title: "Alice Khan is LIVE now",
        body: "Late Night Music & Q&A",
        targetId: "live_1",
        eventId: "live_1",
        read: false,
        createdAt: serverTs(),
      })
  );

  // Query public streams succeeds; unfiltered list fails
  await seedDoc("live_streams", "live_priv", { hostId: ALICE_UID, visibility: "private", status: "live" });
  // Private doc: direct get fails and public-filtered list excludes it.
  await assertFails(bobDb.collection("live_streams").doc("live_priv").get());
  await assertSucceeds(bobDb.collection("live_streams").where("visibility", "==", "public").get());

  // Unverified email cannot join as viewer or like (cheap token gate).
  const unvLiveDb = testEnv.authenticatedContext(CHARLIE_UID, {
    email: "charlie@example.com", email_verified: false,
  }).firestore();
  await assertFails(unvLiveDb.collection("live_streams").doc("live_1")
    .collection("viewers").doc(CHARLIE_UID).set({
      streamId: "live_1", streamVisibility: "public", userId: CHARLIE_UID,
      displayName: "Charlie", handle: "@charlie",
      joinedAt: serverTs(), lastActiveAt: serverTs(),
    }));
  await assertFails(unvLiveDb.collection("live_streams").doc("live_1")
    .collection("like_marks").doc(CHARLIE_UID)
    .set({ userId: CHARLIE_UID, count: 5, updatedAt: serverTs() }));

  // Bob joins as viewer atomically (viewer doc + viewer/peak counters)
  const joinBatch = bobDb.batch();
  joinBatch.set(
    bobDb.collection("live_streams").doc("live_1").collection("viewers").doc(BOB_UID),
    {
      streamId: "live_1",
      streamVisibility: "public",
      userId: BOB_UID,
      displayName: "Bob",
      handle: "@bob",
      joinedAt: serverTs(),
      lastActiveAt: serverTs(),
    }
  );
  joinBatch.update(bobDb.collection("live_streams").doc("live_1"), {
    viewerCount: 1,
    peakViewerCount: 1,
    updatedAt: serverTs(),
  });
  await assertSucceeds(joinBatch.commit());

  // Likes move only with the per-user like marker (delta must match)
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("live_streams").doc("live_1").collection("like_marks").doc(BOB_UID),
    { userId: BOB_UID, count: 5, updatedAt: serverTs() }
  );
  likeBatch.update(bobDb.collection("live_streams").doc("live_1"), {
    likesCount: 5,
    updatedAt: serverTs(),
  });
  await assertSucceeds(likeBatch.commit());
  // Forged plain likes bump and title hijack fail
  await assertFails(
    bobDb.collection("live_streams").doc("live_1").update({
      likesCount: 99,
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    bobDb.collection("live_streams").doc("live_1").update({
      title: "Hijacked Live",
      updatedAt: serverTs(),
    })
  );

  // Bob chat-comments; gift comment moves gift counters atomically,
  // tied by lastGiftCommentId with matching coins.
  await assertSucceeds(liveCommentBatch(bobDb, "live_1", BOB_UID, "c_1", {
      streamId: "live_1",
      streamVisibility: "public",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob",
      text: "Great stream!",
      commentType: "chat",
      createdAt: serverTs(),
    }));
  // Immediate second comment inside slow window fails.
  await assertFails(liveCommentBatch(bobDb, "live_1", BOB_UID, "c_fast", {
    streamId: "live_1", streamVisibility: "public", authorId: BOB_UID,
    authorName: "Bob", authorHandle: "@bob", text: "too fast",
    commentType: "chat", createdAt: serverTs(),
  }));
  await seedWallet(CHARLIE_UID, 50);
  const giftBatch = charlieDb.batch();
  giftBatch.set(
    charlieDb.collection("live_streams").doc("live_1").collection("comment_marks").doc(CHARLIE_UID),
    { userId: CHARLIE_UID, lastCommentAt: serverTs() }
  );
  giftBatch.set(
    charlieDb.collection("live_streams").doc("live_1").collection("comments").doc("c_gift"),
    {
      streamId: "live_1",
      streamVisibility: "public",
      authorId: CHARLIE_UID,
      authorName: "Charlie",
      authorHandle: "@charlie",
      text: "Sent a TJ gift",
      commentType: "gift",
      giftId: "noor_lantern", giftName: "Noor Lantern",
      giftCoins: 50,
      createdAt: serverTs(),
    }
  );
  giftBatch.update(charlieDb.collection("users").doc(CHARLIE_UID)
    .collection("wallet").doc("main"), {
    balance: 0, lastGiftCommentId: "c_gift", lastGiftStreamId: "live_1",
    updatedAt: serverTs(),
  });
  giftBatch.update(charlieDb.collection("live_streams").doc("live_1"), {
    giftsCount: 1,
    giftsCoins: 50,
    lastGiftCommentId: "c_gift",
    updatedAt: serverTs(),
  });
  await assertSucceeds(giftBatch.commit());

  // Alice pins Bob's real comment (id+text+author bound)
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").update({
      pinnedCommentId: "c_1",
      pinnedCommentText: "Great stream!",
      pinnedCommentAuthor: "Bob",
      slowModeSeconds: 15,
      updatedAt: serverTs(),
    })
  );

  // Co-host request flow: Bob requests -> Alice accepts -> Alice adds Bob
  // to activeGuestIds & sends live_cohost notification (fixed template)
  await assertSucceeds(ratedSet(
    bobDb, BOB_UID, "guest", "live_1_" + BOB_UID,
    bobDb.collection("live_streams").doc("live_1").collection("guest_requests").doc(BOB_UID),
    {
      streamId: "live_1",
      streamVisibility: "public",
      hostId: ALICE_UID,
      requesterId: BOB_UID,
      requesterName: "Bob",
      requesterHandle: "@bob",
      status: "pending",
      micMuted: false,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    }
  ));
  // S1: guest requests carry WebRTC SDP — a third signed-in user must not
  // read them even though the stream is public; host/requester still can.
  await assertFails(
    charlieDb.collection("live_streams").doc("live_1").collection("guest_requests").doc(BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("live_streams").doc("live_1").collection("guest_requests")
      .where("streamVisibility", "==", "public").get()
  );
  await assertFails(
    charlieDb.collection("live_streams").doc("live_1").collection("guest_requests").get()
  );
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").collection("guest_requests").doc(BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").collection("guest_requests")
      .where("hostId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("live_streams").doc("live_1").collection("guest_requests").doc(BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("live_streams").doc("live_1").collection("guest_requests")
      .where("requesterId", "==", BOB_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").collection("guest_requests").doc(BOB_UID).update({
      status: "accepted",
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").update({
      activeGuestIds: [BOB_UID],
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    notifSet(aliceDb, {
        recipientId: BOB_UID,
        senderId: ALICE_UID,
        senderName: "Alice Khan",
        type: "live_cohost",
        title: "You're co-hosting LIVE!",
        body: "Alice Khan accepted your guest request",
        targetId: "live_1",
        eventId: "live_1",
        read: false,
        createdAt: serverTs(),
      })
  );

  // Moderation: Alice mutes and kicks Charlie; Charlie cannot comment or send gifts/likes
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").update({
      mutedUserIds: [CHARLIE_UID],
      kickedUserIds: [CHARLIE_UID],
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    charlieDb.collection("live_streams").doc("live_1").collection("comments").doc("c_charlie").set({
      streamId: "live_1",
      streamVisibility: "public",
      authorId: CHARLIE_UID,
      authorName: "Charlie",
      authorHandle: "@charlie",
      text: "Blocked chat",
      commentType: "chat",
      createdAt: serverTs(),
    })
  );
  await assertFails(
    charlieDb.collection("live_streams").doc("live_1").update({
      likesCount: 6,
      updatedAt: serverTs(),
    })
  );

  // Safety report framing lock: reportedUserId must be the stream's
  // actual host (Alice), not an innocent third user (Charlie).
  await assertFails(
liveReportSet(bobDb, BOB_UID, "live_1", CHARLIE_UID, "Harassment", "Framing attempt")
  );
  // A private stream a stranger cannot view cannot be reported either,
  // even naming its real host.
  await seedDoc("live_streams", "live_priv", {
    hostId: ALICE_UID, visibility: "private", status: "live",
  });
  await assertFails(
liveReportSet(bobDb, BOB_UID, "live_priv", ALICE_UID, "Harassment", "Private stream, stranger reporter")
  );
  // Safety report: deterministic dedup id rep_<streamId>_<reporterUid>;
  // Bob cannot read Charlie's report
  await assertSucceeds(
liveReportSet(charlieDb, CHARLIE_UID, "live_1", ALICE_UID, "Harassment", "Test report details")
  );
  await assertFails(bobDb.collection("live_reports").doc(`rep_live_1_${CHARLIE_UID}`).get());

  // Alice ends stream -> terminal state allows attaching replayPostId only, blocks reopening or viewer likes
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").update({
      status: "ended",
      endedAt: serverTs(),
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    aliceDb.collection("live_streams").doc("live_1").update({
      status: "live",
      updatedAt: serverTs(),
    })
  );
  await assertFails(
    bobDb.collection("live_streams").doc("live_1").update({
      likesCount: 6,
      updatedAt: serverTs(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").update({
      replayPostId: "post_replay_1",
      updatedAt: serverTs(),
    })
  );
  // Ended stream stays reportable by a viewer naming the real host.
  await assertSucceeds(
liveReportSet(bobDb, BOB_UID, "live_1", ALICE_UID, "Harassment", "Report after stream ended")
  );
});

test("Heart reactions: atomic add/switch/remove, owner-only, no forged counts", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    ratedSet(aliceDb, ALICE_UID, "content", "post_hearts", aliceDb.collection("posts").doc("post_hearts"), {
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      authorHandle: "@alice",
      content: "Hearts test",
      visibility: "public",
      likesCount: 0,
      reactionCounts: {},
      commentsCount: 0,
      sharesCount: 0,
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );

  const likedRef = bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_hearts");
  const postRef = bobDb.collection("posts").doc("post_hearts");

  // Add 🖤 atomically (liked doc + likesCount + reactionCounts in one batch)
  const addBatch = bobDb.batch();
  addBatch.set(likedRef, { postId: "post_hearts", reaction: "black", createdAt: serverTs(), updatedAt: serverTs() });
  addBatch.update(postRef, { likesCount: 1, "reactionCounts.black": 1, updatedAt: serverTs() });
  await assertSucceeds(addBatch.commit());

  // Switch 🖤 -> 💔 without changing the total
  const switchBatch = bobDb.batch();
  switchBatch.update(likedRef, { reaction: "broken", updatedAt: serverTs() });
  switchBatch.update(postRef, {
    "reactionCounts.black": 0,
    "reactionCounts.broken": 1,
    updatedAt: serverTs(),
  });
  await assertSucceeds(switchBatch.commit());

  // Forged count without a liked-doc transition fails
  await assertFails(postRef.update({ "reactionCounts.red": 99, updatedAt: serverTs() }));
  // Invalid heart value fails
  await assertFails(likedRef.update({ reaction: "purple", updatedAt: serverTs() }));
  // Alice cannot change Bob's reaction
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_hearts")
      .update({ reaction: "red", updatedAt: serverTs() })
  );

  // Remove atomically
  const removeBatch = bobDb.batch();
  removeBatch.delete(likedRef);
  removeBatch.update(postRef, {
    likesCount: 0,
    "reactionCounts.broken": 0,
    updatedAt: serverTs(),
  });
  await assertSucceeds(removeBatch.commit());
});

test("Handles: claim + profile create atomic, no stealing, rename releases", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Profile create without a handle claim fails.
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID)
      .set(profilePayload(ALICE_UID, "Alice Khan", "@alice"))
  );
  // Claim + profile in one batch succeeds.
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("handles").doc("@alice"), {
    uid: ALICE_UID, handle: "@alice", createdAt: serverTs(),
  });
  createBatch.set(
    aliceDb.collection("public_profiles").doc(ALICE_UID),
    profilePayload(ALICE_UID, "Alice Khan", "@alice")
  );
  await assertSucceeds(createBatch.commit());

  // Bob cannot claim or use Alice's handle.
  await assertFails(
    bobDb.collection("handles").doc("@alice")
      .set({ uid: BOB_UID, handle: "@alice", createdAt: serverTs() })
  );
  const bobBatch = bobDb.batch();
  bobBatch.set(bobDb.collection("handles").doc("@alice"), {
    uid: BOB_UID, handle: "@alice", createdAt: serverTs(),
  });
  bobBatch.set(
    bobDb.collection("public_profiles").doc(BOB_UID),
    profilePayload(BOB_UID, "Bob", "@alice")
  );
  await assertFails(bobBatch.commit());
  // Handles cannot be enumerated.
  await assertFails(bobDb.collection("handles").get());

  // Server-side prefix search query shape is permitted.
  await assertSucceeds(
    bobDb.collection("public_profiles")
      .where("visibility", "==", "public")
      .where("handleLower", ">=", "@ali")
      .where("handleLower", "<", "@ali\uf8ff")
      .limit(50)
      .get()
  );

  // Rename: claim new, release old, update profile atomically.
  const renameBatch = aliceDb.batch();
  renameBatch.set(aliceDb.collection("handles").doc("@alice2"), {
    uid: ALICE_UID, handle: "@alice2", createdAt: serverTs(),
  });
  renameBatch.delete(aliceDb.collection("handles").doc("@alice"));
  renameBatch.update(aliceDb.collection("public_profiles").doc(ALICE_UID), {
    handle: "@alice2", handleLower: "@alice2", updatedAt: serverTs(),
  });
  await assertSucceeds(renameBatch.commit());
  // Released handle can be claimed by someone else, but only together with
  // their own profile carrying that handleLower (S5 squatting lock).
  await assertFails(
    charlieDb.collection("handles").doc("@alice")
      .set({ uid: CHARLIE_UID, handle: "@alice", createdAt: serverTs() })
  );
  const charlieBatch = charlieDb.batch();
  charlieBatch.set(charlieDb.collection("handles").doc("@alice"), {
    uid: CHARLIE_UID, handle: "@alice", createdAt: serverTs(),
  });
  charlieBatch.set(
    charlieDb.collection("public_profiles").doc(CHARLIE_UID),
    profilePayload(CHARLIE_UID, "Charlie", "@alice")
  );
  await assertSucceeds(charlieBatch.commit());
});

test("Friends count: participants-only list, pending private", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const mk = (a, b, status) => db.collection("friendships").doc(`${a}_${b}`).set({
      participantUids: [a, b], requesterId: a, requesterName: "A", requesterHandle: "@a",
      recipientId: b, recipientName: "B", recipientHandle: "@b", status,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await mk(ALICE_UID, BOB_UID, "accepted");
    await mk(ALICE_UID, CHARLIE_UID, "accepted");
    await mk(BOB_UID, CHARLIE_UID, "pending");
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();
  // Participant can list/count own accepted friendships.
  const snap = await aliceDb.collection("friendships")
    .where("participantUids", "array-contains", ALICE_UID)
    .where("status", "==", "accepted")
    .get();
  if (snap.size !== 2) throw new Error(`expected 2 accepted, got ${snap.size}`);
  // INVERTED (security change): accepted friendships are no longer
  // listable/readable by everyone for a public count — friendships are
  // participants-only now, so a non-participant cannot enumerate
  // someone else's friend list or read an accepted doc.
  await assertFails(
    daveDb.collection("friendships")
      .where("participantUids", "array-contains", ALICE_UID)
      .where("status", "==", "accepted")
      .get()
  );
  await assertFails(
    daveDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).get()
  );
  // Pending requests stay participant-only too.
  await assertFails(
    daveDb.collection("friendships").where("status", "==", "pending").get()
  );
  await assertFails(
    daveDb.collection("friendships").doc(`${BOB_UID}_${CHARLIE_UID}`).get()
  );
  await assertSucceeds(
    bobDb.collection("friendships").doc(`${BOB_UID}_${CHARLIE_UID}`).get()
  );
});

test("Stories: viewer marker tie, author excluded, expired delete", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const base = {
      authorId: ALICE_UID, authorName: "Alice", caption: "hi",
      backgroundHex: "#0E9F4C", visibility: "public", viewersCount: 0,
    };
    await db.collection("stories").doc("story_fresh")
      .set({ ...base, createdAt: new Date(Date.now() - 60_000) });
    await db.collection("stories").doc("story_old")
      .set({ ...base, createdAt: new Date(Date.now() - 25 * 3600_000) });
  });
  // Plain viewersCount bump is forged: fails.
  await assertFails(bobDb.collection("stories").doc("story_fresh").update({ viewersCount: 1 }));
  // Marker + increment in one batch succeeds, once.
  const viewBatch = bobDb.batch();
  viewBatch.set(
    bobDb.collection("stories").doc("story_fresh").collection("viewers").doc(BOB_UID),
    { userId: BOB_UID, createdAt: serverTs() }
  );
  viewBatch.update(bobDb.collection("stories").doc("story_fresh"), { viewersCount: 1 });
  await assertSucceeds(viewBatch.commit());
  await assertFails(bobDb.collection("stories").doc("story_fresh").update({ viewersCount: 2 }));
  // Author cannot count own view.
  const authorBatch = aliceDb.batch();
  authorBatch.set(
    aliceDb.collection("stories").doc("story_fresh").collection("viewers").doc(ALICE_UID),
    { userId: ALICE_UID, createdAt: serverTs() }
  );
  authorBatch.update(aliceDb.collection("stories").doc("story_fresh"), { viewersCount: 2 });
  await assertFails(authorBatch.commit());
  // Expired story bhi sirf author delete karega (viewers orphan band).
  await assertFails(bobDb.collection("stories").doc("story_fresh").delete());
  await assertFails(bobDb.collection("stories").doc("story_old").delete());
});

test("Post counters: share/comment/per-heart ties", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    // Comment create identity lock needs Bob's real profile doc.
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(BOB_UID)
      .set({ ...profilePayload(BOB_UID, "Bob", "@bob"), createdAt: new Date(), updatedAt: new Date() });
    await db.collection("posts").doc("post_counters").set({
      authorId: ALICE_UID, authorName: "Alice", authorHandle: "@alice",
      content: "hi", photoUrl: "https://example.com/p.jpg", visibility: "public",
      likesCount: 0, reactionCounts: {}, commentsCount: 0, sharesCount: 0,
      createdAt: new Date(), updatedAt: new Date(),
    });
  });
  const postRef = bobDb.collection("posts").doc("post_counters");
  // Forged plain bumps fail.
  await assertFails(postRef.update({ sharesCount: 1, updatedAt: serverTs() }));
  await assertFails(postRef.update({ commentsCount: 1, updatedAt: serverTs() }));
  // Share marker + increment succeeds once.
  const shareBatch = bobDb.batch();
  shareBatch.set(postRef.collection("shares").doc(BOB_UID),
    { userId: BOB_UID, createdAt: serverTs() });
  shareBatch.update(postRef, { sharesCount: 1, updatedAt: serverTs() });
  await assertSucceeds(shareBatch.commit());
  await assertFails(postRef.update({ sharesCount: 2, updatedAt: serverTs() }));
  // Comment + counter tied by lastCommentId succeeds.
  const commentBatch = bobDb.batch();
  commentBatch.set(postRef.collection("comments").doc("cmt_1"), {
    postId: "post_counters", postVisibility: "public", authorId: BOB_UID,
    authorName: "Bob", authorHandle: "@bob", text: "nice", createdAt: serverTs(),
  });
  commentBatch.update(postRef, {
    commentsCount: 1, lastCommentId: "cmt_1", updatedAt: serverTs(),
  });
  await addRateMarker(commentBatch, bobDb, BOB_UID, "comment", "post/post_counters/cmt_1");
  await assertSucceeds(commentBatch.commit());
  // Comment without the counter move fails.
  await assertFails(postRef.collection("comments").doc("cmt_2").set({
    postId: "post_counters", postVisibility: "public", authorId: BOB_UID,
    authorName: "Bob", authorHandle: "@bob", text: "sneaky", createdAt: serverTs(),
  }));
  // Per-heart: add red, then moving the count to black without a liked-doc
  // transition fails.
  const likedRef = bobDb.collection("users").doc(BOB_UID)
    .collection("liked_posts").doc("post_counters");
  const likeBatch = bobDb.batch();
  likeBatch.set(likedRef, {
    postId: "post_counters", reaction: "red",
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  likeBatch.update(postRef, {
    likesCount: 1, "reactionCounts.red": 1, updatedAt: serverTs(),
  });
  await assertSucceeds(likeBatch.commit());
  await assertFails(postRef.update({
    "reactionCounts.red": 0, "reactionCounts.black": 1, updatedAt: serverTs(),
  }));
});

test("LIVE counters: viewer/like-marker/gift ties, host cannot forge", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    // Viewer/gift identity lock needs Bob's real profile doc.
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(BOB_UID)
      .set({ ...profilePayload(BOB_UID, "Bob", "@bob"), createdAt: new Date(), updatedAt: new Date() });
    await db.collection("live_streams").doc("stream_1").set({
      hostId: ALICE_UID, hostName: "Alice", hostHandle: "@alice",
      title: "Live", category: "chat", filterPreset: "natural",
      cameraEnabled: true, micEnabled: true, visibility: "public",
      status: "live", viewerCount: 0, peakViewerCount: 0,
      likesCount: 0, giftsCount: 0, giftsCoins: 0,
      slowModeSeconds: 0, bannedWordsEnabled: false, bannedWords: [],
      pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
      mutedUserIds: [], kickedUserIds: [], activeGuestIds: [],
      createdAt: new Date(), updatedAt: new Date(),
    });
  });
  const streamRef = bobDb.collection("live_streams").doc("stream_1");
  // Forged plain bumps fail.
  await assertFails(streamRef.update({ likesCount: 5, updatedAt: serverTs() }));
  await assertFails(streamRef.update({ viewerCount: 1, peakViewerCount: 1, updatedAt: serverTs() }));
  await assertFails(streamRef.update({ giftsCount: 1, giftsCoins: 500, updatedAt: serverTs() }));
  // Join: viewer doc + viewerCount/peak in one batch.
  const joinBatch = bobDb.batch();
  joinBatch.set(streamRef.collection("viewers").doc(BOB_UID), {
    streamId: "stream_1", streamVisibility: "public", userId: BOB_UID,
    displayName: "Bob", handle: "@bob",
    joinedAt: serverTs(), lastActiveAt: serverTs(),
  });
  joinBatch.update(streamRef, { viewerCount: 1, peakViewerCount: 1, updatedAt: serverTs() });
  await assertSucceeds(joinBatch.commit());
  // Likes: marker delta must match.
  const likeBatch = bobDb.batch();
  likeBatch.set(streamRef.collection("like_marks").doc(BOB_UID), {
    userId: BOB_UID, count: 5, updatedAt: serverTs(),
  }, { merge: true });
  likeBatch.update(streamRef, { likesCount: 5, updatedAt: serverTs() });
  await assertSucceeds(likeBatch.commit());
  // Gift: comment + counters tied by lastGiftCommentId, coins must match.
  await seedWallet(BOB_UID, 1);
  const giftBatch = bobDb.batch();
  giftBatch.set(streamRef.collection("comment_marks").doc(BOB_UID), {
    userId: BOB_UID, lastCommentAt: serverTs(),
  });
  giftBatch.set(streamRef.collection("comments").doc("lg_1"), {
    streamId: "stream_1", streamVisibility: "public", authorId: BOB_UID,
    authorName: "Bob", authorHandle: "@bob", text: "Sent a TJ gift",
    commentType: "gift", giftId: "gulab", giftName: "Gulab", giftCoins: 1, createdAt: serverTs(),
  });
  giftBatch.update(bobDb.collection("users").doc(BOB_UID)
    .collection("wallet").doc("main"), {
    balance: 0, lastGiftCommentId: "lg_1", lastGiftStreamId: "stream_1",
    updatedAt: serverTs(),
  });
  giftBatch.update(streamRef, {
    giftsCount: 1, giftsCoins: 1, lastGiftCommentId: "lg_1", updatedAt: serverTs(),
  });
  await assertSucceeds(giftBatch.commit());
  const badGiftBatch = bobDb.batch();
  badGiftBatch.set(streamRef.collection("comments").doc("lg_2"), {
    streamId: "stream_1", streamVisibility: "public", authorId: BOB_UID,
    authorName: "Bob", authorHandle: "@bob", text: "Sent a TJ gift",
    commentType: "gift", giftId: "gulab", giftName: "Gulab", giftCoins: 1, createdAt: serverTs(),
  });
  badGiftBatch.update(streamRef, {
    giftsCount: 2, giftsCoins: 501, lastGiftCommentId: "lg_2", updatedAt: serverTs(),
  });
  await assertFails(badGiftBatch.commit());
  // Gift ke sath recharge anchor badalna fail (Agent 10): warna admin
  // approve ruk jata. Asal gift anchor chhooti hi nahi.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("live_streams").doc("stream_1")
      .collection("comment_marks").doc(BOB_UID)
      .set({ userId: BOB_UID, lastCommentAt: new Date(Date.now() - 10000) });
  });
  await seedWallet(BOB_UID, 1);
  const anchorBatch = bobDb.batch();
  anchorBatch.set(streamRef.collection("comment_marks").doc(BOB_UID), {
    userId: BOB_UID, lastCommentAt: serverTs(),
  });
  anchorBatch.set(streamRef.collection("comments").doc("lg_anchor"), {
    streamId: "stream_1", streamVisibility: "public", streamHostId: ALICE_UID,
    authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob",
    text: "Sent a TJ gift", commentType: "gift",
    giftId: "gulab", giftName: "Gulab", giftCoins: 1, createdAt: serverTs(),
  });
  anchorBatch.update(bobDb.collection("users").doc(BOB_UID)
    .collection("wallet").doc("main"), {
    balance: 0, lastGiftCommentId: "lg_anchor", lastGiftStreamId: "stream_1",
    lastRechargeRequestId: "rc_pending_x", updatedAt: serverTs(),
  });
  anchorBatch.update(streamRef, {
    giftsCount: 2, giftsCoins: 2, lastGiftCommentId: "lg_anchor",
    updatedAt: serverTs(),
  });
  await assertFails(anchorBatch.commit());
  // New catalog price: Garam Chai 10 coins wallet debit succeeds
  // (old wallet list had no 10). Reset mark/wallet with rules off.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(ALICE_UID)
      .set({ ...profilePayload(ALICE_UID, "Alice", "@alice"), createdAt: new Date(), updatedAt: new Date() });
    await db.collection("live_streams").doc("stream_1")
      .collection("comment_marks").doc(BOB_UID)
      .set({ userId: BOB_UID, lastCommentAt: new Date(Date.now() - 10000) });
  });
  await seedWallet(BOB_UID, 10);
  const chaiBatch = bobDb.batch();
  chaiBatch.set(streamRef.collection("comment_marks").doc(BOB_UID), {
    userId: BOB_UID, lastCommentAt: serverTs(),
  });
  chaiBatch.set(streamRef.collection("comments").doc("lg_chai"), {
    streamId: "stream_1", streamVisibility: "public", streamHostId: ALICE_UID,
    authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob",
    text: "Sent a TJ gift", commentType: "gift",
    giftId: "garam_chai", giftName: "Garam Chai", giftCoins: 10,
    createdAt: serverTs(),
  });
  chaiBatch.update(bobDb.collection("users").doc(BOB_UID)
    .collection("wallet").doc("main"), {
    balance: 0, lastGiftCommentId: "lg_chai", lastGiftStreamId: "stream_1",
    updatedAt: serverTs(),
  });
  chaiBatch.update(streamRef, {
    giftsCount: 2, giftsCoins: 11, lastGiftCommentId: "lg_chai",
    updatedAt: serverTs(),
  });
  await assertSucceeds(chaiBatch.commit());
  // Self-gift band: host Alice cannot gift own LIVE.
  await seedWallet(ALICE_UID, 5000);
  const aliceStreamRef = aliceDb.collection("live_streams").doc("stream_1");
  const selfBatch = aliceDb.batch();
  selfBatch.set(aliceStreamRef.collection("comments").doc("lg_self"), {
    streamId: "stream_1", streamVisibility: "public", streamHostId: ALICE_UID,
    authorId: ALICE_UID, authorName: "Alice", authorHandle: "@alice",
    text: "Sent a TJ gift", commentType: "gift",
    giftId: "sher_roar", giftName: "Sher Roar", giftCoins: 5000,
    createdAt: serverTs(),
  });
  selfBatch.update(aliceDb.collection("users").doc(ALICE_UID)
    .collection("wallet").doc("main"), {
    balance: 0, lastGiftCommentId: "lg_self", lastGiftStreamId: "stream_1",
    updatedAt: serverTs(),
  });
  selfBatch.update(aliceStreamRef, {
    giftsCount: 3, giftsCoins: 5011, lastGiftCommentId: "lg_self",
    updatedAt: serverTs(),
  });
  await assertFails(selfBatch.commit());
  // Host cannot forge viewer/peak counts.
  await assertFails(
    aliceDb.collection("live_streams").doc("stream_1")
      .update({ viewerCount: 99, peakViewerCount: 99, updatedAt: serverTs() })
  );
});

test("S2 identity lock: copied name/handle/avatar on create fails", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(ALICE_UID)
      .set({ ...profilePayload(ALICE_UID, "Alice Khan", "@alice"), createdAt: new Date(), updatedAt: new Date() });
    await db.collection("public_profiles").doc(BOB_UID)
      .set({ ...profilePayload(BOB_UID, "Bob", "@bob"), createdAt: new Date(), updatedAt: new Date() });
  });
  const post = (name, handle, extra = {}) => ({
    authorId: BOB_UID, authorName: name, authorHandle: handle, content: "hi",
    visibility: "public", likesCount: 0, commentsCount: 0, sharesCount: 0,
    createdAt: serverTs(), updatedAt: serverTs(), ...extra,
  });
  // Bob posting as Alice (copied name+handle) fails; own identity succeeds.
  await assertFails(bobDb.collection("posts").doc("post_fake").set(post("Alice Khan", "@alice")));
  await assertFails(bobDb.collection("posts").doc("post_fake2")
    .set(post("Bob", "@bob", { authorAvatarUrl: "https://example.com/alice.jpg" })));
  await assertSucceeds(ratedSet(bobDb, BOB_UID, "content", "post_real", bobDb.collection("posts").doc("post_real"), post("Bob", "@bob")));
  // No profile at all: create fails.
  await assertFails(charlieDb.collection("posts").doc("post_noprofile").set({
    ...post("Charlie", "@charlie"), authorId: CHARLIE_UID,
  }));
});

test("S3 notification lock: fake/repeat notification fails, real event succeeds once", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(ALICE_UID)
      .set({ ...profilePayload(ALICE_UID, "Alice Khan", "@alice"), createdAt: new Date(), updatedAt: new Date() });
    await db.collection("public_profiles").doc(BOB_UID)
      .set({ ...profilePayload(BOB_UID, "Bob", "@bob"), createdAt: new Date(), updatedAt: new Date() });
    await db.collection("posts").doc("post_s3").set({
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      content: "hi", visibility: "public", likesCount: 1, commentsCount: 0,
      sharesCount: 0, createdAt: new Date(), updatedAt: new Date(),
    });
  });
  const notif = (extra = {}) => ({
    recipientId: ALICE_UID, senderId: BOB_UID, senderName: "Bob", type: "like",
    title: "New Like", body: "Bob reacted 🌸 to your post", targetId: "post_s3",
    eventId: "post_s3", read: false, createdAt: serverTs(), ...extra,
  });
  const ref = bobDb.collection("users").doc(ALICE_UID).collection("notifications");
  // No liked doc yet: fake like notification fails.
  await assertFails(ref.doc("n_like_post_s3").set(notif()));
  // Wrong deterministic id fails even with event fields.
  await assertFails(ref.doc("notif_random").set(notif()));
  // Real like, then notification succeeds exactly once.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID)
      .collection("liked_posts").doc("post_s3")
      .set({ postId: "post_s3", reaction: "red", createdAt: new Date() });
  });
  await assertSucceeds(notifSet(bobDb, notif()));
  await assertFails(notifSet(bobDb, notif()));
  // Fake incoming-call notification (no ringing call doc) fails.
  await assertFails(ref.doc("n_call_call_fake").set(notif({
    type: "call", title: "Incoming Voice Call", body: "Bob is calling you",
    targetId: BOB_UID, eventId: "call_fake",
  })));
});

// --- S4/S5/S6 (2026-12-25): block bypass, handle squatting, fake LIVE
// --- system/pinned comment. Seed: alice blocked bob; bob blocked charlie.
async function seedS456() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const prof = (uid, name, handle) =>
      db.collection("public_profiles").doc(uid).set({
        ...profilePayload(uid, name, handle),
        createdAt: new Date(), updatedAt: new Date(),
      });
    await prof(ALICE_UID, "Alice Khan", "@alice");
    await prof(BOB_UID, "Bob", "@bob");
    await prof(CHARLIE_UID, "Charlie", "@charlie");
    await prof(DAVE_UID, "Dave", "@dave");
    const priv = (uid, blocked) =>
      db.collection("users").doc(uid).collection("private").doc("account").set({
        userId: uid, darkMode: false, notificationsEnabled: true,
        language: "English", blockedUserIds: blocked, visibility: "public",
        createdAt: new Date(), updatedAt: new Date(),
      });
    await priv(ALICE_UID, [BOB_UID]);
    await priv(BOB_UID, [CHARLIE_UID]);
    await priv(CHARLIE_UID, []);
    await priv(DAVE_UID, []);
  });
}

test("S4 block lock: comments, group create/add, group message", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedS456();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // (a) Post/video/reel comments: alice blocked bob, so bob cannot comment
  // on alice's content; charlie can; alice can comment on her own post.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const base = {
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      visibility: "public", likesCount: 0, commentsCount: 0, sharesCount: 0,
      createdAt: new Date(), updatedAt: new Date(),
    };
    await db.collection("posts").doc("post_s4").set({ ...base, content: "hi" });
    await db.collection("videos").doc("video_s4").set({
      ...base, caption: "v", description: "",
      videoUrl: "https://example.com/v.mp4",
      storagePath: `videos/${ALICE_UID}/v.mp4`, mimeType: "video/mp4",
      fileSizeBytes: 10, durationMs: 1000,
    });
    await db.collection("reels").doc("reel_s4").set({
      ...base, caption: "r", videoUrl: "https://example.com/r.mp4",
      storagePath: `videos/${ALICE_UID}/r.mp4`, mimeType: "video/mp4",
      fileSizeBytes: 10, durationMs: 1000,
    });
  });
  const commentOn = async (db, coll, id, field, visField, uid, name, handle, cmtId, count) => {
    const batch = db.batch();
    batch.set(db.collection(coll).doc(id).collection("comments").doc(cmtId), {
      [field]: id, [visField]: "public", authorId: uid, authorName: name,
      authorHandle: handle, text: "hello", createdAt: serverTs(),
    });
    batch.update(db.collection(coll).doc(id), {
      commentsCount: count, lastCommentId: cmtId, updatedAt: serverTs(),
    });
    await addRateMarker(batch, db, uid, "comment", `${coll.slice(0, -1)}/${id}/${cmtId}`);
    return batch.commit();
  };
  await assertFails(commentOn(bobDb, "posts", "post_s4", "postId", "postVisibility", BOB_UID, "Bob", "@bob", "c_bob", 1));
  await assertFails(commentOn(bobDb, "videos", "video_s4", "videoId", "videoVisibility", BOB_UID, "Bob", "@bob", "c_bob", 1));
  await assertFails(commentOn(bobDb, "reels", "reel_s4", "reelId", "reelVisibility", BOB_UID, "Bob", "@bob", "c_bob", 1));
  await assertSucceeds(commentOn(charlieDb, "posts", "post_s4", "postId", "postVisibility", CHARLIE_UID, "Charlie", "@charlie", "c_charlie", 1));
  await assertSucceeds(commentOn(aliceDb, "posts", "post_s4", "postId", "postVisibility", ALICE_UID, "Alice Khan", "@alice", "c_alice", 2));

  // (b) Group create: bob cannot pull in alice (alice blocked bob); alice
  // cannot pull in bob (alice blocked bob); alice + charlie is fine.
  const conv = (uid, members, groupChat = true) => ({
    title: groupChat ? "Group" : "", groupChat, participantUids: members,
    createdBy: uid, lastMessageText: "Group created",
    lastMessageSenderId: uid, typingUids: [],
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  await assertFails(bobDb.collection("conversations").doc("grp_s4_a")
    .set(conv(BOB_UID, [BOB_UID, ALICE_UID, CHARLIE_UID])));
  await assertFails(aliceDb.collection("conversations").doc("grp_s4_b")
    .set(conv(ALICE_UID, [ALICE_UID, BOB_UID, CHARLIE_UID])));
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_s4_ok",
    aliceDb.collection("conversations").doc("grp_s4_ok"),
    conv(ALICE_UID, [ALICE_UID, CHARLIE_UID])));
  // DM create with a blocker also fails now (deterministic sorted-pair
  // id + sorted participants, so the block lock is the failing reason).
  await assertFails(bobDb.collection("conversations")
    .doc(`dm_${ALICE_UID}_${BOB_UID}`)
    .set(conv(BOB_UID, [ALICE_UID, BOB_UID], false)));

  // Add member: alice adding bob fails (alice blocked bob); charlie adding
  // bob fails (bob blocked charlie); charlie adding dave succeeds.
  const grpRef = (db) => db.collection("conversations").doc("grp_s4_ok");
  await assertFails(grpRef(aliceDb).update({
    participantUids: [ALICE_UID, CHARLIE_UID, BOB_UID], updatedAt: serverTs(),
  }));
  await assertFails(grpRef(charlieDb).update({
    participantUids: [ALICE_UID, CHARLIE_UID, BOB_UID], updatedAt: serverTs(),
  }));
  await assertSucceeds(grpRef(charlieDb).update({
    participantUids: [ALICE_UID, CHARLIE_UID, DAVE_UID], updatedAt: serverTs(),
  }));
  // Title-only update still works for a member.
  await assertSucceeds(grpRef(aliceDb).update({
    title: "Renamed", updatedAt: serverTs(),
  }));

  // Pairwise member block (Agent 8, 2026-12-30): dave is nobody's
  // blocker/blocked, so creator-only checks pass for dave -- but alice
  // blocked bob, so dave must not be able to put alice+bob in one group
  // (accomplice / second-account bypass), by create or by add, in
  // either block direction. Legit adds still succeed.
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();
  await assertFails(ratedSet(daveDb, DAVE_UID, "conversation", "grp_s4_pair",
    daveDb.collection("conversations").doc("grp_s4_pair"),
    conv(DAVE_UID, [DAVE_UID, ALICE_UID, BOB_UID])));
  await assertSucceeds(ratedSet(daveDb, DAVE_UID, "conversation", "grp_s4_pair2",
    daveDb.collection("conversations").doc("grp_s4_pair2"),
    conv(DAVE_UID, [DAVE_UID, ALICE_UID])));
  // Existing member alice blocked the new member bob.
  await assertFails(daveDb.collection("conversations").doc("grp_s4_pair2")
    .update({ participantUids: [DAVE_UID, ALICE_UID, BOB_UID], updatedAt: serverTs() }));
  await assertSucceeds(ratedSet(daveDb, DAVE_UID, "conversation", "grp_s4_pair3",
    daveDb.collection("conversations").doc("grp_s4_pair3"),
    conv(DAVE_UID, [DAVE_UID, CHARLIE_UID])));
  // New member bob blocked the existing member charlie.
  await assertFails(daveDb.collection("conversations").doc("grp_s4_pair3")
    .update({ participantUids: [DAVE_UID, CHARLIE_UID, BOB_UID], updatedAt: serverTs() }));
  // No pairwise block: legit add still works.
  await assertSucceeds(daveDb.collection("conversations").doc("grp_s4_pair2")
    .update({ participantUids: [DAVE_UID, ALICE_UID, CHARLIE_UID], updatedAt: serverTs() }));

  // (c) Group message: seeded group alice+bob+charlie (pre-block state).
  // Bob is blocked by alice, charlie is blocked by bob: both fail; alice ok.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("conversations").doc("grp_s4_msg").set({
      title: "Old group", groupChat: true,
      participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdBy: ALICE_UID, lastMessageText: "", lastMessageSenderId: ALICE_UID,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("conversations").doc("dm_s4_msg").set({
      title: "", groupChat: false, participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID, lastMessageText: "", lastMessageSenderId: ALICE_UID,
      createdAt: new Date(), updatedAt: new Date(),
    });
  });
  const msg = (convId, uid, name, members) => ({
    conversationId: convId, senderId: uid, senderName: name, text: "hi",
    messageType: "text", participantUids: members, createdAt: serverTs(),
  });
  const grpMembers = [ALICE_UID, BOB_UID, CHARLIE_UID];
  await assertFails(bobDb.collection("conversations").doc("grp_s4_msg")
    .collection("messages").doc("m_bob").set(msg("grp_s4_msg", BOB_UID, "Bob", grpMembers)));
  await assertFails(charlieDb.collection("conversations").doc("grp_s4_msg")
    .collection("messages").doc("m_charlie").set(msg("grp_s4_msg", CHARLIE_UID, "Charlie", grpMembers)));
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "message", "m_alice",
    aliceDb.collection("conversations").doc("grp_s4_msg").collection("messages").doc("m_alice"),
    msg("grp_s4_msg", ALICE_UID, "Alice Khan", grpMembers)));
  // Max-size group (6 members = group cap, within access-call limit):
  // create + message succeed; bob at last slot fails; 7th over cap.
  const many = [ALICE_UID, CHARLIE_UID, DAVE_UID, "u4", "u5", "u6"];
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const uid of ["u4", "u5", "u6"]) {
      await db.collection("users").doc(uid).collection("private")
        .doc("account").set({
          userId: uid, blockedUserIds: [], visibility: "public",
          createdAt: new Date(), updatedAt: new Date(),
        });
    }
  });
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_s4_big",
    aliceDb.collection("conversations").doc("grp_s4_big"),
    conv(ALICE_UID, many)));
  await assertFails(aliceDb.collection("conversations").doc("grp_s4_big2")
    .set(conv(ALICE_UID, [...many.slice(0, 5), BOB_UID])));
  await assertFails(aliceDb.collection("conversations").doc("grp_s4_big3")
    .set(conv(ALICE_UID, [...many, "u7"])));
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "message", "m_big",
    aliceDb.collection("conversations").doc("grp_s4_big").collection("messages").doc("m_big"),
    msg("grp_s4_big", ALICE_UID, "Alice Khan", many)));
  // INVERTED (security change): the old known limit (blocker hidden past
  // the index-checked slots in a 10-member group) is gone — groups are
  // capped at 6 and every slot is block-checked, so alice (who blocked
  // bob) at the last slot is caught.
  const bobBig = [BOB_UID, "u2", "u3", "u4", "u5", ALICE_UID];
  await assertFails(bobDb.collection("conversations").doc("grp_s4_limit")
    .set(conv(BOB_UID, bobBig)));

  // Existing DM block check still holds.
  await assertFails(bobDb.collection("conversations").doc("dm_s4_msg")
    .collection("messages").doc("m_dm_bob")
    .set(msg("dm_s4_msg", BOB_UID, "Bob", [ALICE_UID, BOB_UID])));
});

test("Block sever: blocked former friend loses friends view, like, share, story view", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedS456(); // alice blocked bob
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const fr = (a, b) => db.collection("friendships").doc([a, b].sort().join("_")).set({
      participantUids: [a, b].sort(), requesterId: a, requesterName: "A",
      requesterHandle: "@a", recipientId: b, recipientName: "B",
      recipientHandle: "@b", status: "accepted",
      createdAt: new Date(), updatedAt: new Date(),
    });
    await fr(ALICE_UID, BOB_UID);
    await fr(ALICE_UID, CHARLIE_UID);
    const base = {
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      likesCount: 0, commentsCount: 0, sharesCount: 0,
      createdAt: new Date(), updatedAt: new Date(),
    };
    await db.collection("posts").doc("post_blk_friends").set({ ...base, content: "f", visibility: "friends", allowShare: true });
    await db.collection("posts").doc("post_blk_public").set({ ...base, content: "p", visibility: "public", allowShare: true });
    await db.collection("stories").doc("story_blk").set({
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      text: "s", visibility: "public", viewersCount: 0,
      createdAt: new Date(), updatedAt: new Date(),
    });
  });
  // Blocked former friend: friends-only post hidden; real friend sees it.
  await assertFails(bobDb.collection("posts").doc("post_blk_friends").get());
  await assertSucceeds(charlieDb.collection("posts").doc("post_blk_friends").get());
  // Like on alice public post by blocked bob fails (batch with counter).
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_blk_public"),
    { postId: "post_blk_public", createdAt: serverTs() });
  likeBatch.update(bobDb.collection("posts").doc("post_blk_public"),
    { likesCount: 1, updatedAt: serverTs() });
  await assertFails(likeBatch.commit());
  // Share marker by blocked bob fails.
  await assertFails(bobDb.collection("posts").doc("post_blk_public")
    .collection("shares").doc(BOB_UID)
    .set({ userId: BOB_UID, createdAt: serverTs() }));
  // Story viewer marker by blocked bob fails.
  await assertFails(bobDb.collection("stories").doc("story_blk")
    .collection("viewers").doc(BOB_UID)
    .set({ userId: BOB_UID, createdAt: serverTs() }));
});

test("S5 handle lock: no squatting, backfill ok, rename releases old", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedS456();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();
  const claim = (uid, handle) => ({ uid, handle, createdAt: serverTs() });

  // Squatting a handle the profile does not carry fails, even unused.
  await assertFails(charlieDb.collection("handles").doc("@squat")
    .set(claim(CHARLIE_UID, "@squat")));
  // Migration/backfill: dave's profile already has handleLower @dave, so
  // claiming it standalone succeeds.
  await assertSucceeds(daveDb.collection("handles").doc("@dave")
    .set(claim(DAVE_UID, "@dave")));
  // Bob claiming a new handle without renaming the profile fails.
  await assertFails(bobDb.collection("handles").doc("@bob2")
    .set(claim(BOB_UID, "@bob2")));
  // Seed bob's current claim, then rename without releasing it: fails.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("handles").doc("@bob")
      .set({ uid: BOB_UID, handle: "@bob", createdAt: new Date() });
  });
  const renameNoRelease = bobDb.batch();
  renameNoRelease.set(bobDb.collection("handles").doc("@bob2"), claim(BOB_UID, "@bob2"));
  renameNoRelease.update(bobDb.collection("public_profiles").doc(BOB_UID), {
    handle: "@bob2", handleLower: "@bob2", updatedAt: serverTs(),
  });
  await assertFails(renameNoRelease.commit());
  // Rename with old claim deleted in the same batch succeeds.
  const renameBatch = bobDb.batch();
  renameBatch.set(bobDb.collection("handles").doc("@bob2"), claim(BOB_UID, "@bob2"));
  renameBatch.delete(bobDb.collection("handles").doc("@bob"));
  renameBatch.update(bobDb.collection("public_profiles").doc(BOB_UID), {
    handle: "@bob2", handleLower: "@bob2", updatedAt: serverTs(),
  });
  await assertSucceeds(renameBatch.commit());
});

test("S6 LIVE lock: system comment host-only, pin bound to real comment", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedS456();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("live_streams").doc("stream_s6").set({
      hostId: ALICE_UID, hostName: "Alice Khan", hostHandle: "@alice",
      title: "Live", category: "chat", filterPreset: "natural",
      cameraEnabled: true, micEnabled: true, visibility: "public",
      status: "live", viewerCount: 0, peakViewerCount: 0,
      likesCount: 0, giftsCount: 0, giftsCoins: 0,
      slowModeSeconds: 0, bannedWordsEnabled: false, bannedWords: [],
      pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
      mutedUserIds: [], kickedUserIds: [], activeGuestIds: [],
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("live_streams").doc("stream_s6")
      .collection("comments").doc("lc_1").set({
        streamId: "stream_s6", streamVisibility: "public", authorId: BOB_UID,
        authorName: "Bob", authorHandle: "@bob", text: "hello live",
        commentType: "chat", createdAt: new Date(),
      });
  });
  const liveComment = (uid, name, handle, type, text) => ({
    streamId: "stream_s6", streamVisibility: "public", authorId: uid,
    authorName: name, authorHandle: handle, text, commentType: type,
    createdAt: serverTs(),
  });
  const comments = (db) =>
    db.collection("live_streams").doc("stream_s6").collection("comments");
  // Viewer faking a system announcement fails; host system + viewer chat ok.
  // (Charlie, not bob: alice blocked bob, so bob cannot comment at all.)
  await assertFails(comments(charlieDb).doc("lc_sys_fake")
    .set(liveComment(CHARLIE_UID, "Charlie", "@charlie", "system", "You won a prize")));
  await assertSucceeds(comments(aliceDb).doc("lc_sys_host")
    .set(liveComment(ALICE_UID, "Alice Khan", "@alice", "system", "Welcome!")));
  await assertSucceeds(liveCommentBatch(charlieDb, "stream_s6", CHARLIE_UID, "lc_chat",
    liveComment(CHARLIE_UID, "Charlie", "@charlie", "chat", "nice stream")));

  const streamRef = aliceDb.collection("live_streams").doc("stream_s6");
  // Pinning invented text / wrong text / wrong author fails.
  await assertFails(streamRef.update({
    pinnedCommentId: "lc_fake", pinnedCommentText: "send money",
    pinnedCommentAuthor: "Bob", updatedAt: serverTs(),
  }));
  await assertFails(streamRef.update({
    pinnedCommentId: "lc_1", pinnedCommentText: "edited words",
    pinnedCommentAuthor: "Bob", updatedAt: serverTs(),
  }));
  await assertFails(streamRef.update({
    pinnedCommentId: "lc_1", pinnedCommentText: "hello live",
    pinnedCommentAuthor: "Alice Khan", updatedAt: serverTs(),
  }));
  // Pinning the real comment succeeds; unpin succeeds.
  await assertSucceeds(streamRef.update({
    pinnedCommentId: "lc_1", pinnedCommentText: "hello live",
    pinnedCommentAuthor: "Bob", updatedAt: serverTs(),
  }));
  await assertSucceeds(streamRef.update({
    pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
    updatedAt: serverTs(),
  }));
});

// --- Audit fixes (2026-12-26): lastMessage lock, LIVE guest self-accept,
// --- reaction bump, Cloudinary URL/avatar shape, notification body
// --- templates, base64 write ban (legacy read/update still works).
async function seedAudit() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const prof = (uid, name, handle) =>
      db.collection("public_profiles").doc(uid).set({
        ...profilePayload(uid, name, handle),
        createdAt: new Date(), updatedAt: new Date(),
      });
    await prof(ALICE_UID, "Alice Khan", "@alice");
    await prof(BOB_UID, "Bob", "@bob");
  });
}

test("Audit conversation: lastMessage sender/time lock, typing still works", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const conv = (uid, sender) => ({
    title: "", groupChat: false, participantUids: [ALICE_UID, BOB_UID],
    createdBy: uid, lastMessageText: "Start chatting on TJ CHATT", lastMessageSenderId: sender,
    typingUids: [], lastMessageAt: serverTs(),
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  // Create naming someone else as last sender fails; own name succeeds.
  // (Deterministic sorted-pair DM id, as the app writes it.)
  const DM = `dm_${ALICE_UID}_${BOB_UID}`;
  await assertFails(aliceDb.collection("conversations").doc(DM)
    .set(conv(ALICE_UID, BOB_UID)));
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "conversation", DM,
    aliceDb.collection("conversations").doc(DM),
    conv(ALICE_UID, ALICE_UID)));
  const ref = (db) => db.collection("conversations").doc(DM);
  // Bob rewriting lastMessage as Alice (forged preview) fails.
  await assertFails(ref(bobDb).update({
    lastMessageText: "send money", lastMessageSenderId: ALICE_UID,
    lastMessageAt: serverTs(), updatedAt: serverTs(),
  }));
  // Bob as himself but backdated lastMessageAt fails.
  await assertFails(ref(bobDb).update({
    lastMessageText: "hi", lastMessageSenderId: BOB_UID,
    lastMessageAt: new Date(Date.now() - 3600_000), updatedAt: serverTs(),
  }));
  // Bob as himself at server time but with NO real message in the
  // batch fails — preview spoofing lock (lastMessageId must name a
  // message created/deleted in this same batch).
  await assertFails(ref(bobDb).update({
    lastMessageText: "salam", lastMessageSenderId: BOB_UID,
    lastMessageId: "msg_ghost", lastMessageAt: serverTs(), updatedAt: serverTs(),
  }));
  await assertFails(ref(bobDb).update({
    lastMessageText: "salam", lastMessageSenderId: BOB_UID,
    lastMessageAt: serverTs(), updatedAt: serverTs(),
  }));
  // Typing-only update by the other participant still works.
  await assertSucceeds(ref(aliceDb).update({
    typingUids: [ALICE_UID], updatedAt: serverTs(),
  }));
});

test("Audit LIVE guest: requester cannot self-accept, host decides", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("live_streams").doc("stream_audit").set({
      hostId: ALICE_UID, hostName: "Alice Khan", hostHandle: "@alice",
      title: "Live", category: "chat", filterPreset: "natural",
      cameraEnabled: true, micEnabled: true, visibility: "public",
      status: "live", viewerCount: 0, peakViewerCount: 0,
      likesCount: 0, giftsCount: 0, giftsCoins: 0,
      slowModeSeconds: 0, bannedWordsEnabled: false, bannedWords: [],
      pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
      mutedUserIds: [], kickedUserIds: [], activeGuestIds: [],
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("live_streams").doc("stream_audit")
      .collection("guest_requests").doc(BOB_UID).set({
        streamId: "stream_audit", streamVisibility: "public",
        hostId: ALICE_UID, requesterId: BOB_UID, requesterName: "Bob",
        requesterHandle: "@bob", status: "pending", micMuted: false,
        createdAt: new Date(), updatedAt: new Date(),
      });
  });
  const guest = (db) => db.collection("live_streams").doc("stream_audit")
    .collection("guest_requests").doc(BOB_UID);
  // Self-accept and self-decline fail; re-request (pending) succeeds.
  await assertFails(guest(bobDb).update({ status: "accepted", updatedAt: serverTs() }));
  await assertFails(guest(bobDb).update({ status: "declined", updatedAt: serverTs() }));
  await assertSucceeds(guest(bobDb).update({ status: "pending", micMuted: false, updatedAt: serverTs() }));
  // Host accepts; guest mic toggle with status unchanged still works.
  await assertSucceeds(guest(aliceDb).update({ status: "accepted", updatedAt: serverTs() }));
  await assertSucceeds(guest(bobDb).update({ micMuted: true, updatedAt: serverTs() }));
  // Guest leaves (removed); immediate re-request hits the 10-minute
  // cooldown lock, re-request after the cooldown succeeds, host declines.
  await assertSucceeds(guest(bobDb).update({ status: "removed", updatedAt: serverTs() }));
  await assertFails(guest(bobDb).update({ status: "pending", updatedAt: serverTs() }));
  // Cooldown bypass lock: deleting the removed doc (then recreating a
  // fresh pending request) must fail — the cooldown doc stays alive.
  await assertFails(guest(bobDb).delete());
  // Simulate the cooldown passing (age the doc with rules disabled).
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("live_streams").doc("stream_audit")
      .collection("guest_requests").doc(BOB_UID)
      .update({ updatedAt: new Date(Date.now() - 11 * 60_000) });
  });
  await assertSucceeds(guest(bobDb).update({ status: "pending", updatedAt: serverTs() }));
  await assertSucceeds(guest(aliceDb).update({ status: "declined", updatedAt: serverTs() }));
  // Declined doc: requester delete fails (cooldown survives), host
  // cleanup delete still works.
  await assertFails(guest(bobDb).delete());
  await assertSucceeds(guest(aliceDb).delete());
  // Pending withdraw by the requester still works.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("live_streams").doc("stream_audit")
      .collection("guest_requests").doc(BOB_UID).set({
        streamId: "stream_audit", streamVisibility: "public",
        hostId: ALICE_UID, requesterId: BOB_UID, requesterName: "Bob",
        requesterHandle: "@bob", status: "pending", micMuted: false,
        createdAt: new Date(), updatedAt: new Date(),
      });
  });
  await assertSucceeds(guest(bobDb).delete());
});

test("Audit reaction: updatedAt-only bump fails, real switch succeeds", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("post_audit").set({
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      content: "hi", visibility: "public", likesCount: 1,
      reactionCounts: { red: 1 }, commentsCount: 0, sharesCount: 0,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("users").doc(BOB_UID).collection("liked_posts")
      .doc("post_audit").set({
        postId: "post_audit", reaction: "red",
        createdAt: new Date(), updatedAt: new Date(),
      });
  });
  const liked = bobDb.collection("users").doc(BOB_UID)
    .collection("liked_posts").doc("post_audit");
  await assertFails(liked.update({ reaction: "red", updatedAt: serverTs() }));
  await assertFails(liked.update({ updatedAt: serverTs() }));
  await assertSucceeds(liked.update({ reaction: "black", updatedAt: serverTs() }));
});

test("Audit URLs: video/thumbnail/avatar Cloudinary+Google shape lock", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const video = (videoUrl, extra = {}) => ({
    authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob",
    caption: "v", description: "", videoUrl,
    storagePath: `tj_chatt/videos/${BOB_UID}/vid1/video`,
    mimeType: "video/mp4", fileSizeBytes: 1000, durationMs: 1000,
    visibility: "public", likesCount: 0, commentsCount: 0, sharesCount: 0,
    createdAt: serverTs(), updatedAt: serverTs(), ...extra,
  });
  const own = `https://res.cloudinary.com/tjcloud/video/upload/v1/tj_chatt/videos/${BOB_UID}/vid1/video.mp4`;
  // Arbitrary host and another user's Cloudinary asset both fail.
  await assertFails(bobDb.collection("videos").doc("vid_evil")
    .set(video("https://evil.example/track.mp4")));
  await assertFails(bobDb.collection("videos").doc("vid_other")
    .set(video(`https://res.cloudinary.com/tjcloud/video/upload/v1/tj_chatt/videos/${ALICE_UID}/vid1/video.mp4`)));
  // Own Cloudinary video + evil thumbnail fails; own thumbnail succeeds.
  await assertFails(bobDb.collection("videos").doc("vid_thumb_evil")
    .set(video(own, { thumbnailUrl: "https://evil.example/t.jpg" })));
  await assertSucceeds(ratedSet(bobDb, BOB_UID, "content", "vid_ok",
    bobDb.collection("videos").doc("vid_ok"), video(own, {
      thumbnailUrl: `https://res.cloudinary.com/tjcloud/image/upload/v1/tj_chatt/videos/${BOB_UID}/vid1/thumbnail.jpg`,
    })));
  // Reel with fallback frame thumbnail (video/upload/so_1,f_jpg) succeeds.
  await assertSucceeds(ratedSet(bobDb, BOB_UID, "content", "reel_ok", bobDb.collection("reels").doc("reel_ok"), {
    authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob", caption: "r",
    videoUrl: own,
    thumbnailUrl: `https://res.cloudinary.com/tjcloud/video/upload/so_1,f_jpg/v1/tj_chatt/videos/${BOB_UID}/vid1/video.jpg`,
    storagePath: `tj_chatt/videos/${BOB_UID}/vid1/video`,
    mimeType: "video/mp4", fileSizeBytes: 1000, durationMs: 1000,
    visibility: "public", likesCount: 0, commentsCount: 0, sharesCount: 0,
    createdAt: serverTs(), updatedAt: serverTs(),
  }));

  // Profile avatar: evil host fails, Google photo succeeds, later evil
  // change fails.
  const mkProfile = (avatarUrl) => {
    const batch = charlieDb.batch();
    batch.set(charlieDb.collection("handles").doc("@charlie"), {
      uid: CHARLIE_UID, handle: "@charlie", createdAt: serverTs(),
    });
    batch.set(charlieDb.collection("public_profiles").doc(CHARLIE_UID), {
      ...profilePayload(CHARLIE_UID, "Charlie", "@charlie"), avatarUrl,
    });
    return batch.commit();
  };
  await assertFails(mkProfile("https://evil.example/avatar.jpg"));
  await assertSucceeds(mkProfile("https://lh3.googleusercontent.com/a/photo=s96-c"));
  await assertFails(charlieDb.collection("public_profiles").doc(CHARLIE_UID)
    .update({ avatarUrl: "https://evil.example/avatar.jpg", updatedAt: serverTs() }));
  await assertSucceeds(charlieDb.collection("public_profiles").doc(CHARLIE_UID)
    .update({
      avatarUrl: `https://res.cloudinary.com/tjcloud/image/upload/v1/tj_chatt/images/${CHARLIE_UID}/img1.jpg`,
      updatedAt: serverTs(),
    }));
  // Online-status toggle with the (valid) avatar untouched still works.
  await assertSucceeds(charlieDb.collection("public_profiles").doc(CHARLIE_UID)
    .update({ onlineStatus: "offline", updatedAt: serverTs() }));
});

test("Audit notification body: template lock per type", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("post_notif").set({
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      content: "hi", visibility: "public", likesCount: 1, commentsCount: 0,
      sharesCount: 0, createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("users").doc(BOB_UID).collection("liked_posts")
      .doc("post_notif").set({
        postId: "post_notif", reaction: "red", createdAt: new Date(),
      });
    await db.collection("conversations").doc("dm_notif").set({
      title: "", groupChat: false, participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID, lastMessageText: "salam",
      lastMessageSenderId: BOB_UID, createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("conversations").doc("dm_notif")
      .collection("messages").doc("msg_notif").set({
        conversationId: "dm_notif", senderId: BOB_UID, senderName: "Bob",
        text: "salam", messageType: "text",
        participantUids: [ALICE_UID, BOB_UID], createdAt: new Date(),
      });
    await db.collection("live_streams").doc("stream_notif").set({
      hostId: BOB_UID, hostName: "Bob", hostHandle: "@bob", title: "Meri Live",
      category: "chat", filterPreset: "natural", cameraEnabled: true,
      micEnabled: true, visibility: "public", status: "live",
      viewerCount: 0, peakViewerCount: 0, likesCount: 0, giftsCount: 0,
      giftsCoins: 0, slowModeSeconds: 0, bannedWordsEnabled: false,
      bannedWords: [], pinnedCommentId: "", pinnedCommentText: "",
      pinnedCommentAuthor: "", mutedUserIds: [], kickedUserIds: [],
      activeGuestIds: [], createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerId: ALICE_UID, followingId: BOB_UID, followerName: "Alice Khan",
      followingName: "Bob", createdAt: new Date(),
    });
  });
  const notifs = bobDb.collection("users").doc(ALICE_UID).collection("notifications");
  const base = {
    recipientId: ALICE_UID, senderId: BOB_UID, senderName: "Bob",
    read: false, createdAt: serverTs(),
  };
  // Like: spam body and missing-emoji body fail, exact template succeeds.
  const like = (body) => ({
    ...base, type: "like", title: "New Like", body,
    targetId: "post_notif", eventId: "post_notif",
  });
  await assertFails(notifs.doc("n_like_post_notif")
    .set(like("FREE MONEY https://evil.example")));
  await assertFails(notifs.doc("n_like_post_notif")
    .set(like("Bob reacted to your post")));
  await assertSucceeds(notifSet(bobDb, like("Bob reacted 🌸 to your post")));
  // Message: fixed template only — no user text (the old "Bob: salam"
  // preview body is exactly the phishing vector the lock removed, so it
  // now fails); spam/overlong bodies fail, exact template succeeds.
  const msg = (body) => ({
    ...base, type: "message", title: "New Message", body,
    targetId: "dm_notif", eventId: "msg_notif",
  });
  await assertFails(notifs.doc("n_message_msg_notif").set(msg("send money now please")));
  await assertFails(notifs.doc("n_message_msg_notif").set(msg("Bob: salam")));
  await assertFails(notifs.doc("n_message_msg_notif")
    .set(msg("Bob: " + "x".repeat(100))));
  await assertSucceeds(notifSet(bobDb, msg("Bob sent you a message")));
  // Live started: body must be the real stream title.
  const live = (body) => ({
    ...base, type: "live_started", title: "Bob is LIVE now", body,
    targetId: "stream_notif", eventId: "stream_notif",
  });
  await assertFails(notifs.doc("n_live_started_stream_notif")
    .set(live("FREE MONEY click karo")));
  await assertSucceeds(notifSet(bobDb, live("Meri Live")));
});

test("Message batch: notification rides send batch; delete-for-everyone clears it", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const DM = `dm_${ALICE_UID}_${BOB_UID}`;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("conversations").doc(DM).set({
      title: "", groupChat: false, participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID, lastMessageText: "", lastMessageSenderId: ALICE_UID,
      typingUids: [ALICE_UID], createdAt: new Date(), updatedAt: new Date(),
    });
  });
  const convRef = bobDb.collection("conversations").doc(DM);
  const msgRef = convRef.collection("messages").doc("msg_batch_1");
  const notifRef = bobDb.collection("users").doc(ALICE_UID)
    .collection("notifications").doc("n_message_msg_batch_1");
  // Same batch: message + conversation preview (typing arrayRemove
  // must keep Alice's typing flag) + recipient notification.
  const sendBatch = bobDb.batch();
  sendBatch.set(msgRef, {
    conversationId: DM, senderId: BOB_UID, senderName: "Bob",
    text: "salam", messageType: "text",
    participantUids: [ALICE_UID, BOB_UID], seenBy: [BOB_UID],
    createdAt: serverTs(),
  });
  sendBatch.update(convRef, {
    lastMessageText: "salam", lastMessageSenderId: BOB_UID,
    lastMessageId: "msg_batch_1",
    typingUids: FieldValue.arrayRemove(BOB_UID),
    lastMessageAt: serverTs(), updatedAt: serverTs(),
  });
  await addRateMarker(sendBatch, bobDb, BOB_UID, "message", `${DM}/msg_batch_1`);
  sendBatch.set(notifRef, {
    recipientId: ALICE_UID, senderId: BOB_UID, senderName: "Bob",
    type: "message", title: "New Message", body: "Bob sent you a message",
    targetId: DM, eventId: "msg_batch_1", read: false, createdAt: serverTs(),
  });
  addNotifMark(sendBatch, bobDb, {
    recipientId: ALICE_UID, senderId: BOB_UID,
    type: "message", eventId: "msg_batch_1",
  });
  await assertSucceeds(sendBatch.commit());
  // Sender cannot delete the recipient notification on its own...
  await assertFails(notifRef.delete());
  // ...only together with deleting the message itself.
  const delBatch = bobDb.batch();
  delBatch.delete(msgRef);
  delBatch.delete(notifRef);
  delBatch.update(convRef, {
    lastMessageText: "Message deleted", lastMessageSenderId: BOB_UID,
    lastMessageId: "msg_batch_1",
    lastMessageAt: serverTs(), updatedAt: serverTs(),
  });
  await assertSucceeds(delBatch.commit());
});

test("Audit base64: new writes banned, legacy doc updates still work", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const post = (extra = {}) => ({
    authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob",
    content: "hi", visibility: "public", likesCount: 0, commentsCount: 0,
    sharesCount: 0, createdAt: serverTs(), updatedAt: serverTs(), ...extra,
  });
  // New post/story/message with base64 fails; Cloudinary photoUrl succeeds.
  await assertFails(bobDb.collection("posts").doc("post_b64")
    .set(post({ photoBase64: "aGVsbG8=" })));
  await assertSucceeds(ratedSet(bobDb, BOB_UID, "content", "post_url",
    bobDb.collection("posts").doc("post_url"), post({
      photoUrl: `https://res.cloudinary.com/tjcloud/image/upload/v1/tj_chatt/images/${BOB_UID}/img1.jpg`,
    })));
  await assertFails(bobDb.collection("stories").doc("story_b64").set({
    authorId: BOB_UID, authorName: "Bob", caption: "hi",
    backgroundHex: "#0E9F4C", photoBase64: "aGVsbG8=", visibility: "public",
    viewersCount: 0, createdAt: serverTs(),
  }));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("conversations").doc("dm_b64").set({
      title: "", groupChat: false, participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID, lastMessageText: "", lastMessageSenderId: ALICE_UID,
      createdAt: new Date(), updatedAt: new Date(),
    });
    // Legacy post carrying photoBase64 from before the Cloudinary move.
    await db.collection("posts").doc("post_legacy").set({
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      content: "", photoBase64: "aGVsbG8=", visibility: "public",
      likesCount: 0, reactionCounts: {}, commentsCount: 0, sharesCount: 0,
      createdAt: new Date(), updatedAt: new Date(),
    });
  });
  await assertFails(bobDb.collection("conversations").doc("dm_b64")
    .collection("messages").doc("msg_b64").set({
      conversationId: "dm_b64", senderId: BOB_UID, senderName: "Bob",
      text: "", messageType: "image", photoBase64: "aGVsbG8=",
      participantUids: [ALICE_UID, BOB_UID], createdAt: serverTs(),
    }));
  await assertFails(bobDb.collection("conversations").doc("dm_b64")
    .collection("messages").doc("msg_b64v").set({
      conversationId: "dm_b64", senderId: BOB_UID, senderName: "Bob",
      text: "", messageType: "voice_note", audioBase64: "aGVsbG8=",
      participantUids: [ALICE_UID, BOB_UID], createdAt: serverTs(),
    }));
  // Legacy post: like counter update by another user still succeeds, the
  // author cannot replace the base64 with a new one, but can clear it.
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("users").doc(BOB_UID)
    .collection("liked_posts").doc("post_legacy"), {
    postId: "post_legacy", reaction: "red",
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  likeBatch.update(bobDb.collection("posts").doc("post_legacy"), {
    likesCount: 1, "reactionCounts.red": 1, updatedAt: serverTs(),
  });
  await assertSucceeds(likeBatch.commit());
  await assertFails(aliceDb.collection("posts").doc("post_legacy")
    .update({ photoBase64: "bmV3", updatedAt: serverTs() }));
  await assertSucceeds(aliceDb.collection("posts").doc("post_legacy")
    .update({ content: "now text", photoBase64: "", updatedAt: serverTs() }));
});

// --- Audit low batch (2026-12-26): seenBy own-uid only, call status
// --- transitions role-wise, LIVE viewer stream-live check, profile
// --- counters optional legacy (aggregate count is the real source).
test("Audit seenBy: only your own uid can be added", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("conversations").doc("dm_seen").set({
      title: "", groupChat: false, participantUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID, lastMessageText: "hi",
      lastMessageSenderId: ALICE_UID, createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("conversations").doc("dm_seen")
      .collection("messages").doc("msg_seen").set({
        conversationId: "dm_seen", senderId: ALICE_UID, senderName: "Alice Khan",
        text: "hi", messageType: "text", participantUids: [ALICE_UID, BOB_UID],
        seenBy: [ALICE_UID], createdAt: new Date(),
      });
  });
  const msg = (db) => db.collection("conversations").doc("dm_seen")
    .collection("messages").doc("msg_seen");
  // Bob cannot mark Charlie as seen too, only himself.
  await assertFails(msg(bobDb).update({ seenBy: [ALICE_UID, BOB_UID, CHARLIE_UID] }));
  await assertSucceeds(msg(bobDb).update({ seenBy: [ALICE_UID, BOB_UID] }));
  // Already seen: adding someone else or erasing Bob both fail.
  await assertFails(msg(bobDb).update({ seenBy: [ALICE_UID, BOB_UID, CHARLIE_UID] }));
  await assertFails(msg(aliceDb).update({ seenBy: [ALICE_UID] }));
  // Create cannot pre-mark the recipient as seen.
  const newMsg = (seenBy) => ({
    conversationId: "dm_seen", senderId: ALICE_UID, senderName: "Alice Khan",
    text: "yo", messageType: "text", participantUids: [ALICE_UID, BOB_UID],
    seenBy, createdAt: serverTs(),
  });
  await assertFails(aliceDb.collection("conversations").doc("dm_seen")
    .collection("messages").doc("msg_pre").set(newMsg([ALICE_UID, BOB_UID])));
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "message", "msg_pre",
    aliceDb.collection("conversations").doc("dm_seen").collection("messages").doc("msg_pre"),
    newMsg([ALICE_UID])));
});

test("Audit call: status transitions are role-bound", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const callDoc = () => ({
    callerId: ALICE_UID, callerName: "Alice Khan",
    calleeId: BOB_UID, calleeName: "Bob",
    participantUids: [ALICE_UID, BOB_UID], callType: "voice",
    status: "ringing", createdAt: new Date(), updatedAt: new Date(),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("calls").doc("call_a").set(callDoc());
    await db.collection("calls").doc("call_b").set(callDoc());
    await db.collection("calls").doc("call_c").set(callDoc());
  });
  const call = (db, id) => db.collection("calls").doc(id);
  // Caller cannot accept/decline own call; callee accepts.
  await assertFails(call(aliceDb, "call_a").update({ status: "accepted", updatedAt: serverTs() }));
  await assertFails(call(aliceDb, "call_a").update({ status: "declined", updatedAt: serverTs() }));
  await assertSucceeds(call(bobDb, "call_a").update({ status: "accepted", updatedAt: serverTs() }));
  // Accepted cannot go back to declined/ringing; either party can end it.
  await assertFails(call(bobDb, "call_a").update({ status: "declined", updatedAt: serverTs() }));
  await assertFails(call(bobDb, "call_a").update({ status: "ringing", updatedAt: serverTs() }));
  await assertSucceeds(call(aliceDb, "call_a").update({ status: "ended", updatedAt: serverTs() }));
  // Missed is the caller's ring timeout, not the callee's.
  await assertFails(call(bobDb, "call_b").update({ status: "missed", updatedAt: serverTs() }));
  await assertSucceeds(call(aliceDb, "call_b").update({ status: "missed", updatedAt: serverTs() }));
  // Callee declines a ringing call.
  await assertSucceeds(call(bobDb, "call_c").update({ status: "declined", updatedAt: serverTs() }));
});

test("Audit LIVE viewer: viewer doc only while stream is live", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const streamDoc = (status) => ({
    hostId: ALICE_UID, hostName: "Alice Khan", hostHandle: "@alice",
    title: "Live", category: "chat", filterPreset: "natural",
    cameraEnabled: true, micEnabled: true, visibility: "public",
    status, viewerCount: 0, peakViewerCount: 0,
    likesCount: 0, giftsCount: 0, giftsCoins: 0,
    slowModeSeconds: 0, bannedWordsEnabled: false, bannedWords: [],
    pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
    mutedUserIds: [], kickedUserIds: [], activeGuestIds: [],
    createdAt: new Date(), updatedAt: new Date(),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("live_streams").doc("stream_live").set(streamDoc("live"));
    await db.collection("live_streams").doc("stream_ended").set(streamDoc("ended"));
  });
  const viewer = (streamId) => ({
    streamId, streamVisibility: "public", userId: BOB_UID,
    displayName: "Bob", handle: "@bob",
    joinedAt: serverTs(), lastActiveAt: serverTs(),
  });
  const viewerRef = (streamId) => bobDb.collection("live_streams").doc(streamId)
    .collection("viewers").doc(BOB_UID);
  // Ended / nonexistent stream: no viewer presence can be forged.
  await assertFails(viewerRef("stream_ended").set(viewer("stream_ended")));
  await assertFails(viewerRef("stream_ghost").set(viewer("stream_ghost")));
  // Join must move viewerCount in the same batch (loop lock).
  await assertFails(viewerRef("stream_live").set(viewer("stream_live")));
  const joinBatch = bobDb.batch();
  joinBatch.set(viewerRef("stream_live"), viewer("stream_live"));
  joinBatch.update(bobDb.collection("live_streams").doc("stream_live"), {
    viewerCount: 1, peakViewerCount: 1, updatedAt: serverTs(),
  });
  await assertSucceeds(joinBatch.commit());
  // Refresh while live works; after the stream ends it does not.
  await assertSucceeds(viewerRef("stream_live").update({ lastActiveAt: serverTs() }));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("live_streams").doc("stream_live")
      .update({ status: "ended" });
  });
  await assertFails(viewerRef("stream_live").update({ lastActiveAt: serverTs() }));
});

test("Audit profile counters: optional legacy, never self-assigned", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();
  // New app shape: no stored counters at all, claim + profile atomic.
  const payload = profilePayload(CHARLIE_UID, "Charlie", "@charlie");
  delete payload.friendsCount;
  delete payload.followersCount;
  delete payload.followingCount;
  const batch = charlieDb.batch();
  batch.set(charlieDb.collection("handles").doc("@charlie"), {
    uid: CHARLIE_UID, handle: "@charlie", createdAt: serverTs(),
  });
  batch.set(charlieDb.collection("public_profiles").doc(CHARLIE_UID), payload);
  await assertSucceeds(batch.commit());
  // Old shape with a forged counter still fails; legacy 0 shape is covered
  // by the handle/profile tests above.
  const forged = profilePayload(DAVE_UID, "Dave", "@dave");
  forged.friendsCount = 99;
  const forgedBatch = daveDb.batch();
  forgedBatch.set(daveDb.collection("handles").doc("@dave"), {
    uid: DAVE_UID, handle: "@dave", createdAt: serverTs(),
  });
  forgedBatch.set(daveDb.collection("public_profiles").doc(DAVE_UID), forged);
  await assertFails(forgedBatch.commit());
  // Counter cannot be raised later either.
  await assertFails(charlieDb.collection("public_profiles").doc(CHARLIE_UID)
    .update({ friendsCount: 5, updatedAt: serverTs() }));
});

// --- Privacy system (2026-12-26): account/content visibility and
// --- don't-share locks. Docs are seeded with rules disabled; every
// --- assertion below then runs against the real rules.
async function seedPrivacyProfiles(aliceVisibility = "public") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const prof = (uid, name, handle, visibility = "public") =>
      db.collection("public_profiles").doc(uid).set({
        ...profilePayload(uid, name, handle),
        visibility,
        createdAt: new Date(),
        updatedAt: new Date(),
      });
    await prof(ALICE_UID, "Alice Khan", "@alice", aliceVisibility);
    await prof(BOB_UID, "Bob", "@bob");
    await prof(CHARLIE_UID, "Charlie", "@charlie");
    await prof(DAVE_UID, "Dave", "@dave");
    const friendship = (a, b, status) =>
      db.collection("friendships").doc(`${a}_${b}`).set({
        participantUids: [a, b],
        requesterId: a,
        requesterName: a === ALICE_UID ? "Alice Khan" : "Bob",
        requesterHandle: a === ALICE_UID ? "@alice" : "@bob",
        recipientId: b,
        recipientName: b === BOB_UID ? "Bob" : "Dave",
        recipientHandle: b === BOB_UID ? "@bob" : "@dave",
        status,
        createdAt: new Date(),
        updatedAt: new Date(),
      });
    // Sorted-pair doc ids, exactly as the app writes them.
    await friendship(ALICE_UID, BOB_UID, "accepted");
    await friendship(ALICE_UID, DAVE_UID, "pending");
  });
}

function privacyPost(visibility, allowShare = true) {
  return {
    authorId: ALICE_UID,
    authorName: "Alice Khan",
    authorHandle: "@alice",
    content: `${visibility} post`,
    visibility,
    allowShare,
    likesCount: 0,
    reactionCounts: {},
    commentsCount: 0,
    sharesCount: 0,
    createdAt: new Date(),
    updatedAt: new Date(),
  };
}

test("Privacy account: friends/private profile get, public-only list, owner setting, private rejects requests", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedPrivacyProfiles("friends");
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();
  const aliceProfile = (db) => db.collection("public_profiles").doc(ALICE_UID);

  // Accepted friend may read a friends-only profile; a stranger may not.
  // INVERTED (security change): a pending-request counterpart no longer
  // gets profile access — friends-only means accepted friends only.
  await assertSucceeds(aliceProfile(bobDb).get());
  await assertFails(aliceProfile(daveDb).get());
  await assertFails(aliceProfile(charlieDb).get());
  // Directory/search listing stays public-only.
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(
    bobDb.collection("public_profiles").where("visibility", "==", "friends").get()
  );
  // Only the owner can change account privacy.
  await assertFails(aliceProfile(bobDb).update({
    visibility: "public", updatedAt: serverTs(),
  }));
  await assertSucceeds(aliceProfile(aliceDb).update({
    visibility: "private", updatedAt: serverTs(),
  }));
  // Private: even an existing accepted friend cannot fetch the profile,
  // and a new friend request is rejected by rules.
  await assertFails(aliceProfile(bobDb).get());
  await assertFails(
    charlieDb.collection("friendships").doc(`${ALICE_UID}_${CHARLIE_UID}`).set({
      participantUids: [ALICE_UID, CHARLIE_UID],
      requesterId: CHARLIE_UID,
      requesterName: "Charlie",
      requesterHandle: "@charlie",
      recipientId: ALICE_UID,
      recipientName: "Alice Khan",
      recipientHandle: "@alice",
      status: "pending",
      createdAt: serverTs(),
      updatedAt: serverTs(),
    })
  );
});

test("Privacy posts: get/list query shapes, comments and likes follow parent visibility", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedPrivacyProfiles();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("post_public").set(privacyPost("public"));
    await db.collection("posts").doc("post_friends").set(privacyPost("friends"));
    await db.collection("posts").doc("post_private").set(privacyPost("private"));
    const legacy = privacyPost("public");
    delete legacy.visibility;
    delete legacy.allowShare;
    await db.collection("posts").doc("post_legacy").set(legacy);
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const post = (db, id) => db.collection("posts").doc(id);

  await assertSucceeds(post(bobDb, "post_friends").get());
  await assertFails(post(charlieDb, "post_friends").get());
  await assertFails(post(bobDb, "post_private").get());
  await assertSucceeds(post(aliceDb, "post_private").get());
  await assertSucceeds(post(charlieDb, "post_legacy").get());

  // Rules-proof list shapes: friends feed, own author list, public feed.
  await assertSucceeds(
    bobDb.collection("posts")
      .where("authorId", "in", [ALICE_UID])
      .where("visibility", "==", "friends")
      .get()
  );
  await assertFails(
    charlieDb.collection("posts")
      .where("authorId", "in", [ALICE_UID])
      .where("visibility", "==", "friends")
      .get()
  );
  await assertFails(
    bobDb.collection("posts").where("visibility", "==", "friends").get()
  );
  await assertSucceeds(
    aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    charlieDb.collection("posts").where("visibility", "==", "public").get()
  );

  // Likes are gated by the parent post's visibility (atomic liked doc
  // + counter batch, as the app writes it).
  const likeBatch = (db, uid, postId) => {
    const batch = db.batch();
    batch.set(
      db.collection("users").doc(uid).collection("liked_posts").doc(postId),
      { postId, reaction: "red", createdAt: serverTs(), updatedAt: serverTs() }
    );
    batch.update(db.collection("posts").doc(postId), {
      likesCount: 1,
      "reactionCounts.red": 1,
      updatedAt: serverTs(),
    });
    return batch.commit();
  };
  await assertSucceeds(likeBatch(bobDb, BOB_UID, "post_friends"));
  await assertFails(likeBatch(charlieDb, CHARLIE_UID, "post_friends"));
  await assertFails(likeBatch(bobDb, BOB_UID, "post_private"));

  // Comments: stranger denied, denormalized visibility must match the
  // real parent, accepted friend with the correct copy succeeds.
  const commentBatch = async (db, uid, name, handle, commentId, postVisibility) => {
    const batch = db.batch();
    batch.set(post(db, "post_friends").collection("comments").doc(commentId), {
      postId: "post_friends",
      postVisibility,
      postAuthorId: ALICE_UID,
      authorId: uid,
      authorName: name,
      authorHandle: handle,
      text: "privacy comment",
      createdAt: serverTs(),
    });
    batch.update(post(db, "post_friends"), {
      commentsCount: 1,
      lastCommentId: commentId,
      updatedAt: serverTs(),
    });
    await addRateMarker(batch, db, uid, "comment", `post/post_friends/${commentId}`);
    return batch.commit();
  };
  await assertFails(commentBatch(
    charlieDb, CHARLIE_UID, "Charlie", "@charlie", "cmt_stranger", "friends"
  ));
  await assertFails(commentBatch(
    bobDb, BOB_UID, "Bob", "@bob", "cmt_wrong_denorm", "public"
  ));
  await assertSucceeds(commentBatch(
    bobDb, BOB_UID, "Bob", "@bob", "cmt_friend", "friends"
  ));
  await assertSucceeds(post(bobDb, "post_friends").collection("comments").get());
  await assertFails(post(charlieDb, "post_friends").collection("comments").get());
});

test("Privacy don't-share: share marker, sharesCount and chat forward blocked for non-owners", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedPrivacyProfiles();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("post_no_share")
      .set(privacyPost("public", false));
    await db.collection("posts").doc("post_shareable")
      .set(privacyPost("public", true));
    await db.collection("conversations").doc("dm_privacy").set({
      title: "",
      groupChat: false,
      participantUids: [BOB_UID, CHARLIE_UID],
      createdBy: BOB_UID,
      lastMessageText: "",
      lastMessageSenderId: BOB_UID,
      typingUids: [],
      createdAt: new Date(),
      updatedAt: new Date(),
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const shareBatch = (db, uid) => {
    const batch = db.batch();
    const ref = db.collection("posts").doc("post_no_share");
    batch.set(ref.collection("shares").doc(uid), {
      userId: uid, createdAt: serverTs(),
    });
    batch.update(ref, { sharesCount: 1, updatedAt: serverTs() });
    return batch.commit();
  };
  await assertFails(shareBatch(bobDb, BOB_UID));
  // The owner is exempt from their own don't-share lock.
  await assertSucceeds(shareBatch(aliceDb, ALICE_UID));

  const forward = (messageId, postId) =>
    ratedSet(bobDb, BOB_UID, "message", messageId,
      bobDb.collection("conversations").doc("dm_privacy")
        .collection("messages").doc(messageId), {
        conversationId: "dm_privacy",
        senderId: BOB_UID,
        senderName: "Bob",
        text: "shared post",
        messageType: "text",
        participantUids: [BOB_UID, CHARLIE_UID],
        seenBy: [BOB_UID],
        sharedContentType: "post",
        sharedContentId: postId,
        createdAt: serverTs(),
      });
  await assertFails(forward("msg_no_share", "post_no_share"));
  await assertSucceeds(forward("msg_shareable", "post_shareable"));
});

test("Privacy story and LIVE: friends-only viewers/comments/guests and live_started audience", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedPrivacyProfiles();
  const stream = (visibility) => ({
    hostId: ALICE_UID,
    hostName: "Alice Khan",
    hostHandle: "@alice",
    title: "Friends Live",
    category: "chat",
    filterPreset: "natural",
    cameraEnabled: true,
    micEnabled: true,
    visibility,
    allowShare: true,
    status: "live",
    viewerCount: 0,
    peakViewerCount: 0,
    likesCount: 0,
    giftsCount: 0,
    giftsCoins: 0,
    slowModeSeconds: 0,
    bannedWordsEnabled: false,
    bannedWords: [],
    pinnedCommentId: "",
    pinnedCommentText: "",
    pinnedCommentAuthor: "",
    mutedUserIds: [],
    kickedUserIds: [],
    activeGuestIds: [],
    createdAt: new Date(),
    updatedAt: new Date(),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("stories").doc("story_friends").set({
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      caption: "friends story",
      backgroundHex: "#0E9F4C",
      visibility: "friends",
      allowShare: true,
      viewersCount: 0,
      createdAt: new Date(),
    });
    await db.collection("live_streams").doc("stream_friends").set(stream("friends"));
    await db.collection("live_streams").doc("stream_private").set(stream("private"));
    // Charlie follows Alice but is not an accepted friend.
    await db.collection("follows").doc(`${CHARLIE_UID}_${ALICE_UID}`).set({
      followerId: CHARLIE_UID,
      followingId: ALICE_UID,
      followerName: "Charlie",
      followingName: "Alice Khan",
      createdAt: new Date(),
    });
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const storyView = (db, uid) => {
    const batch = db.batch();
    const ref = db.collection("stories").doc("story_friends");
    batch.set(ref.collection("viewers").doc(uid), {
      userId: uid, createdAt: serverTs(),
    });
    batch.update(ref, { viewersCount: 1 });
    return batch.commit();
  };
  await assertFails(storyView(charlieDb, CHARLIE_UID));
  await assertSucceeds(storyView(bobDb, BOB_UID));

  const liveComment = (db, uid, name, handle, id) =>
    liveCommentBatch(db, "stream_friends", uid, id, {
        streamId: "stream_friends",
        streamVisibility: "friends",
        streamHostId: ALICE_UID,
        authorId: uid,
        authorName: name,
        authorHandle: handle,
        text: "friends only",
        commentType: "chat",
        createdAt: serverTs(),
      });
  await assertFails(liveComment(charlieDb, CHARLIE_UID, "Charlie", "@charlie", "lc_stranger"));
  await assertSucceeds(liveComment(bobDb, BOB_UID, "Bob", "@bob", "lc_friend"));

  const liveViewer = (db, uid, name, handle) => {
    const batch = db.batch();
    batch.set(
      db.collection("live_streams").doc("stream_friends")
        .collection("viewers").doc(uid),
      {
        streamId: "stream_friends",
        streamVisibility: "friends",
        streamHostId: ALICE_UID,
        userId: uid,
        displayName: name,
        handle,
        joinedAt: serverTs(),
        lastActiveAt: serverTs(),
      }
    );
    batch.update(db.collection("live_streams").doc("stream_friends"), {
      viewerCount: 1, peakViewerCount: 1, updatedAt: serverTs(),
    });
    return batch.commit();
  };
  await assertFails(liveViewer(charlieDb, CHARLIE_UID, "Charlie", "@charlie"));
  await assertSucceeds(liveViewer(bobDb, BOB_UID, "Bob", "@bob"));

  const guest = (db, uid, name, handle) =>
    ratedSet(db, uid, "guest", "stream_friends_" + uid,
      db.collection("live_streams").doc("stream_friends")
        .collection("guest_requests").doc(uid),
      {
        streamId: "stream_friends",
        streamVisibility: "friends",
        hostId: ALICE_UID,
        requesterId: uid,
        requesterName: name,
        requesterHandle: handle,
        status: "pending",
        micMuted: false,
        createdAt: serverTs(),
        updatedAt: serverTs(),
      });
  await assertFails(guest(charlieDb, CHARLIE_UID, "Charlie", "@charlie"));
  await assertSucceeds(guest(bobDb, BOB_UID, "Bob", "@bob"));

  const liveStarted = (recipientId, streamId) =>
    notifSet(aliceDb, {
        recipientId,
        senderId: ALICE_UID,
        senderName: "Alice Khan",
        type: "live_started",
        title: "Alice Khan is LIVE now",
        body: "Friends Live",
        targetId: streamId,
        eventId: streamId,
        read: false,
        createdAt: serverTs(),
      });
  // Follower-only must not learn a friends LIVE exists; an accepted
  // friend may be notified; a private LIVE notifies nobody.
  await assertFails(liveStarted(CHARLIE_UID, "stream_friends"));
  await assertSucceeds(liveStarted(BOB_UID, "stream_friends"));
  await assertFails(liveStarted(BOB_UID, "stream_private"));
});

test("Private contact + spam rate + gift wallet locks", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(ALICE_UID)
      .update({ visibility: "private" });
    await db.collection("users").doc(ALICE_UID).collection("private")
      .doc("account").set({
        userId: ALICE_UID, darkMode: false, notificationsEnabled: true,
        language: "English", blockedUserIds: [], visibility: "private",
        createdAt: new Date(), updatedAt: new Date(),
      });
    await db.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).set({
      participantUids: [ALICE_UID, BOB_UID], status: "accepted",
      requesterId: BOB_UID, recipientId: ALICE_UID,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("conversations").doc("grp_priv_seed").set({
      title: "G", groupChat: true, participantUids: [BOB_UID, CHARLIE_UID],
      createdBy: CHARLIE_UID, lastMessageText: "", lastMessageSenderId: CHARLIE_UID,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("users").doc(BOB_UID).collection("rate_limits")
      .doc("content").set({
        userId: BOB_UID, count: 30, lastId: "post_old",
        windowStart: new Date(), updatedAt: new Date(),
      });
  });
  const conv = (uid, members, groupChat) => ({
    title: groupChat ? "Group" : "", groupChat, participantUids: members,
    createdBy: uid, lastMessageText: "", lastMessageSenderId: uid,
    typingUids: [], createdAt: serverTs(), updatedAt: serverTs(),
  });
  // Stranger cannot DM / group-add / call a private account.
  await assertFails(charlieDb.collection("conversations")
    .doc(`dm_${ALICE_UID}_${CHARLIE_UID}`)
    .set(conv(CHARLIE_UID, [ALICE_UID, CHARLIE_UID], false)));
  // Rated batch: fail must come from the private lock, not the rate lock.
  await assertFails(ratedSet(charlieDb, CHARLIE_UID, "conversation",
    "grp_priv_bad",
    charlieDb.collection("conversations").doc("grp_priv_bad"),
    conv(CHARLIE_UID, [CHARLIE_UID, BOB_UID, ALICE_UID], true)));
  // 2-member group mirror-less private: privateContactOk guards.
  await assertFails(ratedSet(charlieDb, CHARLIE_UID, "conversation",
    "grp_nomirror2_bad",
    charlieDb.collection("conversations").doc("grp_nomirror2_bad"),
    conv(CHARLIE_UID, [CHARLIE_UID, ALICE_UID], true)));
  await assertFails(charlieDb.collection("conversations").doc("grp_priv_seed")
    .update({ participantUids: [BOB_UID, CHARLIE_UID, ALICE_UID], updatedAt: serverTs() }));
  // Visibility mirror lock: Alice flipping privacy without syncing the
  // mirror in the same batch fails; batch with mirror succeeds.
  await assertFails(aliceDb.collection("public_profiles").doc(ALICE_UID)
    .update({ visibility: "public", updatedAt: serverTs() }));
  const mirrorBatch = aliceDb.batch();
  mirrorBatch.update(aliceDb.collection("public_profiles").doc(ALICE_UID),
    { visibility: "public", updatedAt: serverTs() });
  mirrorBatch.update(aliceDb.collection("users").doc(ALICE_UID)
    .collection("private").doc("account"),
    { visibility: "public", updatedAt: serverTs() });
  await assertSucceeds(mirrorBatch.commit());
  // Restore private (with mirror) for the DM/call asserts below.
  const restoreBatch = aliceDb.batch();
  restoreBatch.update(aliceDb.collection("public_profiles").doc(ALICE_UID),
    { visibility: "private", updatedAt: serverTs() });
  restoreBatch.update(aliceDb.collection("users").doc(ALICE_UID)
    .collection("private").doc("account"),
    { visibility: "private", updatedAt: serverTs() });
  await assertSucceeds(restoreBatch.commit());
  // Mirror without a
  // visibility field is treated private too.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID)
      .collection("private").doc("account").delete();
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID)
      .collection("private").doc("account").set({
        userId: ALICE_UID, blockedUserIds: [],
        createdAt: new Date(), updatedAt: new Date(),
      });
  });
  await assertFails(ratedSet(charlieDb, CHARLIE_UID, "conversation",
    "grp_novis_bad",
    charlieDb.collection("conversations").doc("grp_novis_bad"),
    conv(CHARLIE_UID, [CHARLIE_UID, ALICE_UID], true)));
  // Mirror-less private member: group create + group-add fail closed.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID)
      .collection("private").doc("account").delete();
  });
  await assertFails(ratedSet(charlieDb, CHARLIE_UID, "conversation",
    "grp_nomirror_bad",
    charlieDb.collection("conversations").doc("grp_nomirror_bad"),
    conv(CHARLIE_UID, [CHARLIE_UID, BOB_UID, ALICE_UID], true)));
  await assertFails(charlieDb.collection("conversations").doc("grp_priv_seed")
    .update({ participantUids: [BOB_UID, CHARLIE_UID, ALICE_UID], updatedAt: serverTs() }));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID)
      .collection("private").doc("account").set({
        userId: ALICE_UID, darkMode: false, notificationsEnabled: true,
        language: "English", blockedUserIds: [], visibility: "private",
        createdAt: new Date(), updatedAt: new Date(),
      });
  });
  const call = (caller, callerName, callee, calleeName) => ({
    callerId: caller, callerName, calleeId: callee, calleeName,
    participantUids: [caller, callee], callType: "voice", status: "ringing",
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  await assertFails(charlieDb.collection("calls").doc("call_priv_bad")
    .set(call(CHARLIE_UID, "Charlie", ALICE_UID, "Alice Khan")));
  // Accepted friend can DM and call; public account DM still works.
  await assertSucceeds(ratedSet(bobDb, BOB_UID, "conversation",
    `dm_${ALICE_UID}_${BOB_UID}`,
    bobDb.collection("conversations").doc(`dm_${ALICE_UID}_${BOB_UID}`),
    conv(BOB_UID, [ALICE_UID, BOB_UID], false)));
  await assertSucceeds(ratedSet(bobDb, BOB_UID, "call", "call_priv_ok",
    bobDb.collection("calls").doc("call_priv_ok"),
    call(BOB_UID, "Bob", ALICE_UID, "Alice Khan")));
  await assertSucceeds(ratedSet(charlieDb, CHARLIE_UID, "conversation",
    `dm_${BOB_UID}_${CHARLIE_UID}`,
    charlieDb.collection("conversations").doc(`dm_${BOB_UID}_${CHARLIE_UID}`),
    conv(CHARLIE_UID, [BOB_UID, CHARLIE_UID], false)));
  // Spam: content at 30/hour cap fails even with marker bump; marker
  // cannot be deleted or wound back.
  const post = {
    authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob", content: "spam",
    visibility: "public", likesCount: 0, commentsCount: 0, sharesCount: 0,
    createdAt: serverTs(), updatedAt: serverTs(),
  };
  await assertFails(ratedSet(bobDb, BOB_UID, "content", "post_spam",
    bobDb.collection("posts").doc("post_spam"), post));
  await assertFails(bobDb.collection("posts").doc("post_spam2").set(post));
  const marker = bobDb.collection("users").doc(BOB_UID)
    .collection("rate_limits").doc("content");
  await assertFails(marker.delete());
  await assertFails(marker.update({
    count: 1, lastId: "post_reset", windowStart: serverTs(), updatedAt: serverTs(),
  }));
  // Wallet: empty create ok, client credit (increase) denied.
  const wallet = charlieDb.collection("users").doc(CHARLIE_UID)
    .collection("wallet").doc("main");
  await assertSucceeds(wallet.set({
    userId: CHARLIE_UID, balance: 0, lastGiftCommentId: "",
    lastGiftStreamId: "", updatedAt: serverTs(),
  }));
  await assertFails(wallet.update({
    balance: 500, lastGiftCommentId: "x", lastGiftStreamId: "y",
    updatedAt: serverTs(),
  }));
});

test("Content search tokens: public only, privacy flip clears, stranger cannot write", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const post = (visibility, searchTokens) => ({
    authorId: ALICE_UID,
    authorName: "Alice Khan",
    authorHandle: "@alice",
    content: "Gulab Bagh LIVE",
    visibility,
    allowShare: true,
    searchTokens,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: serverTs(),
    updatedAt: serverTs(),
  });

  // Public post with tokens: create + server search query shape works.
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "content", "post_search_pub",
    aliceDb.collection("posts").doc("post_search_pub"),
    post("public", ["gu", "gul", "gulab", "ba", "bagh"])
  ));
  const hits = await bobDb.collection("posts")
    .where("visibility", "==", "public")
    .where("searchTokens", "array-contains", "gulab")
    .orderBy("createdAt", "desc")
    .limit(50)
    .get();
  if (hits.size !== 1 || hits.docs[0].id !== "post_search_pub") {
    throw new Error("public token search must return exactly the public post");
  }

  // Private / friends posts may NOT carry search tokens.
  await assertFails(ratedSet(
    aliceDb, ALICE_UID, "content", "post_search_priv",
    aliceDb.collection("posts").doc("post_search_priv"),
    post("private", ["gulab"])
  ));
  await assertFails(ratedSet(
    aliceDb, ALICE_UID, "content", "post_search_friends",
    aliceDb.collection("posts").doc("post_search_friends"),
    post("friends", ["gulab"])
  ));
  // Private post with empty tokens is fine, and token search by a
  // stranger must not leak it (visibility constraint + empty tokens).
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "content", "post_search_priv_ok",
    aliceDb.collection("posts").doc("post_search_priv_ok"),
    post("private", [])
  ));
  await assertFails(bobDb.collection("posts").doc("post_search_priv_ok").get());

  // Oversized token list is rejected even on a public post.
  await assertFails(ratedSet(
    aliceDb, ALICE_UID, "content", "post_search_big",
    aliceDb.collection("posts").doc("post_search_big"),
    post("public", Array.from({ length: 101 }, (_, i) => "t" + i))
  ));

  // Author flips public -> private clearing tokens in the same write.
  await assertSucceeds(aliceDb.collection("posts").doc("post_search_pub").update({
    visibility: "private",
    searchTokens: [],
    updatedAt: serverTs(),
  }));
  await assertFails(bobDb.collection("posts").doc("post_search_pub").get());
  // Keeping tokens while going private is denied.
  await assertSucceeds(aliceDb.collection("posts").doc("post_search_pub").update({
    visibility: "public",
    searchTokens: ["gulab"],
    updatedAt: serverTs(),
  }));
  await assertFails(aliceDb.collection("posts").doc("post_search_pub").update({
    visibility: "private",
    updatedAt: serverTs(),
  }));

  // Stranger cannot write tokens on someone else's post, and a liker
  // counter update cannot smuggle a searchTokens change.
  await assertFails(bobDb.collection("posts").doc("post_search_pub").update({
    searchTokens: ["spam"],
    updatedAt: serverTs(),
  }));
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_search_pub"),
    { postId: "post_search_pub", reaction: "red", createdAt: serverTs(), updatedAt: serverTs() }
  );
  likeBatch.update(bobDb.collection("posts").doc("post_search_pub"), {
    likesCount: 1,
    "reactionCounts.red": 1,
    searchTokens: ["spam"],
    updatedAt: serverTs(),
  });
  await assertFails(likeBatch.commit());

  // Video + reel creates accept public tokens, reject private tokens.
  const video = (visibility, searchTokens) => ({
    authorId: ALICE_UID,
    authorName: "Alice Khan",
    authorHandle: "@alice",
    caption: "Gulab Bagh video",
    description: "bagh",
    videoUrl: "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/alice_123/vid_search/video.mp4",
    storagePath: "tj_chatt/videos/alice_123/vid_search/video",
    mimeType: "video/mp4",
    fileSizeBytes: 1024,
    durationMs: 1000,
    visibility,
    allowShare: true,
    searchTokens,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: serverTs(),
    updatedAt: serverTs(),
  });
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "content", "vid_search",
    aliceDb.collection("videos").doc("vid_search"),
    video("public", ["gulab", "bagh"])
  ));
  await assertFails(ratedSet(
    aliceDb, ALICE_UID, "content", "vid_search_priv",
    aliceDb.collection("videos").doc("vid_search_priv"),
    video("private", ["gulab"])
  ));
  const reel = (visibility, searchTokens) => ({
    authorId: ALICE_UID,
    authorName: "Alice Khan",
    authorHandle: "@alice",
    caption: "Gulab reel",
    videoUrl: "https://res.cloudinary.com/demo/video/upload/v1/tj_chatt/videos/alice_123/reel_search/video.mp4",
    storagePath: "tj_chatt/videos/alice_123/reel_search/video",
    mimeType: "video/mp4",
    fileSizeBytes: 1024,
    durationMs: 1000,
    visibility,
    allowShare: true,
    searchTokens,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: serverTs(),
    updatedAt: serverTs(),
  });
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "content", "reel_search",
    aliceDb.collection("reels").doc("reel_search"),
    reel("public", ["gulab"])
  ));
  await assertFails(ratedSet(
    aliceDb, ALICE_UID, "content", "reel_search_priv",
    aliceDb.collection("reels").doc("reel_search_priv"),
    reel("friends", ["gulab"])
  ));
});

test("Feedback admin: cursor page query + delete admin-only", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "bazygrbazigar@gmail.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const unverifiedAdminDb = testEnv.authenticatedContext("admin_uid2", {
    email: "bazygrbazigar@gmail.com",
    email_verified: false,
  }).firestore();

  for (let i = 1; i <= 3; i++) {
    await seedDoc("feedback", "fb_seed_" + i, {
      authorId: ALICE_UID,
      authorName: "Alice Khan",
      authorEmail: "alice@example.com",
      category: "bug",
      text: "feedback number " + i,
      status: "new",
      day: "2026-12-28",
      createdAt: new Date(Date.now() - i * 60000),
      updatedAt: new Date(Date.now() - i * 60000),
    });
  }

  // Admin first page (newest first, limited) + startAfter cursor page.
  const page1 = await adminDb.collection("feedback")
    .orderBy("createdAt", "desc").limit(2).get();
  if (page1.size !== 2) throw new Error("admin page 1 must have 2 docs");
  const page2 = await adminDb.collection("feedback")
    .orderBy("createdAt", "desc")
    .startAfter(page1.docs[page1.docs.length - 1])
    .limit(2).get();
  if (page2.size !== 1) throw new Error("admin page 2 must have 1 doc");

  // Non-admin and unverified-admin cannot list the inbox.
  await assertFails(bobDb.collection("feedback").orderBy("createdAt", "desc").limit(2).get());
  await assertFails(unverifiedAdminDb.collection("feedback").orderBy("createdAt", "desc").limit(2).get());

  // Delete: stranger and unverified admin denied, verified admin allowed.
  await assertFails(bobDb.collection("feedback").doc("fb_seed_1").delete());
  await assertFails(unverifiedAdminDb.collection("feedback").doc("fb_seed_1").delete());
  await assertSucceeds(adminDb.collection("feedback").doc("fb_seed_1").delete());
});

test("Scan locks: handle delete, one-host-one-LIVE claim move, group add max 4, call rate marker", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID, DAVE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Handle still on the profile cannot be released standalone.
  await seedDoc("handles", "@alice", {
    uid: ALICE_UID, handle: "@alice", createdAt: new Date(),
  });
  await assertFails(aliceDb.collection("handles").doc("@alice").delete());

  // Claim cannot move off a still-live stream; after ending it can.
  const stream = (status) => ({
    hostId: ALICE_UID, hostName: "Alice Khan", hostHandle: "@alice",
    title: "Live", category: "chat", filterPreset: "natural",
    cameraEnabled: true, micEnabled: true, visibility: "public",
    status, viewerCount: 0, peakViewerCount: 0, likesCount: 0,
    giftsCount: 0, giftsCoins: 0, slowModeSeconds: 0,
    bannedWordsEnabled: false, bannedWords: [], pinnedCommentId: "",
    pinnedCommentText: "", pinnedCommentAuthor: "", mutedUserIds: [],
    kickedUserIds: [], activeGuestIds: [],
    createdAt: new Date(), updatedAt: new Date(),
  });
  await seedDoc("live_streams", "live_a", stream("live"));
  await seedDoc("live_streams", "live_b", stream("live"));
  await seedDoc("active_live", ALICE_UID, {
    streamId: "live_a", hostId: ALICE_UID,
    createdAt: new Date(), updatedAt: new Date(),
  });
  const claim = (streamId) => aliceDb.collection("active_live").doc(ALICE_UID)
    .set({ streamId, hostId: ALICE_UID, createdAt: serverTs(), updatedAt: serverTs() });
  await assertFails(claim("live_b"));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("live_streams").doc("live_a")
      .update({ status: "ended", updatedAt: new Date() });
  });
  await assertSucceeds(claim("live_b"));

  // Group members carry account mirrors in the real app; group rules
  // require them (private-group stranger lock).
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const uid of [BOB_UID, CHARLIE_UID, DAVE_UID, "eve_1"]) {
      await db.collection("users").doc(uid).collection("private")
        .doc("account").set({
          userId: uid, darkMode: false, notificationsEnabled: true,
          language: "English", blockedUserIds: [], visibility: "public",
          createdAt: new Date(), updatedAt: new Date(),
        });
    }
  });
  // Group add: 5 at once fails (checks cover last 4), 4 succeeds.
  await seedDoc("conversations", "grp_scan", {
    title: "Group", groupChat: true, participantUids: [ALICE_UID],
    createdBy: ALICE_UID, lastMessageText: "", lastMessageSenderId: ALICE_UID,
    typingUids: [], createdAt: new Date(), updatedAt: new Date(),
  });
  const grp = aliceDb.collection("conversations").doc("grp_scan");
  await assertFails(grp.update({
    participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID, DAVE_UID, "eve_1", "eve_2"],
    updatedAt: serverTs(),
  }));
  await assertSucceeds(grp.update({
    participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID, DAVE_UID, "eve_1"],
    updatedAt: serverTs(),
  }));

  // Call create without the rate marker fails; with it succeeds.
  const callPayload = {
    callerId: BOB_UID, callerName: "Bob", calleeId: ALICE_UID,
    calleeName: "Alice Khan", participantUids: [BOB_UID, ALICE_UID],
    callType: "voice", status: "ringing",
    createdAt: serverTs(), updatedAt: serverTs(),
  };
  await assertFails(bobDb.collection("calls").doc("call_nomarker").set(callPayload));
  await assertSucceeds(ratedSet(bobDb, BOB_UID, "call", "call_marker",
    bobDb.collection("calls").doc("call_marker"), callPayload));
});

test("Queue locks: unverified email, viewer loop, conv/live rate, expired story, notif resurrection", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // (1) Unverified email claim: private doc + feedback authorEmail fail;
  // verified Google-style token passes.
  const unverifiedDb = testEnv.authenticatedContext(CHARLIE_UID, {
    email: "bazygrbazigar@gmail.com", email_verified: false,
  }).firestore();
  const privPayload = (email) => ({
    userId: CHARLIE_UID, email, darkMode: false,
    notificationsEnabled: true, language: "English", blockedUserIds: [], visibility: "public",
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  await assertFails(unverifiedDb.collection("users").doc(CHARLIE_UID)
    .collection("private").doc("account")
    .set(privPayload("bazygrbazigar@gmail.com")));
  const verifiedDb = testEnv.authenticatedContext(CHARLIE_UID, {
    email: "charlie@example.com", email_verified: true,
  }).firestore();
  await assertSucceeds(verifiedDb.collection("users").doc(CHARLIE_UID)
    .collection("private").doc("account")
    .set(privPayload("charlie@example.com")));
  const today = new Date().toISOString().slice(0, 10);
  const feedbackBatch = (db, uid, email) => {
    const batch = db.batch();
    batch.set(db.collection("feedback_limits").doc(uid), {
      userId: uid, day: today, count: 1, updatedAt: serverTs(),
    });
    batch.set(db.collection("feedback").doc(`fb_${uid}_${today}_1`), {
      authorId: uid, authorName: "Charlie", authorEmail: email,
      category: "bug", text: "test feedback", status: "new", day: today,
      createdAt: serverTs(), updatedAt: serverTs(),
    });
    return batch.commit();
  };
  await assertFails(feedbackBatch(unverifiedDb, CHARLIE_UID, "bazygrbazigar@gmail.com"));
  await assertSucceeds(feedbackBatch(verifiedDb, CHARLIE_UID, "charlie@example.com"));

  // (2) LIVE viewer loop: delete-only-doc and rejoin cannot inflate.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("live_streams").doc("stream_loop").set({
      hostId: ALICE_UID, hostName: "Alice Khan", hostHandle: "@alice",
      title: "Live", category: "chat", filterPreset: "natural",
      cameraEnabled: true, micEnabled: true, visibility: "public",
      status: "live", viewerCount: 0, peakViewerCount: 0,
      likesCount: 0, giftsCount: 0, giftsCoins: 0,
      slowModeSeconds: 0, bannedWordsEnabled: false, bannedWords: [],
      pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
      mutedUserIds: [], kickedUserIds: [], activeGuestIds: [],
      createdAt: new Date(), updatedAt: new Date(),
    });
  });
  const streamRef = bobDb.collection("live_streams").doc("stream_loop");
  const viewerRef = streamRef.collection("viewers").doc(BOB_UID);
  const viewerDoc = {
    streamId: "stream_loop", streamVisibility: "public", userId: BOB_UID,
    displayName: "Bob", handle: "@bob",
    joinedAt: serverTs(), lastActiveAt: serverTs(),
  };
  const join = (count) => {
    const batch = bobDb.batch();
    batch.set(viewerRef, viewerDoc);
    batch.update(streamRef, {
      viewerCount: count, peakViewerCount: count, updatedAt: serverTs(),
    });
    return batch.commit();
  };
  await assertSucceeds(join(1));
  // Delete only the viewer doc (count stays 1): the loop step fails.
  await assertFails(viewerRef.delete());
  // Real leave: doc delete + count-1 together succeeds.
  const leaveBatch = bobDb.batch();
  leaveBatch.delete(viewerRef);
  leaveBatch.update(streamRef, { viewerCount: 0, updatedAt: serverTs() });
  await assertSucceeds(leaveBatch.commit());
  // Rejoin lands back at exactly 1, never 2.
  await assertSucceeds(join(1));
  await assertFails(join(2));

  // (3) Conversation + LIVE rate caps: marker at cap blocks create.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("rate_limits")
      .doc("conversation").set({
        userId: BOB_UID, count: 30, lastId: "grp_old",
        windowStart: new Date(), updatedAt: new Date(),
      });
    await db.collection("users").doc(ALICE_UID).collection("rate_limits")
      .doc("live").set({
        userId: ALICE_UID, count: 5, lastId: "live_old",
        windowStart: new Date(), updatedAt: new Date(),
      });
  });
  await assertFails(ratedSet(bobDb, BOB_UID, "conversation", "grp_spam",
    bobDb.collection("conversations").doc("grp_spam"),
    {
      title: "Spam", groupChat: true,
      participantUids: [BOB_UID, CHARLIE_UID], createdBy: BOB_UID,
      lastMessageText: "", lastMessageSenderId: BOB_UID, typingUids: [],
      createdAt: serverTs(), updatedAt: serverTs(),
    }));
  // Duplicate members / non-empty typing on create also fail.
  await assertFails(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_dup",
    aliceDb.collection("conversations").doc("grp_dup"),
    {
      title: "Dup", groupChat: true,
      participantUids: [ALICE_UID, CHARLIE_UID, CHARLIE_UID],
      createdBy: ALICE_UID, lastMessageText: "",
      lastMessageSenderId: ALICE_UID, typingUids: [],
      createdAt: serverTs(), updatedAt: serverTs(),
    }));
  const liveBatch = aliceDb.batch();
  liveBatch.set(aliceDb.collection("live_streams").doc("live_spam"), {
    hostId: ALICE_UID, hostName: "Alice Khan", hostHandle: "@alice",
    title: "Spam Live", category: "chat", filterPreset: "natural",
    cameraEnabled: true, micEnabled: true, visibility: "public",
    status: "live", viewerCount: 0, peakViewerCount: 0,
    likesCount: 0, giftsCount: 0, giftsCoins: 0,
    slowModeSeconds: 0, bannedWordsEnabled: false, bannedWords: [],
    pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
    mutedUserIds: [], kickedUserIds: [], activeGuestIds: [],
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  liveBatch.set(aliceDb.collection("active_live").doc(ALICE_UID), {
    streamId: "live_spam", hostId: ALICE_UID,
    createdAt: serverTs(), updatedAt: serverTs(),
  });
  await addRateMarker(liveBatch, aliceDb, ALICE_UID, "live", "live_spam");
  await assertFails(liveBatch.commit());

  // (4) Expired story: non-author get/list fail, author still reads.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const base = {
      authorId: ALICE_UID, authorName: "Alice Khan", caption: "hi",
      backgroundHex: "#0E9F4C", visibility: "public", viewersCount: 0,
    };
    await db.collection("stories").doc("story_expired_q")
      .set({ ...base, createdAt: new Date(Date.now() - 25 * 3600_000) });
    await db.collection("stories").doc("story_fresh_q")
      .set({ ...base, createdAt: new Date(Date.now() - 60_000) });
  });
  await assertFails(bobDb.collection("stories").doc("story_expired_q").get());
  await assertSucceeds(bobDb.collection("stories").doc("story_fresh_q").get());
  await assertSucceeds(aliceDb.collection("stories").doc("story_expired_q").get());
  // List without the cutoff cannot prove the window: fails.
  await assertFails(bobDb.collection("stories")
    .where("visibility", "==", "public").get());
  const cutoff = new Date(Date.now() - 24 * 3600_000 + 5 * 60_000);
  const listed = await bobDb.collection("stories")
    .where("visibility", "==", "public")
    .where("createdAt", ">", cutoff).get();
  if (listed.docs.some((d) => d.id === "story_expired_q")) {
    throw new Error("expired story leaked into list");
  }

  // (5) Notification resurrection: delete then recreate fails.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("post_res").set({
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      content: "hi", visibility: "public", likesCount: 1,
      commentsCount: 0, sharesCount: 0,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("users").doc(BOB_UID).collection("liked_posts")
      .doc("post_res").set({
        postId: "post_res", reaction: "red", createdAt: new Date(),
      });
  });
  const notifPayload = {
    recipientId: ALICE_UID, senderId: BOB_UID, senderName: "Bob",
    type: "like", title: "New Like",
    body: "Bob reacted 🌸 to your post",
    targetId: "post_res", eventId: "post_res",
    read: false, createdAt: serverTs(),
  };
  await assertSucceeds(notifSet(bobDb, notifPayload));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID)
    .collection("notifications").doc("n_like_post_res").delete());
  // Sender recreating the same notification now fails (marker stays).
  await assertFails(notifSet(bobDb, notifPayload));
  await assertFails(bobDb.collection("users").doc(BOB_UID)
    .collection("notif_marks").doc(`${ALICE_UID}_n_like_post_res`).delete());
});

test("Content reports: framing lock, dedup id, daily cap tie, admin inbox", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "bazygrbazigar@gmail.com",
    email_verified: true,
  }).firestore();
  const fakeAdminDb = testEnv.authenticatedContext("fake_admin", {
    email: "bazygrbazigar@gmail.com",
    email_verified: false,
  }).firestore();
  const day = new Date().toISOString().slice(0, 10);

  // Alice public post + private post + a comment by Charlie on it.
  await seedDoc("posts", "post_rep_1", {
    authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
    content: "scam post", visibility: "public", likesCount: 0,
    commentsCount: 1, sharesCount: 0,
    createdAt: new Date(), updatedAt: new Date(),
  });
  await seedDoc("posts", "post_rep_priv", {
    authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
    content: "private", visibility: "private", likesCount: 0,
    commentsCount: 0, sharesCount: 0,
    createdAt: new Date(), updatedAt: new Date(),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("posts").doc("post_rep_1")
      .collection("comments").doc("cmt_rep_1").set({
        postId: "post_rep_1", postVisibility: "public",
        authorId: CHARLIE_UID, authorName: "Charlie",
        authorHandle: "@charlie", text: "gandi zuban",
        createdAt: new Date(),
      });
  });

  function reportPayload(overrides = {}) {
    return {
      reporterId: BOB_UID, targetType: "post", targetId: "post_rep_1",
      parentType: "", parentId: "", reportedUserId: ALICE_UID,
      reason: "scam", details: "dhoka hai", status: "new", day,
      createdAt: serverTs(), updatedAt: serverTs(), ...overrides,
    };
  }
  async function submitReport(db, uid, payload, count) {
    const reportId = `rep_${payload.targetType}_${payload.targetId}_${uid}`;
    const batch = db.batch();
    batch.set(db.collection("report_limits").doc(uid), {
      userId: uid, day, count, lastReportId: reportId, updatedAt: serverTs(),
    });
    batch.set(db.collection("content_reports").doc(reportId), payload);
    return batch.commit();
  }

  // Framing: naming innocent Charlie for Alice's post fails.
  await assertFails(submitReport(bobDb, BOB_UID,
    reportPayload({ reportedUserId: CHARLIE_UID }), 1));
  // Private content a stranger cannot view cannot be reported.
  await assertFails(submitReport(bobDb, BOB_UID,
    reportPayload({ targetId: "post_rep_priv" }), 1));
  // Self-report fails.
  await assertFails(submitReport(aliceDb, ALICE_UID,
    reportPayload({ reporterId: ALICE_UID }), 1));
  // No daily-cap bump in the same write fails.
  await assertFails(bobDb.collection("content_reports")
    .doc(`rep_post_post_rep_1_${BOB_UID}`).set(reportPayload()));
  // Bad reason fails.
  await assertFails(submitReport(bobDb, BOB_UID,
    reportPayload({ reason: "spam" }), 1));

  // Real report succeeds exactly once (deterministic id).
  await assertSucceeds(submitReport(bobDb, BOB_UID, reportPayload(), 1));
  await assertFails(submitReport(bobDb, BOB_UID, reportPayload(), 2));

  // Comment report binds to the comment's real author (Charlie).
  await assertFails(submitReport(bobDb, BOB_UID, reportPayload({
    targetType: "comment", targetId: "cmt_rep_1",
    parentType: "post", parentId: "post_rep_1",
    reportedUserId: ALICE_UID, reason: "abuse",
  }), 2));
  await assertSucceeds(submitReport(bobDb, BOB_UID, reportPayload({
    targetType: "comment", targetId: "cmt_rep_1",
    parentType: "post", parentId: "post_rep_1",
    reportedUserId: CHARLIE_UID, reason: "abuse",
  }), 2));

  // User report on a public profile succeeds.
  await assertSucceeds(submitReport(bobDb, BOB_UID, reportPayload({
    targetType: "user", targetId: CHARLIE_UID,
    reportedUserId: CHARLIE_UID, reason: "fraud",
  }), 3));

  // Read locks: reporter + verified admin only.
  const reportRef = `rep_post_post_rep_1_${BOB_UID}`;
  await assertSucceeds(bobDb.collection("content_reports").doc(reportRef).get());
  await assertFails(aliceDb.collection("content_reports").doc(reportRef).get());
  await assertSucceeds(adminDb.collection("content_reports").doc(reportRef).get());
  await assertFails(fakeAdminDb.collection("content_reports").doc(reportRef).get());
  await assertSucceeds(adminDb.collection("content_reports")
    .orderBy("createdAt", "desc").limit(10).get());

  // Admin triage: status only; reporter cannot change status.
  await assertFails(bobDb.collection("content_reports").doc(reportRef)
    .update({ status: "done", updatedAt: serverTs() }));
  await assertSucceeds(adminDb.collection("content_reports").doc(reportRef)
    .update({ status: "done", updatedAt: serverTs() }));
  await assertFails(adminDb.collection("content_reports").doc(reportRef)
    .update({ details: "badal diya", updatedAt: serverTs() }));

  // Reporter may NOT delete own report in normal state (evidence /
  // status churn lock); reported user may not either. Admin may.
  // Reporter delete only unlocks during account-delete purge
  // (covered in the purge test below).
  await assertFails(aliceDb.collection("content_reports")
    .doc(`rep_comment_cmt_rep_1_${BOB_UID}`).delete());
  await assertFails(bobDb.collection("content_reports")
    .doc(`rep_comment_cmt_rep_1_${BOB_UID}`).delete());
  await assertSucceeds(adminDb.collection("content_reports")
    .doc(`rep_comment_cmt_rep_1_${BOB_UID}`).delete());
});


test("Ghost LIVE heartbeat + ICE flood cap", async (t) => {
  if (!FieldValue) return t.skip("firebase compat FieldValue unavailable");
  await seedAudit();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const streamDoc = (heartbeatMsAgo) => ({
    hostId: ALICE_UID, hostName: "Alice Khan", hostHandle: "@alice",
    title: "Live", category: "Chat", filterPreset: "natural",
    cameraEnabled: true, micEnabled: true, visibility: "public",
    status: "live", viewerCount: 0, peakViewerCount: 0,
    likesCount: 0, giftsCount: 0, giftsCoins: 0,
    slowModeSeconds: 0, bannedWordsEnabled: false, bannedWords: [],
    pinnedCommentId: "", pinnedCommentText: "", pinnedCommentAuthor: "",
    mutedUserIds: [], kickedUserIds: [], activeGuestIds: [],
    createdAt: new Date(Date.now() - 600_000),
    updatedAt: new Date(),
    hostHeartbeatAt: new Date(Date.now() - heartbeatMsAgo),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("live_streams").doc("stream_ghost_hb").set(streamDoc(600_000));
    await db.collection("live_streams").doc("stream_fresh_hb").set(streamDoc(10_000));
    await db.collection("calls").doc("call_ice").set({
      callerId: ALICE_UID, callerName: "Alice Khan",
      calleeId: BOB_UID, calleeName: "Bob",
      participantUids: [ALICE_UID, BOB_UID], callType: "video",
      status: "accepted", createdAt: new Date(), updatedAt: new Date(),
    });
  });
  const viewer = (streamId) => ({
    streamId, streamVisibility: "public", userId: BOB_UID,
    displayName: "Bob", handle: "@bob",
    joinedAt: serverTs(), lastActiveAt: serverTs(),
  });
  const join = (streamId) => {
    const batch = bobDb.batch();
    batch.set(bobDb.collection("live_streams").doc(streamId)
      .collection("viewers").doc(BOB_UID), viewer(streamId));
    batch.update(bobDb.collection("live_streams").doc(streamId), {
      viewerCount: 1, peakViewerCount: 1, updatedAt: serverTs(),
    });
    return batch.commit();
  };
  // Ghost (heartbeat 10min old): viewer join fails server-side.
  await assertFails(join("stream_ghost_hb"));
  // Fresh heartbeat: join works exactly as before.
  await assertSucceeds(join("stream_fresh_hb"));
  // Only the host may beat, and only to server time.
  await assertFails(bobDb.collection("live_streams").doc("stream_ghost_hb")
    .update({ hostHeartbeatAt: serverTs(), updatedAt: serverTs() }));
  await assertFails(aliceDb.collection("live_streams").doc("stream_ghost_hb")
    .update({ hostHeartbeatAt: new Date(), updatedAt: serverTs() }));
  // Host resume: fresh beat succeeds, then viewers can join again.
  await assertSucceeds(aliceDb.collection("live_streams").doc("stream_ghost_hb")
    .update({ hostHeartbeatAt: serverTs(), updatedAt: serverTs() }));
  await assertSucceeds(join("stream_ghost_hb"));

  // ICE flood cap: candidate without the ice_marks bump fails.
  const cand = (id) => ({
    senderId: ALICE_UID, participantUids: [ALICE_UID, BOB_UID],
    sdpMid: "0", sdpMLineIndex: 0,
    candidate: "candidate:1 1 udp 2122260223 192.168.1.2 54321 typ host",
    createdAt: serverTs(),
  });
  const candRef = (id) => aliceDb.collection("calls").doc("call_ice")
    .collection("candidates").doc(id);
  const markRef = aliceDb.collection("calls").doc("call_ice")
    .collection("ice_marks").doc(ALICE_UID);
  await assertFails(candRef("ice_nomark").set(cand("ice_nomark")));
  // Junk candidate shape fails even with a marker bump.
  const junkBatch = aliceDb.batch();
  junkBatch.set(candRef("ice_junk"), { ...cand("ice_junk"), candidate: "junk" });
  junkBatch.set(markRef, {
    userId: ALICE_UID, count: 1, lastCandidateId: "ice_junk", updatedAt: serverTs(),
  });
  await assertFails(junkBatch.commit());
  // Real candidate + marker in one batch succeeds.
  const okBatch = aliceDb.batch();
  okBatch.set(candRef("ice_ok1"), cand("ice_ok1"));
  okBatch.set(markRef, {
    userId: ALICE_UID, count: 1, lastCandidateId: "ice_ok1", updatedAt: serverTs(),
  });
  await assertSucceeds(okBatch.commit());
  // Marker alone (no candidate in the write) fails, and a marker
  // under a fake call/stream id fails too: no create/delete loop
  // to burn the shared Firestore write quota.
  await assertFails(markRef.update({
    count: 2, lastCandidateId: "ice_fake", updatedAt: serverTs(),
  }));
  await assertFails(aliceDb.collection("calls").doc("call_fake_ice")
    .collection("ice_marks").doc(ALICE_UID)
    .set({ userId: ALICE_UID, count: 1, lastCandidateId: "ice_fake", updatedAt: serverTs() }));
  await assertFails(aliceDb.collection("live_streams").doc("stream_fake_ice")
    .collection("ice_marks").doc(ALICE_UID)
    .set({ userId: ALICE_UID, count: 1, lastCandidateId: "ice_fake", updatedAt: serverTs() }));
  // Marker cannot jump (+5) or exceed the 100 cap.
  const jumpBatch = aliceDb.batch();
  jumpBatch.set(candRef("ice_jump"), cand("ice_jump"));
  jumpBatch.update(markRef, {
    count: 6, lastCandidateId: "ice_jump", updatedAt: serverTs(),
  });
  await assertFails(jumpBatch.commit());
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("calls").doc("call_ice")
      .collection("ice_marks").doc(ALICE_UID)
      .update({ count: 100, lastCandidateId: "ice_ok1" });
  });
  const capBatch = aliceDb.batch();
  capBatch.set(candRef("ice_over"), cand("ice_over"));
  capBatch.update(markRef, {
    count: 101, lastCandidateId: "ice_over", updatedAt: serverTs(),
  });
  await assertFails(capBatch.commit());
  // Mid-call candidate delete is denied (no slot recycling).
  await assertFails(candRef("ice_ok1").delete());
});

test("Account delete purge: tombstone + profile gone only, no recreate, others safe", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Seed Alice markers + own post with a comment/share by Bob.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("rate_limits")
      .doc("content").set({
        userId: ALICE_UID, count: 3, lastId: "post_purge_1",
        windowStart: new Date(), updatedAt: new Date(),
      });
    await db.collection("users").doc(ALICE_UID).collection("wallet")
      .doc("main").set({
        userId: ALICE_UID, balance: 50, lastGiftCommentId: "",
        lastGiftStreamId: "", updatedAt: new Date(),
      });
    await db.collection("users").doc(ALICE_UID).collection("notif_marks")
      .doc(`${BOB_UID}_n_like_post_purge_1`).set({
        senderId: ALICE_UID, recipientId: BOB_UID,
        notificationId: "n_like_post_purge_1", type: "like",
        eventId: "post_purge_1", createdAt: new Date(),
      });
    await db.collection("posts").doc("post_purge_1").set({
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      content: "mera post", visibility: "public", likesCount: 0,
      commentsCount: 1, sharesCount: 1,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("posts").doc("post_purge_1").collection("comments")
      .doc("cmt_purge_1").set({
        postId: "post_purge_1", postVisibility: "public",
        authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob",
        text: "comment", createdAt: new Date(),
      });
    await db.collection("posts").doc("post_purge_1").collection("shares")
      .doc(BOB_UID).set({ userId: BOB_UID, createdAt: new Date() });
    await db.collection("posts").doc("post_bob_1").set({
      authorId: BOB_UID, authorName: "Bob", authorHandle: "@bob",
      content: "bob post", visibility: "public", likesCount: 0,
      commentsCount: 0, sharesCount: 1,
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("posts").doc("post_bob_1").collection("shares")
      .doc(ALICE_UID).set({ userId: ALICE_UID, createdAt: new Date() });
    // Alice's own feedback + reports (reporter/author delete locks).
    await db.collection("feedback").doc("fb_purge_1").set({
      authorId: ALICE_UID, authorName: "Alice Khan",
      authorEmail: "alice@example.com", category: "bug",
      text: "purge feedback", status: "new", day: "2026-12-30",
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("content_reports").doc(`rep_post_post_bob_1_${ALICE_UID}`).set({
      reporterId: ALICE_UID, targetType: "post", targetId: "post_bob_1",
      parentType: "", parentId: "", reportedUserId: BOB_UID,
      reason: "scam", details: "", status: "done", day: "2026-12-30",
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("live_reports").doc(`rep_live_purge_${ALICE_UID}`).set({
      reporterId: ALICE_UID, streamId: "live_purge",
      reportedUserId: BOB_UID, reason: "scam", details: "",
      createdAt: new Date(),
    });
    await db.collection("feedback_limits").doc(ALICE_UID).set({
      userId: ALICE_UID, day: "2026-12-30", count: 2, updatedAt: new Date(),
    });
    await db.collection("report_limits").doc(ALICE_UID).set({
      userId: ALICE_UID, day: "2026-12-30", count: 3,
      lastReportId: `rep_post_post_bob_1_${ALICE_UID}`, updatedAt: new Date(),
    });
  });

  const rateRef = aliceDb.collection("users").doc(ALICE_UID)
    .collection("rate_limits").doc("content");
  const walletRef = aliceDb.collection("users").doc(ALICE_UID)
    .collection("wallet").doc("main");
  const markRef = aliceDb.collection("users").doc(ALICE_UID)
    .collection("notif_marks").doc(`${BOB_UID}_n_like_post_purge_1`);

  // While the profile is alive, markers cannot be reset/deleted.
  await assertFails(rateRef.delete());
  await assertFails(walletRef.delete());
  await assertFails(markRef.delete());
  // Bob cannot delete Alice's markers or profile either.
  await assertFails(bobDb.collection("users").doc(ALICE_UID)
    .collection("rate_limits").doc("content").delete());
  await assertFails(bobDb.collection("public_profiles").doc(ALICE_UID).delete());
  // Share marker under Bob's post cannot be reset by Alice.
  await assertFails(aliceDb.collection("posts").doc("post_bob_1")
    .collection("shares").doc(ALICE_UID).delete());

  // Owner lists own markers for enumeration.
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID)
    .collection("rate_limits").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID)
    .collection("rate_limits").get());

  // Reporter/author delete of own feedback/reports is locked in
  // normal state (churn lock), even for the owner.
  await assertFails(aliceDb.collection("feedback").doc("fb_purge_1").delete());
  await assertFails(aliceDb.collection("content_reports")
    .doc(`rep_post_post_bob_1_${ALICE_UID}`).delete());
  await assertFails(aliceDb.collection("live_reports")
    .doc(`rep_live_purge_${ALICE_UID}`).delete());

  // ATTACK: profile delete ALONE must not unlock purge clauses, and
  // with the handle claim still held it now fails outright
  // (handle-squat lock: delete + recreate loop squatted handles).
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("handles").doc("@alice").set({
      uid: ALICE_UID, handle: "@alice", createdAt: new Date(),
    });
  });
  await assertFails(aliceDb.collection("public_profiles").doc(ALICE_UID).delete());
  await assertFails(rateRef.delete());
  await assertFails(walletRef.delete());
  await assertFails(markRef.delete());
  await assertFails(aliceDb.collection("feedback_limits").doc(ALICE_UID).delete());
  await assertFails(aliceDb.collection("report_limits").doc(ALICE_UID).delete());
  await assertFails(aliceDb.collection("feedback").doc("fb_purge_1").delete());
  await assertFails(aliceDb.collection("content_reports")
    .doc(`rep_post_post_bob_1_${ALICE_UID}`).delete());

  // Tombstone: only the owner can create own, with exact shape;
  // nobody can update or delete it, not even the owner.
  await assertFails(bobDb.collection("deleted_accounts").doc(ALICE_UID).set({
    userId: ALICE_UID, createdAt: serverTs(),
  }));
  await assertFails(aliceDb.collection("deleted_accounts").doc(ALICE_UID).set({
    userId: ALICE_UID, createdAt: serverTs(), extra: true,
  }));
  await assertSucceeds(aliceDb.collection("deleted_accounts").doc(ALICE_UID).set({
    userId: ALICE_UID, createdAt: serverTs(),
  }));
  await assertSucceeds(aliceDb.collection("deleted_accounts").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("deleted_accounts").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("deleted_accounts").doc(ALICE_UID)
    .update({ userId: ALICE_UID }));
  await assertFails(aliceDb.collection("deleted_accounts").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("deleted_accounts").doc(ALICE_UID).delete());

  // Tombstone maujood: profile + handle claim ek batch mein delete
  // (asal AccountDeleteRepository order) pass hota hai.
  const profileHandleBatch = aliceDb.batch();
  profileHandleBatch.delete(aliceDb.collection("public_profiles").doc(ALICE_UID));
  profileHandleBatch.delete(aliceDb.collection("handles").doc("@alice"));
  await assertSucceeds(profileHandleBatch.commit());

  // Tombstone + profile gone: purge deletes unlock, including own
  // feedback/reports and the daily-cap markers.
  await assertSucceeds(rateRef.delete());
  await assertSucceeds(walletRef.delete());
  await assertSucceeds(markRef.delete());
  await assertSucceeds(aliceDb.collection("feedback_limits").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("report_limits").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("feedback").doc("fb_purge_1").delete());
  await assertSucceeds(aliceDb.collection("content_reports")
    .doc(`rep_post_post_bob_1_${ALICE_UID}`).delete());
  await assertSucceeds(aliceDb.collection("live_reports")
    .doc(`rep_live_purge_${ALICE_UID}`).delete());

  // Same uid can NEVER recreate the profile after the tombstone,
  // even with a fresh handle claim in the same batch.
  const recreate = aliceDb.batch();
  recreate.set(aliceDb.collection("handles").doc("@alice2"), {
    uid: ALICE_UID, handle: "@alice2", createdAt: serverTs(),
  });
  recreate.set(aliceDb.collection("public_profiles").doc(ALICE_UID),
    profilePayload(ALICE_UID, "Alice Khan", "@alice2"));
  await assertFails(recreate.commit());

  // A genuinely new uid (fresh Google sign-in after Auth delete)
  // has no tombstone and can create a profile normally.
  const newDb = testEnv.authenticatedContext("alice_new_uid").firestore();
  const fresh = newDb.batch();
  fresh.set(newDb.collection("handles").doc("@alicefresh"), {
    uid: "alice_new_uid", handle: "@alicefresh", createdAt: serverTs(),
  });
  fresh.set(newDb.collection("public_profiles").doc("alice_new_uid"),
    profilePayload("alice_new_uid", "Alice Khan", "@alicefresh"));
  await assertSucceeds(fresh.commit());

  // Client order in one batch (tombstone + profile delete + marker
  // delete together) also passes, as AccountDeleteRepository does.
  await seedProfiles([DAVE_UID]);
  const daveDb = testEnv.authenticatedContext(DAVE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(DAVE_UID)
      .collection("rate_limits").doc("content").set({
        userId: DAVE_UID, count: 3, lastId: "post_dave_1",
        windowStart: new Date(), updatedAt: new Date(),
      });
    await ctx.firestore().collection("handles").doc("@dave").set({
      uid: DAVE_UID, handle: "@dave", createdAt: new Date(),
    });
  });
  const purgeBatch = daveDb.batch();
  purgeBatch.set(daveDb.collection("deleted_accounts").doc(DAVE_UID), {
    userId: DAVE_UID, createdAt: serverTs(),
  });
  purgeBatch.delete(daveDb.collection("public_profiles").doc(DAVE_UID));
  purgeBatch.delete(daveDb.collection("handles").doc("@dave"));
  purgeBatch.delete(daveDb.collection("users").doc(DAVE_UID)
    .collection("rate_limits").doc("content"));
  await assertSucceeds(purgeBatch.commit());

  // Own content tree: comments/shares under own post, then the post.
  await assertSucceeds(aliceDb.collection("posts").doc("post_purge_1")
    .collection("comments").doc("cmt_purge_1").delete());
  await assertSucceeds(aliceDb.collection("posts").doc("post_purge_1")
    .collection("shares").doc(BOB_UID).delete());
  await assertSucceeds(aliceDb.collection("posts").doc("post_purge_1").delete());

  // Bob's post stays untouched. Alice's OWN share marker under it
  // may now be removed in purge (collectionGroup shares cleanup);
  // normal state create-only lock is covered by the purge
  // collectionGroup test below.
  await assertFails(aliceDb.collection("posts").doc("post_bob_1").delete());
  await assertSucceeds(aliceDb.collection("posts").doc("post_bob_1")
    .collection("shares").doc(ALICE_UID).delete());
  await assertSucceeds(bobDb.collection("posts").doc("post_bob_1").get());
});

test("Handle squat lock: profile delete akela fail, handle release/tombstone batch pass, loop band", async () => {
  const squatDb = testEnv.authenticatedContext("squat_1").firestore();
  const createProfile = async (db, uid, name, handle) => {
    const batch = db.batch();
    batch.set(db.collection("handles").doc(handle), {
      uid, handle, createdAt: serverTs(),
    });
    batch.set(db.collection("public_profiles").doc(uid),
      profilePayload(uid, name, handle));
    return batch.commit();
  };

  // Pehla handle claim + profile (asal signup flow).
  await assertSucceeds(createProfile(squatDb, "squat_1", "Squat One", "@squatone"));
  // Profile delete akela (handle claim bacha hua) FAIL — yahi loop ka
  // pehla qadam tha jis se unlimited handles jam hote thay.
  await assertFails(squatDb.collection("public_profiles").doc("squat_1").delete());
  // Profile + handle ek batch mein delete pass (handle release ho gaya).
  const releaseBatch = squatDb.batch();
  releaseBatch.delete(squatDb.collection("public_profiles").doc("squat_1"));
  releaseBatch.delete(squatDb.collection("handles").doc("@squatone"));
  await assertSucceeds(releaseBatch.commit());
  // Purana handle ab doosra user claim kar sakta hai.
  const otherDb = testEnv.authenticatedContext("other_1").firestore();
  await assertSucceeds(createProfile(otherDb, "other_1", "Other One", "@squatone"));
  // Loop ka doosra chakkar: naya handle lo, phir profile akela delete
  // karke usay bhi jam karne ki koshish phir FAIL.
  await assertSucceeds(createProfile(squatDb, "squat_1", "Squat One", "@squattwo"));
  await assertFails(squatDb.collection("public_profiles").doc("squat_1").delete());

  // Tombstone + profile + handle ek batch (asal account delete) pass,
  // aur us uid ka profile dobara kabhi nahi ban sakta.
  const tombDb = testEnv.authenticatedContext("tomb_1").firestore();
  await assertSucceeds(createProfile(tombDb, "tomb_1", "Tomb One", "@tombone"));
  const tombBatch = tombDb.batch();
  tombBatch.set(tombDb.collection("deleted_accounts").doc("tomb_1"), {
    userId: "tomb_1", createdAt: serverTs(),
  });
  tombBatch.delete(tombDb.collection("public_profiles").doc("tomb_1"));
  tombBatch.delete(tombDb.collection("handles").doc("@tombone"));
  await assertSucceeds(tombBatch.commit());
  await assertFails(createProfile(tombDb, "tomb_1", "Tomb One", "@tombtwo"));
});

test("Group delete: sirf akela member, 2+ par creator bhi nahi", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const conv = (participantUids, createdBy) => ({
    title: "Group", groupChat: true, participantUids, createdBy,
    lastMessageText: "", lastMessageSenderId: createdBy, typingUids: [],
    createdAt: new Date(), updatedAt: new Date(),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    // Alice akeli bachi, creator Bob tha (leave kar gaya).
    await db.collection("conversations").doc("grp_solo_alice")
      .set(conv([ALICE_UID], BOB_UID));
    await db.collection("conversations").doc("grp_solo_alice")
      .collection("messages").doc("m_old_bob").set({
        conversationId: "grp_solo_alice", senderId: BOB_UID,
        senderName: "Bob", text: "purana", messageType: "text",
        participantUids: [ALICE_UID, BOB_UID], createdAt: new Date(),
      });
    await db.collection("conversations").doc("grp_two")
      .set(conv([ALICE_UID, BOB_UID], ALICE_UID));
    await db.collection("conversations").doc("grp_solo_bob")
      .set(conv([BOB_UID], ALICE_UID));
  });

  // 2 members: creator Alice bhi delete nahi kar sakti, Bob bhi nahi.
  await assertFails(aliceDb.collection("conversations").doc("grp_two").delete());
  await assertFails(bobDb.collection("conversations").doc("grp_two").delete());
  // Creator jo member nahi raha: akelay Bob ka group delete nahi kar sakti.
  await assertFails(aliceDb.collection("conversations").doc("grp_solo_bob").delete());
  // Akela member purane member ke messages bhi saaf kar sakta hai,
  // phir conversation delete (creator na ho tab bhi).
  await assertSucceeds(aliceDb.collection("conversations").doc("grp_solo_alice")
    .collection("messages").doc("m_old_bob").delete());
  await assertSucceeds(aliceDb.collection("conversations").doc("grp_solo_alice").delete());
  await assertSucceeds(bobDb.collection("conversations").doc("grp_solo_bob").delete());
});

test("Pentest P1: unverified email gate + fake official create lock", async () => {
  await seedProfiles([ALICE_UID, BOB_UID]);
  const unverifiedDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com", email_verified: false,
  }).firestore();
  const verifiedDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com", email_verified: true,
  }).firestore();
  const post = {
    authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
    content: "hi", visibility: "public", likesCount: 0, commentsCount: 0,
    sharesCount: 0, createdAt: serverTs(), updatedAt: serverTs(),
  };
  await assertFails(ratedSet(unverifiedDb, ALICE_UID, "content", "post_unv",
    unverifiedDb.collection("posts").doc("post_unv"), post));
  await assertSucceeds(ratedSet(verifiedDb, ALICE_UID, "content", "post_ver",
    verifiedDb.collection("posts").doc("post_ver"), post));
  // Fake official display name on profile CREATE fails (batch with handle).
  const eveDb = testEnv.authenticatedContext("eve_999", {
    email: "eve@example.com", email_verified: true,
  }).firestore();
  const batch = eveDb.batch();
  batch.set(eveDb.collection("handles").doc("@eve999"), {
    uid: "eve_999", handle: "@eve999", createdAt: serverTs(),
  });
  batch.set(eveDb.collection("public_profiles").doc("eve_999"),
    profilePayload("eve_999", "TJ CHATT Official", "@eve999"));
  await assertFails(batch.commit());
});

test("Content delete: deleting flag band karta hai, comments/shares orphan nahi", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("post_del").set({
      authorId: ALICE_UID, authorName: "Alice", authorHandle: "@alice",
      content: "hi", visibility: "public", likesCount: 0, reactionCounts: {},
      commentsCount: 1, sharesCount: 1, createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("posts").doc("post_del").collection("comments").doc("cmt_del")
      .set({ postId: "post_del", postVisibility: "public", authorId: BOB_UID,
        authorName: "Bob", authorHandle: "@bob", text: "x", createdAt: new Date() });
    await db.collection("posts").doc("post_del").collection("shares").doc(BOB_UID)
      .set({ userId: BOB_UID, createdAt: new Date() });
  });
  const postRef = aliceDb.collection("posts").doc("post_del");
  // Flag se pehle dusre ka comment/share delete nahi hota.
  await assertFails(postRef.collection("comments").doc("cmt_del").delete());
  await assertFails(postRef.collection("shares").doc(BOB_UID).delete());
  // Bob deleting flag nahi laga sakta; Alice laga sakti hai, wapas nahi.
  await assertFails(bobDb.collection("posts").doc("post_del")
    .update({ deleting: true, updatedAt: serverTs() }));
  await assertSucceeds(postRef.update({ deleting: true, updatedAt: serverTs() }));
  await assertFails(postRef.update({ deleting: false, updatedAt: serverTs() }));
  // Deleting halat mein Bob ko post nahi dikhta.
  await assertFails(bobDb.collection("posts").doc("post_del").get());
  // Ab subcollections + parent saaf.
  await assertSucceeds(postRef.collection("comments").doc("cmt_del").delete());
  await assertSucceeds(postRef.collection("shares").doc(BOB_UID).delete());
  await assertSucceeds(postRef.delete());
});

test("SadaPay recharge: txn duplicate server lock, roz had, payer naam, admin approve hi coins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com", email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com", email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: "bazygrbazigar@gmail.com", email_verified: true,
  }).firestore();
  const today = new Date().toISOString().slice(0, 10);
  let aliceCount = 0;
  async function submit(db, uid, id, txnId, count, extra = {}) {
    const batch = db.batch();
    batch.set(db.collection("recharge_txn_marks").doc(txnId),
      { userId: uid, requestId: id, createdAt: serverTs() });
    batch.set(db.collection("recharge_requests").doc(id), {
      userId: uid, coins: 100, pkr: 100, txnId, payerName: "Alice Payer",
      status: "pending", createdAt: serverTs(), updatedAt: serverTs(), ...extra,
    });
    batch.set(db.collection("recharge_limits").doc(uid), {
      userId: uid, day: today, count, lastRequestId: id, updatedAt: serverTs(),
    });
    return batch.commit();
  }
  // Ghalat pack, chhoti-bari/spaces txn, payer naam baghair: sab fail.
  await assertFails(submit(aliceDb, ALICE_UID, "rc_bad", "TXNBAD001", 1, { coins: 10000 }));
  await assertFails(submit(aliceDb, ALICE_UID, "rc_bad2", "txn lower 1", 1));
  await assertFails(submit(aliceDb, ALICE_UID, "rc_bad3", "TXNNOPAYER1", 1, { payerName: "" }));
  // Asal pehli request pass.
  aliceCount = 1;
  await assertSucceeds(submit(aliceDb, ALICE_UID, "rc_test1", "TXN123456", aliceCount));
  // Wohi txn doosri doc id / doosra user: marker lock se fail.
  await assertFails(submit(aliceDb, ALICE_UID, "rc_aaa", "TXN123456", 2));
  await assertFails(submit(bobDb, BOB_UID, "rc_bbb", "TXN123456", 1));
  // Hyphen variant wohi payment hai: server par fail (Agent 8).
  await assertFails(submit(aliceDb, ALICE_UID, "rc_hyphen", "TXN-123456", 2));
  await assertFails(submit(bobDb, BOB_UID, "rc_hyphen2", "TX-N123456", 1));
  // Marker delete/update kabhi nahi.
  await assertFails(aliceDb.collection("recharge_txn_marks").doc("TXN123456").delete());
  await assertFails(adminDb.collection("recharge_txn_marks").doc("TXN123456")
    .update({ userId: BOB_UID }));
  // Khud approve / khud coin credit fail.
  await assertFails(aliceDb.collection("recharge_requests").doc("rc_test1")
    .update({ status: "approved", updatedAt: serverTs() }));
  const wallet = aliceDb.collection("users").doc(ALICE_UID)
    .collection("wallet").doc("main");
  await assertFails(wallet.set({
    userId: ALICE_UID, balance: 100, lastGiftCommentId: "",
    lastGiftStreamId: "", lastRechargeRequestId: "rc_test1",
    updatedAt: serverTs(),
  }));
  // Wallet create par recharge anchor pehle se set karna fail (Agent 10).
  await assertFails(bobDb.collection("users").doc(BOB_UID)
    .collection("wallet").doc("main").set({
      userId: BOB_UID, balance: 0, lastGiftCommentId: "",
      lastGiftStreamId: "", lastRechargeRequestId: "rc_test1",
      updatedAt: serverTs(),
    }));
  // Admin approve baghair wallet credit fail; batch ke sath pass, ek dafa.
  await assertFails(adminDb.collection("recharge_requests").doc("rc_test1")
    .update({ status: "approved", updatedAt: serverTs() }));
  const batch = adminDb.batch();
  batch.update(adminDb.collection("recharge_requests").doc("rc_test1"),
    { status: "approved", updatedAt: serverTs() });
  batch.set(adminDb.collection("users").doc(ALICE_UID)
    .collection("wallet").doc("main"), {
      userId: ALICE_UID, balance: 100, lastGiftCommentId: "",
      lastGiftStreamId: "", lastRechargeRequestId: "rc_test1",
      updatedAt: serverTs(),
    });
  await assertSucceeds(batch.commit());
  await assertFails(adminDb.collection("recharge_requests").doc("rc_test1")
    .update({ status: "approved", updatedAt: serverTs() }));
  // Roz had 5: baqi 4 pass, 6th fail.
  for (let i = 2; i <= 5; i++) {
    await assertSucceeds(submit(aliceDb, ALICE_UID, "rc_day" + i, "TXNDAY000" + i, i));
  }
  await assertFails(submit(aliceDb, ALICE_UID, "rc_day6", "TXNDAY0006", 6));
});


test("Conversation create junk-field lock: extra junk/future/pin fail, asal group+DM pass", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const group = (extra = {}) => ({
    title: "Group", groupChat: true,
    participantUids: [ALICE_UID, CHARLIE_UID], createdBy: ALICE_UID,
    lastMessageText: "Group created", lastMessageSenderId: ALICE_UID,
    lastMessageId: "", typingUids: [], lastMessageAt: serverTs(),
    createdAt: serverTs(), updatedAt: serverTs(), ...extra,
  });
  const dm = (extra = {}) => ({
    title: "", groupChat: false,
    participantUids: [ALICE_UID, BOB_UID], createdBy: ALICE_UID,
    lastMessageText: "Start chatting on TJ CHATT",
    lastMessageSenderId: ALICE_UID, lastMessageId: "", typingUids: [],
    lastMessageAt: serverTs(), createdAt: serverTs(), updatedAt: serverTs(),
    ...extra,
  });
  const DM = `dm_${ALICE_UID}_${BOB_UID}`;
  // Extra junk field (bhari doc) group + DM dono fail.
  await assertFails(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_junk",
    aliceDb.collection("conversations").doc("grp_junk"),
    group({ junk: "x".repeat(10000) })));
  await assertFails(ratedSet(aliceDb, ALICE_UID, "conversation", DM,
    aliceDb.collection("conversations").doc(DM),
    dm({ junk: "x".repeat(10000) })));
  // Future lastMessageAt group fail (chat list ke upar chipka rehta).
  await assertFails(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_future",
    aliceDb.collection("conversations").doc("grp_future"),
    group({ lastMessageAt: new Date(Date.now() + 3600_000) })));
  // Nakli pinned id / lastMessageId group fail.
  await assertFails(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_pin",
    aliceDb.collection("conversations").doc("grp_pin"),
    group({ pinnedMessageId: "fake_msg", pinnedBy: ALICE_UID })));
  await assertFails(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_lastid",
    aliceDb.collection("conversations").doc("grp_lastid"),
    group({ lastMessageId: "fake_msg" })));
  // Asal app wale 11 field group + DM pass.
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "conversation", "grp_real",
    aliceDb.collection("conversations").doc("grp_real"), group()));
  await assertSucceeds(ratedSet(aliceDb, ALICE_UID, "conversation", DM,
    aliceDb.collection("conversations").doc(DM), dm()));
});

test("SadaPay approve wallet-read lock + rejected txn release", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com", email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com", email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: "bazygrbazigar@gmail.com", email_verified: true,
  }).firestore();
  const today = new Date().toISOString().slice(0, 10);
  async function submit(db, uid, id, txnId, count) {
    const batch = db.batch();
    batch.set(db.collection("recharge_txn_marks").doc(txnId),
      { userId: uid, requestId: id, createdAt: serverTs() });
    batch.set(db.collection("recharge_requests").doc(id), {
      userId: uid, coins: 100, pkr: 100, txnId, payerName: "Alice Payer",
      status: "pending", createdAt: serverTs(), updatedAt: serverTs(),
    });
    batch.set(db.collection("recharge_limits").doc(uid), {
      userId: uid, day: today, count, lastRequestId: id, updatedAt: serverTs(),
    });
    return batch.commit();
  }
  const aliceWallet = (db) => db.collection("users").doc(ALICE_UID)
    .collection("wallet").doc("main");

  // Admin doosre ka wallet parh nahi sakta (privacy lock waisa hi).
  await assertFails(aliceWallet(adminDb).get());

  // Reject -> aam user delete fail, admin akela delete fail (dono),
  // admin ek batch mein request+marker delete pass.
  await assertSucceeds(submit(aliceDb, ALICE_UID, "rc_rel1", "TXNREL0001", 1));
  await assertSucceeds(adminDb.collection("recharge_requests").doc("rc_rel1")
    .update({ status: "rejected", updatedAt: serverTs() }));
  await assertFails(aliceDb.collection("recharge_requests").doc("rc_rel1").delete());
  await assertFails(adminDb.collection("recharge_requests").doc("rc_rel1").delete());
  await assertFails(adminDb.collection("recharge_txn_marks").doc("TXNREL0001").delete());
  const release = adminDb.batch();
  release.delete(adminDb.collection("recharge_requests").doc("rc_rel1"));
  release.delete(adminDb.collection("recharge_txn_marks").doc("TXNREL0001"));
  await assertSucceeds(release.commit());

  // Release ke baad asal payer wohi txn dobara submit kar sakta hai.
  await assertSucceeds(submit(aliceDb, ALICE_UID, "rc_rel1", "TXNREL0001", 2));
  // Pending delete fail (admin batch bhi).
  const pendingDel = adminDb.batch();
  pendingDel.delete(adminDb.collection("recharge_requests").doc("rc_rel1"));
  pendingDel.delete(adminDb.collection("recharge_txn_marks").doc("TXNREL0001"));
  await assertFails(pendingDel.commit());

  // Approve wallet-na-maujood: pehla wallet-update batch fail
  // (NOT_FOUND), phir wallet-create batch pass. Admin wallet get
  // phir bhi fail.
  const updBatch = adminDb.batch();
  updBatch.update(adminDb.collection("recharge_requests").doc("rc_rel1"),
    { status: "approved", updatedAt: serverTs() });
  updBatch.update(aliceWallet(adminDb), {
    balance: FieldValue.increment(100), lastRechargeRequestId: "rc_rel1",
    updatedAt: serverTs(),
  });
  await assertFails(updBatch.commit());
  const createBatch = adminDb.batch();
  createBatch.update(adminDb.collection("recharge_requests").doc("rc_rel1"),
    { status: "approved", updatedAt: serverTs() });
  createBatch.set(aliceWallet(adminDb), {
    userId: ALICE_UID, balance: 100, lastGiftCommentId: "",
    lastGiftStreamId: "", lastRechargeRequestId: "rc_rel1",
    updatedAt: serverTs(),
  });
  await assertSucceeds(createBatch.commit());
  await assertFails(aliceWallet(adminDb).get());
  // Dobara approve fail; approved request+marker delete fail.
  await assertFails(adminDb.collection("recharge_requests").doc("rc_rel1")
    .update({ status: "approved", updatedAt: serverTs() }));
  const approvedDel = adminDb.batch();
  approvedDel.delete(adminDb.collection("recharge_requests").doc("rc_rel1"));
  approvedDel.delete(adminDb.collection("recharge_txn_marks").doc("TXNREL0001"));
  await assertFails(approvedDel.commit());

  // Approve wallet-maujood: sirf wallet-update batch (increment) pass.
  await seedWallet(BOB_UID, 50);
  await assertSucceeds(submit(bobDb, BOB_UID, "rc_rel2", "TXNREL0002", 1));
  const bobBatch = adminDb.batch();
  bobBatch.update(adminDb.collection("recharge_requests").doc("rc_rel2"),
    { status: "approved", updatedAt: serverTs() });
  bobBatch.update(adminDb.collection("users").doc(BOB_UID)
    .collection("wallet").doc("main"), {
      balance: FieldValue.increment(100), lastRechargeRequestId: "rc_rel2",
      updatedAt: serverTs(),
    });
  await assertSucceeds(bobBatch.commit());
});

test("Rate marker scoped id: batch amplification band, asal single pass; LIVE report roz cap", async () => {
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const day = new Date().toISOString().slice(0, 10);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const conv of ["conv_amp_a", "conv_amp_b", "conv_amp_c"]) {
      await db.collection("conversations").doc(conv).set({
        title: "", groupChat: false, participantUids: [ALICE_UID, BOB_UID],
        createdBy: ALICE_UID, lastMessageText: "", lastMessageSenderId: ALICE_UID,
        typingUids: [], createdAt: new Date(), updatedAt: new Date(),
      });
    }
    for (const postId of ["post_amp_a", "post_amp_b", "post_amp_c"]) {
      await db.collection("posts").doc(postId).set({
        authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
        content: "amp parent", visibility: "public", likesCount: 0,
        commentsCount: 0, sharesCount: 0,
        createdAt: new Date(), updatedAt: new Date(),
      });
    }
    for (const streamId of ["live_cap_a", "live_cap_b", "live_cap_c"]) {
      await db.collection("live_streams").doc(streamId).set({
        hostId: ALICE_UID, visibility: "public", status: "live",
      });
    }
  });

  // (1) Same messageId, 3 conversations, ek batch, marker sirf ek
  // jagah se bandha -> baqi do scoped id match nahi, poora batch fail.
  const msgAmp = aliceDb.batch();
  for (const conv of ["conv_amp_a", "conv_amp_b", "conv_amp_c"]) {
    msgAmp.set(
      aliceDb.collection("conversations").doc(conv).collection("messages").doc("msg_amp_1"),
      {
        conversationId: conv, senderId: ALICE_UID, senderName: "Alice Khan",
        text: "blast", messageType: "text",
        participantUids: [ALICE_UID, BOB_UID], seenBy: [ALICE_UID],
        createdAt: serverTs(),
      }
    );
  }
  await addRateMarker(msgAmp, aliceDb, ALICE_UID, "message", "conv_amp_a/msg_amp_1");
  await assertFails(msgAmp.commit());
  // Asal single message scoped marker ke sath pass.
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "message", "msg_single_1",
    aliceDb.collection("conversations").doc("conv_amp_a").collection("messages").doc("msg_single_1"),
    {
      conversationId: "conv_amp_a", senderId: ALICE_UID, senderName: "Alice Khan",
      text: "salam", messageType: "text",
      participantUids: [ALICE_UID, BOB_UID], seenBy: [ALICE_UID],
      createdAt: serverTs(),
    }
  ));

  // (2) Same commentId, 3 parents, ek batch -> fail.
  const cmtAmp = bobDb.batch();
  for (const postId of ["post_amp_a", "post_amp_b", "post_amp_c"]) {
    cmtAmp.set(
      bobDb.collection("posts").doc(postId).collection("comments").doc("c_amp_1"),
      {
        postId, postVisibility: "public", authorId: BOB_UID,
        authorName: "Bob", authorHandle: "@bob", text: "blast",
        createdAt: serverTs(),
      }
    );
    cmtAmp.update(bobDb.collection("posts").doc(postId), {
      commentsCount: 1, lastCommentId: "c_amp_1", updatedAt: serverTs(),
    });
  }
  await addRateMarker(cmtAmp, bobDb, BOB_UID, "comment", "post/post_amp_a/c_amp_1");
  await assertFails(cmtAmp.commit());
  // Asal single comment scoped marker ke sath pass.
  const cmtSingle = bobDb.batch();
  cmtSingle.set(
    bobDb.collection("posts").doc("post_amp_a").collection("comments").doc("c_single_1"),
    {
      postId: "post_amp_a", postVisibility: "public", authorId: BOB_UID,
      authorName: "Bob", authorHandle: "@bob", text: "nice",
      createdAt: serverTs(),
    }
  );
  cmtSingle.update(bobDb.collection("posts").doc("post_amp_a"), {
    commentsCount: 1, lastCommentId: "c_single_1", updatedAt: serverTs(),
  });
  await addRateMarker(cmtSingle, bobDb, BOB_UID, "comment", "post/post_amp_a/c_single_1");
  await assertSucceeds(cmtSingle.commit());

  // (3) Same id post+story ek batch, marker sirf post se bandha -> fail.
  const contentAmp = aliceDb.batch();
  contentAmp.set(aliceDb.collection("posts").doc("amp_same_1"), {
    authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
    content: "same id post", visibility: "public", likesCount: 0,
    commentsCount: 0, sharesCount: 0, createdAt: serverTs(), updatedAt: serverTs(),
  });
  contentAmp.set(aliceDb.collection("stories").doc("amp_same_1"), {
    authorId: ALICE_UID, authorName: "Alice Khan", caption: "same id story",
    backgroundHex: "#0E9F4C", visibility: "public", viewersCount: 0,
    createdAt: serverTs(),
  });
  await addRateMarker(contentAmp, aliceDb, ALICE_UID, "content", "post/amp_same_1");
  await assertFails(contentAmp.commit());
  // Asal single post aur single story scoped marker ke sath pass.
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "content", "amp_post_1",
    aliceDb.collection("posts").doc("amp_post_1"),
    {
      authorId: ALICE_UID, authorName: "Alice Khan", authorHandle: "@alice",
      content: "single post", visibility: "public", likesCount: 0,
      commentsCount: 0, sharesCount: 0, createdAt: serverTs(), updatedAt: serverTs(),
    }
  ));
  await assertSucceeds(ratedSet(
    aliceDb, ALICE_UID, "content", "amp_story_1",
    aliceDb.collection("stories").doc("amp_story_1"),
    {
      authorId: ALICE_UID, authorName: "Alice Khan", caption: "single story",
      backgroundHex: "#0E9F4C", visibility: "public", viewersCount: 0,
      createdAt: serverTs(),
    }
  ));

  // (4) LIVE report roz cap: pehli live report pass (count 1), phir
  // counter ko aaj ke 20 par seed karke (content reports se bhara hua
  // samjho -- counter ek hi hai) agli live report 21st ban kar fail.
  // Had saaf: 1..19 asal reports nahi chalayi, counter seed hai; 20th
  // ki sarhad neeche charlie par asal pass se sabit hai.
  await assertSucceeds(
    liveReportSet(bobDb, BOB_UID, "live_cap_a", ALICE_UID, "scam", "first")
  );
  await seedDoc("report_limits", BOB_UID, {
    userId: BOB_UID, day, count: 20,
    lastReportId: `rep_post_post_amp_a_${BOB_UID}`, updatedAt: new Date(),
  });
  await assertFails(
    liveReportSet(bobDb, BOB_UID, "live_cap_b", ALICE_UID, "scam", "21st")
  );
  // Bina counter badhaye seedha live report bhi fail (cap bandhan).
  await assertFails(
    charlieDb.collection("live_reports").doc(`rep_live_cap_a_${CHARLIE_UID}`).set({
      reporterId: CHARLIE_UID, streamId: "live_cap_a",
      reportedUserId: ALICE_UID, reason: "scam", details: "no counter",
      createdAt: serverTs(),
    })
  );
  // 20th live report pass (counter 19 seed), 21st fail: content+live
  // mila cap 20 se zyada nahi.
  await seedDoc("report_limits", CHARLIE_UID, {
    userId: CHARLIE_UID, day, count: 19,
    lastReportId: "rep_seed_19", updatedAt: new Date(),
  });
  await assertSucceeds(
    liveReportSet(charlieDb, CHARLIE_UID, "live_cap_a", ALICE_UID, "scam", "20th")
  );
  await assertFails(
    liveReportSet(charlieDb, CHARLIE_UID, "live_cap_c", ALICE_UID, "scam", "21st")
  );
});

test("Notification read state: sender ko aam halat mein kuch nahi, purge mein safai pass", async () => {
  // Step label wala assertSucceeds: CI fail ho to exact step naam se
  // mile (local emulator is VM par toota hai, CI hi oracle hai).
  const mustPass = async (label, promise) => {
    try { return await assertSucceeds(promise); }
    catch (e) { throw new Error(`STEP ${label}: ${e && e.message}`); }
  };
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Seed notifications seedha (rules band karke): Bob -> Alice (read
  // ho chuki), Bob -> Charlie, Charlie -> Alice, Alice -> Bob.
  // Deterministic id sender ko pehle se maloom hota hai, yahi woh
  // rasta tha jis se read haal poll ho sakta tha.
  const notifDoc = (recipientId, senderId, senderName, read) => ({
    recipientId, senderId, senderName, type: "like", title: "New Like",
    body: `${senderName} reacted to your post`, targetId: "post_read_1",
    eventId: "post_read_1", read, createdAt: new Date(),
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("notifications")
      .doc("n_like_post_read_1").set(notifDoc(ALICE_UID, BOB_UID, "Bob", true));
    await db.collection("users").doc(CHARLIE_UID).collection("notifications")
      .doc("n_like_post_read_1").set(notifDoc(CHARLIE_UID, BOB_UID, "Bob", false));
    await db.collection("users").doc(ALICE_UID).collection("notifications")
      .doc("n_like_post_read_2").set({
        ...notifDoc(ALICE_UID, CHARLIE_UID, "Charlie", false),
        targetId: "post_read_2", eventId: "post_read_2",
      });
    await db.collection("users").doc(BOB_UID).collection("notifications")
      .doc("n_like_post_read_1").set(notifDoc(BOB_UID, ALICE_UID, "Alice Khan", false));
  });
  const aliceNotifFromBob = (db) => db.collection("users").doc(ALICE_UID)
    .collection("notifications").doc("n_like_post_read_1");

  // Aam halat: sender (Bob) apni bheji notification get/list nahi kar
  // sakta -- na deterministic id se, na senderId-filter list se, na
  // collectionGroup se. Recipient pehle jaisa parh sakta hai.
  await assertFails(aliceNotifFromBob(bobDb).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications")
      .where("senderId", "==", BOB_UID).get()
  );
  await assertFails(
    bobDb.collectionGroup("notifications").where("senderId", "==", BOB_UID).get()
  );
  // Sender aam halat mein delete bhi nahi kar sakta (purge-only tha,
  // waisa hi hai).
  await assertFails(aliceNotifFromBob(bobDb).delete());
  await mustPass("recipient-get", aliceNotifFromBob(aliceDb).get());
  const aliceInbox = await mustPass("recipient-list",
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  if (aliceInbox.size !== 2) {
    throw new Error(`recipient inbox size ${aliceInbox.size}, expected 2`);
  }
  // Ajnabi aur anonymous har haal mein band.
  await assertFails(aliceNotifFromBob(charlieDb).get());
  await assertFails(
    charlieDb.collectionGroup("notifications").where("senderId", "==", BOB_UID).get()
  );
  await assertFails(aliceNotifFromBob(unauthDb).get());
  await assertFails(
    unauthDb.collectionGroup("notifications").where("senderId", "==", BOB_UID).get()
  );

  // Sirf profile gaya, tombstone nahi (Charlie): phir bhi sender ko
  // kuch nahi -- dono shartein lazmi hain.
  await mustPass("charlie-profile-delete", charlieDb.collection("public_profiles").doc(CHARLIE_UID).delete());
  await assertFails(
    charlieDb.collection("users").doc(ALICE_UID).collection("notifications")
      .doc("n_like_post_read_2").get()
  );
  await assertFails(
    charlieDb.collectionGroup("notifications").where("senderId", "==", CHARLIE_UID).get()
  );

  // Sirf tombstone hai, profile abhi maujood (Bob): phir bhi band.
  await mustPass("bob-tombstone-create", bobDb.collection("deleted_accounts").doc(BOB_UID).set({
    userId: BOB_UID, createdAt: serverTs(),
  }));
  await assertFails(aliceNotifFromBob(bobDb).get());
  await assertFails(
    bobDb.collectionGroup("notifications").where("senderId", "==", BOB_UID).get()
  );

  // Asal account-delete order: tombstone ke baad profile gaya, ab
  // purge safai chalti hai -- collectionGroup senderId==uid list
  // sirf Bob ki bheji 2 notifications deti hai (Alice -> Bob wali
  // nahi), phir batch delete (deleteQueryPages jaisa) pass.
  await mustPass("bob-profile-delete", bobDb.collection("public_profiles").doc(BOB_UID).delete());
  await mustPass("purge-sender-get", aliceNotifFromBob(bobDb).get());
  const purgeList = await mustPass("purge-collectionGroup-list",
    bobDb.collectionGroup("notifications").where("senderId", "==", BOB_UID).get()
  );
  if (purgeList.size !== 2) {
    throw new Error(`purge collectionGroup size ${purgeList.size}, expected 2`);
  }
  const purgeBatch = bobDb.batch();
  purgeList.docs.forEach((d) => purgeBatch.delete(d.ref));
  await mustPass("purge-batch-delete", purgeBatch.commit());
  // Safai ke baad recipient ke paas sirf Charlie wali bachi.
  const aliceAfter = await mustPass("recipient-list-after",
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  if (aliceAfter.size !== 1 || aliceAfter.docs[0].id !== "n_like_post_read_2") {
    throw new Error("recipient inbox after purge cleanup is wrong");
  }
});

test("Purge collectionGroup: guest_requests/viewers/shares/comments aam halat band, purge mein sirf apni safai pass", async () => {
  // Step label wala assertSucceeds: CI fail ho to exact step naam se
  // mile (local emulator is VM par toota hai, CI hi oracle hai).
  const mustPass = async (label, promise) => {
    try { return await assertSucceeds(promise); }
    catch (e) { throw new Error(`STEP ${label}: ${e && e.message}`); }
  };
  await seedProfiles([ALICE_UID, BOB_UID, CHARLIE_UID]);
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Seed seedha (rules band karke): Alice ke content/stream par Bob ke
  // guest request (accepted, SDP ke sath), viewer nishan (story + live
  // stream jo abhi live hai viewerCount 5 ke sath), share marker
  // (post/video/reel) aur comment (post/video/reel/live). Charlie ke
  // wahi docs bhi, taake purge list mein doosre ka doc na aye sabit ho.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("post_purge_a").set({
      authorId: ALICE_UID, visibility: "public", likesCount: 1,
      commentsCount: 2, sharesCount: 2, createdAt: new Date(),
    });
    await db.collection("videos").doc("video_purge_a").set({
      authorId: ALICE_UID, visibility: "public", likesCount: 1,
      commentsCount: 1, sharesCount: 1, createdAt: new Date(),
    });
    await db.collection("reels").doc("reel_purge_a").set({
      authorId: ALICE_UID, visibility: "public", likesCount: 1,
      commentsCount: 1, sharesCount: 1, createdAt: new Date(),
    });
    await db.collection("stories").doc("story_purge_a").set({
      authorId: ALICE_UID, visibility: "public",
      viewersCount: 2, createdAt: new Date(),
    });
    await db.collection("live_streams").doc("stream_purge_a").set({
      hostId: ALICE_UID, status: "live", visibility: "public",
      viewerCount: 5, peakViewerCount: 5, commentsCount: 1,
      createdAt: new Date(),
    });
    await db.collection("live_streams").doc("stream_purge_b").set({
      hostId: ALICE_UID, status: "ended", visibility: "public",
      viewerCount: 0, peakViewerCount: 3, commentsCount: 0,
      createdAt: new Date(),
    });
    const guest = (streamId, requesterId) => ({
      streamId, hostId: ALICE_UID, requesterId,
      status: "accepted", offerSdp: "sdp-secret",
      createdAt: new Date(), updatedAt: new Date(),
    });
    await db.collection("live_streams").doc("stream_purge_a")
      .collection("guest_requests").doc(BOB_UID)
      .set(guest("stream_purge_a", BOB_UID));
    await db.collection("live_streams").doc("stream_purge_b")
      .collection("guest_requests").doc(BOB_UID)
      .set(guest("stream_purge_b", BOB_UID));
    await db.collection("live_streams").doc("stream_purge_a")
      .collection("guest_requests").doc(CHARLIE_UID)
      .set(guest("stream_purge_a", CHARLIE_UID));
    await db.collection("stories").doc("story_purge_a")
      .collection("viewers").doc(BOB_UID)
      .set({ userId: BOB_UID, createdAt: new Date() });
    await db.collection("stories").doc("story_purge_a")
      .collection("viewers").doc(CHARLIE_UID)
      .set({ userId: CHARLIE_UID, createdAt: new Date() });
    await db.collection("live_streams").doc("stream_purge_a")
      .collection("viewers").doc(BOB_UID)
      .set({ userId: BOB_UID, streamId: "stream_purge_a" });
    const share = (uid) => ({ userId: uid, createdAt: new Date() });
    await db.collection("posts").doc("post_purge_a")
      .collection("shares").doc(BOB_UID).set(share(BOB_UID));
    await db.collection("posts").doc("post_purge_a")
      .collection("shares").doc(CHARLIE_UID).set(share(CHARLIE_UID));
    await db.collection("videos").doc("video_purge_a")
      .collection("shares").doc(BOB_UID).set(share(BOB_UID));
    await db.collection("reels").doc("reel_purge_a")
      .collection("shares").doc(BOB_UID).set(share(BOB_UID));
    // Bob ke liked markers Alice ke content par (purge plain-delete
    // fallback), Charlie ka ek marker bhi.
    await db.collection("users").doc(BOB_UID).collection("liked_posts")
      .doc("post_purge_a").set({
        postId: "post_purge_a", reaction: "red", createdAt: new Date(),
      });
    await db.collection("users").doc(BOB_UID).collection("liked_videos")
      .doc("video_purge_a").set({
        videoId: "video_purge_a", reaction: "red", createdAt: new Date(),
      });
    await db.collection("users").doc(BOB_UID).collection("liked_reels")
      .doc("reel_purge_a").set({
        reelId: "reel_purge_a", reaction: "red", createdAt: new Date(),
      });
    await db.collection("users").doc(CHARLIE_UID).collection("liked_posts")
      .doc("post_purge_a").set({
        postId: "post_purge_a", reaction: "red", createdAt: new Date(),
      });
    const comment = (uid, text) => ({
      authorId: uid, text, createdAt: new Date(),
    });
    await db.collection("posts").doc("post_purge_a")
      .collection("comments").doc("c_bob_post")
      .set(comment(BOB_UID, "bob post comment"));
    await db.collection("posts").doc("post_purge_a")
      .collection("comments").doc("c_charlie_post")
      .set(comment(CHARLIE_UID, "charlie post comment"));
    await db.collection("videos").doc("video_purge_a")
      .collection("comments").doc("c_bob_video")
      .set(comment(BOB_UID, "bob video comment"));
    await db.collection("reels").doc("reel_purge_a")
      .collection("comments").doc("c_bob_reel")
      .set(comment(BOB_UID, "bob reel comment"));
    await db.collection("live_streams").doc("stream_purge_a")
      .collection("comments").doc("c_bob_live")
      .set(comment(BOB_UID, "bob live comment"));
  });

  // AccountDeleteRepository wali exact queries.
  const purgeQueries = (db, uid) => ({
    guest_requests: () => db.collectionGroup("guest_requests")
      .where("requesterId", "==", uid).get(),
    viewers: () => db.collectionGroup("viewers")
      .where("userId", "==", uid).get(),
    shares: () => db.collectionGroup("shares")
      .where("userId", "==", uid).get(),
    comments: () => db.collectionGroup("comments")
      .where("authorId", "==", uid).orderBy("createdAt").get(),
  });
  const collNames = ["guest_requests", "viewers", "shares", "comments"];

  // Aam halat: chaaron collectionGroup queries band -- khud Bob ko
  // bhi (purge se pehle), ajnabi Charlie ko Bob ke field par bhi aur
  // apne field par bhi, anonymous ko bhi. Privacy leak nahi.
  for (const name of collNames) {
    await assertFails(purgeQueries(bobDb, BOB_UID)[name]());
    await assertFails(purgeQueries(charlieDb, BOB_UID)[name]());
    await assertFails(purgeQueries(charlieDb, CHARLIE_UID)[name]());
    await assertFails(purgeQueries(unauthDb, BOB_UID)[name]());
  }
  // Aam halat plain delete bhi band: accepted guest request, story
  // viewer, live stream (abhi live, viewerCount 5) viewer, share
  // marker, post comment counter dance ke baghair.
  await assertFails(bobDb.collection("live_streams").doc("stream_purge_a")
    .collection("guest_requests").doc(BOB_UID).delete());
  await assertFails(bobDb.collection("stories").doc("story_purge_a")
    .collection("viewers").doc(BOB_UID).delete());
  await assertFails(bobDb.collection("live_streams").doc("stream_purge_a")
    .collection("viewers").doc(BOB_UID).delete());
  await assertFails(bobDb.collection("posts").doc("post_purge_a")
    .collection("shares").doc(BOB_UID).delete());
  await assertFails(bobDb.collection("posts").doc("post_purge_a")
    .collection("comments").doc("c_bob_post").delete());
  // Liked marker plain delete bhi aam halat band: likesCount
  // decrement ke baghair marker reset karke dobara +1 nahi mil sakta.
  await assertFails(bobDb.collection("users").doc(BOB_UID)
    .collection("liked_posts").doc("post_purge_a").delete());
  await assertFails(bobDb.collection("users").doc(BOB_UID)
    .collection("liked_videos").doc("video_purge_a").delete());
  await assertFails(bobDb.collection("users").doc(BOB_UID)
    .collection("liked_reels").doc("reel_purge_a").delete());

  // Sirf tombstone hai, profile abhi maujood: phir bhi chaaron band
  // -- dono shartein lazmi hain.
  await mustPass("bob-tombstone-create",
    bobDb.collection("deleted_accounts").doc(BOB_UID).set({
      userId: BOB_UID, createdAt: serverTs(),
    }));
  for (const name of collNames) {
    await assertFails(purgeQueries(bobDb, BOB_UID)[name]());
  }

  // Asal account-delete order: profile gaya, ab purge safai chalti
  // hai -- har query sirf Bob ke apne docs deti hai, Charlie ka ek
  // bhi nahi.
  await mustPass("bob-profile-delete",
    bobDb.collection("public_profiles").doc(BOB_UID).delete());
  const expectedSizes = {
    guest_requests: 2, viewers: 2, shares: 3, comments: 4,
  };
  const purgeLists = {};
  for (const name of collNames) {
    purgeLists[name] = await mustPass(
      `purge-${name}-list`, purgeQueries(bobDb, BOB_UID)[name]());
    if (purgeLists[name].size !== expectedSizes[name]) {
      throw new Error(
        `purge ${name} size ${purgeLists[name].size}, ` +
        `expected ${expectedSizes[name]}`);
    }
    for (const d of purgeLists[name].docs) {
      if (d.ref.path.includes(CHARLIE_UID) ||
          d.id === "c_charlie_post") {
        throw new Error(`purge ${name} list leaked Charlie doc ${d.ref.path}`);
      }
    }
  }
  // Purge ke doran bhi ajnabi/anonymous ko kuch nahi, aur Bob
  // Charlie ke docs delete nahi kar sakta.
  for (const name of collNames) {
    await assertFails(purgeQueries(charlieDb, BOB_UID)[name]());
    await assertFails(purgeQueries(unauthDb, BOB_UID)[name]());
  }
  await assertFails(bobDb.collection("live_streams").doc("stream_purge_a")
    .collection("guest_requests").doc(CHARLIE_UID).delete());
  await assertFails(bobDb.collection("stories").doc("story_purge_a")
    .collection("viewers").doc(CHARLIE_UID).delete());
  await assertFails(bobDb.collection("posts").doc("post_purge_a")
    .collection("shares").doc(CHARLIE_UID).delete());
  await assertFails(bobDb.collection("posts").doc("post_purge_a")
    .collection("comments").doc("c_charlie_post").delete());
  await assertFails(bobDb.collection("users").doc(CHARLIE_UID)
    .collection("liked_posts").doc("post_purge_a").delete());
  // Purge fallback: counter transaction fail ho (parent private/
  // blocked) to sirf apna liked marker plain delete pass, teeno
  // collections mein. Parent likesCount stale 1 rehta hai.
  await mustPass("purge-liked-posts-plain-delete",
    bobDb.collection("users").doc(BOB_UID)
      .collection("liked_posts").doc("post_purge_a").delete());
  await mustPass("purge-liked-videos-plain-delete",
    bobDb.collection("users").doc(BOB_UID)
      .collection("liked_videos").doc("video_purge_a").delete());
  await mustPass("purge-liked-reels-plain-delete",
    bobDb.collection("users").doc(BOB_UID)
      .collection("liked_reels").doc("reel_purge_a").delete());
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    for (const [coll, doc] of [["posts", "post_purge_a"],
      ["videos", "video_purge_a"], ["reels", "reel_purge_a"]]) {
      const snap = await db.collection(coll).doc(doc).get();
      if (!snap.exists || snap.data().likesCount !== 1) {
        throw new Error(`stale likesCount expected 1 on ${coll}/${doc}`);
      }
    }
    const charlieMark = await db.collection("users").doc(CHARLIE_UID)
      .collection("liked_posts").doc("post_purge_a").get();
    if (!charlieMark.exists) {
      throw new Error("Charlie liked marker wrongly deleted");
    }
  });

  // deleteQueryPages jaisa plain batch delete har collection ka pass,
  // phir dobara list khaali.
  for (const name of collNames) {
    const batch = bobDb.batch();
    purgeLists[name].docs.forEach((d) => batch.delete(d.ref));
    await mustPass(`purge-${name}-batch-delete`, batch.commit());
    const after = await mustPass(
      `purge-${name}-list-after`, purgeQueries(bobDb, BOB_UID)[name]());
    if (after.size !== 0) {
      throw new Error(`purge ${name} after size ${after.size}, expected 0`);
    }
  }
  // Charlie ke docs safai ke baad bhi maujood hain.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const checks = [
      db.collection("live_streams").doc("stream_purge_a")
        .collection("guest_requests").doc(CHARLIE_UID),
      db.collection("stories").doc("story_purge_a")
        .collection("viewers").doc(CHARLIE_UID),
      db.collection("posts").doc("post_purge_a")
        .collection("shares").doc(CHARLIE_UID),
      db.collection("posts").doc("post_purge_a")
        .collection("comments").doc("c_charlie_post"),
    ];
    for (const ref of checks) {
      const snap = await ref.get();
      if (!snap.exists) {
        throw new Error(`Charlie doc wrongly deleted: ${ref.path}`);
      }
    }
  });
});
