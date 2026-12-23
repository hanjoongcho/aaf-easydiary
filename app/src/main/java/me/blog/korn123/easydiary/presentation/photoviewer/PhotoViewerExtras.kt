package me.blog.korn123.easydiary.presentation.photoviewer

import android.content.Intent
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_ALLOW_CROP
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_CROPPED_INDEXES
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_CROPPED_MIME_TYPES
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_CROPPED_URIS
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
 *
 * When the editor allows cropping ([putPhotos] with `allowCrop = true`), the viewer returns the photos it cropped as
 * another pair of parallel lists: the position in the handed-over list and the new photo written for it
 * ([putCropEdits] / [cropEdits]). The position is the one of the handed-over list, which the editor maps back to its
 * own `photoUris` (the list skips the removals still pending).
 */
object PhotoViewerExtras {
    /**
     * Writes [photos] and the position of the one to show first into [intent].
     *
     * A path or a mime type that is `null` is written as an empty string rather than left out, so the two lists keep
     * the same length and a photo keeps its position.
     *
     * [allowCrop] shows the crop action in the viewer; only the editor sets it (`BaseDiaryEditingActivity`), so the
     * reading screen never offers to crop a stored entry's photo.
     */
    fun putPhotos(
        intent: Intent,
        photos: List<PhotoUri>,
        initialIndex: Int,
        allowCrop: Boolean = false,
    ) {
        intent.putStringArrayListExtra(DIARY_ATTACH_PHOTO_URIS, ArrayList(photos.map { it.photoUri.orEmpty() }))
        intent.putStringArrayListExtra(DIARY_ATTACH_PHOTO_MIME_TYPES, ArrayList(photos.map { it.mimeType.orEmpty() }))
        intent.putExtra(DIARY_ATTACH_PHOTO_INDEX, initialIndex)
        intent.putExtra(DIARY_ATTACH_PHOTO_ALLOW_CROP, allowCrop)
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

    /** Whether the viewer was opened with the crop action ([putPhotos] with `allowCrop = true`). */
    fun isCropAllowed(intent: Intent?): Boolean = intent?.getBooleanExtra(DIARY_ATTACH_PHOTO_ALLOW_CROP, false) ?: false

    /**
     * Writes the photos the viewer cropped into [intent] as its activity result.
     *
     * [edits] maps the position in the list [putPhotos] handed over to the new photo written for it.
     */
    fun putCropEdits(
        intent: Intent,
        edits: Map<Int, PhotoUri>,
    ) {
        val indexes = edits.keys.sorted()
        intent.putIntegerArrayListExtra(DIARY_ATTACH_PHOTO_CROPPED_INDEXES, ArrayList(indexes))
        intent.putStringArrayListExtra(
            DIARY_ATTACH_PHOTO_CROPPED_URIS,
            ArrayList(indexes.map { edits.getValue(it).photoUri.orEmpty() }),
        )
        intent.putStringArrayListExtra(
            DIARY_ATTACH_PHOTO_CROPPED_MIME_TYPES,
            ArrayList(indexes.map { edits.getValue(it).mimeType.orEmpty() }),
        )
    }

    /**
     * The cropped photos written by [putCropEdits], as a map of the handed-over position to its new photo.
     *
     * An entry whose path is empty is skipped, so a result carrying nothing usable comes back as an empty map.
     */
    fun cropEdits(intent: Intent?): Map<Int, PhotoUri> {
        val indexes = intent?.getIntegerArrayListExtra(DIARY_ATTACH_PHOTO_CROPPED_INDEXES) ?: return emptyMap()
        val paths = intent.getStringArrayListExtra(DIARY_ATTACH_PHOTO_CROPPED_URIS) ?: return emptyMap()
        val mimeTypes = intent.getStringArrayListExtra(DIARY_ATTACH_PHOTO_CROPPED_MIME_TYPES)
        val edits = LinkedHashMap<Int, PhotoUri>()
        indexes.forEachIndexed { i, index ->
            val path = paths.getOrNull(i)?.takeIf { it.isNotEmpty() } ?: return@forEachIndexed
            edits[index] = PhotoUri(photoUri = path, mimeType = mimeTypes?.getOrNull(i)?.takeIf { it.isNotEmpty() })
        }
        return edits
    }
}
