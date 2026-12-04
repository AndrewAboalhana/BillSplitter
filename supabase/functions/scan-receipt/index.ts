// Receipt scan proxy. The AI key lives ONLY here (secret GEMINI_API_KEY).
// Verifies the user's JWT, enforces the daily quota (scan_daily_limit() = 5), forwards the image
// to Gemini and returns the raw model text. The image is never stored or logged.
import { createClient } from "npm:@supabase/supabase-js@2";

// Identical to shared/.../ReceiptPrompt.kt (EXTRACT_PROMPT). Keep in sync.
const EXTRACT_PROMPT = `You are a receipt OCR assistant. Extract all items from this receipt image.
Return ONLY valid JSON (no explanation, no markdown, no code blocks):
{
  "currency": "EGP",
  "items": [{"name": "item name", "price": 25.50}],
  "serviceRate": 12,
  "vatRate": 14
}
Rules:
- price is a number (no currency symbols)
- if qty > 1, multiply price × qty to get total per line
- serviceRate and vatRate as percentage numbers (12 not 0.12), 0 if not found
- Keep item names short and clear
- If you cannot read the receipt clearly, return whatever items you can see`;

const MODEL = Deno.env.get("GEMINI_MODEL") ?? "gemini-3.5-flash";
const MAX_BASE64_CHARS = 6_000_000; // ~4.5 MB of JPEG
const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, content-type, apikey",
};

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });

  const url = Deno.env.get("SUPABASE_URL")!;
  const auth = req.headers.get("Authorization") ?? "";
  const userClient = createClient(url, Deno.env.get("SUPABASE_ANON_KEY")!, { global: { headers: { Authorization: auth } } });
  const { data: { user }, error: authError } = await userClient.auth.getUser();
  if (authError || !user) return json(401, { error: "unauthorized" });

  let image: string;
  try {
    ({ image_base64: image } = await req.json());
  } catch {
    return json(400, { error: "bad_request" });
  }
  if (typeof image !== "string" || image.length < 100) return json(400, { error: "bad_request" });
  if (image.length > MAX_BASE64_CHARS) return json(413, { error: "image_too_large" });

  const admin = createClient(url, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
  const { data: quota, error: quotaError } = await admin.rpc("consume_scan_quota", { p_user: user.id });
  if (quotaError || !quota?.[0]) return json(500, { error: "quota_unavailable" });
  const q = quota[0];
  if (!q.allowed) {
    return json(429, { error: "daily_limit_reached", used: q.used, limit: q.daily_limit, resets_at: q.resets_at });
  }

  try {
    const res = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${MODEL}:generateContent`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json", "x-goog-api-key": Deno.env.get("GEMINI_API_KEY")! },
        body: JSON.stringify({
          contents: [{ parts: [{ text: EXTRACT_PROMPT }, { inline_data: { mime_type: "image/jpeg", data: image } }] }],
        }),
      },
    );
    if (!res.ok) throw new Error(`upstream_${res.status}`);
    const body = await res.json();
    const text: string = body?.candidates?.[0]?.content?.parts?.[0]?.text ?? "";
    if (!text) throw new Error("empty_response");
    return json(200, { text, used: q.used, limit: q.daily_limit, remaining: q.daily_limit - q.used, resets_at: q.resets_at });
  } catch (_e) {
    // A failed scan must not cost the user a scan.
    await admin.rpc("refund_scan_quota", { p_user: user.id });
    return json(502, { error: "scan_failed" });
  }
});
