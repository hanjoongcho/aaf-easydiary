package me.blog.korn123.easydiary.presentation.dev.sample

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the rules the sample diary seeding follows when it attaches photos from `assets/sample_photos/`.
 *
 * The seeding itself writes to the database and the asset folder exists only on the `lab` flavor, so the rules live
 * in [SamplePhotoPicker] instead and are checked here: at least two photos per entry whenever the pool allows it,
 * no photo twice inside one entry, an empty pool meaning no photos, a single-photo pool attaching that one photo and
 * the extension filter ignoring `.gitkeep` and anything that is not an image.
 */
class SamplePhotoPickerTest {
    @Test
    fun `only supported image extensions pass the filter`() {
        val names =
            listOf(
                "01.jpg",
                "02.JPEG",
                "03.png",
                "04.WebP",
                "05.gif",
                "06.bmp",
                "notes.txt",
                ".gitkeep",
                ".DS_Store",
                "noextension",
                " 07.jpg ",
            )

        assertEquals(listOf("01.jpg", "02.JPEG", "03.png", "04.WebP", "07.jpg"), SamplePhotoPicker.filterImageNames(names))
    }

    @Test
    fun `the gitkeep that keeps the folder in git is not a photo`() {
        val names = listOf(".gitkeep", "01.jpg", "02.jpg")

        val filtered = SamplePhotoPicker.filterImageNames(names)

        assertEquals(listOf("01.jpg", "02.jpg"), filtered)
        assertTrue(filtered.none { it == ".gitkeep" })
    }

    @Test
    fun `an empty pool yields no photos`() {
        val selections = SamplePhotoPicker.selectForEntries(emptyList(), entryCount = 30, random = Random(1))

        assertEquals(30, selections.size)
        assertTrue(selections.all { it.isEmpty() })
        assertEquals(0, SamplePhotoPicker.photoCountFor(0, Random(1)))
    }

    @Test
    fun `a pool of one photo attaches that one photo to every entry`() {
        val selections = SamplePhotoPicker.selectForEntries(listOf("only.jpg"), entryCount = 5, random = Random(2))

        assertEquals(List(5) { listOf("only.jpg") }, selections)
        assertEquals(1, SamplePhotoPicker.photoCountFor(1, Random(2)))
    }

    @Test
    fun `every entry takes at least two photos when the pool allows it`() {
        val pool = (1..28).map { index -> "%02d.jpg".format(index) }

        val selections = SamplePhotoPicker.selectForEntries(pool, entryCount = 30, random = Random(3))

        assertEquals(30, selections.size)
        selections.forEachIndexed { index, picked ->
            assertTrue("entry #${index + 1} picked ${picked.size} photos", picked.size >= SamplePhotoPicker.MIN_PHOTOS_PER_ENTRY)
            assertTrue("entry #${index + 1} picked ${picked.size} photos", picked.size <= SamplePhotoPicker.MAX_PHOTOS_PER_ENTRY)
            assertTrue("entry #${index + 1} picked a photo outside the pool", pool.containsAll(picked))
        }
    }

    @Test
    fun `no photo appears twice inside one entry`() {
        // A small pool (4) forces every entry to take almost the whole pool, which is where a repeat would show.
        val pool = listOf("a.jpg", "b.jpg", "c.png", "d.webp")

        listOf(4, 5, 17, 42).forEach { seed ->
            val selections = SamplePhotoPicker.selectForEntries(pool, entryCount = 30, random = Random(seed))
            selections.forEachIndexed { index, picked ->
                assertEquals("seed $seed entry #${index + 1}", picked.size, picked.toSet().size)
            }
        }
    }

    @Test
    fun `a pool of two photos gives each entry both photos without repeats`() {
        val selections = SamplePhotoPicker.selectForEntries(listOf("a.jpg", "b.jpg"), entryCount = 4, random = Random(4))

        selections.forEach { picked ->
            assertEquals(2, picked.size)
            assertEquals(2, picked.toSet().size)
        }
        assertEquals(2, SamplePhotoPicker.photoCountFor(2, Random(4)))
    }

    @Test
    fun `a larger pool is capped at the maximum per entry`() {
        val pool = (1..10).map { index -> "$index.png" }

        val selections = SamplePhotoPicker.selectForEntries(pool, entryCount = 20, random = Random(5))

        selections.forEach { picked -> assertTrue(picked.size <= SamplePhotoPicker.MAX_PHOTOS_PER_ENTRY) }
    }

    @Test
    fun `the deck spreads the photos across entries instead of repeating one combination`() {
        val pool = (1..12).map { index -> "%02d.jpg".format(index) }

        val selections = SamplePhotoPicker.selectForEntries(pool, entryCount = 30, random = Random(6))
        val distinct = selections.map { it.toSet() }.toSet()
        val used = selections.flatten().toSet()

        assertEquals("every pool photo is used at least once", pool.toSet(), used)
        assertTrue("entries show ${distinct.size} different combinations", distinct.size >= 15)
        assertTrue("consecutive entries do not repeat the same combination", selections.zipWithNext().none { (first, second) -> first.toSet() == second.toSet() })
    }

    @Test
    fun `the photo count stays inside the range for many random draws`() {
        val random = Random(7)
        repeat(500) {
            val count = SamplePhotoPicker.photoCountFor(poolSize = 28, random = random)
            assertTrue("count $count", count in SamplePhotoPicker.MIN_PHOTOS_PER_ENTRY..SamplePhotoPicker.MAX_PHOTOS_PER_ENTRY)
        }
        val small = SamplePhotoPicker.photoCountFor(poolSize = 3, random = random)
        assertTrue("pool of 3 gives $small", small in 2..3)
    }

    @Test
    fun `the mime type follows the extension`() {
        assertEquals("image/jpeg", SamplePhotoPicker.mimeTypeFor("01.jpg"))
        assertEquals("image/jpeg", SamplePhotoPicker.mimeTypeFor("02.JPEG"))
        assertEquals("image/png", SamplePhotoPicker.mimeTypeFor("03.png"))
        assertEquals("image/webp", SamplePhotoPicker.mimeTypeFor("04.webp"))
        assertNull(SamplePhotoPicker.mimeTypeFor(".gitkeep"))
        assertNull(SamplePhotoPicker.mimeTypeFor("notes.txt"))
    }

    @Test
    fun `a zero entry count asks for nothing`() {
        assertEquals(emptyList<List<String>>(), SamplePhotoPicker.selectForEntries(listOf("a.jpg", "b.jpg"), entryCount = 0, random = Random(8)))
    }
}
