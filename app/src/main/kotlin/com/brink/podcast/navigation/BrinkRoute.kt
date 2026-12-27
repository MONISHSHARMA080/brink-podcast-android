package com.brink.podcast.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface BrinkRoute : NavKey {

    @Serializable
    data object Home : BrinkRoute

    @Serializable
    data object ContinueListening : BrinkRoute

    @Serializable
    data object Library : BrinkRoute

    @Serializable
    data object Settings : BrinkRoute

    @Serializable
    data object DisplaySettings : BrinkRoute

    @Serializable
    data object Search : BrinkRoute

    @Serializable
    data class PodcastDetail(
        val podcastId: String,
        val feedUrl: String? = null,
        val titleHint: String? = null,
        val authorHint: String? = null,
        val artworkUrlHint: String? = null,
    ) : BrinkRoute

    @Serializable
    data class EpisodeDetail(
        val episodeId: String,
        val fromHeroCarousel: Boolean = false,
        val podcastIdHint: String? = null,
        val podcastTitleHint: String? = null,
        val titleHint: String? = null,
        val artworkUrlHint: String? = null,
    ) : BrinkRoute
}
