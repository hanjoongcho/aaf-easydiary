package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.extensions.getBaseName
import me.blog.korn123.easydiary.helper.CONTENT_URI_PREFIX
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY

data class PhotoUri(
    val photoUri: String? = null,
    val mimeType: String? = null,
) {
    fun isContentUri(): Boolean = photoUri?.startsWith(CONTENT_URI_PREFIX) == true

    fun getFilePath(): String = "$DIARY_PHOTO_DIRECTORY${photoUri?.getBaseName()}"

    /**
     * Whether this photo names a file of its own under [DIARY_PHOTO_DIRECTORY].
     *
     * An encrypted diary keeps the number of its photos but replaces every path with an empty one
     * (`Diary.photoUrisWithEncryptionPolicy`), and a damaged row can carry no path at all. For those
     * [getFilePath] still yields the Photos directory itself, which is no file: FileProvider refuses a
     * path outside its configured roots and throws `IllegalArgumentException`, so a screen offering to
     * share that photo would crash when the user taps share.
     */
    fun hasPhotoFile(): Boolean {
        val baseName = photoUri?.getBaseName() ?: return false
        // A name of "." or ".." resolves to the Photos directory or its parent instead of a photo file.
        return baseName.isNotEmpty() && baseName != "." && baseName != ".."
    }

    fun isEncrypt(): Boolean = photoUri?.isEmpty() ?: false
}
