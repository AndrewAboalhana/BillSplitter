import { mapSubscription, parseRtdn, timingSafeEqual } from "./play.ts";
const assert = (c: boolean, m: string) => { if (!c) throw new Error(m); };
const future = new Date(Date.now() + 86400_000).toISOString(), past = new Date(Date.now() - 86400_000).toISOString();
const sub = (state: string, exp: string, ack = "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED") => ({
  subscriptionState: state, acknowledgementState: ack,
  lineItems: [{ productId: "pro_monthly", expiryTime: exp }],
  externalAccountIdentifiers: { obfuscatedExternalAccountId: "u1" },
});
Deno.test("active", () => { const m = mapSubscription(sub("SUBSCRIPTION_STATE_ACTIVE", future, "ACKNOWLEDGEMENT_STATE_PENDING")); assert(m.status === "active" && m.needsAck && m.userId === "u1", "active"); });
Deno.test("canceled keeps access until expiry", () => {
  assert(mapSubscription(sub("SUBSCRIPTION_STATE_CANCELED", future)).status === "canceled", "canceled");
  assert(mapSubscription(sub("SUBSCRIPTION_STATE_CANCELED", past)).status === "expired", "canceled past");
});
Deno.test("grace", () => assert(mapSubscription(sub("SUBSCRIPTION_STATE_IN_GRACE_PERIOD", future)).status === "grace", "grace"));
Deno.test("pending has no entitlement", () => { const m = mapSubscription(sub("SUBSCRIPTION_STATE_PENDING", future)); assert(m.status === null && m.pending, "pending"); });
Deno.test("on hold / expired / unknown", () => {
  for (const s of ["SUBSCRIPTION_STATE_ON_HOLD", "SUBSCRIPTION_STATE_PAUSED", "SUBSCRIPTION_STATE_EXPIRED", "X"]) assert(mapSubscription(sub(s, future)).status === "expired", s);
});
Deno.test("active but past expiry is expired", () => assert(mapSubscription(sub("SUBSCRIPTION_STATE_ACTIVE", past)).status === "expired", "past"));
Deno.test("parse rtdn", () => {
  const enc = (o: unknown) => ({ message: { data: btoa(JSON.stringify(o)) } });
  assert(parseRtdn(enc({ packageName: "p", testNotification: { version: "1.0" } })).kind === "test", "test");
  const s = parseRtdn(enc({ packageName: "p", subscriptionNotification: { notificationType: 2, purchaseToken: "t", subscriptionId: "pro_monthly" } }));
  assert(s.kind === "subscription" && s.purchaseToken === "t" && s.notificationType === 2, "sub");
  assert(parseRtdn(enc({ packageName: "p", voidedPurchaseNotification: { purchaseToken: "t" } })).kind === "voided", "voided");
  assert(parseRtdn({}).kind === "other" && parseRtdn({ message: { data: "!!" } }).kind === "other", "garbage");
});
Deno.test("timingSafeEqual", () => { assert(timingSafeEqual("abc", "abc") && !timingSafeEqual("abc", "abd") && !timingSafeEqual("abc", "ab"), "eq"); });
