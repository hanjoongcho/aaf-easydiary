package me.blog.korn123.easydiary.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the batches [DiaryRepositoryImpl.deleteDiariesByIds] sends to the data source.
 *
 * SQLite binds at most 999 variables in one statement, so a selection larger than a batch has to be split while
 * dropping repeated ids and keeping the order of the rest.
 */
class DiaryDeleteBatchesTest {
    @Test
    fun `an empty selection makes no batch`() {
        assertTrue(diaryDeleteBatches(emptyList()).isEmpty())
    }

    @Test
    fun `a single id is one batch`() {
        assertEquals(listOf(listOf(7L)), diaryDeleteBatches(listOf(7L)))
    }

    @Test
    fun `repeated ids are sent once`() {
        assertEquals(listOf(listOf(3L, 1L, 2L)), diaryDeleteBatches(listOf(3L, 1L, 3L, 2L, 1L)))
    }

    @Test
    fun `a selection up to the batch size stays in one statement`() {
        val ids = (1L..500L).toList()
        val batches = diaryDeleteBatches(ids)
        assertEquals(1, batches.size)
        assertEquals(ids, batches.single())
    }

    @Test
    fun `a selection over the batch size is split without losing or reordering ids`() {
        val ids = (1L..1200L).toList()
        val batches = diaryDeleteBatches(ids)
        assertEquals(listOf(500, 500, 200), batches.map { it.size })
        assertEquals(ids, batches.flatten())
        assertTrue(batches.all { it.size <= DELETE_DIARIES_BATCH_SIZE })
    }
}
