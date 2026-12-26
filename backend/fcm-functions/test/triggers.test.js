const { test } = require("node:test");
const assert = require("node:assert/strict");
const { _testHandlers } = require("../index.js");

function createFakeServices({
  tokensByUser = {},
  privateAccountByUser = {},
  failTokenIndexes = [],
  conversationsById = {
    dm_alice_bob: { participantUids: ["alice_uid", "bob_uid"] },
  },
} = {}) {
  const sentMessages = [];
  const deletedRefs = [];

  const db = {
    collection(name) {
      if (name === "conversations") {
        return {
          doc(id) {
            return {
              async get() {
                const data = conversationsById[id];
                return { exists: Boolean(data), data: () => data };
              },
            };
          },
        };
      }
      if (name === "users") {
        return {
          doc(uid) {
            return {
              collection(sub) {
                if (sub === "private") {
                  return {
                    doc() {
                      return {
                        async get() {
                          const data = privateAccountByUser[uid];
                          return {
                            exists: Boolean(data),
                            data: () => data,
                          };
                        },
                      };
                    },
                  };
                }
                if (sub === "fcm_tokens") {
                  return {
                    async get() {
                      const items = (tokensByUser[uid] || []).map((t, i) => ({
                        data: () => ({ token: t }),
                        ref: {
                          id: `tok_${i}`,
                          async delete() {
                            deletedRefs.push({ uid, token: t });
                          },
                        },
                      }));
                      return {
                        forEach(cb) {
                          items.forEach(cb);
                        },
                      };
                    },
                  };
                }
                throw new Error(`Unexpected subcollection: ${sub}`);
              },
            };
          },
        };
      }
      throw new Error(`Unexpected collection: ${name}`);
    },
  };

  const messaging = {
    async sendEachForMulticast(payload) {
      sentMessages.push(payload);
      const responses = payload.tokens.map((_, idx) =>
        failTokenIndexes.includes(idx)
          ? {
              success: false,
              error: { code: "messaging/registration-token-not-registered" },
            }
          : { success: true }
      );
      return {
        successCount: responses.filter((r) => r.success).length,
        failureCount: responses.filter((r) => !r.success).length,
        responses,
      };
    },
  };

  return { db, messaging, sentMessages, deletedRefs };
}

test("onCallCreated sends high-priority voice and video call pushes on tj_calls_channel", async () => {
  const services = createFakeServices({
    tokensByUser: { bob_uid: ["token_bob_phone_123456"] },
  });

  const voiceRes = await _testHandlers.handleCallCreated(services, "call_voice_1", {
    callerId: "alice_uid",
    callerName: "Alice",
    calleeId: "bob_uid",
    callType: "voice",
    status: "ringing",
  });
  assert.equal(voiceRes.sentCount, 1);

  const videoRes = await _testHandlers.handleCallCreated(services, "call_video_1", {
    callerId: "alice_uid",
    callerName: "Alice",
    calleeId: "bob_uid",
    callType: "video",
    status: "ringing",
  });
  assert.equal(videoRes.sentCount, 1);

  assert.equal(services.sentMessages.length, 2);
  // Data-only: no notification payload, app renders on the Calls channel.
  assert.equal(services.sentMessages[0].notification, undefined);
  assert.equal(services.sentMessages[0].data.title, "Incoming Voice Call");
  assert.equal(services.sentMessages[0].data.dedupKey, "n_call_call_voice_1");
  assert.equal(services.sentMessages[0].android.priority, "high");
  assert.equal(services.sentMessages[0].android.priority, "high");
  assert.equal(services.sentMessages[0].data.callType, "voice");
  assert.equal(services.sentMessages[0].data.callId, "call_voice_1");

  assert.equal(services.sentMessages[1].data.title, "Incoming Video Call");
  assert.equal(services.sentMessages[1].data.callType, "video");
  assert.equal(services.sentMessages[1].data.callId, "call_video_1");
});

