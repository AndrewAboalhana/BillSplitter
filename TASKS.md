# TASKS

Legend: ✅ done · 🔲 todo · ⚠️ done but unverified (needs a real build/device) · 👤 needs the owner

## Phase 0 — First build (do this first)
- ✅ Open in Android Studio (latest stable), JDK 17, Gradle sync. Fixed: compileSdk 36→37, `@Preview` import, `val spin filesby` typo, Ktor `response.isSuccess()` → `response.status.isSuccess()`.
- ✅ `./gradlew :shared:testAndroidHostTest` green.
- ✅ `./gradlew :androidApp:assembleDebug` green (APK builds).
- 🔲 `./gradlew :androidApp:installDebug` → full flow on a device with a real key (camera + gallery + manual).
- 🔲 Push to GitHub → `CI` workflow green (includes iOS compile).

## Phase 1 — Code (live v1)
- ✅ Core: BaseViewModel, effects, theme (Cairo, RTL, tokens), components, navigator, Ktor client
- ✅ Bill domain + use cases (+ tests for the formulas)
- ✅ Scan (Gemini + OpenAI, tolerant JSON parsing, consent dialog, manual entry, editable items/rates)
- ✅ People · Assign · Summary · Settings
- ⚠️ iOS: `ImageCompressor.ios.kt`, `KeyValueStore.ios.kt`, Swift shell (written without a Mac)
- ⚠️ FileKit camera/gallery launchers
- ✅ Logo, splash, home screen, app icon (from Figma "Brand & flow"). 🔲 final brand artwork after rebrand
- 🔲 Arabic string resources (currently inline in screens) — only if localizing

## Phase 2 — Publish Android
- ✅ Choose final `APP_ID` → set to `com.aa.splitter`, app name → `split`
- 👤 Play Console account ($25) + create app (Play App Signing ON)
- 🔲 `scripts/gen-keystore.sh` → GitHub secrets (docs/RELEASE-ANDROID.md)
- ✅ Privacy policy hosted at repo root (`privacy-policy.html`); rewritten for release 2 (accounts + groups). 🔲 re-check wording + Play Data safety
- 🔲 Store listing (docs/STORE-LISTING.md), screenshots (≥2 phone), feature graphic 1024×500, Data safety, content rating
- 🔲 Tag `v1.0.0` → internal track → closed test with 12+ testers → wait 14 days → production

## Phase 3 — Publish iOS
- 👤 Apple Developer Program ($99/yr) → create App ID + App Store Connect app record (manual)
- 🔲 App Store Connect API key + private `match` repo → GitHub secrets (docs/RELEASE-IOS.md)
- 🔲 Run `iOS setup signing` once → tag → TestFlight
- 🔲 Screenshots (6.9" & 6.5"), revieotes with demo API key, privacy "nutrition labels"
- 🔲 Interim without account: `iOS unsigned IPA` workflow + AltStore

## Phase 4 — Design & rebrand (after launch)
- ✅ Figma design system (tokens, text styles, 7 atoms + 13 molecules) + 11 screens built from instances (design/FIGMA.md). 🔲 publish as library when moving to a Professional team; new UI after launch
- 🔲 Rebrand via `/rebrand`

## Backlog → docs/BACKLOG.md
Group/recurring orders · Navigation 3 · Keystore/Keychain for API keys · share summary as image/text · history · localization · analytics (opt-in)

- [x] UI parity: align Compose `StepScaffold` (header+circle stepper+bottom nav), item/person/assign/summary cards, settings bottom sheet and backdrop glow with the web-accurate Figma (design/FIGMA.md). Done — every screen has `@Preview`s; verify on a real build.

## Phase 5 — Release 2: accounts, groups, Supabase backend (branch `feat/rebrand-groups-supabase`)
Done in code (this branch):
- ✅ `supabase/`: schema + RLS + RPCs (groups, invites, ghost members, expenses, settlements, balances, scan quota **5/day**), Edge Functions `scan-receipt` + `delete-account`.
- ✅ SQL **verified**: migration + `supabase/tests/rpc_test.sql` pass on Postgres 16 (also a `backend-sql` CI job).
- ✅ Pure logic **verified on JVM** (Kotlin 2.1.21 ad-hoc, not Gradle): invite links, cents formatting, equal split, settlement suggestions (tests in `commonTest`).
- ✅ Client: Supabase over Ktor, auth screen, scan via backend (no user API key; old keys wiped on first launch), header badge "scans left", account screen (sign out, delete account, consent withdraw), groups list/detail/add expense/settle, invite by code + share link, name-only members, join screen, deep links.
- ✅ Rebrand to the new identity (Claude Design canvas "قسّم الحساب — الهوية الجديدة"): cream/forest-green light theme + mint/charcoal dark theme (follows system), apricot accent, Readex Pro font, new receipt logo (`AppLogo`), Android adaptive icon, iOS AppIcon, Play icon; restyled header, progress bar, buttons, cards, fields, chips, Home hero, splash, consent text (now says: sent via our server to Google Gemini, not stored). Source files: `design/tokens.json`, `store-assets/app-icon.svg`.

NOT verified (no Gradle / Mac / Supabase project here — CI + a real run must confirm):
- ⚠️ Kotlin/Compose code was written without compiling it. First `CI` run on the PR is the compile check; expect a few fix-ups.
- ⚠️ Edge Functions never deployed/run (Deno, Gemini call, JWT check). Test on a staging project with a real receipt.
- ⚠️ iOS: `PlatformShare.ios.kt`, `iOSApp.swift` (config + `onOpenURL`), `project.yml` URL type, xcconfig include — blind-written.
- ⚠️ Android deep link `billsplitter://join/CODE` + `launchMode=singleTask`; `join.html` page (needs GitHub Pages deploy).
- ⚠️ Auth edge cases against a real GoTrue (email confirmation on/off, error codes).
- ⚠️ Session tokens are stored in plain prefs (BACKLOG: Keystore/Keychain).
- ⚠️ Visual QA of the new screens against Figma on real devices (small phone, tablet, font scale 200%, RTL).

Design NOT verified: nothing was compiled or screenshotted here (no Gradle). Compare every screen against the canvas on a device, light and dark, font scale 200%.
Design not yet applied screen-by-screen: People/Assign/Summary/Group screens only inherit the new components (colours, radii, fonts); their layouts are still the v1 layouts, not the canvas's `Screens` boards (Assign cards with person chips, Summary with the big mint total, Group with balance cards).

Not done (see BACKLOG): Google/Apple sign-in (needs owner accounts), App Links / Universal Links on a custom domain, password reset, Google/Apple sign-in.

👤 Owner steps (details in the PR description / chat): create Supabase project → `supabase db push` → set `GEMINI_API_KEY` secret → deploy functions → add `SUPABASE_URL`, `SUPABASE_ANON_KEY` (+ `SUPABASE_HOST` for iOS) as GitHub secrets / local gradle properties → enable GitHub Pages (for `join.html`) → update Play Data safety + privacy policy → decide email confirmation → test on devices.

## Phase 6 — Figma file fPtSCW2N7lfOPZl6qvkKoi (design system + screens)
Done (CI green: android, ios-compile, backend-sql, ios-unsigned-ipa):
- Tokens read from the file's variables (light + dark), Readex Pro type scale, pill buttons, radii 12–32 (`AppColors`, `AppTheme`, `DesignKit.kt`, Lucide icons in `Icons.kt`).
- New: Onboarding (feature/onboarding, "seen" flag in KeyValueStore), Home empty + TabBar, History tab (empty only), Assign (person pills + tap items), Summary (TotalCard + BreakdownCard + PersonRows), Review items, Scanning/Error states, People, Auth, Groups list, Account tab.
- CI: `ios-unsigned-ipa` job on every PR/push uploads `BillSplitter-unsigned-ipa`.
NOT verified / not done:
- Nobody has looked at it on a device. No screenshots compared against the Figma.
- Figma MCP hit the Starter-plan call limit mid-read: button/FeatureRow/onboarding texts, dark border + dark hero colour, and the logo vectors were NOT read; texts were written by us, dark border/hero are derived.
- Not yet on the new design: GroupDetail, AddExpense, JoinGroup/Invalid invite, Settle up, Invite members, Add-bill bottom sheet, Offline screen, Copied toast, Home "with bills" (needs bill history storage), tablet/responsive checks.
- Google/Apple login buttons: pending, to be done together.

