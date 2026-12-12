package `in`.filemanager.yourview.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import `in`.filemanager.yourview.storage.SafStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext

class FileRepository(private val context: Context) {

    private val vaultDir: File
        get() = File(context.filesDir, SAFE_VAULT_DIR).apply { mkdirs() }

    private val vaultMetaFile: File
        get() = File(context.filesDir, SAFE_VAULT_META)

    private val trashDir: File
        get() = File(context.filesDir, TRASH_DIR).apply { mkdirs() }

    private val trashMetaFile: File
        get() = File(context.filesDir, TRASH_META)

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val previewCacheDir: File
        get() = File(context.externalCacheDir ?: context.cacheDir, "saf_preview").apply { mkdirs() }

    private fun shouldUseSaf(path: String): Boolean {
        return SafStorageHelper.requiresSafOnCurrentSdk(path)
    }

    fun getInternalStoragePath(): String =
        Environment.getExternalStorageDirectory().absolutePath

    suspend fun listDirectory(
        path: String,
        showHiddenFiles: Boolean = true
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val result = if (shouldUseSaf(path)) {
            SafStorageHelper.listFiles(context, path)
        } else {
            val dir = File(path)
            val files = dir.listFiles()?.toList().orEmpty().toMutableList()

            // Ensure Android/data and Android/obb entries appear inside .../Android on OEMs that hide them
            val internalAndroid = File(getInternalStoragePath(), "Android").absolutePath
            if (dir.absolutePath == internalAndroid) {
                val existingNames = files.map { it.name.lowercase(Locale.ROOT) }.toSet()
                if ("data" !in existingNames) {
                    val dataDir = File(dir, "data")
                    if (dataDir.exists() || Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        files.add(dataDir)
                    }
                }
                if ("obb" !in existingNames) {
                    val obbDir = File(dir, "obb")
                    if (obbDir.exists() || Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        files.add(obbDir)
                    }
                }
            }

            files.map { file -> file.toFileItem() }
        }

        if (showHiddenFiles) {
            result
        } else {
            result.filter { !it.isHidden }
        }
    }

    suspend fun createFolder(parentPath: String, folderName: String): Boolean =
        withContext(Dispatchers.IO) {
            val cleanName = folderName.trim()
            if (cleanName.isEmpty() || cleanName.contains('/')) return@withContext false
            if (shouldUseSaf(parentPath)) {
                SafStorageHelper.createDirectory(context, parentPath, cleanName)
            } else {
                val dir = File(parentPath, cleanName)
                if (dir.exists()) dir.isDirectory else dir.mkdirs()
            }
        }

    suspend fun renameFile(item: FileItem, newName: String): Boolean =
        withContext(Dispatchers.IO) {
            val cleanName = newName.trim()
            if (cleanName.isEmpty() || cleanName.contains('/')) return@withContext false
            if (shouldUseSaf(item.path)) {
                SafStorageHelper.renameFile(context, item.path, cleanName)
            } else {
                val parent = File(item.path).parentFile ?: return@withContext false
                File(item.path).renameTo(File(parent, cleanName))
            }
        }

    suspend fun deleteFiles(items: List<FileItem>): Boolean =
        withContext(Dispatchers.IO) {
            var allSucceeded = true
            for (item in items) {
                val ok = if (shouldUseSaf(item.path)) {
                    SafStorageHelper.deleteFile(context, item.path)
                } else {
                    val file = File(item.path)
                    if (file.isDirectory) file.deleteRecursively() else file.delete()
                }
                if (!ok) allSucceeded = false
            }
            allSucceeded
        }

    suspend fun copyFiles(items: List<FileItem>, destinationDir: String): Boolean =
        withContext(Dispatchers.IO) {
            var allSucceeded = true
            val destSaf = shouldUseSaf(destinationDir)
            for (item in items) {
                val srcSaf = shouldUseSaf(item.path)
                val targetName = resolveUniqueName(destinationDir, item.name, item.isDirectory, destSaf)
                val ok = when {
                    srcSaf && destSaf -> SafStorageHelper.copySafToSaf(context, item.path, destinationDir, targetName)
                    srcSaf && !destSaf -> SafStorageHelper.copySafToLocal(context, item.path, File(destinationDir, targetName))
                    !srcSaf && destSaf -> SafStorageHelper.copyLocalToSaf(context, File(item.path), destinationDir, targetName)
                    else -> copyLocal(File(item.path), File(destinationDir, targetName))
                }
                if (!ok) allSucceeded = false
            }
            allSucceeded
        }

    suspend fun moveFiles(items: List<FileItem>, destinationDir: String): Boolean =
        withContext(Dispatchers.IO) {
            var allSucceeded = true
            val destSaf = shouldUseSaf(destinationDir)
            for (item in items) {
                val srcSaf = shouldUseSaf(item.path)
                val targetName = resolveUniqueName(destinationDir, item.name, item.isDirectory, destSaf)
                val ok = if (!srcSaf && !destSaf) {
                    val src = File(item.path)
                    val targetFile = File(destinationDir, targetName)
                    if (src.renameTo(targetFile)) {
                        true
                    } else {
                        val copied = copyLocal(src, targetFile)
                        if (copied) {
                            if (src.isDirectory) src.deleteRecursively() else src.delete()
                        } else {
                            false
                        }
                    }
                } else {
                    val copied = when {
                        srcSaf && destSaf -> SafStorageHelper.copySafToSaf(context, item.path, destinationDir, targetName)
                        srcSaf && !destSaf -> SafStorageHelper.copySafToLocal(context, item.path, File(destinationDir, targetName))
                        else -> SafStorageHelper.copyLocalToSaf(context, File(item.path), destinationDir, targetName)
                    }
                    if (copied) {
                        if (srcSaf) {
                            SafStorageHelper.deleteFile(context, item.path)
                        } else {
                            val src = File(item.path)
                            if (src.isDirectory) src.deleteRecursively() else src.delete()
                        }
                    } else {
                        false
                    }
                }
                if (!ok) allSucceeded = false
            }
            allSucceeded
        }

