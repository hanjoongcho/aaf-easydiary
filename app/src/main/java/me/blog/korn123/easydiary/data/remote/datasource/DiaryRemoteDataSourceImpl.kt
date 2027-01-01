package me.blog.korn123.easydiary.data.remote.datasource

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import me.blog.korn123.easydiary.data.datasource.DiaryDataSource
import me.blog.korn123.easydiary.data.local.entity.DiaryEntity
import me.blog.korn123.easydiary.data.local.entity.PhotoUriEntity
import me.blog.korn123.easydiary.data.local.relations.DiaryCalendarRow
import me.blog.korn123.easydiary.data.local.relations.DiaryWithPhotos
import me.blog.korn123.easydiary.domain.model.Diary
import javax.inject.Inject

class DiaryRemoteDataSourceImpl
    @Inject
    constructor() : DiaryDataSource {
        override fun getDiariesWithPhotosFlow(
            query: String?,
            isSensitive: Boolean,
            startTimeMillis: Long,
            endTimeMillis: Long,
            symbolSequence: Int,
            tagIds: List<Long>,
        ): Flow<List<DiaryWithPhotos>> = flowOf(emptyList())

        override suspend fun getDiariesWithPhotos(
            query: String?,
            isSensitive: Boolean,
            startTimeMillis: Long,
            endTimeMillis: Long,
            symbolSequence: Int,
            tagIds: List<Long>,
        ): List<DiaryWithPhotos> = emptyList()

        override fun observeDiaryCalendarRows(
            startTimeMillis: Long,
            endTimeMillis: Long,
        ): Flow<List<DiaryCalendarRow>> = flowOf(emptyList())

        override fun getDiaryWithPhotosById(id: Long): Flow<DiaryWithPhotos?> = flowOf(null)

        override fun getDiaryWithPhotosByPhotoUri(photoUriString: String): Flow<DiaryWithPhotos?> = flowOf(null)

        override fun observeDiariesByDateString(
            dateString: String,
            isAsc: Boolean,
        ): Flow<List<DiaryWithPhotos>> = flowOf(emptyList())

        override suspend fun getDiariesByDateString(
            dateString: String,
            isAsc: Boolean,
        ): List<DiaryEntity> = emptyList()

        override suspend fun getDiariesByDateRange(
            startDate: String,
            endDate: String,
        ): List<DiaryEntity> = emptyList()

        override suspend fun getDiaryById(seq: Long): DiaryEntity? = null

        override suspend fun countDiariesBySymbol(symbolSequence: Int): Int = 0

        override suspend fun insertDiary(diary: DiaryEntity) {
            // Mock implementation
        }

        override suspend fun insertDiaryWithPhotos(
            diary: DiaryEntity,
            photoUris: List<PhotoUriEntity>,
            tagIds: List<Long>,
        ): Long {
            // Mock implementation
            return 0L
        }

        override suspend fun insertDiariesWithPhotos(
            diariesWithPhotos: List<Pair<DiaryEntity, List<PhotoUriEntity>>>,
        ) {
            // Mock implementation
        }

        override suspend fun updateDiary(diary: DiaryEntity) {
            // Mock implementation
        }

        override suspend fun updateDiaries(diaries: List<DiaryEntity>) {
            // Mock implementation
        }

        override suspend fun updateDiaryWithPhotos(
            diary: DiaryEntity,
            photoUris: List<PhotoUriEntity>,
            tagIds: List<Long>?,
        ) {
            // Mock implementation
        }

        override suspend fun deleteDiary(diary: DiaryEntity) {
            // Mock implementation
        }

        override suspend fun deleteDiaryById(seq: Long) {
            // Mock implementation
        }

        override suspend fun deleteDiariesByIds(ids: List<Long>): Int {
            // Mock implementation
            return 0
        }

        override suspend fun deleteTemporaryDiaryBy(originDiaryId: Long) {
            // Mock implementation
        }

        override suspend fun deleteAllDiaries() {
            // Mock implementation
        }

        override suspend fun clearSelectedStatus() {
            // Mock implementation
        }

        override fun getPhotoUris(): Flow<List<PhotoUriEntity>> = flowOf(emptyList())

        override fun findParentDiariesOf(sequence: Long): Flow<List<DiaryEntity>> = flowOf(emptyList())

        override suspend fun findOldestDiary(): Diary? = null
    }
