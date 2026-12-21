package com.brink.podcast.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
)

@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    private var pendingGlassiness: Float? = null
    private var glassinessSaveJob: Job? = null

    val uiState: StateFlow<SettingsUiState> = settingsRepository.observeSettings()
        .map { SettingsUiState(settings = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun setGlassiness(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        pendingGlassiness = clamped
        settingsRepository.setGlassinessPreview(clamped)
    }

    fun commitGlassiness() {
        val target = pendingGlassiness ?: return
        pendingGlassiness = null
        glassinessSaveJob?.cancel()
        glassinessSaveJob = viewModelScope.launch {
            settingsRepository.setGlassiness(target)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setDefaultPlaybackSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
    }

    fun setSkipIntervals(backwardSeconds: Int, forwardSeconds: Int) {
        viewModelScope.launch {
            settingsRepository.setSkipIntervals(backwardSeconds, forwardSeconds)
        }
    }

    fun setTrimSilence(enabled: Boolean) {
        playbackController.setTrimSilence(enabled)
    }

    fun setVoiceBoost(enabled: Boolean) {
        playbackController.setVoiceBoost(enabled)
    }
}
