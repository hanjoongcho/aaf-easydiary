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
import me.blog.korn123.easydiary.domain.model.SymbolStatistics
import me.blog.korn123.easydiary.domain.model.SymbolUsageCount
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import javax.inject.Inject

/**
 * What the all-symbol chart draws: the symbols the entries carry, the one used the most first, and whether the
 * counts are read yet.
 *
 * A symbol no entry carries is not listed and an entry without a symbol is not counted, so an empty list means the
 * writer has not picked a symbol on an entry yet and the chart says that instead of drawing.
 */
data class SymbolChartUiState(
    val symbols: List<SymbolUsageCount> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * The all-symbol chart of the statistics screen.
 *
 * The counts follow the database, so picking a symbol on an entry or deleting an entry shows up in the chart
 * without the screen reading everything again. The counting and the ordering stay in [SymbolStatistics], so the
 * view model only turns the stored entries into the state the chart draws.
 */
@HiltViewModel
class SymbolChartViewModel
    @Inject
    constructor(
        diaryRepository: DiaryRepository,
    ) : ViewModel() {
        val uiState: StateFlow<SymbolChartUiState> =
            diaryRepository.observeDiariesWithPhotos()
                .map { diaries -> SymbolChartUiState(symbols = SymbolStatistics.ranked(diaries), isLoading = false) }
                .flowOn(Dispatchers.Default)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = SymbolChartUiState(),
                )

        companion object {
            private const val STOP_TIMEOUT_MILLIS = 5_000L
        }
    }
