package com.lviewer.data

class MockComicRepository : ComicRepository {
    override fun getComics(): List<GridItem> = getMockItems()

    override fun getComicById(id: Int): GridItem? = getMockItems().find { it.id == id }

    override fun getOptions(): List<OptionItem> = getMockOptions()
}
