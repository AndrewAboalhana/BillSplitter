const assertEquals = (a: unknown, b: unknown) => { if (JSON.stringify(a) !== JSON.stringify(b)) throw new Error(`${JSON.stringify(a)} != ${JSON.stringify(b)}`); };
const assertRejects = async (fn: () => Promise<unknown>, _type: unknown, text: string) => {
  try { await fn(); } catch (e) { if (!(e as Error).message.includes(text)) throw e; return; }
  throw new Error("expected a rejection");
};
import { jwsPayload } from "./apple.ts";
import { revokeApple } from "./apple_revoke.ts";

async function config() {
  const pair = await crypto.subtle.generateKey({ name: "ECDSA", namedCurve: "P-256" }, true, ["sign", "verify"]);
  const der = new Uint8Array(await crypto.subtle.exportKey("pkcs8", pair.privateKey));
  const p8 = `-----BEGIN PRIVATE KEY-----\n${btoa(String.fromCharCode(...der))}\n-----END PRIVATE KEY-----`;
  return { keyId: "K", p8, teamId: "T", bundleId: "com.x" };
}

Deno.test("exchanges the code, then revokes the refresh token", async () => {
  const calls: { url: string; form: URLSearchParams }[] = [];
  const http = ((url: string, init: RequestInit) => {
    calls.push({ url, form: init.body as URLSearchParams });
    return Promise.resolve(url.endsWith("/token") ? Response.json({ refresh_token: "r1", access_token: "a1" }) : new Response(null, { status: 200 }));
  }) as unknown as typeof fetch;
  await revokeApple("c0de", await config(), http);
  assertEquals(calls.map((c) => c.url.split("/").pop()), ["token", "revoke"]);
  assertEquals(calls[0].form.get("code"), "c0de");
  assertEquals(calls[1].form.get("token"), "r1");
  assertEquals(calls[1].form.get("token_type_hint"), "refresh_token");
  const claims = jwsPayload<Record<string, string>>(calls[0].form.get("client_secret")!)!;
  assertEquals([claims.iss, claims.sub, claims.aud], ["T", "com.x", "https://appleid.apple.com"]);
});

Deno.test("a refused code throws a short reason and never calls revoke", async () => {
  let n = 0;
  const http = (() => { n++; return Promise.resolve(Response.json({ error: "invalid_grant" }, { status: 400 })); }) as unknown as typeof fetch;
  await assertRejects(async () => await revokeApple("x", await config(), http), Error, "siwa_token_400_invalid_grant");
  assertEquals(n, 1);
});

Deno.test("a bad key says so", async () => {
  await assertRejects(() => revokeApple("x", { keyId: "K", p8: "nope", teamId: "T", bundleId: "b" }), Error, "siwa_bad_p8");
});
