# Tokens

## Shape and size (`Defaults`)

| Token | Value |
|---|---|
| CardCornerRadius | 16.dp (cards, dialog buttons, glass buttons) |
| CompactCornerRadius | 12.dp (notices, menus, text fields, inner panels) |
| SettingsCornerRadius | 14.dp |
| SectionCornerRadius | 18.dp (SectionCard) |
| PillShape | RoundedCornerShape(50) |
| CardElevation | 2.dp (0 in monochrome) |
| IconSize / IconSizeSmall | 24 / 20.dp |
| MinTouchTarget / TallTouchTarget | 48 / 52.dp |
| PillHeight / PillHeightLarge | 36 / 40.dp |
| GlassButtonHeight / DialogButtonHeight | 48 / 52.dp |
| ContentMaxWidth | 560.dp |
| ContentPaddingSmall / ContentPadding / Medium / Expanded | 8 / 16 / 24 / 32.dp |
| ItemSpacing | 12.dp |
| SheetSideInset | 8.dp |
| Badge | padding 10h × 4v, icon 14, gap 5 |
| Notice Comfortable | padding 16, icon 24, gap 12, bodyMedium |
| Notice Compact | padding 12h × 8v, icon 20, gap 8, bodySmall |
| Glass button | horizontal padding 12, icon–label gap 8, labelLarge Medium |

## Motion

| Token | Value |
|---|---|
| ANIMATION_DURATION | 220 ms (dialog, overlay) |
| ANIMATION_DURATION_SHORT | 180 ms (fade-out inside spring exits) |
| SCREEN_ENTER_DURATION | 320 ms, FastOutSlowInEasing |
| DIALOG_SCALE | 0.95 |
| PressedScale | 0.97, spring(MediumBouncy, StiffnessMedium) |
| List-row spring | stiffness 400 |
| Bottom bar enter | spring(MediumBouncy, StiffnessMedium) slide + 180 ms fade |
| DISABLED_ALPHA | 0.38 |

## Glass alphas (`GlassButtonDefaults`)

| Part | Dark | Light |
|---|---|---|
| Fill, selected (primaryContainer) | 0.55 | 0.72 |
| Fill, unselected (surfaceVariant) | 0.35 | 0.60 |
| Border, selected (primary) | 0.55 | 0.45 |
| Border, unselected (outline) | 0.40 | 0.60 |
| Tinted card border (`CardBorder.tinted`) | 0.25 | 0.25 |
| Monochrome border | 0.42 (outlineVariant/primary) | 0.34 |
| Divider, themed | outlineVariant lerp 0.18 toward surfaceTint, α 0.55 | same |
| Divider, monochrome | outlineVariant α 0.28 | same |

Card fill: `surfaceColorAtElevation(3.dp)`; monochrome swaps to `surfaceContainerHigh` (`primaryContainer` when selected).

## Brand palette

Reference only. Projects on material-kolor take the Warning source hue (amber, ~#F5BD48 dark / #7C5800 light) from here and nothing else; Success already lives in `SemanticColors.kt`.

Gradient: blue `#1E5AA8` → teal `#00AFAE`.

| Role | Light | Dark |
|---|---|---|
| primary | #005FAC | #A4C9FF |
| onPrimary | #FFFFFF | #00315D |
| primaryContainer | #D4E3FF | #004884 |
| onPrimaryContainer | #001C39 | #D4E3FF |
| secondary | #545F71 | #BCC7DB |
| secondaryContainer | #D8E3F8 | #3D4758 |
| tertiary | #6D5677 | #D9BDE3 |
| tertiaryContainer | #F6D9FF | #543F5E |
| error | #BA1A1A | #FFB4AB |
| errorContainer | #FFDAD6 | #93000A |
| warning | #7C5800 | #F5BD48 |
| warningContainer | #FFDEA8 | #5F4100 |
| onWarningContainer | #271900 | #FFDEA8 |
| success | #286C2A | #90D889 |
| successContainer | #ABF5A3 | #0D5316 |
| onSuccessContainer | #002204 | #ABF5A3 |
| background / surface | #FDFCFF | #1A1C1E |
| onSurface | #1A1C1E | #E3E2E6 |
| surfaceVariant | #DFE2EB | #43474E |
| onSurfaceVariant | #43474E | #C3C6CF |
| outline | #73777F | #8D9199 |
| outlineVariant | #C3C6CF | #43474E |

## Monochrome palette

| Role | Light | Dark |
|---|---|---|
| primary | #565E68 | #C8CED8 |
| primaryContainer | #DDE3EA | #3E4650 |
| background | #F7F8FC | #0B0C10 |
| surface | #FFFFFF | #131418 |
| surfaceContainerLowest | #FFFFFF | #06070A |
| surfaceContainerLow | #F2F4F9 | #111216 |
| surfaceContainer | #EEF1F7 | #17191E |
| surfaceContainerHigh | #E9ECF3 | #202228 |
| surfaceContainerHighest | #E3E6EE | #2B2E35 |
| surfaceBright / surfaceDim | #FFFFFF / #D9DDE5 | #383B43 / #0B0C10 |
| outline / outlineVariant | #747984 / #C5C9D2 | #8E929C / #444852 |

## Derivations

Custom accent `A`, HSL lightness delta `(dark / light)`:

| Role | Delta |
|---|---|
| primary | A itself; onPrimary = contrasting content |
| primaryContainer | +0.25 / −0.25 |
| secondary | +0.15 / −0.15 |
| secondaryContainer | +0.35 / −0.35 |
| tertiary | −0.10 / +0.10 |
| tertiaryContainer | +0.40 / −0.40 |
| inversePrimary | −0.40 / +0.40 |

Custom theme color `T`, delta `(dark / light)`:

| Role | Delta |
|---|---|
| background | +0.05 / +0.55 |
| surface | +0.15 / +0.45 |
| surfaceVariant | +0.25 / +0.35 |
| containerLowest | 0 / +0.50 |
| containerLow | +0.08 / +0.48 |
| container | +0.18 / +0.42 |
| containerHigh | +0.26 / +0.34 |
| containerHighest | +0.32 / +0.28 |
| surfaceBright | +0.40 / +0.12 |
| surfaceDim | −0.10 / +0.60 |

Every `on*` color is the contrasting content of its fill. Pure-black option (dark only): background, surface, surfaceDim = Black.

## Typography

Only `bodyLarge` is overridden (16sp / 24sp, +0.5sp tracking, Default family). Every other style is stock M3. Hierarchy comes from role + weight: section title = titleSmall SemiBold onSurfaceVariant; button label = labelLarge Medium.
