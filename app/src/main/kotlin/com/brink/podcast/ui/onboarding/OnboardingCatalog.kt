package com.brink.podcast.ui.onboarding

import com.brink.podcast.model.ChartPodcast

data class OnboardingShow(
    val id: String,
    val title: String,
    val author: String,
    val feedUrl: String = "",
    val appleId: String = "",
    val artworkUrl: String = "",
    val topicId: String,
) {
    val selectionKey: String
        get() = feedUrl.ifBlank { "apple:$appleId" }
}

data class OnboardingTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val genreKeywords: List<String>,
    val shows: List<OnboardingShow>,
) {
    val appleGenreId: Int
        get() = AppleGenreIdsByTopicId[id] ?: 0
}

private val AppleGenreIdsByTopicId: Map<String, Int> = mapOf(
    "tech" to 1318,
    "business" to 1321,
    "news" to 1489,
    "culture" to 1301,
    "design" to 1402,
    "science" to 1533,
    "comedy" to 1303,
    "sports" to 1545,
    "history" to 1487,
    "health" to 1512,
    "truecrime" to 1488,
    "society" to 1324,
    "tvfilm" to 1309,
    "music" to 1310,
    "education" to 1304,
    "fiction" to 1483,
    "leisure" to 1502,
    "spirituality" to 1314,
    "kidsfamily" to 1305,
)

object OnboardingCatalog {
    val baseTopics: List<OnboardingTopic> =
        buildCoreOnboardingTopics() + buildMoreOnboardingTopics()

    fun mergeRegionalAndGlobalCharts(
        localCharts: List<ChartPodcast>,
        globalCharts: List<ChartPodcast>,
    ): List<OnboardingTopic> {
        val interleaved = interleaveCharts(localCharts, globalCharts)
        if (interleaved.isEmpty()) return baseTopics
        return baseTopics.map { topic ->
            val matched = interleaved
                .filter { chart -> matchesTopic(chart.category, topic.genreKeywords) }
                .take(8)
                .map { chart ->
                    OnboardingShow(
                        id = "chart_${chart.appleId}",
                        title = chart.title,
                        author = chart.author,
                        appleId = chart.appleId,
                        artworkUrl = toOnboardingArtworkUrl(chart.artworkUrl),
                        topicId = topic.id,
                    )
                }
            val merged = buildList {
                val seenTitles = HashSet<String>()
                matched.forEach { show ->
                    if (seenTitles.add(show.title.lowercase())) add(show)
                }
                topic.shows.forEach { fallback ->
                    if (seenTitles.add(fallback.title.lowercase())) add(fallback)
                }
            }.take(10)
            val subtitle = merged.take(3).joinToString(" · ") { it.title }
            topic.copy(
                subtitle = subtitle.ifBlank { topic.subtitle },
                shows = merged,
            )
        }
    }

    internal fun toOnboardingArtworkUrl(url: String): String =
        url.trim().replace(OnboardingArtworkSizeRegex, "/300x300bb.jpg")

    private fun interleaveCharts(
        localCharts: List<ChartPodcast>,
        globalCharts: List<ChartPodcast>,
    ): List<ChartPodcast> {
        val result = ArrayList<ChartPodcast>(localCharts.size + globalCharts.size)
        val seenIds = HashSet<String>()
        val maxLen = maxOf(localCharts.size, globalCharts.size)
        for (i in 0 until maxLen) {
            localCharts.getOrNull(i)?.let { chart ->
                if (seenIds.add(chart.appleId)) result.add(chart)
            }
            globalCharts.getOrNull(i)?.let { chart ->
                if (seenIds.add(chart.appleId)) result.add(chart)
            }
        }
        return result
    }

    private fun matchesTopic(category: String, keywords: List<String>): Boolean {
        val normalized = category.trim().lowercase()
        if (normalized.isEmpty()) return false
        return keywords.any { keyword -> normalized.contains(keyword) }
    }
}

private val OnboardingArtworkSizeRegex = Regex("""/\d+x\d+bb\.(png|jpg)""", RegexOption.IGNORE_CASE)

private val OpmlXmlUrlRegex = Regex("""xmlUrl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

internal fun parseOpmlFeedUrls(opmlContent: String): List<String> =
    OpmlXmlUrlRegex.findAll(opmlContent)
        .map { it.groupValues[1].trim() }
        .filter { it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) }
        .distinct()
        .toList()
