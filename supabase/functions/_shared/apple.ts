// App Store (StoreKit 2) subscriptions. The app sends a transaction id; we never trust data from the device:
// the server asks Apple's App Store Server API (over TLS, authenticated with our In-App Purchase key) for the
// subscription status and reads the transaction from that answer.
// Secrets: APPLE_IAP_KEY_ID, APPLE_IAP_ISSUER_ID, APPLE_IAP_KEY_P8 (text of the .p8), APPLE_BUNDLE_ID.
import type { Status } from "./play.ts";

const b64url = (data: ArrayBuffer | string) => {
  const bytes = typeof data === "string" ? new TextEncoder().encode(data) : new Uint8Array(data);
  let s = ""; bytes.forEach((b) => (s += String.fromCharCode(b)));
  return btoa(s).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
};

/** Payload of a JWS (no signature check: only used on answers that came straight from Apple over TLS). */
export function jwsPayload<T = Record<string, unknown>>(jws: string): T | null {
  const part = jws?.split(".")[1];
  if (!part) return null;
  try {
    const b64 = part.replaceAll("-", "+").replaceAll("_", "/") + "===".slice((part.length + 3) % 4);
    return JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(b64), (c) => c.charCodeAt(0))));
  } catch { return null; }
}

/** ES256 JWT signed with an Apple .p8 key. [badKey] = error thrown when the secret isn't the full text of a .p8 file. */
export async function appleJwt(kid: string, claims: Record<string, unknown>, p8: string, badKey: string): Promise<string> {
  const head = b64url(JSON.stringify({ alg: "ES256", kid, typ: "JWT" }));
  const claim = b64url(JSON.stringify(claims));
  let key: CryptoKey;
  try {
    const der = Uint8Array.from(atob(p8.replace(/-----[A-Z ]+-----/g, "").replace(/\s+/g, "")), (c) => c.charCodeAt(0));
    key = await crypto.subtle.importKey("pkcs8", der, { name: "ECDSA", namedCurve: "P-256" }, false, ["sign"]);
  } catch {
    throw new Error(badKey);
  }
  // WebCrypto ECDSA returns r||s (IEEE P1363), which is exactly the JWS ES256 format.
  const sig = await crypto.subtle.sign({ name: "ECDSA", hash: "SHA-256" }, key, new TextEncoder().encode(`${head}.${claim}`));
  return `${head}.${claim}.${b64url(sig)}`;
}

function apiToken(): Promise<string> {
  const keyId = Deno.env.get("APPLE_IAP_KEY_ID"), issuer = Deno.env.get("APPLE_IAP_ISSUER_ID");
  const p8 = Deno.env.get("APPLE_IAP_KEY_P8"), bid = Deno.env.get("APPLE_BUNDLE_ID");
  if (!keyId || !issuer || !p8 || !bid) throw new Error("apple_not_configured");
  const now = Math.floor(Date.now() / 1000);
  return appleJwt(keyId, { iss: issuer, iat: now, exp: now + 1200, aud: "appstoreconnect-v1", bid }, p8, "apple_bad_p8");
}

const HOSTS = ["https://api.storekit.itunes.apple.com", "https://api.storekit-sandbox.itunes.apple.com"];

/** GET /inApps/v1/subscriptions/{transactionId}: production first, then sandbox (TestFlight / review). */
export async function getSubscriptionStatuses(transactionId: string): Promise<AppleStatusResponse | null> {
  const token = await apiToken();
  const errors: string[] = [];
  for (const host of HOSTS) {
    const env = host.includes("sandbox") ? "sandbox" : "prod";
    const res = await fetch(`${host}/inApps/v1/subscriptions/${encodeURIComponent(transactionId)}`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    if (res.ok) return await res.json();
    // Not in this environment (404/400), or production says 401 because the app isn't live on the App Store yet:
    // try the next environment (sandbox = TestFlight / App Review).
    errors.push(`apple_${res.status}_${env}: ${(await res.text()).slice(0, 80)}`);
  }
  // Neither environment knows it: a real auth problem shows as 401 in both.
  if (errors.some((e) => e.startsWith("apple_401_sandbox") || e.startsWith("apple_403"))) throw new Error(errors.join(" | "));
  return null;
}

export interface AppleStatusResponse {
  bundleId?: string;
  data?: { subscriptionGroupIdentifier?: string; lastTransactions?: { originalTransactionId?: string; status?: number; signedTransactionInfo?: string }[] }[];
}

export interface AppleTransaction {
  originalTransactionId?: string; productId?: string; bundleId?: string; appAccountToken?: string;
  expiresDate?: number; revocationDate?: number;
}

export interface AppleMapped {
  status: Status | null; productId: string; expiresAt: string | null; userId: string | null; originalTransactionId: string | null;
}

/**
 * Picks the newest subscription in the answer and maps Apple's status to ours.
 * Apple status: 1 active, 2 expired, 3 billing retry, 4 grace period, 5 revoked.
 */
export function mapAppleStatus(r: AppleStatusResponse, bundleId: string, now = new Date()): AppleMapped | null {
  if (r.bundleId && r.bundleId !== bundleId) return null;
  const items = (r.data ?? []).flatMap((g) => g.lastTransactions ?? [])
    .map((t) => ({ t, tx: jwsPayload<AppleTransaction>(t.signedTransactionInfo ?? "") }))
    .filter((x) => x.tx && x.tx.bundleId === bundleId)
    .sort((a, b) => (b.tx!.expiresDate ?? 0) - (a.tx!.expiresDate ?? 0));
  const best = items[0];
  if (!best) return null;
  const tx = best.tx!;
  const expiresAt = tx.expiresDate ? new Date(tx.expiresDate).toISOString() : null;
  const expired = !tx.expiresDate || tx.expiresDate <= now.getTime();
  let status: Status;
  switch (best.t.status) {
    case 1: status = expired ? "expired" : "active"; break;
    case 4: status = "grace"; break;
    case 5: status = "revoked"; break;
    default: status = "expired"; // 2 expired, 3 billing retry (no access)
  }
  if (tx.revocationDate) status = "revoked";
  return {
    status, productId: tx.productId ?? "", expiresAt: status === "revoked" ? now.toISOString() : expiresAt,
    userId: tx.appAccountToken ? tx.appAccountToken.toLowerCase() : null,
    originalTransactionId: tx.originalTransactionId ?? best.t.originalTransactionId ?? null,
  };
}

/** App Store Server Notifications v2: the original transaction id inside the (re-checked) payload. */
export function notificationTransactionId(signedPayload: string): string | null {
  const p = jwsPayload<{ data?: { signedTransactionInfo?: string; bundleId?: string } }>(signedPayload);
  const tx = jwsPayload<AppleTransaction>(p?.data?.signedTransactionInfo ?? "");
  return tx?.originalTransactionId ?? null;
}
