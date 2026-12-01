package com.davideccia.myvehicles.ui.screen

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.Attachment
import com.davideccia.myvehicles.data.AttachmentCollection
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.ui.component.AddAttachmentChip
import com.davideccia.myvehicles.ui.component.AttachmentChip
import com.davideccia.myvehicles.ui.component.SectionTitle
import com.davideccia.myvehicles.ui.component.SingleFileAttachmentSlot
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.viewmodel.AttachmentViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentsScreen(
    ownerType: AttachmentOwnerType,
    ownerId: String,
    title: String,
    onBack: () -> Unit,
    attachmentViewModel: AttachmentViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // observe() builds a new Room flow per call: remember it, or every recomposition re-subscribes and re-queries.
    val attachmentsFlow = remember(attachmentViewModel, ownerType, ownerId) {
        attachmentViewModel.observe(ownerType.name, ownerId)
    }
    val attachments by attachmentsFlow.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    val errorOpenLabel = stringResource(R.string.attachments_error_open)
    var openError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openError) {
        openError?.let {
            snackbarHostState.showSnackbar(it)
            openError = null
        }
    }

    val launchers = ownerType.collections.map { collection ->
        collection.key to rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { attachmentViewModel.add(ownerType, ownerId, collection, it) }
        }
    }.toMap()

    var pendingSave by remember { mutableStateOf<Attachment?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val att = pendingSave
        if (uri != null && att != null) {
            attachmentViewModel.exportTo(att, uri)
        }
        pendingSave = null
    }

    val errorUnknown = stringResource(R.string.error_unknown)
    LaunchedEffect(Unit) {
        attachmentViewModel.error.collect {
            snackbarHostState.showSnackbar(it.localizedMessage ?: it.message ?: errorUnknown)
        }
    }

    fun openAttachment(att: Attachment) {
        val uri = attachmentViewModel.resolveContentUri(att)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, att.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, null))
        } catch (_: ActivityNotFoundException) {
            openError = errorOpenLabel
        }
    }

    fun saveAttachment(att: Attachment) {
        pendingSave = att
        saveLauncher.launch(att.fileName)
    }

    // Pinned keeps the bar in place and only applies the M3 scrolled tonal tint; enterAlways
    // would hide the bar on scroll, which is a behaviour change nobody asked for.
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding),
            contentPadding = PaddingValues(
                start = Defaults.ContentPadding,
                end = Defaults.ContentPadding,
                top = innerPadding.calculateTopPadding() + Defaults.ContentPadding,
                bottom = innerPadding.calculateBottomPadding() + Defaults.ContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingMedium)
        ) {
            items(ownerType.collections) { collection ->
                val collectionAttachments = attachments.filter { it.collection == collection.key }
                val launcher = launchers[collection.key]

                AttachmentCollectionSection(
                    collection = collection,
                    attachments = collectionAttachments,
                    onAdd = { launcher?.launch(arrayOf("*/*")) },
                    onOpen = ::openAttachment,
                    onSave = ::saveAttachment,
                    onRemove = { attachmentViewModel.remove(it) },
                    resolveFile = { attachmentViewModel.resolveFile(it) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttachmentCollectionSection(
    collection: AttachmentCollection,
    attachments: List<Attachment>,
    onAdd: () -> Unit,
    onOpen: (Attachment) -> Unit,
    onSave: (Attachment) -> Unit,
    onRemove: (Attachment) -> Unit,
    resolveFile: (Attachment) -> java.io.File
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
    ) {
        SectionTitle(text = stringResource(collection.label))

        if (collection.singleFile) {
            val att = attachments.firstOrNull()
            val file = remember(att?.id, att?.localPath) { att?.let { resolveFile(it) } }
            SingleFileAttachmentSlot(
                att = att,
                file = file,
                onAdd = onAdd,
                onOpen = { att?.let { onOpen(it) } },
                onSave = { att?.let { onSave(it) } },
                onRemove = { att?.let { onRemove(it) } }
            )
        } else {
            if (attachments.isEmpty()) {
                Text(
                    text = stringResource(R.string.attachments_collection_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall),
                verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
            ) {
                attachments.forEach { att ->
                    key(att.id) {
                        val file = remember(att.localPath) { resolveFile(att) }
                        AttachmentChip(
                            att = att,
                            file = file,
                            onOpen = { onOpen(att) },
                            onSave = { onSave(att) },
                            onRemove = { onRemove(att) }
                        )
                    }
                }
                AddAttachmentChip(onClick = onAdd)
            }
        }
    }
}
