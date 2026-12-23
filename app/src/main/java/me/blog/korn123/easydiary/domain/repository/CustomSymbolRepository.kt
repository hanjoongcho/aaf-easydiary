package me.blog.korn123.easydiary.domain.repository

import kotlinx.coroutines.flow.Flow
import me.blog.korn123.easydiary.domain.model.CustomSymbol
import me.blog.korn123.easydiary.domain.model.SymbolPhotoCropTransform
import java.io.File

/**
 * Reads and writes the pictures the user added as diary symbols (issue #352).
 *
 * A symbol is reached by its sequence, which is the number a diary stores, so adding one hands out the next free
 * number rather than letting the database choose: the same number has to keep pointing at the same picture for the
 * diaries that already carry it. The image of a symbol lives under
 * [me.blog.korn123.easydiary.helper.USER_CUSTOM_SYMBOL_DIRECTORY], and removing a symbol removes that file as well.
 *
 * [migrateLegacyCustomSymbolsIfNeeded] is the one-time step that turns the symbols of the easter egg diary into rows
 * of this repository.
 *
 * Every write also refreshes [me.blog.korn123.easydiary.domain.model.CustomSymbolCache], the copy the screens draw a
 * symbol from without a query, so a reader never has to ask the database for the picture of a diary.
 */
interface CustomSymbolRepository {
    /** Every custom symbol, in sequence order, for the pickers. */
    fun observeAll(): Flow<List<CustomSymbol>>

    /**
     * Reads every symbol into [me.blog.korn123.easydiary.domain.model.CustomSymbolCache] and returns it.
     *
     * It is called at startup, before the diary list or a widget draws a symbol, so the icons of the diaries written
     * with a custom symbol resolve from the first frame.
     */
    suspend fun warmUpCache(): List<CustomSymbol>

    /** Every custom symbol, in sequence order, for the places that read them once (statistics, backup, widgets). */
    suspend fun getAllCustomSymbols(): List<CustomSymbol>

    /** The symbols of one tab, which is what the `+` tile of that tab adds to. */
    suspend fun getCustomSymbols(category: String): List<CustomSymbol>

    /** The symbol a diary points at, or `null` when the diary carries a built-in symbol or one that was deleted. */
    suspend fun getCustomSymbol(sequence: Int): CustomSymbol?

    /**
     * Adds the picture of [sourceFile] as a symbol of [category] and returns the row it stored.
     *
     * The picture is cropped to a square and scaled down before it is written, so a symbol costs a small file in the
     * backup rather than the full-size photo it came from. [sourceFile] itself is left as it is.
     *
     * [crop] is the square the user chose in the crop dialog of the editor (issue #352): the picture is turned by its
     * EXIF orientation first and then cut with these relative values, so the stored icon is the part the dialog
     * showed. `null` keeps the earlier behaviour of cutting the centre square, which is what a GIF (whose frames are
     * animated and are not cropped at all) and an edit that never opened the dialog get.
     *
     * @return the stored symbol, or `null` when the picture could not be read or written.
     */
    suspend fun addCustomSymbol(
        category: String,
        description: String,
        sourceFile: File,
        crop: SymbolPhotoCropTransform? = null,
    ): CustomSymbol?

    /** Changes the name or the tab of a stored symbol. The picture and the sequence stay as they are. */
    suspend fun updateCustomSymbol(symbol: CustomSymbol)

    /** Removes the symbol of [sequence] and the picture that belongs to it. */
    suspend fun deleteCustomSymbol(sequence: Int)

    /**
     * Replaces the whole table with [symbols], the symbols a restored backup holds (issue #352).
     *
     * A restore replaces the data it restores, so the rows of this device go first: the table afterwards is exactly
     * what the backup carried, including a backup that held no symbol at all. The pictures are left on disk - the
     * archive of a full backup restores the folder alongside the rows, and a database-only backup points at the
     * pictures of this device, which deleting would take away from symbols that are still shown.
     *
     * [me.blog.korn123.easydiary.domain.model.CustomSymbolCache] is refreshed, so the restored symbols are drawn from
     * the next frame the diary list is built.
     */
    suspend fun restoreCustomSymbols(symbols: List<CustomSymbol>)

    /**
     * Copies the symbols of the easter egg diary into this repository, once per installation (issue #352).
     *
     * Each photo keeps the sequence it already answers (`10001 + index`), so the diaries that carry it show the same
     * picture afterwards. The photo itself is copied, not moved: the easter egg diary keeps its attachments and the
     * old behaviour stays intact if anything goes wrong. A second call does nothing.
     */
    suspend fun migrateLegacyCustomSymbolsIfNeeded()
}
