package com.lviewer.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.lviewer.LViewerApplication
import com.lviewer.data.ComicPage
import com.lviewer.data.GridItem
import com.lviewer.data.PageCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ComicViewerViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = (application as LViewerApplication).appContainer.comicRepository
    private val dataStore = (application as LViewerApplication).appContainer.dataStore

    private val itemId: Int = savedStateHandle.get<Int>("itemId") ?: -1

    private val _currentPageIndex = MutableStateFlow(0)
    val currentPageIndex: StateFlow<Int> = _currentPageIndex.asStateFlow()

    private val _totalPages = MutableStateFlow(0)
    val totalPages: StateFlow<Int> = _totalPages.asStateFlow()

    private val _currentPageBitmap = MutableStateFlow<Bitmap?>(null)
    val currentPageBitmap: StateFlow<Bitmap?> = _currentPageBitmap.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _gridItem = MutableStateFlow<GridItem?>(null)
    val gridItem: StateFlow<GridItem?> = _gridItem.asStateFlow()

    private var pages: List<ComicPage> = emptyList()
    private var pageCacheManager: PageCacheManager? = null

    init {
        viewModelScope.launch {
            val item = repository.getComicById(itemId)
            _gridItem.value = item
            if (item != null) {
                _isLoading.value = true
                val extractedPageCount = withContext(Dispatchers.IO) {
                    pages = repository.extractPages(item, getApplication<Application>().cacheDir)
                    pages.size
                }
                pageCacheManager = PageCacheManager()
                _totalPages.value = extractedPageCount

                if (extractedPageCount > 0) {
                    val lastPage = restoreLastPage()
                    _currentPageIndex.value = lastPage.coerceIn(0, extractedPageCount - 1)
                    loadPage(_currentPageIndex.value)
                    prefetchPages(_currentPageIndex.value)
                }
                _isLoading.value = false
            }
        }
    }

    fun getPageBitmap(pageIndex: Int): Bitmap? {
        return pageCacheManager?.get(pageIndex)
    }

    fun goToNextPage() {
        val current = _currentPageIndex.value
        val total = _totalPages.value
        val next = current + 1
        if (next < total) {
            viewModelScope.launch {
                loadPage(next)
                _currentPageIndex.value = next
                persistLastPage(next)
                prefetchPages(next)
            }
        }
    }

    fun goToPreviousPage() {
        val current = _currentPageIndex.value
        val prev = current - 1
        if (prev >= 0) {
            viewModelScope.launch {
                loadPage(prev)
                _currentPageIndex.value = prev
                persistLastPage(prev)
                prefetchPages(prev)
            }
        }
    }

    fun goToPage(index: Int) {
        val clamped = index.coerceIn(0, _totalPages.value - 1)
        viewModelScope.launch {
            loadPage(clamped)
            _currentPageIndex.value = clamped
            persistLastPage(clamped)
            prefetchPages(clamped)
        }
    }

    private suspend fun loadPage(index: Int) {
        val cache = pageCacheManager ?: return
        withContext(Dispatchers.IO) {
            val bitmap = cache.get(index) ?: cache.loadFromDisk(index, pages)
            _currentPageBitmap.value = bitmap
        }
    }

    private fun prefetchPages(currentIndex: Int) {
        val cache = pageCacheManager ?: return
        cache.prefetch(currentIndex + 1, pages, viewModelScope)
        cache.prefetch(currentIndex - 1, pages, viewModelScope)
    }

    private fun persistLastKey(): String {
        val title = _gridItem.value?.title ?: return "last_page_unknown"
        return "last_page_${title.hashCode()}"
    }

    private suspend fun restoreLastPage(): Int {
        val key = stringPreferencesKey(persistLastKey())
        return dataStore.data.map { prefs ->
            prefs[key]?.toIntOrNull() ?: 0
        }.first()
    }

    private fun persistLastPage(pageIndex: Int) {
        viewModelScope.launch {
            val key = stringPreferencesKey(persistLastKey())
            dataStore.edit { prefs ->
                prefs[key] = pageIndex.toString()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pageCacheManager?.evictAll()
    }
}
