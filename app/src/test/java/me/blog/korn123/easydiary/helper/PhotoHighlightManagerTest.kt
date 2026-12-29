package me.blog.korn123.easydiary.helper

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import me.blog.korn123.easydiary.domain.model.History
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the state the photo highlight banner draws from (issue #399).
 *
 * The bug they stand for: an empty scan used to be cached exactly like a full one, so the main screen kept an empty
 * band and the dashboard kept its loading screen until the process died. Every outcome now has to end in a state the
 * screens can act on, one scan at a time.
 */
class PhotoHighlightManagerTest {
    private val neverRetried = 60_000L
    private val retryImmediately = 0L

    private fun history(sequence: Long) =
        History(
            historyTag = "monthly",
            date = "2026-12-01",
            attachedPhotoPath = "/photos/$sequence.jpg",
            sequence = sequence,
        )

    private fun manager(emptyResultRetryMillis: Long = 60_000L) = PhotoHighlightManager(Dispatchers.Unconfined, emptyResultRetryMillis)

    @Test
    fun `nothing is calculated before the first request`() {
        assertEquals(PhotoHighlightState.Idle, manager().state.value)
    }

    @Test
    fun `a finished scan publishes its photo days`() = runBlocking {
        val manager = manager()
        val items = listOf(history(1), history(2))

        manager.calculateIfNeeded { items }

        assertEquals(PhotoHighlightState.Ready(items), manager.state.value)
    }

    @Test
    fun `an empty scan is a finished answer and not a pending one`() = runBlocking {
        val manager = manager()

        manager.calculateIfNeeded { emptyList() }

        assertEquals(PhotoHighlightState.Ready(emptyList()), manager.state.value)
    }

    @Test
    fun `a failure ends as an empty answer instead of leaving the screens waiting`() = runBlocking {
        val manager = manager()

        manager.calculateIfNeeded { throw IllegalStateException("the database was not ready") }

        assertEquals(PhotoHighlightState.Ready(emptyList()), manager.state.value)
    }

    @Test
    fun `a scan that found photo days is not repeated`() = runBlocking {
        val manager = manager()
        var scans = 0
        val calculator: suspend () -> List<History> = {
            scans++
            listOf(history(1))
        }

        manager.calculateIfNeeded(calculator)
        manager.calculateIfNeeded(calculator)
        manager.calculateIfNeeded(calculator)

        assertEquals(1, scans)
    }

    @Test
    fun `an empty answer is scanned again so a scan that ran too early heals`() = runBlocking {
        val manager = manager(emptyResultRetryMillis = retryImmediately)
        var scans = 0
        val calculator: suspend () -> List<History> = {
            scans++
            emptyList()
        }

        manager.calculateIfNeeded(calculator)
        manager.calculateIfNeeded(calculator)

        assertEquals(2, scans)
    }

    @Test
    fun `an empty answer inside the retry window is not scanned again`() = runBlocking {
        val manager = manager(emptyResultRetryMillis = neverRetried)
        var scans = 0
        val calculator: suspend () -> List<History> = {
            scans++
            emptyList()
        }

        manager.calculateIfNeeded(calculator)
        manager.calculateIfNeeded(calculator)

        assertEquals(1, scans)
    }

    @Test
    fun `requests that arrive during a scan join it instead of starting another`() = runBlocking {
        val manager = manager()
        var scans = 0
        val calculator: suspend () -> List<History> = {
            scans++
            delay(100)
            listOf(history(1))
        }

        val first = launch { manager.calculateIfNeeded(calculator) }
        delay(20)
        val second = launch { manager.calculateIfNeeded(calculator) }
        val third = launch { manager.calculateIfNeeded(calculator) }
        joinAll(first, second, third)

        assertEquals(1, scans)
        assertEquals(PhotoHighlightState.Ready(listOf(history(1))), manager.state.value)
    }

    @Test
    fun `a scan dropped as stale cannot publish what it found`() = runBlocking {
        val manager = manager()
        val scan = launch {
            manager.calculateIfNeeded {
                delay(100)
                listOf(history(1))
            }
        }
        delay(20)

        // An entry is saved or the toggle is switched while the scan is still reading.
        manager.invalidateCache()
        scan.join()

        assertEquals(PhotoHighlightState.Idle, manager.state.value)
    }

    @Test
    fun `a scan outlives the screen that asked for it`() = runBlocking {
        val manager = manager()
        val screenScope = CoroutineScope(Dispatchers.Default + Job())
        screenScope.launch {
            manager.updateIfNeeded {
                delay(200)
                listOf(history(1))
            }
        }
        delay(50)

        // The fragment and its ViewModel are gone before the scan ends, as when a screen closes during the scan.
        screenScope.cancel()

        withTimeout(5_000) {
            while (manager.state.value !is PhotoHighlightState.Ready) delay(10)
        }
        assertEquals(PhotoHighlightState.Ready(listOf(history(1))), manager.state.value)
        assertTrue(manager.state.value !is PhotoHighlightState.Calculating)
    }
}
