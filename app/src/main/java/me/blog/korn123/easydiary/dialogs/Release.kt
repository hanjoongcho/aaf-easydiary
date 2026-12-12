package me.blog.korn123.easydiary.dialogs

/**
 * One row of the "what's new" list: the version code the note belongs to and the `strings.xml`
 * entry that holds it.
 *
 * Moved out of the vendored `com.simplemobiletools.commons` copy (#359 4.2).
 */
data class Release(val id: Int, val textId: Int)
