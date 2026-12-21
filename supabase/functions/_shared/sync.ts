// Shared by verify-purchase and play-rtdn: read the purchase from Google and write our entitlement.
import { createClient } from "npm:@supabase/supabase-js@2";
import { acknowledge, getSubscription } from "./google.ts";
import { mapSubscription, sha256Hex } from "./play.ts";

export const admin = () =>
  createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!, { auth: { persistSession: false } });

export type SyncResult =
  | { ok: true; pro: boolean; pending: boolean; status: string | null; expiresAt: string | null }
  | { ok: false; error: string };

/**
 * expectedUser: the caller (verify-purchase). For RTDN it is null and the owner comes from the purchase itself
 * (obfuscatedExternalAccountId = Supabase user id, set by the app at purchase time).
 */
export async function syncPurchase(purchaseToken: string, expectedUser: string | null): Promise<SyncResult> {
  const sub = await getSubscription(purchaseToken);
  if (!sub) return { ok: false, error: "invalid_purchase" };
  const m = mapSubscription(sub);
  const owner = m.userId;
  if (!owner) return { ok: false, error: "no_account_id" };
  if (expectedUser && owner !== expectedUser) return { ok: false, error: "purchase_belongs_to_other_account" };
  if (m.pending || !m.status || !m.expiresAt) return { ok: true, pro: false, pending: m.pending, status: null, expiresAt: null };

  const db = admin();
  const { error } = await db.rpc("apply_play_purchase", {
    p_user: owner, p_token_hash: await sha256Hex(purchaseToken), p_product: m.productId,
    p_status: m.status, p_expires: m.expiresAt,
  });
  if (error) return { ok: false, error: error.message.includes("token_owned_by_other") ? "token_owned_by_other" : "db_error" };
  if (m.needsAck) await acknowledge(m.productId, purchaseToken);
  const pro = m.status === "active" || m.status === "grace" || m.status === "canceled";
  return { ok: true, pro, pending: false, status: m.status, expiresAt: m.expiresAt };
}
