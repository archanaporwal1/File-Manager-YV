package `in`.filemanager.yourview.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import `in`.filemanager.yourview.data.FileItem
import `in`.filemanager.yourview.storage.SafStorageHelper
import java.io.File

@Composable
fun FileThumbnail(
    item: FileItem,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val context = LocalContext.current
    val (icon, tint) = remember(item.path, item.isDirectory, item.extension, item.isHidden) {
        FileUtils.iconForFile(item)
    }
    val modelData = remember(item.path) {
        if (!FileUtils.isVisualMedia(item)) {
            null
        } else if (SafStorageHelper.requiresSafOnCurrentSdk(item.path)) {
            SafStorageHelper.getDocumentUri(context, item.path)
        } else {
            File(item.path)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = item.name,
            tint = tint,
            modifier = Modifier.size(size * 0.56f)
        )
        if (modelData != null) {
            val isVideo = item.mimeType.startsWith("video/") ||
                item.extension in setOf("mp4", "mkv", "webm", "mov", "3gp", "m4v")
            val request = remember(modelData, isVideo) {
                ImageRequest.Builder(context)
                    .data(modelData)
                    .crossfade(true)
                    .apply {
                        if (isVideo) {
                            decoderFactory(VideoFrameDecoder.Factory())
                        }
                    }
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
fun HiddenFileBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Text(
            text = "Hidden",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
