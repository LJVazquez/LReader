package com.lviewer.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.lviewer.data.GridItem
import com.lviewer.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ComicViewerViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    private val repository = AppContainer.comicRepository

    private val itemId: Int = savedStateHandle.get<Int>("itemId") ?: -1

    private val _item = MutableStateFlow(repository.getComicById(itemId))
    val item: StateFlow<GridItem?> = _item.asStateFlow()
}
