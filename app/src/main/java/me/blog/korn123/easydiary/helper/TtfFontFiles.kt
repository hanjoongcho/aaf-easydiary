package me.blog.korn123.easydiary.helper

/**
 * The rules for picking a user TTF font file through the Storage Access Framework (SAF).
 *
 * SAF filters the picker by MIME type, not by file extension, and a provider decides which MIME type a `.ttf` file
 * reports. Most providers report it as `font/ttf` or one of the legacy font types below, so listing those grays out
 * other files where the provider classifies fonts correctly. Some file managers report every unknown binary file,
 * a `.ttf` among them, as `application/octet-stream`; with only the font types those files would be grayed out and
 * impossible to pick. [MIME_TYPE_BINARY] is therefore listed as well: the picker then shows other binary files too,
 * which is why the selection callback always checks the display name with [isTtfFileName] and refuses anything that
 * is not a `.ttf` file.
 */
internal object TtfFontFiles {
    private const val EXTENSION_TTF = ".ttf"

    /**
     * The MIME types passed to the SAF picker (`ActivityResultContracts.OpenDocument` puts them in
     * `Intent.EXTRA_MIME_TYPES` under the `* / *` type). No wildcard entry is included so the picker still hides
     * the files it can classify as something other than a font or generic binary.
     */
    val PICKER_MIME_TYPES: Array<String> =
        arrayOf(
            "font/ttf",
            "application/x-font-ttf",
            "application/x-font-truetype",
            // Fallback for providers that report `.ttf` as an unknown binary file; guarded by [isTtfFileName].
            MIME_TYPE_BINARY,
        )

    /** True when [displayName] ends with `.ttf`, ignoring the case of the extension (for example `NanumPen.TTF`). */
    fun isTtfFileName(displayName: String?): Boolean = displayName?.endsWith(EXTENSION_TTF, ignoreCase = true) == true

    /**
     * Returns every name in [existingNames] that spells [fileName] the same way ignoring letter case, keeping the
     * spelling stored in the font folder (`NanumPen.ttf` for `nanumpen.ttf`). The app's private storage is
     * case-sensitive, so files that differ only in case would otherwise sit side by side and be listed as separate
     * fonts. An empty list means the name is free.
     */
    fun findExistingNames(
        existingNames: Collection<String>,
        fileName: String,
    ): List<String> = existingNames.filter { it.equals(fileName, ignoreCase = true) }
}
