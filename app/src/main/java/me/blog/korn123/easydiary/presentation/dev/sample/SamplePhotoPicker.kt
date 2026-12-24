package me.blog.korn123.easydiary.presentation.dev.sample

import java.util.Locale
import kotlin.random.Random

/**
 * Chooses the photos a sample diary run attaches to its entries from the images under `assets/sample_photos/`.
 *
 * The images are assets of the `lab` flavor only: `foss`, `gmsDev` and `gmsProd` ship no `sample_photos`
 * folder, so the asset listing they read is empty and this object hands back no photos at all. The same happens on
 * `lab` before any picture has been dropped into the folder, which keeps the sample seeding text-only the way it
 * used to be instead of failing on a missing folder.
 *
 * A catalog holds thirty to thirty-eight entries and the folder usually holds fewer pictures than that, so the
 * picker deals from a shuffled deck: each entry draws the next cards of one shuffled pass over the pool, which
 * spreads consecutive entries across different pictures and keeps the photos inside a single entry distinct. Only
 * when the pass runs out does the deck shuffle again, and that time the pictures of the previous entry go to the
 * back so two neighbouring diaries do not open with the same image.
 *
 * Nothing here touches Android: the seeder lists the assets and copies the files, and this object decides what to
 * pick. That keeps the rules (at least [MIN_PHOTOS_PER_ENTRY] per entry when the pool allows it, no repeats inside
 * an entry, empty pool means no photos) testable in a plain JVM unit test.
 */
object SamplePhotoPicker {
    /** The smallest number of photos an entry carries when the pool has at least that many images. */
    const val MIN_PHOTOS_PER_ENTRY = 2

    /** The most photos an entry carries, so each diary shows a varied strip instead of the whole album. */
    const val MAX_PHOTOS_PER_ENTRY = 4

    /** Image extensions the picker accepts, compared in lower case. Anything else (`.gitkeep`, folders) is skipped. */
    val SUPPORTED_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png", "webp")

    /**
     * The image file names among [fileNames], sorted.
     *
     * Hidden files (names starting with `.`, such as the `.gitkeep` that keeps the folder in git) and names without a
     * supported image extension are left out, so `assets.list("sample_photos")` can be handed over as it comes.
     */
    fun filterImageNames(fileNames: List<String>): List<String> =
        fileNames
            .map { name -> name.trim() }
            .filter { name -> name.isNotEmpty() && !name.startsWith(".") && extensionOf(name) in SUPPORTED_EXTENSIONS }
            .distinct()
            .sorted()

    /** The lower-case extension of [fileName] without its dot, or an empty string when it has none. */
    fun extensionOf(fileName: String): String = fileName.substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)

    /** The MIME type of [fileName], or `null` when it is not one of [SUPPORTED_EXTENSIONS]. */
    fun mimeTypeFor(fileName: String): String? =
        when (extensionOf(fileName)) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> null
        }

    /**
     * How many photos one entry takes from a pool of [poolSize] images.
     *
     * An empty pool gives 0 and a pool of one gives 1: asking for two photos cannot make a second one exist. With
     * two or more images the count is picked in `min..min(max, poolSize)`, so it is never more than the pool holds.
     */
    fun photoCountFor(
        poolSize: Int,
        random: Random,
        min: Int = MIN_PHOTOS_PER_ENTRY,
        max: Int = MAX_PHOTOS_PER_ENTRY,
    ): Int {
        if (poolSize <= 0) return 0
        val lower = min.coerceAtLeast(1).coerceAtMost(poolSize)
        val upper = max.coerceAtLeast(lower).coerceAtMost(poolSize)
        if (lower == upper) return lower
        return random.nextInt(lower, upper + 1)
    }

    /**
     * Picks the photos of [entryCount] entries from [pool], one list per entry in order.
     *
     * Every list holds distinct names, takes [MIN_PHOTOS_PER_ENTRY] photos when the pool has at least that many
     * images (one when it holds only one, none when it holds none) and stays within [MAX_PHOTOS_PER_ENTRY]. The
     * pool is dealt as a shuffled deck across entries so the diaries show diverse combinations rather than the same
     * handful of pictures.
     */
    fun selectForEntries(
        pool: List<String>,
        entryCount: Int,
        random: Random,
        min: Int = MIN_PHOTOS_PER_ENTRY,
        max: Int = MAX_PHOTOS_PER_ENTRY,
    ): List<List<String>> {
        if (entryCount <= 0) return emptyList()
        val names = pool.distinct()
        if (names.isEmpty()) return List(entryCount) { emptyList() }

        val result = ArrayList<List<String>>(entryCount)
        var deck = emptyList<String>()
        var deckIndex = 0
        var previous = emptySet<String>()
        repeat(entryCount) {
            val count = photoCountFor(names.size, random, min, max)
            val picked = LinkedHashSet<String>()
            while (picked.size < count) {
                if (deckIndex >= deck.size) {
                    // A fresh pass: the photos of the previous entry go to the back of the deck when there is room.
                    deck = names.shuffled(random).sortedBy { name -> if (name in previous) 1 else 0 }
                    deckIndex = 0
                }
                picked += deck[deckIndex++]
            }
            previous = picked
            result += picked.toList()
        }
        return result
    }
}
