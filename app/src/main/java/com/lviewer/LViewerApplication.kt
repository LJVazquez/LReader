package com.lviewer

import android.app.Application
import com.lviewer.di.AppContainer

class LViewerApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
