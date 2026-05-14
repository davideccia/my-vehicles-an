package com.davideccia.myvehicles.data.repository

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.davideccia.myvehicles.data.Attachment
import com.davideccia.myvehicles.data.AttachmentCollection
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.local.dao.AttachmentDao
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

class AttachmentRepository(
    private val app: Application,
    private val dao: AttachmentDao
) {
    private fun dir(): File = File(app.filesDir, "attachments").apply { mkdirs() }

    fun observe(type: String, id: String): Flow<List<Attachment>> = dao.observeByOwner(type, id)

    suspend fun add(
        type: AttachmentOwnerType,
        ownerId: String,
        collection: AttachmentCollection,
        source: Uri
    ): Attachment {
        if (collection.singleFile) {
            dao.listByCollection(type.name, ownerId, collection.key).forEach { att ->
                File(dir(), att.localPath).delete()
                dao.delete(att)
            }
        }

        val mime = app.contentResolver.getType(source) ?: "application/octet-stream"
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"

        var displayName = ""
        var sizeBytes = 0L
        app.contentResolver.query(
            source,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                displayName = cursor.getString(0) ?: ""
                sizeBytes = cursor.getLong(1)
            }
        }

        val id = UUID.randomUUID().toString()
        val localPath = "$id.$ext"

        app.contentResolver.openInputStream(source)!!.use { input ->
            File(dir(), localPath).outputStream().use { output -> input.copyTo(output) }
        }

        val attachment = Attachment(
            id = id,
            ownerType = type.name,
            ownerId = ownerId,
            collection = collection.key,
            fileName = displayName.ifBlank { localPath },
            mimeType = mime,
            sizeBytes = sizeBytes,
            localPath = localPath,
            createdAt = System.currentTimeMillis()
        )
        dao.insert(attachment)
        return attachment
    }

    suspend fun remove(att: Attachment) {
        File(dir(), att.localPath).delete()
        dao.delete(att)
    }

    suspend fun removeAllForOwner(type: String, id: String) {
        dao.listByOwner(type, id).forEach { att -> File(dir(), att.localPath).delete() }
        dao.deleteByOwner(type, id)
    }

    suspend fun removeAllOfType(type: String) {
        dao.listByType(type).forEach { att -> File(dir(), att.localPath).delete() }
        dao.deleteByType(type)
    }

    fun exportTo(att: Attachment, dest: Uri) {
        val src = File(dir(), att.localPath)
        app.contentResolver.openOutputStream(dest)?.use { out ->
            src.inputStream().use { it.copyTo(out) }
        }
    }

    fun resolveFile(att: Attachment): File = File(dir(), att.localPath)

    fun resolveContentUri(att: Attachment): Uri =
        FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            File(dir(), att.localPath)
        )
}
