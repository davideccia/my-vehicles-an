package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.davideccia.myvehicles.ui.theme.Defaults

/**
 * Role: the single modal bottom sheet of the app.
 *
 * Inset [Defaults.SheetSideInset] from the screen sides (floating look) with a pill drag
 * handle. [onDismissRequest] fires on scrim tap, back press and swipe-down.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier.padding(horizontal = Defaults.SheetSideInset),
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = { SheetDragHandle() },
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) { content() }
    }
}

@Composable
private fun SheetDragHandle() {
    Box(
        modifier = Modifier
            .padding(vertical = Defaults.DragHandleVerticalPadding)
            .width(Defaults.DragHandleWidth)
            .height(Defaults.DragHandleHeight)
            .clip(Defaults.PillShape)
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = Defaults.DisabledAlpha)),
    )
}
