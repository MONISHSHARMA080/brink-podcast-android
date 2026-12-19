package com.brink.podcast.ui.designsystem.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.text.HtmlCompat

private val WhitespaceRunRegex = Regex("""\s+""")
private val HtmlTagRegex = Regex("""<[a-zA-Z/!][^>]*>""")
private val HtmlEntityRegex = Regex("""&(?:#\d+|#x[0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]+);""")
private val ExcessBlankLinesRegex = Regex("""(\s*<br\s*/?>\s*){3,}""", RegexOption.IGNORE_CASE)

/**
 * Parses HTML podcast show notes into a Compose [AnnotatedString] with clickable links,
 * bold/italic formatting, and decoded HTML entities. Plain-text descriptions without HTML
 * tags or entities are returned verbatim (trimmed) so author newlines are preserved.
 */
fun parseHtmlShowNotes(
    raw: String,
    linkColor: Color,
): AnnotatedString {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return AnnotatedString("")

    val hasHtmlTags = HtmlTagRegex.containsMatchIn(trimmed)
    val hasEntities = HtmlEntityRegex.containsMatchIn(trimmed)
    if (!hasHtmlTags && !hasEntities) {
        return AnnotatedString(trimmed)
    }

    val htmlInput = if (hasHtmlTags) {
        ExcessBlankLinesRegex.replace(trimmed, "<br><br>")
    } else {
        trimmed.replace("\n", "<br>")
    }

    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = linkColor,
            textDecoration = TextDecoration.Underline,
        ),
    )

    return AnnotatedString.fromHtml(
        htmlString = htmlInput,
        linkStyles = linkStyles,
    ).trimWhitespace()
}

/**
 * Strips HTML markup and decodes entities into clean, single-spaced plain text
 * suitable for 2–3 line preview rows in Library and Podcast Detail.
 */
fun stripHtmlToPlainText(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""

    if (!HtmlTagRegex.containsMatchIn(trimmed) && !HtmlEntityRegex.containsMatchIn(trimmed)) {
        return WhitespaceRunRegex.replace(trimmed, " ").trim()
    }

    val decoded = HtmlCompat.fromHtml(trimmed, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
    return WhitespaceRunRegex.replace(decoded, " ").trim()
}

private fun AnnotatedString.trimWhitespace(): AnnotatedString {
    var start = 0
    var end = length
    while (start < end && this[start].isWhitespace()) {
        start++
    }
    while (end > start && this[end - 1].isWhitespace()) {
        end--
    }
    return if (start == 0 && end == length) this else subSequence(start, end)
}
