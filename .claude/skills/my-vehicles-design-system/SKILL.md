---
name: my-vehicles-design-system
description: UI rules for this app's Jetpack Compose screens, dialogs, cards and buttons — stock Material 3 with dynamic color, no style overrides.
---

# Design system

Stock Material 3. The app has no custom visual layer: every component renders with its Material defaults.

## Rules

1. **Theme.** `MyVehiclesTheme` = `MaterialTheme` with `dynamicLight/DarkColorScheme`; typography, shapes and motion are the defaults. Don't add colors, shapes or a custom type scale.
2. **Stock components, default parameters.** Containers: `Card` (`Card(onClick)` when clickable). Dialogs: `AlertDialog` with `TextButton` confirm/dismiss; form dialogs put their fields in a `verticalScroll` `Column` in `text` and add `Modifier.imePadding()`. Card actions (edit, delete, attachments): `FilledTonalIconButton`, aligned to the end; plain `IconButton` for utility icons (clear field, reload, overflow). Exclusive choices: `SingleChoiceSegmentedButtonRow`. Toggles: `Switch`. Filters: `LabeledDropdown`.
3. **Not allowed:** custom `RoundedCornerShape`, `.copy(alpha = …)`, borders, elevation, fixed component heights, `tween`/`spring` animations, `Color(0x…)`, `colors = …` overrides for looks.
4. **Allowed:** choosing a scheme *role* when it carries meaning: `colorScheme.error` for overdue/failure, `errorContainer` for the overdue banner, `primary` for success/OK. Material 3 has no success/warning roles, so there is no custom palette for them. Status is never color-only: always text (and an icon where useful).
5. **User data is not styling.** Vehicle colors render through `ColorDot` (next to the vehicle name) and the color picker; the tank gauge and attachment chips keep their hand-built sizes.
6. **Spacing** between components comes from `Defaults` (`ContentPadding`, `ItemSpacing`, …). Add a layout token there instead of a raw `.dp` in a screen.
7. **Accessibility.** Icon-only buttons need a `contentDescription`; whole-row toggles use `toggleable(role = Role.Switch)` with a display-only `Switch`; section headings use `SectionTitle` (heading semantics).
