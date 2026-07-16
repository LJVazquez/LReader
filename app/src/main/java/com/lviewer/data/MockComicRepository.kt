package com.lviewer.data

import java.io.File

class MockComicRepository : ComicRepository {
    override fun getComics(): List<GridItem> = getMockItems()

    override fun getComicById(id: Int): GridItem? = getMockItems().find { it.id == id }

    override fun getOptions(): List<OptionItem> = getMockOptions()

    override suspend fun extractPages(gridItem: GridItem, cacheDir: File): List<ComicPage> {
        return emptyList()
    }
}
