/**
 * Server-Side FCM Push Notification Triggers for TJ CHATT (Cloud Functions v2).
 *
 * Targets the named Firestore database:
 *   ai-studio-android-tjchatt-755102b5-4278-44a6-bcda-da253cb15433
 *
 * Sends high-priority FCM pushes (with Android notification + data payload so
 * delivery works in foreground, background, and after app swipe-away) for:
 *  1. Incoming voice calls (calls/{callId} onCreate)
 *  2. Incoming video calls (calls/{callId} onCreate)
 *  3. New chat messages (conversations/{conversationId}/messages/{messageId} onCreate)
 *  4. Friend requests (friendships/{friendshipId} onCreate)
 *  5. Friend request acceptance (friendships/{friendshipId} onUpdate)
 */
const PROJECT_ID =
  process.env.FIREBASE_PROJECT_ID ||
  process.env.GCLOUD_PROJECT ||
  "gen-lang-client-0220970957";
const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-tjchatt-755102b5-4278-44a6-bcda-da253cb15433";
const REGION = process.env.FUNCTION_REGION || "asia-south1";

function getServices() {
  const { initializeApp, getApps } = require("firebase-admin/app");
  const { getFirestore } = require("firebase-admin/firestore");
  const { getMessaging } = require("firebase-admin/messaging");
  if (getApps().length === 0) {
    initializeApp({ projectId: PROJECT_ID });
  }
  return {
    db: getFirestore(DATABASE_ID),
    messaging: getMessaging(),
  };
}

function asStringData(obj) {
  const out = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== undefined && v !== null) {
      out[k] = String(v);
    }
  }
  return out;
}

async function sendPushToUser(
  { db, messaging },
  recipientId,
  {
    type,
    title,
    body,
    channelId = "tj_alerts_channel",
    tag,
    targetId = "",
    conversationId = "",
    callId = "",
    callType = "",
    senderId = "",
    senderName = "",
    ttlSeconds = 3600,
  }
) {
  if (!recipientId || recipientId === senderId) {
    return { sentCount: 0, skipped: "self_or_empty" };
  }

  // Respect user's private notification preference when configured
  try {
    const privSnap = await db
      .collection("users")
      .doc(recipientId)
      .collection("private")
      .doc("account")
      .get();
    if (privSnap.exists && privSnap.data()?.notificationsEnabled === false) {
      return { sentCount: 0, skipped: "notifications_disabled" };
    }
  } catch {
    // Proceed if private doc is not yet created
  }

  const tokensSnap = await db
    .collection("users")
    .doc(recipientId)
    .collection("fcm_tokens")
    .get();

  const tokenDocs = [];
  tokensSnap.forEach((doc) => {
    const token = doc.data()?.token;
    if (typeof token === "string" && token.trim().length > 0) {
      tokenDocs.push({ docRef: doc.ref, token: token.trim() });
    }
  });

  if (tokenDocs.length === 0) {
    return { sentCount: 0, skipped: "no_tokens" };
  }

  const uniqueDocs = [];
  const seenTokens = new Set();
  for (const item of tokenDocs) {
    if (!seenTokens.has(item.token)) {
      seenTokens.add(item.token);
      uniqueDocs.push(item);
    }
  }

  const dataPayload = asStringData({
    type,
    title,
    body,
    recipientId,
    senderId,
    senderName,
    targetId,
    conversationId,
    callId,
    callType,
  });

  const androidConfig = {
    priority: "high",
    ttl: ttlSeconds * 1000,
    notification: {
      channelId,
      tag: tag || `${type}_${targetId || callId || recipientId}`,
      defaultSound: true,
      clickAction: "OPEN_MAIN_ACTIVITY",
    },
  };

  const response = await messaging.sendEachForMulticast({
    tokens: uniqueDocs.map((d) => d.token),
    notification: { title, body },
    data: dataPayload,
    android: androidConfig,
  });

  // Clean up invalid / unregistered FCM tokens automatically
  const cleanupTasks = [];
  if (Array.isArray(response?.responses)) {
    response.responses.forEach((resp, idx) => {
      if (!resp.success) {
        const code = resp.error?.code || "";
        if (
          code === "messaging/registration-token-not-registered" ||
          code === "messaging/invalid-registration-token"
        ) {
          cleanupTasks.push(uniqueDocs[idx].docRef.delete().catch(() => {}));
        }
      }
    });
  }
  await Promise.all(cleanupTasks);

  return {
    sentCount: response?.successCount || 0,
    failureCount: response?.failureCount || 0,
    cleanedTokens: cleanupTasks.length,
  };
}

async function handleCallCreated(services, callId, callData) {
  if (!callData || callData.status !== "ringing" || !callData.calleeId) {
    return { sentCount: 0, skipped: "not_ringing_call" };
  }
  const callType = callData.callType === "video" ? "video" : "voice";
  const callerName = callData.callerName || "TJ Friend";
  return sendPushToUser(services, callData.calleeId, {
    type: "call",
    title: callType === "video" ? "Incoming Video Call" : "Incoming Voice Call",
    body: `${callerName} is calling you on TJ CHATT`,
    channelId: "tj_calls_channel",
    tag: `call_${callId}`,
    targetId: callData.callerId || "",
    callId,
    callType,
    senderId: callData.callerId || "",
    senderName: callerName,
    ttlSeconds: 45,
  });
}

