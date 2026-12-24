package me.blog.korn123.easydiary.presentation.diary

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.GalleryAdapter
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.History
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.domain.repository.TagRepository
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.helper.AAF_TEST
import me.blog.korn123.easydiary.helper.CALENDAR_SORTING_ASC
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.DiaryComponentConstants
import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import me.blog.korn123.easydiary.helper.PhotoHighlightManager
import me.blog.korn123.easydiary.helper.PhotoHighlightState
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.OnThisDayUtils
import me.blog.korn123.easydiary.utils.PhotoHighlightUtils
import java.io.File
import java.text.MessageFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class DiaryViewModel
    @Inject
    constructor(
        app: Application,
        private val diaryRepository: DiaryRepository,
        private val tagRepository: TagRepository,
        private val photoHighlightManager: PhotoHighlightManager,
    ) : AndroidViewModel(app) {
        val app = app
        var isLoading by mutableStateOf(false)
        var loadingMessage by mutableStateOf<String?>(null)

        /** What the photo highlight banner draws, or why it has nothing to draw yet (issue #399). */
        val photoHighlightState: StateFlow<PhotoHighlightState> = photoHighlightManager.state

        /**
         * Asks for the photo days when the cached answer is missing or stale. The scan is single-flight and
         * outlives this ViewModel, so the screens can call it freely from `onResume`.
         */
        fun updatePhotoHighlightIfNeeded() {
            photoHighlightManager.updateIfNeeded {
                try {
                    calculatePhotoHighlight()
                } catch (e: Exception) {
                    Log.w(AAF_TEST, "photo highlight scan failed", e)
                    throw e
                }
            }
        }

        /**
         * Every entry is scanned once for the photo days the banner lines up, oldest first. An entry-less database
         * and a database without photos both end as an empty list: the manager turns that into a finished answer so
         * the screens stop waiting instead of showing an empty banner area until the app restarts.
         *
         * Which day each period shows is decided by [PhotoHighlightUtils] in calendar days, so the hour the scan runs
         * at cannot change the result (issue #408).
         */
        private suspend fun calculatePhotoHighlight(): List<History> {
            val startTime = System.currentTimeMillis()
            Log.i(AAF_TEST, "updateHistory start from ViewModel")

            val oldestDiary = findOldestDiary() ?: return emptyList()
            val allDiaries = findDiary(null)

            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val oldestDate = PhotoHighlightUtils.dateOf(oldestDiary, zone) ?: today
            val highlights = PhotoHighlightUtils.highlights(today, oldestDate, allDiaries, zone)

            val historyItems = mutableListOf<History>()
            highlights.forEach { highlight ->
                val historyTag =
                    if (highlight.period.isYearly) {
                        MessageFormat.format(
                            app.getString(R.string.yearly_highlight_tag),
                            highlight.period.yearsAgo,
                        )
                    } else {
                        MessageFormat.format(
                            app.getString(R.string.monthly_highlight_tag),
                            highlight.period.monthsAgo,
                        )
                    }

                highlight.diaries.forEach { diary ->
                    diary.photoUrisWithEncryptionPolicy()?.forEach { photoUri ->
                        historyItems.add(
                            History(
                                historyTag,
                                DateUtils.getDateStringFromTimeMillis(
                                    diary.dateAnchorTimeMillis(),
                                    SimpleDateFormat.FULL,
                                ),
                                if (diary.isEncrypt) {
                                    ""
                                } else {
                                    EasyDiaryUtils.getApplicationDataDirectory(app) + photoUri.getFilePath()
                                },
                                diary.diaryId,
                            ),
                        )
                    }
                }
            }
            historyItems.reverse()
            Log.i(
                AAF_TEST,
                "[highlight count: ${highlights.size}] updateHistory step-02 finished time in ViewModel: ${System.currentTimeMillis() - startTime}",
            )

            return historyItems
        }

        fun invalidatePhotoHighlightCache() {
            photoHighlightManager.invalidateCache()
        }

        val query = MutableStateFlow("")
        val isSensitive = MutableStateFlow(false)
        val startTimeMillis = MutableStateFlow(0L)
        val endTimeMillis = MutableStateFlow(0L)
        val symbolSequence = MutableStateFlow(0)

        /** The tags the main screen is filtered by, or an empty set when every entry is shown (issue #270). */
        val selectedTagIds = MutableStateFlow<Set<Long>>(emptySet())

        /** The tags at least one entry carries, offered as filter chips on the main screen. */
        val tagsInUse: StateFlow<List<Tag>> =
            tagRepository
                .observeTagsInUse()
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = emptyList(),
                )

        /**
         * Adds the tag to the filter when it is not selected, or takes it out when it is (issue #463). Several
         * selected tags match entries carrying any one of them, an OR filter.
         */
        fun toggleTagFilter(tagId: Long) {
            selectedTagIds.update { current ->
                if (tagId in current) current - tagId else current + tagId
            }
        }

        /** Shows every entry: no tag filters the list. */
        fun clearTagFilter() {
            selectedTagIds.value = emptySet()
        }

        /** Filters the list by [tagIds] as an OR filter; an empty set shows every entry. */
        fun setTagFilters(tagIds: Set<Long>) {
            selectedTagIds.value = tagIds
        }

        /**
         * Drops a selected tag that no entry carries any more, so deleting the last entry of a tag (or the tag
         * itself) while the screen is filtered by it cannot leave an empty list with no chip left to clear it.
         */
        init {
            viewModelScope.launch {
                tagRepository.observeTagsInUse().collect { tagsInUse ->
                    val activeIds = tagsInUse.map { it.tagId }.toSet()
                    selectedTagIds.update { current -> current.intersect(activeIds) }
                }
            }
        }

        val checkFutureDiaryOption = MutableStateFlow(true)
        private val refreshTrigger = MutableStateFlow(0L)

        fun refreshDiaries() {
            refreshTrigger.value = System.currentTimeMillis()
        }

        data class FindDiaryParams(
            val query: String?,
            val isSensitive: Boolean = false,
            val startTimeMillis: Long = 0,
            val endTimeMillis: Long = 0,
            val symbolSequence: Int = 0,
            val tagIds: Set<Long> = emptySet(),
            val checkFutureDiaryOption: Boolean = false,
        )

        private val findDiaryParams =
            combine(
                query.combine(refreshTrigger) { q, _ -> q },
                isSensitive,
                startTimeMillis,
                endTimeMillis,
                combine(symbolSequence, selectedTagIds) { symbol, tagIds -> symbol to tagIds },
            ) {
                query,
                isSensitive,
                startTimeMillis,
                endTimeMillis,
                symbolAndTag,
                ->
                FindDiaryParams(
                    query,
                    app.config.diarySearchQueryCaseSensitive,
                    startTimeMillis,
                    endTimeMillis,
                    symbolAndTag.first,
                    symbolAndTag.second,
                    checkFutureDiaryOption.value,
                )
            }

        @OptIn(ExperimentalCoroutinesApi::class)
        val diaries: StateFlow<List<Diary>> =
            findDiaryParams
                .flatMapLatest { params ->
                    diaryRepository
                        .observeDiariesWithPhotos(
                            query = params.query,
                            isSensitive = params.isSensitive,
                            startTimeMillis = params.startTimeMillis,
                            endTimeMillis = params.endTimeMillis,
                            symbolSequence = params.symbolSequence,
                            tagIds = params.tagIds,
                        ).map {
                            EasyDiaryUtils.resolveDiaryFilter(
                                it,
                                app,
                                params.startTimeMillis,
                                params.endTimeMillis,
                                params.symbolSequence,
                                params.checkFutureDiaryOption,
                            )
                        }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = emptyList(),
                )

        val taskTodoCount: StateFlow<Int> =
            diaryRepository
                .observeDiariesWithPhotos()
                .map { list ->
                    list.count { it.symbolSequence in 80..81 }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = 0,
                )

        suspend fun getTaskTodoCount(): Int =
            withContext(Dispatchers.IO) {
                findDiary(query = null)
                    .count { it.symbolSequence in 80..81 }
            }

        suspend fun findDiary(
            query: String?,
            isSensitive: Boolean = false,
            startTimeMillis: Long = 0,
            endTimeMillis: Long = 0,
            symbolSequence: Int = 0,
            checkFutureDiaryOption: Boolean = false,
            tagIds: Set<Long> = emptySet(),
        ): List<Diary> =
            EasyDiaryUtils.resolveDiaryFilter(
                diaryRepository
                    .getDiariesWithPhotos(
                        query = query,
                        isSensitive = isSensitive,
                        startTimeMillis = startTimeMillis,
                        endTimeMillis = endTimeMillis,
                        symbolSequence = symbolSequence,
                        tagIds = tagIds,
                    ),
                app,
                startTimeMillis,
                endTimeMillis,
                symbolSequence,
                checkFutureDiaryOption,
            )

        suspend fun findDiaryById(sequence: Long): Diary? = diaryRepository.observeDiaryWithPhotosById(sequence).first()

        /** Every stored tag, including the ones no entry carries yet, for the reading screen's tag picker. */
        suspend fun findAllTags(): List<Tag> = tagRepository.getAllTags()

        suspend fun findOldestDiary(): Diary? =
            diaryRepository
                .findOldestDiary()

        suspend fun findFirstDiary(): Diary? =
            findDiary(null)
                .filter { it.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT }
                .minByOrNull { it.currentTimeMillis }

        suspend fun findParentDiariesOf(
            sequence: Long,
        ): List<Diary> = diaryRepository.observeParentDiariesOf(sequence).first()

        suspend fun findDiaryByDateString(
            dateString: String,
            isAsc: Boolean = false,
        ): List<Diary> =
            diaryRepository
                .getDiariesByDateString(dateString, isAsc)

        suspend fun findTemporaryDiaryBy(
            originSequence: Long,
        ): Diary? =
            // A draft row carries the sequence it was written for as its originDiaryId, and resolveDiaryFilter()
            // drops such rows from every diary list, so the draft has to be read from the repository directly
            // instead of findDiary() (issue #261).
            diaryRepository
                .getDiariesWithPhotos()
                .firstOrNull { it.originDiaryId == originSequence }

        suspend fun getDiaryCount(): Int = findDiary(query = null).size

        suspend fun getMaxDiarySequence(): Long = findDiary(null).maxByOrNull { it.diaryId }?.diaryId ?: 1L

        suspend fun getSymbolUsedCountMap(
            isReverse: Boolean = false,
            startTimeMillis: Long = 0,
            endTimeMillis: Long = 0,
        ): Map<Int, Int> {
            val listDiary =
                this.findDiary(
                    null,
                    false,
                    startTimeMillis,
                    endTimeMillis,
                )

            val map = hashMapOf<Int, Int>()
            listDiary.forEach { diaryDto ->
                val targetColumn = diaryDto.symbolSequence
                if (targetColumn != 0) {
                    if (map[targetColumn] == null) {
                        map[targetColumn] = 1
                    } else {
                        map[targetColumn] = (map[targetColumn] ?: 0) + 1
                    }
                }
            }
            return when (isReverse) {
                true -> map.toList().sortedByDescending { (_, value) -> value }.toMap()
                false -> map.toList().sortedBy { (_, value) -> value }.toMap()
            }
        }

        suspend fun applyFilter(mode: String?): List<Diary> {
            val currentTime = System.currentTimeMillis()

            return when (mode) {
                DiaryComponentConstants.MODE_TASK_TODO -> {
                    findDiary(query = null)
                        .filter { it.symbolSequence in 80..81 }
                        .reversed()
                }

                DiaryComponentConstants.MODE_TASK_DOING -> {
                    findDiary(query = null, symbolSequence = 81)
                }

                DiaryComponentConstants.MODE_TASK_DONE -> {
                    findDiary(query = null)
                        .filter { it.symbolSequence in 82..83 }
                }

                DiaryComponentConstants.MODE_TASK_CANCEL -> {
                    findDiary(query = null, symbolSequence = 83)
                }

                DiaryComponentConstants.MODE_FUTURE -> {
                    findDiary(query = null)
                        .filter { it.symbolSequence !in 80..83 && it.currentTimeMillis > currentTime }
                        .reversed()
                }

                DiaryComponentConstants.MODE_ON_THIS_DAY -> {
                    OnThisDayUtils.diariesOfPastYearsOn(findDiary(query = null))
                }

                else -> {
                    findDiary(query = null)
                        .filter { it.symbolSequence !in 80..83 && it.currentTimeMillis <= currentTime }
                        .take(100)
                }
            }
        }

        suspend fun getAttachedPhotos(
            context: Context,
        ): List<GalleryAdapter.AttachedPhoto>? =
            withContext(Dispatchers.IO) {
                val photoDirectory =
                    File(EasyDiaryUtils.getApplicationDataDirectory(context) + DIARY_PHOTO_DIRECTORY)
                val files = photoDirectory.listFiles() ?: return@withContext null

                val diaryMap = mutableMapOf<String, Diary>()
                diaryRepository
                    .getDiariesWithPhotos()
                    .filter { it.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT }
                    .forEach { diary ->
                        diary.photoUris.forEach { photo ->
                            photo.photoUri?.let { uri ->
                                val fileName = uri.substringAfterLast('/')
                                if (!diaryMap.containsKey(fileName)) {
                                    diaryMap[fileName] = diary
                                }
                            }
                        }
                    }

                files
                    .map { file ->
                        val diary = diaryMap[file.name]
                        GalleryAdapter.AttachedPhoto(file, false, diary)
                    }.sortedByDescending { item ->
                        // java.io.File has no portable creation-time API, so unlinked photos fall back
                        // to lastModified() (for newly attached or cropped files it is their creation time).
                        item.diary?.currentTimeMillis ?: item.file.lastModified()
                    }
            }

        fun observeDateStringMap(
            month: Int,
            year: Int,
        ): Flow<Map<String, List<Diary>>> {
            val targetMonth = YearMonth.of(year, month)
            val startOfMonth = targetMonth.atDay(1)
            val startDate = startOfMonth.minusWeeks(7)
            val endDate = startOfMonth.plusWeeks(7)
            val sortAsc = app.config.calendarSorting == CALENDAR_SORTING_ASC

            val startMillis =
                startDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val endMillis =
                endDate
                    .atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli() + 86400000L

            return diaryRepository
                .observeDiariesWithPhotos(
                    startTimeMillis = startMillis,
                    endTimeMillis = endMillis,
                ).map { allDiariesInRange ->
                    val groupedMap =
                        if (sortAsc) {
                            allDiariesInRange.sortedBy { it.currentTimeMillis }
                        } else {
                            allDiariesInRange.sortedByDescending { it.currentTimeMillis }
                        }.groupBy { it.dateString ?: "" }

                    val resultMap = mutableMapOf<String, List<Diary>>()
                    var currentDate = startDate
                    while (!currentDate.isAfter(endDate)) {
                        val dateStr = currentDate.toString()
                        resultMap[dateStr] = groupedMap[dateStr] ?: emptyList()
                        currentDate = currentDate.plusDays(1)
                    }
                    resultMap
                }
        }

        suspend fun getDateStringMap(
            month: Int,
            year: Int,
        ): Map<String, List<Diary>> {
            val targetMonth = YearMonth.of(year, month)
            val startOfMonth = targetMonth.atDay(1)
            val startDate = startOfMonth.minusWeeks(7)
            val endDate = startOfMonth.plusWeeks(7)
            val sortAsc = app.config.calendarSorting == CALENDAR_SORTING_ASC

            val allDiariesInRange =
                if (app.config.enableJetpackRoomDatabase) {
                    diaryRepository.getDiariesByDateRange(startDate.toString(), endDate.toString())
                } else {
                    val dateList = mutableListOf<String>()
                    var current = startDate
                    while (!current.isAfter(endDate)) {
                        dateList.add(current.toString())
                        current = current.plusDays(1)
                    }
                    return dateList.associateWith { findDiaryByDateString(it, sortAsc) }
                }

            val groupedMap =
                if (sortAsc) {
                    allDiariesInRange.sortedBy { it.currentTimeMillis }
                } else {
                    allDiariesInRange.sortedByDescending { it.currentTimeMillis }
                }.groupBy { it.dateString ?: "" }

            val resultMap = mutableMapOf<String, List<Diary>>()
            var currentDate = startDate
            while (!currentDate.isAfter(endDate)) {
                val dateStr = currentDate.toString()
                resultMap[dateStr] = groupedMap[dateStr] ?: emptyList()
                currentDate = currentDate.plusDays(1)
            }
            return resultMap
        }
    }