    suspend fun getStorageVolumes(): List<StorageVolumeInfo> = withContext(Dispatchers.IO) {
        val volumes = mutableListOf<StorageVolumeInfo>()
        val internalRoot = Environment.getExternalStorageDirectory()
        buildVolumeInfo(
            id = "internal",
            label = "Internal Storage",
            root = internalRoot,
            isRemovable = false
        )?.let { volumes.add(it) }

        val externalAppDirs = context.getExternalFilesDirs(null)
        val seenPaths = mutableSetOf(internalRoot.absolutePath)
        var sdIndex = 1
        for (appDir in externalAppDirs) {
            if (appDir == null) continue
            val rootPath = extractStorageRoot(appDir.absolutePath) ?: continue
            if (rootPath in seenPaths) continue
            seenPaths.add(rootPath)
            val sdRoot = File(rootPath)
            if (!sdRoot.exists()) continue
            val isRemovable = try {
                Environment.isExternalStorageRemovable(sdRoot)
            } catch (_: Throwable) {
                true
            }
            val label = if (sdIndex == 1) "SD Card" else "External Storage $sdIndex"
            buildVolumeInfo(
                id = "sd_$sdIndex",
                label = label,
                root = sdRoot,
                isRemovable = isRemovable
            )?.let {
                volumes.add(it)
                sdIndex++
            }
        }
        volumes
    }

    suspend fun getCategoryCounts(): Map<FileCategory, Int> = withContext(Dispatchers.IO) {
        getCategorySummaries().mapValues { it.value.count }
    }

