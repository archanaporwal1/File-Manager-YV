package `in`.filemanager.yourview.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import `in`.filemanager.yourview.data.AnalysisBucket
import `in`.filemanager.yourview.data.DuplicateGroup
import `in`.filemanager.yourview.data.FileItem
import `in`.filemanager.yourview.ui.components.FileThumbnail
import `in`.filemanager.yourview.ui.components.FileUtils
import `in`.filemanager.yourview.viewmodel.FileManagerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageAnalyzerScreen(
    viewModel: FileManagerViewModel,
    onNavigateBack: () -> Unit
) {
    val analysis by viewModel.storageAnalysis.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzingStorage.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<List<FileItem>?>(null) }

    LaunchedEffect(Unit) {
        if (analysis == null) {
            viewModel.runStorageAnalysis()
        }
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

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("analyzer_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Storage Analyzer") },
                actions = {
                    IconButton(
                        onClick = { viewModel.runStorageAnalysis() },
                        enabled = !isAnalyzing,
                        modifier = Modifier.testTag("analyzer_rescan_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan storage")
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
            if (isAnalyzing) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Scanning storage & computing SHA-256 duplicates...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (analysis == null) {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    Button(onClick = { viewModel.runStorageAnalysis() }) {
                        Text("Analyze Storage")
                    }
                }
            } else {
                val result = analysis!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Breakdown") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Large (${result.largeFiles.size})") }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("Duplicates (${result.duplicateGroups.size})") }
                        )
                    }

                    when (selectedTab) {
                        0 -> BreakdownTab(result.totalScannedBytes, result.totalFileCount, result.bucketBytes, result.bucketCounts)
                        1 -> LargeFilesTab(
                            largeFiles = result.largeFiles,
                            onDelete = { pendingDelete = listOf(it) }
                        )
                        2 -> DuplicatesTab(
                            groups = result.duplicateGroups,
                            reclaimableBytes = result.reclaimableDuplicateBytes,
                            onCleanGroup = { group ->
                                pendingDelete = group.files.drop(1)
                            }
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { itemsToDelete ->
        val totalSize = itemsToDelete.sumOf { it.size }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${itemsToDelete.size} file(s)?") },
            text = {
                Text("This will free ${FileUtils.formatFileSize(totalSize)} permanently.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAnalyzedFiles(itemsToDelete)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BreakdownTab(
    totalBytes: Long,
    totalCount: Int,
    bucketBytes: Map<AnalysisBucket, Long>,
    bucketCounts: Map<AnalysisBucket, Int>
) {
    val buckets = AnalysisBucket.entries.sortedByDescending { bucketBytes[it] ?: 0L }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = FileUtils.formatFileSize(totalBytes),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$totalCount files scanned",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Proportional Segmented Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        if (totalBytes > 0L) {
                            buckets.forEach { bucket ->
                                val bytes = bucketBytes[bucket] ?: 0L
                                val fraction = (bytes.toFloat() / totalBytes.toFloat()).coerceAtLeast(0f)
                                if (fraction > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(fraction)
                                            .fillMaxHeight()
                                            .background(bucketColor(bucket))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        items(buckets) { bucket ->
            val bytes = bucketBytes[bucket] ?: 0L
            val count = bucketCounts[bucket] ?: 0
            val pct = if (totalBytes > 0L) ((bytes * 100.0) / totalBytes).toInt() else 0
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(bucketColor(bucket))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bucket.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "$count files • $pct%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = FileUtils.formatFileSize(bytes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LargeFilesTab(
    largeFiles: List<FileItem>,
    onDelete: (FileItem) -> Unit
) {
    if (largeFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "No files larger than 10 MB found.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(largeFiles, key = { it.path }) { item ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FileThumbnail(item = item, size = 44.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${FileUtils.formatFileSize(item.size)} • ${item.path}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onDelete(item) }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete large file",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicatesTab(
    groups: List<DuplicateGroup>,
    reclaimableBytes: Long,
    onCleanGroup: (DuplicateGroup) -> Unit
) {
    if (groups.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Zero duplicate files detected.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${FileUtils.formatFileSize(reclaimableBytes)} reclaimable across ${groups.size} duplicate set(s)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
        items(groups, key = { it.sha256 }) { group ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${group.files.size} identical copies (${FileUtils.formatFileSize(group.fileSize)} each)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "SHA-256: ${group.sha256.take(16)}...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { onCleanGroup(group) }) {
                            Text("Keep 1, Clean ${group.files.size - 1}")
                        }
                    }
                    group.files.forEachIndexed { idx, file ->
                        Text(
                            text = "${if (idx == 0) "[Keep] " else "[Dup]  "}${file.path}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (idx == 0) {
                                EmeraldAccent
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun bucketColor(bucket: AnalysisBucket): Color = when (bucket) {
    AnalysisBucket.IMAGES -> SkyAccent
    AnalysisBucket.VIDEOS -> RoseAccent
    AnalysisBucket.AUDIO -> VioletAccent
    AnalysisBucket.DOCUMENTS -> TealAccent
    AnalysisBucket.APKS_ARCHIVES -> AmberAccent
    AnalysisBucket.HIDDEN -> Color(0xFF6366F1)
    AnalysisBucket.OTHER -> Color(0xFF64748B)
}
