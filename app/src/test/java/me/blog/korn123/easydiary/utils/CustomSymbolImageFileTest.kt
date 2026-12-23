package me.blog.korn123.easydiary.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The GIF detection of a picked custom symbol picture (issue #352).
 *
 * The editor skips the crop dialog for a GIF and the repository copies its bytes as they are, and both ask here, so
 * the signatures of both GIF versions have to be recognised and a PNG or a file that is too short must not be.
 */
class CustomSymbolImageFileTest {
    @Test
    fun isGif_recognisesBothGifSignatures() {
        assertTrue(CustomSymbolImageFile.isGif(fileWith("GIF87a-and-the-rest")))
        assertTrue(CustomSymbolImageFile.isGif(fileWith("GIF89a-and-the-rest")))
    }

    @Test
    fun isGif_isFalseForAPng() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

        assertFalse(CustomSymbolImageFile.isGif(fileWith(pngHeader)))
    }

    @Test
    fun isGif_isFalseForAFileShorterThanTheSignatureOrMissing() {
        val directory = File(System.getProperty("java.io.tmpdir"), "custom-symbol-image-${System.nanoTime()}")
        directory.mkdirs()
        try {
            val short = File(directory, "short.img").apply { writeBytes("GIF".toByteArray(Charsets.US_ASCII)) }

            assertFalse(CustomSymbolImageFile.isGif(short))
            assertFalse(CustomSymbolImageFile.isGif(File(directory, "missing.img")))
        } finally {
            directory.deleteRecursively()
        }
    }

    private fun fileWith(content: String): File = fileWith(content.toByteArray(Charsets.US_ASCII))

    private fun fileWith(content: ByteArray): File {
        val directory = File(System.getProperty("java.io.tmpdir"), "custom-symbol-image-${System.nanoTime()}")
        directory.mkdirs()
        val file = File(directory, "picked.img").apply { writeBytes(content) }
        file.deleteOnExit()
        directory.deleteOnExit()
        return file
    }
}
