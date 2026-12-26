// Run: node --test backend/worker-feedback/feedback-route.test.js
import { test } from "node:test";
import assert from "node:assert/strict";
import {
  feedbackDayKey,
  handleFeedback,
  validateFeedbackPayload,
} from "./feedback-route.js";

function feedbackRequest(body) {
  return new Request("https://worker.example/feedback", {
    method: "POST",
    headers: { "content-type": "application/json", authorization: "Bearer token" },
    body: JSON.stringify(body),
  });
}

test("validateFeedbackPayload accepts the app payload and rejects junk", () => {
  assert.equal(validateFeedbackPayload({ feedbackId: "fb_abc123", category: "bug" }), null);
  assert.ok(validateFeedbackPayload(null));
  assert.ok(validateFeedbackPayload({ feedbackId: "../etc", category: "bug" }));
  assert.ok(validateFeedbackPayload({ feedbackId: "fb_1", category: "spam" }));
  assert.ok(validateFeedbackPayload({ category: "bug" }));
});

test("feedbackDayKey is the UTC day", () => {
  assert.equal(feedbackDayKey(Date.UTC(2026, 11, 26, 23, 59)), "2026-12-26");
  assert.equal(feedbackDayKey(Date.UTC(2027, 0, 5, 0, 1)), "2027-01-05");
});

test("handleFeedback requires a valid token", async () => {
  const res = await handleFeedback(
    feedbackRequest({ feedbackId: "fb_1", category: "bug" }),
    {},
    { verifyIdToken: async () => { throw new Error("bad token"); } }
  );
  assert.equal(res.status, 401);
});

test("handleFeedback succeeds without admin uid (notified:false)", async () => {
  const res = await handleFeedback(
    feedbackRequest({ feedbackId: "fb_2", category: "idea" }),
    {},
    { verifyIdToken: async () => "user-1" }
  );
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { ok: true, notified: false });
});

test("handleFeedback notifies the configured admin", async () => {
  const calls = [];
  const res = await handleFeedback(
    feedbackRequest({ feedbackId: "fb_3", category: "ai" }),
    { FEEDBACK_ADMIN_UID: "admin-uid" },
    {
      verifyIdToken: async () => "user-2",
      notifyAdmin: async (adminUid, payload) => calls.push([adminUid, payload]),
    }
  );
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { ok: true, notified: true });
  assert.equal(calls.length, 1);
  assert.equal(calls[0][0], "admin-uid");
  assert.equal(calls[0][1].feedbackId, "fb_3");
});

test("handleFeedback caps pings at 5 per user per day", async () => {
  const deps = { verifyIdToken: async () => "spammer" };
  for (let i = 0; i < 5; i += 1) {
    const res = await handleFeedback(
      feedbackRequest({ feedbackId: `fb_s${i}`, category: "general" }),
      {},
      deps
    );
    assert.equal(res.status, 200);
  }
  const sixth = await handleFeedback(
    feedbackRequest({ feedbackId: "fb_s6", category: "general" }),
    {},
    deps
  );
  assert.equal(sixth.status, 429);
});
