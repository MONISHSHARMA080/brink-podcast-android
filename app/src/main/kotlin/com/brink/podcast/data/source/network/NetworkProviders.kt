package com.brink.podcast.data.source.network

import com.brink.podcast.model.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.Json
import okhttp3.Dispatcher

internal val NetworkJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

private const val DEFAULT_USER_AGENT = "BrinkPodcast/1.0 (Android)"
private const val MAX_CONCURRENT_REQUESTS = 64
private const val MAX_CONCURRENT_REQUESTS_PER_HOST = 16

@BindingContainer
@ContributesTo(AppScope::class)
object NetworkProviders {

    @SingleIn(AppScope::class)
    @Provides
    fun provideHttpClient(): HttpClient = HttpClient(OkHttp) {
        engine {
            config {
                dispatcher(
                    Dispatcher().apply {
                        maxRequests = MAX_CONCURRENT_REQUESTS
                        maxRequestsPerHost = MAX_CONCURRENT_REQUESTS_PER_HOST
                    },
                )
            }
        }
        install(DefaultRequest) {
            header(HttpHeaders.UserAgent, DEFAULT_USER_AGENT)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 45_000L
            connectTimeoutMillis = 15_000L
            socketTimeoutMillis = 30_000L
        }
        followRedirects = true
    }
}
