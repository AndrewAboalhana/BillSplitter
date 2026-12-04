---
description: Apply a new brand/UI without touching feature logic
argument-hint: <figma link or token changes>
---
Edit ONLY `design/tokens.json`, `AppColors.kt`, `AppTheme.kt`, `core/ui/Components.kt`, fonts in `composeResources/font`, app icons (Android `res/`, iOS `AppIcon`, `store-assets/`) and the app name (`strings.xml`, `project.yml` CFBundleDisplayName). Features must keep compiling untouched — if a feature needs a change, the design system is missing a component: add it to `Components.kt` instead. See `docs/DESIGN-HANDOFF.md`.
