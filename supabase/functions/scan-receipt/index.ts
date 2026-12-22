// Receipt scan proxy. The AI key lives ONLY here (secret GEMINI_API_KEY).
// Verifies the user's JWT, enforces the daily quota (scan_daily_limit() = 3), forwards the image
// to Gemini and returns the raw model text. The image is never stored or logged.
import { createClient } from "npm:@supabase/supabase-js@2";
import { buildAttempts, runVision, type Usage } from "../_shared/vision.ts";
import { integrityMode, verifyIntegrity } from "../_shared/integrity.ts";

// Identical to shared/.../ReceiptPrompt.kt (EXTRACT_PROMPT). Keep in sync.
const EXTRACT_PROMPT = `You are a receipt OCR assistant. Extract all items from this receipt image.
Return ONLY valid JSON (no explanation, no markdown, no code blocks):
{
  "merchant": "shop or restaurant name",
  "currency": "EGP",
  "items": [{"name": "item name", "qty": 1, "unitPrice": 25.50, "price": 25.50}],
  "serviceRate": 12,
  "serviceAmount": 0,
  "vatRate": 14,
  "vatAmount": 0,
  "delivery": 0,
  "discount": 0,
  "discountPercent": false,
  "tip": 0,
  "tipPercent": false,
  "deposit": 0
}
Rules:
- merchant is the shop/restaurant name printed on the receipt (short, as printed), "" if not printed
- price is a number (no currency symbols)
- read each table row straight across (Arabic receipts are right-to-left: the quantity column, often "العدد" or "الكمية", is usually on the right, then the item, unit price "س. وحدة", and line total "الإجمالي")
- qty is the quantity printed on that same row (1 if none is printed); unitPrice is that row's unit price; price is that row's line total
- check every row: unitPrice × qty must equal price; if not, re-read the row
- serviceRate and vatRate as percentage numbers (12 not 0.12), 0 if not found
- when service (or "service fee") or VAT/tax is printed only as an amount with no %, put that amount in serviceAmount / vatAmount and leave the rate 0
- delivery, tip and deposit are amounts in the receipt currency; discount is an amount, or a percentage when the receipt shows a % (then discountPercent true); tipPercent true only when the tip is printed as a %
- use 0 for anything not printed on the receipt; never guess
- do NOT list service, VAT/tax, delivery, discount, tip or deposit lines as items
- Keep item names short and clear
- If you cannot read the receipt clearly, return whatever items you can see`;

const MAX_BASE64_CHARS = 6_000_000; // ~4.5 MB of JPEG
const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, content-type, apikey",
};

const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });

async function sha256Hex(text: string): Promise<string> {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

// Admin stats only: outcome, item count and time. Never the image or the receipt text.
// deno-lint-ignore no-explicit-any
async function logEvent(admin: any, userId: string, ok: boolean, error: string | null, items: number | null, ms: number | null,
  device: string | null, ipHash: string | null, usage: Usage = {}) {
  try {
    // device / ipHash are hashed or already hashed: they let an admin "reset today's scans" clear the device and network counters too.
    await admin.rpc("log_scan_event", { p_user: userId, p_ok: ok, p_error: error, p_items: items, p_ms: ms, p_device: device, p_ip_hash: ipHash,
      p_model: usage.model ?? null, p_input_tokens: usage.input ?? null, p_output_tokens: usage.output ?? null });
  } catch (_) { /* stats must never break a scan */ }
}

function countItems(text: string): number | null {
  try {
    const m = text.match(/\{[\s\S]*\}/);
    const items = m ? JSON.parse(m[0]).items : null;
    return Array.isArray(items) ? items.length : null;
  } catch (_) { return null; }
}


Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });

  const url = Deno.env.get("SUPABASE_URL")!;
  const auth = req.headers.get("Authorization") ?? "";
  const userClient = createClient(url, Deno.env.get("SUPABASE_ANON_KEY")!, { global: { headers: { Authorization: auth } } });
  const { data: { user }, error: authError } = await userClient.auth.getUser();
  if (authError || !user) return json(401, { error: "unauthorized" });

  let image: string;
  let deviceId: string;
  let integrityPlatform: unknown, integrityToken: unknown;
  try {
    ({ image_base64: image, device_id: deviceId, integrity_platform: integrityPlatform, integrity_token: integrityToken } = await req.json());
  } catch {
    return json(400, { error: "bad_request" });
  }
  if (typeof image !== "string" || image.length < 100) return json(400, { error: "bad_request" });
  if (typeof deviceId !== "string" || deviceId.length < 16 || deviceId.length > 100) return json(400, { error: "device_required" });
  if (image.length > MAX_BASE64_CHARS) return json(413, { error: "image_too_large" });

  const admin = createClient(url, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
  // Banned accounts (profiles.banned, set from the dashboard) can't scan.
  const { data: banned } = await admin.rpc("is_banned", { p_user: user.id });
  if (banned === true) return json(403, { error: "banned" });

  // Runtime settings from the dashboard (integrity mode, AI budget, model); env values are the fallback.
  const { data: rs } = await admin.rpc("runtime_settings");
  const settings = (rs ?? {}) as { integrity_mode?: string; gemini_model?: string; ai_daily_budget_usd?: number; ai_spend_today_usd?: number };
  const env = (k: string) => (k === "INTEGRITY_MODE" && settings.integrity_mode) ? settings.integrity_mode
    : (k === "GEMINI_MODEL" && settings.gemini_model) ? settings.gemini_model : Deno.env.get(k);

  // Remote config: the "scan" flag (and maintenance / rollout) is enforced here too, not just in the app.
  const { data: scanOn } = await admin.rpc("feature_on", { p_flag: "scan", p_uid: user.id });
  if (scanOn === false) return json(503, { error: "feature_off" });

  // Devices blocked from the dashboard.
  const { data: blockedDevice } = await admin.rpc("is_device_blocked", { p_device: deviceId });
  if (blockedDevice === true) return await logEvent(admin, user.id, false, "device_blocked", null, null, deviceId, null), json(403, { error: "device_blocked" });

  // Daily AI budget (USD, 0 = off): stop spending until tomorrow once reached.
  const budget = Number(settings.ai_daily_budget_usd ?? 0);
  if (budget > 0 && Number(settings.ai_spend_today_usd ?? 0) >= budget) {
    return await logEvent(admin, user.id, false, "ai_budget", null, null, deviceId, null), json(503, { error: "ai_paused" });
  }

  // App integrity (Play Integrity / DeviceCheck) before any AI spend. INTEGRITY_MODE: off | log (default) | enforce.
  const mode = integrityMode(env);
  if (mode !== "off") {
    const verdict = await verifyIntegrity(integrityPlatform, integrityToken, deviceId, env);
    if (!verdict.ok) {
      const block = mode === "enforce";
      console.log(`scan-receipt integrity ${mode}: ${verdict.reason} user=${user.id.slice(0, 8)}`);
      await admin.rpc("log_integrity_event", { p_user: user.id, p_device: deviceId, p_platform: typeof integrityPlatform === "string" ? integrityPlatform : null, p_reason: verdict.reason, p_blocked: block });
      if (block) return await logEvent(admin, user.id, false, "integrity_" + verdict.reason, null, null, deviceId, null), json(403, { error: "integrity_failed" });
    }
  }

  const { data: quota, error: quotaError } = await admin.rpc("consume_scan_quota", { p_user: user.id });
  if (quotaError || !quota?.[0]) return json(500, { error: "quota_unavailable" });
  const q = quota[0];
  if (!q.allowed) {
    return await logEvent(admin, user.id, false, "limit_account", null, null, deviceId, null), json(429, { error: "daily_limit_reached", used: q.used, limit: q.daily_limit, resets_at: q.resets_at });
  }

  let devUsed = q.used;
  let ipHash: string | null = null;
  if (!q.pro) {
    // Cap per device (install id), independent of how many accounts the device uses.
    const { data: devRes, error: devError } = await admin.rpc("consume_scan_quota_device", { p_device: deviceId });
    if (devError || !devRes?.[0]) {
      await admin.rpc("refund_scan_quota", { p_user: user.id });
      return json(500, { error: "quota_unavailable" });
    }
    devUsed = devRes[0].used;
    if (!devRes[0].allowed) {
      await admin.rpc("refund_scan_quota", { p_user: user.id });
      return await logEvent(admin, user.id, false, "limit_device", null, null, deviceId, null), json(429, { error: "daily_limit_reached", used: q.daily_limit, limit: q.daily_limit, resets_at: q.resets_at });
    }

    // Second cap per network address (salted hash) so many anonymous accounts can't multiply the daily limit.
    const ip = (req.headers.get("cf-connecting-ip") ?? req.headers.get("x-forwarded-for")?.split(",")[0] ?? "unknown").trim();
    ipHash = await sha256Hex(ip + (Deno.env.get("SCAN_IP_SALT") ?? "scan-ip"));
    const { data: ipAllowed, error: ipError } = await admin.rpc("consume_scan_quota_ip", { p_ip_hash: ipHash });
    if (ipError) {
      await admin.rpc("refund_scan_quota", { p_user: user.id });
      await admin.rpc("refund_scan_quota_device", { p_device: deviceId });
      return json(500, { error: "quota_unavailable" });
    }
    if (!ipAllowed) {
      await admin.rpc("refund_scan_quota", { p_user: user.id });
      await admin.rpc("refund_scan_quota_device", { p_device: deviceId });
      return await logEvent(admin, user.id, false, "limit_ip", null, null, deviceId, ipHash), json(429, { error: "daily_limit_reached", used: q.daily_limit, limit: q.daily_limit, resets_at: q.resets_at });
    }
  }

  const started = Date.now();
  const usage: Usage = {};
  try {
    const out = await runVision(buildAttempts(env, EXTRACT_PROMPT, image, usage));
    if (!out.ok) {
      console.error("scan_failed", JSON.stringify({ tried: out.tried, errors: out.errors })); // statuses only, never the image
      throw new Error("all_providers_failed");
    }
    const text = out.result.text;
    const used = Math.max(q.used, devUsed);
    await logEvent(admin, user.id, true, null, countItems(text), Date.now() - started, deviceId, ipHash, usage);
    return json(200, { text, used, limit: q.daily_limit, remaining: q.daily_limit - used, resets_at: q.resets_at });
  } catch (_e) {
    // A failed scan must not cost the user a scan.
    await admin.rpc("refund_scan_quota", { p_user: user.id });
    if (!q.pro) {
      await admin.rpc("refund_scan_quota_ip", { p_ip_hash: ipHash });
      await admin.rpc("refund_scan_quota_device", { p_device: deviceId });
    }
    await logEvent(admin, user.id, false, "ai_failed", null, Date.now() - started, deviceId, ipHash, usage);
    return json(502, { error: "scan_failed" });
  }
});
