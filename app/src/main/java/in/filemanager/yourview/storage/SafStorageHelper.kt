package `in`.filemanager.yourview.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import `in`.filemanager.yourview.data.FileItem
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

enum class ProtectedAccessStatus {
    DIRECT_ACCESS,
    SAF_GRANTED,
    SAF_PARTIAL,
    NEEDS_PERMISSION
}

object SafStorageHelper {

    private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

    fun isRestrictedPath(path: String): Boolean {
        val normalized = path.replace('\\', '/').trimEnd('/')
        return normalized.contains("/Android/data", ignoreCase = true) ||
            normalized.contains("/Android/obb", ignoreCase = true)
    }

    fun requiresSafOnCurrentSdk(path: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        if (!isRestrictedPath(path)) return false
        val file = File(path)
        // App's own Android/data/<package> and Android/obb/<package> are directly accessible
        val ownMarker = "/Android/data/in.filemanager.yourview"
        val ownObbMarker = "/Android/obb/in.filemanager.yourview"
        if (path.contains(ownMarker, ignoreCase = true) || path.contains(ownObbMarker, ignoreCase = true)) {
            return false
        }
        return !(file.exists() && file.canRead() && (file.listFiles()?.isNotEmpty() == true))
    }

    fun getAccessStatus(context: Context, path: String): ProtectedAccessStatus {
        if (!isRestrictedPath(path) || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return ProtectedAccessStatus.DIRECT_ACCESS
        }
        if (findDocumentForPath(context, path) != null) {
            return ProtectedAccessStatus.SAF_GRANTED
        }
        val normalized = path.replace('\\', '/').trimEnd('/')
        val hasChildGrants = getGrantedChildSubfolders(context, normalized).isNotEmpty()
        return if (hasChildGrants) {
            ProtectedAccessStatus.SAF_PARTIAL
        } else {
            ProtectedAccessStatus.NEEDS_PERMISSION
        }
    }

