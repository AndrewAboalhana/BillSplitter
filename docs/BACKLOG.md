# Backlog (post-launch)

## 1. Group / recurring orders (designed, built in the PWA, NOT in v1)
Use case: a workplace group orders food every day; only some people pay each day; settle on a chosen day (e.g. every Friday, or a day of the month).
- Entities: `Group(id, name, members, settlementRule)`, `Day/Order(date, payerId, items, assignments, serviceRate, vatRate)`, `Settlement(period, balances)`.
- Flow: each day someone scans/uploads the receipt (same scan flow; manual only if chosen) → items assigned → **who paid** recorded per order.
- Balance logic: for each order, every person owes their share (same formulas as v1) to the payer; payer's own share is netted. On the settlement day compute net balances and a minimal "who pays whom" list.
- Settlement rule: weekly (weekday) or monthly (day of month), user-chosen; show running balances any time.
- Reference implementation (HTML/JS) existed in the PWA; port the algorithm with tests first (`SettleGroupUseCase`), then UI.
- Needs persistence (local DB: SQLDelight) — new `data` layer; BillRepository stays for single bills.

## 2. Platform & quality
- Navigation 3 (replace `AppNavigator`; per-route ViewModel scoping).
- API keys → Android Keystore / iOS Keychain (expect/actual `SecureStore`).
- Crash reporting (Crashlytics/Sentry), opt-in, and update the privacy policy + Data safety.
- Localization (en) with compose resources `strings.xml`.
- Share summary (text/image) via expect/actual share sheet.
- Bill history (SQLDelight).
- Tablet/landscape layout.
- Image fallback chain: try cheaper model first, then stronger model on low-confidence.
- ~~Optional backend proxy so users don't need their own key~~ DONE in release 2 (Supabase `scan-receipt`).
- Session/token storage -> Keystore/Keychain (currently plain prefs).
- Light theme (Figma has it; the app ships the refined dark palette only) + Readex Pro / Plus Jakarta Sans fonts (need .ttf bundles; Cairo for now).
- Custom domain + Android App Links / iOS Universal Links for invites (now: join.html page + billsplitter:// scheme).
- Sign in with Google/Apple, password reset flow, email confirmation on.
- Group extras: unequal/itemised splits from a scanned bill, edit expense, group currency, push notifications, offline cache.
- OCR-first hybrid (on-device OCR + rules, AI fallback) to cut AI cost.

## 3. Post-launch product plans
New UI + rebrand (see DESIGN-HANDOFF), additional features per owner's roadmap.

- In-app payment-reminder notifications (push) for group debts. Today "ذكّر الكل بالدفع" opens the share sheet (WhatsApp etc).
