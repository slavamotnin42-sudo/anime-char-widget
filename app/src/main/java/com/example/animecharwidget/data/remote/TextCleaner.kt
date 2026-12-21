package com.example.animecharwidget.data.remote

import android.text.Html

object TextCleaner {
    private val SPOILER_REGEX = Regex("~!(.*?)!~", setOf(RegexOption.DOT_MATCHES_ALL))
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    private val MARKDOWN_BOLD_ITALIC_REGEX = Regex("(\\*\\*|__|\\*|_)(.*?)\\1")
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val MULTI_SPACE_REGEX = Regex("[ \\t]+")
    private val MULTI_NEWLINE_REGEX = Regex("\\n{3,}")

    fun clean(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var text = raw
            .replace(SPOILER_REGEX, "")
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(MARKDOWN_LINK_REGEX, "$1")
            .replace(MARKDOWN_BOLD_ITALIC_REGEX, "$2")
            .replace(HTML_TAG_REGEX, "")

        text = Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()

        return text
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()
    }
}
