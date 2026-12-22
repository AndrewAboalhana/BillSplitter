// App integrity for costly calls (scan-receipt).
// Android: Play Integrity token decoded by Google (service account, scope playintegrity), nonce bound to
// device + 10-minute window, app recognized by Play, device meets basic integrity.
// iOS: DeviceCheck token validated by Apple (ES256 JWT from a key with DeviceCheck enabled).
// INTEGRITY_MODE: "off" (skip), "log" (default: check + log, never block), "enforce" (block failures).
import { accessToken } from "./google.ts";

export type IntegrityMode = "off" | "log" | "enforce";
export type IntegrityResult = { ok: boolean; reason: string };

export const integrityMode = (get: (k: string) => string | undefined): IntegrityMode => {
  const m = (get("INTEGRITY_MODE") ?? "log").toLowerCase();
  return m === "off" || m === "enforce" ? m : "log";
};

const b64url = (bytes: Uint8Array | string) => {
  const b = typeof bytes === "string" ? new TextEncoder().encode(bytes) : bytes;
  let s = ""; b.forEach((x) => (s += String.fromCharCode(x)));
  return btoa(s).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
};

/** Same as the app's IntegrityNonce: base64url("scan:<device>:<10-minute bucket>"), no padding. */
export const expectedNonces = (deviceId: string, nowMs = Date.now()): string[] => {
  const b = Math.floor(nowMs / 600_000);
  return [b, b - 1].map((x) => b64url(`scan:${deviceId}:${x}`));
};

/** Pure verdict check on a decoded Play Integrity payload (unit-tested). */
export function checkPlayVerdict(p: any, nonces: string[], pkg: string, nowMs = Date.now()): IntegrityResult {
  const rd = p?.requestDetails ?? {};
  if (!nonces.includes(rd.nonce)) return { ok: false, reason: "play_nonce" };
  if (rd.requestPackageName !== pkg) return { ok: false, reason: "play_package" };
  if (Math.abs(nowMs - Number(rd.timestampMillis ?? 0)) > 15 * 60_000) return { ok: false, reason: "play_stale" };
  if (p?.appIntegrity?.appRecognitionVerdict !== "PLAY_RECOGNIZED") return { ok: false, reason: "play_app_" + (p?.appIntegrity?.appRecognitionVerdict ?? "none") };
  const dev: string[] = p?.deviceIntegrity?.deviceRecognitionVerdict ?? [];
  if (!dev.includes("MEETS_DEVICE_INTEGRITY") && !dev.includes("MEETS_BASIC_INTEGRITY")) return { ok: false, reason: "play_device" };
  return { ok: true, reason: "play_ok" };
}

async function verifyPlay(token: string, deviceId: string, get: (k: string) => string | undefined): Promise<IntegrityResult> {
  const pkg = get("PLAY_PACKAGE_NAME") ?? "";
  if (!pkg) return { ok: false, reason: "play_not_configured" };
  let bearer: string;
  try { bearer = await accessToken("https://www.googleapis.com/auth/playintegrity"); } catch { return { ok: false, reason: "play_not_configured" }; }
  const res = await fetch(`https://playintegrity.googleapis.com/v1/${pkg}:decodeIntegrityToken`, {
    method: "POST", headers: { Authorization: `Bearer ${bearer}`, "Content-Type": "application/json" },
    body: JSON.stringify({ integrity_token: token }),
  });
  if (!res.ok) return { ok: false, reason: `play_http_${res.status}` };
  const j = await res.json();
  return checkPlayVerdict(j?.tokenPayloadExternal, expectedNonces(deviceId), pkg);
}

async function appleJwt(get: (k: string) => string | undefined): Promise<string | null> {
  const kid = get("APPLE_DC_KEY_ID"), team = get("APPLE_TEAM_ID"), p8 = get("APPLE_DC_KEY_P8");
  if (!kid || !team || !p8) return null;
  const now = Math.floor(Date.now() / 1000);
  const head = b64url(JSON.stringify({ alg: "ES256", kid }));
  const claim = b64url(JSON.stringify({ iss: team, iat: now }));
  const der = Uint8Array.from(atob(p8.replace(/-----[A-Z ]+-----/g, "").replace(/\s+/g, "")), (c) => c.charCodeAt(0));
  const key = await crypto.subtle.importKey("pkcs8", der, { name: "ECDSA", namedCurve: "P-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign({ name: "ECDSA", hash: "SHA-256" }, key, new TextEncoder().encode(`${head}.${claim}`)));
  return `${head}.${claim}.${b64url(sig)}`;
}

async function verifyApple(token: string, get: (k: string) => string | undefined): Promise<IntegrityResult> {
  let jwt: string | null;
  try { jwt = await appleJwt(get); } catch { return { ok: false, reason: "dc_bad_p8" }; }
  if (!jwt) return { ok: false, reason: "dc_not_configured" };
  const body = JSON.stringify({ device_token: token, transaction_id: crypto.randomUUID(), timestamp: Date.now() });
  // Production first; TestFlight / dev builds use the development endpoint.
  for (const host of ["https://api.devicecheck.apple.com", "https://api.development.devicecheck.apple.com"]) {
    const res = await fetch(`${host}/v1/validate_device_token`, { method: "POST", headers: { Authorization: `Bearer ${jwt}`, "Content-Type": "application/json" }, body });
    if (res.ok) return { ok: true, reason: "dc_ok" };
    if (res.status !== 400) return { ok: false, reason: `dc_http_${res.status}` };
  }
  return { ok: false, reason: "dc_invalid" };
}

export async function verifyIntegrity(platform: unknown, token: unknown, deviceId: string, get: (k: string) => string | undefined): Promise<IntegrityResult> {
  if (typeof token !== "string" || token.length < 20 || token.length > 20000) return { ok: false, reason: "missing" };
  try {
    if (platform === "android") return await verifyPlay(token, deviceId, get);
    if (platform === "ios") return await verifyApple(token, get);
  } catch (e) {
    return { ok: false, reason: "error_" + String((e as Error)?.message ?? e).slice(0, 40) };
  }
  return { ok: false, reason: "platform" };
}
