package com.brink.podcast

import com.brink.podcast.model.runSuspendCatching
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

class ArchitectureBoundaryTest {

    private val packageRoot: File by lazy {
        val candidates = listOf(
            File("src/main/kotlin/com/brink/podcast"),
            File("app/src/main/kotlin/com/brink/podcast"),
        )
        candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate main Kotlin source root")
    }

    @Test
    fun uiLayerNeverImportsDataSourceOrInfraInternals() {
        val forbidden = Regex(
            """^\s*import\s+(com\.brink\.podcast\.data\.source|androidx\.room|io\.ktor|androidx\.media3)\.""",
        )
        val violations = findViolations(File(packageRoot, "ui"), forbidden)
        assertTrue("UI layer boundary violations:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun dataAndPlaybackLayersNeverImportUiOrCompose() {
        val forbidden = Regex("""^\s*import\s+(com\.brink\.podcast\.ui|androidx\.compose)\.""")
        val violations = findViolations(File(packageRoot, "data"), forbidden) +
            findViolations(File(packageRoot, "playback"), forbidden)
        assertTrue("Data/playback boundary violations:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun modelLayerRemainsPureKotlin() {
        val forbidden = Regex("""^\s*import\s+(android|androidx|io\.ktor)\.""")
        val violations = findViolations(File(packageRoot, "model"), forbidden)
        assertTrue("Model layer purity violations:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun designSystemNeverImportsFeaturePackages() {
        val forbidden = Regex(
            """^\s*import\s+com\.brink\.podcast\.ui\.(home|library|search|settings|nowplaying|onboarding)\.""",
        )
        val violations = findViolations(File(packageRoot, "ui/designsystem"), forbidden)
        assertTrue("Design system boundary violations:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun globalScopeIsNeverUsed() {
        val forbidden = Regex("""\bGlobalScope\b""")
        val violations = findViolations(packageRoot, forbidden)
        assertTrue("GlobalScope usages found:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun boxWithConstraintsIsNeverUsedInUi() {
        val forbidden = Regex("""\bBoxWithConstraints\b""")
        val violations = findViolations(File(packageRoot, "ui"), forbidden)
        assertTrue("BoxWithConstraints usages found:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun rawRunCatchingIsNeverUsedInRepositoriesOrPlayback() {
        val forbidden = Regex("""(^|[^A-Za-z0-9_])runCatching\s*[\{\(]""")
        val violations = findViolations(File(packageRoot, "data/repository"), forbidden) +
            findViolations(File(packageRoot, "data/source"), forbidden) +
            findViolations(File(packageRoot, "playback"), forbidden)
        assertTrue("Raw runCatching usages found:\n${violations.joinToString("\n")}", violations.isEmpty())
    }

    @Test
    fun runSuspendCatchingCapturesRegularExceptions() {
        val result = runSuspendCatching { throw IllegalStateException("boom") }
        assertTrue(result.isFailure)
        assertEquals("boom", result.exceptionOrNull()?.message)
    }

    @Test
    fun runSuspendCatchingRethrowsCancellationException() {
        var rethrown = false
        try {
            runSuspendCatching { throw CancellationException("cancelled") }
        } catch (expected: CancellationException) {
            rethrown = expected.message == "cancelled"
        }
        assertTrue("CancellationException must be rethrown", rethrown)
    }

    private fun findViolations(root: File, pattern: Regex): List<String> {
        if (!root.isDirectory) return emptyList()
        return root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (pattern.containsMatchIn(line)) {
                        "${file.relativeTo(packageRoot)}:${index + 1}: ${line.trim()}"
                    } else {
                        null
                    }
                }.asSequence()
            }
            .toList()
    }
}
