package com.lviewer.viewmodel

import androidx.lifecycle.ViewModel
import com.lviewer.data.GridItem
import com.lviewer.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GridViewModel : ViewModel() {

    private val repository = AppContainer.comicRepository

    private val _items = MutableStateFlow(repository.getComics())
    val items: StateFlow<List<GridItem>> = _items.asStateFlow()
}
