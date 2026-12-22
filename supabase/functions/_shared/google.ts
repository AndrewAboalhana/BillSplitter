// Google Play Developer API access with a service account (secret GOOGLE_SERVICE_ACCOUNT_JSON).
import type { PlaySubscription } from "./play.ts";

const b64url = (data: ArrayBuffer | string) => {
  const bytes = typeof data === "string" ? new TextEncoder().encode(data) : new Uint8Array(data);
  let s = ""; bytes.forEach((b) => (s += String.fromCharCode(b)));
  return btoa(s).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
};

const cache = new Map<string, { token: string; exp: number }>();

/** OAuth token for the service account ([scope] defaults to the Play Developer API). */
export async function accessToken(scope = "https://www.googleapis.com/auth/androidpublisher"): Promise<string> {
  const cached = cache.get(scope);
  if (cached && cached.exp > Date.now() + 60_000) return cached.token;
  // GOOGLE_SERVICE_ACCOUNT_B64 (base64 of the JSON key, easy to set from PowerShell) or the raw JSON.
  const b64 = Deno.env.get("GOOGLE_SERVICE_ACCOUNT_B64");
  const raw = b64 ? new TextDecoder().decode(Uint8Array.from(atob(b64), (c) => c.charCodeAt(0))) : (Deno.env.get("GOOGLE_SERVICE_ACCOUNT_JSON") ?? "{}");
  const sa = JSON.parse(raw);
  if (!sa.private_key || !sa.client_email) throw new Error("google_not_configured");
  const now = Math.floor(Date.now() / 1000);
  const head = b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = b64url(JSON.stringify({
    iss: sa.client_email, scope,
    aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600,
  }));
  const pem = sa.private_key.replace(/-----[A-Z ]+-----/g, "").replace(/\s+/g, "");
  const key = await crypto.subtle.importKey(
    "pkcs8", Uint8Array.from(atob(pem), (c) => c.charCodeAt(0)),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(`${head}.${claim}`));
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: `${head}.${claim}.${b64url(sig)}`,
    }),
  });
  if (!res.ok) throw new Error(`google_token_${res.status}`);
  const j = await res.json();
  cache.set(scope, { token: j.access_token, exp: Date.now() + (j.expires_in ?? 3600) * 1000 });
  return j.access_token;
}

const pkg = () => Deno.env.get("PLAY_PACKAGE_NAME") ?? "";
const BASE = "https://androidpublisher.googleapis.com/androidpublisher/v3/applications";

export async function getSubscription(purchaseToken: string): Promise<PlaySubscription | null> {
  const res = await fetch(`${BASE}/${pkg()}/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`, {
    headers: { Authorization: `Bearer ${await accessToken()}` },
  });
  if (res.status === 404 || res.status === 400) return null; // unknown / malformed token
  if (!res.ok) throw new Error(`google_get_${res.status}`);
  return await res.json();
}

/** Play refunds a purchase that is not acknowledged within 3 days, so we acknowledge right after verifying. */
export async function acknowledge(productId: string, purchaseToken: string): Promise<void> {
  const res = await fetch(
    `${BASE}/${pkg()}/purchases/subscriptions/${encodeURIComponent(productId)}/tokens/${encodeURIComponent(purchaseToken)}:acknowledge`,
    { method: "POST", headers: { Authorization: `Bearer ${await accessToken()}`, "Content-Type": "application/json" }, body: "{}" },
  );
  if (!res.ok && res.status !== 400) throw new Error(`google_ack_${res.status}`); // 400 = already acknowledged
}