    suspend fun getCategorySummaries(): Map<FileCategory, CategorySummary> = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        mapOf(
            FileCategory.IMAGES to queryMediaSummary(cr, MediaStore.Images.Media.EXTERNAL_CONTENT_URI),
            FileCategory.VIDEOS to queryMediaSummary(cr, MediaStore.Video.Media.EXTERNAL_CONTENT_URI),
            FileCategory.AUDIO to queryMediaSummary(cr, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI),
            FileCategory.DOCUMENTS to queryFilesSummaryByExtensions(
                cr,
                listOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv")
            ),
            FileCategory.DOWNLOADS to summarizeDownloadsDirectory(),
            FileCategory.APKS to queryFilesSummaryByExtensions(cr, listOf("apk", "apks", "xapk"))
        )
    }

    suspend fun getFilesForCategory(
        category: FileCategory,
        showHiddenFiles: Boolean = true
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val items = when (category) {
            FileCategory.IMAGES -> queryMediaItems(cr, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            FileCategory.VIDEOS -> queryMediaItems(cr, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            FileCategory.AUDIO -> queryMediaItems(cr, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
            FileCategory.DOCUMENTS -> queryFilesByExtensions(
                cr,
                setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "md", "rtf", "odt")
            )
            FileCategory.DOWNLOADS -> {
                val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                downloadDir.listFiles()?.map { it.toFileItem() }.orEmpty()
                    .sortedByDescending { it.lastModified }
            }
            FileCategory.APKS -> queryFilesByExtensions(cr, setOf("apk", "apks", "xapk"))
        }
        if (showHiddenFiles) items else items.filter { !it.isHidden }
    }

    suspend fun getRecentFiles(
        limit: Int = 5,
        showHiddenFiles: Boolean = true
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<FileItem>()
        val uri = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.Files.FileColumns.DATA)
        val selection = "${MediaStore.Files.FileColumns.SIZE} > 0"
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

        try {
            context.contentResolver.query(uri, projection, selection, null, sortOrder)?.use { cursor ->
                val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                if (dataCol == -1) return@use
                while (cursor.moveToNext() && results.size < limit) {
                    val path = cursor.getString(dataCol) ?: continue
                    val file = File(path)
                    if (!file.exists() || file.isDirectory) continue
                    val item = file.toFileItem()
                    if (!showHiddenFiles && item.isHidden) continue
                    results.add(item)
                }
            }
        } catch (_: Throwable) {
        }
        results
    }

    suspend fun compressToZip(items: List<FileItem>, zipDestPath: String): Boolean =
        withContext(Dispatchers.IO) {
            if (items.isEmpty()) return@withContext false
            val needsSafDest = shouldUseSaf(zipDestPath)
            val tempSources = mutableListOf<Pair<File, String>>()
            var stagingZip: File? = null

            try {
                for (item in items) {
                    if (shouldUseSaf(item.path)) {
                        val staged = File(previewCacheDir, "zip_src_${System.nanoTime()}_${item.name}")
                        if (SafStorageHelper.copySafToLocal(context, item.path, staged)) {
                            tempSources.add(staged to item.name)
                        }
                    } else {
                        val file = File(item.path)
                        if (file.exists()) {
                            tempSources.add(file to item.name)
                        }
                    }
                }
                if (tempSources.isEmpty()) return@withContext false

                val outFile = if (needsSafDest) {
                    File(previewCacheDir, "zip_out_${System.nanoTime()}.zip").also { stagingZip = it }
                } else {
                    File(zipDestPath).also { it.parentFile?.mkdirs() }
                }

                ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zos ->
                    for ((file, entryName) in tempSources) {
                        addFileToZip(zos, file, entryName)
                    }
                }

                if (needsSafDest && stagingZip != null) {
                    val destParent = File(zipDestPath).parent ?: return@withContext false
                    val destName = File(zipDestPath).name
                    SafStorageHelper.copyLocalToSaf(context, stagingZip!!, destParent, destName)
                } else {
                    true
                }
            } catch (_: Throwable) {
                false
            } finally {
                tempSources.forEach { (file, _) ->
                    if (file.absolutePath.startsWith(previewCacheDir.absolutePath)) {
                        file.deleteRecursively()
                    }
                }
                stagingZip?.delete()
            }
        }

    suspend fun extractZip(zipItem: FileItem, destDirPath: String): Boolean =
        withContext(Dispatchers.IO) {
            var stagedZip: File? = null
            var stagedExtractDir: File? = null
            try {
                val sourceZip = if (shouldUseSaf(zipItem.path)) {
                    File(previewCacheDir, "unzip_${System.nanoTime()}.zip").also {
                        stagedZip = it
                        if (!SafStorageHelper.copySafToLocal(context, zipItem.path, it)) {
                            return@withContext false
                        }
                    }
                } else {
                    File(zipItem.path)
                }
                if (!sourceZip.exists()) return@withContext false

                val destNeedsSaf = shouldUseSaf(destDirPath)
                val targetDir = if (destNeedsSaf) {
                    File(previewCacheDir, "unzip_out_${System.nanoTime()}").apply {
                        mkdirs()
                        stagedExtractDir = this
                    }
                } else {
                    File(destDirPath).apply { mkdirs() }
                }

                val canonicalDest = targetDir.canonicalPath
                ZipInputStream(BufferedInputStream(FileInputStream(sourceZip))).use { zis ->
                    var entry: ZipEntry? = zis.nextEntry
                    while (entry != null) {
                        coroutineContext.ensureActive()
                        val outFile = File(targetDir, entry.name)
                        val canonicalOut = outFile.canonicalPath
                        if (!canonicalOut.startsWith(canonicalDest + File.separator) && canonicalOut != canonicalDest) {
                            throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                zis.copyTo(fos)
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                if (destNeedsSaf && stagedExtractDir != null) {
                    val destParent = File(destDirPath).parent ?: return@withContext false
                    val destName = File(destDirPath).name
                    SafStorageHelper.copyLocalToSaf(context, stagedExtractDir!!, destParent, destName)
                } else {
                    true
                }
            } catch (_: Throwable) {
                false
            } finally {
                stagedZip?.delete()
                stagedExtractDir?.deleteRecursively()
            }
        }

    suspend fun searchFiles(
        rootPath: String,
        query: String,
        categoryFilter: FileCategory? = null,
        includeHidden: Boolean = false,
        maxResults: Int = 200
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().lowercase(Locale.ROOT)
        if (cleanQuery.isEmpty() && categoryFilter == null) return@withContext emptyList()

        val results = mutableListOf<FileItem>()
        val queue = ArrayDeque<String>()
        queue.add(rootPath)

        while (queue.isNotEmpty() && results.size < maxResults) {
            coroutineContext.ensureActive()
            val currentPath = queue.removeFirst()
            val children = listDirectory(currentPath, showHiddenFiles = includeHidden)
            for (child in children) {
                coroutineContext.ensureActive()
                if (!includeHidden && child.isHidden) continue

                val matchesQuery = cleanQuery.isEmpty() ||
                    child.name.lowercase(Locale.ROOT).contains(cleanQuery)
                val matchesCategory = categoryFilter == null || matchesCategory(child, categoryFilter)

                if (matchesQuery && matchesCategory) {
                    results.add(child)
                    if (results.size >= maxResults) break
                }

                if (child.isDirectory) {
                    queue.addLast(child.path)
                }
            }
        }
        results
    }

    suspend fun listSafeFolderFiles(): List<FileItem> = withContext(Dispatchers.IO) {
        vaultDir.listFiles()
            ?.filter { it.name != SAFE_VAULT_META }
            ?.map { it.toFileItem() }
            ?.sortedByDescending { it.lastModified }
            .orEmpty()
    }

    suspend fun moveToSafeFolder(items: List<FileItem>): Boolean = withContext(Dispatchers.IO) {
        val meta = readVaultMeta()
        var allOk = true
        for (item in items) {
            val targetName = resolveUniqueName(vaultDir.absolutePath, item.name, item.isDirectory, useSaf = false)
            val target = File(vaultDir, targetName)
            val moved = if (shouldUseSaf(item.path)) {
                val copied = SafStorageHelper.copySafToLocal(context, item.path, target)
                if (copied) {
                    SafStorageHelper.deleteFile(context, item.path)
                } else {
                    false
                }
            } else {
                val src = File(item.path)
                if (src.renameTo(target)) {
                    true
                } else {
                    val copied = copyLocal(src, target)
                    if (copied) {
                        if (src.isDirectory) src.deleteRecursively() else src.delete()
                    } else {
                        false
                    }
                }
            }
            if (moved) {
                meta.put(target.name, item.path)
            } else {
                allOk = false
            }
        }
        writeVaultMeta(meta)
        allOk
    }

    suspend fun restoreFromSafeFolder(items: List<FileItem>): Boolean = withContext(Dispatchers.IO) {
        val meta = readVaultMeta()
        val fallbackDir = File(getInternalStoragePath(), "Restored").apply { mkdirs() }
        var allOk = true
        for (item in items) {
            val src = File(item.path)
            if (!src.exists()) {
                allOk = false
                continue
            }
            val originalPath = meta.optString(item.name, "")
            val targetDir = if (originalPath.isNotEmpty()) {
                File(originalPath).parentFile ?: fallbackDir
            } else {
                fallbackDir
            }
            val destPath = targetDir.absolutePath
            val destSaf = shouldUseSaf(destPath)
            val targetName = resolveUniqueName(destPath, item.name, item.isDirectory, useSaf = destSaf)
            val restored = if (destSaf) {
                if (SafStorageHelper.copyLocalToSaf(context, src, destPath, targetName)) {
                    if (src.isDirectory) src.deleteRecursively() else src.delete()
                } else {
                    false
                }
            } else {
                targetDir.mkdirs()
                val targetFile = File(destPath, targetName)
                if (src.renameTo(targetFile)) {
                    true
                } else {
                    val copied = copyLocal(src, targetFile)
                    if (copied) {
                        if (src.isDirectory) src.deleteRecursively() else src.delete()
                    } else {
                        false
                    }
                }
            }
            if (restored) {
                meta.remove(item.name)
            } else {
                allOk = false
            }
        }
        writeVaultMeta(meta)
        allOk
    }

    suspend fun deleteFromSafeFolder(items: List<FileItem>): Boolean = withContext(Dispatchers.IO) {
        val meta = readVaultMeta()
        var allOk = true
        for (item in items) {
            val file = File(item.path)
            val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
            if (ok) meta.remove(item.name) else allOk = false
        }
        writeVaultMeta(meta)
        allOk
    }

    suspend fun prepareFileForViewing(item: FileItem): Uri? = withContext(Dispatchers.IO) {
        if (item.isDirectory) return@withContext null
        val file = File(item.path)
        val authority = "${context.packageName}.fileprovider"

        if (!shouldUseSaf(item.path) && file.exists() && file.canRead()) {
            return@withContext try {
                FileProvider.getUriForFile(context, authority, file)
            } catch (_: Throwable) {
                null
            }
        }

        if (shouldUseSaf(item.path)) {
            val cachedFile = SafStorageHelper.copyToCacheForViewing(context, item, previewCacheDir)
            if (cachedFile != null) {
                return@withContext try {
                    FileProvider.getUriForFile(context, authority, cachedFile)
                } catch (_: Throwable) {
                    SafStorageHelper.getDocumentUri(context, item.path)
                }
            }
            SafStorageHelper.getDocumentUri(context, item.path)?.let { return@withContext it }
        }

        if (file.exists() && file.canRead()) {
            try {
                FileProvider.getUriForFile(context, authority, file)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    private fun buildVolumeInfo(
        id: String,
        label: String,
        root: File,
        isRemovable: Boolean
    ): StorageVolumeInfo? {
        return try {
            val stat = StatFs(root.absolutePath)
            val total = stat.totalBytes
            val free = stat.availableBytes
            val used = (total - free).coerceAtLeast(0L)
            StorageVolumeInfo(
                id = id,
                label = label,
                path = root.absolutePath,
                totalBytes = total,
                freeBytes = free,
                usedBytes = used,
                isRemovable = isRemovable
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractStorageRoot(appFilesPath: String): String? {
        val marker = "/Android/data/"
        val idx = appFilesPath.indexOf(marker)
        return if (idx > 0) appFilesPath.substring(0, idx) else null
    }

    private fun queryMediaSummary(cr: ContentResolver, uri: Uri): CategorySummary {
        return try {
            var count = 0
            var totalBytes = 0L
            cr.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)?.use { cursor ->
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                while (cursor.moveToNext()) {
                    count++
                    if (sizeCol != -1) {
                        totalBytes += cursor.getLong(sizeCol).coerceAtLeast(0L)
                    }
                }
            }
            CategorySummary(count = count, totalBytes = totalBytes)
        } catch (_: Throwable) {
            CategorySummary()
        }
    }

    private fun summarizeDownloadsDirectory(): CategorySummary {
        return try {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val files = dir.listFiles() ?: return CategorySummary()
            var totalBytes = 0L
            for (f in files) {
                totalBytes += computeDirectoryOrFileSize(f)
            }
            CategorySummary(count = files.size, totalBytes = totalBytes)
        } catch (_: Throwable) {
            CategorySummary()
        }
    }

    private fun computeDirectoryOrFileSize(file: File): Long {
        if (!file.exists()) return 0L
        if (!file.isDirectory) return file.length()
        return file.listFiles()?.sumOf { computeDirectoryOrFileSize(it) } ?: 0L
    }

    private fun queryFilesSummaryByExtensions(cr: ContentResolver, extensions: List<String>): CategorySummary {
        val uri = MediaStore.Files.getContentUri("external")
        val placeholders = extensions.joinToString(" OR ") { "${MediaStore.Files.FileColumns.DATA} LIKE ?" }
        val args = extensions.map { "%.$it" }.toTypedArray()
        return try {
            var count = 0
            var totalBytes = 0L
            cr.query(
                uri,
                arrayOf(MediaStore.Files.FileColumns.SIZE),
                placeholders,
                args,
                null
            )?.use { cursor ->
                val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                while (cursor.moveToNext()) {
                    count++
                    if (sizeCol != -1) {
                        totalBytes += cursor.getLong(sizeCol).coerceAtLeast(0L)
                    }
                }
            }
            CategorySummary(count = count, totalBytes = totalBytes)
        } catch (_: Throwable) {
            CategorySummary()
        }
    }

    private fun queryMediaItems(cr: ContentResolver, uri: Uri): List<FileItem> {
        val items = mutableListOf<FileItem>()
        val projection = arrayOf(MediaStore.MediaColumns.DATA)
        val sort = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
        try {
            cr.query(uri, projection, null, null, sort)?.use { cursor ->
                val col = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                if (col == -1) return@use
                while (cursor.moveToNext()) {
                    val path = cursor.getString(col) ?: continue
                    val file = File(path)
                    if (file.exists() && !file.isDirectory) {
                        items.add(file.toFileItem())
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return items
    }

    private fun queryFilesByExtensions(cr: ContentResolver, extensions: Set<String>): List<FileItem> {
        val items = mutableListOf<FileItem>()
        val uri = MediaStore.Files.getContentUri("external")
        val placeholders = extensions.joinToString(" OR ") { "${MediaStore.Files.FileColumns.DATA} LIKE ?" }
        val args = extensions.map { "%.$it" }.toTypedArray()
        val sort = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
        try {
            cr.query(uri, arrayOf(MediaStore.Files.FileColumns.DATA), placeholders, args, sort)?.use { cursor ->
                val col = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                if (col == -1) return@use
                while (cursor.moveToNext()) {
                    val path = cursor.getString(col) ?: continue
                    val file = File(path)
                    if (file.exists() && !file.isDirectory) {
                        items.add(file.toFileItem())
                    }
                }
            }
        } catch (_: Throwable) {
        }
        return items
    }

    private fun matchesCategory(item: FileItem, category: FileCategory): Boolean {
        if (item.isDirectory) return false
        return when (category) {
            FileCategory.IMAGES -> item.mimeType.startsWith("image/") ||
                item.extension in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "avif")
            FileCategory.VIDEOS -> item.mimeType.startsWith("video/") ||
                item.extension in setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v")
            FileCategory.AUDIO -> item.mimeType.startsWith("audio/") ||
                item.extension in setOf("mp3", "wav", "ogg", "flac", "aac", "m4a", "opus")
            FileCategory.DOCUMENTS -> item.extension in setOf(
                "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "md", "rtf", "odt", "json", "xml"
            )
            FileCategory.DOWNLOADS -> item.path.contains("/Download", ignoreCase = true)
            FileCategory.APKS -> item.extension in setOf("apk", "apks", "xapk")
        }
    }

    private fun copyLocal(source: File, dest: File): Boolean {
        return try {
            if (!source.exists()) return false
            if (source.isDirectory && dest.canonicalPath.startsWith(source.canonicalPath + File.separator)) {
                return false
            }
            dest.parentFile?.mkdirs()
            if (source.isDirectory) {
                source.copyRecursively(dest, overwrite = true)
            } else {
                source.inputStream().use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveUniqueName(
        destDir: String,
        originalName: String,
        isDirectory: Boolean,
        useSaf: Boolean
    ): String {
        val existingNames = if (useSaf) {
            SafStorageHelper.listExistingNames(context, destDir)
        } else {
            File(destDir).list()?.toSet().orEmpty()
        }
        if (originalName !in existingNames) {
            return originalName
        }
        val base = if (isDirectory || !originalName.contains('.')) {
            originalName
        } else {
            originalName.substringBeforeLast('.')
        }
        val ext = if (isDirectory || !originalName.contains('.')) {
            ""
        } else {
            ".${originalName.substringAfterLast('.')}"
        }
        var counter = 1
        var candidate = "$base ($counter)$ext"
        while (candidate in existingNames) {
            counter++
            candidate = "$base ($counter)$ext"
        }
        return candidate
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryName: String) {
        if (file.isDirectory) {
            val dirName = if (entryName.endsWith("/")) entryName else "$entryName/"
            zos.putNextEntry(ZipEntry(dirName))
            zos.closeEntry()
            file.listFiles()?.forEach { child ->
                addFileToZip(zos, child, "$dirName${child.name}")
            }
        } else {
            zos.putNextEntry(ZipEntry(entryName))
            BufferedInputStream(FileInputStream(file)).use { bis ->
                bis.copyTo(zos)
            }
            zos.closeEntry()
        }
    }

    private fun readVaultMeta(): JSONObject {
        return try {
            if (vaultMetaFile.exists()) {
                JSONObject(vaultMetaFile.readText())
            } else {
                JSONObject()
            }
        } catch (_: Throwable) {
            JSONObject()
        }
    }

    private fun writeVaultMeta(meta: JSONObject) {
        try {
            vaultMetaFile.writeText(meta.toString())
        } catch (_: Throwable) {
        }
    }

    private fun File.toFileItem(): FileItem {
        val isDir = isDirectory
        val ext = if (isDir) "" else name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val count = if (isDir) {
            try {
                list()?.size ?: 0
            } catch (_: Throwable) {
                0
            }
        } else {
            0
        }
        return FileItem(
            name = name,
            path = absolutePath,
            isDirectory = isDir,
            size = if (isDir) 0L else length(),
            lastModified = lastModified(),
            mimeType = if (isDir) "inode/directory" else resolveMimeType(name),
            extension = ext,
            isHidden = name.startsWith("."),
            childCount = count
        )
    }

    fun resolveMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isEmpty()) return "*/*"
        return when (ext) {
            "apk", "apks", "xapk" -> "application/vnd.android.package-archive"
            "md", "log", "json", "xml", "yml", "yaml" -> "text/plain"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        }
    }

    suspend fun batchRename(items: List<FileItem>, prefix: String): Boolean =
        withContext(Dispatchers.IO) {
            val cleanPrefix = prefix.trim().replace('/', '_')
            if (cleanPrefix.isEmpty()) return@withContext false
            var allOk = true
            items.forEachIndexed { index, item ->
                val num = String.format(Locale.ROOT, "%03d", index + 1)
                val extSuffix = if (!item.isDirectory && item.extension.isNotEmpty()) {
                    ".${item.extension}"
                } else {
                    ""
                }
                val newName = "${cleanPrefix}_$num$extSuffix"
                if (!renameFile(item, newName)) {
                    allOk = false
                }
            }
            allOk
        }

    suspend fun computeFileDetails(item: FileItem): FileDetailsInfo =
        withContext(Dispatchers.IO) {
            val isSaf = shouldUseSaf(item.path)
            val file = File(item.path)
            val canRead = if (isSaf) SafStorageHelper.openInputStream(context, item.path)?.use { true } ?: false else file.canRead()
            val canWrite = if (isSaf) true else file.canWrite()

            if (item.isDirectory) {
                return@withContext FileDetailsInfo(
                    item = item,
                    md5 = "N/A (Folder)",
                    sha256 = "N/A (Folder)",
                    canRead = canRead,
                    canWrite = canWrite,
                    isSafBacked = isSaf
                )
            }

            var md5Hex = "Unavailable"
            var sha256Hex = "Unavailable"
            try {
                val inputStream = if (isSaf) {
                    SafStorageHelper.openInputStream(context, item.path)
                } else if (file.exists() && file.canRead()) {
                    file.inputStream()
                } else {
                    null
                }
                inputStream?.use { stream ->
                    val md5Digest = MessageDigest.getInstance("MD5")
                    val shaDigest = MessageDigest.getInstance("SHA-256")
                    val buffer = ByteArray(64 * 1024)
                    var read = stream.read(buffer)
                    while (read != -1) {
                        coroutineContext.ensureActive()
                        md5Digest.update(buffer, 0, read)
                        shaDigest.update(buffer, 0, read)
                        read = stream.read(buffer)
                    }
                    md5Hex = md5Digest.digest().toHexString()
                    sha256Hex = shaDigest.digest().toHexString()
                }
            } catch (_: Throwable) {
            }

            FileDetailsInfo(
                item = item,
                md5 = md5Hex,
                sha256 = sha256Hex,
                canRead = canRead,
                canWrite = canWrite,
                isSafBacked = isSaf
            )
        }

    suspend fun readTextFile(item: FileItem, maxBytes: Int = 512 * 1024): String =
        withContext(Dispatchers.IO) {
            val stream = if (shouldUseSaf(item.path)) {
                SafStorageHelper.openInputStream(context, item.path)
            } else {
                val f = File(item.path)
                if (f.exists() && f.canRead()) f.inputStream() else null
            } ?: return@withContext ""

            stream.use { input ->
                val buffer = ByteArray(maxBytes)
                val bytesRead = input.read(buffer)
                if (bytesRead <= 0) "" else String(buffer, 0, bytesRead, Charsets.UTF_8)
            }
        }

    suspend fun writeTextFile(item: FileItem, content: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (shouldUseSaf(item.path)) {
                    val parentPath = File(item.path).parent ?: return@withContext false
                    SafStorageHelper.openOutputStream(
                        context = context,
                        parentPath = parentPath,
                        fileName = item.name,
                        mimeType = item.mimeType.ifBlank { "text/plain" }
                    )?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                        true
                    } ?: false
                } else {
                    File(item.path).writeText(content, Charsets.UTF_8)
                    true
                }
            } catch (_: Throwable) {
                false
            }
        }

    suspend fun analyzeStorage(
        rootPath: String = getInternalStoragePath(),
        largeFileThresholdBytes: Long = 10L * 1024L * 1024L
    ): StorageAnalysisResult = withContext(Dispatchers.IO) {
        val bucketBytes = mutableMapOf<AnalysisBucket, Long>().withDefault { 0L }
        val bucketCounts = mutableMapOf<AnalysisBucket, Int>().withDefault { 0 }
        val allFiles = mutableListOf<FileItem>()
        val queue = ArrayDeque<File>()
        queue.add(File(rootPath))

        var totalBytes = 0L
        var totalCount = 0

        while (queue.isNotEmpty()) {
            coroutineContext.ensureActive()
            val dir = queue.removeFirst()
            val children = dir.listFiles() ?: continue
            for (child in children) {
                coroutineContext.ensureActive()
                if (child.isDirectory) {
                    // Skip Android/data & obb during bulk local tree walk if unreadable
                    if (!SafStorageHelper.requiresSafOnCurrentSdk(child.absolutePath)) {
                        queue.addLast(child)
                    }
                } else {
                    val item = child.toFileItem()
                    allFiles.add(item)
                    totalBytes += item.size
                    totalCount++
                    val bucket = classifyBucket(item)
                    bucketBytes[bucket] = (bucketBytes[bucket] ?: 0L) + item.size
                    bucketCounts[bucket] = (bucketCounts[bucket] ?: 0) + 1
                }
            }
        }

        val largeFiles = allFiles
            .filter { it.size >= largeFileThresholdBytes }
            .sortedByDescending { it.size }
            .take(50)

        // Find true duplicates: first group by exact size (> 0), then verify SHA-256
        val sizeGroups = allFiles
            .filter { it.size > 0L }
            .groupBy { it.size }
            .values
            .filter { it.size > 1 }

        val duplicateGroups = mutableListOf<DuplicateGroup>()
        for (sameSizeGroup in sizeGroups) {
            coroutineContext.ensureActive()
            val byHash = mutableMapOf<String, MutableList<FileItem>>()
            for (candidate in sameSizeGroup) {
                val sha = computeQuickSha256(File(candidate.path)) ?: continue
                byHash.getOrPut(sha) { mutableListOf() }.add(candidate)
            }
            for ((sha, matches) in byHash) {
                if (matches.size > 1) {
                    duplicateGroups.add(
                        DuplicateGroup(
                            sha256 = sha,
                            fileSize = matches.first().size,
                            files = matches.sortedBy { it.path }
                        )
                    )
                }
            }
        }

        StorageAnalysisResult(
            totalScannedBytes = totalBytes,
            totalFileCount = totalCount,
            bucketBytes = bucketBytes,
            bucketCounts = bucketCounts,
            largeFiles = largeFiles,
            duplicateGroups = duplicateGroups.sortedByDescending { it.wastedBytes }
        )
    }

    private fun classifyBucket(item: FileItem): AnalysisBucket {
        if (item.isHidden) return AnalysisBucket.HIDDEN
        val ext = item.extension.lowercase(Locale.ROOT)
        return when {
            item.mimeType.startsWith("image/") ||
                ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "avif") -> AnalysisBucket.IMAGES
            item.mimeType.startsWith("video/") ||
                ext in setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v") -> AnalysisBucket.VIDEOS
            item.mimeType.startsWith("audio/") ||
                ext in setOf("mp3", "wav", "ogg", "flac", "aac", "m4a", "opus") -> AnalysisBucket.AUDIO
            ext in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "md", "rtf", "odt") ->
                AnalysisBucket.DOCUMENTS
            ext in setOf("apk", "apks", "xapk", "zip", "rar", "7z", "tar", "gz") ->
                AnalysisBucket.APKS_ARCHIVES
            else -> AnalysisBucket.OTHER
        }
    }

    private fun computeQuickSha256(file: File): String? {
        return try {
            if (!file.exists() || !file.canRead()) return null
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            file.inputStream().use { input ->
                var read = input.read(buffer)
                while (read != -1) {
                    digest.update(buffer, 0, read)
                    read = input.read(buffer)
                }
            }
            digest.digest().toHexString()
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun listTrashFiles(): List<FileItem> = withContext(Dispatchers.IO) {
        trashDir.listFiles()
            ?.filter { it.name != TRASH_META }
            ?.map { it.toFileItem() }
            ?.sortedByDescending { it.lastModified }
            .orEmpty()
    }

    suspend fun getTrashTotalBytes(): Long = withContext(Dispatchers.IO) {
        trashDir.listFiles()
            ?.filter { it.name != TRASH_META }
            ?.sumOf { computeDirectoryOrFileSize(it) }
            ?: 0L
    }

    suspend fun moveToTrash(items: List<FileItem>): Boolean = withContext(Dispatchers.IO) {
        val meta = readJsonMeta(trashMetaFile)
        var allOk = true
        for (item in items) {
            val targetName = resolveUniqueName(trashDir.absolutePath, item.name, item.isDirectory, useSaf = false)
            val target = File(trashDir, targetName)
            val moved = if (shouldUseSaf(item.path)) {
                val copied = SafStorageHelper.copySafToLocal(context, item.path, target)
                if (copied) SafStorageHelper.deleteFile(context, item.path) else false
            } else {
                val src = File(item.path)
                if (src.renameTo(target)) {
                    true
                } else {
                    val copied = copyLocal(src, target)
                    if (copied) {
                        if (src.isDirectory) src.deleteRecursively() else src.delete()
                    } else {
                        false
                    }
                }
            }
            if (moved) {
                meta.put(target.name, item.path)
            } else {
                allOk = false
            }
        }
        writeJsonMeta(trashMetaFile, meta)
        allOk
    }

    suspend fun restoreFromTrash(items: List<FileItem>): Boolean = withContext(Dispatchers.IO) {
        val meta = readJsonMeta(trashMetaFile)
        val fallbackDir = File(getInternalStoragePath(), "Restored").apply { mkdirs() }
        var allOk = true
        for (item in items) {
            val src = File(item.path)
            if (!src.exists()) {
                allOk = false
                continue
            }
            val originalPath = meta.optString(item.name, "")
            val targetDir = if (originalPath.isNotEmpty()) {
                File(originalPath).parentFile ?: fallbackDir
            } else {
                fallbackDir
            }
            val destPath = targetDir.absolutePath
            val destSaf = shouldUseSaf(destPath)
            val targetName = resolveUniqueName(destPath, item.name, item.isDirectory, useSaf = destSaf)
            val restored = if (destSaf) {
                if (SafStorageHelper.copyLocalToSaf(context, src, destPath, targetName)) {
                    if (src.isDirectory) src.deleteRecursively() else src.delete()
                } else {
                    false
                }
            } else {
                targetDir.mkdirs()
                val targetFile = File(destPath, targetName)
                if (src.renameTo(targetFile)) {
                    true
                } else {
                    val copied = copyLocal(src, targetFile)
                    if (copied) {
                        if (src.isDirectory) src.deleteRecursively() else src.delete()
                    } else {
                        false
                    }
                }
            }
            if (restored) {
                meta.remove(item.name)
            } else {
                allOk = false
            }
        }
        writeJsonMeta(trashMetaFile, meta)
        allOk
    }

    suspend fun deleteFromTrash(items: List<FileItem>): Boolean = withContext(Dispatchers.IO) {
        val meta = readJsonMeta(trashMetaFile)
        var allOk = true
        for (item in items) {
            val file = File(item.path)
            val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
            if (ok) meta.remove(item.name) else allOk = false
        }
        writeJsonMeta(trashMetaFile, meta)
        allOk
    }

    suspend fun emptyTrash(): Boolean = withContext(Dispatchers.IO) {
        var allOk = true
        trashDir.listFiles()?.forEach { file ->
            val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
            if (!ok) allOk = false
        }
        writeJsonMeta(trashMetaFile, JSONObject())
        allOk
    }

    fun getStarredPaths(): Set<String> {
        return prefs.getStringSet(KEY_STARRED_PATHS, emptySet())?.toSet().orEmpty()
    }

    fun toggleStarred(path: String): Set<String> {
        val updated = getStarredPaths().toMutableSet()
        if (path in updated) {
            updated.remove(path)
        } else {
            updated.add(path)
        }
        prefs.edit().putStringSet(KEY_STARRED_PATHS, updated).apply()
        return updated
    }

    fun setStarred(paths: List<String>, starred: Boolean): Set<String> {
        val updated = getStarredPaths().toMutableSet()
        if (starred) {
            updated.addAll(paths)
        } else {
            updated.removeAll(paths.toSet())
        }
        prefs.edit().putStringSet(KEY_STARRED_PATHS, updated).apply()
        return updated
    }

    fun getThemeMode(): Boolean? {
        return when (prefs.getString(KEY_THEME_MODE, "system")) {
            "dark" -> true
            "light" -> false
            else -> null
        }
    }

    fun setThemeMode(dark: Boolean?) {
        val value = when (dark) {
            true -> "dark"
            false -> "light"
            null -> "system"
        }
        prefs.edit().putString(KEY_THEME_MODE, value).apply()
    }

    fun getShowHiddenFiles(): Boolean = prefs.getBoolean(KEY_SHOW_HIDDEN, true)

    fun setShowHiddenFiles(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_HIDDEN, show).apply()
    }

    fun getViewMode(): ViewMode {
        val raw = prefs.getString(KEY_VIEW_MODE, ViewMode.LIST.name)
        return ViewMode.entries.firstOrNull { it.name == raw } ?: ViewMode.LIST
    }

    fun setViewMode(mode: ViewMode) {
        prefs.edit().putString(KEY_VIEW_MODE, mode.name).apply()
    }

    fun getMoveDeletedToTrash(): Boolean = prefs.getBoolean(KEY_MOVE_TO_TRASH, true)

    fun setMoveDeletedToTrash(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MOVE_TO_TRASH, enabled).apply()
    }

    suspend fun listStarredFiles(): List<FileItem> = withContext(Dispatchers.IO) {
        getStarredPaths()
            .mapNotNull { path ->
                val f = File(path)
                if (f.exists()) f.toFileItem() else null
            }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    private fun readJsonMeta(file: File): JSONObject {
        return try {
            if (file.exists()) JSONObject(file.readText()) else JSONObject()
        } catch (_: Throwable) {
            JSONObject()
        }
    }

    private fun writeJsonMeta(file: File, meta: JSONObject) {
        try {
            file.writeText(meta.toString())
        } catch (_: Throwable) {
        }
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }

    companion object {
        private const val SAFE_VAULT_DIR = "safe_vault"
        private const val SAFE_VAULT_META = ".safe_vault_meta.json"
        private const val TRASH_DIR = "yv_trash"
        private const val TRASH_META = ".yv_trash_meta.json"
        private const val PREFS_NAME = "yv_file_manager_prefs"
        private const val KEY_STARRED_PATHS = "starred_paths"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SHOW_HIDDEN = "show_hidden_files"
        private const val KEY_VIEW_MODE = "view_mode"
        private const val KEY_MOVE_TO_TRASH = "move_deleted_to_trash"
    }
}
