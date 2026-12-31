// deno test supabase/functions/_shared/push_test.ts
import { buildMessage } from "./push.ts";
const assert = (c: unknown, m: string) => { if (!c) throw new Error(m); };
const row = { id: "n", kind: "shop_urgent", group_id: "g", title_ar: "t", body_ar: "b", data: { channel: "urgent", tag: "item:1", item_id: "1", actions: "claim,decline", route: "home_shop", keys: ["milk"] } };

Deno.test("android with buttons is data-only and wakes the phone", () => {
  // deno-lint-ignore no-explicit-any
  const m = buildMessage(row, "T", "android") as any;
  assert(!m.notification && m.data.title === "t" && m.data.actions === "claim,decline" && m.data.keys === '["milk"]' && m.android.priority === "HIGH", "android");
  assert(Object.values(m.data).every((v) => typeof v === "string"), "FCM data must be strings");
});
Deno.test("ios urgent breaks through, replaces by tag, has its buttons", () => {
  // deno-lint-ignore no-explicit-any
  const m = buildMessage(row, "T", "ios") as any;
  assert(m.notification && m.apns.payload.aps["interruption-level"] === "time-sensitive" && m.apns.headers["apns-collapse-id"] === "item:1" && m.apns.payload.aps.category === "claim_decline" && m.apns.payload.aps["content-available"] === 1, "ios");
});
Deno.test("quiet makes no sound; old rows keep the activity channel", () => {
  // deno-lint-ignore no-explicit-any
  const q = buildMessage({ ...row, data: { channel: "quiet" } }, "T", "ios") as any, o = buildMessage({ ...row, data: null }, "T", "android") as any;
  assert(!("sound" in q.apns.payload.aps) && o.android.notification.channel_id === "split_activity" && !("tag" in o.android.notification), "channels");
});
