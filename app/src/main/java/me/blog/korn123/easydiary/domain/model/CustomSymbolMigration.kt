package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.helper.USER_CUSTOM_SYMBOL_DIRECTORY

/**
 * One symbol the one-time migration writes, built from a photo of the easter egg diary (issue #352).
 *
 * [sourceImagePath] is the diary photo the symbol is copied from and [imagePath] the copy under
 * [USER_CUSTOM_SYMBOL_DIRECTORY]. The photo itself is left where it is: the easter egg diary keeps its own
 * attachments, so the migration can be inspected and the old behaviour stays intact if it fails.
 */
data class CustomSymbolMigrationItem(
    val sequence: Int,
    val category: String,
    val description: String,
    val sourceImagePath: String,
    val imagePath: String,
    val createdAt: Long,
)

/**
 * Decides which rows the migration of the easter egg symbols writes (issue #352).
 *
 * The existing symbols are addressed by their position in the list of the easter egg diary's photos, which is what a
 * diary's sequence already means today: the symbol of [SYMBOL_USER_CUSTOM_START] + index. Keeping that number is the whole point of the migration — the diaries that
 * carry it must show the same picture afterwards — so a photo that cannot be copied leaves its number unused
 * instead of shifting the symbols after it.
 *
 * Every migrated symbol is written without a name (issue #353). The easter egg symbols never had one: what the app
 * kept beside each photo was the name of the file it saved, a UUID the diary photo of this app is stored under, and
 * that is not a name the user chose. A symbol the user did not name is listed with an empty name, so the tiles of the
 * migration carry no line under them until the user gives one a name.
 *
 * Pure Kotlin, so the numbering, the skipping and the empty names can be checked on the JVM.
 */
object CustomSymbolMigration {
    private const val DEFAULT_EXTENSION = "jpg"

    /**
     * The rows to write.
     *
     * @param sourceImagePaths the photos of the easter egg diary in their stored order, as paths relative to the
     * application data directory, with `null` for a photo whose file is gone.
     * @param storedSequences the numbers the table already holds. Those rows are left alone, which is what makes a
     * second run of the migration (after an interrupted one) add only what is missing.
     * @param createdAt the moment the migration runs, stored with every row it writes.
     */
    fun plan(
        sourceImagePaths: List<String?>,
        storedSequences: Set<Int>,
        createdAt: Long,
    ): List<CustomSymbolMigrationItem> =
        sourceImagePaths.mapIndexedNotNull { index, sourceImagePath ->
            if (sourceImagePath == null) return@mapIndexedNotNull null
            val sequence = SYMBOL_USER_CUSTOM_START + index
            if (sequence in storedSequences) return@mapIndexedNotNull null
            val fileName = sourceImagePath.substringAfterLast('/')
            CustomSymbolMigrationItem(
                sequence = sequence,
                category = CustomSymbolCategory.CUSTOM,
                description = "",
                sourceImagePath = sourceImagePath,
                imagePath = USER_CUSTOM_SYMBOL_DIRECTORY + "legacy_$sequence.${extensionOf(fileName)}",
                createdAt = createdAt,
            )
        }

    private fun extensionOf(fileName: String): String =
        fileName
            .substringAfterLast('.', "")
            .trim()
            .lowercase()
            .ifEmpty { DEFAULT_EXTENSION }
}