    fun takePersistablePermission(context: Context, treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {
            }
        }
    }

    fun buildInitialUriForPath(path: String): Uri {
        val internalRoot = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
        val normalized = path.replace('\\', '/').trimEnd('/')
        val docId = if (normalized.startsWith(internalRoot)) {
            val rel = normalized.removePrefix(internalRoot).trimStart('/')
            if (rel.isEmpty()) "primary:" else "primary:$rel"
        } else {
            val parts = normalized.trimStart('/').split('/')
            if (parts.size >= 2 && parts[0] == "storage") {
                val vol = parts[1]
                val rel = parts.drop(2).joinToString("/")
                if (rel.isEmpty()) "$vol:" else "$vol:$rel"
            } else {
                "primary:Android/data"
            }
        }
        return DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, docId)
    }

    fun buildInitialUriForSubfolder(parentPath: String, packageName: String): Uri {
        val cleanPkg = packageName.trim().trim('/')
        val targetPath = if (cleanPkg.isEmpty()) parentPath else "$parentPath/$cleanPkg"
        return buildInitialUriForPath(targetPath)
    }

    fun openSystemFilesApp(context: Context): Boolean {
        val candidates = listOf(
            "com.google.android.documentsui",
            "com.android.documentsui"
        )
        for (pkg in candidates) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    context.startActivity(launch)
                    return true
                } catch (_: Throwable) {
                }
            }
        }
        return try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun listFiles(context: Context, path: String): List<FileItem> {
        val normalized = path.replace('\\', '/').trimEnd('/')
        val doc = findDocumentForPath(context, normalized)
        if (doc != null && doc.isDirectory) {
            return doc.listFiles().mapNotNull { child ->
                val name = child.name ?: return@mapNotNull null
                val childPath = "$normalized/$name"
                val isDir = child.isDirectory
                val ext = if (isDir) "" else name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val mime = if (isDir) {
                    "inode/directory"
                } else {
                    child.type ?: resolveMimeType(name)
                }
                FileItem(
                    name = name,
                    path = childPath,
                    isDirectory = isDir,
                    size = if (isDir) 0L else child.length(),
                    lastModified = child.lastModified(),
                    mimeType = mime,
                    extension = ext,
                    isHidden = name.startsWith("."),
                    childCount = 0
                )
            }
        }

        // If viewing /Android/data or /Android/obb directly on Android 14+ where root tree isn't granted,
        // surface any individual app subfolder trees the user has already granted.
        val childGrants = getGrantedChildSubfolders(context, normalized)
        if (childGrants.isNotEmpty()) {
            return childGrants
        }

        // Always include own app's Android/data/<package> if it exists
        val ownAppDir = File(normalized, context.packageName)
        if (ownAppDir.exists() && ownAppDir.isDirectory) {
            return listOf(
                FileItem(
                    name = ownAppDir.name,
                    path = ownAppDir.absolutePath,
                    isDirectory = true,
                    size = 0L,
                    lastModified = ownAppDir.lastModified(),
                    mimeType = "inode/directory",
                    extension = "",
                    isHidden = false,
                    childCount = ownAppDir.list()?.size ?: 0
                )
            )
        }

        return emptyList()
    }

    fun createDirectory(context: Context, parentPath: String, name: String): Boolean {
        val parentDoc = findDocumentForPath(context, parentPath) ?: return false
        if (!parentDoc.isDirectory) return false
        val existing = parentDoc.findFile(name)
        if (existing != null) return existing.isDirectory
        return parentDoc.createDirectory(name) != null
    }

    fun renameFile(context: Context, itemPath: String, newName: String): Boolean {
        val doc = findDocumentForPath(context, itemPath) ?: return false
        return try {
            doc.renameTo(newName)
        } catch (_: Throwable) {
            false
        }
    }

    fun deleteFile(context: Context, itemPath: String): Boolean {
        val doc = findDocumentForPath(context, itemPath) ?: return false
        return try {
            doc.delete()
        } catch (_: Throwable) {
            false
        }
    }

    fun copyLocalToSaf(context: Context, source: File, destParentPath: String, destName: String): Boolean {
        val parentDoc = findDocumentForPath(context, destParentPath) ?: return false
        if (!source.exists()) return false
        return copyFileIntoDocumentParent(context, source, parentDoc, destName)
    }

    fun copySafToLocal(context: Context, sourcePath: String, destFile: File): Boolean {
        val sourceDoc = findDocumentForPath(context, sourcePath) ?: return false
        return copyDocumentToLocalFile(context, sourceDoc, destFile)
    }

    fun copySafToSaf(context: Context, sourcePath: String, destParentPath: String, destName: String): Boolean {
        val sourceDoc = findDocumentForPath(context, sourcePath) ?: return false
        val destParentDoc = findDocumentForPath(context, destParentPath) ?: return false
        return copyDocumentIntoParent(context, sourceDoc, destParentDoc, destName)
    }

    fun openInputStream(context: Context, path: String): InputStream? {
        val doc = findDocumentForPath(context, path) ?: return null
        return try {
            context.contentResolver.openInputStream(doc.uri)
        } catch (_: Throwable) {
            null
        }
    }

    fun openOutputStream(
        context: Context,
        parentPath: String,
        fileName: String,
        mimeType: String
    ): OutputStream? {
        val parentDoc = findDocumentForPath(context, parentPath) ?: return null
        val existing = parentDoc.findFile(fileName)
        val targetDoc = existing ?: parentDoc.createFile(mimeType, fileName) ?: return null
        return try {
            context.contentResolver.openOutputStream(targetDoc.uri, "wt")
        } catch (_: Throwable) {
            null
        }
    }

    fun listExistingNames(context: Context, dirPath: String): Set<String> {
        val doc = findDocumentForPath(context, dirPath) ?: return emptySet()
        return doc.listFiles().mapNotNull { it.name }.toSet()
    }

    fun getDocumentUri(context: Context, path: String): Uri? {
        return findDocumentForPath(context, path)?.uri
    }

    fun copyToCacheForViewing(context: Context, item: FileItem, cacheDir: File): File? {
        val sourceDoc = findDocumentForPath(context, item.path) ?: return null
        val target = File(cacheDir, item.name)
        if (target.exists()) target.delete()
        return if (copyDocumentToLocalFile(context, sourceDoc, target) && target.exists()) {
            target
        } else {
            null
        }
    }

    fun findDocumentForPath(context: Context, targetPath: String): DocumentFile? {
        val normalizedTarget = targetPath.replace('\\', '/').trimEnd('/')
        val persisted = context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }

        var bestMatchRootPath: String? = null
        var bestMatchUri: Uri? = null

        for (perm in persisted) {
            val treePath = treeUriToFilePath(perm.uri) ?: continue
            val normalizedTree = treePath.replace('\\', '/').trimEnd('/')
            if (normalizedTarget == normalizedTree ||
                normalizedTarget.startsWith("$normalizedTree/")
            ) {
                if (bestMatchRootPath == null || normalizedTree.length > bestMatchRootPath.length) {
                    bestMatchRootPath = normalizedTree
                    bestMatchUri = perm.uri
                }
            }
        }

        val rootPath = bestMatchRootPath ?: return null
        val rootUri = bestMatchUri ?: return null
        var currentDoc = DocumentFile.fromTreeUri(context, rootUri) ?: return null

        val relative = normalizedTarget.removePrefix(rootPath).trimStart('/')
        if (relative.isEmpty()) return currentDoc

        for (segment in relative.split('/')) {
            if (segment.isBlank()) continue
            currentDoc = currentDoc.findFile(segment) ?: return null
        }
        return currentDoc
    }

    private fun getGrantedChildSubfolders(context: Context, parentPath: String): List<FileItem> {
        val normalizedParent = parentPath.replace('\\', '/').trimEnd('/')
        val prefix = "$normalizedParent/"
        val persisted = context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }

        val results = mutableListOf<FileItem>()
        val seenNames = mutableSetOf<String>()

        for (perm in persisted) {
            val treePath = treeUriToFilePath(perm.uri)?.replace('\\', '/')?.trimEnd('/') ?: continue
            if (!treePath.startsWith(prefix)) continue
            val remainder = treePath.removePrefix(prefix)
            val immediateChild = remainder.substringBefore('/')
            if (immediateChild.isBlank() || !seenNames.add(immediateChild)) continue

            val childPath = "$normalizedParent/$immediateChild"
            val doc = DocumentFile.fromTreeUri(context, perm.uri)
            val isDirectChild = !remainder.contains('/')
            results.add(
                FileItem(
                    name = immediateChild,
                    path = childPath,
                    isDirectory = true,
                    size = 0L,
                    lastModified = if (isDirectChild) (doc?.lastModified() ?: 0L) else 0L,
                    mimeType = "inode/directory",
                    extension = "",
                    isHidden = immediateChild.startsWith("."),
                    childCount = 0
                )
            )
        }
        return results
    }

    private fun treeUriToFilePath(treeUri: Uri): String? {
        return try {
            if (treeUri.authority != EXTERNAL_STORAGE_AUTHORITY) return null
            val docId = DocumentsContract.getTreeDocumentId(treeUri) ?: return null
            val colonIdx = docId.indexOf(':')
            if (colonIdx == -1) return null
            val volume = docId.substring(0, colonIdx)
            val rel = docId.substring(colonIdx + 1).trimStart('/')
            val root = if (volume.equals("primary", ignoreCase = true)) {
                Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
            } else {
                "/storage/$volume"
            }
            if (rel.isEmpty()) root else "$root/$rel"
        } catch (_: Throwable) {
            null
        }
    }

    private fun copyFileIntoDocumentParent(
        context: Context,
        source: File,
        destParent: DocumentFile,
        destName: String
    ): Boolean {
        return try {
            if (source.isDirectory) {
                val targetDir = destParent.findFile(destName)?.takeIf { it.isDirectory }
                    ?: destParent.createDirectory(destName)
                    ?: return false
                var allOk = true
                source.listFiles()?.forEach { child ->
                    if (!copyFileIntoDocumentParent(context, child, targetDir, child.name)) {
                        allOk = false
                    }
                }
                allOk
            } else {
                val mime = resolveMimeType(destName)
                destParent.findFile(destName)?.delete()
                val targetFile = destParent.createFile(mime, destName) ?: return false
                context.contentResolver.openOutputStream(targetFile.uri, "wt")?.use { output ->
                    source.inputStream().use { input ->
                        input.copyTo(output)
                    }
                } ?: return false
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun copyDocumentToLocalFile(
        context: Context,
        sourceDoc: DocumentFile,
        destFile: File
    ): Boolean {
        return try {
            if (sourceDoc.isDirectory) {
                destFile.mkdirs()
                var allOk = true
                sourceDoc.listFiles().forEach { child ->
                    val name = child.name ?: return@forEach
                    if (!copyDocumentToLocalFile(context, child, File(destFile, name))) {
                        allOk = false
                    }
                }
                allOk
            } else {
                destFile.parentFile?.mkdirs()
                context.contentResolver.openInputStream(sourceDoc.uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return false
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun copyDocumentIntoParent(
        context: Context,
        sourceDoc: DocumentFile,
        destParent: DocumentFile,
        destName: String
    ): Boolean {
        return try {
            if (sourceDoc.isDirectory) {
                val targetDir = destParent.findFile(destName)?.takeIf { it.isDirectory }
                    ?: destParent.createDirectory(destName)
                    ?: return false
                var allOk = true
                sourceDoc.listFiles().forEach { child ->
                    val name = child.name ?: return@forEach
                    if (!copyDocumentIntoParent(context, child, targetDir, name)) {
                        allOk = false
                    }
                }
                allOk
            } else {
                val mime = sourceDoc.type ?: resolveMimeType(destName)
                destParent.findFile(destName)?.delete()
                val targetFile = destParent.createFile(mime, destName) ?: return false
                context.contentResolver.openInputStream(sourceDoc.uri)?.use { input ->
                    context.contentResolver.openOutputStream(targetFile.uri, "wt")?.use { output ->
                        input.copyTo(output)
                    }
                } ?: return false
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolveMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isEmpty()) return "application/octet-stream"
        return when (ext) {
            "apk", "apks", "xapk" -> "application/vnd.android.package-archive"
            "md", "log", "json", "xml", "yml", "yaml" -> "text/plain"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }
}
