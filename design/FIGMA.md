# Design source (release 2)

The current design is the **Claude Design canvas** "قسّم الحساب — الهوية الجديدة" (identity, cards, 4 core screens; light + dark). Tokens: `design/tokens.json`, logo: `store-assets/app-icon.svg`.

The Figma file below is the **v1** design (Cairo font, dark, starry backdrop) and is outdated.

# Figma (matches the web PWA `bill-splitter.html`)

File: https://www.figma.com/design/JQnRqZ0OZeIkl3IleRY3MU (Starter plan = max 3 pages)

## Page "Design System"
- **Variables** `BillSplitter/Tokens`: colors (bg…bg4, card, border, border2, gold, gold2, text, text2, text3, green, red, blue, purple, avatar/0-7), `color/tint/*` (alpha tints: red-100, green-60, gold-180 …), radius/*, space/*.
- **Text styles** (Cairo, same sizes as web CSS): Logo 24/900, Amount 36/900, AmountSm 22/900, TitleLg 17/800, Title 16/700, Section 14/700, Body 14/600, Input 14, BodySm 13, Small 12, SmallBold 12/700, Caption 11, Micro 10, Tiny 9.
- **Atoms**: Logo/Mark, Button (Primary|Secondary), IconButton, DelButton, BtnAdd, Field (Filled|Placeholder), Avatar (Color 0-7, tinted), StepDot (Idle|Active|Done), StepLine, Hint.
- **Molecules**: Stepper (Step 0-3), AppHeader (Badge ok|none), ItemCard, PersonCard, PChip (Color × Selected), RateBox, ProgressRow, AssignCard (Assigned), TotalsPreview, GrandCard, SumCard (Expanded), UploadZone, ScanLoader, ErrorCard, BottomNav (Back), ProvTab, InstrBox, KeySection, ConsentDialog, HeroCard.

## Page "Screens" (instances only, RTL, 390×844, starry backdrop like the web)
Splash · Home · Scan Upload · Scanning · Error · Items · Consent · People · Assign · Summary · Settings (bottom sheet).

## Web → code mapping
Header + 4 circle stepper (📷👥🍽️💰, done=green, active=gold glow) + bottom nav (Back 95dp secondary + gold primary). CSS values: `.card` radius 13–16, `.btn` radius 13, `.inp` radius 11 border 1.5, gold gradient 135° `#d4a853→#f0c76a`.
TODO (see TASKS.md): align `StepScaffold`/`AppHeader` in `core/ui/Components.kt` with this header + stepper + bottom nav.
