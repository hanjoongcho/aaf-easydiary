package me.blog.korn123.easydiary.presentation.markdown

import java.net.URI

/**
 * What a tap on a link inside a document shown by [MarkDownViewerActivity] should open.
 */
sealed interface MarkdownLinkTarget {
    /**
     * Another markdown document fetched into the in-app viewer. [title] is the viewer's page title, which is
     * also its cache file name.
     */
    data class InApp(
        val url: String,
        val title: String,
    ) : MarkdownLinkTarget

    /**
     * Any other web address, opened in the browser.
     */
    data class External(
        val url: String,
    ) : MarkdownLinkTarget

    /**
     * An in-page anchor (`#section`) that scrolls to a heading of the document already in view.
     */
    data class Anchor(
        val id: String,
    ) : MarkdownLinkTarget
}

/**
 * Resolves the links written in the settings manual and the other documents the in-app viewer shows.
 *
 * - An in-page anchor (`#section`) targets a heading of the current document, which the viewer scrolls to.
 * - A relative path (another manual page, `../../faq/faq_ko.md`, `../../../PRIVACY_ko.md`) is resolved against
 *   the document in view. When the result is a `.md` file it opens in the viewer, titled after its file name
 *   without the extension. The title is also the cache file name, so deriving it from the file keeps each
 *   opened document on its own cache file without changing the FAQ / Privacy / Licenses titles.
 * - An absolute `http(s)` link opens in the browser, as the manual's wiki links expect.
 */
object MarkdownLinkResolver {
    private val SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

    fun resolve(
        pageUrl: String,
        link: String,
    ): MarkdownLinkTarget? {
        val trimmed = link.trim()
        if (trimmed.isEmpty()) return null
        MarkdownAnchor.anchorIdFromLink(trimmed)?.let { anchorId ->
            return MarkdownLinkTarget.Anchor(anchorId)
        }

        if (isHttpUrl(trimmed)) return MarkdownLinkTarget.External(trimmed)
        // Schemes other than http(s) (mailto:, telephony, app deep links) are not part of the manual.
        if (SCHEME.containsMatchIn(trimmed)) return null

        val path = trimmed.substringBefore('#').substringBefore('?')
        if (path.isEmpty()) return null

        val resolved =
            try {
                URI(pageUrl).resolve(path).toString()
            } catch (e: Exception) {
                return null
            }
        if (!isHttpUrl(resolved)) return null

        return if (resolved.endsWith(".md", ignoreCase = true)) {
            MarkdownLinkTarget.InApp(resolved, titleFromUrl(resolved))
        } else {
            MarkdownLinkTarget.External(resolved)
        }
    }

    private fun isHttpUrl(url: String): Boolean =
        url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

    private fun titleFromUrl(url: String): String {
        val fileName = url.substringBefore('#').substringBefore('?').substringAfterLast('/')
        return if (fileName.endsWith(".md", ignoreCase = true)) fileName.dropLast(3) else fileName
    }
}
