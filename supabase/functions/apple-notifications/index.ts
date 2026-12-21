// App Store Server Notifications v2 (renewals, expiry, refunds, grace period).
// Apple posts { signedPayload }. We don't trust its contents: we only take the original transaction id from it
// and ask Apple's App Store Server API for the real status (syncApplePurchase), then answer 200.
// Protected by a shared secret in the URL (?secret=…, env APPLE_NOTIFY_SECRET) so random callers can't make us call Apple.
import { timingSafeEqual } from "../_shared/play.ts";
import { notificationTransactionId } from "../_shared/apple.ts";
import { syncApplePurchase } from "../_shared/sync.ts";

Deno.serve(async (req) => {
  if (req.method !== "POST") return new Response("method_not_allowed", { status: 405 });
  const secret = new URL(req.url).searchParams.get("secret") ?? "";
  const expected = Deno.env.get("APPLE_NOTIFY_SECRET") ?? "";
  if (!expected || !timingSafeEqual(secret, expected)) return new Response("forbidden", { status: 403 });
  let txId: string | null = null;
  try { txId = notificationTransactionId((await req.json())?.signedPayload ?? ""); } catch { return new Response("ignored", { status: 200 }); }
  if (!txId || !/^\d{1,30}$/.test(txId)) return new Response("ok", { status: 200 }); // TEST notifications etc.
  try {
    const r = await syncApplePurchase(txId, null);
    if (!r.ok && r.error === "db_error") return new Response("retry", { status: 500 });
    return new Response("ok", { status: 200 });
  } catch {
    return new Response("retry", { status: 500 }); // Apple retries
  }
});
