package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import `in`.filemanager.yourview.data.FileItem
import `in`.filemanager.yourview.data.FileRepository
import `in`.filemanager.yourview.storage.SafStorageHelper
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FileRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: FileRepository
    private lateinit var tempRoot: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        repository = FileRepository(context)
        tempRoot = File(context.cacheDir, "repo_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @Test
    fun `restricted Android data and obb paths are detected`() {
        assertTrue(SafStorageHelper.isRestrictedPath("/storage/emulated/0/Android/data"))
        assertTrue(SafStorageHelper.isRestrictedPath("/storage/emulated/0/Android/data/com.whatsapp/files"))
        assertTrue(SafStorageHelper.isRestrictedPath("/storage/emulated/0/Android/obb/com.game"))
        assertFalse(SafStorageHelper.isRestrictedPath("/storage/emulated/0/Download"))
        assertFalse(SafStorageHelper.isRestrictedPath("/storage/emulated/0/Android/media"))
    }

    @Test
    fun `listDirectory shows hidden dot folders when enabled and hides when disabled`() = runTest {
        File(tempRoot, ".nomedia").createNewFile()
        File(tempRoot, ".thumbnails").mkdirs()
        File(tempRoot, "Documents").mkdirs()

        val withHidden = repository.listDirectory(tempRoot.absolutePath, showHiddenFiles = true)
        assertEquals(3, withHidden.size)
        assertTrue(withHidden.any { it.name == ".nomedia" && it.isHidden })
        assertTrue(withHidden.any { it.name == ".thumbnails" && it.isHidden && it.isDirectory })

        val withoutHidden = repository.listDirectory(tempRoot.absolutePath, showHiddenFiles = false)
        assertEquals(1, withoutHidden.size)
        assertEquals("Documents", withoutHidden.first().name)
    }

    @Test
    fun `compressToZip and extractZip round-trip preserves content`() = runTest {
        val sampleFile = File(tempRoot, "notes.txt").apply {
            writeText("FileManager-YV test payload")
        }
        val items = repository.listDirectory(tempRoot.absolutePath, showHiddenFiles = true)
            .filter { it.name == "notes.txt" }
        val zipPath = File(tempRoot, "bundle.zip").absolutePath

        val zipped = repository.compressToZip(items, zipPath)
        assertTrue(zipped)
        assertTrue(File(zipPath).exists())

        val extractDir = File(tempRoot, "extracted")
        val zipItem = FileItem(
            name = "bundle.zip",
            path = zipPath,
            isDirectory = false,
            size = File(zipPath).length(),
            lastModified = System.currentTimeMillis(),
            mimeType = "application/zip",
            extension = "zip"
        )
        val extracted = repository.extractZip(zipItem, extractDir.absolutePath)
        assertTrue(extracted)
        val restored = File(extractDir, "notes.txt")
        assertTrue(restored.exists())
        assertEquals("FileManager-YV test payload", restored.readText())
        assertEquals("FileManager-YV test payload", sampleFile.readText())
    }

    @Test
    fun `moveToSafeFolder and restoreFromSafeFolder round-trip`() = runTest {
        val secretFile = File(tempRoot, "private.dat").apply {
            writeText("top-secret-vault-data")
        }
        val item = FileItem(
            name = secretFile.name,
            path = secretFile.absolutePath,
            isDirectory = false,
            size = secretFile.length(),
            lastModified = secretFile.lastModified(),
            mimeType = "application/octet-stream",
            extension = "dat"
        )

        val moved = repository.moveToSafeFolder(listOf(item))
        assertTrue(moved)
        assertFalse(secretFile.exists())

        val vaultItems = repository.listSafeFolderFiles()
        assertTrue(vaultItems.any { it.name == "private.dat" })

        val vaultEntry = vaultItems.first { it.name == "private.dat" }
        val restored = repository.restoreFromSafeFolder(listOf(vaultEntry))
        assertTrue(restored)
        assertTrue(secretFile.exists())
        assertEquals("top-secret-vault-data", secretFile.readText())
    }

    @Test
    fun `batchRename renames multiple files sequentially while keeping extensions`() = runTest {
        val f1 = File(tempRoot, "alpha.jpg").apply { writeText("img1") }
        val f2 = File(tempRoot, "beta.jpg").apply { writeText("img2") }
        val items = listOf(f1, f2).map {
            FileItem(
                name = it.name,
                path = it.absolutePath,
                isDirectory = false,
                size = it.length(),
                lastModified = it.lastModified(),
                mimeType = "image/jpeg",
                extension = "jpg"
            )
        }

        val ok = repository.batchRename(items, "Trip")
        assertTrue(ok)
        assertTrue(File(tempRoot, "Trip_001.jpg").exists())
        assertTrue(File(tempRoot, "Trip_002.jpg").exists())
        assertFalse(f1.exists())
        assertFalse(f2.exists())
    }

    @Test
    fun `computeFileDetails calculates accurate MD5 and SHA-256 hashes`() = runTest {
        val file = File(tempRoot, "hello.txt").apply { writeText("abc") }
        val item = FileItem(
            name = file.name,
            path = file.absolutePath,
            isDirectory = false,
            size = file.length(),
            lastModified = file.lastModified(),
            mimeType = "text/plain",
            extension = "txt"
        )

        val details = repository.computeFileDetails(item)
        assertEquals("900150983cd24fb0d6963f7d28e17f72", details.md5)
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            details.sha256
        )
        assertTrue(details.canRead)
        assertFalse(details.isSafBacked)
    }

    @Test
    fun `readTextFile and writeTextFile support UTF-8 editing`() = runTest {
        val file = File(tempRoot, "config.json").apply { writeText("{\"v\":1}") }
        val item = FileItem(
            name = file.name,
            path = file.absolutePath,
            isDirectory = false,
            size = file.length(),
            lastModified = file.lastModified(),
            mimeType = "text/plain",
            extension = "json"
        )

        assertEquals("{\"v\":1}", repository.readTextFile(item))
        assertTrue(repository.writeTextFile(item, "{\"v\":2}"))
        assertEquals("{\"v\":2}", repository.readTextFile(item))
    }

    @Test
    fun `analyzeStorage detects buckets, large files, and true SHA-256 duplicates`() = runTest {
        val scanDir = File(tempRoot, "scan").apply { mkdirs() }
        File(scanDir, "copy1.txt").writeText("identical-content-payload")
        File(scanDir, "copy2.txt").writeText("identical-content-payload")
        File(scanDir, "unique.png").writeBytes(ByteArray(256) { 7 })
        File(scanDir, "big_clip.mp4").writeBytes(ByteArray(1024) { 3 })

        val result = repository.analyzeStorage(
            rootPath = scanDir.absolutePath,
            largeFileThresholdBytes = 512L
        )

        assertEquals(4, result.totalFileCount)
        assertEquals(1, result.largeFiles.size)
        assertEquals("big_clip.mp4", result.largeFiles.first().name)
        assertEquals(1, result.duplicateGroups.size)
        assertEquals(2, result.duplicateGroups.first().files.size)
        assertEquals(
            "identical-content-payload".toByteArray().size.toLong(),
            result.reclaimableDuplicateBytes
        )
    }

    @Test
    fun `moveToTrash, restoreFromTrash, and emptyTrash behave reliably`() = runTest {
        val disposable = File(tempRoot, "temp_doc.txt").apply {
            writeText("trashable-payload")
        }
        val item = FileItem(
            name = disposable.name,
            path = disposable.absolutePath,
            isDirectory = false,
            size = disposable.length(),
            lastModified = disposable.lastModified(),
            mimeType = "text/plain",
            extension = "txt"
        )

        assertTrue(repository.moveToTrash(listOf(item)))
        assertFalse(disposable.exists())
        val trashed = repository.listTrashFiles()
        assertTrue(trashed.any { it.name == "temp_doc.txt" })
        assertTrue(repository.getTrashTotalBytes() >= "trashable-payload".length)

        val trashEntry = trashed.first { it.name == "temp_doc.txt" }
        assertTrue(repository.restoreFromTrash(listOf(trashEntry)))
        assertTrue(disposable.exists())
        assertEquals("trashable-payload", disposable.readText())

        assertTrue(repository.moveToTrash(listOf(item)))
        assertTrue(repository.emptyTrash())
        assertTrue(repository.listTrashFiles().isEmpty())
        assertEquals(0L, repository.getTrashTotalBytes())
    }

    @Test
    fun `toggleStarred persists and lists starred files`() = runTest {
        val fav = File(tempRoot, "favorite.md").apply { writeText("# Starred") }
        val updated = repository.toggleStarred(fav.absolutePath)
        assertTrue(fav.absolutePath in updated)

        val starredList = repository.listStarredFiles()
        assertEquals(1, starredList.size)
        assertEquals("favorite.md", starredList.first().name)

        val removed = repository.toggleStarred(fav.absolutePath)
        assertFalse(fav.absolutePath in removed)
        assertTrue(repository.listStarredFiles().isEmpty())
    }

    @Test
    fun `theme, view mode, hidden files, and trash settings persist in SharedPreferences`() {
        repository.setThemeMode(true)
        assertEquals(true, repository.getThemeMode())
        repository.setThemeMode(false)
        assertEquals(false, repository.getThemeMode())
        repository.setThemeMode(null)
        assertEquals(null, repository.getThemeMode())

        repository.setShowHiddenFiles(false)
        assertFalse(repository.getShowHiddenFiles())

        repository.setMoveDeletedToTrash(false)
        assertFalse(repository.getMoveDeletedToTrash())

        val f1 = File(tempRoot, "one.txt").apply { writeText("1") }
        val f2 = File(tempRoot, "two.txt").apply { writeText("2") }
        val starred = repository.setStarred(listOf(f1.absolutePath, f2.absolutePath), true)
        assertTrue(f1.absolutePath in starred && f2.absolutePath in starred)
        val cleared = repository.setStarred(listOf(f1.absolutePath, f2.absolutePath), false)
        assertFalse(f1.absolutePath in cleared || f2.absolutePath in cleared)
    }
}
