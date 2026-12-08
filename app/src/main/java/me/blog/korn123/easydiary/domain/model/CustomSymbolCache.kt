package me.blog.korn123.easydiary.domain.model

import java.util.concurrent.atomic.AtomicReference

/**
 * The copy of `custom_symbols` that is read without a database query (issue #352).
 *
 * A custom symbol is drawn from many places that cannot wait for a `suspend` call or reach a repository: the icon of
 * a diary in the list, a tile of the symbol picker, the symbol of a home-screen widget, the name of a symbol in the
 * statistics and in the PDF export. Those places hold a [android.content.Context] and nothing else, and Room refuses
 * a query on the main thread, so the table is read into this object and every reader resolves a sequence here.
 *
 * The rows stay the only truth: [me.blog.korn123.easydiary.data.repository.CustomSymbolRepositoryImpl] replaces the
 * whole snapshot after every write and once at startup
 * ([me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository.warmUpCache]), so a reader sees the table
 * either before or after a change and never a half-written one. The snapshot is immutable and swapped through one
 * reference, so a renderer on a background thread may read it while another thread refreshes it.
 *
 * A sequence that is not here is simply not drawn, which is what a diary carrying a deleted symbol is shown as: the
 * empty symbol, not a crash.
 */
object CustomSymbolCache {
    private val snapshot = AtomicReference(Snapshot())

    /**
     * Whether the table has been read at least once in this process.
     *
     * A table with no symbol is a normal installation and still counts as read, so only the launch before the first
     * read is "not loaded" and the difference never changes what is on screen: both read the same empty list.
     */
    @Volatile
    var isLoaded: Boolean = false
        private set

    /** Every custom symbol, in sequence order. */
    fun symbols(): List<CustomSymbol> = snapshot.get().symbols

    /** The symbols of one tab of the picker, in sequence order. */
    fun symbolsOf(category: String): List<CustomSymbol> = snapshot.get().symbolsOf[category].orEmpty()

    /** The symbol a diary points at, or `null` for a built-in sequence or one that was deleted. */
    fun symbolOf(sequence: Int): CustomSymbol? = snapshot.get().symbolOf[sequence]

    /** The image of a symbol, relative to the application data directory, or `null` when it is not stored. */
    fun imagePathOf(sequence: Int): String? = symbolOf(sequence)?.imagePath

    /** The names of the symbols by sequence, the map the statistics, the PDF export and the picker read. */
    fun descriptions(): Map<Int, String> = snapshot.get().descriptions

    /** Replaces every symbol with [symbols], the list a read of the table returned. */
    fun replaceAll(symbols: List<CustomSymbol>) {
        snapshot.set(Snapshot(symbols))
        isLoaded = true
    }

    private class Snapshot(
        val symbols: List<CustomSymbol> = emptyList(),
    ) {
        val symbolOf: Map<Int, CustomSymbol> = symbols.associateBy { it.sequence }

        val symbolsOf: Map<String, List<CustomSymbol>> = symbols.groupBy { it.category }

        val descriptions: Map<Int, String> = symbols.associate { it.sequence to it.description }
    }
}
