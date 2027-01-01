package com.brink.podcast.ui.onboarding

import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast

internal fun mergeGenreShows(
    topicId: String,
    curatedShows: List<OnboardingShow>,
    charts: List<ChartPodcast>,
): List<OnboardingShow> {
    val chartShows = charts.map { it.toOnboardingShow(topicId) }
    if (chartShows.isEmpty()) return curatedShows
    val chartArtByTitle = chartShows
        .filter { it.artworkUrl.isNotBlank() }
        .associateBy({ normalizeShowTitleKey(it.title) }, { it.artworkUrl })
    val refreshedCurated = curatedShows.map { show ->
        val freshArt = chartArtByTitle[normalizeShowTitleKey(show.title)]
        if (!freshArt.isNullOrBlank()) show.copy(artworkUrl = freshArt) else show
    }
    return mergeUniqueShows(chartShows, refreshedCurated)
}

internal fun ChartPodcast.toOnboardingShow(topicId: String): OnboardingShow =
    OnboardingShow(
        id = "genre_chart_${topicId}_$appleId",
        title = title,
        author = author,
        appleId = appleId,
        artworkUrl = OnboardingCatalog.toOnboardingArtworkUrl(artworkUrl),
        topicId = topicId,
    )

internal fun DirectoryPodcast.toOnboardingShow(
    topicId: String,
    id: String = feedUrl,
): OnboardingShow = OnboardingShow(
    id = id,
    title = title,
    author = author,
    feedUrl = feedUrl,
    artworkUrl = OnboardingCatalog.toOnboardingArtworkUrl(artworkUrl),
    topicId = topicId,
)

internal fun mergeUniqueShows(
    primary: List<OnboardingShow>,
    secondary: List<OnboardingShow>,
): List<OnboardingShow> {
    val result = ArrayList<OnboardingShow>(primary.size + secondary.size)
    val seenKeys = HashSet<String>()
    val seenTitles = HashSet<String>()
    (primary + secondary).forEach { show ->
        val key = show.selectionKey
        val normalizedTitle = normalizeShowTitleKey(show.title)
        if (seenKeys.add(key) && seenTitles.add(normalizedTitle)) {
            result.add(show)
        }
    }
    return result
}

internal fun normalizeShowTitleKey(rawTitle: String): String {
    val lower = rawTitle.trim().lowercase()
    val stripped = lower
        .substringBefore(" from ")
        .substringBefore(" with ")
        .substringBefore(" by ")
        .substringBefore(": ")
        .removePrefix("the ")
        .removeSuffix(" podcast")
        .trim()
    val alphaNum = stripped.filter { it.isLetterOrDigit() }
    return alphaNum.ifEmpty { lower }
}

internal fun resolveTopicForShow(
    show: OnboardingShow,
    topics: List<OnboardingTopic>,
): OnboardingTopic? =
    topics.firstOrNull { it.id == show.topicId }
        ?: topics.firstOrNull { topic ->
            val normalized = show.topicId.trim().lowercase()
            normalized.isNotEmpty() && topic.genreKeywords.any { normalized.contains(it) }
        }

internal fun insertSimilarAfterAnchor(
    existing: List<OnboardingShow>,
    anchorShow: OnboardingShow,
    similar: List<OnboardingShow>,
): List<OnboardingShow> {
    val anchorIdx = existing.indexOfFirst { it.selectionKey == anchorShow.selectionKey }
    val insertAt = if (anchorIdx >= 0) (anchorIdx + 1).coerceAtMost(existing.size) else existing.size
    val head = existing.subList(0, insertAt)
    val tail = existing.subList(insertAt, existing.size)
    return mergeUniqueShows(head, similar + tail)
}

internal fun buildSimilarSearchQuery(
    anchorShow: OnboardingShow,
    topic: OnboardingTopic,
): String {
    val topicTitle = topic.title.trim()
    val showTitle = anchorShow.title.trim()
    return when {
        topicTitle.isNotEmpty() && showTitle.isNotEmpty() -> "$topicTitle $showTitle"
        topicTitle.isNotEmpty() -> topicTitle
        else -> showTitle
    }
}
