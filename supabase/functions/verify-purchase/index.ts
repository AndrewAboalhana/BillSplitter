// Called by the app right after a purchase (and on "restore"). Body: { purchase_token }.
// Play: the Play purchase token. App Store: "apple:<transactionId>" (StoreKit 2).
// Verifies the token with Google, binds it to the caller and writes the entitlement. The client never decides Pro.
import { createClient } from "npm:@supabase/supabase-js@2";
import { syncApplePurchase, syncPurchase } from "../_shared/sync.ts";

const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "authorization, content-type, apikey" };
const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });
  const auth = req.headers.get("Authorization") ?? "";
  const userClient = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_ANON_KEY")!, {
    global: { headers: { Authorization: auth } }, auth: { persistSession: false },
  });
  const { data: u } = await userClient.auth.getUser();
  if (!u?.user) return json(401, { error: "not_authenticated" });

  let body: { purchase_token?: string };
  try { body = await req.json(); } catch { return json(400, { error: "bad_json" }); }
  const token = body.purchase_token;
  if (!token || typeof token !== "string" || token.length > 2000) return json(400, { error: "bad_token" });

  try {
    const r = token.startsWith("apple:")
      ? (/^apple:\d{1,30}$/.test(token) ? await syncApplePurchase(token.slice(6), u.user.id) : { ok: false as const, error: "bad_token" })
      : await syncPurchase(token, u.user.id);
    if (!r.ok) console.warn("verify-purchase refused:", r.error);
    if (!r.ok) return json(r.error === "purchase_belongs_to_other_account" || r.error === "token_owned_by_other" ? 403 : 422, { error: r.error });
    return json(200, r);
  } catch (e) {
    // Visible in Supabase → Edge Functions → verify-purchase → Logs (no tokens or personal data in it).
    console.error("verify-purchase upstream_error:", String((e as Error).message ?? e).slice(0, 200));
    return json(502, { error: "upstream_error", detail: String((e as Error).message ?? e).slice(0, 80) });
  }
});
