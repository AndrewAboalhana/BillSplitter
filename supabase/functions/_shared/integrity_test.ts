const assertEquals = (a: unknown, b: unknown) => { if (JSON.stringify(a) !== JSON.stringify(b)) throw new Error(`${JSON.stringify(a)} != ${JSON.stringify(b)}`); };
import { checkPlayVerdict, expectedNonces, integrityMode } from "./integrity.ts";

const now = 1_800_000_000_000;
const good = (nonce: string) => ({
  requestDetails: { nonce, requestPackageName: "com.aa.split", timestampMillis: String(now - 1000) },
  appIntegrity: { appRecognitionVerdict: "PLAY_RECOGNIZED" },
  deviceIntegrity: { deviceRecognitionVerdict: ["MEETS_DEVICE_INTEGRITY"] },
});

Deno.test("nonce matches the app formula (base64url, no padding)", () => {
  const [n] = expectedNonces("device-1234567890", now);
  assertEquals(n, btoa(`scan:device-1234567890:${Math.floor(now / 600_000)}`).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", ""));
});

Deno.test("play verdict", () => {
  const nonces = expectedNonces("d", now);
  assertEquals(checkPlayVerdict(good(nonces[1]), nonces, "com.aa.split", now).ok, true);
  assertEquals(checkPlayVerdict(good("other"), nonces, "com.aa.split", now).reason, "play_nonce");
  const side = good(nonces[0]); side.appIntegrity.appRecognitionVerdict = "UNRECOGNIZED_VERSION";
  assertEquals(checkPlayVerdict(side, nonces, "com.aa.split", now).ok, false);
  const rooted = good(nonces[0]); rooted.deviceIntegrity.deviceRecognitionVerdict = [];
  assertEquals(checkPlayVerdict(rooted, nonces, "com.aa.split", now).reason, "play_device");
});

Deno.test("mode default is log", () => {
  assertEquals(integrityMode(() => undefined), "log");
  assertEquals(integrityMode(() => "ENFORCE"), "enforce");
});
