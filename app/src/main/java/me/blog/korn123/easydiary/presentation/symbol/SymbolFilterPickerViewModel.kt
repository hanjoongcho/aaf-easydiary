package me.blog.korn123.easydiary.presentation.symbol

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository
import me.blog.korn123.easydiary.extensions.config
import javax.inject.Inject

data class SymbolFilterPickerUiState(
    val selectedSymbols: List<Int> = emptyList(),
    val categories: List<SymbolCategoryPage> = emptyList(),
    val alertDialogMessage: String? = null,
    val scrollToBottomEvent: Boolean = false,
)

@HiltViewModel
class SymbolFilterPickerViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val customSymbolRepository: CustomSymbolRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(SymbolFilterPickerUiState())
        val uiState: StateFlow<SymbolFilterPickerUiState> = _uiState.asStateFlow()

        init {
            loadData()
        }

        /**
         * Reads the symbols the filter can choose from.
         *
         * The tabs are the ones of [SymbolCategories], built with the custom symbols the user added, so the filter
         * offers every symbol the editor does. They are built without the `+` tile: adding a symbol is done from the
         * editor, and a filter cannot add a picture to the diary it filters.
         */
        fun loadData() {
            viewModelScope.launch {
                val selected = parseSelectedSymbols(context.config.selectedSymbols)
                val categories =
                    SymbolCategories.build(
                        context = context,
                        customSymbols = customSymbolRepository.getAllCustomSymbols(),
                        includeAddTile = false,
                    )
                _uiState.update {
                    it.copy(
                        selectedSymbols = selected,
                        categories = categories,
                    )
                }
            }
        }

        fun removeSymbol(sequence: Int) {
            val currentSelected = _uiState.value.selectedSymbols
            val filteredList = currentSelected.filter { it != sequence }
            if (filteredList.isNotEmpty()) {
                _uiState.update { it.copy(selectedSymbols = filteredList) }
            } else {
                _uiState.update {
                    it.copy(
                        alertDialogMessage = context.getString(R.string.symbol_filter_picker_remove_guide_message),
                    )
                }
            }
        }

        fun addSymbol(symbolSequence: Int) {
            if (symbolSequence <= 0) return
            val currentSelected = _uiState.value.selectedSymbols
            if (currentSelected.contains(symbolSequence)) {
                _uiState.update {
                    it.copy(
                        alertDialogMessage = context.getString(R.string.symbol_filter_picker_duplicate_guide_message),
                    )
                }
            } else {
                val updatedList = currentSelected + symbolSequence
                _uiState.update {
                    it.copy(
                        selectedSymbols = updatedList,
                        scrollToBottomEvent = true,
                    )
                }
            }
        }

        fun saveSelectedSymbols() {
            context.config.selectedSymbols = _uiState.value.selectedSymbols.joinToString(",")
        }

        fun onScrollToBottomHandled() {
            _uiState.update { it.copy(scrollToBottomEvent = false) }
        }

        fun dismissAlertDialog() {
            _uiState.update { it.copy(alertDialogMessage = null) }
        }

        private fun parseSelectedSymbols(selectedSymbolsString: String): List<Int> {
            if (selectedSymbolsString.isBlank()) return emptyList()
            return selectedSymbolsString.split(",")
                .mapNotNull { it.toIntOrNull() }
        }
    }
