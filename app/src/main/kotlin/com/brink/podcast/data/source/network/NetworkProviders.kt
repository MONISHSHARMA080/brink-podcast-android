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
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

private val NetworkJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

private const val DEFAULT_USER_AGENT = "BrinkPodcast/1.0 (Android)"

@BindingContainer
@ContributesTo(AppScope::class)
object NetworkProviders {

    @SingleIn(AppScope::class)
    @Provides
    fun provideHttpClient(): HttpClient = HttpClient(OkHttp) {
        expectSuccess = true
        install(DefaultRequest) {
            header(HttpHeaders.UserAgent, DEFAULT_USER_AGENT)
        }
        install(ContentNegotiation) {
            json(NetworkJson)
            json(NetworkJson, contentType = ContentType.Text.JavaScript)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 45_000L
            connectTimeoutMillis = 15_000L
            socketTimeoutMillis = 30_000L
        }
        install(Logging) {
            level = LogLevel.HEADERS
        }
        followRedirects = true
    }
}
