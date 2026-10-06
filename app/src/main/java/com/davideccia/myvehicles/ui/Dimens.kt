package com.davideccia.myvehicles.ui

import com.davideccia.myvehicles.ui.theme.Defaults

/**
 * Bottom room a scrollable list leaves so its last item is not sitting under the FAB.
 * Moved to [Defaults.FabListBottomPadding]; this alias keeps existing call sites compiling.
 */
@Deprecated("Use Defaults.FabListBottomPadding", ReplaceWith("Defaults.FabListBottomPadding"))
val FabListBottomPadding = Defaults.FabListBottomPadding
