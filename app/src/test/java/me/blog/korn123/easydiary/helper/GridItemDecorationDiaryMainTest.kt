package me.blog.korn123.easydiary.helper

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GridItemDecorationDiaryMainTest {
    @Test
    fun lastRowIsTheLastItemOfASingleColumnGrid() {
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 4, itemCount = 5, spanCount = 1))
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 3, itemCount = 5, spanCount = 1))
    }

    @Test
    fun everyCardOfTheLastRowMakesRoomWhenTheRowIsFull() {
        // 4 items in 2 columns: the row of the last card is made of cards 2 and 3.
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 2, itemCount = 4, spanCount = 2))
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 3, itemCount = 4, spanCount = 2))
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 1, itemCount = 4, spanCount = 2))
    }

    @Test
    fun aLastRowThatIsNotFullKeepsTheRoomOnItsOwnCardsOnly() {
        // 5 items in 2 columns: the row of the last card holds card 4 alone.
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 4, itemCount = 5, spanCount = 2))
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 3, itemCount = 5, spanCount = 2))
    }

    @Test
    fun roomGoesToTheWholeRowOfThreeColumns() {
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 6, itemCount = 9, spanCount = 3))
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 7, itemCount = 9, spanCount = 3))
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 8, itemCount = 9, spanCount = 3))
        // 7 items in 3 columns: the third row holds card 6 alone.
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 6, itemCount = 7, spanCount = 3))
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 5, itemCount = 7, spanCount = 3))
    }

    @Test
    fun fewerItemsThanColumnsPutThemAllInTheLastRow() {
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 0, itemCount = 2, spanCount = 3))
        assertTrue(GridItemDecorationDiaryMain.isInLastRow(position = 1, itemCount = 2, spanCount = 3))
    }

    @Test
    fun anEmptyListHasNoLastRow() {
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 0, itemCount = 0, spanCount = 2))
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 0, itemCount = 0, spanCount = 1))
    }

    @Test
    fun aPositionOutsideTheItemsMakesNoRoom() {
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = -1, itemCount = 5, spanCount = 2))
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 5, itemCount = 5, spanCount = 2))
    }

    @Test
    fun aGridWithoutColumnsHasNoLastRow() {
        assertFalse(GridItemDecorationDiaryMain.isInLastRow(position = 0, itemCount = 5, spanCount = 0))
    }
}
