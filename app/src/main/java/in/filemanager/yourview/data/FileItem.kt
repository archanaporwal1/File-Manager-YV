package `in`.filemanager.yourview.data

data class FileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val mimeType: String,
    val extension: String,
    val isHidden: Boolean = name.startsWith("."),
    val childCount: Int = 0
)

data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val path: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val isRemovable: Boolean
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
}

enum class FileCategory(val displayName: String) {
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCUMENTS("Documents"),
    DOWNLOADS("Downloads"),
    APKS("APKs")
}

data class CategorySummary(
    val count: Int = 0,
    val totalBytes: Long = 0L
)

enum class AnalysisBucket(val label: String) {
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCUMENTS("Documents"),
    APKS_ARCHIVES("APKs & Archives"),
    HIDDEN("Hidden Files"),
    OTHER("Other")
}

data class DuplicateGroup(
    val sha256: String,
    val fileSize: Long,
    val files: List<FileItem>
) {
    val wastedBytes: Long
        get() = if (files.size > 1) fileSize * (files.size - 1) else 0L
}

data class StorageAnalysisResult(
    val totalScannedBytes: Long,
    val totalFileCount: Int,
    val bucketBytes: Map<AnalysisBucket, Long>,
    val bucketCounts: Map<AnalysisBucket, Int>,
    val largeFiles: List<FileItem>,
    val duplicateGroups: List<DuplicateGroup>
) {
    val reclaimableDuplicateBytes: Long
        get() = duplicateGroups.sumOf { it.wastedBytes }
}

data class FileDetailsInfo(
    val item: FileItem,
    val md5: String,
    val sha256: String,
    val canRead: Boolean,
    val canWrite: Boolean,
    val isSafBacked: Boolean
)

data class BreadcrumbItem(
    val label: String,
    val path: String
)

enum class ViewMode {
    LIST,
    GRID
}

enum class SortOrder(val label: String) {
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    SIZE_DESC("Largest First"),
    DATE_DESC("Newest First")
}

enum class ClipboardAction {
    COPY,
    MOVE
}

data class ClipboardState(
    val items: List<FileItem> = emptyList(),
    val action: ClipboardAction = ClipboardAction.COPY
) {
    val isActive: Boolean get() = items.isNotEmpty()
}