## Phase 7 — History + group fixes + MISSING LIST (2026-12-05)
Done (CI android green; not verified on a device):
- History persists finished bills locally (KeyValueStore JSON, max 100, names+totals only, no images); saved on Summary "تم"; History tab lists/expands/clears; Home shows recent bills.
- Group header/join card text now uses OnHero (was default dark text on hero fill = "dark in light"); "تم الدفع" is a compact pill; invite buttons stacked; dialogs restyled.

### Missing / not done
1. Deep links: scheme `billsplitter://join` exists but untested; no deployed GitHub Pages for join.html; no https App Links (assetlinks.json) / iOS Associated Domains; cold-start + onNewIntent handling unverified.
2. Settlement due date set by group owner: not implemented (needs `due_date` column + RPC + RLS + UI + reminder).
3. Google / Apple sign-in: not wired. Android OAuth client created (package com.aa.split, SHA-1 21:3B:1C:A1:03:A5:83:A3:94:C4:E0:5C:E3:60:4C:4E:F4:22:C2:92). Need Play App Signing SHA-1 too, Apple Services ID/key, enable providers in Supabase.
4. Icon placement + card sizes on some phones: group rows hardened, but cause of misplaced icons not confirmed; need screenshots (phone model + screen).
5. Not verified anywhere: no device/emulator run, iOS blind-written parts.
6. Owner steps: GitHub secrets SUPABASE_URL/ANON_KEY/HOST, Pages, Play Data safety + privacy policy, email-confirmation decision.

### Deferred until Figma MCP limit resets (design)
GroupDetail, AddExpense, Join, Invalid invite, Settle up, Invite members, Add-bill sheet, Offline, Copied toast, Home-with-bills, tablet checks, dark border/hero values, logo vectors, onboarding/button copy check.

### Planned: InstaPay button in groups (all members)
- Each transfer row ("you owe X") gets "ادفع بـ InstaPay": amount (integer cents) + receiver's InstaPay address/phone.
- Needs: receiver's InstaPay address stored on profile/member (migration + RPC + RLS), UI to set it.
- Unverified: InstaPay has no documented public deep link with prefilled amount. Likely flow = copy amount + address to clipboard, then open the InstaPay app / bank app (Android intent, iOS URL scheme / App Store fallback). Verify on device before promising prefill.

## Phase 8 — Figma screens implemented (2026-12-05, Figma MCP back)
Done (CI android compiles; NOT verified on a device/emulator, iOS not visually checked):
- Group detail (G2), Settle up (G4), Invite members (G5), Add expense (G3), Join/Invalid invite (G7) rebuilt from the file's design context; Home with bills (04) hides the how-it-works rows.
- Dark tokens taken from the file: border #26332F, hero #1D3A31.
- Loading animation: PulsingIllustration (breathing + expanding ring) in Scanning and LoadingBlock; scanning rows fade in sequence (`Modifier.breathing`).
Deviations / still open:
- Settle up secondary "ذكّر X" shares a reminder text (no push). Invite secondary is "تمام" (no clipboard API yet, so no "انسخ الكود").
- "Add bill sheet" (05) not built: Scan screen's upload zone already offers camera/gallery; a Home bottom sheet needs a hand-off to Scan.
- Groups empty (G6), consent dialog (02), copied toast (15), tablet/small-phone checks not re-verified against the file.
- Still missing: Google/Apple login, deep link verification + Pages, settlement due date, InstaPay button, icon-placement bug (needs screenshot).

## Phase 9 — Due date + InstaPay (2026-12-05)
Done (CI: backend SQL tests, android, ios-compile green; NOT verified on a device):
- Migration `20261205120000_due_date_instapay.sql`: `groups.settle_due_date`, `profiles.instapay_address`, RPCs `set_group_due_date` (owner only, no past dates, NULL clears) and `set_instapay_address` (own profile), `get_group_balances` now returns `instapay_address`. Tests: `supabase/tests/rpc_test_due_instapay.sql`.
- App: owner picks the due date from presets (3 days / week / 2 weeks / month / remove) on the group screen; everyone sees it with a relative caption and an overdue warning while debts remain. Settle screen: "ادفع بـ InstaPay" (only when you owe and the receiver shared an address) copies the receiver's address and shows the amount. Settings: "عنوان InstaPay" field. New `PlatformClipboard` expect/actual (iOS blind-written).
- NOT designed in the Figma file (built from the existing design kit components). TODO: add frames when convenient.
Owner step: run `supabase db push` again to apply the new migration to the staging project.
Open: the button does not open the InstaPay app (no verified deep link; copy only); free-form calendar date (presets only); due-date reminders/notifications; settlement due date is UTC-day based.

## Phase 10 — InstaPay opens the app, owner-only settlements (2026-12-05)
- InstaPay button: copies the receiver's IPA, then opens the app (Android launch intent for `com.egyptianbanks.instapay` with Play Store fallback + `<queries>` in the manifest; iOS opens the App Store page id1592108795, no known URL scheme). Verified from the store listings only; InstaPay has no public deep link that prefills the amount (checked: only in-app QR / payment links). Not run on a device; iOS opener is blind-written.
- Migration `20261205130000_owner_only_settlements.sql`: `record_settlement` is owner-only (`forbidden` otherwise). Test: `supabase/tests/rpc_test_owner_settle.sql`. App: only the owner sees the "سجّلت إني دفعت" button and can tap transfer rows; members see an explanation banner. Owner step: `supabase db push` again.
- Open: members cannot flag "I paid" for the owner to confirm (would need a pending-settlement table).

## Phase 11 — Scan receipts inside a group
- Group "new expense" has a "صوّر الفاتورة" button: opens the normal scanner (same 5/day quota + consent), and "next" returns to the form with the total (service + VAT) filled. Payer ("مين دفع؟") and participants were already selectable on that form. Split is equal among chosen members (items are not assigned per person yet; would need `create_expense` shares from the Assign step). Handoff via `GroupScanSession`. Starting a group scan resets the in-progress personal bill. Not run on a device.

## Phase 12 — due-date weekday/month-day, guest scanning, per-account local data
- Due date dialog: presets (3 days / week) + "اختار يوم من التقويم" (Material3 DatePicker, any day from today). Stored as a plain date, not recurring.
- Scan without an account: anonymous Supabase session (`ensureGuestSession`) created on the first scan; `user` stays null for guests so groups/settings still ask for a real account. Owner steps: enable "Allow anonymous sign-ins" in Supabase Auth, `supabase db push`, redeploy `scan-receipt`, optional secret `SCAN_IP_SALT`.
- Abuse: still 5/day per user, plus a per-IP cap `scan_ip_daily_limit()` = 25 (salted hash of IP, migration `20261205140000_scan_ip_cap.sql`, test `rpc_test_ip_cap.sql`). Shared carrier IPs make this deliberately loose; a reinstall or new network still resets a guest. Real fix = Play Integrity / App Attest (BACKLOG).
- Local data per account: history is stored per account id (legacy key = signed-out bucket); the in-progress bill is reset when the account changes. Not run on a device.

