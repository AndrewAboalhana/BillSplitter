const assertEquals = (a: unknown, b: unknown) => { if (JSON.stringify(a) !== JSON.stringify(b)) throw new Error(`${JSON.stringify(a)} != ${JSON.stringify(b)}`); };
import { jwsPayload, mapAppleStatus, notificationTransactionId } from "./apple.ts";

const enc = (o: unknown) => btoa(JSON.stringify(o)).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
const jws = (o: unknown) => `e30.${enc(o)}.sig`;
const BID = "com.aa.split";
const now = new Date("2026-12-21T00:00:00Z");
const tx = (over: Record<string, unknown> = {}) => jws({ originalTransactionId: "100", productId: "split_pro_monthly", bundleId: BID,
  appAccountToken: "AAAAAAAA-BBBB-CCCC-DDDD-EEEEEEEEEEEE", expiresDate: now.getTime() + 86400e3, ...over });

Deno.test("payload decode", () => assertEquals(jwsPayload<{ a: number }>(jws({ a: 1 }))?.a, 1));
Deno.test("active maps with lowercased account", () => {
  const m = mapAppleStatus({ bundleId: BID, data: [{ lastTransactions: [{ status: 1, signedTransactionInfo: tx() }] }] }, BID, now)!;
  assertEquals([m.status, m.userId, m.originalTransactionId], ["active", "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee", "100"]);
});
Deno.test("grace, revoked, expired, retry", () => {
  const s = (st: number, o = {}) => mapAppleStatus({ data: [{ lastTransactions: [{ status: st, signedTransactionInfo: tx(o) }] }] }, BID, now)!.status;
  assertEquals([s(4), s(5), s(2), s(3), s(1, { expiresDate: now.getTime() - 1 })], ["grace", "revoked", "expired", "expired", "expired"]);
});
Deno.test("other bundle ignored", () => {
  assertEquals(mapAppleStatus({ bundleId: "x.y", data: [] }, BID, now), null);
  assertEquals(mapAppleStatus({ data: [{ lastTransactions: [{ status: 1, signedTransactionInfo: tx({ bundleId: "x.y" }) }] }] }, BID, now), null);
});
Deno.test("notification tx id", () => assertEquals(notificationTransactionId(jws({ data: { signedTransactionInfo: tx() } })), "100"));
