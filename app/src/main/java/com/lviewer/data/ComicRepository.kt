package com.lviewer.data

import java.io.File

interface ComicRepository {
    fun getComics(): List<GridItem>
    fun getComicById(id: Int): GridItem?
    fun getOptions(): List<OptionItem>
    suspend fun extractPages(gridItem: GridItem, cacheDir: File): List<ComicPage>
}
