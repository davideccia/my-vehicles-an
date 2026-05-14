package com.davideccia.myvehicles.data.repository

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.AttachmentCollection
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.local.dao.AttachmentDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AttachmentRepositoryTest {

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var dao: AttachmentDao
    private lateinit var repo: AttachmentRepository
    private val attachmentsDir get() = File(app.filesDir, "attachments")

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.attachmentDao()
        repo = AttachmentRepository(app, dao)
        attachmentsDir.deleteRecursively()
    }

    @After
    fun teardown() {
        db.close()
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
    fun add_copiesFileAndInsertsRow() = runTest {
        val content = "hello attachment".toByteArray()
        val src = writeTempSource("file.txt", content)

        val att = repo.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)

        val rows = dao.observeByOwner("VEHICLE", "v1").first()
        assertEquals(1, rows.size)
        assertEquals(att.id, rows[0].id)
        assertTrue(File(attachmentsDir, att.localPath).readBytes().contentEquals(content))
        assertTrue(att.sizeBytes > 0)
        assertTrue(att.fileName.isNotBlank())
    }

    @Test
    fun add_withSingleFileCollection_replacesPrevious() = runTest {
        val coll = collection(singleFile = true)
        val src1 = writeTempSource("a.txt", "first".toByteArray())
        val att1 = repo.add(AttachmentOwnerType.VEHICLE, "v1", coll, src1)
        val path1 = File(attachmentsDir, att1.localPath)

        val src2 = writeTempSource("b.txt", "second".toByteArray())
        repo.add(AttachmentOwnerType.VEHICLE, "v1", coll, src2)

        val rows = dao.listByCollection("VEHICLE", "v1", coll.key)
        assertEquals(1, rows.size)
        assertFalse(path1.exists())
    }

    @Test
    fun add_withMultiFileCollection_keepsAll() = runTest {
        val coll = collection(singleFile = false)
        val src1 = writeTempSource("a.txt", "first".toByteArray())
        val src2 = writeTempSource("b.txt", "second".toByteArray())
        repo.add(AttachmentOwnerType.VEHICLE, "v1", coll, src1)
        repo.add(AttachmentOwnerType.VEHICLE, "v1", coll, src2)

        val rows = dao.listByCollection("VEHICLE", "v1", coll.key)
        assertEquals(2, rows.size)
        rows.forEach { assertTrue(File(attachmentsDir, it.localPath).exists()) }
    }

    @Test
    fun remove_deletesFileAndRow() = runTest {
        val src = writeTempSource("file.txt", "data".toByteArray())
        val att = repo.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)
        val file = File(attachmentsDir, att.localPath)
        assertTrue(file.exists())

        repo.remove(att)

        assertTrue(dao.observeByOwner("VEHICLE", "v1").first().isEmpty())
        assertFalse(file.exists())
    }

    @Test
    fun removeAllForOwner_deletesOnlyTargetOwner() = runTest {
        val coll = collection()
        val src1 = writeTempSource("a.txt", "a".toByteArray())
        val src2 = writeTempSource("b.txt", "b".toByteArray())
        val src3 = writeTempSource("c.txt", "c".toByteArray())
        val att1 = repo.add(AttachmentOwnerType.VEHICLE, "v1", coll, src1)
        val att2 = repo.add(AttachmentOwnerType.VEHICLE, "v1", coll, src2)
        repo.add(AttachmentOwnerType.VEHICLE, "v2", coll, src3)

        repo.removeAllForOwner("VEHICLE", "v1")

        assertTrue(dao.observeByOwner("VEHICLE", "v1").first().isEmpty())
        assertFalse(File(attachmentsDir, att1.localPath).exists())
        assertFalse(File(attachmentsDir, att2.localPath).exists())
        assertEquals(1, dao.observeByOwner("VEHICLE", "v2").first().size)
    }

    @Test
    fun removeAllOfType_deletesAcrossOwners() = runTest {
        val coll = collection()
        val srcA = writeTempSource("a.txt", "a".toByteArray())
        val srcB = writeTempSource("b.txt", "b".toByteArray())
        val srcC = writeTempSource("c.txt", "c".toByteArray())
        val attA = repo.add(AttachmentOwnerType.VEHICLE, "v1", coll, srcA)
        val attB = repo.add(AttachmentOwnerType.VEHICLE, "v2", coll, srcB)
        val attC = repo.add(AttachmentOwnerType.VEHICLE_SERVICE, "s1", coll, srcC)

        repo.removeAllOfType("VEHICLE")

        assertTrue(dao.listByType("VEHICLE").isEmpty())
        assertFalse(File(attachmentsDir, attA.localPath).exists())
        assertFalse(File(attachmentsDir, attB.localPath).exists())
        assertEquals(1, dao.listByType("VEHICLE_SERVICE").size)
        assertTrue(File(attachmentsDir, attC.localPath).exists())
    }

    @Test
    fun exportTo_copiesContentToDestination() = runTest {
        val content = "export me".toByteArray()
        val src = writeTempSource("src.txt", content)
        val att = repo.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)

        val destFile = File(app.cacheDir, "export_dest.txt")
        repo.exportTo(att, Uri.fromFile(destFile))

        assertTrue(destFile.readBytes().contentEquals(content))
        destFile.delete()
    }

    @Test
    fun resolveContentUri_returnsFileProviderUri() = runTest {
        val src = writeTempSource("file.txt", "x".toByteArray())
        val att = repo.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)

        val uri = repo.resolveContentUri(att)

        assertEquals("content", uri.scheme)
        assertEquals("${app.packageName}.fileprovider", uri.authority)
    }

    @Test
    fun resolveFile_returnsExistingFile() = runTest {
        val src = writeTempSource("file.txt", "x".toByteArray())
        val att = repo.add(AttachmentOwnerType.VEHICLE, "v1", collection(), src)

        val file = repo.resolveFile(att)

        assertTrue(file.exists())
    }
}
