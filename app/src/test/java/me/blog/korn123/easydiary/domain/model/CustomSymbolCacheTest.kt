package me.blog.korn123.easydiary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The copy of `custom_symbols` the screens resolve a symbol from without a query (issue #352).
 *
 * What matters here is that the copy answers exactly what the table holds: a sequence that is stored finds its row,
 * a sequence that was deleted finds nothing (so the diary it was used on is drawn as the empty symbol), and the tab
 * of a symbol is the one the symbol picker adds to it.
 */
class CustomSymbolCacheTest {
    @Before
    fun clearCache() {
        CustomSymbolCache.replaceAll(emptyList())
    }

    @Test
    fun replaceAll_isTheOnlyThingTheCopiesRead() {
        CustomSymbolCache.replaceAll(listOf(SYMBOL_OF_WEATHER, SYMBOL_OF_CUSTOM))

        assertTrue(CustomSymbolCache.isLoaded)
        assertEquals(2, CustomSymbolCache.symbols().size)

        // A table with no symbol still counts as read: it is an installation that has added nothing yet.
        CustomSymbolCache.replaceAll(emptyList())
        assertTrue(CustomSymbolCache.isLoaded)
        assertTrue(CustomSymbolCache.symbols().isEmpty())
        assertTrue(CustomSymbolCache.descriptions().isEmpty())
    }

    @Test
    fun symbolOf_findsTheRowADiaryPointsAt() {
        CustomSymbolCache.replaceAll(listOf(SYMBOL_OF_WEATHER, SYMBOL_OF_CUSTOM))

        assertEquals("Puppy", CustomSymbolCache.symbolOf(10001)?.description)
        assertEquals("CustomSymbols/10001.jpg", CustomSymbolCache.imagePathOf(10001))
        assertNull(CustomSymbolCache.symbolOf(10003))
    }

    @Test
    fun aDeletedSymbolResolvesToNothing() {
        CustomSymbolCache.replaceAll(listOf(SYMBOL_OF_WEATHER, SYMBOL_OF_CUSTOM))

        // The second symbol is the one the user removed from the table, and the first keeps its own number.
        CustomSymbolCache.replaceAll(listOf(SYMBOL_OF_WEATHER))

        assertNull(CustomSymbolCache.symbolOf(SYMBOL_OF_CUSTOM.sequence))
        assertNull(CustomSymbolCache.imagePathOf(SYMBOL_OF_CUSTOM.sequence))
        assertEquals("Puppy", CustomSymbolCache.symbolOf(SYMBOL_OF_WEATHER.sequence)?.description)
    }

    @Test
    fun symbolsOf_keepsEachTabApart() {
        CustomSymbolCache.replaceAll(listOf(SYMBOL_OF_WEATHER, SYMBOL_OF_CUSTOM))

        assertEquals(listOf(SYMBOL_OF_WEATHER), CustomSymbolCache.symbolsOf(CustomSymbolCategory.WEATHER))
        assertEquals(listOf(SYMBOL_OF_CUSTOM), CustomSymbolCache.symbolsOf(CustomSymbolCategory.CUSTOM))
        assertTrue(CustomSymbolCache.symbolsOf(CustomSymbolCategory.FLAG).isEmpty())
    }

    @Test
    fun descriptions_isTheNameMapTheStatisticsAndTheExportRead() {
        CustomSymbolCache.replaceAll(listOf(SYMBOL_OF_WEATHER, SYMBOL_OF_CUSTOM))

        assertEquals(
            mapOf(10001 to "Puppy", 10002 to "Holiday"),
            CustomSymbolCache.descriptions(),
        )
    }

    @Test
    fun aBuiltInSequenceIsNotASymbol() {
        CustomSymbolCache.replaceAll(listOf(SYMBOL_OF_WEATHER, SYMBOL_OF_CUSTOM))

        // Sequence 1 is a built-in weather symbol: the table answers nothing for it, which is what makes the renderers
        // fall back to the drawable of the flavor.
        assertNull(CustomSymbolCache.symbolOf(1))
        assertNull(CustomSymbolCache.imagePathOf(0))
    }

    companion object {
        private val SYMBOL_OF_WEATHER =
            CustomSymbol(
                sequence = 10001,
                category = CustomSymbolCategory.WEATHER,
                description = "Puppy",
                imagePath = "CustomSymbols/10001.jpg",
                createdAt = 1_766_000_000_000L,
            )

        private val SYMBOL_OF_CUSTOM =
            CustomSymbol(
                sequence = 10002,
                category = CustomSymbolCategory.CUSTOM,
                description = "Holiday",
                imagePath = "CustomSymbols/10002.jpg",
                createdAt = 1_766_000_100_000L,
            )
    }
}
