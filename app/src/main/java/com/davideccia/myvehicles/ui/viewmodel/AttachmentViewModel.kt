package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.data.Attachment
import com.davideccia.myvehicles.data.AttachmentCollection
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.AttachmentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

class AttachmentViewModel(app: Application) : AndroidViewModel(app) {
    private var repository = AttachmentRepository(app, AppDatabase.getInstance(app).attachmentDao())

    @VisibleForTesting
    internal constructor(app: Application, repo: AttachmentRepository) : this(app) {
        repository = repo
    }

    private val _error = MutableSharedFlow<Throwable>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val error: SharedFlow<Throwable> = _error

    fun observe(type: String, id: String): Flow<List<Attachment>> = repository.observe(type, id)

    fun add(
        type: AttachmentOwnerType,
        ownerId: String,
        collection: AttachmentCollection,
        uri: Uri
    ) = viewModelScope.launch(Dispatchers.IO) {
        runCatching { repository.add(type, ownerId, collection, uri) }
            .onFailure { _error.emit(it) }
    }

    fun remove(att: Attachment) = viewModelScope.launch(Dispatchers.IO) {
        runCatching { repository.remove(att) }
            .onFailure { _error.emit(it) }
    }

    fun removeAllForOwner(type: String, ownerId: String) = viewModelScope.launch(Dispatchers.IO) {
        runCatching { repository.removeAllForOwner(type, ownerId) }
            .onFailure { _error.emit(it) }
    }

    fun exportTo(att: Attachment, dest: Uri) = viewModelScope.launch(Dispatchers.IO) {
        runCatching { repository.exportTo(att, dest) }
            .onFailure { _error.emit(it) }
    }

    fun resolveContentUri(att: Attachment) = repository.resolveContentUri(att)

    fun resolveFile(att: Attachment) = repository.resolveFile(att)
}
