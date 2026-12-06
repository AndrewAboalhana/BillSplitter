// Pure helpers for Google Play subscriptions (no network) so they can be unit-tested.

export type Status = "active" | "grace" | "canceled" | "expired" | "revoked";

export interface PlaySubscription {
  subscriptionState?: string;
  acknowledgementState?: string;
  lineItems?: { productId?: string; expiryTime?: string }[];
  externalAccountIdentifiers?: { obfuscatedExternalAccountId?: string };
}

export interface Mapped {
  /** null = no entitlement yet (e.g. payment still pending). */
  status: Status | null;
  pending: boolean;
  productId: string;
  expiresAt: string | null;
  userId: string | null;
  needsAck: boolean;
}

/** Maps subscriptionsv2 state to our entitlement status. Access = active | grace | canceled (until expiry). */
export function mapSubscription(s: PlaySubscription, now = new Date()): Mapped {
  const item = s.lineItems?.[0];
  const expiresAt = item?.expiryTime ?? null;
  const base = {
    productId: item?.productId ?? "",
    expiresAt,
    userId: s.externalAccountIdentifiers?.obfuscatedExternalAccountId ?? null,
  };
  const pendingAck = s.acknowledgementState === "ACKNOWLEDGEMENT_STATE_PENDING";
  const expired = !expiresAt || new Date(expiresAt) <= now;
  switch (s.subscriptionState) {
    case "SUBSCRIPTION_STATE_ACTIVE":
      return { ...base, status: expired ? "expired" : "active", pending: false, needsAck: pendingAck && !expired };
    case "SUBSCRIPTION_STATE_CANCELED": // user cancelled, access until expiry
      return { ...base, status: expired ? "expired" : "canceled", pending: false, needsAck: false };
    case "SUBSCRIPTION_STATE_IN_GRACE_PERIOD":
      return { ...base, status: expired ? "expired" : "grace", pending: false, needsAck: pendingAck && !expired };
    case "SUBSCRIPTION_STATE_PENDING": // slow payment methods (carrier billing, cash)
      return { ...base, status: null, pending: true, needsAck: false };
    default: // ON_HOLD, PAUSED, EXPIRED, unknown
      return { ...base, status: "expired", pending: false, needsAck: false };
  }
}

export async function sha256Hex(text: string): Promise<string> {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

export interface RtdnMessage {
  kind: "subscription" | "voided" | "test" | "other";
  packageName?: string;
  purchaseToken?: string;
  subscriptionId?: string;
  notificationType?: number;
}

/** Decodes the Pub/Sub push body sent by Google Play RTDN. */
export function parseRtdn(body: { message?: { data?: string } }): RtdnMessage {
  const data = body?.message?.data;
  if (!data) return { kind: "other" };
  let p: any;
  try {
    p = JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(data), (c) => c.charCodeAt(0))));
  } catch {
    return { kind: "other" };
  }
  if (p.testNotification) return { kind: "test", packageName: p.packageName };
  if (p.subscriptionNotification) {
    const n = p.subscriptionNotification;
    return {
      kind: "subscription", packageName: p.packageName, purchaseToken: n.purchaseToken,
      subscriptionId: n.subscriptionId, notificationType: n.notificationType,
    };
  }
  if (p.voidedPurchaseNotification) {
    return { kind: "voided", packageName: p.packageName, purchaseToken: p.voidedPurchaseNotification.purchaseToken };
  }
  return { kind: "other", packageName: p.packageName };
}

export function timingSafeEqual(a: string, b: string): boolean {
  const x = new TextEncoder().encode(a), y = new TextEncoder().encode(b);
  let d = x.length ^ y.length;
  for (let i = 0; i < Math.max(x.length, y.length); i++) d |= (x[i] ?? 0) ^ (y[i] ?? 0);
  return d === 0;
}
