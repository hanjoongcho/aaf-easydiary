package me.blog.korn123.easydiary.presentation.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import me.blog.korn123.easydiary.domain.model.WeightEntry
import me.blog.korn123.easydiary.domain.model.WeightStatistics
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.helper.DAILY_SCALE
import javax.inject.Inject

/**
 * What the weight chart draws: the entries that carry a weight, in the order they were written, and whether they are
 * read yet.
 *
 * The entries are handed over as they are instead of as one summary, because the chart draws them two ways — one point
 * per entry, or the twelve monthly averages of a year — and switching between the two reads the same entries again
 * rather than the database.
 */
data class WeightChartUiState(
    val entries: List<WeightEntry> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * The weight chart of the statistics screen, which is opened as a developer option.
 *
 * The entries follow the database, so saving a weighed entry or deleting one shows up in the chart without the
 * screen reading everything again. Only the entries that carry the weight symbol are read: a weight is written in the
 * title of an entry with that symbol, which is how the chart has always found one. The reading of the titles and the
 * monthly averages stay in [WeightStatistics], so the view model only turns the stored entries into the state the
 * chart draws.
 */
@HiltViewModel
class WeightChartViewModel
    @Inject
    constructor(
        diaryRepository: DiaryRepository,
    ) : ViewModel() {
        val uiState: StateFlow<WeightChartUiState> =
            diaryRepository
                .observeDiariesWithPhotos(symbolSequence = DAILY_SCALE)
                .map { diaries -> WeightChartUiState(entries = WeightStatistics.entriesOf(diaries), isLoading = false) }
                .flowOn(Dispatchers.Default)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = WeightChartUiState(),
                )

        companion object {
            private const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
