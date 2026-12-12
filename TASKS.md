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
- [ ] One-group-per-user limit (pro plan later) — waiting for answer (member vs owner, server-side)
- [ ] Language option (AR/EN): needs all strings moved to resources — not started.
- Not verified here (no local Gradle/device): compile, UI layout, Switch colors, RTL arrow direction. CI + a real device must confirm.

## Phase 14 — shareable receipt (design only, Figma)
- [x] Figma (Screens AR): themed share-receipt R1 Default `59:1514`/`59:1571`, R2 Christmas `59:1642`/`59:1699`, R3 Ramadan `59:1770`/`59:1827` (closed → open, Smart Animate bouncy), R4 Customize sheet `59:1898` (themes, stickers, caption, "who pays next" roulette). Prototype: "افتح الفاتورة" → open, "خصّص" → sheet, "تطبيق" → Christmas.
- [ ] Not implemented in code. Animation specs: stamp scale-in, floating emoji drift, tear-edge reveal. EN mirror pending.
- [x] Figma Pro "Receipt Studio" (Screens AR): R5 customize v2 `61:1089` (live preview + theme grid, 6 themes), R6 styles & motion `61:1206` (fonts, backgrounds, paper, stamp, motion, sound, watermark), R7 Pro paywall `61:1288`, R8 solo-bill share from Summary `61:1334` (Pro works outside groups too), R9 pay moment start/end `61:1367`/`61:1400` (auto Smart Animate: paper drop, stamp, confetti), R11 memories gallery + year recap `61:1434`, R12 animation spec `61:1501`.
- Open product decisions: Pro price/trial (49 EGP/mo, 7 days are placeholders), which customizations stay free, billing (Play Billing/StoreKit) — not designed.

## Phase 15 — one group per user (free plan)
- [x] Migration `20261206160000_one_group_limit.sql`: `max_groups_per_user()` (=1, single place), `create_group` raises `group_limit`, `join_group` returns `{ok:false,error:group_limit}`; counts created OR joined; leaving frees the slot. Test `rpc_test_one_group.sql` + CI steps. Client message in `UserMessages.kt`.
- [ ] Not verified: needs `supabase db push`; existing users with >1 group keep them (limit applies to new create/join only). Pro will raise the limit (feat/pro). No new screen (error text only).

## Phase 16 — Pro, step 1 (server) — branch feat/pro
- [x] `20261206170000_pro_entitlements.sql`: `entitlements` (service-role only), `is_pro()`, `my_entitlement()`, `max_groups_for()`, read-only groups after lapse (triggers raise `group_read_only`; oldest group stays writable), `saved_people` (+`list_saved_people` hides names when not Pro, rows kept), `save_person`/`delete_saved_person` (`pro_required`), fixed `leave_group` for last member with expenses. Test `rpc_test_pro.sql`, run locally on Postgres 16 + CI.
- [ ] Next: Figma first (locked/blurred saved people, read-only group state), then verify-purchase Edge Function (Google Play Developer API + RTDN), then client Billing.
- Not verified: Play API/RTDN not built; nothing deployed.
- [x] Figma (Screens AR, Pro states): P1 saved-people picker `66:1089`, P2 locked/blurred names after expiry `66:1137`, P3 read-only group `66:1179`, P4 free one-group limit dialog `66:1215`. Not implemented in code yet. EN mirror pending.

## Phase 17 — Pro: purchases, Edge Functions, client billing (branch feat/pro)
- [x] Figma (Screens AR): P5 Pro active/manage `68:1089`, P6 settings free card `68:1119`, P7 purchase success `68:1138`, P8 payment pending/failed `68:1160`.
- [x] Server: `20261206180000_pro_purchases.sql` (+ test), Edge Functions `verify-purchase`, `play-rtdn` (+ `_shared`, Deno tests, CI job `edge-functions`). Owner checklist: `docs/PRO-SETUP.md`.
- [x] Client (written, NOT compiled locally — CI only): `core/platform/PlatformBilling` (Android = Play Billing 8.0.0 via callbacks; iOS stub), `feature/pro` (repo, use cases, ProViewModel/ProScreen), Settings Pro card, `Route.Pro`.
- [ ] Not done: P5–P8 pixel-polish in code (uses existing kit components), the gating UI in groups/people (P1–P4: locked names, read-only banner, limit dialog) and Receipt Studio — next steps; StoreKit (iOS); EN mirrors.
- [ ] Not verified: Play Billing API signatures (8.0.0) compile; nothing purchased on a device; Play product ids `pro_monthly` must exist.

