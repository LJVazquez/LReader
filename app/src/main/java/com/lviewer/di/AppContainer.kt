package com.lviewer.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.lviewer.data.ComicRepository
import com.lviewer.data.FileSystemComicRepository

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class AppContainer(context: Context) {
    val comicRepository: ComicRepository = FileSystemComicRepository(context.contentResolver)

    val dataStore: DataStore<Preferences> = context.dataStore

    fun getFileSystemRepository(): FileSystemComicRepository {
        return comicRepository as FileSystemComicRepository
    }
}
