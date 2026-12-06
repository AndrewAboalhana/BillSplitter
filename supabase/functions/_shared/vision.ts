// Receipt vision with a provider chain so one outage/retired model cannot fail a scan.
// Order: every Gemini model in GEMINI_MODELS -> OpenAI (if OPENAI_API_KEY) -> Anthropic (if ANTHROPIC_API_KEY).
// Each attempt has its own timeout; the whole chain has a time budget. Never logs the image.

export type Fetch = typeof fetch;
export interface VisionResult { text: string; provider: string }
export interface Attempt { provider: string; run: (f: Fetch, signal: AbortSignal) => Promise<string> }

const ATTEMPT_TIMEOUT_MS = 28_000;
const TOTAL_BUDGET_MS = 110_000;

/** A usable answer looks like the JSON we asked for. Anything else moves on to the next provider. */
export function looksLikeReceipt(text: string): boolean {
  return /"items"\s*:/.test(text) && text.includes("{");
}

export function buildAttempts(env: (k: string) => string | undefined, prompt: string, image: string): Attempt[] {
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
            body: JSON.stringify({ contents: [{ parts: [{ text: prompt }, { inline_data: { mime_type: "image/jpeg", data: image } }] }] }),
          });
          if (!res.ok) throw new Error(`http_${res.status}`);
          const body = await res.json();
          return body?.candidates?.[0]?.content?.parts?.[0]?.text ?? "";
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
            model, max_tokens: 2000,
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
            ] }],
          }),
        });
        if (!res.ok) throw new Error(`http_${res.status}`);
        const body = await res.json();
        return body?.content?.find((c: { type: string }) => c.type === "text")?.text ?? "";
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
        const text = await a.run(f, AbortSignal.timeout(ATTEMPT_TIMEOUT_MS));
        if (looksLikeReceipt(text)) return { ok: true, result: { text, provider: a.provider }, tried: [...tried, a.provider] };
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
