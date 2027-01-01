package me.blog.korn123.easydiary.data.repository

import android.content.Context
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.blog.korn123.easydiary.data.datasource.DiaryDataSource
import me.blog.korn123.easydiary.data.datasource.LocalDataSource
import me.blog.korn123.easydiary.data.datasource.RemoteDataSource
import me.blog.korn123.easydiary.data.local.AppDatabase
import me.blog.korn123.easydiary.data.local.dao.TagDao
import me.blog.korn123.easydiary.data.local.entity.PhotoUriEntity
import me.blog.korn123.easydiary.data.local.mapper.toDomain
import me.blog.korn123.easydiary.data.local.mapper.toEntity
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import me.blog.korn123.easydiary.helper.PhotoHighlightManager
import javax.inject.Inject
import javax.inject.Singleton

/**
 * How many ids one `DELETE ... WHERE diaryId IN (:ids)` statement takes.
 *
 * SQLite binds at most 999 variables per statement, so batches stay below that with room to spare.
 */
internal const val DELETE_DIARIES_BATCH_SIZE = 500

/**
 * The batches [DiaryRepositoryImpl.deleteDiariesByIds] sends to the data source: repeated ids are dropped and the
 * rest is split so that no statement goes past SQLite's bound-variable limit.
 */
internal fun diaryDeleteBatches(ids: List<Long>): List<List<Long>> = ids.distinct().chunked(DELETE_DIARIES_BATCH_SIZE)

