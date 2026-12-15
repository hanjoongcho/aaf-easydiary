package me.blog.korn123.easydiary.presentation.photoviewer

import android.content.Intent
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_INDEX
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_MIME_TYPES
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_URIS

/**
 * Hands the photos of an entry to [PhotoViewPagerActivity] (issue #417).
 *
 * The screen reads the photos of a stored diary by its sequence, which is what the reading screen has. An editor does
 * not: the photo the user picked a moment ago is not stored yet, and the photo whose removal they asked for is still
 * part of the entry until it is saved. So the editor passes the photos themselves, exactly as it would store them.
 *
 * [PhotoUri] is not `Parcelable` and this project has no `kotlin-parcelize`, so the list travels as two parallel
 * string lists - the paths and their mime types, one entry per position - and the position of the photo the screen
 * opens on in the existing `DIARY_ATTACH_PHOTO_INDEX`. Both halves are written and read here, so a position means the
 * same thing on the two sides even when a path or a mime type is missing.
 */
object PhotoViewerExtras {
    /**
     * Writes [photos] and the position of the one to show first into [intent].
     *
     * A path or a mime type that is `null` is written as an empty string rather than left out, so the two lists keep
     * the same length and a photo keeps its position.
     */
    fun putPhotos(
        intent: Intent,
        photos: List<PhotoUri>,
        initialIndex: Int,
    ) {
        intent.putStringArrayListExtra(DIARY_ATTACH_PHOTO_URIS, ArrayList(photos.map { it.photoUri.orEmpty() }))
        intent.putStringArrayListExtra(DIARY_ATTACH_PHOTO_MIME_TYPES, ArrayList(photos.map { it.mimeType.orEmpty() }))
        intent.putExtra(DIARY_ATTACH_PHOTO_INDEX, initialIndex)
    }

    /**
     * The photos written by [putPhotos], or `null` when the intent carries none.
     *
     * `null` is what tells the activity to take the reading screen's path and read the diary by its sequence; a list
     * that is present but empty is a list of no photos, and the screen then shows nothing.
     */
    fun photoUris(intent: Intent): List<PhotoUri>? {
        val paths = intent.getStringArrayListExtra(DIARY_ATTACH_PHOTO_URIS) ?: return null
        val mimeTypes = intent.getStringArrayListExtra(DIARY_ATTACH_PHOTO_MIME_TYPES)
        return paths.mapIndexed { index, path ->
            PhotoUri(
                photoUri = path,
                mimeType = mimeTypes?.getOrNull(index)?.takeIf { it.isNotEmpty() },
            )
        }
    }
}
