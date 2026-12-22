// send-push (phase A4): called by a Database Webhook on INSERT into public.notifications.
// Sends the row (Arabic text, group_id in data) to every FCM token of the row's user, removes dead tokens.
// Secrets (Supabase only, never in the repo/app): FCM_SERVICE_ACCOUNT_B64 (base64 of the Firebase service-account JSON),
// PUSH_WEBHOOK_SECRET (same value as the webhook's "x-push-secret" header).
import { createClient } from "npm:@supabase/supabase-js@2";

type ServiceAccount = { project_id: string; client_email: string; private_key: string };

function serviceAccount(): ServiceAccount {
  const b64 = Deno.env.get("FCM_SERVICE_ACCOUNT_B64");
  const raw = b64 ? new TextDecoder().decode(Uint8Array.from(atob(b64), (c) => c.charCodeAt(0))) : Deno.env.get("FCM_SERVICE_ACCOUNT");
  if (!raw) throw new Error("missing_service_account");
  return JSON.parse(raw);
}

const b64url = (bytes: Uint8Array | string) => {
  const s = typeof bytes === "string" ? btoa(unescape(encodeURIComponent(bytes))) : btoa(String.fromCharCode(...bytes));
  return s.replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
};

let cached: { token: string; exp: number } | null = null;

/** OAuth access token for FCM v1 from the service account (RS256 JWT grant), cached ~55 min. */
async function accessToken(sa: ServiceAccount): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  if (cached && cached.exp > now + 60) return cached.token;
  const header = b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = b64url(JSON.stringify({
    iss: sa.client_email, scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600,
  }));
  const pem = sa.private_key.replace(/-----[^-]+-----/g, "").replace(/\s+/g, "");
  const key = await crypto.subtle.importKey(
    "pkcs8", Uint8Array.from(atob(pem), (c) => c.charCodeAt(0)),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"],
  );
  const sig = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(`${header}.${claim}`)));
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: `${header}.${claim}.${b64url(sig)}` }),
  });
  if (!res.ok) throw new Error(`oauth_${res.status}`);
  const json = await res.json();
  cached = { token: json.access_token, exp: now + (json.expires_in ?? 3600) };
  return cached.token;
}

Deno.serve(async (req) => {
  const secret = Deno.env.get("PUSH_WEBHOOK_SECRET");
  if (!secret || req.headers.get("x-push-secret") !== secret) return new Response("forbidden", { status: 403 });

  const payload = await req.json().catch(() => null);
  const row = payload?.record;
  if (payload?.type !== "INSERT" || !row?.user_id) return new Response("ignored");

  const admin = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
  // Preferred: tokens sent by the DB trigger. Fallback: read them (needs a working service-role key).
  let tokens: { token: string; platform: string }[] | null = Array.isArray(payload.tokens) ? payload.tokens : null;
  if (!tokens) tokens = (await admin.from("device_tokens").select("token, platform").eq("user_id", row.user_id)).data;
  if (!tokens?.length) return new Response("no_tokens");

  const sa = serviceAccount();
  const auth = await accessToken(sa);
  const dead: string[] = [];
  const errors: string[] = [];  // returned (not logged with tokens) so net._http_response shows why a send failed
  // All devices in parallel: one slow FCM answer must not delay the others (pg_net waits for the whole call).
  await Promise.all(tokens.map(async (t: { token: string; platform: string }) => {
    const res = await fetch(`https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`, {
      method: "POST",
      headers: { Authorization: `Bearer ${auth}`, "Content-Type": "application/json" },
      body: JSON.stringify({
        message: {
          token: t.token,
          notification: { title: row.title_ar, body: row.body_ar },
          data: { group_id: row.group_id ?? "", kind: row.kind, notification_id: row.id, route: row.data?.route ?? "" },
          android: { notification: { channel_id: "split_activity" } },
          apns: { payload: { aps: { sound: "default" } } },
        },
      }),
    });
    if (!res.ok) {
      const err = await res.text();
      if ((res.status === 404 || res.status === 400) && /UNREGISTERED|INVALID_ARGUMENT/.test(err)) dead.push(t.token);
      else errors.push(`${res.status}: ${err.slice(0, 300)}`);
    }
  }));
  if (dead.length) {
    // Through the RPC (anon key + webhook secret): works even when the service-role key can't read the table.
    const anon = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_ANON_KEY")!);
    await anon.rpc("remove_push_tokens", { p_secret: secret, p_tokens: dead });
  }
  return new Response(JSON.stringify({ tokens: tokens.length, sent: tokens.length - dead.length - errors.length, removed: dead.length, errors }), { headers: { "Content-Type": "application/json" } });
});