@Singleton
class DiaryRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: AppDatabase,
        private val tagDao: TagDao,
        @LocalDataSource private val localDataSource: DiaryDataSource,
        @RemoteDataSource private val remoteDataSource: DiaryDataSource,
        private val photoHighlightManager: PhotoHighlightManager,
    ) : DiaryRepository {
        private val dataSource: DiaryDataSource
            //            get() = if (context.config.enableJetpackRoomDatabase) localDataSource else remoteDataSource
            // FIXME: Remove temporary code when migrate to Jetpack Room
            get() = localDataSource

        override fun observeDiariesWithPhotos(
            query: String?,
            isSensitive: Boolean,
            startTimeMillis: Long,
            endTimeMillis: Long,
            symbolSequence: Int,
            tagIds: Set<Long>,
        ): Flow<List<Diary>> =
            dataSource
                .getDiariesWithPhotosFlow(
                    query,
                    isSensitive,
                    startTimeMillis,
                    endTimeMillis,
                    symbolSequence,
                    tagIds.toList(),
                ).map { entities ->
                    entities.map { it.toDomain() }
                }

        override fun observeDiariesForCalendar(
            startTimeMillis: Long,
            endTimeMillis: Long,
        ): Flow<List<Diary>> =
            dataSource
                .observeDiaryCalendarRows(startTimeMillis, endTimeMillis)
                .map { rows -> rows.map { it.toDomain() } }

        override fun observeDiaryWithPhotosById(id: Long): Flow<Diary?> = dataSource.getDiaryWithPhotosById(id).map { it?.toDomain() }

        override fun observeDiaryWithPhotosByPhotoUri(photoUriString: String): Flow<Diary?> = dataSource.getDiaryWithPhotosByPhotoUri(photoUriString).map { it?.toDomain() }

        override fun observePhotoUris(): Flow<List<PhotoUriEntity>> = dataSource.getPhotoUris()

        override fun observeParentDiariesOf(sequence: Long): Flow<List<Diary>> =
            dataSource.findParentDiariesOf(sequence).map { entities ->
                entities.map { it.toDomain() }
            }

        override suspend fun getDiariesWithPhotos(
            query: String?,
            isSensitive: Boolean,
            startTimeMillis: Long,
            endTimeMillis: Long,
            symbolSequence: Int,
            tagIds: Set<Long>,
        ): List<Diary> =
            dataSource
                .getDiariesWithPhotos(
                    query,
                    isSensitive,
                    startTimeMillis,
                    endTimeMillis,
                    symbolSequence,
                    tagIds.toList(),
                ).map { it.toDomain() }

        override fun observeDiariesByDateString(
            dateString: String,
            isAsc: Boolean,
        ): Flow<List<Diary>> =
            dataSource.observeDiariesByDateString(dateString, isAsc).map { entities ->
                entities.map { it.toDomain() }
            }

        override suspend fun getDiariesByDateString(
            dateString: String,
            isAsc: Boolean,
        ): List<Diary> =
            dataSource.getDiariesByDateString(dateString, isAsc).map {
                it.toDomain()
            }

        override suspend fun getDiariesByDateRange(
            startDate: String,
            endDate: String,
        ): List<Diary> = dataSource.getDiariesByDateRange(startDate, endDate).map { it.toDomain() }

        override suspend fun getDiaryById(seq: Long): Diary? = dataSource.getDiaryById(seq)?.toDomain()

        override suspend fun countDiariesBySymbol(symbolSequence: Int): Int = dataSource.countDiariesBySymbol(symbolSequence)

        override suspend fun insertDiary(diary: Diary) {
            addDiary(diary)
        }

        override suspend fun addDiary(diary: Diary): Long =
            // The entry, its photos and its tags are one write: a half saved entry would show a diary without
            // the tags the writer picked (issue #270).
            database.withTransaction {
                val tagIds = resolveTagIds(diary.tags)
                val diaryEntity = diary.toEntity()
                val photoEntities = diary.photoUris.map { it.toEntity(diaryEntity.diaryId) }
                dataSource.insertDiaryWithPhotos(diaryEntity, photoEntities, tagIds)
            }.also { onPhotoDaysChanged() }

        override suspend fun insertTemporaryDiary(diary: Diary) {
            database.withTransaction {
                dataSource.deleteTemporaryDiaryBy(diary.originDiaryId)
                val tagIds = resolveTagIds(diary.tags)
                val diaryEntity = diary.toEntity()
                val photoEntities = diary.photoUris.map { it.toEntity(diaryEntity.diaryId) }
                dataSource.insertDiaryWithPhotos(diaryEntity, photoEntities, tagIds)
            }
        }

        override suspend fun duplicateDiary(diary: Diary) {
            insertDiary(
                diary.copy(
                    diaryId = DiaryEditingConstants.DIARY_SEQUENCE_INIT,
                    originDiaryId = DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT,
                    currentTimeMillis = System.currentTimeMillis(),
                    // The duplicate is a copy written now, so it takes today's date even when the original is
                    // an 'All day' diary that keeps its own date (issue #214).
                    dateString = null,
                ),
            )
        }

        override suspend fun deleteTemporaryDiaryByOriginId(originDiaryId: Long) {
            dataSource.deleteTemporaryDiaryBy(originDiaryId)
        }

        override suspend fun insertAllDiaries(diaries: List<Diary>) {
            val diariesWithPhotos =
                diaries.map { diary ->
                    val diaryEntity = diary.toEntity()
                    val photoEntities = diary.photoUris.map { it.toEntity(diaryEntity.diaryId) }
                    Pair(diaryEntity, photoEntities)
                }
            dataSource.insertDiariesWithPhotos(diariesWithPhotos)
            onPhotoDaysChanged()
        }

        override suspend fun updateDiaries(diaries: List<Diary>) {
            dataSource.updateDiaries(diaries.map { it.toEntity() })
        }

        override suspend fun updateDiaryWithPhotos(
            diary: Diary,
            tags: List<Tag>?,
        ) {
            database.withTransaction {
                val tagIds = tags?.let { resolveTagIds(it) }
                val diaryEntity = diary.toEntity()
                val photoEntities = diary.photoUris.map { it.toEntity(diaryEntity.diaryId) }
                dataSource.updateDiaryWithPhotos(diaryEntity, photoEntities, tagIds)
            }
            onPhotoDaysChanged()
        }

        /**
         * The stored ids of [tags], creating the tags that do not exist yet. Names are resolved instead of
         * trusting the ids a caller holds, because a tag created in the picker only becomes a row when the
         * entry that carries it is written.
         */
        private suspend fun resolveTagIds(tags: List<Tag>): List<Long> {
            if (tags.isEmpty()) return emptyList()
            return tagDao.ensureTags(tags.map { it.name }).map { it.tagId }
        }

        override suspend fun updateDiaryTags(
            diaryId: Long,
            tags: List<Tag>,
        ) {
            // Only the attachments of this entry are replaced: the reading screen changes tags on an entry it
            // does not edit, so its contents, photos and links are left as they are (issue #270).
            database.withTransaction {
                val tagIds = resolveTagIds(tags)
                database.diaryDao().replaceDiaryTagCrossRefs(diaryId, tagIds)
            }
        }

        override suspend fun deleteDiary(diary: Diary) {
            val entity = diary.toEntity()
            dataSource.deleteDiary(entity)
            onPhotoDaysChanged()
        }

        override suspend fun deleteDiaryById(seq: Long) {
            dataSource.deleteDiaryById(seq)
            onPhotoDaysChanged()
        }

        override suspend fun deleteDiariesByIds(ids: List<Long>): Int {
            val batches = diaryDeleteBatches(ids)
            if (batches.isEmpty()) return 0
            // One transaction for every batch, so a failure or cancellation halfway removes none of the entries
            // and the observers of the database see one change instead of one per entry.
            val deleted =
                database.withTransaction {
                    batches.sumOf { batch -> dataSource.deleteDiariesByIds(batch) }
                }
            if (deleted > 0) onPhotoDaysChanged()
            return deleted
        }

        override suspend fun deleteAllDiaries() {
            dataSource.deleteAllDiaries()
            onPhotoDaysChanged()
        }

        override suspend fun clearSelectedStatus() {
            dataSource.clearSelectedStatus()
        }

        override suspend fun findOldestDiary(): Diary? = dataSource.findOldestDiary()

        /**
         * The photo days the banner lines up are a cached scan of every entry, so a write that can add, move or
         * remove one drops that scan. A temporary entry is left out on purpose: it is written while the writer is
         * still typing and never carries a photo day the banner shows.
         */
        private fun onPhotoDaysChanged() {
            photoHighlightManager.invalidateCache()
        }
    }
