package com.brink.podcast

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.ui.BrinkAppShell
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.designsystem.theme.DarkBrinkColors
import com.brink.podcast.ui.designsystem.theme.LightBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.onboarding.OnboardingFlowScreen
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appGraph = (application as BrinkPodcastApplication).appGraph

        setContent {
            val loadedSettings by appGraph.settingsRepository
                .observeSettings()
                .collectAsStateWithLifecycle(initialValue = null)
            val settings = loadedSettings ?: UserSettings()

            val systemInDark = isSystemInDarkTheme()
            val isDark = when (settings.themeMode) {
                ThemeMode.System -> systemInDark
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }

            LaunchedEffect(isDark) {
                val windowBgColor = (if (isDark) DarkBrinkColors.bgCanvas else LightBrinkColors.bgCanvas).toArgb()
                window.setBackgroundDrawable(windowBgColor.toDrawable())
                window.decorView.setBackgroundColor(windowBgColor)
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            CompositionLocalProvider(
                LocalMetroViewModelFactory provides appGraph.metroViewModelFactory,
            ) {
                BrinkTheme(
                    themeMode = settings.themeMode,
                    glassiness = settings.glassiness,
                ) {
                    if (loadedSettings == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(LocalBrinkColors.current.bgCanvas),
                        )
                    } else {
                        Crossfade(
                            targetState = settings.hasCompletedOnboarding,
                            label = "onboardingGate",
                        ) { completed ->
                            if (completed) {
                                LaunchedEffect(appGraph.notificationPermissionRequester) {
                                    appGraph.notificationPermissionRequester.requests.collect {
                                        requestNotificationPermissionIfNeeded()
                                    }
                                }
                                BrinkAppShell(
                                    playbackController = appGraph.playbackController,
                                    skipBackwardSeconds = settings.skipBackwardSeconds,
                                    skipForwardSeconds = settings.skipForwardSeconds,
                                )
                            } else {
                                OnboardingFlowScreen()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
