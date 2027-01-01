package me.blog.korn123.easydiary.domain.repository

import kotlinx.coroutines.flow.Flow
import me.blog.korn123.easydiary.data.local.entity.PhotoUriEntity
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.Tag

/*
 * =====================================================================================
 *  Data Layer Method Naming Convention
 * =====================================================================================
 *
 *  CRUD         | Dao                  | LocalDataSource  | RemoteDataSource | Repository       | ViewModel
 *  -------------+----------------------+------------------+------------------+------------------+----------
 *  Create       | insert               | insertX          | createX          | addX             | addX
 *  Read (one)   | getById/observeById  | getX/observeX    | fetchX           | getX/observeX    | loadX
 *  Read (list)  | getAll/observeAll    | getXs/observeXs  | fetchXs          | getXs/observeXs  | loadXs
 *  Update       | update               | updateX          | updateX          | updateX          | updateX
 *  Delete       | delete/deleteById    | deleteX          | deleteX          | deleteX          | deleteX
 *  Upsert       | upsert               | upsertX          | (putX)           | saveX            | saveX
 *  Sync         | -                    | -                | -                | refreshX         | refresh
 *
 *  Rules
 *  -----
 *  1. get     : suspend one-shot read from local/cache.
 *  2. observe : any function returning Flow. Always use the observe prefix.
 *  3. fetch   : network read. RemoteDataSource only. Repository never exposes fetch.
 *  4. refreshX: Remote.fetchX -> Local.upsertX. Repository only.
 *  5. saveX   : caller doesn't care insert vs update; the branch lives in Repository.
 *  6. ViewModel: no get*. Use load/refresh for state updates, onXClicked for UI events.
 *
 *  Prefix -> layer hint
 *  --------------------
 *  insert / getById / observeAll -> Dao or LocalDataSource
 *  create / fetch                -> RemoteDataSource
 *  add / save / refresh          -> Repository
 *  load / onXClicked             -> ViewModel
 * =====================================================================================
 */
interface DiaryRepository {
    fun observeDiariesWithPhotos(
        query: String? = null,
        isSensitive: Boolean = false,
        startTimeMillis: Long = 0,
        endTimeMillis: Long = 0,
        symbolSequence: Int = 0,
        tagIds: Set<Long> = emptySet(),
    ): Flow<List<Diary>>

    /**
     * The calendar grid entries between [startTimeMillis] and [endTimeMillis] without their photos or tags.
     *
     * The dashboard calendar draws only each day's symbol and summary label, so it reads this lighter flow instead
     * of [observeDiariesWithPhotos]. Photos and tags are filled in for a single date by [observeDiariesByDateString].
     */
    fun observeDiariesForCalendar(
        startTimeMillis: Long,
        endTimeMillis: Long,
    ): Flow<List<Diary>>

    fun observeDiaryWithPhotosById(id: Long): Flow<Diary?>

    fun observeDiaryWithPhotosByPhotoUri(photoUriString: String): Flow<Diary?>

    fun observePhotoUris(): Flow<List<PhotoUriEntity>>

    fun observeParentDiariesOf(sequence: Long): Flow<List<Diary>>

    suspend fun getDiariesWithPhotos(
        query: String? = null,
        isSensitive: Boolean = false,
        startTimeMillis: Long = 0,
        endTimeMillis: Long = 0,
        symbolSequence: Int = 0,
        tagIds: Set<Long> = emptySet(),
    ): List<Diary>

    fun observeDiariesByDateString(
        dateString: String,
        isAsc: Boolean = false,
    ): Flow<List<Diary>>

    suspend fun getDiariesByDateString(
        dateString: String,
        isAsc: Boolean = false,
    ): List<Diary>

    suspend fun getDiariesByDateRange(
        startDate: String,
        endDate: String,
    ): List<Diary>

    suspend fun getDiaryById(seq: Long): Diary?

    /**
     * How many entries carry the symbol [symbolSequence], the number a symbol being deleted is judged by (#352).
     *
     * The drafts an editor stores while a diary is being written are left out, the way the diary lists leave them
     * out: a draft is not an entry yet, and counting it would tell the user about an entry they cannot see.
     */
    suspend fun countDiariesBySymbol(symbolSequence: Int): Int

    suspend fun insertDiary(diary: Diary)

    /**
     * Writes [diary] and returns the sequence the database gave that entry.
     *
     * A caller that has to name the entry it just wrote needs the sequence: the dev console's sample diary seeder
     * keeps the sequences of what it wrote, so the `Delete sample diaries` button can remove exactly those entries
     * and leave the diaries the user wrote alone.
     */
    suspend fun addDiary(diary: Diary): Long

    suspend fun insertTemporaryDiary(diary: Diary)

    suspend fun duplicateDiary(diary: Diary)

    suspend fun deleteTemporaryDiaryByOriginId(originDiaryId: Long)

    suspend fun insertAllDiaries(diaries: List<Diary>)

    /**
     * Saves an edited entry. [tags] holds the tags the entry should carry; a null list means the caller edits
     * something else than the tags (the editor, encryption, linking, restoring), so the stored attachments
     * stay as they are, and an empty list is a deliberate "no tags".
     */
    suspend fun updateDiaryWithPhotos(
        diary: Diary,
        tags: List<Tag>? = null,
    )

    /**
     * Writes the tags of the entry [diaryId] as [tags], creating the tags that do not exist yet, and leaves
     * every other column, photo and link of that entry alone. The reading screen saves the tags it picked
     * with this, so tagging an entry never rewrites its contents (issue #270).
     */
    suspend fun updateDiaryTags(
        diaryId: Long,
        tags: List<Tag>,
    )

    suspend fun updateDiaries(diaries: List<Diary>)

    suspend fun deleteDiary(diary: Diary)

    suspend fun deleteDiaryById(seq: Long)

    /**
     * Removes every entry of [ids] in one transaction and returns how many entries were removed.
     *
     * The ids are deduplicated and sent in batches under SQLite's bound-variable limit, so deleting a selection of
     * any size takes one transaction and resets the photo-highlight cache once instead of once per entry. An empty
     * list deletes nothing, returns 0 and leaves the cache alone.
     */
    suspend fun deleteDiariesByIds(ids: List<Long>): Int

    suspend fun deleteAllDiaries()

    suspend fun clearSelectedStatus()

    suspend fun findOldestDiary(): Diary?
}
