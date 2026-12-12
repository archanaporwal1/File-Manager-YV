package `in`.filemanager.yourview.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.filemanager.yourview.data.BreadcrumbItem
import `in`.filemanager.yourview.data.CategorySummary
import `in`.filemanager.yourview.data.ClipboardAction
import `in`.filemanager.yourview.data.ClipboardState
import `in`.filemanager.yourview.data.FileCategory
import `in`.filemanager.yourview.data.FileDetailsInfo
import `in`.filemanager.yourview.data.FileItem
import `in`.filemanager.yourview.data.FileRepository
import `in`.filemanager.yourview.data.SortOrder
import `in`.filemanager.yourview.data.StorageAnalysisResult
import `in`.filemanager.yourview.data.StorageVolumeInfo
import `in`.filemanager.yourview.data.ViewMode
import `in`.filemanager.yourview.storage.ProtectedAccessStatus
import `in`.filemanager.yourview.storage.SafStorageHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class FileManagerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FileRepository(application.applicationContext)

    private val _currentPath = MutableStateFlow(repository.getInternalStoragePath())
    val currentPath: StateFlow<String> = _currentPath.asStateFlow()

    private val _breadcrumbs = MutableStateFlow<List<BreadcrumbItem>>(emptyList())
    val breadcrumbs: StateFlow<List<BreadcrumbItem>> = _breadcrumbs.asStateFlow()

    private val _fileList = MutableStateFlow<List<FileItem>>(emptyList())
    val fileList: StateFlow<List<FileItem>> = _fileList.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(repository.getShowHiddenFiles())
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    private val _protectedAccessStatus = MutableStateFlow(ProtectedAccessStatus.DIRECT_ACCESS)
    val protectedAccessStatus: StateFlow<ProtectedAccessStatus> = _protectedAccessStatus.asStateFlow()

    private val _androidDataUnlocked = MutableStateFlow(false)
    val androidDataUnlocked: StateFlow<Boolean> = _androidDataUnlocked.asStateFlow()

    private val _androidObbUnlocked = MutableStateFlow(false)
    val androidObbUnlocked: StateFlow<Boolean> = _androidObbUnlocked.asStateFlow()

    private val _selectedItems = MutableStateFlow<Set<String>>(emptySet())
    val selectedItems: StateFlow<Set<String>> = _selectedItems.asStateFlow()

    private val _viewMode = MutableStateFlow(repository.getViewMode())
    val viewMode: StateFlow<ViewMode> = _viewMode.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.NAME_ASC)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _clipboard = MutableStateFlow(ClipboardState())
    val clipboard: StateFlow<ClipboardState> = _clipboard.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _storageVolumes = MutableStateFlow<List<StorageVolumeInfo>>(emptyList())
    val storageVolumes: StateFlow<List<StorageVolumeInfo>> = _storageVolumes.asStateFlow()

    private val _categoryCounts = MutableStateFlow<Map<FileCategory, Int>>(emptyMap())
    val categoryCounts: StateFlow<Map<FileCategory, Int>> = _categoryCounts.asStateFlow()

    private val _categorySummaries = MutableStateFlow<Map<FileCategory, CategorySummary>>(emptyMap())
    val categorySummaries: StateFlow<Map<FileCategory, CategorySummary>> = _categorySummaries.asStateFlow()

    private val _recentFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val recentFiles: StateFlow<List<FileItem>> = _recentFiles.asStateFlow()

    private val _activeCategory = MutableStateFlow<FileCategory?>(null)
    val activeCategory: StateFlow<FileCategory?> = _activeCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchCategory = MutableStateFlow<FileCategory?>(null)
    val searchCategory: StateFlow<FileCategory?> = _searchCategory.asStateFlow()

    private val _searchIncludeHidden = MutableStateFlow(true)
    val searchIncludeHidden: StateFlow<Boolean> = _searchIncludeHidden.asStateFlow()

    private val _searchResults = MutableStateFlow<List<FileItem>>(emptyList())
    val searchResults: StateFlow<List<FileItem>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _safeFolderFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val safeFolderFiles: StateFlow<List<FileItem>> = _safeFolderFiles.asStateFlow()

    private val _isSafeFolderUnlocked = MutableStateFlow(false)
    val isSafeFolderUnlocked: StateFlow<Boolean> = _isSafeFolderUnlocked.asStateFlow()

    private val _starredPaths = MutableStateFlow(repository.getStarredPaths())
    val starredPaths: StateFlow<Set<String>> = _starredPaths.asStateFlow()

    private val _starredFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val starredFiles: StateFlow<List<FileItem>> = _starredFiles.asStateFlow()

    private val _trashFiles = MutableStateFlow<List<FileItem>>(emptyList())
    val trashFiles: StateFlow<List<FileItem>> = _trashFiles.asStateFlow()

    private val _trashTotalBytes = MutableStateFlow(0L)
    val trashTotalBytes: StateFlow<Long> = _trashTotalBytes.asStateFlow()

    private val _moveDeletedToTrash = MutableStateFlow(repository.getMoveDeletedToTrash())
    val moveDeletedToTrash: StateFlow<Boolean> = _moveDeletedToTrash.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(repository.getThemeMode())
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    private val _storageAnalysis = MutableStateFlow<StorageAnalysisResult?>(null)
    val storageAnalysis: StateFlow<StorageAnalysisResult?> = _storageAnalysis.asStateFlow()

    private val _isAnalyzingStorage = MutableStateFlow(false)
    val isAnalyzingStorage: StateFlow<Boolean> = _isAnalyzingStorage.asStateFlow()

    private val _inspectedFileDetails = MutableStateFlow<FileDetailsInfo?>(null)
    val inspectedFileDetails: StateFlow<FileDetailsInfo?> = _inspectedFileDetails.asStateFlow()

    private val _isComputingDetails = MutableStateFlow(false)
    val isComputingDetails: StateFlow<Boolean> = _isComputingDetails.asStateFlow()

    private val _editorFile = MutableStateFlow<FileItem?>(null)
    val editorFile: StateFlow<FileItem?> = _editorFile.asStateFlow()

    private val _editorContent = MutableStateFlow("")
    val editorContent: StateFlow<String> = _editorContent.asStateFlow()

    private val _isEditorSaving = MutableStateFlow(false)
    val isEditorSaving: StateFlow<Boolean> = _isEditorSaving.asStateFlow()

    private var searchJob: Job? = null

    init {
        updateBreadcrumbs(_currentPath.value)
        refreshProtectedAccessStatus()
    }

    fun toggleTheme(currentlyDark: Boolean) {
        val next = !currentlyDark
        _isDarkTheme.value = next
        repository.setThemeMode(next)
    }

    fun setThemeMode(dark: Boolean?) {
        _isDarkTheme.value = dark
        repository.setThemeMode(dark)
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
        repository.setViewMode(mode)
    }

    fun setMoveDeletedToTrash(enabled: Boolean) {
        _moveDeletedToTrash.value = enabled
        repository.setMoveDeletedToTrash(enabled)
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            refreshProtectedAccessStatus()
            _storageVolumes.value = repository.getStorageVolumes()
            val summaries = repository.getCategorySummaries()
            _categorySummaries.value = summaries
            _categoryCounts.value = summaries.mapValues { it.value.count }
            _recentFiles.value = repository.getRecentFiles(
                limit = 10,
                showHiddenFiles = _showHiddenFiles.value
            )
            _starredPaths.value = repository.getStarredPaths()
            _trashTotalBytes.value = repository.getTrashTotalBytes()
        }
    }

    fun refreshProtectedAccessStatus() {
        val ctx = getApplication<Application>()
        _protectedAccessStatus.value = SafStorageHelper.getAccessStatus(ctx, _currentPath.value)
        _androidDataUnlocked.value =
            SafStorageHelper.getAccessStatus(ctx, getAndroidDataPath()) != ProtectedAccessStatus.NEEDS_PERMISSION
        _androidObbUnlocked.value =
            SafStorageHelper.getAccessStatus(ctx, getAndroidObbPath()) != ProtectedAccessStatus.NEEDS_PERMISSION
    }

    fun onSafTreeGranted(treeUri: Uri?) {
        if (treeUri == null) return
        val ctx = getApplication<Application>()
        SafStorageHelper.takePersistablePermission(ctx, treeUri)
        refreshProtectedAccessStatus()
        _statusMessage.value = "Folder access granted"
        reloadCurrentDirectory()
    }

    fun getInternalStoragePath(): String = repository.getInternalStoragePath()

    fun getAndroidDataPath(): String = File(getInternalStoragePath(), "Android/data").absolutePath

    fun getAndroidObbPath(): String = File(getInternalStoragePath(), "Android/obb").absolutePath

    fun navigateTo(path: String) {
        _activeCategory.value = null
        _selectedItems.value = emptySet()
        _currentPath.value = path
        updateBreadcrumbs(path)
        loadDirectory(path)
    }

    fun navigateToCategory(category: FileCategory) {
        _activeCategory.value = category
        _selectedItems.value = emptySet()
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val items = repository.getFilesForCategory(category, _showHiddenFiles.value)
                _fileList.value = sortItems(items, _sortOrder.value)
            } catch (t: Throwable) {
                _errorMessage.value = t.localizedMessage ?: "Failed to load ${category.displayName}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun navigateUp(): Boolean {
        if (_selectedItems.value.isNotEmpty()) {
            clearSelection()
            return true
        }
        if (_activeCategory.value != null) {
            _activeCategory.value = null
            return false
        }
        val current = _currentPath.value.trimEnd('/')
        val matchingVolume = _storageVolumes.value.firstOrNull { vol ->
            current == vol.path.trimEnd('/') || current.startsWith(vol.path.trimEnd('/') + "/")
        }
        val rootPath = (matchingVolume?.path ?: getInternalStoragePath()).trimEnd('/')
        if (current == rootPath || current.isEmpty()) {
            return false
        }
        val parent = File(current).parentFile?.absolutePath ?: return false
        if (parent.length < rootPath.length) {
            return false
        }
        navigateTo(parent)
        return true
    }

    fun reloadCurrentDirectory() {
        val cat = _activeCategory.value
        if (cat != null) {
            navigateToCategory(cat)
        } else {
            loadDirectory(_currentPath.value)
        }
    }

    private fun loadDirectory(path: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                refreshProtectedAccessStatus()
                val items = repository.listDirectory(path, _showHiddenFiles.value)
                _fileList.value = sortItems(items, _sortOrder.value)
            } catch (t: Throwable) {
                _errorMessage.value = t.localizedMessage ?: "Unable to read directory"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleHiddenFiles() {
        val next = !_showHiddenFiles.value
        _showHiddenFiles.value = next
        repository.setShowHiddenFiles(next)
        reloadCurrentDirectory()
        refreshDashboard()
    }

    fun toggleViewMode() {
        val next = if (_viewMode.value == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
        _viewMode.value = next
        repository.setViewMode(next)
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
        _fileList.value = sortItems(_fileList.value, order)
    }

    fun toggleSelection(path: String) {
        val current = _selectedItems.value.toMutableSet()
        if (path in current) {
            current.remove(path)
        } else {
            current.add(path)
        }
        _selectedItems.value = current
    }

    fun selectAll() {
        _selectedItems.value = _fileList.value.map { it.path }.toSet()
    }

    fun clearSelection() {
        _selectedItems.value = emptySet()
    }

    private fun getSelectedFileItems(): List<FileItem> {
        val selected = _selectedItems.value
        return _fileList.value.filter { it.path in selected }
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            val ok = repository.createFolder(_currentPath.value, name)
            if (ok) {
                _statusMessage.value = "Created folder \"$name\""
                reloadCurrentDirectory()
            } else {
                _errorMessage.value = "Could not create folder \"$name\""
            }
        }
    }

    fun renameSelected(newName: String) {
        val item = getSelectedFileItems().firstOrNull() ?: return
        viewModelScope.launch {
            val ok = repository.renameFile(item, newName)
            clearSelection()
            if (ok) {
                _statusMessage.value = "Renamed to \"$newName\""
                reloadCurrentDirectory()
            } else {
                _errorMessage.value = "Failed to rename \"${item.name}\""
            }
        }
    }

    fun deleteSelected(forcePermanent: Boolean = false) {
        val items = getSelectedFileItems()
        if (items.isEmpty()) return
        val useTrash = _moveDeletedToTrash.value && !forcePermanent
        viewModelScope.launch {
            _isLoading.value = true
            val ok = if (useTrash) {
                repository.moveToTrash(items)
            } else {
                repository.deleteFiles(items)
            }
            clearSelection()
            if (ok) {
                _statusMessage.value = if (useTrash) {
                    "Moved ${items.size} item(s) to Trash"
                } else {
                    "Deleted ${items.size} item(s)"
                }
            } else {
                _errorMessage.value = "Some items could not be removed"
            }
            reloadCurrentDirectory()
            refreshDashboard()
        }
    }

    fun moveFileToTrash(item: FileItem) {
        viewModelScope.launch {
            val ok = repository.moveToTrash(listOf(item))
            if (ok) {
                _statusMessage.value = "Moved \"${item.name}\" to Trash"
                refreshDashboard()
            } else {
                _errorMessage.value = "Could not move \"${item.name}\" to Trash"
            }
        }
    }

    fun toggleStar(path: String) {
        val updated = repository.toggleStarred(path)
        _starredPaths.value = updated
        val starred = path in updated
        _statusMessage.value = if (starred) "Added to Starred" else "Removed from Starred"
        loadStarredFiles()
    }

    fun starSelected() {
        val items = getSelectedFileItems()
        if (items.isEmpty()) return
        val currentStarred = _starredPaths.value
        val allAlreadyStarred = items.all { it.path in currentStarred }
        val targetStarState = !allAlreadyStarred
        _starredPaths.value = repository.setStarred(items.map { it.path }, targetStarState)
        clearSelection()
        _statusMessage.value = if (targetStarState) {
            "Added ${items.size} item(s) to Starred"
        } else {
            "Removed ${items.size} item(s) from Starred"
        }
        loadStarredFiles()
    }

    fun loadStarredFiles() {
        viewModelScope.launch {
            _starredFiles.value = repository.listStarredFiles()
        }
    }

    fun loadTrashFiles() {
        viewModelScope.launch {
            _trashFiles.value = repository.listTrashFiles()
            _trashTotalBytes.value = repository.getTrashTotalBytes()
        }
    }

    fun restoreFromTrash(item: FileItem) {
        viewModelScope.launch {
            val ok = repository.restoreFromTrash(listOf(item))
            if (ok) {
                _statusMessage.value = "Restored \"${item.name}\""
            } else {
                _errorMessage.value = "Could not restore \"${item.name}\""
            }
            loadTrashFiles()
            refreshDashboard()
        }
    }

    fun deleteFromTrash(item: FileItem) {
        viewModelScope.launch {
            val ok = repository.deleteFromTrash(listOf(item))
            if (ok) {
                _statusMessage.value = "Permanently deleted \"${item.name}\""
            } else {
                _errorMessage.value = "Could not delete \"${item.name}\""
            }
            loadTrashFiles()
            refreshDashboard()
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val ok = repository.emptyTrash()
            if (ok) {
                _statusMessage.value = "Trash emptied"
            } else {
                _errorMessage.value = "Some items could not be deleted"
            }
            loadTrashFiles()
            refreshDashboard()
        }
    }

    fun startCopy() {
        val items = getSelectedFileItems()
        if (items.isEmpty()) return
        _clipboard.value = ClipboardState(items = items, action = ClipboardAction.COPY)
        clearSelection()
        _statusMessage.value = "${items.size} item(s) ready to copy"
    }

    fun startMove() {
        val items = getSelectedFileItems()
        if (items.isEmpty()) return
        _clipboard.value = ClipboardState(items = items, action = ClipboardAction.MOVE)
        clearSelection()
        _statusMessage.value = "${items.size} item(s) ready to move"
    }

    fun cancelClipboard() {
        _clipboard.value = ClipboardState()
    }

    fun pasteHere() {
        val clip = _clipboard.value
        if (!clip.isActive) return
        val dest = _currentPath.value
        viewModelScope.launch {
            _isLoading.value = true
            val ok = when (clip.action) {
                ClipboardAction.COPY -> repository.copyFiles(clip.items, dest)
                ClipboardAction.MOVE -> repository.moveFiles(clip.items, dest)
            }
            _clipboard.value = ClipboardState()
            if (ok) {
                val verb = if (clip.action == ClipboardAction.COPY) "Copied" else "Moved"
                _statusMessage.value = "$verb ${clip.items.size} item(s)"
            } else {
                _errorMessage.value = "Operation failed for one or more items"
            }
            reloadCurrentDirectory()
            refreshDashboard()
        }
    }

    fun compressSelected(archiveName: String) {
        val items = getSelectedFileItems()
        if (items.isEmpty()) return
        val cleanName = archiveName.trim().let {
            if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip"
        }
        val destPath = File(_currentPath.value, cleanName).absolutePath
        viewModelScope.launch {
            _isLoading.value = true
            val ok = repository.compressToZip(items, destPath)
            clearSelection()
            if (ok) {
                _statusMessage.value = "Created $cleanName"
            } else {
                _errorMessage.value = "Failed to create ZIP archive"
            }
            reloadCurrentDirectory()
        }
    }

    fun extractZip(item: FileItem) {
        val folderName = item.name.substringBeforeLast('.', item.name)
        val destDir = File(File(item.path).parent ?: _currentPath.value, folderName).absolutePath
        viewModelScope.launch {
            _isLoading.value = true
            val ok = repository.extractZip(item, destDir)
            if (ok) {
                _statusMessage.value = "Extracted to $folderName"
            } else {
                _errorMessage.value = "Failed to extract ${item.name}"
            }
            reloadCurrentDirectory()
        }
    }

    fun moveSelectedToSafeFolder() {
        val items = getSelectedFileItems()
        if (items.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            val ok = repository.moveToSafeFolder(items)
            clearSelection()
            if (ok) {
                _statusMessage.value = "Moved ${items.size} item(s) to Safe Folder"
                loadSafeFolderFiles()
            } else {
                _errorMessage.value = "Failed to move items to Safe Folder"
            }
            reloadCurrentDirectory()
            refreshDashboard()
        }
    }

    fun loadSafeFolderFiles() {
        viewModelScope.launch {
            _safeFolderFiles.value = repository.listSafeFolderFiles()
        }
    }

    fun unlockSafeFolder() {
        _isSafeFolderUnlocked.value = true
        loadSafeFolderFiles()
    }

    fun lockSafeFolder() {
        _isSafeFolderUnlocked.value = false
    }

    fun restoreFromSafeFolder(item: FileItem) {
        viewModelScope.launch {
            val ok = repository.restoreFromSafeFolder(listOf(item))
            if (ok) {
                _statusMessage.value = "Restored \"${item.name}\""
            } else {
                _errorMessage.value = "Could not restore \"${item.name}\""
            }
            loadSafeFolderFiles()
            refreshDashboard()
        }
    }

    fun deleteFromSafeFolder(item: FileItem) {
        viewModelScope.launch {
            val ok = repository.deleteFromSafeFolder(listOf(item))
            if (ok) {
                _statusMessage.value = "Permanently deleted \"${item.name}\""
            } else {
                _errorMessage.value = "Could not delete \"${item.name}\""
            }
            loadSafeFolderFiles()
        }
    }

    fun prepareOpenFile(item: FileItem, onReady: (Uri?, String) -> Unit) {
        viewModelScope.launch {
            val uri = repository.prepareFileForViewing(item)
            if (uri == null) {
                _errorMessage.value = "Unable to access \"${item.name}\""
            }
            onReady(uri, item.mimeType)
        }
    }

    fun prepareShareSelected(onReady: (List<Uri>, String) -> Unit) {
        val items = getSelectedFileItems().filter { !it.isDirectory }
        if (items.isEmpty()) {
            _errorMessage.value = "Select files (not folders) to share"
            return
        }
        viewModelScope.launch {
            val uris = items.mapNotNull { repository.prepareFileForViewing(it) }
            clearSelection()
            if (uris.isEmpty()) {
                _errorMessage.value = "Unable to prepare selected files for sharing"
            } else {
                val mime = if (items.size == 1) items.first().mimeType else "*/*"
                onReady(uris, mime)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        triggerSearch()
    }

    fun updateSearchCategory(category: FileCategory?) {
        _searchCategory.value = category
        triggerSearch()
    }

    fun toggleSearchIncludeHidden() {
        _searchIncludeHidden.value = !_searchIncludeHidden.value
        triggerSearch()
    }

    private fun triggerSearch() {
        searchJob?.cancel()
        val query = _searchQuery.value
        val category = _searchCategory.value
        val includeHidden = _searchIncludeHidden.value
        if (query.isBlank() && category == null) {
            _searchResults.value = emptyList()
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            try {
                _searchResults.value = repository.searchFiles(
                    rootPath = getInternalStoragePath(),
                    query = query,
                    categoryFilter = category,
                    includeHidden = includeHidden
                )
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun batchRenameSelected(prefix: String) {
        val items = getSelectedFileItems()
        if (items.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            val ok = repository.batchRename(items, prefix)
            clearSelection()
            if (ok) {
                _statusMessage.value = "Batch renamed ${items.size} item(s)"
            } else {
                _errorMessage.value = "Some items could not be renamed"
            }
            reloadCurrentDirectory()
        }
    }

    fun inspectSelectedFile() {
        val item = getSelectedFileItems().firstOrNull() ?: return
        inspectFile(item)
    }

    fun inspectFile(item: FileItem) {
        viewModelScope.launch {
            _isComputingDetails.value = true
            _inspectedFileDetails.value = null
            try {
                _inspectedFileDetails.value = repository.computeFileDetails(item)
            } finally {
                _isComputingDetails.value = false
            }
        }
    }

    fun clearInspectedDetails() {
        _inspectedFileDetails.value = null
        _isComputingDetails.value = false
    }

    fun openTextEditor(item: FileItem) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val text = repository.readTextFile(item)
                _editorContent.value = text
                _editorFile.value = item
            } catch (t: Throwable) {
                _errorMessage.value = t.localizedMessage ?: "Unable to read ${item.name}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateEditorContent(text: String) {
        _editorContent.value = text
    }

    fun saveTextEditor() {
        val target = _editorFile.value ?: return
        viewModelScope.launch {
            _isEditorSaving.value = true
            val ok = repository.writeTextFile(target, _editorContent.value)
            _isEditorSaving.value = false
            if (ok) {
                _statusMessage.value = "Saved \"${target.name}\""
                reloadCurrentDirectory()
            } else {
                _errorMessage.value = "Failed to save \"${target.name}\""
            }
        }
    }

    fun closeTextEditor() {
        _editorFile.value = null
        _editorContent.value = ""
    }

    fun runStorageAnalysis() {
        viewModelScope.launch {
            _isAnalyzingStorage.value = true
            try {
                _storageAnalysis.value = repository.analyzeStorage()
            } catch (t: Throwable) {
                _errorMessage.value = t.localizedMessage ?: "Storage analysis failed"
            } finally {
                _isAnalyzingStorage.value = false
            }
        }
    }

    fun deleteAnalyzedFiles(items: List<FileItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val ok = repository.deleteFiles(items)
            if (ok) {
                _statusMessage.value = "Freed space by deleting ${items.size} file(s)"
            } else {
                _errorMessage.value = "Could not delete one or more files"
            }
            runStorageAnalysis()
            refreshDashboard()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    private fun updateBreadcrumbs(path: String) {
        val normalized = path.trimEnd('/')
        val internalRoot = getInternalStoragePath().trimEnd('/')
        val matchingVolume = _storageVolumes.value.firstOrNull { vol ->
            val vPath = vol.path.trimEnd('/')
            normalized == vPath || normalized.startsWith("$vPath/")
        }

        val rootPath = matchingVolume?.path?.trimEnd('/') ?: internalRoot
        val rootLabel = matchingVolume?.label ?: "Internal Storage"

        if (!normalized.startsWith(rootPath)) {
            _breadcrumbs.value = listOf(BreadcrumbItem(rootLabel, rootPath))
            return
        }

        val crumbs = mutableListOf(BreadcrumbItem(rootLabel, rootPath))
        val relative = normalized.removePrefix(rootPath).trimStart('/')
        if (relative.isNotEmpty()) {
            var accum = rootPath
            for (segment in relative.split('/')) {
                if (segment.isBlank()) continue
                accum = "$accum/$segment"
                crumbs.add(BreadcrumbItem(segment, accum))
            }
        }
        _breadcrumbs.value = crumbs
    }

    private fun sortItems(items: List<FileItem>, order: SortOrder): List<FileItem> {
        val comparator = when (order) {
            SortOrder.NAME_ASC -> compareBy<FileItem> { !it.isDirectory }
                .thenBy { it.name.lowercase(Locale.ROOT) }
            SortOrder.NAME_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending { it.name.lowercase(Locale.ROOT) }
            SortOrder.SIZE_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending { it.size }
                .thenBy { it.name.lowercase(Locale.ROOT) }
            SortOrder.DATE_DESC -> compareBy<FileItem> { !it.isDirectory }
                .thenByDescending { it.lastModified }
        }
        return items.sortedWith(comparator)
    }
}
