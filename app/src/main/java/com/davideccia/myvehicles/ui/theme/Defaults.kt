package com.davideccia.myvehicles.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Single source of shape, size, spacing, motion and alpha tokens for the Morphe design layer.
 *
 * Screens and components never invent a raw `.dp`, `tween(...)` or radius literal: a missing
 * value is added here first, then referenced. Per-family tokens (glass alphas, card borders)
 * live in their own `*Defaults` objects and build on these.
 */
object Defaults {
    // Shape
    /** Cards, dialog buttons, glass buttons. */
    val CardCornerRadius: Dp = 16.dp
    /** Notices, menus, text fields, inner panels. */
    val CompactCornerRadius: Dp = 12.dp
    /** Settings groups and rows. */
    val SettingsCornerRadius: Dp = 14.dp
    /** Outer radius of a section card. */
    val SectionCornerRadius: Dp = 18.dp
    /** Fully rounded capsule shape for pills and badges. */
    val PillShape = RoundedCornerShape(50)

    // Elevation
    /** Resting card elevation; 0 under the monochrome trait. */
    val CardElevation: Dp = 2.dp

    // Icons
    /** Standard icon size. */
    val IconSize: Dp = 24.dp
    /** Small icon size. */
    val IconSizeSmall: Dp = 20.dp

    // Touch targets and heights (heights climb with visual weight)
    /** Minimum interactive target. */
    val MinTouchTarget: Dp = 48.dp
    /** Tall interactive target, used by dialog actions. */
    val TallTouchTarget: Dp = 52.dp
    /** Icon pill height. */
    val PillHeight: Dp = 36.dp
    /** Labeled pill height. */
    val PillHeightLarge: Dp = 40.dp
    /** Glass tab / button height. */
    val GlassButtonHeight: Dp = 48.dp
    /** Dialog action button height. */
    val DialogButtonHeight: Dp = 52.dp

    // Layout
    /** Maximum width of centered content on wide windows. */
    val ContentMaxWidth: Dp = 560.dp
    /** Smallest content inset. */
    val ContentPaddingSmall: Dp = 8.dp
    /** Default content inset. */
    val ContentPadding: Dp = 16.dp
    /** Medium content inset. */
    val ContentPaddingMedium: Dp = 24.dp
    /** Expanded content inset. */
    val ContentPaddingExpanded: Dp = 32.dp
    /** Gap between sibling items. */
    val ItemSpacing: Dp = 12.dp
    /** Side inset of a bottom sheet. */
    val SheetSideInset: Dp = 8.dp
    /**
     * Bottom room a scrollable list leaves so its last item is not under the FAB:
     * 56dp FAB + 16dp margin + 16dp breathing room.
     */
    val FabListBottomPadding: Dp = 88.dp

    // Bottom sheet drag handle
    /** Drag handle pill width. */
    val DragHandleWidth: Dp = 32.dp
    /** Drag handle pill height. */
    val DragHandleHeight: Dp = 4.dp
    /** Space above and below the drag handle. */
    val DragHandleVerticalPadding: Dp = 12.dp

    // Status badge
    /** Badge horizontal padding. */
    val BadgePaddingHorizontal: Dp = 10.dp
    /** Badge vertical padding. */
    val BadgePaddingVertical: Dp = 4.dp
    /** Badge icon size. */
    val BadgeIconSize: Dp = 14.dp
    /** Badge icon-label gap. */
    val BadgeGap: Dp = 5.dp

    // Notice, comfortable density
    /** Comfortable notice padding. */
    val NoticePadding: Dp = 16.dp
    /** Comfortable notice icon size. */
    val NoticeIconSize: Dp = 24.dp
    /** Comfortable notice icon-text gap. */
    val NoticeGap: Dp = 12.dp
    // Notice, compact density
    /** Compact notice horizontal padding. */
    val NoticeCompactPaddingHorizontal: Dp = 12.dp
    /** Compact notice vertical padding. */
    val NoticeCompactPaddingVertical: Dp = 8.dp
    /** Compact notice icon size. */
    val NoticeCompactIconSize: Dp = 20.dp
    /** Compact notice icon-text gap. */
    val NoticeCompactGap: Dp = 8.dp

    // Glass button
    /** Glass button horizontal padding. */
    val GlassButtonPaddingHorizontal: Dp = 12.dp
    /** Glass button icon-label gap. */
    val GlassButtonGap: Dp = 8.dp
    /** Hairline border width shared by cards and glass controls. */
    val HairlineWidth: Dp = 1.dp

    // Motion
    /** Dialog / overlay transition, ms. */
    const val AnimationDuration: Int = 220
    /** Fade-out inside spring exits, ms. */
    const val AnimationDurationShort: Int = 180
    /** Screen push transition, ms (paired with [ScreenEnterEasing]). */
    const val ScreenEnterDuration: Int = 320
    /** Easing of the screen push. */
    val ScreenEnterEasing = FastOutSlowInEasing
    /** Start scale of dialog / overlay entrance. */
    const val DialogScale: Float = 0.95f
    /** Scale of a pressed control. */
    const val PressedScale: Float = 0.97f
    /** Stiffness of list-row springs. */
    const val ListRowSpringStiffness: Float = 400f
    /** Damping ratio of the pressed and bottom-bar springs. */
    const val BouncyDamping: Float = Spring.DampingRatioMediumBouncy
    /** Stiffness of the pressed and bottom-bar springs. */
    const val BouncyStiffness: Float = Spring.StiffnessMedium

