package me.blog.korn123.easydiary.presentation.markdown

import android.text.Spanned
import io.noties.markwon.core.spans.HeadingSpan
import java.io.ByteArrayOutputStream
import java.util.Locale

/**
 * Resolves the in-page anchors (`#section`) of a markdown document to the heading they point at.
 *
 * GitHub builds a heading's anchor id from its text: lowercase, punctuation dropped, spaces turned into
 * hyphens, and a `-1`, `-2` suffix for repeated headings. The settings manual's table of contents links are
 * written with those ids, so the same slug is rebuilt from the headings Markwon rendered into the [Spanned]
 * text of the viewer.
 */
object MarkdownAnchor {
    /**
     * The anchor id of an in-page link (`#section`), or null when [link] does not point inside the document.
     * Percent-encoded ids such as `#%ED%95%9C%EB%88%88%EC%97%90-%EB%B3%B4%EA%B8%B0` are decoded to text.
     */
    fun anchorIdFromLink(link: String): String? {
        val trimmed = link.trim()
        if (!trimmed.startsWith("#")) return null
        val raw = trimmed.substring(1)
        if (raw.isEmpty()) return null
        return percentDecode(raw)
    }

    /**
     * The character offset where the heading with the anchor id [anchorId] starts in the rendered [text], or
     * null when no heading matches. Headings are read from Markwon's [HeadingSpan] in document order so that
     * repeated headings receive the same `-1`, `-2` suffixes GitHub gives them.
     */
    fun findHeadingOffset(
        text: Spanned,
        anchorId: String,
    ): Int? {
        val spans = text.getSpans(0, text.length, HeadingSpan::class.java) ?: return null
        if (spans.isEmpty()) return null
        val occurrences = HashMap<String, Int>()
        return spans
            .sortedBy { text.getSpanStart(it) }
            .firstNotNullOfOrNull { span ->
                val start = text.getSpanStart(span)
                val end = text.getSpanEnd(span)
                if (start < 0 || end <= start) return@firstNotNullOfOrNull null
                val slug = uniqueSlug(slugify(text.subSequence(start, end).toString()), occurrences)
                if (slug == anchorId) start else null
            }
    }

    /**
     * GitHub's heading slug for [heading], without the duplicate suffix: lowercase, keep letters, marks,
     * numbers, `_` and `-`, turn each space into `-` and drop everything else. Korean and other Unicode letters
     * are kept as they are.
     */
    fun slugify(heading: String): String {
        val lowered = heading.trim().lowercase(Locale.ROOT)
        val slug = StringBuilder(lowered.length)
        var index = 0
        while (index < lowered.length) {
            val codePoint = lowered.codePointAt(index)
            index += Character.charCount(codePoint)
            when {
                codePoint == ' '.code || codePoint == '-'.code -> slug.appendCodePoint(codePoint)
                isSlugWordCodePoint(codePoint) -> slug.appendCodePoint(codePoint)
            }
        }
        return slug.toString().replace(' ', '-')
    }

    /**
     * The next slug for a heading: the first `Foo` becomes `foo`, the second `foo-1`, the third `foo-2`, as
     * GitHub numbers repeated headings. [occurrences] keeps count over the whole document.
     */
    private fun uniqueSlug(
        base: String,
        occurrences: MutableMap<String, Int>,
    ): String {
        var slug = base
        while (occurrences.containsKey(slug)) {
            val count = (occurrences[base] ?: 0) + 1
            occurrences[base] = count
            slug = "$base-$count"
        }
        occurrences[slug] = 0
        return slug
    }

    private fun isSlugWordCodePoint(codePoint: Int): Boolean =
        when (Character.getType(codePoint)) {
            Character.UPPERCASE_LETTER.toInt(),
            Character.LOWERCASE_LETTER.toInt(),
            Character.TITLECASE_LETTER.toInt(),
            Character.MODIFIER_LETTER.toInt(),
            Character.OTHER_LETTER.toInt(),
            Character.NON_SPACING_MARK.toInt(),
            Character.COMBINING_SPACING_MARK.toInt(),
            Character.ENCLOSING_MARK.toInt(),
            Character.DECIMAL_DIGIT_NUMBER.toInt(),
            Character.LETTER_NUMBER.toInt(),
            Character.OTHER_NUMBER.toInt(),
            Character.CONNECTOR_PUNCTUATION.toInt(),
            -> true

            else -> false
        }

    private fun percentDecode(value: String): String {
        if ('%' !in value) return value
        val bytes = ByteArrayOutputStream(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '%' && index + 2 < value.length) {
                val decoded = value.substring(index + 1, index + 3).toIntOrNull(16)
                if (decoded != null) {
                    bytes.write(decoded)
                    index += 3
                    continue
                }
            }
            val codePoint = value.codePointAt(index)
            bytes.write(String(Character.toChars(codePoint)).toByteArray(Charsets.UTF_8))
            index += Character.charCount(codePoint)
        }
        return bytes.toByteArray().toString(Charsets.UTF_8)
    }
}
