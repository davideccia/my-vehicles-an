package com.davideccia.myvehicles.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Layout tokens: spacing between and around stock Material 3 components, plus the sizes of the
 * few hand-built data visuals (attachments, gauges, color and icon pickers).
 *
 * Nothing here restyles a Material component: shapes, colors, elevation, heights and motion
 * always come from the Material 3 defaults.
 */
object Defaults {
    // Spacing
    /** Tiny vertical gap between stacked text lines. */
    val SpacingTiny: Dp = 2.dp
    /** Small gap between sibling elements. */
    val SpacingSmall: Dp = 4.dp
    /** Smallest content inset. */
    val ContentPaddingSmall: Dp = 8.dp
    /** Gap between sibling items. */
    val ItemSpacing: Dp = 12.dp
    /** Default content inset. */
    val ContentPadding: Dp = 16.dp
    /** Medium content inset. */
    val ContentPaddingMedium: Dp = 24.dp
    /** Expanded content inset. */
    val ContentPaddingExpanded: Dp = 32.dp
    /** Gap between small grid cells (icon picker). */
    val GridSpacing: Dp = 4.dp
    /**
     * Bottom room a scrollable list leaves so its last item is not under the FAB:
     * 56dp FAB + 16dp margin + 16dp breathing room.
     */
    val FabListBottomPadding: Dp = 88.dp

    // Empty state
    /** Hero icon size of an empty state. */
    val EmptyStateIconSize: Dp = 72.dp
    /** Gap between the empty-state icon and its message. */
    val EmptyStateGap: Dp = 16.dp

    // Inline progress (inside a button or icon button)
    /** Diameter of an inline progress indicator. */
    val InlineProgressSize: Dp = 16.dp
    /** Stroke width of an inline progress indicator. */
    val InlineProgressStroke: Dp = 2.dp

    // Status step row
    /** Size of the icon box in a status step row. */
    val StepIconBoxSize: Dp = 20.dp
    /** Size of the spinner in a status step row. */
    val StepSpinnerSize: Dp = 18.dp

    // Reports and gauges
    /** Height of the loading placeholder in a report card. */
    val ReportLoadingHeight: Dp = 40.dp
    /** Height of the tank gauge. */
    val GaugeHeight: Dp = 16.dp

    // Vehicle color swatches (user data)
    /** Default diameter of a color swatch. */
    val ColorDotSize: Dp = 24.dp
    /** Vehicle color dot next to a vehicle name in rows. */
    val ReportColorDotSize: Dp = 10.dp
    /** Outline of a swatch, so white stays visible on light surfaces. */
    val HairlineWidth: Dp = 1.dp
    /** Border width of a selected color swatch. */
    val ColorDotSelectedBorderWidth: Dp = 3.dp
    /** Outer (selection ring) size of a color picker swatch. */
    val ColorPickerRingSize: Dp = 40.dp
    /** Swatch diameter when not selected. */
    val ColorPickerSwatchSize: Dp = 36.dp
    /** Swatch diameter when selected. */
    val ColorPickerSwatchSelectedSize: Dp = 30.dp
    /** Check icon size inside a selected swatch. */
    val ColorPickerCheckSize: Dp = 16.dp

    // Icon picker
    /** Fixed height of the icon picker grid. */
    val IconPickerHeight: Dp = 240.dp
    /** Cell size of an icon picker entry. */
    val IconPickerCellSize: Dp = 40.dp
    /** Inner padding of an icon picker entry. */
    val IconPickerCellPadding: Dp = 6.dp
    /** Border width of the selected icon picker entry. */
    val IconPickerSelectedBorderWidth: Dp = 2.dp

    // Attachments
    /** Edge of a square attachment chip. */
    val AttachmentChipSize: Dp = 80.dp
    /** File-type icon inside an attachment chip. */
    val AttachmentChipIconSize: Dp = 36.dp
    /** Plus icon of the add-attachment chip. */
    val AttachmentAddIconSize: Dp = 32.dp
    /** Overflow button on an attachment chip corner. */
    val AttachmentOverflowButtonSize: Dp = 32.dp
    /** Height of a single-file attachment slot. */
    val AttachmentSlotHeight: Dp = 96.dp
    /** Thumbnail size inside a single-file attachment slot. */
    val AttachmentSlotThumbSize: Dp = 64.dp
    /** File-type icon size inside a single-file attachment slot. */
    val AttachmentSlotIconSize: Dp = 40.dp
    /** End inset reserving room for the overflow button in a single-file slot. */
    val AttachmentSlotEndInset: Dp = 56.dp
}
