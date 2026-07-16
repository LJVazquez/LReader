package com.lviewer.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PageCacheManager {

    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSizeKb = maxMemoryKb / 4

    private val cache = object : LruCache<Int, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: Int, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    fun get(pageIndex: Int): Bitmap? {
        return cache.get(pageIndex)
    }

    fun put(pageIndex: Int, bitmap: Bitmap) {
        cache.put(pageIndex, bitmap)
    }

    fun loadFromDisk(pageIndex: Int, pages: List<ComicPage>): Bitmap? {
        if (pageIndex < 0 || pageIndex >= pages.size) return null
        val page = pages[pageIndex]
        return BitmapFactory.decodeFile(page.cacheFile.absolutePath)?.also {
            put(pageIndex, it)
        }
    }

    fun loadFromDiskBlocking(pageIndex: Int, pages: List<ComicPage>): Bitmap? {
        return loadFromDisk(pageIndex, pages)
    }

    fun prefetch(pageIndex: Int, pages: List<ComicPage>, scope: CoroutineScope) {
        scope.launch(Dispatchers.IO) {
            if (pageIndex in pages.indices && get(pageIndex) == null) {
                loadFromDisk(pageIndex, pages)
            }
        }
    }

    fun evictAll() {
        cache.evictAll()
    }
}
