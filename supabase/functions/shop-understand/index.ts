// "Let the AI understand these": places the shopping-list words the phone couldn't. Gets only those words, not the whole list.
// Limits (flag home_ai, ai_items_per_day, the daily AI budget) are checked in ai_items_begin before anything is spent. The words are never stored or logged.
// Secrets: GEMINI_API_KEY (already there). Optional HOME_AI_MODELS.
// Created by Andrew Abo Alhana — AA
import { createClient } from "npm:@supabase/supabase-js@2";
import { buildAttempts, runVision, type Usage } from "../_shared/vision.ts";
import { cleanLines, readAnswer, shopPrompt } from "../_shared/shop_ai.ts";

const cors = { "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "authorization, content-type, apikey" };
const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status, headers: { ...cors, "Content-Type": "application/json" } });
const STATUS: Record<string, number> = { banned: 403, forbidden: 403, feature_off: 503, ai_paused: 503, ai_items_limit: 429 };

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return json(405, { error: "method_not_allowed" });
  const url = Deno.env.get("SUPABASE_URL")!;
  const userClient = createClient(url, Deno.env.get("SUPABASE_ANON_KEY")!, { global: { headers: { Authorization: req.headers.get("Authorization") ?? "" } } });
  const { data: { user } } = await userClient.auth.getUser();
  if (!user) return json(401, { error: "unauthorized" });

  const body = await req.json().catch(() => null);
  const lines = cleanLines(body?.lines);
  if (!lines || typeof body?.group_id !== "string" || !/^[0-9a-f-]{36}$/i.test(body.group_id)) return json(400, { error: "bad_request" });

  const admin = createClient(url, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);
  const { data: go, error } = await admin.rpc("ai_items_begin", { p_user: user.id, p_group: body.group_id });
  if (error) return json(500, { error: "quota_unavailable" });
  if (go !== "ok") return json(STATUS[go] ?? 403, { error: go });

  // Text only and Gemini only: the cheapest models that read Egyptian Arabic.
  const env = (k: string) => k === "GEMINI_MODELS" ? Deno.env.get("HOME_AI_MODELS") ?? "gemini-3.5-flash-lite,gemini-3.1-flash-lite" : k === "GEMINI_API_KEY" || k === "GEMINI_THINKING" ? Deno.env.get(k) : undefined;
  const usage: Usage = {};
  try {
    const out = await runVision(buildAttempts(env, shopPrompt(lines), "", usage));
    if (!out.ok) { console.error("shop_understand_failed", JSON.stringify(out.errors)); throw new Error("ai"); }
    const items = readAnswer(out.result.text, lines);
    await admin.rpc("ai_items_end", { p_user: user.id, p_ok: true, p_input: usage.input ?? 0, p_output: usage.output ?? 0 });
    return json(200, { items });
  } catch (_) {
    await admin.rpc("ai_items_end", { p_user: user.id, p_ok: false, p_input: usage.input ?? 0, p_output: usage.output ?? 0 });
    return json(502, { error: "ai_failed" });
  }
});
