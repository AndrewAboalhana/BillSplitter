// Google Play Real-time developer notifications, delivered by a Pub/Sub PUSH subscription.
// Auth: shared secret in the query string (?secret=…, env RTDN_SECRET) because Pub/Sub cannot send a Supabase JWT.
// Always answer 2xx for things we deliberately ignore, otherwise Pub/Sub retries forever.
import { parseRtdn, sha256Hex, timingSafeEqual } from "../_shared/play.ts";
import { admin, syncPurchase } from "../_shared/sync.ts";

Deno.serve(async (req) => {
  if (req.method !== "POST") return new Response("method_not_allowed", { status: 405 });
  const secret = new URL(req.url).searchParams.get("secret") ?? "";
  const expected = Deno.env.get("RTDN_SECRET") ?? "";
  if (!expected || !timingSafeEqual(secret, expected)) return new Response("forbidden", { status: 403 });

  let msg;
  try { msg = parseRtdn(await req.json()); } catch { return new Response("ignored", { status: 200 }); }
  if (msg.packageName && msg.packageName !== Deno.env.get("PLAY_PACKAGE_NAME")) return new Response("other_package", { status: 200 });
  if (msg.kind === "test" || msg.kind === "other" || !msg.purchaseToken) return new Response("ok", { status: 200 });

  try {
    if (msg.kind === "voided") { // refund / chargeback: remove access now
      const db = admin();
      const hash = await sha256Hex(msg.purchaseToken);
      const { data: owner } = await db.rpc("purchase_owner", { p_token_hash: hash });
      if (owner) {
        await db.rpc("apply_play_purchase", {
          p_user: owner, p_token_hash: hash, p_product: "revoked", p_status: "revoked", p_expires: new Date().toISOString(),
        });
      }
      return new Response("ok", { status: 200 });
    }
    const r = await syncPurchase(msg.purchaseToken, null);
    // db/upstream problems -> 500 so Pub/Sub retries; permanent problems -> 200
    if (!r.ok && r.error === "db_error") return new Response("retry", { status: 500 });
    return new Response("ok", { status: 200 });
  } catch {
    return new Response("retry", { status: 500 });
  }
});
