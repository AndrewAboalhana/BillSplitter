---
layout: default
title: Privacy Policy — Split
---

# Privacy Policy — Split

_Last updated: 2026-12-05. Contact: **Kotlinaizer@gmail.com**_

**Summary**: you can split a single bill without an account. Scanning receipts and using groups needs an account, and the data below is then stored on our servers. No ads, no analytics, no selling of data.

> The hosted copy is `/privacy-policy.html` at the repo root (GitHub Pages). Keep the two in sync. Review wording with a lawyer before wide release.

## Receipt scanning
- When you scan a receipt, the photo is compressed on your device and sent over HTTPS to our server, which forwards it to Google Gemini, only after you give consent. The server returns the result and **does not store or log the photo**.
- We keep a per-account counter of scans per day (limit 5) to prevent abuse.
- Manual entry sends no photo anywhere.

## Account
- Email, display name, and a password stored only as a salted hash by Supabase Auth.

## Groups
- Group names, member names (including people added by name), expenses, settlements and invite codes, visible only to the members of that group.
- Invite codes are stored hashed and expire; anyone with a valid code can join, the owner can revoke.
- If you leave a group or delete your account, your past expenses stay under your display name so balances remain correct.

## Single bills
Items, names and totals of a single bill stay in memory on your device.

## Service providers
Supabase (database, auth, functions) and Google (Gemini).

## Your choices
Delete your account in the app (Account → Delete account). Withdraw AI consent in the app. Contact us for questions about your data.

## Children
Not directed to children under 13.
