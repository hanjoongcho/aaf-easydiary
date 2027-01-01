package me.blog.korn123.easydiary.data.local.datasource

import kotlinx.coroutines.flow.Flow
import me.blog.korn123.easydiary.data.datasource.DiaryDataSource
import me.blog.korn123.easydiary.data.local.dao.DiaryDao
import me.blog.korn123.easydiary.data.local.entity.DiaryEntity
import me.blog.korn123.easydiary.data.local.entity.PhotoUriEntity
import me.blog.korn123.easydiary.data.local.mapper.toDomain
import me.blog.korn123.easydiary.data.local.relations.DiaryCalendarRow
import me.blog.korn123.easydiary.data.local.relations.DiaryWithPhotos
import me.blog.korn123.easydiary.domain.model.Diary
import javax.inject.Inject

class DiaryLocalDataSourceImpl
    @Inject
    constructor(
        private val diaryDao: DiaryDao,
    ) : DiaryDataSource {
        override fun getDiariesWithPhotosFlow(
            query: String?,
            isSensitive: Boolean,
            startTimeMillis: Long,
            endTimeMillis: Long,
            symbolSequence: Int,
            tagIds: List<Long>,
        ): Flow<List<DiaryWithPhotos>> =
            diaryDao.getDiariesWithPhotosFlow(
                query,
                isSensitive,
                startTimeMillis,
                endTimeMillis,
                symbolSequence,
                tagIds,
                filterByTag = tagIds.isNotEmpty(),
            )

        override suspend fun getDiariesWithPhotos(
            query: String?,
            isSensitive: Boolean,
            startTimeMillis: Long,
            endTimeMillis: Long,
            symbolSequence: Int,
            tagIds: List<Long>,
        ): List<DiaryWithPhotos> =
            diaryDao.getDiariesWithPhotos(
                query,
                isSensitive,
                startTimeMillis,
                endTimeMillis,
                symbolSequence,
                tagIds,
                filterByTag = tagIds.isNotEmpty(),
            )

        override fun observeDiaryCalendarRows(
            startTimeMillis: Long,
            endTimeMillis: Long,
        ): Flow<List<DiaryCalendarRow>> = diaryDao.observeDiaryCalendarRows(startTimeMillis, endTimeMillis)

        override fun getDiaryWithPhotosById(id: Long): Flow<DiaryWithPhotos?> = diaryDao.getDiaryWithPhotosById(id)

        override fun getDiaryWithPhotosByPhotoUri(photoUriString: String): Flow<DiaryWithPhotos?> = diaryDao.getDiaryWithPhotosByPhotoUri(photoUriString)

        override fun observeDiariesByDateString(
            dateString: String,
            isAsc: Boolean,
        ): Flow<List<DiaryWithPhotos>> = diaryDao.observeDiariesByDateString(dateString, isAsc)

        override suspend fun getDiariesByDateString(
            dateString: String,
            isAsc: Boolean,
        ): List<DiaryEntity> = diaryDao.getDiariesByDateString(dateString, isAsc)

        override suspend fun getDiariesByDateRange(
            startDate: String,
            endDate: String,
        ): List<DiaryEntity> = diaryDao.getDiariesByDateRange(startDate, endDate)

        override suspend fun getDiaryById(seq: Long): DiaryEntity? = diaryDao.getDiaryById(seq)

        override suspend fun countDiariesBySymbol(symbolSequence: Int): Int = diaryDao.countDiariesBySymbol(symbolSequence)

        override suspend fun insertDiary(diary: DiaryEntity) {
            diaryDao.insertDiary(diary)
        }

        override suspend fun insertDiaryWithPhotos(
            diary: DiaryEntity,
            photoUris: List<PhotoUriEntity>,
            tagIds: List<Long>,
        ): Long = diaryDao.insertDiaryWithPhotos(diary, photoUris, tagIds)

        override suspend fun insertDiariesWithPhotos(diariesWithPhotos: List<Pair<DiaryEntity, List<PhotoUriEntity>>>) {
            diaryDao.insertDiariesWithPhotos(diariesWithPhotos)
        }

        override suspend fun updateDiary(diary: DiaryEntity) {
            diaryDao.updateDiary(diary)
        }

        override suspend fun updateDiaries(diaries: List<DiaryEntity>) {
            diaryDao.updateDiaries(diaries)
        }

        override suspend fun updateDiaryWithPhotos(
            diary: DiaryEntity,
            photoUris: List<PhotoUriEntity>,
            tagIds: List<Long>?,
        ) {
            diaryDao.updateDiaryWithPhotos(diary, photoUris, tagIds)
        }

        override suspend fun deleteDiary(diary: DiaryEntity) {
            diaryDao.deleteDiary(diary)
        }

        override suspend fun deleteDiaryById(seq: Long) {
            diaryDao.deleteDiaryById(seq)
        }

        override suspend fun deleteDiariesByIds(ids: List<Long>): Int = diaryDao.deleteDiariesByIds(ids)

        override suspend fun deleteTemporaryDiaryBy(originDiaryId: Long) {
            diaryDao.deleteTemporaryDiaryBy(originDiaryId)
        }

        override suspend fun deleteAllDiaries() {
            diaryDao.deleteAllDiaries()
        }

        override suspend fun clearSelectedStatus() {
            diaryDao.clearSelectedStatus()
        }

        override fun getPhotoUris(): Flow<List<PhotoUriEntity>> = diaryDao.getPhotoUris()

        override fun findParentDiariesOf(sequence: Long): Flow<List<DiaryEntity>> = diaryDao.findParentDiariesOf(sequence)

        override suspend fun findOldestDiary(): Diary? = diaryDao.findOldestDiary()?.toDomain()
    }
