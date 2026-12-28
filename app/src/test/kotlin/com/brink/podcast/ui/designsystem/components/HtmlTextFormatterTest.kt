package com.brink.podcast.ui.designsystem.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class HtmlTextFormatterTest {

    @Test
    fun parseHtmlShowNotes_stripsTagsDecodesEntitiesAndPreservesLinks() {
        val raw = """<p>US President Donald Trump &amp; Xi Jinping dined at the G20.</p>""" +
            """<br><p><strong>Mentioned in this podcast:</strong></p>""" +
            """<p><u><a href="https://www.ft.com/content/abc?token=1&amp;segmentId=2" """ +
            """rel="noopener noreferrer" target="_blank">Trump-Xi bonhomie</a></u></p>"""

        val parsed = parseHtmlShowNotes(raw = raw, linkColor = Color.White)

        assertFalse("Should not contain raw HTML tags", parsed.text.contains("<p>"))
        assertFalse("Should not contain raw href attributes", parsed.text.contains("href="))
        assertTrue("Should decode &amp;", parsed.text.contains("Trump & Xi Jinping"))
        assertTrue("Should keep anchor text", parsed.text.contains("Trump-Xi bonhomie"))
        assertFalse("Should trim trailing whitespace", parsed.text.endsWith("\n"))

        val links = parsed.getLinkAnnotations(0, parsed.length)
        assertEquals(1, links.size)
    }

    @Test
    fun parseHtmlShowNotes_stripsEmbeddedHtmlColorsForCanvasReadability() {
        val raw = """<p>The EU moved to reset ties.</p>""" +
            """<p style="color:grey; font-size:0.75em;">Hosted on Acast. See """ +
            """<a style="color:grey;" href="https://acast.com/privacy">acast.com/privacy</a> """ +
            """for more information.</p>"""

        val parsed = parseHtmlShowNotes(raw = raw, linkColor = Color.White)

        assertTrue(parsed.text.contains("Hosted on Acast."))
        assertTrue(
            "Embedded HTML foreground colors should be stripped",
            parsed.spanStyles.none { it.item.color != Color.Unspecified },
        )
        assertTrue(
            "Embedded HTML background colors should be stripped",
            parsed.spanStyles.none { it.item.background != Color.Unspecified },
        )
        assertEquals(1, parsed.getLinkAnnotations(0, parsed.length).size)
    }

    @Test
    fun parseHtmlShowNotes_preservesPlainTextNewlines() {
        val raw = "Line one.\n\nLine two."
        val parsed = parseHtmlShowNotes(raw = raw, linkColor = Color.White)
        assertEquals("Line one.\n\nLine two.", parsed.text)
    }

    @Test
    fun stripHtmlToPlainText_producesCleanSingleLinePreview() {
        val raw = "<p>First sentence.</p><br><p><strong>Second</strong> &amp; third.</p>"
        val plain = stripHtmlToPlainText(raw)
        assertEquals("First sentence. Second & third.", plain)
    }
}
