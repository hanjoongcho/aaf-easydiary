package me.blog.korn123.easydiary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test suite for the file a [PhotoUri] points at (v1.4.366 crash on sharing a locked diary's photo).
 *
 * [PhotoUri.getFilePath] maps every photo into the Photos directory of the app data directory. A photo
 * without a name of its own - the empty path a locked diary carries, or a damaged row - resolves to the
 * directory itself, which FileProvider refuses to hand out. [PhotoUri.hasPhotoFile] tells those apart.
 */
class PhotoUriTest {
    private val photoDirectory = "/AAFactory/EasyDiary/Photos/"

    @Test
    fun `photo stored in the app data directory has a photo file`() {
        val photo = PhotoUri("file:/data/user/0/me.blog.korn123.easydiary${photoDirectory}1c9b5b2e-aaaa", "image/jpeg")

        assertTrue(photo.hasPhotoFile())
        assertEquals("${photoDirectory}1c9b5b2e-aaaa", photo.getFilePath())
    }

    @Test
    fun `photo picked from the gallery has a photo file named by its last segment`() {
        val photo = PhotoUri("content://media/external/images/media/123", "image/png")

        assertTrue(photo.hasPhotoFile())
        assertEquals("${photoDirectory}123", photo.getFilePath())
    }

    @Test
    fun `photo of a locked diary has no photo file`() {
        // Diary.photoUrisWithEncryptionPolicy replaces every path of an encrypted diary with an empty one.
        val locked = PhotoUri("")

        assertFalse(locked.hasPhotoFile())
        assertTrue(locked.isEncrypt())
        assertEquals(photoDirectory, locked.getFilePath())
    }

    @Test
    fun `photo without a usable name has no photo file`() {
        listOf(null, "", "/", "file:/data/user/0/me.blog.korn123.easydiary$photoDirectory", ".", "..", "file:/tmp/..")
            .forEach { path ->
                assertFalse("path=$path", PhotoUri(path).hasPhotoFile())
            }
    }
}
