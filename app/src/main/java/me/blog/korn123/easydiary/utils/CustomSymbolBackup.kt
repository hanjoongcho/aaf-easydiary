package me.blog.korn123.easydiary.utils

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import me.blog.korn123.easydiary.domain.model.CustomSymbol

/**
 * The custom symbols of a database export (issue #352).
 *
 * `generateRoomDataMap()` lists every table by hand, so a new table is not written to a backup by itself: the symbols
 * travel under [KEY] with the same Gson shape as the other collections of the export, and [plan] says what a restore
 * found there.
 *
 * The key is younger than the export itself. A file written before database version 11 has no `custom_symbols` table,
 * so it carries neither the key nor any symbol, and [plan] reports [CustomSymbolRestore.Unchanged]. That answer is
 * about the file, not about the table of this device: the diaries of such a file were written with the numbers the
 * one-time migration of the easter egg photos hands out, so the restore clears the table and runs that migration again
 * against the diaries of the file (see `Context.importRoomData`). Keeping the symbols that are here would show a
 * picture and a name the backup never held. A key that is present always decides the table, empty or not: the user
 * of the backup may have deleted every symbol, and a restore that kept the newer ones would not be the state that was
 * saved.
 *
 * Pure Kotlin, so the shape of the key and the reading of an older file can be checked on the JVM.
 */
object CustomSymbolBackup {
    /** The key the export writes the `custom_symbols` table under, next to `DIARY` and `TAGS`. */
    const val KEY = "CUSTOM_SYMBOL"

    /**
     * What a restore should do with the table of this device, read from the map of [exportRoomData].
     *
     * @param dataMap the export as a JSON map. Its value under [KEY] is a list of rows, `null` when the file predates
     * the table, and nothing usable when the key was damaged - which is read as a file without the table rather than
     * failing a restore that has already written the diaries of the file.
     */
    fun plan(
        gson: Gson,
        dataMap: Map<String, Any>,
    ): CustomSymbolRestore {
        val value = dataMap[KEY] ?: return CustomSymbolRestore.Unchanged
        val symbols: List<CustomSymbol> =
            try {
                gson.fromJson(gson.toJson(value), object : TypeToken<List<CustomSymbol>>() {}.type)
            } catch (e: Exception) {
                return CustomSymbolRestore.Unchanged
            }
        return CustomSymbolRestore.Replace(symbols)
    }
}

/** What a restore of a database export does with `custom_symbols` (issue #352). */
sealed interface CustomSymbolRestore {
    /**
     * The export says nothing about the table: a file written before the table existed, or a key this version cannot
     * read. What the `custom_symbols` of this device become is the caller's decision - the restore of a database export
     * clears them and rebuilds them from the easter egg diary of the file rather than keeping the ones that are here.
     */
    data object Unchanged : CustomSymbolRestore

    /** The export holds the table; [symbols] is exactly what it held, and empty when it held no symbol. */
    data class Replace(
        val symbols: List<CustomSymbol>,
    ) : CustomSymbolRestore
}