## Phase 13 — adjustments, back buttons, theme
- [x] Bill adjustments after the scan: tax/service toggles + discount, delivery, tip, deposit (2-column cards, toggle + "تخصيص" dialog). `CalculateSharesUseCase` unchanged when all are off; new `AdjustmentsTest`. Summary shows the new lines.
- [x] Visible top back arrow (`StepScaffold.topBack`) on group detail / invite / settle, add-expense, join.
- [x] Theme setting in Settings (system/light/dark), persisted in `KeyValueStore`, applied in `AppTheme`.
- [x] Group screen: single gold bottom button, settle as a row, invite/add-by-name owner-only.
- [x] Figma: G12 bill adjustments `54:1089`, G13 group overview (owner) `54:1171` on Screens AR (EN mirror pending)
- [x] Reminder button in group (share sheet → WhatsApp); auth banner copy changed; button padding/labels fixed
- [x] Invite code pasted into "new group" name now opens join instead of creating a group named after the code (PendingInvite.offerIfCode)
- [x] Scan limit = 3/day per account AND per device (install id) AND per IP (10): migration 20261206150000, test rpc_test_device_cap.sql. Needs `supabase db push` + redeploy `scan-receipt`. Reinstall = new device id (attestation in BACKLOG).
- [x] One-group-per-user limit — decided: stays 1 for the free release (created OR joined; see Phase 15)
- [x] Language option (AR/EN) — done in Settings (SetLanguageUseCase + tr()).
- Not verified here (no local Gradle/device): compile, UI layout, Switch colors, RTL arrow direction. CI + a real device must confirm.

## Phase 14 — shareable receipt (design only, Figma)
- [x] Figma (Screens AR): themed share-receipt R1 Default `59:1514`/`59:1571`, R2 Christmas `59:1642`/`59:1699`, R3 Ramadan `59:1770`/`59:1827` (closed → open, Smart Animate bouncy), R4 Customize sheet `59:1898` (themes, stickers, caption, "who pays next" roulette). Prototype: "افتح الفاتورة" → open, "خصّص" → sheet, "تطبيق" → Christmas.
- [ ] Not implemented in code. Animation specs: stamp scale-in, floating emoji drift, tear-edge reveal. EN mirror pending.
- [x] Figma Pro "Receipt Studio" (Screens AR): R5 customize v2 `61:1089` (live preview + theme grid, 6 themes), R6 styles & motion `61:1206` (fonts, backgrounds, paper, stamp, motion, sound, watermark), R7 Pro paywall `61:1288`, R8 solo-bill share from Summary `61:1334` (Pro works outside groups too), R9 pay moment start/end `61:1367`/`61:1400` (auto Smart Animate: paper drop, stamp, confetti), R11 memories gallery + year recap `61:1434`, R12 animation spec `61:1501`.
- Open product decisions: Pro price/trial (49 EGP/mo, 7 days are placeholders), which customizations stay free, billing (Play Billing/StoreKit) — not designed.

## Phase 15 — one group per user (free plan)
- [x] Migration `20261206160000_one_group_limit.sql`: `max_groups_per_user()` (=1, single place), `create_group` raises `group_limit`, `join_group` returns `{ok:false,error:group_limit}`; counts created OR joined; leaving frees the slot. Test `rpc_test_one_group.sql` + CI steps. Client message in `UserMessages.kt`.
- [ ] Not verified: needs `supabase db push`; existing users with >1 group keep them (limit applies to new create/join only). Pro will raise the limit (feat/pro). No new screen (error text only).

## Phase 16 — group item split + multi-payer on the rebrand branch, AI auto-detect of adjustments
- [x] Ported from `feat/pro`: group expense "🧾 قسّم بالأصناف" (each item to specific members; `BuildItemSplitUseCase`, `ItemSplitTest`) and several payers per expense (`expense_payers` table, `create_expense_multi` RPC, balances read payers; migration `20261206220000_multi_payer.sql` + `rpc_test_multi_payer.sql`, CI steps). **Needs `supabase db push`.** When `feat/pro` merges, expect conflicts only in TASKS/ci.yml (same migration file name/content).
- [x] Scan now detects everything: service %, VAT %, delivery, discount (amount or %), tip (amount or %), deposit (prompt changed in BOTH `ReceiptPrompt.kt` and `scan-receipt/index.ts`; items must not include those lines). `ApplyDetectedAdjustmentsUseCase`: value>0 → on, reported 0 → off, missing → unchanged. Message lists what was found; all still editable. **Redeploy `scan-receipt`.** Tests: `ParseScanJsonTest`, `DetectedAdjustmentsTest`.
- [x] Toggle fix for all six adjustments: a switch is "on" only with a value; switching on without one opens the editor + toast "اكتب قيمة … الأول — هتتفعّل أول ما تحفظ"; saving 0 shows a toast. (`Bill.isOn/valueOf`, `ScanViewModel.toggleAdjustment`.)
- [ ] Prompt change not tried on real receipts (needs a deployed function + real photos). Not compiled locally (CI). Figma: see Phase 24 on `feat/pro` for G14/G15 `83:1430`/`83:1488`; Figma G16 `99:1160` (adjustments with AI-detected values + value-first toast; delivery/discount cards still drawn in the "off" style — fix when polishing).
## Phase 25 — Scan reliability + speed (`vision.ts`)
- Cause (unverified on a live deploy): Gemini was called with no `generationConfig`, so thinking tokens ate the output budget → truncated/non-JSON text ("الـ AI مردش JSON صح"); long retry chain (28s×attempts, 110s budget) outlived the client wait → "no internet"/slow.
- Fix: Gemini `responseMimeType: application/json`, `temperature 0`, `maxOutputTokens 4096`, thinking off (2.5 budget 0 / 3.x level low); join all non-thought parts; OpenAI `json_object`; Anthropic `{` prefill; server now validates + re-serialises JSON (`extractReceiptJson`) so truncated answers fall through to the next provider; per-attempt 18s, total 48s; client HTTP timeout 60s.
- Tests: `vision_test.ts` (7 pass, Deno). **Needs `supabase functions deploy scan-receipt`**; not verified against real receipts/live Gemini.
- Quota leak note: refunds already run on every failure path, but an invocation killed mid-flight (old 110s chain > client/platform timeout) never reached them. Attempts are now clamped to the remaining 48s budget so the refund always runs. Counters already burned by old failures: reset with the SQL in the chat/PR (`scan_usage`, `scan_device_usage`, `scan_ip_usage`).
- Stale-quota fix: `ScanViewModel.requestPicker` no longer blocks on the cached "exhausted" quota; it re-fetches `get_scan_quota` first (the app kept saying "limit reached" after a server-side reset until app data was cleared). Client Kotlin compiled by CI only.

## Phase 26 — English localisation + language toggle (Settings)
- Light in-code i18n (`core/i18n/I18n.kt`): `tr(ar, en)` reads Compose snapshot state `I18n.lang`, so screens recompose on change; Arabic stays the default. ~500 UI strings (screens, ViewModels messages, `UserMessages`, invite text) translated; `ReceiptTheme`/style enums got `nameEn`/`stampEn` + `label`/`stampLabel` (never cache `tr()` in top-level vals/enums).
- Settings → new "Language / اللغة" card (`AppLanguage` Ar/En, persisted as `app_language` via `SettingsRepositoryImpl`, `SetLanguageUseCase`, `SettingsIntent.LanguageSelected`). Layout direction follows the language (RTL for Arabic, LTR for English) in `AppTheme`.
- Tests: `I18nTest` (default, switch, placeholders). A script check found 0 placeholder mismatches between ar/en pairs.
- NOT verified: Gradle/Kotlin compile + UI (CI only), English layout/LTR polish on a device (icons/arrows that assume RTL, e.g. back arrows), receipt-share text in English, AI item names stay as printed on the receipt. Strings inside `remember {}` keep the old language until their key changes.
- Figma: Settings language card — see node id below (if blank, still to add).

