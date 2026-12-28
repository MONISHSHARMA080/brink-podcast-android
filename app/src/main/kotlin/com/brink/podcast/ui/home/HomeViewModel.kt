package com.brink.podcast.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeDateGroup(
    val dayEpochDay: Long,
    val label: String,
    val episodes: List<Episode>,
)

data class HomeUiState(
    val upNextCards: List<Episode> = emptyList(),
    val continueListening: List<Episode> = emptyList(),
    val recentReleases: List<Episode> = emptyList(),
    val recentReleaseGroups: List<HomeDateGroup> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class HomeViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playbackController: PodcastPlaybackController,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val homeData = combine(
        podcastRepository.observePodcasts(),
        episodeRepository.observeAllEpisodes(),
        episodeRepository.observeAllBookmarks(),
    ) { podcasts, episodes, bookmarks ->
        HomeDataSnapshot(
            subscribedPodcastIds = podcasts.mapTo(HashSet()) { it.id },
            episodes = episodes,
            bookmarks = bookmarks,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        homeData,
        isRefreshing,
        errorMessage,
    ) { data, refreshing, error ->
        buildHomeUiState(
            allEpisodes = data.episodes,
            bookmarks = data.bookmarks,
            subscribedPodcastIds = data.subscribedPodcastIds,
            refreshing = refreshing,
            error = error,
        )
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(),
        )

    fun refreshAll() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            podcastRepository.refreshAllPodcasts()
                .onFailure { errorMessage.value = it.message ?: "Unable to refresh feeds" }
            isRefreshing.value = false
        }
    }

    fun playEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun enqueueNext(episodeId: String) {
        viewModelScope.launch {
            queueRepository.enqueueNext(episodeId)
        }
    }

    fun toggleBookmark(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.toggleBookmark(episode.id, episode.positionMs)
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }
}

private data class HomeDataSnapshot(
    val subscribedPodcastIds: Set<String>,
    val episodes: List<Episode>,
    val bookmarks: List<Bookmark>,
)

internal fun buildHomeUiState(
    allEpisodes: List<Episode>,
    bookmarks: List<Bookmark>,
    subscribedPodcastIds: Set<String>? = null,
    refreshing: Boolean = false,
    error: String? = null,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): HomeUiState {
    val followedEpisodes = if (subscribedPodcastIds == null) {
        allEpisodes
    } else {
        allEpisodes.filter { it.podcastId in subscribedPodcastIds }
    }
    val sortedTimeline = followedEpisodes
        .sortedByDescending { it.publishedEpochMs }
        .distinctBy { it.id }
    val inProgress = sortedTimeline.filter { !it.isPlayed && it.positionMs > 0L }
    val unstartedNewDrops = sortedTimeline.filter { !it.isPlayed && it.positionMs == 0L }
    val releaseGroups = groupEpisodesByDate(
        episodes = sortedTimeline,
        today = today,
        zoneId = zoneId,
        locale = locale,
    )

    return HomeUiState(
        upNextCards = unstartedNewDrops.take(MAX_HERO_CARDS),
        continueListening = inProgress,
        recentReleases = sortedTimeline,
        recentReleaseGroups = releaseGroups,
        bookmarkedEpisodeIds = bookmarks.asSequence().map { it.episodeId }.toSet(),
        isLoading = false,
        isRefreshing = refreshing,
        errorMessage = error,
    )
}

internal fun groupEpisodesByDate(
    episodes: List<Episode>,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): List<HomeDateGroup> {
    if (episodes.isEmpty()) return emptyList()
    val groups = ArrayList<HomeDateGroup>()
    var currentEpochDay: Long? = null
    var currentLabel = ""
    var currentBucket = ArrayList<Episode>()

    for (episode in episodes) {
        val date = if (episode.publishedEpochMs > 0L) {
            Instant.ofEpochMilli(episode.publishedEpochMs).atZone(zoneId).toLocalDate()
        } else {
            null
        }
        val dayKey = date?.toEpochDay() ?: UNKNOWN_DATE_KEY
        if (currentEpochDay != dayKey) {
            if (currentBucket.isNotEmpty() && currentEpochDay != null) {
                groups += HomeDateGroup(
                    dayEpochDay = currentEpochDay,
                    label = currentLabel,
                    episodes = currentBucket,
                )
            }
            currentEpochDay = dayKey
            currentLabel = formatHomeDateHeader(date = date, today = today, locale = locale)
            currentBucket = ArrayList()
        }
        currentBucket += episode
    }

    if (currentBucket.isNotEmpty() && currentEpochDay != null) {
        groups += HomeDateGroup(
            dayEpochDay = currentEpochDay,
            label = currentLabel,
            episodes = currentBucket,
        )
    }
    return groups
}

internal fun formatHomeDateHeader(
    date: LocalDate?,
    today: LocalDate,
    locale: Locale = Locale.getDefault(),
): String {
    if (date == null) return "Earlier"
    val daysAgo = ChronoUnit.DAYS.between(date, today)
    return when {
        daysAgo <= 0L -> "Today"
        daysAgo == 1L -> "Yesterday"
        daysAgo in 2L..MAX_WEEKDAY_DAYS_AGO -> date.format(WeekdayHeaderFormatter.withLocale(locale))
        date.year == today.year -> date.format(SameYearDateHeaderFormatter.withLocale(locale))
        else -> date.format(OtherYearDateHeaderFormatter.withLocale(locale))
    }
}

private const val MAX_HERO_CARDS = 8
private const val MAX_WEEKDAY_DAYS_AGO = 6L
private const val UNKNOWN_DATE_KEY = Long.MIN_VALUE
private val WeekdayHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.US)
private val SameYearDateHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.US)
private val OtherYearDateHeaderFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.US)
