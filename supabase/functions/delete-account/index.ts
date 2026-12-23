// In-app account deletion (App Store 5.1.1(v) / Play requirement).
// Deleting auth.users cascades to profiles; the profile trigger keeps group history as named ghosts.
// Accounts with Sign in with Apple: the app is asked (409) for a fresh Apple code so their Apple tokens are revoked first.
// Body: {apple_mode: "ask"} from iOS, {apple_code} on the retry, {apple_mode: "skip"} when Apple's sheet failed.
import { createClient } from "npm:@supabase/supabase-js@2";
import { revokeApple, siwaConfig } from "../_shared/apple_revoke.ts";

const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "authorization, content-type, apikey" };
const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });
  const url = Deno.env.get("SUPABASE_URL")!;
  const userClient = createClient(url, Deno.env.get("SUPABASE_ANON_KEY")!, {
    global: { headers: { Authorization: req.headers.get("Authorization") ?? "" } },
  });
  const { data: { user }, error } = await userClient.auth.getUser();
  if (error || !user) return json(401, { error: "unauthorized" });
  const body = await req.json().catch(() => ({})) as { apple_mode?: string; apple_code?: string };
  const usesApple = (user.identities ?? []).some((i) => i.provider === "apple");
  if (usesApple) {
    const cfg = siwaConfig();
    if (!cfg) console.warn("apple revoke: not configured");
    else if (body.apple_code) {
      // Best effort: a problem on Apple's side must never stop someone deleting their account.
      try { await revokeApple(String(body.apple_code), cfg); } catch (e) { console.error("apple revoke:", (e as Error).message); }
    } else if (body.apple_mode === "ask") return json(409, { error: "apple_code_required" });
  }
  const admin = createClient(url, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
  const { error: delError } = await admin.auth.admin.deleteUser(user.id);
  if (delError) return json(500, { error: "delete_failed" });
  return json(200, { ok: true });
});
