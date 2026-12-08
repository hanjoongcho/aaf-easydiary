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
import me.blog.korn123.easydiary.domain.model.WritingTimeStatistics
import me.blog.korn123.easydiary.domain.model.WritingTimeSummary
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import javax.inject.Inject

/**
 * What the writing time chart draws: the entries of a day counted into its half hours and whether the counts are read
 * yet.
 *
 * [summary] counts every half hour of the day, so a total of zero is what tells the chart that the writer has not
 * saved an entry yet and that it should say that instead of drawing a flat line.
 */
data class WritingChartUiState(
    val summary: WritingTimeSummary = WritingTimeSummary.EMPTY,
    val isLoading: Boolean = true,
)

/**
 * The writing time chart of the statistics screen.
 *
 * The counts follow the database, so saving an entry or deleting one shows up in the chart without the screen
 * reading everything again. The counting and the peak rule stay in [WritingTimeStatistics], so the view model only
 * turns the stored entries into the state the chart draws.
 */
@HiltViewModel
class WritingChartViewModel
    @Inject
    constructor(
        diaryRepository: DiaryRepository,
    ) : ViewModel() {
        val uiState: StateFlow<WritingChartUiState> =
            diaryRepository.observeDiariesWithPhotos()
                .map { diaries -> WritingChartUiState(summary = WritingTimeStatistics.summarize(diaries), isLoading = false) }
                .flowOn(Dispatchers.Default)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = WritingChartUiState(),
                )

        companion object {
            private const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
