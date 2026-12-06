# Supabase backend

Postgres (RLS + RPCs) and two Edge Functions. The client never holds an AI key.

| Piece | What it does |
|---|---|
| `migrations/…_init.sql` | profiles, groups, members (real or ghost), hashed invites, expenses, settlements, scan quota |
| `functions/scan-receipt` | verifies JWT → takes 1 of **5 daily scans** (Cairo midnight reset) → vision provider chain (Gemini models → OpenAI → Anthropic, whichever keys are set) → raw text. Refunds the scan on failure. Never stores the image. |
| `functions/delete-account` | deletes the auth user; group history is kept as named ghosts |
| `tests/rpc_test.sql` | behaviour tests for the RPCs (invites, throttle, ghosts, balances, quota, deletion) |

## Setup
```
supabase link --project-ref <ref>
supabase db push
supabase secrets set GEMINI_API_KEY=... [GEMINI_MODELS=gemini-3.5-flash,gemini-2.5-flash]
# optional fallbacks (a scan only fails if EVERY provider fails): OPENAI_API_KEY [OPENAI_MODEL], ANTHROPIC_API_KEY [ANTHROPIC_MODEL]
# check why scans fail:  supabase functions logs scan-receipt   (look for 'scan_failed' lines: provider:status)
supabase functions deploy scan-receipt delete-account
```
Client config (public values): Android reads `SUPABASE_URL` + `SUPABASE_ANON_KEY` from `~/.gradle/gradle.properties` or env vars; iOS reads `SUPABASE_HOST` (host only, no https) + `SUPABASE_ANON_KEY` from `iosApp/Secrets.xcconfig` (gitignored). The anon key is public by design; never put the service-role key or the Gemini key in the app.
The daily limit is `scan_daily_limit()` in the migration — change it there (one place).

## Testing the SQL locally
Needs a scratch Postgres with stubs for `auth.users`, `auth.uid()`, an `extensions` schema and roles `anon/authenticated/service_role`
(Supabase provides them). Apply the migration then `psql -f tests/rpc_test.sql`; it ends with `ALL_RPC_TESTS_PASSED`.

## Not verified yet
Edge Functions have not been deployed or run (no Supabase project / Deno here). Deploy to a staging project and scan a real receipt first.
