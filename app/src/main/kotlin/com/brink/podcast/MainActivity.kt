package com.brink.podcast

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.core.designsystem.theme.BrinkTheme
import com.brink.podcast.core.model.UserSettings
import com.brink.podcast.ui.BrinkAppShell
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appGraph = (application as BrinkPodcastApplication).appGraph

        setContent {
            val settings by appGraph.settingsRepository
                .observeSettings()
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            CompositionLocalProvider(
                LocalMetroViewModelFactory provides appGraph.metroViewModelFactory,
            ) {
                BrinkTheme(
                    themeMode = settings.themeMode,
                    glassiness = settings.glassiness,
                ) {
                    BrinkAppShell(
                        playbackController = appGraph.playbackController,
                        userSettings = settings,
                    )
                }
            }
        }
    }
}
