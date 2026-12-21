# Figma — single source for palette, design system and real screens

File: `fPtSCW2N7lfOPZl6qvkKoi` (Starter plan: 3 pages, **1 mode per variable collection**, so light/dark pairs are separate collections).
Code is the source of truth: `core/ui/AppColors.kt` ↔ `design/tokens.json` ↔ Figma variables. Change tokens.json first, then code, then Figma.

## Page "Design System"
- **Variables**: `Primitives`, `Color Light`, `Color Dark` (semantic: bg/*, text/*, border/*, brand/*, status/*, tint/*), `Extras Light` / `Extras Dark` (status/info, accent/purple, text/subtle, border/strong, logo-ink, on-hero-text), `Avatar` (0-7), `Receipt Themes` (receipt/<theme>/paper|ink|accent for default, christmas, ramadan, eid, birthday, midnight), `Spacing`, `Radius`.
- **Text styles**: Readex Pro (AR) + `EN/*` set. App font is **Readex Pro** (not Cairo); receipt-only fonts: Amiri, Aref Ruqaa, Lalezar (bundled OFL).
- **Components**: Button, Chip, Field, TotalCard, ItemRow, Banner, Toast, Dialog, BottomSheet, EmptyState, PersonRow, TabBar, FeatureRow, PersonPill, BreakdownCard.
- **Frames**: `Foundations` (core palette, type, spacing, radius), `Responsive rules`, `App palette — from code` (extras, avatars, receipt themes, receipt fonts, Free vs Pro).

## Page "Screens AR" (390×844, RTL, built from the system, grouped in Sections)
1 Core flow (light) · 2 Groups & settle up (incl. G12 adjustments, G13 overview, G14 split by items, G15 several payers) · 3 Dark theme · 4 Responsive checks · 5 Receipt Studio (Pro) · 6 Pro, plans & limits.
Receipt frames keep their own theme colours (paper, themed backgrounds, theme tiles); all app chrome is bound to `Color Light` variables.
Page "Screens EN" mirrors the core flow only (not updated for groups/Pro yet).
