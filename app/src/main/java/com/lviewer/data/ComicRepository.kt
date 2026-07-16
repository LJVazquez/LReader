package com.lviewer.data

interface ComicRepository {
    fun getComics(): List<GridItem>
    fun getComicById(id: Int): GridItem?
    fun getOptions(): List<OptionItem>
}