## Phase 26 — English localisation + language toggle (Settings)
- Light in-code i18n (`core/i18n/I18n.kt`): `tr(ar, en)` reads Compose snapshot state `I18n.lang`, so screens recompose on change; Arabic stays the default. All UI strings (screens, ViewModel messages, `UserMessages`, invite text, adjustments/auto-detect messages) translated. Never call `tr()` in `const`/top-level `val`/enum constructors (it freezes the language).
- Settings → new "Language / اللغة" card (`AppLanguage` Ar/En, persisted as `app_language`, `SetLanguageUseCase`, `SettingsIntent.LanguageSelected`). Layout direction follows the language in `AppTheme` (RTL for Arabic, LTR for English).
- Tests: `I18nTest`. Script check: 0 placeholder mismatches between ar/en pairs.
- NOT verified: Gradle/Kotlin compile + UI (CI only); English/LTR polish on a device (back arrows/icons that assume RTL); AI item names stay as printed on the receipt; strings cached in `remember {}` keep the old language until their key changes.
- Figma: Settings language card — node id to be added (see below if present).
- Figma: **NOT done** — Figma MCP Starter-plan call limit was hit; still to add: Settings "Language" card (two buttons العربية / English, above the Theme card) + an English (LTR) Settings frame.
## Phase 27 — Limit can't be reset by clearing app data
- `DeviceId` now prefers `HardwareId` (Android `ANDROID_ID`, iOS `identifierForVendor`) over the random id stored in app data, so "clear data/reinstall" keeps the same device counter. Remaining gaps: factory reset, rooted/spoofed devices, iOS vendor-wide uninstall; real attestation (Play Integrity / App Attest) stays in `docs/BACKLOG.md`. Existing installs get a new device id once (their device counter starts fresh).
- NOT verified: compile (CI only), iOS `HardwareId` blind-written.

