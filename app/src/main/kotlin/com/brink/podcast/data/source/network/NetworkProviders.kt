package com.brink.podcast.data.source.network

import android.app.Application
import com.brink.podcast.model.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.Qualifier
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.Dispatcher
import java.io.File

internal val NetworkJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class ImageHttpClient

private const val DEFAULT_USER_AGENT = "BrinkPodcast/1.0 (Android)"
private const val MAX_CONCURRENT_REQUESTS = 64
private const val MAX_CONCURRENT_REQUESTS_PER_HOST = 16
private const val HTTP_CACHE_SIZE_BYTES = 20L * 1024L * 1024L
private const val REQUEST_TIMEOUT_MS = 20_000L
private const val CONNECT_TIMEOUT_MS = 10_000L
private const val SOCKET_TIMEOUT_MS = 15_000L
private const val IMAGE_REQUEST_TIMEOUT_MS = 15_000L
private const val IMAGE_SOCKET_TIMEOUT_MS = 10_000L
private const val MAX_RETRIES = 2

@BindingContainer
@ContributesTo(AppScope::class)
object NetworkProviders {

    @SingleIn(AppScope::class)
    @Provides
    fun provideHttpClient(application: Application): HttpClient = HttpClient(OkHttp) {
        engine {
            config {
                cache(Cache(File(application.cacheDir, "http_cache"), HTTP_CACHE_SIZE_BYTES))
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
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            socketTimeoutMillis = SOCKET_TIMEOUT_MS
        }
        install(HttpRequestRetry) {
            maxRetries = MAX_RETRIES
            retryIf { request, response ->
                request.method == HttpMethod.Get && response.status.value in 500..599
            }
            retryOnExceptionIf { request, cause ->
                request.method == HttpMethod.Get && cause is java.io.IOException
            }
            exponentialDelay()
        }
        followRedirects = true
    }

    @SingleIn(AppScope::class)
    @ImageHttpClient
    @Provides
    fun provideImageHttpClient(): HttpClient = HttpClient(OkHttp) {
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
            requestTimeoutMillis = IMAGE_REQUEST_TIMEOUT_MS
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            socketTimeoutMillis = IMAGE_SOCKET_TIMEOUT_MS
        }
        followRedirects = true
    }
}
