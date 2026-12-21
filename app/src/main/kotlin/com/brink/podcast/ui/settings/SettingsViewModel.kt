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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

    private val pendingGlassiness = MutableStateFlow<Float?>(null)
    private var glassinessSaveJob: Job? = null

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        pendingGlassiness,
    ) { persisted, pending ->
        val effective = if (pending != null) {
            persisted.copy(glassiness = pending)
        } else {
            persisted
        }
        SettingsUiState(settings = effective)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setGlassiness(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        pendingGlassiness.value = clamped
        glassinessSaveJob?.cancel()
        glassinessSaveJob = viewModelScope.launch {
            delay(GLASSINESS_SAVE_DEBOUNCE_MS)
            settingsRepository.setGlassiness(clamped)
            if (pendingGlassiness.value == clamped) {
                pendingGlassiness.value = null
            }
        }
    }

    fun commitGlassiness() {
        val target = pendingGlassiness.value ?: return
        glassinessSaveJob?.cancel()
        glassinessSaveJob = viewModelScope.launch {
            settingsRepository.setGlassiness(target)
            if (pendingGlassiness.value == target) {
                pendingGlassiness.value = null
            }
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

    private companion object {
        const val GLASSINESS_SAVE_DEBOUNCE_MS = 150L
    }
}
