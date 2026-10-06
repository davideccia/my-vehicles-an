package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.Attachment
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.theme.Defaults
import java.io.File

@Composable
fun AttachmentChip(
    att: Attachment,
    file: File,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.width(Defaults.AttachmentChipSize),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(Defaults.AttachmentChipSize)) {
            SurfaceCard(
                modifier = Modifier.fillMaxSize(),
                onClick = onOpen
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (att.mimeType.startsWith("image/")) {
                        AsyncImage(
                            model = file,
                            contentDescription = att.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (att.mimeType == "application/pdf")
                                Icons.Default.PictureAsPdf
                            else
                                Icons.AutoMirrored.Filled.InsertDriveFile,
                            contentDescription = att.fileName,
                            modifier = Modifier.size(Defaults.AttachmentChipIconSize),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            // Single overflow button — 48dp touch target overlaid on the chip corner
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(Defaults.MinTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_attachment_more),
                        modifier = Modifier.size(Defaults.IconSizeSmall)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.attachment_action_open)) },
                        onClick = { menuExpanded = false; onOpen() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.attachment_action_save)) },
                        onClick = { menuExpanded = false; onSave() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.attachment_action_remove)) },
                        onClick = { menuExpanded = false; showDeleteConfirm = true }
                    )
                }
            }
        }
        Spacer(Modifier.height(Defaults.SpacingSmall))
        Text(
            text = att.fileName,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (showDeleteConfirm) {
        DeleteConfirmationDialog(
            onConfirm = { showDeleteConfirm = false; onRemove() },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
fun AddAttachmentChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.width(Defaults.AttachmentChipSize),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SurfaceCard(
            modifier = Modifier.size(Defaults.AttachmentChipSize),
            onClick = onClick
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.cd_add_attachment),
                    modifier = Modifier.size(Defaults.AttachmentAddIconSize),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SingleFileAttachmentSlot(
    att: Attachment?,
    file: File?,
    onAdd: () -> Unit,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (att == null || file == null) {
        SurfaceCard(
            modifier = modifier
                .fillMaxWidth()
                .height(Defaults.AttachmentSlotHeight),
            onClick = onAdd
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Defaults.ContentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(Defaults.ContentPaddingSmall))
                Text(
                    text = stringResource(R.string.cd_add_attachment),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    } else {
        SurfaceCard(
            modifier = modifier
                .fillMaxWidth()
                .height(Defaults.AttachmentSlotHeight),
            onClick = onOpen
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = Defaults.ContentPadding,
                            top = Defaults.ContentPadding,
                            bottom = Defaults.ContentPadding,
                            end = Defaults.AttachmentSlotEndInset
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (att.mimeType.startsWith("image/")) {
                        AsyncImage(
                            model = file,
                            contentDescription = att.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(Defaults.AttachmentSlotThumbSize)
                        )
                    } else {
                        Icon(
                            imageVector = if (att.mimeType == "application/pdf")
                                Icons.Default.PictureAsPdf
                            else
                                Icons.AutoMirrored.Filled.InsertDriveFile,
                            contentDescription = null,
                            modifier = Modifier.size(Defaults.AttachmentSlotIconSize),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(Defaults.ItemSpacing))
                    Text(
                        text = att.fileName,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Single overflow button at TopEnd — 48dp standard touch target
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.cd_attachment_more)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.attachment_action_open)) },
                            onClick = { menuExpanded = false; onOpen() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.attachment_action_save)) },
                            onClick = { menuExpanded = false; onSave() }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.attachment_action_remove)) },
                            onClick = { menuExpanded = false; showDeleteConfirm = true }
                        )
                    }
                }
            }
        }
    }
    if (showDeleteConfirm) {
        DeleteConfirmationDialog(
            onConfirm = { showDeleteConfirm = false; onRemove() },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
