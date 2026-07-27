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
import java.io.IOException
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
        // For single-file collections the previous attachment is replaced, but only *after*
        // the new one is safely on disk and in the DB — deleting first loses the old file
        // if the copy below fails.
        val toReplace = if (collection.singleFile) {
            dao.listByCollection(type.name, ownerId, collection.key)
        } else {
            emptyList()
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

        val newFile = File(dir(), localPath)
        val input = app.contentResolver.openInputStream(source)
            ?: throw IOException("Cannot open attachment source: $source")
        input.use { inputStream ->
            newFile.outputStream().use { output -> inputStream.copyTo(output) }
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
        try {
            dao.insert(attachment)
        } catch (e: Exception) {
            newFile.delete() // don't leave an orphan file behind
            throw e
        }

        toReplace.forEach { old ->
            File(dir(), old.localPath).delete()
            dao.delete(old)
        }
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
        val out = app.contentResolver.openOutputStream(dest)
            ?: throw IOException("Cannot open export destination: $dest")
        out.use { src.inputStream().use { input -> input.copyTo(it) } }
    }

    fun resolveFile(att: Attachment): File = File(dir(), att.localPath)

    fun resolveContentUri(att: Attachment): Uri =
        FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            File(dir(), att.localPath)
        )
}
