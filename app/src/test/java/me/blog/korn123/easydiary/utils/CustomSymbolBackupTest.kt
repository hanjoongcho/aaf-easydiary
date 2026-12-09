package me.blog.korn123.easydiary.utils

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import me.blog.korn123.easydiary.domain.model.CustomSymbol
import me.blog.korn123.easydiary.domain.model.CustomSymbolCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The custom symbols in the backup file of the diary database (issue #352).
 *
 * `generateRoomDataMap()` lists every table by hand, so the symbols only travel when they are written under a key of
 * their own, and the restore of that key has to tell three cases apart: a file that holds the table, a file that holds
 * an empty one (the user deleted every symbol), and a file written before the table existed. The last one is
 * [CustomSymbolRestore.Unchanged], which is only about the file: `Context.importRoomData` clears the table of this
 * device for it and rebuilds the symbols from the easter egg diary of that file.
 */
class CustomSymbolBackupTest {
    private val gson = Gson()

    @Test
    fun `the symbols of a backup are read back exactly as they were written`() {
        val symbols =
            listOf(
                CustomSymbol(
                    sequence = 10001,
                    category = CustomSymbolCategory.WEATHER,
                    description = "sunny day",
                    imagePath = "AAFactory/EasyDiary/CustomSymbols/10001-5f0c.jpg",
                    createdAt = 1_766_000_000_000L,
                ),
                CustomSymbol(
                    sequence = 10007,
                    category = CustomSymbolCategory.CUSTOM,
                    description = "my car",
                    imagePath = "AAFactory/EasyDiary/CustomSymbols/10007-2b9a.jpg",
                    createdAt = 1_766_000_120_000L,
                ),
            )

        val dataMap = readExport(gson.toJson(mapOf(CustomSymbolBackup.KEY to symbols)))

        assertEquals(
            CustomSymbolRestore.Replace(symbols),
            CustomSymbolBackup.plan(gson, dataMap),
        )
    }

    @Test
    fun `a file written before the table existed says nothing about the symbols`() {
        val dataMap =
            readExport(
                """
                {
                  "DIARY": [
                    {"diaryId": 3, "title": "old entry", "contents": "body", "symbolSequence": 10002}
                  ],
                  "PREFERENCE": {"setting_font_size": 30}
                }
                """.trimIndent(),
            )

        assertEquals(CustomSymbolRestore.Unchanged, CustomSymbolBackup.plan(gson, dataMap))
    }

    @Test
    fun `a key that holds no symbol empties the table`() {
        // The user may have deleted every symbol before the backup was written, which is a state of its own: the
        // symbols of this device are not kept because the backup has none.
        val dataMap = readExport("""{"CUSTOM_SYMBOL": []}""")

        assertEquals(
            CustomSymbolRestore.Replace(emptyList()),
            CustomSymbolBackup.plan(gson, dataMap),
        )
    }

    @Test
    fun `a null under the key is a file without the table`() {
        val dataMap = readExport("""{"CUSTOM_SYMBOL": null}""")

        assertEquals(CustomSymbolRestore.Unchanged, CustomSymbolBackup.plan(gson, dataMap))
    }

    @Test
    fun `a damaged key does not fail the restore of the rest of the file`() {
        // The diaries of the file are written before the symbols are read, so a key this version cannot read is
        // reported as a file without the table rather than as a failed restore.
        val dataMap = readExport("""{"CUSTOM_SYMBOL": "not a table"}""")

        assertEquals(CustomSymbolRestore.Unchanged, CustomSymbolBackup.plan(gson, dataMap))
    }

    @Test
    fun `the key is written next to the tables of the export`() {
        val symbols = listOf(CustomSymbol(sequence = 10001, description = "sunny day"))
        val json = gson.toJson(mapOf("DIARY" to emptyList<Any>(), CustomSymbolBackup.KEY to symbols))

        assertTrue(json.contains("\"CUSTOM_SYMBOL\""))
        assertTrue(CustomSymbolBackup.plan(gson, readExport(json)) is CustomSymbolRestore.Replace)
    }

    /** The export as `importRoomData()` reads it, where every number of the file arrives as a [Double]. */
    private fun readExport(json: String): Map<String, Any> =
        gson.fromJson(json, object : TypeToken<Map<String, Any>>() {}.type)
}
