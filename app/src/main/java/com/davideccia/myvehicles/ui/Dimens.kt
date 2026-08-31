package com.davideccia.myvehicles.ui

import androidx.compose.ui.unit.dp

/**
 * Bottom room a scrollable list leaves so its last item is not sitting under the FAB.
 *
 * A 56dp FAB plus its 16dp margin needs 72dp; the extra 16dp keeps the last card from
 * touching the button. Named once because five screens reserve it and they must agree —
 * this is a shared constant, not the start of a spacing token system (Material 3 has no
 * spacing entry in MaterialTheme, and Dp is already type-safe).
 */
val FabListBottomPadding = 88.dp
