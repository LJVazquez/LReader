package com.lviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import com.lviewer.LViewerApplication
import com.lviewer.data.GridItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ComicViewerViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = (application as LViewerApplication).appContainer.comicRepository

    private val itemId: Int = savedStateHandle.get<Int>("itemId") ?: -1

    private val _item = MutableStateFlow(repository.getComicById(itemId))
    val item: StateFlow<GridItem?> = _item.asStateFlow()
}
