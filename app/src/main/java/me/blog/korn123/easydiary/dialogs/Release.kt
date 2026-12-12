package me.blog.korn123.easydiary.dialogs

/**
 * One row of the "what's new" list: the version code the note belongs to and the `strings.xml`
 * entry that holds it.
 *
 * Adapted from Simple-Commons' `Release` model; it lives in the app's own `dialogs` package
 * since #359 4.2.
 */
data class Release(val id: Int, val textId: Int)
