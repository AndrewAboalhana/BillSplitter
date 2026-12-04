---
description: Add an expect/actual platform API (Android + iOS) with DI wiring
argument-hint: <ApiName> <what it does>
---
Use the `cmp-mvi` skill, rule 7 and pattern 6. Add `expect` in `core/platform`, `actual` in androidMain and iosMain, register in both `platformModule`s if it needs injection. Note anything untestable here (iOS) in TASKS.md.
