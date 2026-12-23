// Sign in with Apple token revocation on account deletion (App Review 5.1.1(v), TN3194).
// The app sends a fresh single-use authorization code; we exchange it for a refresh token and revoke that.
// Secrets: APPLE_SIWA_KEY_ID, APPLE_SIWA_KEY_P8 (key with "Sign in with Apple"), APPLE_TEAM_ID, APPLE_BUNDLE_ID.
import { appleJwt } from "./apple.ts";

export interface SiwaConfig { keyId: string; p8: string; teamId: string; bundleId: string }

export function siwaConfig(): SiwaConfig | null {
  const keyId = Deno.env.get("APPLE_SIWA_KEY_ID"), p8 = Deno.env.get("APPLE_SIWA_KEY_P8");
  const teamId = Deno.env.get("APPLE_TEAM_ID"), bundleId = Deno.env.get("APPLE_BUNDLE_ID");
  return keyId && p8 && teamId && bundleId ? { keyId, p8, teamId, bundleId } : null;
}

/** Throws a short reason (never the code, token or key) when Apple refuses. */
export async function revokeApple(code: string, cfg: SiwaConfig, http: typeof fetch = fetch): Promise<void> {
  const now = Math.floor(Date.now() / 1000);
  const secret = await appleJwt(cfg.keyId, { iss: cfg.teamId, iat: now, exp: now + 300, aud: "https://appleid.apple.com", sub: cfg.bundleId }, cfg.p8, "siwa_bad_p8");
  const post = (path: string, form: Record<string, string>) =>
    http(`https://appleid.apple.com/auth/${path}`, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ client_id: cfg.bundleId, client_secret: secret, ...form }),
    });
  const res = await post("token", { grant_type: "authorization_code", code });
  const body = await res.json().catch(() => ({}));
  const token = body.refresh_token ?? body.access_token;
  if (!res.ok || !token) throw new Error(`siwa_token_${res.status}_${String(body.error ?? "none").slice(0, 40)}`);
  const rev = await post("revoke", { token, token_type_hint: body.refresh_token ? "refresh_token" : "access_token" });
  await rev.body?.cancel();
  if (!rev.ok) throw new Error(`siwa_revoke_${rev.status}`);
}
