// Shared by verify-purchase and play-rtdn: read the purchase from Google and write our entitlement.
import { createClient } from "npm:@supabase/supabase-js@2";
import { acknowledge, getSubscription } from "./google.ts";
import { mapSubscription, sha256Hex } from "./play.ts";
import { getSubscriptionStatuses, mapAppleStatus } from "./apple.ts";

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
  let owner = m.userId;
  if (!owner) return { ok: false, error: "no_account_id" };
  if (owner !== expectedUser && await ownerIsGone(admin(), owner)) {
    if (!expectedUser) return { ok: false, error: "owner_deleted" }; // RTDN for a deleted account: nothing to update
    owner = expectedUser;
  }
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

/**
 * App Store purchase: [transactionId] from StoreKit 2. Apple's answer decides everything; the purchase must carry
 * appAccountToken = the caller's user id (set by the app at purchase time). The original transaction id is the
 * stable key of the subscription (stored hashed, like Play tokens, prefixed so the two stores never collide).
 */
/**
 * The account a store purchase was made from no longer exists (the user deleted it and signed in again, which
 * creates a new account). Then the subscription — still paid for on the same store account — moves to the caller.
 * A purchase whose original account still exists is never moved.
 */
async function ownerIsGone(db: ReturnType<typeof admin>, userId: string): Promise<boolean> {
  const { data, error } = await db.auth.admin.getUserById(userId);
  if (error) return /not.?found/i.test(error.message) || (error as { status?: number }).status === 404;
  return !data?.user;
}

export async function syncApplePurchase(transactionId: string, expectedUser: string | null): Promise<SyncResult> {
  const r = await getSubscriptionStatuses(transactionId);
  if (!r) return { ok: false, error: "invalid_purchase" };
  const m = mapAppleStatus(r, Deno.env.get("APPLE_BUNDLE_ID") ?? "");
  if (!m || !m.originalTransactionId || !m.status || !m.expiresAt) return { ok: false, error: "invalid_purchase" };
  const tokenHash = await sha256Hex("apple:" + m.originalTransactionId);
  const db = admin();
  let owner = m.userId;
  if (!owner) {
    const { data } = await db.rpc("purchase_owner", { p_token_hash: tokenHash });
    owner = (data as string | null) ?? null;
  }
  if (!owner) return { ok: false, error: "no_account_id" };
  if (owner !== expectedUser && await ownerIsGone(db, owner)) {
    if (!expectedUser) return { ok: false, error: "owner_deleted" }; // notification for a deleted account
    owner = expectedUser;
  }
  if (expectedUser && owner !== expectedUser) {
    // Short id prefixes only: enough to compare in the logs, not enough to identify anyone.
    console.warn(`apple owner mismatch: token=${(m.userId ?? "none").slice(0, 8)} stored=${owner.slice(0, 8)} caller=${expectedUser.slice(0, 8)}`);
    return { ok: false, error: "purchase_belongs_to_other_account" };
  }
  const { error } = await db.rpc("apply_play_purchase", {
    p_user: owner, p_token_hash: tokenHash, p_product: m.productId, p_status: m.status, p_expires: m.expiresAt,
  });
  if (error) {
    console.warn("apple apply_play_purchase:", error.message.slice(0, 120));
    return { ok: false, error: error.message.includes("token_owned_by_other") ? "token_owned_by_other" : "db_error" };
  }
  const pro = m.status === "active" || m.status === "grace" || m.status === "canceled";
  return { ok: true, pro, pending: false, status: m.status, expiresAt: m.expiresAt };
}
