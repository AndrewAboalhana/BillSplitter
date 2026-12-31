// Receipt vision with a provider chain so one outage/retired model cannot fail a scan.
// Order: every Gemini model in GEMINI_MODELS -> OpenAI (if OPENAI_API_KEY) -> Anthropic (if ANTHROPIC_API_KEY).
// Each attempt has its own timeout; the whole chain has a time budget. Never logs the image.

export type Fetch = typeof fetch;
export interface VisionResult { text: string; provider: string }
export interface Attempt { provider: string; run: (f: Fetch, signal: AbortSignal) => Promise<string> }

// The app waits ~60 s for the function, so the whole chain must finish well before that.
// Long receipts on gemini-3.x regularly need 20-30 s; 18 s cut them off (regression of 0c3fc82). Edge wall clock is 150 s.
const ATTEMPT_TIMEOUT_MS = 40_000;
const TOTAL_BUDGET_MS = 110_000;

/**
 * Pulls the receipt JSON out of a model answer (code fences, chatter before/after) and returns it re-serialised,
 * or null when it is not valid JSON with an items array (e.g. truncated). The app then always gets clean JSON.
 */
export function extractReceiptJson(text: string): string | null {
  const clean = text.replace(/```json|```/g, "");
  const start = clean.indexOf("{");
  if (start < 0) return null;
  for (let end = clean.lastIndexOf("}"); end > start; end = clean.lastIndexOf("}", end - 1)) {
    try {
      const obj = JSON.parse(clean.slice(start, end + 1));
      return obj && Array.isArray(obj.items) ? JSON.stringify(obj) : null;
    } catch { /* try a shorter slice: the answer may have trailing braces */ }
  }
  return null;
}

/** A usable answer is valid receipt JSON. Anything else moves on to the next provider. */
export function looksLikeReceipt(text: string): boolean {
  return extractReceiptJson(text) !== null;
}

/**
 * JSON-only output. Thinking is NOT disabled: turning it off (0c3fc82) made reading worse — receipts that used to
 * pass failed and VAT/service were misread. 3.x default ("high") was slow (~40 s) and expensive (thinking is billed
 * as output), so it runs at `thinkingLevel` = GEMINI_THINKING (default "low"; set the secret to "high" to go back
 * without a redeploy). 2.5 gets a small budget.
 * maxOutputTokens is large because 2.5 counts thinking tokens against it (4096 truncated long receipts → invalid JSON).
 */
export function geminiGenerationConfig(model: string, thinking = "low"): Record<string, unknown> & { thinkingConfig?: { thinkingLevel?: string; thinkingBudget?: number } } {
  const base: Record<string, unknown> = { responseMimeType: "application/json", temperature: 0, maxOutputTokens: 16384 };
  if (/gemini-2\.5-flash/.test(model)) return { ...base, thinkingConfig: { thinkingBudget: 1024 } };
  if (/gemini-3/.test(model) && thinking !== "default") return { ...base, thinkingConfig: { thinkingLevel: thinking } };
  return base;
}

/** Token use of the attempt that answered, for cost stats (scan_events). Filled by Gemini attempts. */
export interface Usage { model?: string; input?: number; output?: number }