async function handleMessageCreated(services, conversationId, messageId, msgData) {
  if (!msgData || msgData.messageType === "call_log") {
    return { sentCount: 0, skipped: "call_log_or_empty" };
  }
  const senderId = msgData.senderId || "";
  const senderName = msgData.senderName || "TJ Friend";
  const participants = Array.isArray(msgData.participantUids)
    ? msgData.participantUids.filter((uid) => uid && uid !== senderId)
    : [];
  if (participants.length === 0) {
    return { sentCount: 0, skipped: "no_recipients" };
  }

  let preview = msgData.text || "";
  if (msgData.messageType === "image") {
    preview = preview ? `📷 ${preview}` : "📷 Sent a photo";
  } else if (msgData.messageType === "voice_note") {
    preview = `🎤 Voice message (${msgData.durationSec || 0}s)`;
  }

  const results = await Promise.all(
    participants.map((recipientId) =>
      sendPushToUser(services, recipientId, {
        type: "message",
        title: senderName,
        body: preview.slice(0, 180) || "Sent you a message",
        channelId: "tj_alerts_channel",
        tag: `msg_${conversationId}`,
        targetId: conversationId,
        conversationId,
        senderId,
        senderName,
      })
    )
  );
  return {
    sentCount: results.reduce((sum, r) => sum + (r.sentCount || 0), 0),
    results,
  };
}

async function handleFriendRequestCreated(services, friendshipId, data) {
  if (!data || data.status !== "pending" || !data.recipientId) {
    return { sentCount: 0, skipped: "not_pending" };
  }
  const requesterName = data.requesterName || "Someone";
  return sendPushToUser(services, data.recipientId, {
    type: "friend_request",
    title: "New Friend Request",
    body: `${requesterName} sent you a friend request`,
    channelId: "tj_alerts_channel",
    tag: `fr_${friendshipId}`,
    targetId: data.requesterId || "",
    senderId: data.requesterId || "",
    senderName: requesterName,
  });
}

async function handleFriendRequestAccepted(services, friendshipId, beforeData, afterData) {
  if (
    !beforeData ||
    !afterData ||
    beforeData.status !== "pending" ||
    afterData.status !== "accepted" ||
    !afterData.requesterId
  ) {
    return { sentCount: 0, skipped: "not_accepted_transition" };
  }
  const accepterName = afterData.recipientName || "Your friend";
  return sendPushToUser(services, afterData.requesterId, {
    type: "friend_accepted",
    title: "Friend Request Accepted",
    body: `${accepterName} accepted your friend request`,
    channelId: "tj_alerts_channel",
    tag: `fra_${friendshipId}`,
    targetId: afterData.recipientId || "",
    senderId: afterData.recipientId || "",
    senderName: accepterName,
  });
}

let functionsFirestore = null;
try {
  functionsFirestore = require("firebase-functions/v2/firestore");
} catch (err) {
  if (err?.code !== "MODULE_NOT_FOUND") throw err;
}

if (functionsFirestore) {
  const { onDocumentCreated, onDocumentUpdated } = functionsFirestore;

  exports.onCallCreated = onDocumentCreated(
    {
      document: "calls/{callId}",
      database: DATABASE_ID,
      region: REGION,
    },
    async (event) => {
      const data = event.data?.data();
      await handleCallCreated(getServices(), event.params.callId, data);
    }
  );

  exports.onMessageCreated = onDocumentCreated(
    {
      document: "conversations/{conversationId}/messages/{messageId}",
      database: DATABASE_ID,
      region: REGION,
    },
    async (event) => {
      const data = event.data?.data();
      await handleMessageCreated(
        getServices(),
        event.params.conversationId,
        event.params.messageId,
        data
      );
    }
  );

  exports.onFriendRequestCreated = onDocumentCreated(
    {
      document: "friendships/{friendshipId}",
      database: DATABASE_ID,
      region: REGION,
    },
    async (event) => {
      const data = event.data?.data();
      await handleFriendRequestCreated(getServices(), event.params.friendshipId, data);
    }
  );

  exports.onFriendRequestAccepted = onDocumentUpdated(
    {
      document: "friendships/{friendshipId}",
      database: DATABASE_ID,
      region: REGION,
    },
    async (event) => {
      const before = event.data?.before?.data();
      const after = event.data?.after?.data();
      await handleFriendRequestAccepted(
        getServices(),
        event.params.friendshipId,
        before,
        after
      );
    }
  );
}

// Export core trigger handlers for automated testing
exports._testHandlers = {
  handleCallCreated,
  handleMessageCreated,
  handleFriendRequestCreated,
  handleFriendRequestAccepted,
  sendPushToUser,
};