## Phase 18 — Pro limits in the app (P1–P4) · branch `feat/pro`
- [x] Migration `20261206190000_group_writable_rpc.sql` (`group_writable(p_group)`) + test `rpc_test_pro_writable.sql` + CI step.
- [x] P1/P2 People: saved names (Pro = tap chips, new names auto-saved; lapsed = blurred locked names + "جدّد Pro وارجّع أسماءك"). Figma P1 `66:1089`, P2 `66:1137`.
- [x] P3 Group detail read-only: banner + renew button, add expense/invite/ghost/settle blocked. Figma P3 `66:1179`.
- [x] P4 One-group limit dialog on Groups (create) and Join (code) → Pro screen. Figma P4 `66:1215`.
- [ ] Not compiled locally: client Kotlin is verified by CI only; blur needs Android 12+ to actually blur (older = plain dots). Not tested on device.
- [x] Pro scan limit: `scan_pro_daily_limit()`=30 (free 3) in `20261206200000_pro_scan_limit.sql`; Pro skips device/IP caps; `scan-receipt` returns/uses `pro`. Test `rpc_test_pro_scan.sql`. Needs `supabase db push` + redeploy `scan-receipt`.

## Phase 19 — Receipt Studio slice 1 · `feat/pro`
- [x] `feature/receipt`: data-driven themes (default, christmas, ramadan, eid, birthday, midnight), `ReceiptCard` renderer (stamp, tear lines, emojis, caption, watermark), `ReceiptStudioScreen` (Figma R5 `61:1089`: preview + theme grid + caption), entry "🧾 شارك الفاتورة" on Summary. Everyone previews all themes; sharing a Pro theme → Pro screen; free shares default theme with watermark.
- [x] Share is TEXT for now (BuildReceiptTextUseCase).
- [ ] Next slices: PNG capture + share (expect/actual bitmap), R6 styles/fonts/paper/stamp, R9 pay-moment animation, R11 memories (needs DB table), R8 group share. Not compiled locally; layout unverified on device. Free-vs-Pro rule per customization (R6) still to decide.

## Phase 20 — Receipt Studio slices 2–5 · `feat/pro`
- [x] PNG share: card recorded with `rememberGraphicsLayer` → `ImageBitmap.toPngBytes()` (expect/actual) → `PlatformShare.shareImage` (Android FileProvider `${applicationId}.fileprovider`, cache `shared/receipt.png`; iOS UIActivityViewController). Falls back to text if capture fails.
- [x] R6 styles (font, background, paper, stamp, motion, hide watermark) in `ReceiptStyle`; any custom style or Pro theme = Pro to share, everyone previews. Figma R6 `61:1206`.
- [x] R9 motion: paper drop + stamp pop + confetti drift in `ReceiptCard` (replay button). Figma R9 `61:1367`/`61:1400`, spec R12 `61:1501`.
- [x] R11 memories: migration `20261206210000_receipt_memories.sql` (+ test, CI), `MemoriesScreen` (gallery, year recap, delete, locked = blurred placeholder, no content sent when lapsed). Figma R11 `61:1434`. Save from studio.
- [x] R8 group share: group detail "🧾 شارك حساب الجروب" → studio with group expenses (`ReceiptSource`). Figma R8 `61:1334`.
- NOT VERIFIED (no device/Mac here): real layout and animation feel on Android/iOS, blur on Android < 12, FileProvider share, iOS PNG/Share (blind-written), Compose APIs `toImageBitmap`/`asSkiaBitmap` are checked by CI compile only. The studio gained buttons "احفظ في ذكرياتي" / "ذكرياتي" that are not yet drawn in Figma (R5 frame needs them).
- Needs `supabase db push` for memories.

## Phase 21 — studio feedback round · `feat/pro`
- [x] Fonts really change now: bundled Amiri (كلاسيك), Aref Ruqaa (رقعة), Lalezar (عريض) in composeResources/font (OFL, see OFL-ReceiptFonts.txt). Old Serif/Monospace had no Arabic glyphs.
- [x] Paper "ورقة قديمة" (sepia wash, dark edges, specks).
- [x] Custom stamp message (replaces "عيد سعيد" etc.), also in text share and memories.
- [x] Custom themes: name, paper/ink/accent colors (swatches + hex), emojis, stamp; Pro; stored on the device (`KeyValueStore`, not synced across devices); travel inside saved memories.
- [x] Watermark text = app name "قسّم الحساب · Split" (`APP_WATERMARK`). Assumed that is what was asked; change the constant if not.
- [x] Figma R13 `73:1102` (Screens AR): studio v3 with fonts, old paper, stamp message, custom theme editor, save-memory buttons. Not verified on device.
- [x] Round 3: receipt header word = "Split"; memory-save errors now say clearly when the server lacks the RPC (needs `supabase db push`); "ذكرياتي" button in Settings; "🎨 عدّل ألوان الثيم ده" copies any ready theme into the editor (new custom theme, built-ins untouched). Free = default theme + default style only; everything else Pro to share (preview is free).
- [x] History: expanded entry has "🧾 شارك / خصّص الفاتورة" → studio with that bill (`ReceiptSource`); free shares default theme, Pro customizes. Figma: button on History not drawn yet. Not verified on device.