/** [image] "" = text only (shop-understand, Gemini). */
export function buildAttempts(env: (k: string) => string | undefined, prompt: string, image: string, usage: Usage = {}): Attempt[] {
  const thinking = env("GEMINI_THINKING") ?? "low";
  const attempts: Attempt[] = [];
  const models = (env("GEMINI_MODELS") ?? env("GEMINI_MODEL") ?? "gemini-3.5-flash,gemini-2.5-flash")
    .split(",").map((m) => m.trim()).filter(Boolean);
  const gKey = env("GEMINI_API_KEY");
  if (gKey) {
    for (const model of models) {
      attempts.push({
        provider: `gemini:${model}`,
        run: async (f, signal) => {
          const res = await f(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`, {
            method: "POST", signal,
            headers: { "Content-Type": "application/json", "x-goog-api-key": gKey },
            body: JSON.stringify({
              contents: [{ parts: [{ text: prompt }, ...(image ? [{ inline_data: { mime_type: "image/jpeg", data: image } }] : [])] }],
              generationConfig: geminiGenerationConfig(model, thinking),
            }),
          });
          if (!res.ok) throw new Error(`http_${res.status}`);
          const body = await res.json();
          const u = body?.usageMetadata ?? {};
          usage.model = model;
          usage.input = u.promptTokenCount;
          usage.output = (u.candidatesTokenCount ?? 0) + (u.thoughtsTokenCount ?? 0);
          // join every non-thought text part: the answer is not always parts[0]
          const parts: { text?: string; thought?: boolean }[] = body?.candidates?.[0]?.content?.parts ?? [];
          return parts.filter((p) => !p.thought).map((p) => p.text ?? "").join("");
        },
      });
    }
  }
  const oKey = env("OPENAI_API_KEY");
  if (oKey) {
    const model = env("OPENAI_MODEL") ?? "gpt-4o-mini";
    attempts.push({
      provider: `openai:${model}`,
      run: async (f, signal) => {
        const res = await f("https://api.openai.com/v1/chat/completions", {
          method: "POST", signal,
          headers: { "Content-Type": "application/json", Authorization: `Bearer ${oKey}` },
          body: JSON.stringify({
            model, max_tokens: 2000, temperature: 0, response_format: { type: "json_object" },
            messages: [{ role: "user", content: [
              { type: "text", text: prompt },
              { type: "image_url", image_url: { url: `data:image/jpeg;base64,${image}` } },
            ] }],
          }),
        });
        if (!res.ok) throw new Error(`http_${res.status}`);
        const body = await res.json();
        return body?.choices?.[0]?.message?.content ?? "";
      },
    });
  }
  const aKey = env("ANTHROPIC_API_KEY");
  if (aKey) {
    const model = env("ANTHROPIC_MODEL") ?? "claude-haiku-5-5";
    attempts.push({
      provider: `anthropic:${model}`,
      run: async (f, signal) => {
        const res = await f("https://api.anthropic.com/v1/messages", {
          method: "POST", signal,
          headers: { "Content-Type": "application/json", "x-api-key": aKey, "anthropic-version": "2023-06-01" },
          body: JSON.stringify({
            model, max_tokens: 2000,
            messages: [{ role: "user", content: [
              { type: "image", source: { type: "base64", media_type: "image/jpeg", data: image } },
              { type: "text", text: prompt },
            ] }, { role: "assistant", content: "{" }], // prefill: the model continues the JSON object
          }),
        });
        if (!res.ok) throw new Error(`http_${res.status}`);
        const body = await res.json();
        return "{" + (body?.content?.find((c: { type: string }) => c.type === "text")?.text ?? "");
      },
    });
  }
  return attempts;
}

const transient = (e: unknown) => /http_(429|5\d\d)|abort|timeout|network|fetch/i.test(String((e as Error)?.message ?? e));

export async function runVision(
  attempts: Attempt[], f: Fetch = fetch, now: () => number = Date.now, sleep: (ms: number) => Promise<void> = (ms) => new Promise((r) => setTimeout(r, ms)),
): Promise<{ ok: true; result: VisionResult; tried: string[] } | { ok: false; tried: string[]; errors: string[] }> {
  const start = now(); const tried: string[] = []; const errors: string[] = [];
  for (const a of attempts) {
    for (let retry = 0; retry < 2; retry++) { // one quick retry on transient errors of the same provider
      if (now() - start > TOTAL_BUDGET_MS) return { ok: false, tried, errors: [...errors, "budget_exceeded"] };
      try {
        // never let one attempt run past the total budget, so the caller can still refund before being killed
        const left = Math.max(1_000, Math.min(ATTEMPT_TIMEOUT_MS, TOTAL_BUDGET_MS - (now() - start)));
        const text = await a.run(f, AbortSignal.timeout(left));
        const json = extractReceiptJson(text);
        if (json) return { ok: true, result: { text: json, provider: a.provider }, tried: [...tried, a.provider] };
        errors.push(`${a.provider}:unusable`); break;
      } catch (e) {
        errors.push(`${a.provider}:${String((e as Error)?.message ?? e).slice(0, 40)}`);
        if (retry === 0 && transient(e)) { await sleep(700); continue; }
        break;
      }
    }
    tried.push(a.provider);
  }
  return { ok: false, tried, errors };
}
