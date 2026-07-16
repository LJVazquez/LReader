package com.lviewer.viewmodel

import androidx.lifecycle.ViewModel
import com.lviewer.data.OptionItem
import com.lviewer.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class OptionsViewModel : ViewModel() {

    private val repository = AppContainer.comicRepository

    private val _options = MutableStateFlow(repository.getOptions())
    val options: StateFlow<List<OptionItem>> = _options.asStateFlow()
}
