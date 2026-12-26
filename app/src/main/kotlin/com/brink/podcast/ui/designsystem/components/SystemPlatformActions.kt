package com.brink.podcast.ui.designsystem.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast

object SystemPlatformActions {

    private const val ACTION_LAUNCH_MEDIA_OUTPUT_DIALOG =
        "com.android.systemui.action.LAUNCH_MEDIA_OUTPUT_DIALOG"
    private const val EXTRA_PACKAGE_NAME = "package_name"

    fun shareEpisode(context: Context, episode: Episode) {
        val timestampPart = if (episode.positionMs > 0L) {
            " at ${formatDuration(episode.positionMs)}"
        } else {
            ""
        }
        val body = buildString {
            append("${episode.title} — ${episode.podcastTitle}$timestampPart")
            if (episode.audioUrl.isNotBlank()) {
                append("\n")
                append(episode.audioUrl)
            }
        }
        launchShareSheet(context, subject = episode.title, body = body, chooserTitle = "Share Episode")
    }

    fun sharePodcast(context: Context, podcast: Podcast) {
        val body = buildString {
            val authorSuffix = podcast.author.takeIf { it.isNotBlank() }?.let { " by $it" }.orEmpty()
            append("${podcast.title}$authorSuffix")
            if (podcast.feedUrl.isNotBlank()) {
                append("\n")
                append(podcast.feedUrl)
            }
        }
        launchShareSheet(context, subject = podcast.title, body = body, chooserTitle = "Share Podcast")
    }

    private fun launchShareSheet(
        context: Context,
        subject: String,
        body: String,
        chooserTitle: String,
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        val _ = runCatching { context.startActivity(chooser) }
    }

    fun openAudioOutputSwitcher(context: Context) {
        val launchedDialog = runCatching {
            val dialogIntent = Intent(ACTION_LAUNCH_MEDIA_OUTPUT_DIALOG).apply {
                putExtra(EXTRA_PACKAGE_NAME, context.packageName)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(dialogIntent)
        }.isSuccess

        if (!launchedDialog) {
            val _ = runCatching {
                val fallbackIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(fallbackIntent)
            }
        }
    }
}
