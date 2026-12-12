package `in`.filemanager.yourview.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import `in`.filemanager.yourview.data.FileItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FileUtils {

    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val readGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val writeGranted = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            readGranted && writeGranted
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
            .coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups == 0) {
            "$bytes B"
        } else {
            String.format(Locale.getDefault(), "%.1f %s", value, units[digitGroups])
        }
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun isVisualMedia(item: FileItem): Boolean {
        if (item.isDirectory) return false
        return item.mimeType.startsWith("image/") ||
            item.mimeType.startsWith("video/") ||
            item.extension in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "mp4", "mkv", "webm", "mov")
    }

    fun iconForFile(item: FileItem): Pair<ImageVector, Color> {
        if (item.isDirectory) {
            return if (item.isHidden) {
                Icons.Rounded.Folder to VioletAccent
            } else {
                Icons.Rounded.Folder to AmberAccent
            }
        }
        return when (item.extension.lowercase(Locale.ROOT)) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "svg" ->
                Icons.Rounded.Image to SkyAccent
            "mp4", "mkv", "webm", "avi", "mov", "3gp", "m4v" ->
                Icons.Rounded.VideoFile to RoseAccent
            "mp3", "wav", "ogg", "flac", "aac", "m4a", "opus" ->
                Icons.Rounded.AudioFile to VioletAccent
            "pdf" ->
                Icons.Rounded.PictureAsPdf to RoseAccent
            "zip", "rar", "7z", "tar", "gz", "bz2" ->
                Icons.Rounded.FolderZip to AmberAccent
            "apk", "apks", "xapk" ->
                Icons.Rounded.Android to EmeraldAccent
            "json", "xml", "kt", "java", "py", "js", "ts", "html", "css", "sh", "yaml", "yml" ->
                Icons.Rounded.Code to TealAccent
            "txt", "md", "doc", "docx", "rtf", "csv", "xls", "xlsx", "ppt", "pptx" ->
                Icons.Rounded.Description to SkyAccent
            "obb", "bin", "iso" ->
                Icons.Rounded.Archive to TealAccent
            else ->
                Icons.Rounded.InsertDriveFile to Color(0xFF64748B)
        }
    }

    fun launchViewIntent(context: Context, uri: Uri, mimeType: String) {
        val resolvedMime = if (mimeType.isBlank() || mimeType == "inode/directory") "*/*" else mimeType
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Open with"))
        } catch (_: Throwable) {
            Toast.makeText(context, "No compatible app found to open this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchShareIntent(context: Context, uris: List<Uri>, mimeType: String) {
        if (uris.isEmpty()) return
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType.ifBlank { "*/*" }
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share via"))
        } catch (_: Throwable) {
            Toast.makeText(context, "Unable to share selected files", Toast.LENGTH_SHORT).show()
        }
    }
}