    // Alpha
    /** Alpha applied to disabled content. */
    const val DisabledAlpha: Float = 0.38f

    // Empty state
    /** Hero icon size of an empty state. */
    val EmptyStateIconSize: Dp = 72.dp
    /** Gap between the empty-state icon and its message. */
    val EmptyStateGap: Dp = 16.dp

    // Info stat box
    /** Vertical padding of a stat box. */
    val InfoStatBoxPaddingVertical: Dp = 8.dp
    /** Horizontal padding of a stat box. */
    val InfoStatBoxPaddingHorizontal: Dp = 4.dp
    /** Gap between the stat icon and its value. */
    val InfoStatBoxGap: Dp = 4.dp

    // Color dot
    /** Default diameter of a color swatch. */
    val ColorDotSize: Dp = 24.dp
    /** Border width of a selected color swatch. */
    val ColorDotSelectedBorderWidth: Dp = 3.dp

    // Action pill
    /** Container alpha of the destructive action pill (softer than errorContainer). */
    const val ActionPillDestructiveAlpha: Float = 0.12f
    /** Gap between icon and label in a labeled action pill. */
    val ActionPillGap: Dp = 8.dp
    /** Horizontal padding of a labeled action pill. */
    val ActionPillPaddingHorizontal: Dp = 12.dp

    // Inline progress / swatch picker
    /** Diameter of an inline progress indicator inside a button. */
    val InlineProgressSize: Dp = 16.dp
    /** Stroke width of an inline progress indicator. */
    val InlineProgressStroke: Dp = 2.dp
    /** Diameter of a theme-seed swatch in the picker. */
    val ColorSwatchSize: Dp = 44.dp

    // Report / attachment / gauge components
    /** Tiny vertical gap between stacked text lines. */
    val SpacingTiny: Dp = 2.dp
    /** Small gap between sibling elements. */
    val SpacingSmall: Dp = 4.dp
    /** Width of the vehicle color edge bar on a reminder card. */
    val AccentBarWidth: Dp = 6.dp
    /** Height of a linear progress bar. */
    val ProgressBarHeight: Dp = 6.dp
    /** Height of the loading placeholder in a report card. */
    val ReportLoadingHeight: Dp = 40.dp
    /** Height of the tank gauge. */
    val GaugeHeight: Dp = 16.dp
    /** Size of the icon box in a status step row. */
    val StepIconBoxSize: Dp = 20.dp
    /** Size of the spinner in a status step row. */
    val StepSpinnerSize: Dp = 18.dp
    /** Edge of a square attachment chip. */
    val AttachmentChipSize: Dp = 80.dp
    /** File-type icon inside an attachment chip. */
    val AttachmentChipIconSize: Dp = 36.dp
    /** Plus icon of the add-attachment chip. */
    val AttachmentAddIconSize: Dp = 32.dp
    /** Height of a single-file attachment slot. */
    val AttachmentSlotHeight: Dp = 96.dp
    /** Thumbnail size inside a single-file attachment slot. */
    val AttachmentSlotThumbSize: Dp = 64.dp
    /** File-type icon size inside a single-file attachment slot. */
    val AttachmentSlotIconSize: Dp = 40.dp
    /** End inset reserving room for the overflow button in a single-file slot. */
    val AttachmentSlotEndInset: Dp = 56.dp

    // Form dialogs
    /** Gap between small grid cells (icon picker). */
    val GridSpacing: Dp = 4.dp
    /** Fixed height of the icon picker grid. */
    val IconPickerHeight: Dp = 240.dp
    /** Cell size of an icon picker entry. */
    val IconPickerCellSize: Dp = 40.dp
    /** Inner padding of an icon picker entry. */
    val IconPickerCellPadding: Dp = 6.dp
    /** Border width of the selected icon picker entry. */
    val IconPickerSelectedBorderWidth: Dp = 2.dp
    /** Outer (selection ring) size of a color picker swatch. */
    val ColorPickerRingSize: Dp = 40.dp
    /** Swatch diameter when not selected. */
    val ColorPickerSwatchSize: Dp = 36.dp
    /** Swatch diameter when selected. */
    val ColorPickerSwatchSelectedSize: Dp = 30.dp
    /** Check icon size inside a selected swatch. */
    val ColorPickerCheckSize: Dp = 16.dp

    // Refuel card accent stripe
    /** Width of the vehicle-color stripe on a refuel card. */
    val AccentStripeWidth: Dp = 6.dp

    // Vehicle card stats / odometer chip / reports
    /** Spacing between stat groups on a vehicle card. */
    val StatGroupSpacing: Dp = 20.dp
    /** Car icon inside the odometer chip. */
    val OdometerIconSize: Dp = 16.dp
    /** Padding around a vehicle-card stat icon. */
    val StatIconPadding: Dp = 6.dp
    /** Vehicle-card stat icon size. */
    val StatIconSize: Dp = 18.dp
    /** Vehicle color dot in report rows. */
    val ReportColorDotSize: Dp = 10.dp
    /** Overflow button on an attachment chip corner (kept at the pre-refactor size). */
    val AttachmentOverflowButtonSize: Dp = 32.dp
    /** Dialog width bounds, matching the Material AlertDialog. */
    val DialogMinWidth: Dp = 280.dp
    val DialogMaxWidth: Dp = 560.dp
}
