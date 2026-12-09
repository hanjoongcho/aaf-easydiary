package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DAILY_WORKING
import me.blog.korn123.easydiary.helper.EMOTION_HAPPY
import me.blog.korn123.easydiary.helper.FLAG_MAURITIUS
import me.blog.korn123.easydiary.helper.FOOD_BURGER
import me.blog.korn123.easydiary.helper.LANDSCAPE_BEACH
import me.blog.korn123.easydiary.helper.LEISURE_PICNIC
import me.blog.korn123.easydiary.helper.SYMBOL_EASTER_EGG
import me.blog.korn123.easydiary.helper.SYMBOL_SELECT_ALL
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.helper.SYMBOL_YOUTUBE
import me.blog.korn123.easydiary.helper.WEATHER_SUNNY
import me.blog.korn123.easydiary.helper.USER_CUSTOM_SYMBOL_DIRECTORY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The numbering of a user custom symbol and the one-time migration of the easter egg symbols (issue #352).
 *
 * Both are decided on the JVM on purpose: the sequence is what a diary stores, so adding a symbol must never hand out
 * `10000` or a number another diary already uses, and the migration must give every existing symbol back the exact
 * number it answers today - a photo that cannot be copied leaves its number empty instead of moving the symbols after
 * it.
 */
class CustomSymbolTest {
    @Test
    fun nextSequence_startsAboveTheReservedEasterEggSymbol() {
        assertEquals(SYMBOL_USER_CUSTOM_START, CustomSymbolRules.nextSequence(null))
        assertEquals(10001, CustomSymbolRules.nextSequence(null))
    }

    @Test
    fun nextSequence_followsTheHighestStoredSequence() {
        assertEquals(10002, CustomSymbolRules.nextSequence(10001))
        assertEquals(10007, CustomSymbolRules.nextSequence(10006))
    }

    @Test
    fun nextSequence_neverHandsOutTheEasterEggSequence() {
        // A table that only holds lower numbers (a restored backup of another shape) still starts at 10001.
        assertEquals(SYMBOL_USER_CUSTOM_START, CustomSymbolRules.nextSequence(SYMBOL_EASTER_EGG - 1))
        assertEquals(SYMBOL_USER_CUSTOM_START, CustomSymbolRules.nextSequence(0))
    }

    @Test
    fun nextSequence_reusesNothingAfterADeletion() {
        // A deletion of the highest number leaves a hole, and the next symbol fills the hole only if the number is
        // above every stored one; the rule itself only ever counts upwards.
        assertEquals(10003, CustomSymbolRules.nextSequence(10002))
    }

    @Test
    fun migrate_keepsTheSequenceEveryDiaryAlreadyCarries() {
        val items =
            CustomSymbolMigration.plan(
                sourceImagePaths = listOf(PHOTO_1, PHOTO_2, PHOTO_3),
                storedSequences = emptySet(),
                createdAt = CREATED_AT,
            )

        assertEquals(listOf(10001, 10002, 10003), items.map { it.sequence })
        assertEquals(PHOTO_1, items[0].sourceImagePath)
        assertEquals(CustomSymbolCategory.CUSTOM, items[0].category)
        assertEquals(CREATED_AT, items[0].createdAt)
    }

    @Test
    fun migrate_skipsAMissingPhotoWithoutShiftingTheSymbolsAfterIt() {
        val items =
            CustomSymbolMigration.plan(
                sourceImagePaths = listOf(PHOTO_1, null, PHOTO_3),
                storedSequences = emptySet(),
                createdAt = CREATED_AT,
            )

        // The third photo stays 10003: the symbol a diary carries is decided by the position it had in the diary.
        assertEquals(listOf(10001, 10003), items.map { it.sequence })
        assertEquals(PHOTO_3, items.last().sourceImagePath)
    }

    @Test
    fun migrate_leavesTheRowsThatAreAlreadyStoredAlone() {
        val items =
            CustomSymbolMigration.plan(
                sourceImagePaths = listOf(PHOTO_1, PHOTO_2),
                storedSequences = setOf(10001),
                createdAt = CREATED_AT,
            )

        // This is what makes a second run after an interrupted migration add only what is missing.
        assertEquals(listOf(10002), items.map { it.sequence })
    }

    @Test
    fun migrate_writesTheCopyIntoTheCustomSymbolFolder() {
        val item =
            CustomSymbolMigration
                .plan(
                    sourceImagePaths = listOf("AAFactory/EasyDiary/Photos/8f14e45f-ceea.jpg"),
                    storedSequences = emptySet(),
                    createdAt = CREATED_AT,
                ).single()

        assertEquals(USER_CUSTOM_SYMBOL_DIRECTORY + "legacy_10001.jpg", item.imagePath)
        assertTrue(item.imagePath.startsWith("/AAFactory/EasyDiary/CustomSymbols/"))
        // The diary photo keeps its own path, which is the file the copy is read from.
        assertEquals("AAFactory/EasyDiary/Photos/8f14e45f-ceea.jpg", item.sourceImagePath)
    }

    @Test
    fun migrate_writesEverySymbolWithoutAName() {
        // The easter egg symbols never had a name of their own. What the app kept beside each photo was the file name
        // it saved it under, which is a UUID for a photo of this app, and the name the migration used to invent was
        // the app's name on the user's symbol; a symbol the user did not name has none (issue #353).
        val items =
            CustomSymbolMigration.plan(
                sourceImagePaths =
                    listOf(
                        "AAFactory/EasyDiary/Photos/my dog.jpg",
                        "AAFactory/EasyDiary/Photos/2b1b0a5e",
                        "AAFactory/EasyDiary/Photos/8f14e45f-ceea-4c8b-9d0e-6c2b6c5e0d1f.jpg",
                        "AAFactory/EasyDiary/Photos/",
                    ),
                storedSequences = emptySet(),
                createdAt = CREATED_AT,
            )

        assertEquals(listOf("", "", "", ""), items.map { it.description })
        // The number, the tab and the picture are still what a diary that carries the symbol needs.
        assertEquals(listOf(10001, 10002, 10003, 10004), items.map { it.sequence })
        assertEquals(CustomSymbolCategory.CUSTOM, items.first().category)
    }

    @Test
    fun migrate_keepsTheExtensionOfThePhoto() {
        val items =
            CustomSymbolMigration.plan(
                sourceImagePaths = listOf(PHOTO_1, "AAFactory/EasyDiary/Photos/photo.PNG", "AAFactory/EasyDiary/Photos/photo"),
                storedSequences = emptySet(),
                createdAt = CREATED_AT,
            )

        assertEquals("legacy_10001.jpg", items[0].imagePath.substringAfterLast('/'))
        assertEquals("legacy_10002.png", items[1].imagePath.substringAfterLast('/'))
        assertEquals("legacy_10003.jpg", items[2].imagePath.substringAfterLast('/'))
    }

    @Test
    fun migrate_nothingToCopyIsAnEmptyPlan() {
        assertTrue(CustomSymbolMigration.plan(emptyList(), emptySet(), CREATED_AT).isEmpty())
        assertTrue(CustomSymbolMigration.plan(listOf(null), emptySet(), CREATED_AT).isEmpty())
    }

    @Test
    fun categoryKeys_areTheTabsOfThePickerWithCustomLast() {
        assertEquals(
            listOf("weather", "emotion", "daily", "tasks", "food", "leisure", "landscape", "symbol", "flag", "custom"),
            CustomSymbolCategory.ALL,
        )
        assertEquals("custom", CustomSymbolCategory.ALL.last())
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.of(null))
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.of("unknown"))
        assertEquals(CustomSymbolCategory.FOOD, CustomSymbolCategory.of(CustomSymbolCategory.FOOD))
    }

    @Test
    fun ofSequence_findsTheTabOfEveryBuiltInSymbol() {
        // The blocks the constants are numbered in, at both ends of each one.
        assertEquals(CustomSymbolCategory.WEATHER, CustomSymbolCategory.ofSequence(WEATHER_SUNNY))
        assertEquals(CustomSymbolCategory.WEATHER, CustomSymbolCategory.ofSequence(39))
        assertEquals(CustomSymbolCategory.DAILY, CustomSymbolCategory.ofSequence(DAILY_WORKING))
        assertEquals(CustomSymbolCategory.DAILY, CustomSymbolCategory.ofSequence(99))
        assertEquals(CustomSymbolCategory.TASKS, CustomSymbolCategory.ofSequence(80))
        assertEquals(CustomSymbolCategory.TASKS, CustomSymbolCategory.ofSequence(83))
        assertEquals(CustomSymbolCategory.EMOTION, CustomSymbolCategory.ofSequence(EMOTION_HAPPY))
        assertEquals(CustomSymbolCategory.LANDSCAPE, CustomSymbolCategory.ofSequence(LANDSCAPE_BEACH))
        assertEquals(CustomSymbolCategory.FOOD, CustomSymbolCategory.ofSequence(FOOD_BURGER))
        assertEquals(CustomSymbolCategory.LEISURE, CustomSymbolCategory.ofSequence(LEISURE_PICNIC))
        assertEquals(CustomSymbolCategory.SYMBOL, CustomSymbolCategory.ofSequence(SYMBOL_YOUTUBE))
        assertEquals(CustomSymbolCategory.FLAG, CustomSymbolCategory.ofSequence(FLAG_MAURITIUS))
        assertEquals(CustomSymbolCategory.FLAG, CustomSymbolCategory.ofSequence(749))
    }

    @Test
    fun ofSequence_sendsEverythingElseToTheCustomTab() {
        // The empty symbol, "every symbol", the easter egg and a stored picture all belong to the last tab, which is
        // the only one that holds pictures the user added.
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.ofSequence(0))
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.ofSequence(SYMBOL_SELECT_ALL))
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.ofSequence(SYMBOL_EASTER_EGG))
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.ofSequence(SYMBOL_USER_CUSTOM_START))
    }

    @Test
    fun ofSequenceOrNull_namesTheTabOfASymbolAndNothingForTheNumbersThatChooseNone() {
        assertEquals(CustomSymbolCategory.WEATHER, CustomSymbolCategory.ofSequenceOrNull(WEATHER_SUNNY))
        assertEquals(CustomSymbolCategory.TASKS, CustomSymbolCategory.ofSequenceOrNull(80))
        assertEquals(CustomSymbolCategory.FLAG, CustomSymbolCategory.ofSequenceOrNull(749))
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.ofSequenceOrNull(SYMBOL_EASTER_EGG))
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.ofSequenceOrNull(SYMBOL_USER_CUSTOM_START))

        // The empty symbol and "every symbol" name no symbol, so they open the first tab of the picker (the
        // `Recently used` page) instead of the last `Custom` tab they were sent to before (issue #353).
        assertNull(CustomSymbolCategory.ofSequenceOrNull(0))
        assertNull(CustomSymbolCategory.ofSequenceOrNull(SYMBOL_SELECT_ALL))
        assertNull(CustomSymbolCategory.ofSequenceOrNull(1000))
    }

    @Test
    fun ofSymbolOrNull_opensTheTabTheStoredPictureWasAddedTo() {
        // Every stored picture is numbered above the built-in blocks, so its number says nothing about its tab: the
        // entry of the table does. Opening the picker for a diary that carries one of these used to open `Custom`.
        val symbols =
            listOf(
                CustomSymbol(sequence = 10001, category = CustomSymbolCategory.EMOTION),
                CustomSymbol(sequence = 10002, category = CustomSymbolCategory.WEATHER),
            )

        assertEquals(CustomSymbolCategory.EMOTION, CustomSymbolCategory.ofSymbolOrNull(10001, symbols))
        assertEquals(CustomSymbolCategory.WEATHER, CustomSymbolCategory.ofSymbolOrNull(10002, symbols))
    }

    @Test
    fun ofSymbolOrNull_answersABuiltInSymbolFromItsNumber() {
        val symbols = listOf(CustomSymbol(sequence = 10001, category = CustomSymbolCategory.EMOTION))

        assertEquals(CustomSymbolCategory.FLAG, CustomSymbolCategory.ofSymbolOrNull(749, symbols))
        assertEquals(CustomSymbolCategory.TASKS, CustomSymbolCategory.ofSymbolOrNull(80, symbols))
        // The easter egg symbol is the photo of its diary, not a picture of any tab.
        assertEquals(CustomSymbolCategory.CUSTOM, CustomSymbolCategory.ofSymbolOrNull(SYMBOL_EASTER_EGG, symbols))
    }

    @Test
    fun ofSymbolOrNull_namesNoTabForANumberThatNamesNoSymbol() {
        // A deleted symbol, the empty symbol and "every symbol" all leave the picker on its first page.
        val symbols = listOf(CustomSymbol(sequence = 10001, category = CustomSymbolCategory.EMOTION))

        assertNull(CustomSymbolCategory.ofSymbolOrNull(10002, symbols))
        assertNull(CustomSymbolCategory.ofSymbolOrNull(SYMBOL_USER_CUSTOM_START + 50, emptyList()))
        assertNull(CustomSymbolCategory.ofSymbolOrNull(0, symbols))
        assertNull(CustomSymbolCategory.ofSymbolOrNull(SYMBOL_SELECT_ALL, symbols))
    }

    companion object {
        private const val CREATED_AT = 1_766_000_000_000L
        private const val PHOTO_1 = "AAFactory/EasyDiary/Photos/1d1e2f3a.jpg"
        private const val PHOTO_2 = "AAFactory/EasyDiary/Photos/4c5d6e7f.jpg"
        private const val PHOTO_3 = "AAFactory/EasyDiary/Photos/8a9b0c1d.jpg"
    }
}