## Phase 22 — group expense split by items · `feat/pro`
- [x] Group "مصروف جديد" → "🧾 قسّم بالأصناف": scan or type items, then the normal assign screen runs with the group's members as the people (member id = person id). Each member pays only for their items + their share of service/VAT/delivery/tip (same `CalculateSharesUseCase`); members with no items get no row; the expense total = sum of member amounts. Saved through the existing `add_expense` RPC with explicit splits (no server change). Tests: `ItemSplitTest`.
- [x] Free forever: caption, custom stamp message, plain/lined paper, text/no stamp (`ReceiptStyle.usesPro`). Pro: themes, fonts, backgrounds, grid/vintage paper, round/box stamps, motion, custom themes, hiding watermark. Locked options show 🔒.
- [ ] Figma: "قسّم بالأصناف" button on the expense form and the "اتقسم بالأصناف" banner not drawn yet. Not verified on device.

## Phase 23 — multi-payer expenses (group) · `feat/pro`
- [x] One group expense can be paid by several members with different amounts: new `expense_payers` table + `create_expense_multi` RPC (payers must add up; main payer = largest kept in `expenses.paid_by`), balances now read `expense_payers`, single-payer RPC records its payer row via trigger, `remove_member` keeps payers. Migration `20261206220000_multi_payer.sql` (**needs `supabase db push`**), test `rpc_test_multi_payer.sql` (CI step added).
- [x] Expense form: "👥 أكتر من واحد دفع" → amount per member + live "ناقص/زيادة" banner; list shows "A + B" as payers. Client use case validates sum; no Kotlin unit test (repo fake too big) — covered by the SQL test.
- [ ] Figma: multi-payer form state + item-split button not drawn yet. Not verified on device.

## Phase 24 — Figma cleanup (palette + design system + real design)
- [x] New variable collections: `Extras Light/Dark`, `Avatar`, `Receipt Themes`; frame `App palette — from code` `83:45` (extras, avatars, receipt themes, fonts, Free vs Pro). `design/tokens.json` synced to `AppColors.kt` (dark values were stale) + receipt themes/fonts; `design/FIGMA.md` rewritten (old v1 text removed); CLAUDE.md font fixed (Readex Pro).
- [x] Screens AR regrouped into 6 Sections (ids `83:1543`…`83:1548`). The old dark-gold frames (R1–R13, P1–P8, G12, G13) were re-skinned to the new identity: app chrome bound to `Color Light` variables, receipt paper/theme tiles/themed backgrounds kept.
- [x] New frames: G14 split by items `83:1430`, G15 several payers `83:1488`.
- Not done: EN page not updated for groups/Pro; re-skinned frames are role-based (some small chips may need a manual tweak); Dark variants of Pro/Receipt frames not drawn.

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
- Figma: **NOT done** — Figma MCP Starter-plan call limit was hit; still to add: Settings "Language" card (two buttons العربية / English, above the Theme card) + an English (LTR) Settings frame. Add node ids here once drawn.

## Phase 27 — Limit can't be reset by clearing app data
- `DeviceId` now prefers `HardwareId` (Android `ANDROID_ID`, iOS `identifierForVendor`) over the random id stored in app data, so "clear data/reinstall" keeps the same device counter. Remaining gaps: factory reset, rooted/spoofed devices, iOS vendor-wide uninstall; real attestation (Play Integrity / App Attest) stays in `docs/BACKLOG.md`. Existing installs get a new device id once (their device counter starts fresh).
- NOT verified: compile (CI only), iOS `HardwareId` blind-written.

## Phase 28 — Pro branch gets the rebrand adjustments handling
- Ported from `feat/rebrand-groups-supabase`: AI auto-detect of delivery/discount/tip/deposit/service/VAT (prompt in `ReceiptPrompt.kt` + `scan-receipt/index.ts`, `DetectedAdjustments`, `ApplyDetectedAdjustmentsUseCase`), and the toggle fix: tapping VAT/service/etc. with value 0 no longer silently fails — it shows a message ("Value is 0 — … stays off", or "Enter a value first — it turns on once you save"). Tests: `DetectedAdjustmentsTest`, `ParseScanJsonTest`. Needs `supabase functions deploy scan-receipt` (prompt changed; untested on real receipts). Compile: CI only.

## Scan accuracy regression fix
- Restored Gemini thinking, maxOutputTokens 16384, timeouts 40s/110s, app HTTP 130s (cherry-pick from rebrand).
