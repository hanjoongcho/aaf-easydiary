package me.blog.korn123.easydiary.utils

import java.io.File
import java.io.FileInputStream

/**
 * The kind of a picture picked for a custom symbol, read from the bytes of the file (issue #352).
 *
 * The editor copies every picked picture into its cache as `.img`, so neither the name nor the MIME type of the
 * picker tells what the picture is. The signature at the start of the file does, and both the editor (which skips the
 * crop dialog for a moving picture) and the repository (which copies a GIF as it is instead of turning it into a
 * still PNG) ask here, so the two never disagree about which pictures are GIFs.
 */
object CustomSymbolImageFile {
    /** The six bytes `GIF87a` and `GIF89a` that open a GIF picture. */
    private const val GIF_HEADER_LENGTH = 6

    /** The signatures of the GIF versions Android decodes. */
    private val GIF_SIGNATURES = setOf("GIF87a", "GIF89a")

    /**
     * Whether [sourceFile] starts with the `GIF87a` or `GIF89a` signature of a GIF picture.
     *
     * A file that cannot be read is not a GIF: the caller then takes the still picture path, which reports the
     * unreadable picture the same way it always has.
     */
    fun isGif(sourceFile: File): Boolean {
        if (!sourceFile.isFile) return false
        return try {
            val header = ByteArray(GIF_HEADER_LENGTH)
            var read = 0
            FileInputStream(sourceFile).use { input ->
                while (read < header.size) {
                    val count = input.read(header, read, header.size - read)
                    if (count < 0) break
                    read += count
                }
            }
            read == GIF_HEADER_LENGTH && String(header, Charsets.US_ASCII) in GIF_SIGNATURES
        } catch (e: Exception) {
            false
        }
    }
}
