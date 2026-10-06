---
name: my-vehicles-design-system
description: Design system for Jetpack Compose M3 UI — new screens, dialogs, cards, buttons, badges, notices, theming, spacing, motion.
---

# Design system

Material 3 plus a *frosted-glass* layer. Every visual decision resolves to one shared token or one shared component; screens never invent values.

Exact numbers, alphas and color roles: [tokens.md](tokens.md). Read it before writing any dimension, alpha or color.

## Rules

1. **One `Defaults` object.** Corner radii, paddings, heights, durations live in a single `object Defaults`. A raw `.dp` or `tween(…)` literal in a screen is a missing token: add it to `Defaults`, then use it.
2. **Palette through `MaterialTheme.colorScheme` and `LocalSemanticColors` only.** No `Color(0x…)` in screens. Semantic meaning goes through `SemanticTone` (Neutral, Primary, Success, Warning, Error), which exposes `container`, `content`, `accent`; Success and Warning read from `LocalSemanticColors`.
3. **Containers, not fills.** Tinted surface = `tone.container` + `tone.content`. Standalone tinted text/icon = `tone.accent`.
4. **Glass family** for tabs, pills, category rows: translucent `surfaceVariant` (unselected) or `primaryContainer` (selected), alpha differs per dark/light, hairline border. All values come from one `GlassButtonDefaults`; retune there, never per call site.
5. **Edges via one `CardBorder`.** Outermost card of a group gets a 1.dp hairline; rows inside get none. A tinted card gets its accent at alpha 0.25. A border that is the only marker of a state (selected chip) is drawn directly, outside `CardBorder`.
6. **Traits layer.** `ThemeTraits(monochrome, colorAccents, outlines)` in a `CompositionLocal`, consumed only through `ThemeTraitsDefaults` adapters (`surfaceColor`, `borderColor`, `outline`, `cardElevation`, `dividerColor`, `accentColor`, `iconBackground`). Components route through the adapter; they do not branch on the trait.
7. **Accent propagation.** A surface standing for an entity (app, vehicle, source) provides its color via `LocalAccent`; child controls read it, so the whole surface reads as one color. The card fill stays neutral (`cardFill()`); color lives on the edge and the controls.
8. **Heights climb with weight.** Icon pill 36 → labeled pill 40 → glass tab 48 → dialog action 52. Touch targets ≥ 48.dp.
9. **Motion.** Press = spring scale to 0.97 + `VIRTUAL_KEY` haptic, via one `pressScale` modifier. Dialog/overlay = 220 ms fade + scale from 0.95. Screen push = 320 ms `FastOutSlowInEasing`. Bottom bars = bouncy spring slide. Read animated values inside `graphicsLayer` to skip recomposition.
10. **Color scheme as in `ui/theme/Theme.kt` (`MyVehiclesTheme`).** Always `com.materialkolor.dynamicColorScheme(BrandSeed, isDark, isAmoled)`; `BrandSeed` is the single accent token, not user-selectable (user only picks `ThemeMode` system/light/dark); no platform dynamic palette. No hand-written palette constants. Semantic roles M3 lacks go through `SemanticColors.kt`: source color harmonized to primary (`harmonizeWithPrimary`), tones 40/100/90/10 light and 80/20/30/90 dark, exposed by `LocalSemanticColors`. Success exists; add Warning there with the same recipe (amber source), not as fixed hex triplets. Optional layers on top of the scheme: Monochrome trait (neutral surfaces, no tint, no shadows, no elevation), pure-black dark (`isAmoled = true`). Decide dark/light from `background` luminance, not the stored mode. `tokens.md` palette and HSL derivation tables are external reference only; ignore them.
11. **Accessibility.** Contrast-pick content color for any user-chosen fill; `heading()` semantics on section titles; icon size 24 (20 small); respect UI scale (0.75–1.25, 0.05 steps) by overriding density, not font sizes.

## Component vocabulary

Reuse by role; create a new component only when none fits.

| Need | Component |
|---|---|
| Neutral/accented card | `SurfaceCard` → `SectionCard` (radius 18) → `SettingsGroup` |
| Settings rows | `SettingsItem`, `SettingsSwitchItem`, `ToggleRow`, `SectionTitle` (titleSmall, SemiBold, onSurfaceVariant) |
| Modal | `AppDialog` (title, description, content, footer) + `AppDialogActions` (primary filled, rest outlined; horizontal reverses so primary lands right; Auto stacks when labels overflow) |
| Bottom sheet | `AppBottomSheet` with 8.dp side inset, pill drag handle |
| Inline status | `StatusBadge(tone)` |
| Banner/hint | `Notice(tone, density = Comfortable \| Compact)` |
| Tabs/toggles | `SegmentedTabs` (glass) |
| Card actions | `ActionPillButton` + `ActionPillColors` (neutral, primary, warning, tertiary, destructive); layout rule below |
| Empty/stat | `EmptyState`, `InfoStatBox` |

## Adapting to a project

1. Name files after the roles above; keep the hierarchy `Defaults` → `*Defaults` (per family) → `ThemeTraitsDefaults` → component.
2. Keep material-kolor as the only palette source; adopt external's shape, size, alpha, motion and component structure on top of it.
3. Write each component once with KDoc stating its role, then forbid a second implementation.
4. Verify: grep screens for `\.dp\b` outside `Defaults`, `Color(0x`, `RoundedCornerShape(` with literals. Each hit is a violation.

## Card action buttons

List cards (`SurfaceCard`) put their actions in a footer, never inline beside the content: content block, `Spacer(ItemSpacing)`, `HorizontalDivider()`, `Spacer(ContentPaddingSmall)`, then the button grid.

- Icon-only `ActionPillButton`s, destructive action last (`ActionPillColors.destructive()`).
- Rows are independent and there is no limit on their number. Each row holds 1 or 2 buttons; rows are separated by `Spacer(ContentPaddingSmall)`.
- Row of 2: both `Modifier.weight(1f)`, gap `Arrangement.spacedBy(Defaults.ContentPaddingSmall)`. Row of 1: `Modifier.fillMaxWidth()`. Never leave a lone button at half width.
- Group by meaning, not by count: auxiliary actions (attachments, ...) each get their own row on top; the core pair edit/delete closes the card on the last row. Edit/delete are never split across rows.
- Example (attachments + edit + delete): row 1 attachments full width; row 2 edit + delete at `weight(1f)`. With two auxiliary actions: row 1 the pair at `weight(1f)`, row 2 edit/delete.
- No `IconButton`, no fixed-width (`MinTouchTarget`) pills in the card body.
- Reference: 2 actions `VehicleRefuelsScreen.RefuelItem`, `VehicleServiceTypesScreen.ServiceTypeItem`, `VehicleServiceReminderListScreen.ReminderItem`; 3 actions `VehiclesScreen.VehicleItem`, `VehicleServicesScreen.ServiceItem`.
