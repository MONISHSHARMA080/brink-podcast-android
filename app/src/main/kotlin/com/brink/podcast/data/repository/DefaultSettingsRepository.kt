package com.brink.podcast.data.repository

import android.app.Application
import androidx.datastore.core.DataStore
import com.brink.podcast.data.proto.ThemeModeProto
import com.brink.podcast.data.proto.UserSettingsProto
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultSettingsRepository(
    private val application: Application,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SettingsRepository {

    private val glassinessPreview = MutableStateFlow<Float?>(null)

    private val dataStore: DataStore<UserSettingsProto>
        get() = application.brinkSettingsDataStore

    override fun observeSettings(): Flow<UserSettings> =
        combine(
            dataStore.data.map { proto ->
                UserSettings(
                    glassiness = (if (proto.hasGlassiness()) proto.glassiness else UserSettings.DEFAULT_GLASSINESS)
                        .coerceIn(0.0f, 1.0f),
                    themeMode = proto.themeMode.toDomain(),
                    defaultPlaybackSpeed = (if (proto.hasDefaultPlaybackSpeed()) proto.defaultPlaybackSpeed else 1.0f)
                        .coerceIn(0.5f, 3.0f),
                    skipBackwardSeconds = (if (proto.hasSkipBackwardSeconds()) proto.skipBackwardSeconds else 15)
                        .coerceIn(5, 120),
                    skipForwardSeconds = (if (proto.hasSkipForwardSeconds()) proto.skipForwardSeconds else 30)
                        .coerceIn(5, 120),
                    trimSilence = proto.trimSilence,
                    voiceBoost = proto.voiceBoost,
                    hasCompletedOnboarding = proto.onboardingCompleted,
                )
            },
            glassinessPreview,
        ) { persisted, preview ->
            if (preview != null) persisted.copy(glassiness = preview) else persisted
        }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override fun setGlassinessPreview(glassiness: Float?) {
        glassinessPreview.value = glassiness?.coerceIn(0.0f, 1.0f)
    }

    override suspend fun setGlassiness(value: Float) {
        updateProto { setGlassiness(value.coerceIn(0.0f, 1.0f)) }
        glassinessPreview.value = null
    }

    override suspend fun setThemeMode(mode: ThemeMode) =
        updateProto { setThemeMode(mode.toProto()) }

    override suspend fun setDefaultPlaybackSpeed(speed: Float) =
        updateProto { setDefaultPlaybackSpeed(speed.coerceIn(0.5f, 3.0f)) }

    override suspend fun setSkipIntervals(backwardSeconds: Int, forwardSeconds: Int) =
        updateProto {
            setSkipBackwardSeconds(backwardSeconds.coerceIn(5, 120))
            setSkipForwardSeconds(forwardSeconds.coerceIn(5, 120))
        }

    override suspend fun setTrimSilence(enabled: Boolean) =
        updateProto { setTrimSilence(enabled) }

    override suspend fun setVoiceBoost(enabled: Boolean) =
        updateProto { setVoiceBoost(enabled) }

    override suspend fun setOnboardingCompleted(completed: Boolean) =
        updateProto { setOnboardingCompleted(completed) }

    override suspend fun getLastPlayedEpisodeId(): String? = withContext(ioDispatcher) {
        dataStore.data.firstOrNull()?.lastPlayedEpisodeId?.takeIf { it.isNotBlank() }
    }

    override suspend fun setLastPlayedEpisodeId(episodeId: String?) =
        updateProto {
            if (episodeId.isNullOrBlank()) {
                clearLastPlayedEpisodeId()
            } else {
                setLastPlayedEpisodeId(episodeId)
            }
        }

    override fun observeRecentSearches(): Flow<List<String>> =
        dataStore.data
            .map { proto -> proto.recentSearchesList.take(MAX_RECENT_SEARCHES) }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun addRecentSearch(query: String) {
        val cleaned = sanitizeRecentSearchQuery(query) ?: return
        updateProto {
            val current = recentSearchesList.toList()
            val updated = buildList {
                add(cleaned)
                current.forEach { existing ->
                    if (!existing.equals(cleaned, ignoreCase = true) && size < MAX_RECENT_SEARCHES) {
                        add(existing)
                    }
                }
            }
            clearRecentSearches()
            addAllRecentSearches(updated)
        }
    }

    override suspend fun removeRecentSearch(query: String) {
        val target = query.trim()
        if (target.isEmpty()) return
        updateProto {
            val updated = recentSearchesList.filterNot { it.equals(target, ignoreCase = true) }
            clearRecentSearches()
            addAllRecentSearches(updated)
        }
    }

    override suspend fun clearRecentSearches() =
        updateProto { clearRecentSearches() }

    private suspend fun updateProto(transform: UserSettingsProto.Builder.() -> Unit) {
        withContext(ioDispatcher) {
            dataStore.updateData { current ->
                current.toBuilder().apply(transform).build()
            }
        }
    }
}

private const val MAX_RECENT_SEARCHES = 10

private fun ThemeModeProto.toDomain(): ThemeMode = when (this) {
    ThemeModeProto.THEME_MODE_LIGHT -> ThemeMode.Light
    ThemeModeProto.THEME_MODE_DARK -> ThemeMode.Dark
    ThemeModeProto.THEME_MODE_SYSTEM, ThemeModeProto.UNRECOGNIZED -> ThemeMode.System
}

private fun ThemeMode.toProto(): ThemeModeProto = when (this) {
    ThemeMode.System -> ThemeModeProto.THEME_MODE_SYSTEM
    ThemeMode.Light -> ThemeModeProto.THEME_MODE_LIGHT
    ThemeMode.Dark -> ThemeModeProto.THEME_MODE_DARK
}

internal fun sanitizeRecentSearchQuery(raw: String): String? {
    val cleaned = raw
        .replace('\n', ' ')
        .replace('\r', ' ')
        .trim()
    if (cleaned.length < 2) return null
    if (cleaned.startsWith("http://", ignoreCase = true) || cleaned.startsWith("https://", ignoreCase = true)) {
        return null
    }
    return cleaned
}
