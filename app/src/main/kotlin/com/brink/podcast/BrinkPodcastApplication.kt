package com.brink.podcast

import android.app.Application
import com.brink.podcast.di.AppGraph
import dev.zacsweers.metro.createGraphFactory

class BrinkPodcastApplication : Application() {
    val appGraph: AppGraph by lazy(LazyThreadSafetyMode.NONE) {
        createGraphFactory<AppGraph.Factory>().create(this)
    }

    override fun onCreate() {
        super.onCreate()
        appGraph.sampleSeedData.seedOnStartup()
    }
}
