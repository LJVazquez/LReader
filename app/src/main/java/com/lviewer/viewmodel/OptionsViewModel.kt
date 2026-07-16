package com.lviewer.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.lviewer.LViewerApplication
import com.lviewer.data.OptionItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class OptionsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as LViewerApplication).appContainer.comicRepository

    private val _options = MutableStateFlow(repository.getOptions())
    val options: StateFlow<List<OptionItem>> = _options.asStateFlow()
}
