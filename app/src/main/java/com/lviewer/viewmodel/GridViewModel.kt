package com.lviewer.viewmodel

import android.app.Application
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lviewer.LViewerApplication
import com.lviewer.data.FileSystemComicRepository
import com.lviewer.data.GridItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val FOLDER_URI_KEY = stringPreferencesKey("folder_uri")

class GridViewModel(application: Application) : AndroidViewModel(application) {

    private val appContainer = (application as LViewerApplication).appContainer
    private val repository = appContainer.comicRepository as FileSystemComicRepository
    private val dataStore = appContainer.dataStore

    private val _items = MutableStateFlow<List<GridItem>>(emptyList())
    val items: StateFlow<List<GridItem>> = _items.asStateFlow()

    private val _folderDisplayName = MutableStateFlow("")
    val folderDisplayName: StateFlow<String> = _folderDisplayName.asStateFlow()

    private val _hasFolder = MutableStateFlow(false)
    val hasFolder: StateFlow<Boolean> = _hasFolder.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            restoreFolder()
        }
    }

    private suspend fun restoreFolder() {
        val uriString = dataStore.data.map { it[FOLDER_URI_KEY] }.first()
        if (uriString == null) return

        val uri = Uri.parse(uriString)
        loadFolder(uri)
    }

    fun onFolderSelected(uri: Uri) {
        val app = getApplication<Application>()
        app.contentResolver.takePersistableUriPermission(
            uri,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
        )

        viewModelScope.launch(Dispatchers.IO) {
            dataStore.edit { it[FOLDER_URI_KEY] = uri.toString() }
            loadFolder(uri)
        }
    }

    private suspend fun loadFolder(uri: Uri) {
        repository.currentUri = uri
        repository.invalidateCache()
        val scannedItems = repository.getComics()
        val displayName = repository.getFolderDisplayName()

        _items.value = scannedItems
        _folderDisplayName.value = displayName
        _hasFolder.value = true
    }
}
