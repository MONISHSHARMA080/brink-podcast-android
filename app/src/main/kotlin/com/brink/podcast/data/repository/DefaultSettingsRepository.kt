package com.brink.podcast.data.repository

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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

internal val Context.brinkSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "brink_settings",
)

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultSettingsRepository(
    private val application: Application,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SettingsRepository {

    private val glassinessPreview = MutableStateFlow<Float?>(null)

    private val dataStore: DataStore<Preferences>
        get() = application.brinkSettingsDataStore

    override fun observeSettings(): Flow<UserSettings> =
        combine(
            dataStore.data.map { prefs ->
                UserSettings(
                    glassiness = (prefs[KEY_LIQUID_GLASS_LEVEL] ?: UserSettings.DEFAULT_GLASSINESS)
                        .coerceIn(0.0f, 1.0f),
                    themeMode = prefs[KEY_THEME_MODE]
                        ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                        ?: ThemeMode.System,
                    defaultPlaybackSpeed = (prefs[KEY_DEFAULT_PLAYBACK_SPEED] ?: 1.0f)
                        .coerceIn(0.5f, 3.0f),
                    skipBackwardSeconds = (prefs[KEY_SKIP_BACKWARD_SECONDS] ?: 15)
                        .coerceIn(5, 120),
                    skipForwardSeconds = (prefs[KEY_SKIP_FORWARD_SECONDS] ?: 30)
                        .coerceIn(5, 120),
                    trimSilence = prefs[KEY_TRIM_SILENCE] ?: false,
                    voiceBoost = prefs[KEY_VOICE_BOOST] ?: false,
                    hasCompletedOnboarding = prefs[KEY_ONBOARDING_COMPLETED]
                        ?: (prefs[KEY_SAMPLE_DATA_SEEDED] == true || prefs.asMap().isNotEmpty()),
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
        editPrefs { prefs -> prefs[KEY_LIQUID_GLASS_LEVEL] = value.coerceIn(0.0f, 1.0f) }
        glassinessPreview.value = null
    }

    override suspend fun setThemeMode(mode: ThemeMode) =
        editPrefs { prefs -> prefs[KEY_THEME_MODE] = mode.name }

    override suspend fun setDefaultPlaybackSpeed(speed: Float) =
        editPrefs { prefs -> prefs[KEY_DEFAULT_PLAYBACK_SPEED] = speed.coerceIn(0.5f, 3.0f) }

    override suspend fun setSkipIntervals(backwardSeconds: Int, forwardSeconds: Int) =
        editPrefs { prefs ->
            prefs[KEY_SKIP_BACKWARD_SECONDS] = backwardSeconds.coerceIn(5, 120)
            prefs[KEY_SKIP_FORWARD_SECONDS] = forwardSeconds.coerceIn(5, 120)
        }

    override suspend fun setTrimSilence(enabled: Boolean) =
        editPrefs { prefs -> prefs[KEY_TRIM_SILENCE] = enabled }

    override suspend fun setVoiceBoost(enabled: Boolean) =
        editPrefs { prefs -> prefs[KEY_VOICE_BOOST] = enabled }

    override suspend fun setOnboardingCompleted(completed: Boolean) =
        editPrefs { prefs -> prefs[KEY_ONBOARDING_COMPLETED] = completed }

    override suspend fun getLastPlayedEpisodeId(): String? = withContext(ioDispatcher) {
        dataStore.data.firstOrNull()?.get(KEY_LAST_PLAYED_EPISODE_ID)
    }

    override suspend fun setLastPlayedEpisodeId(episodeId: String?) =
        editPrefs { prefs ->
            if (episodeId.isNullOrBlank()) {
                prefs.remove(KEY_LAST_PLAYED_EPISODE_ID)
            } else {
                prefs[KEY_LAST_PLAYED_EPISODE_ID] = episodeId
            }
        }

    override fun observeRecentSearches(): Flow<List<String>> =
        dataStore.data
            .map { prefs -> decodeRecentSearches(prefs[KEY_RECENT_SEARCHES]) }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun addRecentSearch(query: String) {
        val cleaned = sanitizeRecentSearchQuery(query) ?: return
        editPrefs { prefs ->
            val current = decodeRecentSearches(prefs[KEY_RECENT_SEARCHES])
            val updated = buildList {
                add(cleaned)
                current.forEach { existing ->
                    if (!existing.equals(cleaned, ignoreCase = true) && size < MAX_RECENT_SEARCHES) {
                        add(existing)
                    }
                }
            }
            prefs[KEY_RECENT_SEARCHES] = encodeRecentSearches(updated)
        }
    }

    override suspend fun removeRecentSearch(query: String) {
        val target = query.trim()
        if (target.isEmpty()) return
        editPrefs { prefs ->
            val updated = decodeRecentSearches(prefs[KEY_RECENT_SEARCHES])
                .filterNot { it.equals(target, ignoreCase = true) }
            if (updated.isEmpty()) {
                prefs.remove(KEY_RECENT_SEARCHES)
            } else {
                prefs[KEY_RECENT_SEARCHES] = encodeRecentSearches(updated)
            }
        }
    }

    override suspend fun clearRecentSearches() =
        editPrefs { prefs -> prefs.remove(KEY_RECENT_SEARCHES) }

    private suspend fun editPrefs(transform: (MutablePreferences) -> Unit) {
        withContext(ioDispatcher) {
            dataStore.edit(transform)
        }
    }

    companion object {
        private val KEY_LIQUID_GLASS_LEVEL = floatPreferencesKey("liquid_glass_level")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_DEFAULT_PLAYBACK_SPEED = floatPreferencesKey("default_playback_speed")
        private val KEY_SKIP_BACKWARD_SECONDS = intPreferencesKey("skip_backward_seconds")
        private val KEY_SKIP_FORWARD_SECONDS = intPreferencesKey("skip_forward_seconds")
        private val KEY_TRIM_SILENCE = booleanPreferencesKey("trim_silence")
        private val KEY_VOICE_BOOST = booleanPreferencesKey("voice_boost")
        internal val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        internal val KEY_SAMPLE_DATA_SEEDED = booleanPreferencesKey("sample_data_seeded")
        private val KEY_LAST_PLAYED_EPISODE_ID = stringPreferencesKey("last_played_episode_id")
        private val KEY_RECENT_SEARCHES = stringPreferencesKey("recent_search_queries")
    }
}

private const val MAX_RECENT_SEARCHES = 10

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

internal fun encodeRecentSearches(queries: List<String>): String =
    queries.joinToString(separator = "\n")

internal fun decodeRecentSearches(encoded: String?): List<String> =
    encoded
        ?.lineSequence()
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.distinctBy { it.lowercase() }
        ?.take(MAX_RECENT_SEARCHES)
        ?.toList()
        .orEmpty()
