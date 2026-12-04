# Design handoff

- **Figma**: file link in `design/FIGMA.md`.
- **Tokens**: `design/tokens.json` ⇄ `core/ui/AppColors.kt`. Same names in Figma variables (collection "BillSplitter / Tokens").
- **Font**: Cairo (SIL OFL) 400/600/700 bundled in `composeResources/font`.
- **Layout**: mobile single column, max width 480dp centered; RTL forced; emoji used as icons (no icon font).
- **Screens in Figma (live v1)**: Splash, Home, Scan (upload / scanning / error / items), Consent dialog, People, Assign, Summary, Settings, Logo sheet.
- **Rebrand process**: design in Figma using the variables → export tokens → update `tokens.json` → `/rebrand` → replace icons (`androidApp/src/main/res`, `iosApp/.../AppIcon`, `store-assets/`) → new screenshots.

## Compose components & previews
- `core/ui/Scaffold.kt`: `StepScaffold` (header + API badge via `LocalApiBadge`, 4-dot `Stepper`, `BottomNav` with Back + gold Next), `AppBackdrop`.
- `core/ui/Widgets.kt`: `UploadZone`, `ScanLoader`, `ErrorCard`, `ConsentDialog`.
- `core/ui/Components.kt`: buttons, `AppCard`, `ListCard`, `GoldPanel`, `AppField`, `Avatar`, `PersonChip`.
- Every screen has private `@Preview`s with sample data (Scan: upload / scanning / error / items / consent; Settings: Gemini / OpenAI). Open in Android Studio's Compose preview; needs `compose.uiTooling` (androidApp, debug) and `compose.components.uiToolingPreview` (shared).
- Manual entry: `Bill.manualEntry` + `EnableManualEntryUseCase` show the items step with an empty list; scan returning no items enables it too.
- Known deltas vs Figma: Upload/Consent Figma screens lack the Back button and gallery/camera buttons; Assign lacks "split all"; Settings Figma has an extra "manual" tab. Code is the source of truth.
