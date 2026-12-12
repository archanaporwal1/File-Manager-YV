package `in`.filemanager.yourview.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.theme.JetBrainsMonoFamily
import `in`.filemanager.yourview.data.ClipboardAction
import `in`.filemanager.yourview.data.FileDetailsInfo
import `in`.filemanager.yourview.data.FileItem
import `in`.filemanager.yourview.data.SortOrder
import `in`.filemanager.yourview.data.ViewMode
import `in`.filemanager.yourview.storage.ProtectedAccessStatus
import `in`.filemanager.yourview.storage.SafStorageHelper
import `in`.filemanager.yourview.ui.components.FileThumbnail
import `in`.filemanager.yourview.ui.components.FileUtils
import `in`.filemanager.yourview.ui.components.HiddenFileBadge
import `in`.filemanager.yourview.viewmodel.FileManagerViewModel
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerScreen(
    viewModel: FileManagerViewModel,
    onNavigateBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTextEditor: (FileItem) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentPath by viewModel.currentPath.collectAsStateWithLifecycle()
    val breadcrumbs by viewModel.breadcrumbs.collectAsStateWithLifecycle()
    val fileList by viewModel.fileList.collectAsStateWithLifecycle()
    val showHiddenFiles by viewModel.showHiddenFiles.collectAsStateWithLifecycle()
    val protectedAccessStatus by viewModel.protectedAccessStatus.collectAsStateWithLifecycle()
    val selectedItems by viewModel.selectedItems.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val clipboard by viewModel.clipboard.collectAsStateWithLifecycle()
    val moveDeletedToTrash by viewModel.moveDeletedToTrash.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val activeCategory by viewModel.activeCategory.collectAsStateWithLifecycle()
    val inspectedFileDetails by viewModel.inspectedFileDetails.collectAsStateWithLifecycle()
    val isComputingDetails by viewModel.isComputingDetails.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showBatchRenameDialog by remember { mutableStateOf(false) }
    var showZipDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSubfolderPickerDialog by remember { mutableStateOf(false) }
    var zipActionTarget by remember { mutableStateOf<FileItem?>(null) }
    var lightboxTarget by remember { mutableStateOf<FileItem?>(null) }

    val safTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        viewModel.onSafTreeGranted(treeUri)
    }

    val isMultiSelect = selectedItems.isNotEmpty()
    val isRestrictedDir = activeCategory == null && SafStorageHelper.requiresSafOnCurrentSdk(currentPath)
    val showAccessBanner = isRestrictedDir &&
        (protectedAccessStatus == ProtectedAccessStatus.NEEDS_PERMISSION ||
            protectedAccessStatus == ProtectedAccessStatus.SAF_PARTIAL)

    BackHandler {
        if (!viewModel.navigateUp()) {
            onNavigateBack()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshProtectedAccessStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearErrorMessage()
        }
    }

    val breadcrumbListState = rememberLazyListState()
    LaunchedEffect(breadcrumbs.size) {
        if (breadcrumbs.isNotEmpty()) {
            breadcrumbListState.animateScrollToItem(breadcrumbs.lastIndex)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isMultiSelect) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { viewModel.clearSelection() },
                            modifier = Modifier.testTag("clear_selection_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                        }
                    },
                    title = {
                        Text(
                            text = "${selectedItems.size} selected",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.selectAll() },
                            modifier = Modifier.testTag("select_all_button")
                        ) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
                        }
                    }
                )
            } else {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (!viewModel.navigateUp()) {
                                    onNavigateBack()
                                }
                            },
                            modifier = Modifier.testTag("explorer_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    title = {
                        Text(
                            text = activeCategory?.displayName
                                ?: breadcrumbs.lastOrNull()?.label
                                ?: "Explorer",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("explorer_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search")
                        }
                        IconButton(
                            onClick = { viewModel.toggleViewMode() },
                            modifier = Modifier.testTag("explorer_view_mode_button")
                        ) {
                            Icon(
                                imageVector = if (viewMode == ViewMode.LIST) {
                                    Icons.Rounded.GridView
                                } else {
                                    Icons.AutoMirrored.Rounded.ViewList
                                },
                                contentDescription = "Toggle list or grid view"
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier.testTag("explorer_sort_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort files")
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = order.label,
                                                fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                                color = if (order == sortOrder) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        },
                                        onClick = {
                                            viewModel.setSortOrder(order)
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { viewModel.toggleHiddenFiles() },
                            modifier = Modifier.testTag("explorer_hidden_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (showHiddenFiles) {
                                    Icons.Rounded.Visibility
                                } else {
                                    Icons.Rounded.VisibilityOff
                                },
                                contentDescription = "Toggle hidden files",
                                tint = if (showHiddenFiles) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            if (!isMultiSelect && activeCategory == null && !clipboard.isActive) {
                FloatingActionButton(
                    onClick = { showCreateFolderDialog = true },
                    modifier = Modifier.testTag("create_folder_fab")
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create folder")
                }
            }
        },
        bottomBar = {
            when {
                isMultiSelect -> {
                    MultiSelectActionBar(
                        singleSelection = selectedItems.size == 1,
                        multipleSelection = selectedItems.size > 1,
                        onCopy = { viewModel.startCopy() },
                        onMove = { viewModel.startMove() },
                        onDelete = { showDeleteConfirm = true },
                        onRename = { showRenameDialog = true },
                        onBatchRename = { showBatchRenameDialog = true },
                        onInspect = { viewModel.inspectSelectedFile() },
                        onStar = { viewModel.starSelected() },
                        onCompress = { showZipDialog = true },
                        onMoveToSafeFolder = { viewModel.moveSelectedToSafeFolder() },
                        onShare = {
                            viewModel.prepareShareSelected { uris, mime ->
                                FileUtils.launchShareIntent(context, uris, mime)
                            }
                        }
                    )
                }
                clipboard.isActive && activeCategory == null -> {
                    ClipboardStickyBar(
                        count = clipboard.items.size,
                        action = clipboard.action,
                        onPaste = { viewModel.pasteHere() },
                        onCancel = { viewModel.cancelClipboard() }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                if (activeCategory == null && breadcrumbs.isNotEmpty()) {
                    LazyRow(
                        state = breadcrumbListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(breadcrumbs) { index, crumb ->
                            val isLast = index == breadcrumbs.lastIndex
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isLast) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.navigateTo(crumb.path) }
                                    .testTag("breadcrumb_${crumb.label}")
                            ) {
                                Text(
                                    text = crumb.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isLast) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                            if (!isLast) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Built-in Android SAF Folder Access Banner (no 3rd-party apps required)
                AnimatedVisibility(visible = showAccessBanner) {
                    ProtectedFolderAccessBanner(
                        status = protectedAccessStatus,
                        isAndroid14Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                        onGrantFolderAccess = {
                            safTreeLauncher.launch(SafStorageHelper.buildInitialUriForPath(currentPath))
                        },
                        onGrantAppSubfolder = { showSubfolderPickerDialog = true },
                        onOpenSystemFiles = { SafStorageHelper.openSystemFilesApp(context) }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        fileList.isEmpty() -> {
                            EmptyDirectoryPlaceholder(
                                isRestrictedAndLocked = isRestrictedDir &&
                                    protectedAccessStatus == ProtectedAccessStatus.NEEDS_PERMISSION,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        viewMode == ViewMode.LIST -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(fileList, key = { it.path }) { item ->
                                    val selected = item.path in selectedItems
                                    FileListRow(
                                        item = item,
                                        selected = selected,
                                        selectionMode = isMultiSelect,
                                        onTap = {
                                            handleFileTap(
                                                item = item,
                                                isMultiSelect = isMultiSelect,
                                                viewModel = viewModel,
                                                onZipTapped = { zipActionTarget = it },
                                                onTextTapped = onOpenTextEditor,
                                                onImageTapped = { lightboxTarget = it },
                                                onOpenFile = { target ->
                                                    viewModel.prepareOpenFile(target) { uri, mime ->
                                                        if (uri != null) {
                                                            FileUtils.launchViewIntent(context, uri, mime)
                                                        }
                                                    }
                                                }
                                            )
                                        },
                                        onLongPress = { viewModel.toggleSelection(item.path) }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(72.dp)) }
                            }
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 148.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(fileList, key = { it.path }) { item ->
                                    val selected = item.path in selectedItems
                                    FileGridCard(
                                        item = item,
                                        selected = selected,
                                        selectionMode = isMultiSelect,
                                        onTap = {
                                            handleFileTap(
                                                item = item,
                                                isMultiSelect = isMultiSelect,
                                                viewModel = viewModel,
                                                onZipTapped = { zipActionTarget = it },
                                                onTextTapped = onOpenTextEditor,
                                                onImageTapped = { lightboxTarget = it },
                                                onOpenFile = { target ->
                                                    viewModel.prepareOpenFile(target) { uri, mime ->
                                                        if (uri != null) {
                                                            FileUtils.launchViewIntent(context, uri, mime)
                                                        }
                                                    }
                                                }
                                            )
                                        },
                                        onLongPress = { viewModel.toggleSelection(item.path) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubfolderPickerDialog) {
        TextInputDialog(
            title = "Grant App Subfolder Access",
            label = "App package name (e.g. com.whatsapp)",
            initialValue = "",
            confirmLabel = "Open Picker",
            onDismiss = { showSubfolderPickerDialog = false },
            onConfirm = { pkg ->
                showSubfolderPickerDialog = false
                val baseDir = if (currentPath.contains("/Android/obb", ignoreCase = true)) {
                    viewModel.getAndroidObbPath()
                } else {
                    viewModel.getAndroidDataPath()
                }
                safTreeLauncher.launch(SafStorageHelper.buildInitialUriForSubfolder(baseDir, pkg))
            }
        )
    }

    if (showCreateFolderDialog) {
        TextInputDialog(
            title = "Create New Folder",
            label = "Folder name",
            initialValue = "",
            confirmLabel = "Create",
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name ->
                viewModel.createFolder(name)
                showCreateFolderDialog = false
            }
        )
    }

    if (showRenameDialog) {
        val currentName = fileList.firstOrNull { it.path in selectedItems }?.name.orEmpty()
        TextInputDialog(
            title = "Rename Item",
            label = "New name",
            initialValue = currentName,
            confirmLabel = "Rename",
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.renameSelected(newName)
                showRenameDialog = false
            }
        )
    }

    if (showZipDialog) {
        val defaultZip = "Archive_${System.currentTimeMillis() % 10000}.zip"
        TextInputDialog(
            title = "Compress to ZIP",
            label = "Archive filename",
            initialValue = defaultZip,
            confirmLabel = "Compress",
            onDismiss = { showZipDialog = false },
            onConfirm = { zipName ->
                viewModel.compressSelected(zipName)
                showZipDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    if (moveDeletedToTrash) {
                        "Move ${selectedItems.size} item(s) to Trash?"
                    } else {
                        "Delete ${selectedItems.size} item(s)?"
                    }
                )
            },
            text = {
                Text(
                    if (moveDeletedToTrash) {
                        "Items moved to Trash can be restored or permanently emptied later from the Trash screen."
                    } else {
                        "Selected files and folders will be permanently deleted."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteSelected()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (moveDeletedToTrash) "Move to Trash" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showBatchRenameDialog) {
        TextInputDialog(
            title = "Batch Rename (${selectedItems.size} items)",
            label = "Filename prefix (e.g. Photo)",
            initialValue = "Item",
            confirmLabel = "Rename All",
            onDismiss = { showBatchRenameDialog = false },
            onConfirm = { prefix ->
                viewModel.batchRenameSelected(prefix)
                showBatchRenameDialog = false
            }
        )
    }

    if (isComputingDetails || inspectedFileDetails != null) {
        FileInspectorDialog(
            isLoading = isComputingDetails,
            details = inspectedFileDetails,
            onDismiss = { viewModel.clearInspectedDetails() }
        )
    }

    lightboxTarget?.let { imgItem ->
        ImageLightboxDialog(
            item = imgItem,
            viewModel = viewModel,
            onDismiss = { lightboxTarget = null },
            onInspect = {
                lightboxTarget = null
                viewModel.inspectFile(imgItem)
            },
            onOpenExternal = {
                lightboxTarget = null
                viewModel.prepareOpenFile(imgItem) { uri, mime ->
                    if (uri != null) {
                        FileUtils.launchViewIntent(context, uri, mime)
                    }
                }
            }
        )
    }

    zipActionTarget?.let { zipItem ->
        AlertDialog(
            onDismissRequest = { zipActionTarget = null },
            title = { Text(zipItem.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = { Text("Would you like to extract this ZIP archive here or open it with another app?") },
            confirmButton = {
                Button(onClick = {
                    val target = zipItem
                    zipActionTarget = null
                    viewModel.extractZip(target)
                }) {
                    Text("Extract Here")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    val target = zipItem
                    zipActionTarget = null
                    viewModel.prepareOpenFile(target) { uri, mime ->
                        if (uri != null) {
                            FileUtils.launchViewIntent(context, uri, mime)
                        }
                    }
                }) {
                    Text("Open With")
                }
            }
        )
    }
}

private val TEXT_VIEWABLE_EXTENSIONS = setOf(
    "txt", "json", "xml", "log", "md", "kt", "java", "py", "js", "ts",
    "html", "css", "ini", "cfg", "yml", "yaml", "csv", "sh", "nomedia", "properties"
)

private val IMAGE_PREVIEW_EXTENSIONS = setOf(
    "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic"
)

private fun handleFileTap(
    item: FileItem,
    isMultiSelect: Boolean,
    viewModel: FileManagerViewModel,
    onZipTapped: (FileItem) -> Unit,
    onTextTapped: (FileItem) -> Unit,
    onImageTapped: (FileItem) -> Unit,
    onOpenFile: (FileItem) -> Unit
) {
    val ext = item.extension.lowercase(Locale.ROOT)
    when {
        isMultiSelect -> viewModel.toggleSelection(item.path)
        item.isDirectory -> viewModel.navigateTo(item.path)
        ext == "zip" -> onZipTapped(item)
        ext in TEXT_VIEWABLE_EXTENSIONS || item.mimeType.startsWith("text/") -> onTextTapped(item)
        ext in IMAGE_PREVIEW_EXTENSIONS || item.mimeType.startsWith("image/") -> onImageTapped(item)
        else -> onOpenFile(item)
    }
}

@Composable
private fun ProtectedFolderAccessBanner(
    status: ProtectedAccessStatus,
    isAndroid14Plus: Boolean,
    onGrantFolderAccess: () -> Unit,
    onGrantAppSubfolder: () -> Unit,
    onOpenSystemFiles: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("saf_unlock_banner"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (status == ProtectedAccessStatus.SAF_PARTIAL) {
                        "App Subfolders Granted"
                    } else {
                        "Protected Android Folder"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Text(
                text = if (isAndroid14Plus) {
                    "Android 14+ restricts selecting the top-level Android/data or Android/obb root. Tap \"Grant App Subfolder\" to unlock a specific app folder directly, or use the built-in folder picker."
                } else {
                    "Android 11+ requires one-time folder permission via the built-in system folder picker. Tap \"Grant Folder Access\" and select \"Use this folder\" — no extra apps needed."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onGrantFolderAccess,
                    modifier = Modifier.testTag("grant_saf_folder_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Grant Folder Access")
                }
                OutlinedButton(
                    onClick = onGrantAppSubfolder,
                    modifier = Modifier.testTag("grant_saf_subfolder_button")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("App Subfolder")
                }
                if (isAndroid14Plus) {
                    OutlinedButton(
                        onClick = onOpenSystemFiles,
                        modifier = Modifier.testTag("open_system_files_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("System Files")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
    item: FileItem,
    selected: Boolean,
    selectionMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.5.dp, borderColor, MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            )
            .testTag("file_row_${item.name}"),
        shape = MaterialTheme.shapes.medium,
        color = containerColor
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
                val subtitle = if (item.isDirectory) {
                    "${item.childCount} items • ${FileUtils.formatDate(item.lastModified)}"
                } else {
                    "${FileUtils.formatFileSize(item.size)} • ${FileUtils.formatDate(item.lastModified)}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectionMode) {
                Icon(
                    imageVector = if (selected) {
                        Icons.Rounded.CheckCircle
                    } else {
                        Icons.Rounded.RadioButtonUnchecked
                    },
                    contentDescription = if (selected) "Selected" else "Not selected",
                    tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridCard(
    item: FileItem,
    selected: Boolean,
    selectionMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.5.dp, borderColor, MaterialTheme.shapes.medium)
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            )
            .testTag("file_grid_${item.name}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FileThumbnail(item = item, size = 52.dp)
                Column(horizontalAlignment = Alignment.End) {
                    if (selectionMode) {
                        Icon(
                            imageVector = if (selected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (item.isHidden) {
                        Spacer(modifier = Modifier.height(4.dp))
                        HiddenFileBadge()
                    }
                }
            }
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.isDirectory) {
                    "${item.childCount} items"
                } else {
                    FileUtils.formatFileSize(item.size)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MultiSelectActionBar(
    singleSelection: Boolean,
    multipleSelection: Boolean,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onBatchRename: () -> Unit,
    onInspect: () -> Unit,
    onStar: () -> Unit,
    onCompress: () -> Unit,
    onMoveToSafeFolder: () -> Unit,
    onShare: () -> Unit
) {
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ActionBarButton(Icons.Rounded.ContentCopy, "Copy", onClick = onCopy)
            ActionBarButton(Icons.AutoMirrored.Rounded.DriveFileMove, "Move", onClick = onMove)
            ActionBarButton(Icons.Rounded.Delete, "Delete", onClick = onDelete)
            ActionBarButton(Icons.Rounded.Star, "Star", onClick = onStar)
            if (singleSelection) {
                ActionBarButton(Icons.Rounded.DriveFileRenameOutline, "Rename", onClick = onRename)
                ActionBarButton(Icons.Rounded.Fingerprint, "Inspect", onClick = onInspect)
            }
            if (multipleSelection) {
                ActionBarButton(Icons.Rounded.DriveFileRenameOutline, "Batch Rename", onClick = onBatchRename)
            }
            ActionBarButton(Icons.Rounded.FolderZip, "Compress", onClick = onCompress)
            ActionBarButton(Icons.Rounded.Shield, "Safe Vault", onClick = onMoveToSafeFolder)
            ActionBarButton(Icons.Rounded.Share, "Share", onClick = onShare)
        }
    }
}

@Composable
private fun ActionBarButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("action_${label.lowercase().replace(' ', '_')}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun ClipboardStickyBar(
    count: Int,
    action: ClipboardAction,
    onPaste: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${if (action == ClipboardAction.COPY) "Copy" else "Move"} $count item(s)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("clipboard_cancel_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onPaste,
                    modifier = Modifier.testTag("clipboard_paste_button")
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Paste Here")
                }
            }
        }
    }
}

@Composable
private fun EmptyDirectoryPlaceholder(
    isRestrictedAndLocked: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isRestrictedAndLocked) Icons.Rounded.Lock else Icons.Rounded.FolderOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Text(
            text = if (isRestrictedAndLocked) {
                "Folder permission needed"
            } else {
                "This folder is empty"
            },
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = if (isRestrictedAndLocked) {
                "Grant built-in folder access above to browse Android/data and Android/obb without any extra apps."
            } else {
                "Tap + to create a folder or paste items here."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
                enabled = value.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun FileInspectorDialog(
    isLoading: Boolean,
    details: FileDetailsInfo?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = details?.item?.name ?: "File Properties & Hashes",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            if (isLoading || details == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Calculating MD5 & SHA-256...")
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InspectorField("Location", details.item.path)
                    InspectorField(
                        "Size",
                        "${FileUtils.formatFileSize(details.item.size)} (${details.item.size} bytes)"
                    )
                    InspectorField(
                        "Modified",
                        FileUtils.formatDate(details.item.lastModified)
                    )
                    InspectorField(
                        "Access",
                        buildString {
                            append(if (details.canRead) "Readable" else "No Read")
                            append(" • ")
                            append(if (details.canWrite) "Writable" else "Read-Only")
                            append(if (details.isSafBacked) " (SAF)" else " (Direct)")
                        }
                    )
                    HashCopyRow(
                        label = "MD5",
                        hash = details.md5,
                        onCopy = { copyToClipboard(context, "MD5", details.md5) }
                    )
                    HashCopyRow(
                        label = "SHA-256",
                        hash = details.sha256,
                        onCopy = { copyToClipboard(context, "SHA-256", details.sha256) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun InspectorField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun HashCopyRow(
    label: String,
    hash: String,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = hash,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@Composable
private fun ImageLightboxDialog(
    item: FileItem,
    viewModel: FileManagerViewModel,
    onDismiss: () -> Unit,
    onInspect: () -> Unit,
    onOpenExternal: () -> Unit
) {
    var model by remember(item.path) { mutableStateOf<Any?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(item.path) {
        if (!SafStorageHelper.requiresSafOnCurrentSdk(item.path)) {
            model = File(item.path)
        } else {
            viewModel.prepareOpenFile(item) { uri, _ ->
                model = uri
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (model != null) {
                AsyncImage(
                    model = model,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    scale = if (scale > 1.1f) 1f else 2.5f
                                    offset = Offset.Zero
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = newScale
                                offset = if (newScale > 1f) {
                                    Offset(offset.x + pan.x, offset.y + pan.y)
                                } else {
                                    Offset.Zero
                                }
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = FileUtils.formatFileSize(item.size),
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(onClick = onInspect) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = "Inspect file", tint = Color.White)
                }
                IconButton(onClick = onOpenExternal) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open externally", tint = Color.White)
                }
            }
        }
    }
}