test("onMessageCreated pushes to recipient with conversationId, skips call_log and sender", async () => {
  const services = createFakeServices({
    tokensByUser: {
      alice_uid: ["token_alice_123456"],
      bob_uid: ["token_bob_123456"],
    },
  });

  const msgRes = await _testHandlers.handleMessageCreated(
    services,
    "dm_alice_bob",
    "msg_1",
    {
      senderId: "alice_uid",
      senderName: "Alice",
      text: "Are you free?",
      messageType: "text",
      participantUids: ["alice_uid", "bob_uid"],
    }
  );
  assert.equal(msgRes.sentCount, 1);
  assert.equal(services.sentMessages.length, 1);
  assert.deepEqual(services.sentMessages[0].tokens, ["token_bob_123456"]);
  assert.equal(services.sentMessages[0].data.type, "message");
  assert.equal(services.sentMessages[0].data.conversationId, "dm_alice_bob");
  // Push body is generic and must not leak the message text.
  assert.equal(services.sentMessages[0].notification, undefined);
  assert.equal(services.sentMessages[0].data.body, "Sent you a message");
  assert.equal(JSON.stringify(services.sentMessages[0]).includes("Are you free?"), false);
  assert.equal(services.sentMessages[0].android.priority, "high");
  assert.match(services.sentMessages[0].data.dedupKey, /^n_message_/);

  const callLogRes = await _testHandlers.handleMessageCreated(
    services,
    "dm_alice_bob",
    "msg_log",
    {
      senderId: "alice_uid",
      senderName: "Alice",
      text: "Voice Call • 01:02",
      messageType: "call_log",
      participantUids: ["alice_uid", "bob_uid"],
    }
  );
  assert.equal(callLogRes.skipped, "call_log_or_empty");
  assert.equal(services.sentMessages.length, 1);
});

test("onFriendRequestCreated and onFriendRequestAccepted send distinct pushes to right targets", async () => {
  const services = createFakeServices({
    tokensByUser: {
      alice_uid: ["token_alice_123456"],
      bob_uid: ["token_bob_123456"],
    },
  });

  const reqRes = await _testHandlers.handleFriendRequestCreated(services, "alice_bob", {
    requesterId: "alice_uid",
    requesterName: "Alice",
    recipientId: "bob_uid",
    recipientName: "Bob",
    status: "pending",
  });
  assert.equal(reqRes.sentCount, 1);
  assert.equal(services.sentMessages[0].data.type, "friend_request");
  assert.deepEqual(services.sentMessages[0].tokens, ["token_bob_123456"]);

  const accRes = await _testHandlers.handleFriendRequestAccepted(
    services,
    "alice_bob",
    { status: "pending" },
    {
      requesterId: "alice_uid",
      requesterName: "Alice",
      recipientId: "bob_uid",
      recipientName: "Bob",
      status: "accepted",
    }
  );
  assert.equal(accRes.sentCount, 1);
  assert.equal(services.sentMessages[1].data.type, "friend_accepted");
  assert.equal(services.sentMessages[1].data.targetId, "bob_uid");
  assert.deepEqual(services.sentMessages[1].tokens, ["token_alice_123456"]);
});

test("Respects notificationsEnabled=false and prunes unregistered FCM tokens", async () => {
  const suppressed = createFakeServices({
    tokensByUser: { bob_uid: ["token_bob_123456"] },
    privateAccountByUser: { bob_uid: { notificationsEnabled: false } },
  });
  const suppressedRes = await _testHandlers.handleMessageCreated(
    suppressed,
    "dm_alice_bob",
    "msg_2",
    {
      senderId: "alice_uid",
      senderName: "Alice",
      text: "Hello",
      messageType: "text",
      participantUids: ["alice_uid", "bob_uid"],
    }
  );
  assert.equal(suppressedRes.sentCount, 0);
  assert.equal(suppressed.sentMessages.length, 0);

  const staleCleanup = createFakeServices({
    tokensByUser: { bob_uid: ["good_token_12345", "dead_token_12345"] },
    failTokenIndexes: [1],
  });
  const cleanupRes = await _testHandlers.handleFriendRequestCreated(
    staleCleanup,
    "alice_bob",
    {
      requesterId: "alice_uid",
      requesterName: "Alice",
      recipientId: "bob_uid",
      status: "pending",
    }
  );
  assert.equal(cleanupRes.sentCount, 1);
  assert.equal(cleanupRes.cleanedTokens, 1);
  assert.deepEqual(staleCleanup.deletedRefs, [
    { uid: "bob_uid", token: "dead_token_12345" },
  ]);
});
