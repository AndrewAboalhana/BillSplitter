# Split — scaling and cost plan

Prices checked 2026-12-21 (re-check before acting). Per-scan numbers are estimates until the dashboard's
"التكلفة" card (Scans page, `admin_scan_cost`) has real data — then replace them with measured values.

## Unit costs
| Item | Price |
|---|---|
| Gemini 3.5 Flash (paid) | $1.50 / 1M input, $9.00 / 1M output (thinking counts as output) |
| Gemini 3.1 Flash-Lite (paid) | $0.25 / 1M input, $1.50 / 1M output |
| Supabase Free | 50k MAU, 500 MB DB, 500k Edge Function calls / month, 5 GB egress; paused after 7 days idle |
| Supabase Pro | $25 / month: 100k MAU, 8 GB DB, 2M function calls, daily backups, no pausing |

One scan ≈ 2,000 input tokens (1024 px JPEG + prompt) and 500 output tokens + thinking.

| Setup | Cost per scan |
|---|---|
| 3.5 Flash, default ("high") thinking | ≈ $0.02–0.03 |
| 3.5 Flash, `thinkingLevel: low` (current default) | ≈ $0.006–0.008 |
| 3.1 Flash-Lite | ≈ $0.001–0.002 |

## Stages
Assumption: an active user scans ~4 times a month (free cap is 3 a day = 90 a month worst case).

| Users (monthly active) | Scans / month | AI cost (3.5 Flash low) | Supabase | What to do |
|---|---|---|---|---|
| ≤ 1,000 | ~4k | ≈ $30 | Free | Turn on Gemini billing **before launch** (free tier may use the data to train; it also has per-day request caps). Set a budget alert in Google Cloud. Watch the Scans → التكلفة card weekly. |
| 1,000–10,000 | 4k–40k | ≈ $30–300 | Pro ($25) | Move to Supabase Pro (backups, no pausing, more DB). Try Flash-Lite as first model (`GEMINI_MODELS=gemini-3.1-flash-lite,gemini-3.5-flash`) and compare accuracy on 50 real receipts. Pro subscriptions should cover AI cost (one Pro user ≈ several hundred free scans). |
| 10,000–50,000 | 40k–200k | ≈ $300–1,500 (Flash) / $50–300 (Lite) | Pro + compute add-on | Flash-Lite first, Flash only as fallback. Lower free cap to 2/day if cost per active user > Pro conversion revenue. Add DB indexes review + archive `scan_events` older than 90 days. |
| 50,000+ | 200k+ | ask Google for committed-use pricing | Pro/Team, > 100k MAU billed per MAU | Consider batch/flex tiers for non-urgent work, a dedicated Edge Function region near Egypt, and caching per receipt hash. |

## Speed
- Main lever done: Gemini 3.x runs with `thinkingLevel` = `GEMINI_THINKING` secret (default `low`). If accuracy drops, set the secret to `high` (no redeploy needed) — and tell us which receipts failed.
- The image is already resized on the phone to 1024 px, JPEG 82 (`compressToJpeg`); going lower hurts long receipts.
- Next if still slow: stream the response, and show items as they arrive.

## Money guards (set now)
- Google Cloud → Billing → Budgets & alerts: alert at $20, $50, $100 / month.
- Gemini spend-based rate limit (per tier) stops runaway bills automatically.
- Free daily cap (`scan_daily_limit()`), per-device and per-IP caps already limit abuse; the admin dashboard can ban abusers.

Created by Andrew Abo Alhana — AA
