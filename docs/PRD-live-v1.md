# PRD — Live v1 (what ships)

**Promise**: "صوّر الفاتورة، وزّعها، اعرف كل واحد عليه كام" — in under a minute, no accounts, no server.

## Flow (Splash → Home → 4 steps + settings)
0. **Splash/Home** — logo, "فاتورة جديدة" / manual entry, AI status chip (provider, model, key ready) → Settings.
1. **Scan** — camera/gallery → AI → editable items; service % and VAT % (AI-detected, editable); manual entry fallback.
2. **People** — add/remove names (unique, emoji + color auto).
3. **Assign** — tap people per item; item split equally among selected; "split everything between everyone"; progress `done/total`.
4. **Summary** — grand total; per-person card (expand for lines, service, VAT); warning for unassigned items; "✓ تم!" starts a new bill.
- **Settings** — provider (Gemini/OpenAI), key, model override.

## Rules
- Share = price ÷ people on item. Service = subtotal × svc%. VAT = (subtotal + service) × vat%. (tested)
- Unassigned items count in grand total but in nobody's share (warned).
- Currency label = AI currency or "ج.م".

## Out of scope for v1
Groups / recurring orders, history, accounts, sharing/export, localization beyond Arabic, tablets-specific layouts.

## Constraints
- User supplies their own API key (no backend cost). First scan requires explicit consent (Apple 5.1.2(i), Play user-data policy).
- Min Android 7.0 (API 24), iOS 15+.

## Success (first month)
Install → first successful scan rate; scan error rate; crash-free sessions (add Crashlytics later, opt-in).
