package `in`.filemanager.yourview.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import `in`.filemanager.yourview.data.FileCategory
import `in`.filemanager.yourview.data.FileItem
import `in`.filemanager.yourview.data.StorageVolumeInfo
import `in`.filemanager.yourview.ui.components.FileThumbnail
import `in`.filemanager.yourview.ui.components.FileUtils
import `in`.filemanager.yourview.ui.components.HiddenFileBadge
import `in`.filemanager.yourview.viewmodel.FileManagerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: FileManagerViewModel,
    onOpenExplorer: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSafeFolder: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onRequestPermissionScreen: () -> Unit
) {
    val context = LocalContext.current
    val storageVolumes by viewModel.storageVolumes.collectAsStateWithLifecycle()
    val categoryCounts by viewModel.categoryCounts.collectAsStateWithLifecycle()
    val recentFiles by viewModel.recentFiles.collectAsStateWithLifecycle()
    val showHiddenFiles by viewModel.showHiddenFiles.collectAsStateWithLifecycle()
    val androidDataUnlocked by viewModel.androidDataUnlocked.collectAsStateWithLifecycle()
    val androidObbUnlocked by viewModel.androidObbUnlocked.collectAsStateWithLifecycle()
    val darkThemeOverride by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = darkThemeOverride ?: systemDark

    LaunchedEffect(Unit) {
        if (!FileUtils.hasAllFilesAccess(context)) {
            onRequestPermissionScreen()
        } else {
            viewModel.refreshDashboard()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_yv_gold_1797088215960),
                            contentDescription = "FileManager-YV Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "FileManager-YV",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search files"
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleHiddenFiles() },
                        modifier = Modifier.testTag("home_hidden_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (showHiddenFiles) {
                                Icons.Rounded.Visibility
                            } else {
                                Icons.Rounded.VisibilityOff
                            },
                            contentDescription = if (showHiddenFiles) {
                                "Hide dot-files"
                            } else {
                                "Show hidden dot-files"
                            },
                            tint = if (showHiddenFiles) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleTheme(isDark) },
                        modifier = Modifier.testTag("home_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isDark) "Switch to light mode" else "Switch to dark mode"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (storageVolumes.isEmpty()) {
                            StorageOverviewCard(
                                volume = StorageVolumeInfo(
                                    id = "internal",
                                    label = "Internal Storage",
                                    path = viewModel.getInternalStoragePath(),
                                    totalBytes = 0L,
                                    freeBytes = 0L,
                                    usedBytes = 0L,
                                    isRemovable = false
                                ),
                                onBrowseClick = { onOpenExplorer(viewModel.getInternalStoragePath()) }
                            )
                        } else {
                            storageVolumes.forEach { volume ->
                                StorageOverviewCard(
                                    volume = volume,
                                    onBrowseClick = { onOpenExplorer(volume.path) }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Quick Shortcuts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                ShortcutChip(
                                    label = "Android/data",
                                    icon = if (androidDataUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Android,
                                    accentColor = if (androidDataUnlocked) EmeraldAccent else MaterialTheme.colorScheme.primary,
                                    testTag = "shortcut_android_data",
                                    onClick = { onOpenExplorer(viewModel.getAndroidDataPath()) }
                                )
                            }
                            item {
                                ShortcutChip(
                                    label = "Android/obb",
                                    icon = if (androidObbUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Extension,
                                    accentColor = if (androidObbUnlocked) EmeraldAccent else TealAccent,
                                    testTag = "shortcut_android_obb",
                                    onClick = { onOpenExplorer(viewModel.getAndroidObbPath()) }
                                )
                            }
                            item {
                                ShortcutChip(
                                    label = "Hidden Folders",
                                    icon = Icons.Rounded.FolderSpecial,
                                    accentColor = VioletAccent,
                                    testTag = "shortcut_hidden_folders",
                                    onClick = {
                                        if (!showHiddenFiles) viewModel.toggleHiddenFiles()
                                        onOpenExplorer(viewModel.getInternalStoragePath())
                                    }
                                )
                            }
                            item {
                                ShortcutChip(
                                    label = "Storage Analyzer",
                                    icon = Icons.Rounded.PieChart,
                                    accentColor = AmberAccent,
                                    testTag = "shortcut_storage_analyzer",
                                    onClick = onOpenStorageAnalyzer
                                )
                            }
                            item {
                                ShortcutChip(
                                    label = "Safe Folder",
                                    icon = Icons.Rounded.Shield,
                                    accentColor = RoseAccent,
                                    testTag = "shortcut_safe_folder",
                                    onClick = onOpenSafeFolder
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Categories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val categories = listOf(
                            CategoryUiModel(FileCategory.IMAGES, Icons.Rounded.Image, SkyAccent),
                            CategoryUiModel(FileCategory.VIDEOS, Icons.Rounded.VideoLibrary, RoseAccent),
                            CategoryUiModel(FileCategory.AUDIO, Icons.Rounded.AudioFile, VioletAccent),
                            CategoryUiModel(FileCategory.DOCUMENTS, Icons.Rounded.Description, TealAccent),
                            CategoryUiModel(FileCategory.DOWNLOADS, Icons.Rounded.Download, AmberAccent),
                            CategoryUiModel(FileCategory.APKS, Icons.Rounded.Android, EmeraldAccent)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            categories.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { cat ->
                                        CategoryGridTile(
                                            model = cat,
                                            count = categoryCounts[cat.category] ?: 0,
                                            onClick = { onOpenCategory(cat.category) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Files",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (showHiddenFiles) "Including hidden" else "Hidden off",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (recentFiles.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "No recent files indexed yet. Tap Browse Internal Storage to explore.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(recentFiles, key = { it.path }) { file ->
                        RecentFileRow(
                            item = file,
                            onClick = {
                                viewModel.prepareOpenFile(file) { uri, mime ->
                                    if (uri != null) {
                                        FileUtils.launchViewIntent(context, uri, mime)
                                    }
                                }
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun StorageOverviewCard(
    volume: StorageVolumeInfo,
    onBrowseClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = volume.usedFraction,
        label = "storage_progress"
    )
    val gradientColors = if (volume.isRemovable) {
        listOf(Color(0xFF065F46), Color(0xFF0D9488))
    } else {
        listOf(Color(0xFF0F296B), Color(0xFF155EEF))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (volume.isRemovable) {
                                    Icons.Rounded.SdStorage
                                } else {
                                    Icons.Rounded.PhoneAndroid
                                },
                                contentDescription = volume.label,
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = volume.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${FileUtils.formatFileSize(volume.freeBytes)} free",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${(volume.usedFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = Color(0xFF5EEAD4),
                    trackColor = Color.White.copy(alpha = 0.22f),
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${FileUtils.formatFileSize(volume.usedBytes)} / ${FileUtils.formatFileSize(volume.totalBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Button(
                        onClick = onBrowseClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag(if (volume.isRemovable) "browse_sd_button" else "browse_internal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (volume.isRemovable) "Browse SD Card" else "Browse Internal Storage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutChip(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
    )
}

private data class CategoryUiModel(
    val category: FileCategory,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun CategoryGridTile(
    model: CategoryUiModel,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("category_tile_${model.category.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(model.accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = model.icon,
                    contentDescription = model.category.displayName,
                    tint = model.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = model.category.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$count items",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecentFileRow(
    item: FileItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("recent_file_${item.name}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileThumbnail(item = item, size = 46.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isHidden) {
                        HiddenFileBadge()
                    }
                }
                Text(
                    text = "${FileUtils.formatFileSize(item.size)} • ${FileUtils.formatDate(item.lastModified)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
