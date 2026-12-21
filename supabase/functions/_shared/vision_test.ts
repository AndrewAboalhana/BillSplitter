import { buildAttempts, extractReceiptJson, geminiGenerationConfig, looksLikeReceipt, runVision } from "./vision.ts";
const assert = (c: boolean, m: string) => { if (!c) throw new Error(m); };
const GOOD = '{"currency":"EGP","items":[{"name":"x","price":1}],"serviceRate":0,"vatRate":0}';
const env = (m: Record<string, string>) => (k: string) => m[k];
const resp = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });
const nosleep = () => Promise.resolve();

Deno.test("looksLikeReceipt", () => { assert(looksLikeReceipt(GOOD) && !looksLikeReceipt("sorry") && !looksLikeReceipt("{}"), "shape"); });

Deno.test("chain order and optional providers", () => {
  const a = buildAttempts(env({ GEMINI_API_KEY: "g", GEMINI_MODELS: "m1,m2", OPENAI_API_KEY: "o", ANTHROPIC_API_KEY: "a" }), "p", "img");
  assert(a.map((x) => x.provider).join() === "gemini:m1,gemini:m2,openai:gpt-4o-mini,anthropic:claude-haiku-5-5", a.map((x) => x.provider).join());
  assert(buildAttempts(env({}), "p", "img").length === 0, "none");
});

Deno.test("falls through retired model and rate limits to the next provider", async () => {
  const a = buildAttempts(env({ GEMINI_API_KEY: "g", GEMINI_MODELS: "gone,busy", OPENAI_API_KEY: "o" }), "p", "img");
  const calls: string[] = [];
  const f = ((url: string) => {
    calls.push(url);
    if (url.includes("/gone:")) return Promise.resolve(resp(404, {}));
    if (url.includes("/busy:")) return Promise.resolve(resp(429, {}));
    return Promise.resolve(resp(200, { choices: [{ message: { content: GOOD } }] }));
  }) as unknown as typeof fetch;
  const r = await runVision(a, f, Date.now, nosleep);
  assert(r.ok && r.result.provider === "openai:gpt-4o-mini", "openai answered");
  assert(calls.filter((c) => c.includes("/busy:")).length === 2, "busy retried once");
  assert(calls.filter((c) => c.includes("/gone:")).length === 1, "404 not retried");
});

Deno.test("unusable text moves on; all failing returns errors", async () => {
  const a = buildAttempts(env({ GEMINI_API_KEY: "g", GEMINI_MODELS: "m1", ANTHROPIC_API_KEY: "a" }), "p", "img");
  const f = ((url: string) => Promise.resolve(url.includes("anthropic")
    ? resp(200, { content: [{ type: "text", text: GOOD.slice(1) }] })
    : resp(200, { candidates: [{ content: { parts: [{ text: "I cannot read this" }] } }] }))) as unknown as typeof fetch;
  const r = await runVision(a, f, Date.now, nosleep);
  assert(r.ok && r.result.provider.startsWith("anthropic"), "anthropic");
  const bad = await runVision(a, (() => Promise.resolve(resp(500, {}))) as unknown as typeof fetch, Date.now, nosleep);
  assert(!bad.ok && bad.errors.length >= 2, "all failed");
});

Deno.test("extractReceiptJson tolerates fences/chatter and rejects truncated or itemless answers", () => {
  assert(extractReceiptJson("Here:\n```json\n" + GOOD + "\n```\nHope that helps {x}") === JSON.stringify(JSON.parse(GOOD)), "fenced + trailing braces");
  assert(extractReceiptJson('{"items":[{"name":"a","price":1}') === null, "truncated");
  assert(extractReceiptJson('{"currency":"EGP"}') === null, "no items");
  assert(extractReceiptJson("") === null, "empty");
});

Deno.test("gemini asks for JSON and keeps (some) thinking for accuracy", () => {
  assert(geminiGenerationConfig("gemini-2.5-flash").thinkingConfig?.thinkingBudget === 1024, "2.5 budget");
  assert(geminiGenerationConfig("gemini-3.5-flash").thinkingConfig?.thinkingLevel === "low", "3.x low thinking by default");
  assert(geminiGenerationConfig("gemini-3.5-flash", "high").thinkingConfig?.thinkingLevel === "high", "3.x thinking from secret");
  assert(geminiGenerationConfig("gemini-3.5-flash", "default").thinkingConfig === undefined, "3.x model default");
  assert(geminiGenerationConfig("gemini-3.5-flash").responseMimeType === "application/json", "json");
  assert(geminiGenerationConfig("x").responseMimeType === "application/json", "json mode");
});

Deno.test("anthropic prefill is re-attached and gemini thought parts are ignored", async () => {
  const a = buildAttempts(env({ GEMINI_API_KEY: "g", GEMINI_MODELS: "m1", ANTHROPIC_API_KEY: "a" }), "p", "img");
  const f = ((url: string) => Promise.resolve(url.includes("anthropic")
    ? resp(200, { content: [{ type: "text", text: GOOD.slice(1) }] })
    : resp(200, { candidates: [{ content: { parts: [{ text: "thinking...", thought: true }, { text: GOOD.slice(0, 20) }, { text: GOOD.slice(20) }] } }] }))) as unknown as typeof fetch;
  const r = await runVision(a, f, Date.now, nosleep);
  assert(r.ok && r.result.provider === "gemini:m1", "gemini joined parts");
  const only = await runVision([a[1]], f, Date.now, nosleep);
  assert(only.ok && JSON.parse(only.result.text).items.length === 1, "anthropic prefill");
});
