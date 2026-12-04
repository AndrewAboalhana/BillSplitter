# Bill Splitter — CMP (Android + iOS)

Start here:
1. `TASKS.md` → Phase 0 (first build).
2. `CLAUDE.md` → project rules for Claude Code (open the repo with Claude Code and it picks everything up, including `.claude/skills`).
3. `docs/RELEASE-ANDROID.md` / `docs/RELEASE-IOS.md` → publish.

```
shared/        Kotlin Multiplatform + Compose UI (all app code)
androidApp/    Android shell (Application, Activity, manifest, icons)
iosApp/        iOS shell (SwiftUI host + project.yml for XcodeGen)
fastlane/      store upload lanes
.github/       CI + release workflows
design/        design tokens (Figma ↔ code)
docs/          PRD, architecture, release guides, store texts, backlog
.claude/       cmp-mvi skill, release skills, slash commands
```
