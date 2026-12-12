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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import `in`.filemanager.yourview.data.CategorySummary
import `in`.filemanager.yourview.data.FileCategory
import `in`.filemanager.yourview.data.FileItem
import `in`.filemanager.yourview.data.StorageVolumeInfo
import `in`.filemanager.yourview.storage.SafStorageHelper
import `in`.filemanager.yourview.ui.components.FileUtils
import `in`.filemanager.yourview.viewmodel.FileManagerViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun HomeScreen(
    viewModel: FileManagerViewModel,
    onOpenExplorer: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSafeFolder: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenStarred: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onRequestPermissionScreen: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val storageVolumes by viewModel.storageVolumes.collectAsStateWithLifecycle()
    val categorySummaries by viewModel.categorySummaries.collectAsStateWithLifecycle()
    val recentFiles by viewModel.recentFiles.collectAsStateWithLifecycle()
    val showHiddenFiles by viewModel.showHiddenFiles.collectAsStateWithLifecycle()
    val androidDataUnlocked by viewModel.androidDataUnlocked.collectAsStateWithLifecycle()
    val androidObbUnlocked by viewModel.androidObbUnlocked.collectAsStateWithLifecycle()
    val starredPaths by viewModel.starredPaths.collectAsStateWithLifecycle()
    val trashTotalBytes by viewModel.trashTotalBytes.collectAsStateWithLifecycle()
    val storageAnalysis by viewModel.storageAnalysis.collectAsStateWithLifecycle()
    val darkThemeOverride by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = darkThemeOverride ?: systemDark

    var showCollectionsMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!FileUtils.hasAllFilesAccess(context)) {
            onRequestPermissionScreen()
        } else {
            viewModel.refreshDashboard()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_fg_logo),
                            contentDescription = "FileManager-YV Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "FileManager-YV",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val cleanSubtitle = storageAnalysis?.let {
                        "${FileUtils.formatFileSize(it.reclaimableDuplicateBytes)} reclaimable"
                    } ?: "0 B saved"

                    DrawerMenuRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Clean",
                        subtitle = cleanSubtitle,
                        testTag = "drawer_clean",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenStorageAnalyzer()
                        }
                    )

                    DrawerMenuRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Trash",
                        subtitle = FileUtils.formatFileSize(trashTotalBytes),
                        testTag = "drawer_trash",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenTrash()
                        }
                    )

                    DrawerMenuRow(
                        icon = Icons.Rounded.StarOutline,
                        title = "Starred",
                        subtitle = "${starredPaths.size} items",
                        testTag = "drawer_starred",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenStarred()
                        }
                    )

                    DrawerMenuRow(
                        icon = Icons.Rounded.Settings,
                        title = "Settings",
                        subtitle = null,
                        testTag = "drawer_settings",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenSettings()
                        }
                    )

                    DrawerMenuRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = "Help & feedback",
                        subtitle = null,
                        testTag = "drawer_help",
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenHelp()
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleTheme(isDark) }
                            .padding(horizontal = 28.dp, vertical = 10.dp)
                            .testTag("drawer_theme_toggle"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Dark Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = isDark,
                            onCheckedChange = { viewModel.setThemeMode(it) }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))

                    TextButton(
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenPrivacyPolicy()
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_privacy_policy")
                    ) {
                        Text(
                            text = "Privacy Policy",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenTermsOfService()
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("drawer_terms_of_service")
                    ) {
                        Text(
                            text = "Terms of Service",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing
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
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 10.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    // Floating Search Pill Header with Dark/Light Theme Toggle
                    item {
                        TopSearchPillBar(
                            isDark = isDark,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onSearchClick = onOpenSearch,
                            onToggleTheme = { viewModel.toggleTheme(isDark) }
                        )
                    }

                    // Recents Carousel
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recents",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                TextButton(
                                    onClick = { onOpenExplorer(viewModel.getInternalStoragePath()) },
                                    modifier = Modifier.testTag("recents_see_all_button")
                                ) {
                                    Text(
                                        text = "See all",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (recentFiles.isEmpty()) {
                                    item {
                                        EmptyRecentCard(
                                            onClick = { onOpenExplorer(viewModel.getInternalStoragePath()) }
                                        )
                                    }
                                } else {
                                    items(recentFiles, key = { it.path }) { file ->
                                        RecentPreviewCard(
                                            item = file,
                                            isStarred = file.path in starredPaths,
                                            onOpen = {
                                                viewModel.prepareOpenFile(file) { uri, mime ->
                                                    if (uri != null) {
                                                        FileUtils.launchViewIntent(context, uri, mime)
                                                    }
                                                }
                                            },
                                            onToggleStar = { viewModel.toggleStar(file.path) },
                                            onMoveToTrash = { viewModel.moveFileToTrash(file) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Categories 2-Column Grid matching Screenshot 1
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Categories",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium
                            )
                            val categories = listOf(
                                CategoryTileUi(FileCategory.DOWNLOADS, "Downloads", Icons.Rounded.Download, AmberAccent),
                                CategoryTileUi(FileCategory.IMAGES, "Images", Icons.Rounded.Image, SkyAccent),
                                CategoryTileUi(FileCategory.VIDEOS, "Videos", Icons.Rounded.VideoLibrary, RoseAccent),
                                CategoryTileUi(FileCategory.AUDIO, "Audio", Icons.Rounded.AudioFile, VioletAccent),
                                CategoryTileUi(FileCategory.DOCUMENTS, "Documents", Icons.Rounded.Description, TealAccent),
                                CategoryTileUi(FileCategory.APKS, "Apps", Icons.Rounded.Apps, EmeraldAccent)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                categories.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { cat ->
                                            val summary = categorySummaries[cat.category] ?: CategorySummary()
                                            CategoryWideTile(
                                                model = cat,
                                                summary = summary,
                                                onClick = { onOpenCategory(cat.category) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Collections Section (Starred & Safe Folder)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Collections",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Box {
                                    IconButton(onClick = { showCollectionsMenu = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Collections options")
                                    }
                                    DropdownMenu(
                                        expanded = showCollectionsMenu,
                                        onDismissRequest = { showCollectionsMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(if (showHiddenFiles) "Hide dot-files" else "Show hidden dot-files")
                                            },
                                            onClick = {
                                                showCollectionsMenu = false
                                                viewModel.toggleHiddenFiles()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (isDark) "Switch to Light Mode" else "Switch to Dark Mode") },
                                            onClick = {
                                                showCollectionsMenu = false
                                                viewModel.toggleTheme(isDark)
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CollectionCard(
                                    icon = Icons.Rounded.StarOutline,
                                    title = "Starred",
                                    subtitle = "${starredPaths.size} items",
                                    testTag = "collection_starred",
                                    onClick = onOpenStarred,
                                    modifier = Modifier.weight(1f)
                                )
                                CollectionCard(
                                    icon = Icons.Rounded.Lock,
                                    title = "Safe folder",
                                    subtitle = "Private vault",
                                    testTag = "shortcut_safe_folder",
                                    onClick = onOpenSafeFolder,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // All Storage Section + Android/data, obb, Hidden Folders shortcuts
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "All storage",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Medium
                            )

                            val volumesToShow = if (storageVolumes.isEmpty()) {
                                listOf(
                                    StorageVolumeInfo(
                                        id = "internal",
                                        label = "Internal storage",
                                        path = viewModel.getInternalStoragePath(),
                                        totalBytes = 0L,
                                        freeBytes = 0L,
                                        usedBytes = 0L,
                                        isRemovable = false
                                    )
                                )
                            } else {
                                storageVolumes
                            }

                            volumesToShow.forEach { volume ->
                                CompactStorageTile(
                                    volume = volume,
                                    onClick = { onOpenExplorer(volume.path) }
                                )
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    QuickAccessChip(
                                        label = "Android/data",
                                        icon = if (androidDataUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Android,
                                        accentColor = if (androidDataUnlocked) EmeraldAccent else MaterialTheme.colorScheme.primary,
                                        testTag = "shortcut_android_data",
                                        onClick = { onOpenExplorer(viewModel.getAndroidDataPath()) }
                                    )
                                }
                                item {
                                    QuickAccessChip(
                                        label = "Android/obb",
                                        icon = if (androidObbUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Extension,
                                        accentColor = if (androidObbUnlocked) EmeraldAccent else TealAccent,
                                        testTag = "shortcut_android_obb",
                                        onClick = { onOpenExplorer(viewModel.getAndroidObbPath()) }
                                    )
                                }
                                item {
                                    QuickAccessChip(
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
                            }
                        }
                    }
                }

                // Centered Floating Action Pill Dock matching Screenshot 1
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenStorageAnalyzer,
                            modifier = Modifier.testTag("shortcut_storage_analyzer")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Clean & Analyze Storage",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        IconButton(
                            onClick = { onOpenExplorer(viewModel.getInternalStoragePath()) },
                            modifier = Modifier.testTag("browse_internal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = "Browse Internal Storage",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    testTag: String,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = { Icon(imageVector = icon, contentDescription = null) },
        label = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        selected = false,
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .testTag(testTag)
    )
}

@Composable
private fun TopSearchPillBar(
    isDark: Boolean,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onToggleTheme: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onSearchClick)
            .testTag("home_search_bar"),
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.testTag("home_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open navigation menu"
                )
            }
            Text(
                text = "Search files...",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
            )
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("home_theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier.testTag("home_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search files"
                )
            }
        }
    }
}

@Composable
private fun RecentPreviewCard(
    item: FileItem,
    isStarred: Boolean,
    onOpen: () -> Unit,
    onToggleStar: () -> Unit,
    onMoveToTrash: () -> Unit
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    val (icon, tint) = remember(item.path, item.extension) { FileUtils.iconForFile(item) }
    val isVisual = remember(item.path) { FileUtils.isVisualMedia(item) }

    Card(
        modifier = Modifier
            .width(148.dp)
            .height(198.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .testTag("recent_file_${item.name}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isVisual) {
                val modelData = remember(item.path) {
                    if (SafStorageHelper.requiresSafOnCurrentSdk(item.path)) {
                        SafStorageHelper.getDocumentUri(context, item.path)
                    } else {
                        File(item.path)
                    }
                }
                val isVideo = item.mimeType.startsWith("video/") ||
                    item.extension in setOf("mp4", "mkv", "webm", "mov", "3gp", "m4v")
                val request = remember(modelData, isVideo) {
                    ImageRequest.Builder(context)
                        .data(modelData)
                        .crossfade(true)
                        .apply {
                            if (isVideo) decoderFactory(VideoFrameDecoder.Factory())
                        }
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.name,
                        tint = tint,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            // Bottom gradient scrim with file name & details
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.extension.uppercase().ifBlank { "FILE" }} • ${FileUtils.formatFileSize(item.size)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }

            // Top-right Overflow Menu Pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    modifier = Modifier.size(30.dp)
                ) {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Recent file options",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Open") },
                        onClick = {
                            showMenu = false
                            onOpen()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isStarred) "Unstar" else "Add to Starred") },
                        onClick = {
                            showMenu = false
                            onToggleStar()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move to Trash") },
                        onClick = {
                            showMenu = false
                            onMoveToTrash()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyRecentCard(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(220.dp)
            .height(198.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "There's nothing here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class CategoryTileUi(
    val category: FileCategory,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun CategoryWideTile(
    model: CategoryTileUi,
    summary: CategorySummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("category_tile_${model.category.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = model.icon,
                contentDescription = model.label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = FileUtils.formatFileSize(summary.totalBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CollectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CompactStorageTile(
    volume: StorageVolumeInfo,
    onClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = volume.usedFraction,
        label = "storage_progress"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(if (volume.isRemovable) "browse_sd_button" else "storage_card_internal"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (volume.isRemovable) Icons.Rounded.SdStorage else Icons.Rounded.PhoneAndroid,
                    contentDescription = volume.label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = volume.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${FileUtils.formatFileSize(volume.freeBytes)} free",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${(volume.usedFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp)),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun QuickAccessChip(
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
            .height(44.dp)
            .testTag(testTag)
    )
}
