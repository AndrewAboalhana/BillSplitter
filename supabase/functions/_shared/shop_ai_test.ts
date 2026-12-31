// deno test supabase/functions/_shared/shop_ai_test.ts
import { buildAttempts } from "./vision.ts";
import { cleanLines, readAnswer, shopPrompt } from "./shop_ai.ts";
const assert = (c: unknown, m: string) => { if (!c) throw new Error(m); };

Deno.test("only short lines go in", () => {
  assert(cleanLines([]) === null && cleanLines("x") === null && cleanLines(Array(16).fill("a")) === null && cleanLines([""]) === null && cleanLines([5]) === null, "refused");
  assert(cleanLines(["  كينوا\n", "x".repeat(200)])!.map((x) => x.length).join() === "5,60", "trimmed");
});
Deno.test("only known keys, places and lines come out", () => {
  const a = readAnswer(JSON.stringify({ items: [
    { i: 0, key: "milk", name: "لبن", place: "grocery", note: "جهينة" }, { i: 0, key: "drop-table", name: "كينوا", place: "moon" },
    { i: 9, key: "milk" }, { i: "x" }, null, { i: 1, key: null, name: "a".repeat(99) },
  ] }), ["لبن جهينه", "كينوا"]);
  assert(a.length === 3 && a[0].key === "milk" && a[0].note === "جهينة" && a[1].key === null && a[1].place === "grocery" && a[2].name.length === 40, JSON.stringify(a));
});
Deno.test("the prompt carries the catalogue, and no picture is sent", async () => {
  assert(shopPrompt(["x"]).includes("milk|"), "catalogue");
  let sent = "";
  await buildAttempts((k) => ({ GEMINI_API_KEY: "g", GEMINI_MODELS: "m" } as Record<string, string>)[k], "p", "")[0].run(((_: string, o: RequestInit) => { sent = String(o.body); return Promise.resolve(new Response("{}")); }) as typeof fetch, AbortSignal.timeout(1000));
  assert(!sent.includes("inline_data") && sent.includes('"p"'), sent);
});
