# Plan — design gaps (rebrand branch)

Order = value ÷ effort. One step at a time; each step ends with TASKS.md updated and the canvas screen matched.

## Phase A — Notifications (Supabase + Firebase Cloud Messaging)
A1. **DB feed** — `notifications` table (user_id, group_id, kind, title, body, data jsonb, read_at, created_at), RLS = own rows only.
    Triggers: new expense → every other member; settlement recorded → payer + receiver; `notify_due_soon()` daily via pg_cron (2 days before due date).
A2. **In-app feed** — `feature/notifications` repo/use cases (list, unread count, mark read); Notifications screen = today / earlier sections
    (group activity + offers); bell dot = unread count; tap → open the group.
A3. **Firebase setup** — Firebase project, `google-services.json` (Android) + APNs key uploaded to Firebase (iOS); KMP: expect/actual
    `PushTokenProvider` (FCM Android, Firebase iOS via Swift shell) → `device_tokens` table (user_id, token, platform) via RPC.
A4. **Send push** — Edge Function `send-push` (FCM HTTP v1, service-account secret in Supabase only) called by a DB webhook on
    `notifications` insert. Android 13 permission prompt after first group join; iOS permission in the Swift shell.
A5. **Reminders as real push** — "فكّره" / "فكّر الكل" insert a `reminder` notification (rate-limited 1/day per pair) instead of only the share sheet.

## Phase B — Groups polish
B1. Group icon picker: `groups.icon` column + `create_group(p_name, p_icon)`; New-group picker; tiles use it.
B2. Expense count per group in the list (`groups … expenses(count)`).
B3. Invite preview "X عازمك": `preview_invite` returns inviter name.
B4. Group manage: due-date chips row, inline "أضف بالاسم" field, "شارك ملخص الجروب" (text via share sheet).
B5. Invite QR: add a small KMP QR encoder (lib in `libs.versions.toml`) and draw it in Compose.
B6. Group item split screen per canvas (replace the Assign reuse).

## Phase C — Bill flow polish
C1. Save the shop name: ask the AI for `merchant` (ReceiptPrompt.kt + index.ts together + tests) → History title + avatar letter.
C2. History "فيها أنا": mark "me" in People (default = account name) and store it with the bill.
C3. Review: zero-value yellow strip inline instead of the snackbar.
C4. Settings: InstaPay as a list row + edit sheet.
C5. Onboarding: 3 pages (scan / split / groups) with the dots, or drop the dots.

## Out of scope here (Pro branch)
Pro screens, saved names, memories, Receipt Studio/themes, Pro badge, "اعرف عن Pro", free-plan group note.

Created by Andrew Abo Alhana — AA
