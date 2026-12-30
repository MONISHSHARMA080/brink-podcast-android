package com.brink.podcast

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.brink.podcast.data.proto.ThemeModeProto
import com.brink.podcast.data.proto.UserSettingsProto
import com.brink.podcast.data.repository.UserSettingsSerializer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32], application = BrinkPodcastApplication::class)
class StartupAndProguardTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun freshLaunchRendersOnboardingWelcomeAndAdvancesToTopics() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Continue").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.mainClock.autoAdvance = false
        composeRule.mainClock.advanceTimeBy(400L)
        assertTrue(
            composeRule.onAllNodesWithText("What are you into?").fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun userSettingsSerializerRoundTripsPopulatedProto() = runBlocking {
        val original = UserSettingsProto.newBuilder()
            .setGlassiness(0.75f)
            .setThemeMode(ThemeModeProto.THEME_MODE_DARK)
            .setDefaultPlaybackSpeed(1.5f)
            .setSkipBackwardSeconds(15)
            .setSkipForwardSeconds(30)
            .setTrimSilence(true)
            .setVoiceBoost(true)
            .setOnboardingCompleted(true)
            .setSampleDataSeeded(true)
            .setLastPlayedEpisodeId("ep-42")
            .addRecentSearches("design")
            .build()

        val output = ByteArrayOutputStream()
        UserSettingsSerializer.writeTo(original, output)
        val restored = UserSettingsSerializer.readFrom(ByteArrayInputStream(output.toByteArray()))

        assertEquals(original, restored)
    }

    @Test
    fun proguardRulesPreserveGeneratedMessageLiteFields() {
        val proguardFile = listOf(
            File("proguard-rules.pro"),
            File("app/proguard-rules.pro"),
        ).firstOrNull { it.isFile } ?: error("Could not locate proguard-rules.pro")

        val rules = proguardFile.readText()
        assertTrue(
            "proguard-rules.pro must preserve GeneratedMessageLite fields for R8 release builds",
            rules.contains("extends com.google.protobuf.GeneratedMessageLite") && rules.contains("<fields>;"),
        )
    }
}
