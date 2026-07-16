package com.lviewer.di

import com.lviewer.data.ComicRepository
import com.lviewer.data.MockComicRepository

object AppContainer {
    val comicRepository: ComicRepository = MockComicRepository()
}
