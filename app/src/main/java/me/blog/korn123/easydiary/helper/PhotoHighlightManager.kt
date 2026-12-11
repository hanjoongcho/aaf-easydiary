package me.blog.korn123.easydiary.helper

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.blog.korn123.easydiary.di.IoDispatcher
import me.blog.korn123.easydiary.domain.model.History

/**
 * What the photo highlight banner has to draw (issue #399).
 *
 * The scan over every entry is slow and several screens share its result through [PhotoHighlightManager], so the
 * result is a state instead of a bare list: a finished scan is a state even when it found nothing, which is what lets
 * the main screen drop the room it keeps for the banner and the dashboard leave its loading screen. A list alone
 * cannot tell "nothing to draw" apart from "not calculated yet", so both screens used to stay in the second case for
 * the rest of the process.
 */
sealed interface PhotoHighlightState {
    /** Nothing is calculated for the current data: no scan ran yet, or the last one was dropped as stale. */
    data object Idle : PhotoHighlightState

    /** A scan is running. A screen keeps whatever it already draws and waits for the terminal state. */
    data object Calculating : PhotoHighlightState

    /** The scan finished. [items] is empty when no entry carries a photo — that is a result, not a pending one. */
    data class Ready(
        val items: List<History>,
    ) : PhotoHighlightState
}

@Singleton
class PhotoHighlightManager
    internal constructor(
        ioDispatcher: CoroutineDispatcher,
        private val emptyResultRetryMillis: Long,
    ) {
        @Inject
        constructor(
            @IoDispatcher ioDispatcher: CoroutineDispatcher,
        ) : this(ioDispatcher, EMPTY_RESULT_RETRY_MILLIS)

        /**
         * The scan outlives the screen that asks for it. A `ViewModel` scope dies with its fragment, and a scan
         * cancelled halfway would leave the state at [PhotoHighlightState.Calculating] with nothing left to publish
         * the result, which is the same blank banner under another name.
         */
        private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

        /** One scan at a time: every call that arrives while one runs joins it instead of starting another. */
        private val calculationMutex = Mutex()

        private val _state = MutableStateFlow<PhotoHighlightState>(PhotoHighlightState.Idle)
        val state: StateFlow<PhotoHighlightState> = _state.asStateFlow()

        /** Bumped whenever the cached result is dropped, so a scan that started before it cannot publish. */
        private var generation = 0

        /** When the last scan ended, for the retry of an empty result. */
        private var lastResultAtMillis = 0L

        /** Starts the scan in the background if one is needed; what it finds reaches the screens through [state]. */
        fun updateIfNeeded(calculate: suspend () -> List<History>) {
            scope.launch { calculateIfNeeded(calculate) }
        }

        /**
         * Runs [calculate] unless the state already answers for the current data, and ends in a terminal state either
         * way: an empty result, an entry-less database and a failure all become [PhotoHighlightState.Ready] with an
         * empty list, so neither screen is left waiting for an answer that never comes.
         *
         * A finished empty result is scanned again after [emptyResultRetryMillis]. An empty list is also what a scan
         * started too early in the process returns, and without the retry that answer would stand until the process
         * dies — the "turn it on, see nothing, restart and it works" of the report.
         */
        suspend fun calculateIfNeeded(calculate: suspend () -> List<History>) {
            calculationMutex.withLock {
                if (!isScanNeeded()) return

                val startedGeneration = generation
                _state.value = PhotoHighlightState.Calculating
                val items =
                    try {
                        calculate()
                    } catch (e: CancellationException) {
                        _state.value = PhotoHighlightState.Idle
                        throw e
                    } catch (e: Exception) {
                        emptyList()
                    }

                lastResultAtMillis = System.currentTimeMillis()
                _state.value =
                    if (startedGeneration == generation) {
                        PhotoHighlightState.Ready(items)
                    } else {
                        // The data changed while the scan ran, so its answer describes what is no longer stored.
                        PhotoHighlightState.Idle
                    }
            }
        }

        /** Drops the cached result, the next [updateIfNeeded] scans again. */
        fun invalidateCache() {
            generation++
            lastResultAtMillis = 0L
            _state.value = PhotoHighlightState.Idle
        }

        private fun isScanNeeded(): Boolean =
            when (val state = _state.value) {
                is PhotoHighlightState.Ready ->
                    state.items.isEmpty() &&
                        System.currentTimeMillis() - lastResultAtMillis >= emptyResultRetryMillis

                PhotoHighlightState.Idle -> true
                PhotoHighlightState.Calculating -> false
            }

        companion object {
            /**
             * How long a finished empty result is trusted before the next request scans again. Long enough that a
             * screen with no photo day does not rescan on every resume, short enough that a scan that ran before the
             * database was ready heals on its own.
             */
            private const val EMPTY_RESULT_RETRY_MILLIS = 10_000L
        }
    }