## Phase 29 — Split redesign (rebrand branch), step 1: identity
- Design source: Claude Design canvas "Split — New Identity" (https://claude.ai/artifact/EKaiMNPPCNW74htA7ab9Km). Figma copy pending (Figma MCP Starter limit).
- Scope agreed: whole canvas on this branch EXCEPT Pro (Pro screens, saved names, group limit, memories, 30 scans, read-only groups) and Receipt Studio.
- Done: palette (`AppColors` + `design/tokens.json`: forest/lime/teal/coral on mist; new `Action`/`OnAction` for primary buttons), new logo (`AppLogo`, torn receipt), Android adaptive icon, iOS `icon-1024.png` + `store-assets/app-icon.svg`. Store name already "split".
- Done (step 2): `HeroCard` (forest + teal disc + lime bar) used by every `TotalCard` (Home, Summary, Group balance — lime when you're owed, Settle up); tab bar with rounded top and lime centre scan button (`LocalScanAction`); new Home (scan hero, recent bills / how it works); borderless white cards on light (`CardBorder`); forest splash + onboarding hero. All other screens inherit the palette/components.
- CI green (android, ios-compile, ios IPA, SQL). Not checked on a device: spacing/contrast, tab bar overlap with content.
- Not verified: compile (CI), icon rendering on device.

## Phase 30 — Screen-by-screen canvas match (rebrand branch)
Process (owner rule): one screen at a time against its canvas artboard; every Kotlin file has a handover KDoc (what each section does) signed `Created by Andrew Abo Alhana — AA`.
- [x] Home — greeting + date, balance hero (net, ليك/عليك, سوّي الحساب) when in groups else scan hero, scan card, group tiles (`GetGroupsOverviewUseCase`, my balance per group), recent bills card. CI android green.
- [x] Scan / consent (bottom sheet) / scanning / failed + daily-limit card (Pro link omitted on rebrand)
- [x] Review (top back, found strip, "+ صنف جديد" row, canvas adjustment order, total line)
- [x] People ("مين معاك؟", initial avatars, ✕ remove, top back; saved names = Pro only)
- [x] Assign (initial strip with ring, bordered item cards with stacked initials, split-all beside Next)
- [x] Summary (initial avatars, share sheet + تمام side by side)
- [x] History (chips الكل/الشهر ده, tinted rows w/ day label, forest month card, coral clear)
- [x] Groups (header join pill, balance chips) + New group (full screen; icon picker not stored yet)
- [x] Join (preview card above code field)
- [x] Group detail (invite circle, initial strip → Manage view, scan + expense buttons) + Group manage view
- [x] Add expense (scan circle, big amount, white who-paid card) · [ ] Group item split · [x] Settle up (cards with اتدفع/فكّره, InstaPay row) · [x] Invite (big code, checks, share + تمام; no QR yet)
- [x] Settings (lime initial header) · [x] Auth (brand block, guest link) · [x] Onboarding (forest hero + sample card) · [x] Splash (wordmark) — new `Wordmark` composable
Note: the 209 KDoc headers added earlier only carry the file name; each file gets its real handover description when its screen is done.

## Phase 31 — Home bell + "قريباً مع Split" offers (rebrand branch)
- [x] Canvas: Home bell links to new **Notifications** artboard; Home gets "قريباً مع Split" offers carousel.
- [x] Backend: `supabase/migrations/20261208120000_offers.sql` — read-only `offers` table (RLS: active, not ended). Fill rows from the dashboard; section hidden while empty.
- [x] Code: `feature/offers` (Offer, OffersRepository(+Impl), GetUpcomingOffersUseCase); Home bell (coral dot when offers exist) + offers carousel; new `Route.Notifications` + Notifications screen (offers list / empty state).
- [ ] Group activity notifications (new expense, settle reminders) need push → BACKLOG. Not verified on device.

## Phase 32 — Scan accuracy regression fix
- Reverted the "thinking off" part of 0c3fc82: gemini-3.x uses default thinking, 2.5 gets 1024 budget; maxOutputTokens 16384 (thinking counted against 4096 truncated long receipts). Attempt timeout 40 s, chain budget 110 s; app HTTP timeout 130 s so it outlives the server. Needs `supabase functions deploy scan-receipt` (shared by both branches). Not verified against real receipts here.
- All Phase 30 screens restyled without waiting for CI (owner asked); compile errors, if any, get fixed from the owner's Android build.
- Home first paint: splash waits (≤4 s) for HomeViewModel `ready` (groups + offers) so Home no longer jumps. Offers read with `publicGet` (anon key when signed out). Tab bar sheet now runs under the system nav bar.

## Phase 33 — Notifications A1 (DB feed)
- [x] `20261208130000_notifications.sql`: `notifications` table (own rows via RLS), triggers on expenses/settlements, `notify_due_soon()` (pg_cron 07:00 UTC when the extension is enabled), `mark_notifications_read()`. Test `rpc_test_notifications.sql` passes on local Postgres 16; added to CI.
- [ ] Apply on Supabase (SQL editor) + enable pg_cron.
- [x] A2 in-app feed: `feature/notifications` domain/data, Notifications screen (النهارده / قبل كده + offers), mark-all-read on open, Home bell dot = unread count, tap → group. Not compiled locally.
- [x] A3 Android: `google-services.json` (com.aa.split), FCM (`FcmTokenSource`, `SplitMessagingService`, channel `split_activity`, Android 13 permission), shared `PushTokenSource`/`PushRegistrar` → `register_push_token` RPC (`20261208140000_push_tokens.sql`, test passes locally). iOS → `docs/IOS-PENDING.md`. Not compiled locally.
- [x] A4 code: Edge Function `send-push` (FCM HTTP v1, RS256 grant via WebCrypto, deletes dead tokens), guarded by `x-push-secret`. Setup in chat: secrets `FCM_SERVICE_ACCOUNT_B64` + `PUSH_WEBHOOK_SECRET`, deploy with `--no-verify-jwt`, Database Webhook on notifications INSERT. Not run yet.
- [x] Owner-only expenses: trigger `expense_owner_only` (all expense RPCs), add/scan buttons hidden for members. `remove_member` now returns 'deleted' | 'kept_as_name' and the app says which (member with history stays as a name so balances stay right). Migration `20261208150000_owner_expenses_remove_result.sql`, test passes locally.
- [x] A4 hook as SQL (pg_net + Vault) instead of the Dashboard webhook: `20261208160000_push_trigger.sql`. Not in CI.
- [x] Push tap opens the group (Android: `group_id` extra → `PendingGroupOpen` → AppRoot). iOS tap → IOS-PENDING.
- [x] A5 reminders: `send_reminders(p_group, p_member)` (1/day per sender→receiver, migration `20261208170000_reminders.sql`, test passes locally). "فكّره"/"فكّر الكل" send push; name-only members fall back to the share sheet.
- [x] B1 group icon: `groups.icon` + `set_group_icon` (`20261208180000_group_icon_dead_tokens.sql`, test passes locally); `GroupIcons` (sparkle/home/receipt/activity with fixed tints) used by New group picker, Groups list, Home tiles; forest "اعمل الجروب". Dead push tokens now removed via `remove_push_tokens` RPC (anon + webhook secret).
- [x] B2 expense count in the groups list (`expenses(count)`, fallback when not available). B3 inviter name (`20261208190000_invite_inviter.sql`, test passes). B4 manage view per canvas: date card with quick chips, inline add-by-name, lime "ادعيه", actions card (share summary / settlements / revoke / leave).
- [x] B5 invite QR via qrose 1.0.1 (forest rounded modules, white tile).
- [x] B6 group item split: Assign in group mode = canvas "وزّع الأصناف" (per-item member toggles, "كل واحد عليه" with service/VAT, تمام). Canvas "فاتورة للجروب" (method chooser) is covered by the AddExpense segmented control.
- [x] C1 merchant: prompt asks for "merchant" (ReceiptPrompt.kt + index.ts together), parsed + test, stored on Bill/History (old entries default ""), History/Home show the shop name + its first letter. Needs `supabase functions deploy scan-receipt`. Not tried on real receipts.
- [x] C2 "فيها أنا": "ده أنا" chip per person in People (MarkMeUseCase, one per bill) → saved as includesMe in History (no name matching). C3 Review zero-value yellow strip under the adjustments card. C4 Settings InstaPay as a list row + editor dialog. C5 Onboarding: 3 swipeable pages with dots, "التالي" → "يلا نبدأ".
- [x] Motion pass: screen transitions (AnimatedContent, RTL-aware), SplitLoader (bobbing logo + bouncing dots) replaces the old loader, GroupDetailSkeleton shimmer, ScanOrbit + easing progress + spinning step dots on scanning, press-scale on all buttons, SplitCard animateContentSize, Assign animated borders/checks + tinted sharer initials; "قسّم على الكل" one line (canvas updated).
- [x] Google sign-in (Android, Credential Manager + nonce → Supabase id_token) and Apple/Google hooks for iOS (IosSocialBridge, Swift side in IOS-PENDING). Buttons hidden when not configured. Needs GOOGLE_WEB_CLIENT_ID (gradle property / CI secret) + Supabase Google provider.
- [x] Back stack: navigate() ignores duplicates, tabs sit on Home (back from a tab → Home, not exit), replace()/back(n) for Join→Group and group item split (one transition). Confirm dialog buttons: side by side, tighter padding + single line (delete-account fits). Scanning: dots removed.
- [x] Group detail: "صوّر فاتورة" + "مصروف" pinned at the bottom (StepScaffold bottomBar), owner only.
- [x] Privacy policy (EN + AR, privacy-policy.html + docs/PRIVACY-POLICY.md): Gemini scanning, 3/day limits, Google sign-in, Firebase push + tokens, notifications feed, offers, InstaPay, local history.

## Pro on the Split identity (branch `feat/pro-rebrand`, draft PR #4 — do not merge yet)
- ✅ Rebrand merged into Pro (rebrand UI wins); Pro wiring re-applied: DI (`proModule`, `receiptModule`), routes Pro / ReceiptStudio / Memories, Play Billing dep, FileProvider, error messages, CI pro migrations + `edge-functions` job.
- ✅ People: "أسماء محفوظة" chips (Pro), long-press removes; lapsed → blurred + "جدّد Pro".
- ✅ Settings: forest Pro card (try Pro / memories / manage). Scan limit card: "اعرف عن Pro" link (Pro = 30/day, server-side).
- ✅ Groups / JoinGroup: one-group limit dialog. GroupDetail: read-only when Pro lapsed (owner controls hidden + renew card), "شارك حساب الجروب كفاتورة".
- ✅ Summary "شارك الفاتورة" and History (expanded bill) → Receipt Studio.
- ✅ Screens rebuilt per canvas: Pro paywall + "اشتراكك" status, Memories, Receipt Studio (studio / themes / customize / new theme).
- ✅ Privacy policy: Split Pro section (EN+AR). IOS-PENDING: StoreKit section.
- ✅ Yearly + monthly: one Play subscription `split_pro`, base plans `monthly` / `yearly`, "وفّر N٪" from store prices. 👤 create it in Play Console (docs/PRO-SETUP.md).
- ✅ Studio extras (Pro): صورتك (device-only background), توقيعك (finger pad), QR إنستاباي (saved address), ستيكرز (max 4), فوانيس (lanterns). Memory style cap 2→6 KB (migration 20261212120000). ⚠️ verify the gestures/picker on a device.
- ✅ CI debug APK now has the public backend values + is uploaded as `split-debug-apk` (the old one said "الخدمة مش متظبطة").
- 👤 Figma frames for the Pro screens: Figma MCP blocked in this environment → still pending (rule: add frames + node ids).
- 🔲 iOS compile for the Pro branch — checked at the end, after Android (owner's call).
- 👤 Billing console setup (Play product, service account, Supabase secrets, RTDN) — all at once before internal testing (`docs/PRO-SETUP.md`).
- ✅ Scan review: tap an item to edit its name/price inline (AI misreads).
- ✅ Force update: `app_config` table (migration 20261212130000, public read) — min_version blocks with ForceUpdateScreen, latest_version shows a dismissible dialog. Android versionCode / iOS CFBundleVersion. 👤 run `supabase db push --remote`; to force an update raise `min_version` for the platform row.
- ✅ Bugs: chevrons mirror in English (row chevrons point right, back points left); History: swipe a bill to delete it (Undo in the snackbar).
- ✅ Multi-unit items ("5× Nachos"): AI returns qty (prompt updated in both copies), scan review shows the 5× badge + unit price and edits qty with −/+, Assign card opens into "all together" + one row per unit (per-unit split, "4 of 5 assigned", reset links). Tests: MultiUnitItemsTest, qty parsing, prompt. 👤 redeploy `scan-receipt` for the new prompt.
- ✅ Group split by items: multi-unit lines (5×) open into per-unit rows with member toggles; per-unit cents flow through CalculateShares.
- ✅ Bill history in the cloud for everyone (bill_history table + RPCs, migration 20261218120000): mirrored on save/delete/clear, merged back on sign-in. 👤 supabase db push --remote.
- ✅ Post-release control (migration 20261218130000_control, tests rpc_test_control):
  - offers targeting: audience (all/free/pro), platforms, langs, min/max version, user_ids → `list_offers()`.
  - campaigns table: your own pushes (now / at a time / daily / weekly, same targeting, route to a screen); pg_cron every minute → `send_due_campaigns()` → notifications (kind `announcement`) → push.
  - app_config: `flags` (scan / groups / offers / pro; missing = on), banner (ar/en, info|warning, until), `support_email`.
  - profiles.banned → scan-receipt returns 403 "banned".
  - Settings: "ابعتلنا رأيك" (mail) + "قيّم Split" (store) from app_config.
  - Firebase Crashlytics + Analytics (Android). ⚠️ not verified on a device.
  👤 db push; enable pg_cron (Database → Extensions) for campaigns; redeploy scan-receipt + send-push; set support_email.
- ✅ Pro build: audience targeting by plan (migration 20261218140000_control_pro: audience_matches uses is_pro), flags.pro pauses new subscriptions + hides "جرّب Pro" for free users.
- ✅ Daily encrypted DB backup workflow (`.github/workflows/db-backup.yml`). Needs secrets SUPABASE_DB_URL + BACKUP_PASSPHRASE; schedule runs only once it's on the default branch (not verified yet).
- [ ] Admin dashboard: spec in `docs/ADMIN-DASHBOARD.md` (pages, features, analytics sources, security via admin RPCs + is_admin). Design in Claude Design: https://claude.ai/artifact/8P5fay3rXL3uoNLHXLTxzE (all 10 pages + Sidebar component). Figma frames pending (Figma MCP Starter-plan limit reached 2026-12-18). Stack decided: React + supabase-js.
- ✅ Admin backend: migration `20261218150000_admin.sql` (is_admin + assert_admin, admin_audit, touch_session, scan_events + log_scan_event, admin_* read/write RPCs) + `rpc_test_admin.sql` (passes locally). App reports last seen/platform/build (TrackSessionUseCase). scan-receipt logs outcome/items/ms (no image/text). Needs `db push` + redeploy scan-receipt; first admin: `update profiles set is_admin = true where id = '<your uuid>'`. Dashboard web app (React) not built yet.
- ✅ Pro build: `20261218160000_admin_pro.sql` — admin_pro_stats(), admin_grant_pro(user, days) (logged) + test.
- ✅ Admin dashboard web app `admin/` (React + Vite + supabase-js), all 10 pages from the canvas; login (Google / email link) + server-side admin check; `VITE_MOCK=1` design-review mode; CI job `admin-dashboard` builds it. Screenshots checked against the canvas in mock mode (fonts fell back offline). Not tried against the real Supabase yet.
  - Differences from the canvas (data we don't have, or controls needed to save): KPI "وصلوا لحد الجروب"→"حسابات موقوفة", "إشعارات فشلت"→"إشعارات اتبعتت"; funnel starts at sign-in (no install count); Feedback page links out (email / Crashlytics / Play Console); Audit shows backup schedule + restore command (no GitHub status in the browser); Pro "الدخل" links to Play Console; added: banner duration pills + save buttons for versions/support, campaigns list under the composer. TODO: mirror these in the canvas + Figma.
- ✅ Scan: service / VAT printed only as an amount (e.g. Talabat "Service fee EGP 29.99") → `serviceAmount`/`vatAmount` in the prompt (both copies), converted to the equivalent rate in `parseScanJson` (`rateOf`). Tests in ParseScanJsonTest. Needs `scan-receipt` redeploy. Not tried on real receipts yet.
- ✅ Admin "صفّر مسح النهارده" also clears today's device + network counters (scan_events keep hashed device/IP; migration 20261219120000 + test). Needs db push + scan-receipt redeploy; resets for scans made before the redeploy only clear the account counter.
- ✅ Text/icons without an explicit color were black on the dark theme (Material's LocalContentColor default): AppTheme now provides LocalContentColor = AppColors.Text (follows dark/light). Two hero-only overlays use OnHero instead of hard-coded white. Not checked on a device yet.
- ✅ Scan speed/cost: Gemini 3.x thinkingLevel from GEMINI_THINKING (default low); scan_events store model + tokens (migration 20261221120000 + test); dashboard Scans → التكلفة card; docs/SCALING-PLAN.md. Accuracy at 'low' not checked on real receipts yet — if worse, set GEMINI_THINKING=high.
- ✅ Groups are collaborative: any member adds expenses (migration 20261221130000 replaces the owner-only trigger with members-only; delete stays creator/owner); expense rows show "ضافه X" when the adder isn't the payer; same-amount-in-24h warning dialog before saving. Free group cap counts OWNED groups only — joining is never capped (`my_group_count` counts role=owner; join_group has no cap). SQL test rpc_test_group_collab. Not tried on a device yet. Figma frame for the duplicate dialog pending (Figma limit).
- ✅ (Pro) group_is_writable now follows the group OWNER's plan/cap (migration 20261221140000) so free members can write in every group they joined; add-expense bar needs writable.
- ✅ Group expense rows expand on tap: who paid how much, each person's share, who added it. Not tried on a device. Figma frame pending (Figma limit).
- ✅ Add-expense amount field sizes to its measured text (no inner horizontal scroll), shrinks for long amounts, LTR digits, max 12 chars. Not tried on a device.
- ✅ Banned accounts can't write anything in groups (migration 20261221150000: triggers on groups/members/expenses/splits/payers/settlements/invites; leaving still allowed). App shows the existing 'account suspended' message. Needs `db push`.
- ✅ Offers are live deals now: list shows only started offers; title «عروض Split» (no «قريباً»); per-offer optional place (type, Maps link or lat/lng, address, phone, details, badge) set in the dashboard Offers page; tapping a card opens OfferDetailsSheet with «افتح على الخريطة»/«اتصل»; anonymous tap counter shown in the dashboard. Migration 20261221160000 (needs db push). Not tried on a device. Figma frame for the sheet pending (Figma limit).
- ✅ Removed AD_ID permission merged by Firebase Analytics + disabled adid collection (Play Advertising-ID declaration = No). VERSION_CODE → 4.
- ✅ iOS: StoreKit 2 Pro (split_pro_monthly/yearly, server-checked via App Store Server API, notifications v2 endpoint), Sign in with Apple + Google (GoogleSignIn SPM), paywall terms/privacy links, iPhone-only, CI manual signing. Owner setup: docs/IOS-STORE-SETUP.md. Swift blind-written — verify on TestFlight.
- ✅ iOS push: FirebaseMessaging (SPM), PushBridge.swift (permission, APNs → FCM token, foreground banner, tap → group/route), IosPushTokenSource, aps-environment + background mode, send-push apns sound. Owner setup: docs/IOS-STORE-SETUP.md §6. Not tried on a device.
- ✅ Push: pg_net timeout 5 s → 30 s (migration 20261222120000, apply with db push) + send-push sends to devices in parallel.

## Profile v2 (branch `feat/profile`) — canvas page "Profile"
- ✅ Migration `20261222140000_profiles_public.sql`: @username (unique, `^[a-z0-9_]{3,20}$`), Pro-only preset title + card accent, avatar version, private flag, reports + blocks, `get_my_profile` / `get_public_profile` (no money, places, friends or email) / `update_profile` / `username_available` / `set_avatar` / `report_profile` / `block_profile`, admin `admin_profile_reports` + `admin_resolve_profile`. Level, streak and badges derived from existing rows. Test `rpc_test_profiles.sql` in CI.
- 👤 `20261222140100_avatars_bucket.sql` (Storage bucket `avatars`, public-read, own-folder writes, 512 KB cap) — Supabase only, not in CI: `supabase db push`.
- ✅ App: `feature/profile` (MVI): own profile Free/Pro, edit (photo → 512px JPEG, live @username check, Pro titles/colors, private switch, InstaPay), share card (PNG, no amounts), personal QR, public profile (invite to a group via share sheet, InstaPay copy for group mates, shared groups, badges, report/block). Entry: tap the header in Settings. Links `billsplitter://u/<name>` + `u.html?u=<name>`.
- ✅ Dashboard: «البلاغات» page (reset name/title/photo or dismiss; audited).
- ✅ Privacy policy: "Your profile" section (2026-12-22). 👤 Play Data safety: add "Photos" (optional, profile photo) + "Name / User IDs" already declared; App Privacy (Apple): "Photos or Videos — linked to user, App functionality".
- ⚠️ Compiled only in CI; not tried on a device (photo picker, share card PNG, deep link `billsplitter://u/`).
- ✅ Figma page with the 5 profile frames (AR): Free `114:2`, Pro `114:161`, Public `114:356`, Edit `114:492`, Share card `114:577`. 🔲 rename frames/page + EN mirror + the new @username search field (Figma MCP Starter limit hit).
- ✅ Tap a group member (with a @username) → their profile (`group_member_usernames`); exact @username search on the profile screen; profile lookups capped at 30/min (`20261222160000_profile_lookup.sql`, 👤 `supabase db push`).

## Security hardening (branch `feat/security`)
- ✅ Session tokens encrypted at rest: Android Keystore AES-256-GCM (`AndroidSecureStore`), iOS Keychain (`SecurityBridge.swift`); one-time migration from the plain store.
- ✅ App integrity on `scan-receipt`: Play Integrity (nonce = device + 10-min window, PLAY_RECOGNIZED, device integrity) / DeviceCheck. `INTEGRITY_MODE` off | log (default) | enforce. Tests `_shared/integrity_test.ts`.
- 👤 Setup: `PLAY_CLOUD_PROJECT` GitHub secret + Play Integrity API linked/enabled; Apple DeviceCheck key → `APPLE_DC_KEY_ID`, `APPLE_DC_KEY_P8`, `APPLE_TEAM_ID`; deploy `scan-receipt`; after a few clean days set `INTEGRITY_MODE=enforce`.
- ⚠️ Not verified on a device (Keystore migration, Play Integrity token, Keychain/DeviceCheck — iOS Swift compiles only in the TestFlight workflow).

## Admin controls v2 (branch `feat/admin-controls`)
- ✅ Migration `20261222190000_admin_controls.sql` + test: `admin_settings` (scan limits free/Pro, AI daily budget + token prices, Gemini model, integrity mode), `runtime_settings()` for scan-receipt, `integrity_events`, `device_blocks`, `admin_revoke_pro`, `admin_adjust_scans`, `admin_force_logout`, `admin_group`, group locks (`group_locks` → `group_is_writable`).
- ✅ scan-receipt: dashboard settings override env (INTEGRITY_MODE, GEMINI_MODEL), blocked devices → 403 `device_blocked`, budget reached → 503 `ai_paused`, integrity failures logged.
- ✅ Dashboard: new «الأمان والتكلفة» page; user panel (Pro grant/revoke, extra scans, profile reset, force logout); group detail + lock.
- 👤 `supabase db push` + `supabase functions deploy scan-receipt` + rebuild/upload the dashboard. Set the real Gemini token prices on the page.
- 🔲 Canvas artboards for the new dashboard page/panels.

## Remote config v2 (branch `feat/remote-config`)
- ✅ Migration `20261222200000_remote_config.sql` + test: maintenance (+AR/EN message), per-flag rollout (percent / allow-list / min app version), free-form `config_values`, `feature_on()` (same FNV-1a bucket as the app), server enforcement: scan (scan-receipt → 503 `feature_off`), groups + maintenance (`group_is_writable`), profiles (`get_public_profile`).
- ✅ App: `MaintenanceScreen`, config re-read on resume (30 s throttle), `AppConfig.isOn(flag, user, version)` (`core/config/Rollout.kt`, `RolloutTest`), new flags profiles / profile_search / share_card / receipt_studio / memories (entry points show "paused" toast), Pro paywall perk «بروفايل Pro» + subtitle from `pro_subtitle_ar/en`.
- ✅ Dashboard «التحكم في التطبيق»: new flags, rollout editor per flag, maintenance switch, values.
- 👤 `supabase db push` + `supabase functions deploy scan-receipt` + rebuild/upload dashboard. The new flags only work from this build on (older builds ignore them).
- ⚠️ Not verified on a device (maintenance screen, resume refresh).
- ✅ Control page: update card has Android / iOS tabs (min + latest version + store link per platform); iOS store link seeded (`20261222210000_ios_store_url.sql`).
- 🔲 Canvas artboards for the new Control sections.

## Recap «قسمتك» (branch `feat/recap`, PR #31, not merged)
- ✅ Migration `20261223120000_recap.sql` + test: `get_recap(year, month?)`, `recap_cards()`; computed on demand from groups + `bill_history` (Cairo days), own data only, Pro parts stripped server-side.
- ✅ App `feature/recap`: Free year (6 pages), Pro year (6 pages), month Free/Pro, stamps album, 1080×1920 share image without amounts, Home cards, AR/EN. Pages without data are skipped.
- ✅ Two flags, `recap_year` and `recap_month`: both ship at 0 % rollout (allow-list only), opened separately from the dashboard. Season: year 20 Dec – 31 Jan, month on days 1–10; allow-listed accounts see that card any day.
- ✅ `feat/item-split` is merged into this branch (one build for both).
- ✅ Rendered on a CI runner with Compose desktop (AR + EN); not verified on a device yet (motion, share sheet, performance).
- ✅ Page changes: opaque pages slide over each other under persistent bars (`RecapShell`), no fade; fixes the white flash seen on a device.
- Differences from the canvas: "stays on your profile" copy dropped (not built), the card turns by finger instead of phone tilt, place line doesn't mention cups (places aren't always cafés).
- 👤 `supabase db push` before release; rebuild/upload the dashboard for the new flag row.
- 🔲 Figma frames for WrapEntry / WrapY1–6 / WrapP1–6 / WrapM1–3 (Figma MCP call limit; canvas page «قسمتك (Wrapped)» is the source until then).

## Group expense by items (branch `feat/item-split`, PR #32, not merged)
- ✅ The form keeps its own copy of the receipt and who is on what: Equally ↔ By items, chips, Select all, back and reopening never undo it. Amount is locked to the items' total; an unfinished split blocks saving instead of falling back to equal; a new scan asks first and replaces nothing until it has items.
- ✅ Item screen (`GroupItemSplit.kt`): photo + name chips up to 5 people, faces grid from 6, Everyone, always-open items, per-unit split seeded from the whole line and merged back without losing people, `ItemEditorSheet` (fix / delete / add an item the AI got wrong).
- ✅ Also fixed: back to the items list + "next" used to clear every choice; an "equally" scan can switch to by items without spending another scan; expand arrow direction in English (solo screen too).
- ✅ `ItemSplitFlowTest` (reported bug + edge cases). Rendered on CI in AR/EN × dark/light and compared with the canvas (Groups › SplitPick*, SplitItemEdit, ExpenseByItems, ExpenseEqualKept, ExpenseRescan).
- ⚠️ Not verified on a device: bottom sheet with the keyboard open (iOS + Android), real member photos.
- 🔲 Figma frames (MCP call limit). App only: no migration.

## App Store review readiness (feat/ios-review)
- ✅ Privacy manifest, EN/AR permission texts, paywall renewal text + legal links always visible, terms link on sign-in, consent names every AI provider, delete dialog warns Pro users about store billing.
- ✅ Server word filter for names (`20261223160000_name_filter.sql` + test).
- ⚠️ Sign in with Apple token revocation on account deletion (`_shared/apple_revoke.ts`, tested with a fake Apple; needs the owner's key and a device).
- ✅ `docs/APP-STORE.md`: listing AR/EN, review notes, privacy answers, checklist.
- ✅ Canvas: paywall, sign-in, consent, delete dialog (`SettingsDelete`) updated. 🔲 Same frames in Figma (MCP call limit hit again 2026-12-23).
- ✅ App Store images: 9 iPhone 6.9" frames + paywall review image (rendered from the canvas design, not device captures).

## Home first load (fix/home-loading)
- ✅ Returning users no longer see the "no groups" Home while data loads: last known groups + balances (per account, cleared on sign-out) show at once and refresh behind; first time on a phone shows placeholders.
- ✅ Balances load side by side with one request per group (was about six, one after another). `GroupsOverviewTest`.
- ✅ The Groups tab opens with the same saved list too.
- ✅ A balance that failed to load shows "—", not "Settled up".
- ✅ Canvas: `HomeLoading`. 🔲 Figma frame (MCP call limit). App only: no migration. ⚠️ Not tried on a device.

## Settle up across all groups (feat/settle-all)
- ✅ Home "Settle up" opens one screen: a card per group with the people I pay / who pay me (net per group), photo rings (coral owes, teal is owed).
- ✅ "I paid" → push → the other person confirms ("Got it") or refuses; the balance changes only on confirm. Ask again once a day, or take it back. Name-only members: recorded at once + WhatsApp text, owner is notified.
- ✅ Server: `20261224120000_settle_claims.sql` + `rpc_test_settle_claims.sql`. 👤 needs `supabase db push` BEFORE this build is used. `send-push` already forwards the route.
- ✅ `SettleTest`. Canvas: SettleAll*, SettlePaidSheet, SettleConfirm, SettleAllEmpty. 🔲 Figma frames (MCP call limit).
- ✅ Rendered from the real code in AR/EN × dark/light and compared with the canvas; loading shimmer toned down in dark.
- ⚠️ Not tried on two real devices (push tap, WhatsApp, back from the bank app).

## First language (fix/first-language)
- ✅ New installs open in Arabic (Arabic phone or Arab country) or English (everyone else); existing installs keep their language. `FirstLanguageTest`. App only. ⚠️ Not tried on a device. No screen changed (no Figma frame).

## Remove name-only members (fix/remove-name-only)
- ✅ The owner sees a remove button next to "Invite". No history → deleted; settled → leaves the list, name stays on old expenses; open balance → asked to settle first.
- ✅ `20261224140000_remove_name_only.sql` + test. 👤 needs `supabase db push`. 🔲 Canvas GroupManage + Figma: the X next to "Invite". ⚠️ Not tried on a device.

## Group summary «ملخص الجروب» + insights «تحليلك» (branch `feat/analysis`, not merged)
- ✅ Bills keep their items: `HistoryEntry.items` + service / VAT / "me" per person (phone + `bill_history` payload, cap 8 → 32 KB, saved without items if the server refuses the size). Group by-items expenses store what each share is made of in `expense_items` (`set_expense_items`, called after `create_expense`, best effort). Older bills and expenses have no items and can't be backfilled. The scan prompt and scan function are unchanged; receipt images are still never stored.
- ✅ Migration `20261230180000_analysis.sql` + `rpc_test_analysis.sql` (run on a local Postgres with every earlier migration): `get_group_summary`, `get_member_summary`, `get_analysis('month'|'quarter'|'year')`; keyword categories in `spend_category()`; Pro parts (categories, price rise, service + VAT) stripped server-side for Free.
- ✅ App: `feature/groupsummary` (group + member screens, free), `feature/analysis` (hero + chart + forecast, in your groups, why it moved, categories, price rise, service + VAT). Entry points: a row in the group screen, a row in the profile. AR/EN, light/dark.
- ✅ Two flags, `group_summary` and `analysis`: both ship at 0 % rollout. Added to the dashboard's flag list.
- Rules: no conclusion from thin data (forecast needs 5 bills and 5 days, "why" needs 3 bills on both sides); EGP only; a solo bill counts only when "ده أنا" is marked or my name is on it; what I paid out of pocket is known for groups only.
- Differences from the approved mockup: "times" instead of "outings" (rent and fuel are in there too), "paid extra" instead of "you get back" in the groups card (settle-ups aren't in it), price card headline is generic, dates under the expenses.
- ✅ `InsightsTest` run with the Kotlin 2.4.21 compiler. ⚠️ NOT verified: full Android / iOS build (Google Maven is unreachable from the dev sandbox and GitHub Actions is blocked by billing), the screens on a device, `ItemSplitFlowTest` after its constructor change.
- 👤 `supabase db push` BEFORE shipping a build from this branch; rebuild/upload the dashboard; add yourself to both allow-lists.
- ⛔ Before opening the flags or releasing: update the privacy policy + store data forms (bill items are now stored) and decide on an off switch. Parked on Andrew's request.
- ✅ Canvas page «ملخص الجروب + تحليلك»: GroupSummary / MemberSummary / Insights × (AR, EN) × (dark, light), wording matches the app.
- 🔲 Figma frames for the same 12 boards (Figma MCP call limit), then list the node ids here.

## «بيتنا»: هات معاك + فواتير البيت (branch `feat/analysis`, not merged)
Approved design: prototype https://claude.ai/artifact/Ktrmh2bu5jjrvH7ojdgnFb (private) + sheets shopping / bills / widgets / urgent (AR/EN, light/dark).
- ✅ **Server**: `20261231150000..150300` + `rpc_test_home.sql` (local Postgres, every earlier migration and test too). List with history, own items with a photo, taught words, urgent (repeat once, then the requester is told), trips → group expense, bills (one / anyone / a share each, private, claim, monthly on the same day), usual-buying rhythm in plain SQL, one 5-minute job (`home_tick`). Six payments of the same bill at the same moment: one wins.
- ✅ **Controls**: flags `home_shopping`, `home_bills` (both 0 %) and `home_urgent / home_suggest / home_voice / home_ai / home_widget`; "New" / "Beta" label per feature with an end date (`app_config.labels`); 19 keys in `setting_defs` the dashboard draws by itself (new key = one row, no dashboard change).
- ✅ **Push**: three channels (activity / urgent / quiet), replaces by tag, Android buttons done from the notification (`HomeActionReceiver`). `push_test.ts`.
- ✅ **App, no screens yet**: catalogue of 294 items + 12 bill kinds with pictures (`composeResources/files/home_catalog.json`, built by `tools/home-catalog/build.py`; own drawings + Fluent Emoji, MIT), amounts, reading a written list on the phone, search, swaps, repositories, Koin. `HouseholdTest` run with the Kotlin compiler.
- ✅ **Screens** (`feature/household/presentation`): «هات معاك» (grid, quick amounts, details, write it, own item with photo, by place, going out, shopping mode, can't find → ask / swap, cost → split), «فواتير البيت» (this week / later / paid, add, anyone or a share each, details, claim, remind, pay → split), Home cards (+ a card that starts a home, can be hidden), tabs in the group, push taps open the right tab. Drawn from the real Compose code in CI (AR/EN, light/dark) and compared with the design sheets.
- Taps on the list show at once and travel together after 0.9 s; `ShoppingViewModelTest` covers taps that overlap with a slow server.
- ✅ `20261231170000_shop_ask.sql`: "Can't find it, is X OK?" stays on the item until answered (app or notification); Home overview says who a bill is on.
- Differences from the design: the reminder preview shows the exact words of the notification; no "she / he" wording, the app doesn't know it; Home flags stay closed until the dashboard config is loaded.
- ✅ New item photo from the camera or the gallery. Settings › «بيتنا»: what notifies me, turn a home back into a normal group (`20261231180000_home_prefs_read.sql`).
- ✅ Voice on Android («قولها», flag `home_voice`): the phone's own speech screen, free, no microphone permission. iPhone: Apple's speech recognition with our own "listening" card (`SpeechBridge.swift`).
- ✅ **Android widgets** (flag `home_widget`; not in the phone's picker until it opens): «هات معاك» (4x2 and 2x2), «فواتير البيت», «بيتنا». Plain RemoteViews, no new library. Refresh: app goes to the background, a home push, a press, every 2 h. Pressing an item = bought; «دفعتها» opens the amount. Amounts can be hidden. Drawn with Robolectric in AR/EN, light/dark. Differences from the design: system font (Android doesn't load app fonts in widgets), no people's photos, «افتح» instead of «فكّر» (a reminder is written in the app).
- ✅ **iPhone** (`iosApp/HomeWidget`, SwiftUI, iOS 17+): the same widgets + two for the lock screen; ticking an item runs in the app in the background, and waits in the App Group if iOS doesn't allow it. Notification buttons (`PushBridge.swift`). Built only with `IOS_HOME=YES` (👤 steps in docs/RELEASE-IOS.md), so today's releases don't change.
- `iOS build check` (Actions, by hand) compiles all the Swift, starts the app in a simulator and keeps a screenshot.
- ✅ **AI for unknown words** (flag `home_ai`, key `ai_items_per_day` = 10): a button in "write it as you say it", after its own consent. Only the unknown words go to `shop-understand` → Gemini Flash-Lite with the catalogue's names; answers are checked against known keys. What the person then adds is taught to the home, so the phone knows it next time. Cost counts in the daily AI budget. NOT verified: real answers (no key here).
- 🔲 **Next**: privacy policy text, Figma frames.
- Pharmacy items are never named in a notification, locked or not (the server can't know the phone's state); the approved mockup named them on an unlocked phone.
- ✅ GitHub Actions works again (31 Dec): Android build + unit tests, SQL, Edge Functions and dashboard are green for this branch, including the insights code above.
- ⚠️ NOT verified: voice with Egyptian Arabic, the camera and the widgets on a real phone; the new screens on a real phone or against the live server, notification buttons on a phone, pg_cron on Supabase.
- 👤 `supabase db push`, deploy `send-push`, rebuild/upload the dashboard, add the testers' ids to both flags. ⛔ Before opening: privacy policy (shopping habits and home bills are stored).
- 🔲 Canvas boards + Figma frames for all of the above (Figma MCP call limit).
