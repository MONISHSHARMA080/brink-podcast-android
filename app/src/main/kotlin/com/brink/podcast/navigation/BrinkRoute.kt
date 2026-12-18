package com.brink.podcast.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface BrinkRoute : NavKey {

    @Serializable
    data object Library : BrinkRoute

    @Serializable
    data object UpNext : BrinkRoute

    @Serializable
    data object Settings : BrinkRoute

    @Serializable
    data object Search : BrinkRoute

    @Serializable
    data class PodcastDetail(val podcastId: String) : BrinkRoute

    @Serializable
    data class EpisodeDetail(val episodeId: String) : BrinkRoute
}
