package com.brink.podcast.di

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import com.brink.podcast.analytics.OnboardingAnalytics
import com.brink.podcast.data.repository.SampleSeedData
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.data.source.network.ImageHttpClient
import com.brink.podcast.model.AppScope
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.NotificationPermissionRequester
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.ktor.client.HttpClient
import kotlin.reflect.KClass

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class BrinkViewModelFactory(
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>,
    override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory>,
    override val manualAssistedFactoryProviders: Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory>,
) : MetroViewModelFactory()

@DependencyGraph(AppScope::class)
interface AppGraph : ViewModelGraph {
    val settingsRepository: SettingsRepository
    val playbackController: PodcastPlaybackController
    val sampleSeedData: SampleSeedData
    val httpClient: HttpClient
    @ImageHttpClient
    val imageHttpClient: HttpClient
    val onboardingAnalytics: OnboardingAnalytics
    val notificationPermissionRequester: NotificationPermissionRequester

    @Provides
    fun provideApplicationContext(application: Application): Context = application

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides application: Application): AppGraph
    }
}
