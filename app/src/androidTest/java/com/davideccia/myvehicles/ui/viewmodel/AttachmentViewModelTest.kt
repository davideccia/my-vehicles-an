package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.Attachment
import com.davideccia.myvehicles.data.AttachmentCollection
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.local.dao.AttachmentDao
import com.davideccia.myvehicles.data.repository.AttachmentRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AttachmentViewModelTest {

    private lateinit var app: Application
    private val fakeAttachmentDao = FakeAttachmentDao()
    private lateinit var repo: AttachmentRepository
    private lateinit var viewModel: AttachmentViewModel
    private val attachmentsDir get() = File(app.filesDir, "attachments")

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext()
        repo = AttachmentRepository(app, fakeAttachmentDao)
        viewModel = AttachmentViewModel(app, repo)
        attachmentsDir.deleteRecursively()
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        attachmentsDir.deleteRecursively()
        File(app.cacheDir, "test_sources").deleteRecursively()
    }

    private fun writeTempSource(name: String, bytes: ByteArray): Uri {
        val dir = File(app.cacheDir, "test_sources").also { it.mkdirs() }
        val file = File(dir, name).also { it.writeBytes(bytes) }
        return FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
    }

    private fun collection(key: String = "docs", singleFile: Boolean = false) =
        AttachmentCollection(label = 0, key = key, singleFile = singleFile)

    @Test
    fun observe_delegatesToRepository() = runBlocking {
        val att = attachment()
        fakeAttachmentDao.insert(att)

        val result = viewModel.observe("VEHICLE", "v1").first()

        assertEquals(1, result.size)
        assertEquals(att.id, result[0].id)
    }

    @Test
    fun add_insertsAttachmentSuccessfully() = runBlocking {
        val src = writeTempSource("file.txt", "hello".toByteArray())
        viewModel.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)

        val items = withTimeout(5_000) {
            viewModel.observe("VEHICLE", "v1").first { it.isNotEmpty() }
        }

        assertEquals(1, items.size)
        assertTrue(File(attachmentsDir, items[0].localPath).exists())
    }

    @Test
    fun add_emitsErrorOnFailure() = runBlocking {
        val errorDeferred = async { viewModel.error.first() }

        viewModel.add(AttachmentOwnerType.VEHICLE, "v1", collection(), Uri.parse("content://invalid/0"))

        val error = withTimeout(5_000) { errorDeferred.await() }
        assertNotNull(error)
    }

    @Test
    fun remove_deletesAttachment() = runBlocking {
        val src = writeTempSource("file.txt", "data".toByteArray())
        viewModel.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)
        val att = withTimeout(5_000) {
            viewModel.observe("VEHICLE", "v1").first { it.isNotEmpty() }
        }.first()

        viewModel.remove(att)
        withTimeout(5_000) {
            viewModel.observe("VEHICLE", "v1").first { it.isEmpty() }
        }

        assertFalse(File(attachmentsDir, att.localPath).exists())
    }

    @Test
    fun removeAllForOwner_clearsOwner() = runBlocking {
        val src1 = writeTempSource("a.txt", "a".toByteArray())
        viewModel.add(AttachmentOwnerType.VEHICLE, "v1", collection("a"), src1)
        withTimeout(5_000) { viewModel.observe("VEHICLE", "v1").first { it.size >= 1 } }

        val src2 = writeTempSource("b.txt", "b".toByteArray())
        viewModel.add(AttachmentOwnerType.VEHICLE, "v1", collection("b"), src2)
        withTimeout(5_000) { viewModel.observe("VEHICLE", "v1").first { it.size >= 2 } }

        viewModel.removeAllForOwner("VEHICLE", "v1")
        withTimeout(5_000) { viewModel.observe("VEHICLE", "v1").first { it.isEmpty() } }

        assertTrue(fakeAttachmentDao.items.isEmpty())
    }

    @Test
    fun resolveContentUri_returnsFileProviderUri() = runBlocking {
        val src = writeTempSource("file.txt", "x".toByteArray())
        viewModel.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)
        val att = withTimeout(5_000) {
            viewModel.observe("VEHICLE", "v1").first { it.isNotEmpty() }
        }.first()

        val uri = viewModel.resolveContentUri(att)

        assertEquals("content", uri.scheme)
        assertEquals("${app.packageName}.fileprovider", uri.authority)
    }
}

private fun attachment(
    id: String = "att1",
    ownerType: String = "VEHICLE",
    ownerId: String = "v1",
    collection: String = "docs"
) = Attachment(
    id = id,
    ownerType = ownerType,
    ownerId = ownerId,
    collection = collection,
    fileName = "file.txt",
    mimeType = "text/plain",
    sizeBytes = 5L,
    localPath = "$id.txt",
    createdAt = 0L
)

private class FakeAttachmentDao : AttachmentDao {
    private val _items = MutableStateFlow<List<Attachment>>(emptyList())
    val items: List<Attachment> get() = _items.value

    override fun observeByOwner(type: String, id: String): Flow<List<Attachment>> =
        _items.map { list -> list.filter { it.ownerType == type && it.ownerId == id } }

    override suspend fun listByCollection(type: String, id: String, collection: String): List<Attachment> =
        _items.value.filter { it.ownerType == type && it.ownerId == id && it.collection == collection }

    override suspend fun listByOwner(type: String, id: String): List<Attachment> =
        _items.value.filter { it.ownerType == type && it.ownerId == id }

    override suspend fun listByType(type: String): List<Attachment> =
        _items.value.filter { it.ownerType == type }

    override suspend fun insert(item: Attachment) {
        _items.update { it + item }
    }

    override suspend fun delete(item: Attachment) {
        _items.update { list -> list.filter { it.id != item.id } }
    }

    override suspend fun deleteByOwner(type: String, id: String) {
        _items.update { list -> list.filter { !(it.ownerType == type && it.ownerId == id) } }
    }

    override suspend fun deleteByType(type: String) {
        _items.update { list -> list.filter { it.ownerType != type } }
    }
}
