package me.blog.korn123.easydiary.presentation.dev.sample

import android.content.Context
import androidx.core.content.edit
import java.io.File
import java.io.IOException
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.random.Random
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.domain.model.Alarm
import me.blog.korn123.easydiary.domain.model.DDay
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.extensions.alarmRepository
import me.blog.korn123.easydiary.extensions.cancelAlarmClock
import me.blog.korn123.easydiary.extensions.dDayRepository
import me.blog.korn123.easydiary.extensions.diaryRepository
import me.blog.korn123.easydiary.extensions.getSharedPrefs
import me.blog.korn123.easydiary.extensions.tagRepository
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.FILE_URI_PREFIX
import me.blog.korn123.easydiary.utils.EasyDiaryUtils

/**
 * Writes and removes the sample diaries of the dev console (screenshots and screen recordings).
 *
 * The samples are ordinary entries of the database, so every screen of the app shows them the way it shows a diary
 * the user wrote: the list, the calendar, the dashboard cards, the charts and the tag filters. That is what makes
 * them useful, and it is also the reason this class keeps a record of what it wrote: the sequences of the entries it
 * inserted are stored in the preferences ([KEY_SAMPLE_DIARY_IDS]) and [deleteSamples] removes those and only those,
 * so pressing the button never removes a diary the user wrote.
 *
 * The tags whose rows the seeding created are recorded the same way ([KEY_SAMPLE_TAG_IDS]). A tag row outlives the
 * last entry that carried it, so removing the samples would otherwise leave behind tags that no entry uses. Only the
 * recorded tags are considered, and only while no entry carries them any more.
 *
 * The photos the seeding copied into the app's `Photos/` folder are recorded too ([KEY_SAMPLE_PHOTO_FILES]), because a
 * photo file outlives the diary row that pointed at it and would otherwise sit in the gallery as an unlinked photo
 * after the samples are removed. The record holds the file names the seeding wrote itself, so [deleteSamples]
 * deletes those copies and never a photo the user took or attached to their own diary.
 *
 * The photos come from `assets/sample_photos/`, a folder only the `lab` flavor ships. The catalogs themselves live
 * under the same `lab` assets (`app/src/lab/assets/sample_diaries_*.json`), so the sample data exists only in a
 * `lab` build: [generate] writes nothing on any other flavor, and the dev console does not offer it there.
 *
 * A catalog may also list sample D-Days ([SampleDDaySpec]) next to its diary entries, and [generate] inserts them
 * through the D-Day repository with their target day counted from the generating day. The ids of the D-Days the
 * seeding inserted are recorded too ([KEY_SAMPLE_DDAY_IDS]) and [deleteSamples] removes only those, so a D-Day the
 * user made is never touched.
 *
 * The same goes for the sample schedules ([SampleScheduleSpec]) the catalog lists: [generate] inserts them as ordinary
 * `Alarm` rows, switched off, under the smallest ids no stored alarm uses (the slot the schedule page gives a new
 * schedule), so a sample schedule never replaces a schedule the user saved. Because every one of them is off, writing
 * the samples registers no live alarm and starts no backup. The ids the seeding inserted are recorded
 * ([KEY_SAMPLE_ALARM_IDS]), and [deleteSamples] cancels and removes only those rows, so a schedule the user made is
 * never touched.
 *
 * Call the methods from a worker thread: they read the assets and write the database.
 *
 * The record lives in the app preferences, so wiping the settings forgets which entries came from a sample run. The
 * entries themselves stay, and the button then refuses to guess: it says there is nothing recorded instead of
 * deleting something that might be the user's.
 */
class SampleDiarySeeder(
    private val context: Context,
) {
    /** What [generate] wrote. */
    data class SeedResult(
        val inserted: Int,
        val tagsCreated: Int,
        val removedBeforeGenerate: Int,
        val photosAttached: Int = 0,
        val ddaysInserted: Int = 0,
        val schedulesInserted: Int = 0,
    )

    /** What [deleteSamples] removed. */
    data class DeleteResult(
        val deletedDiaries: Int,
        val removedTags: Int,
        val keptTags: Int,
        val removedPhotos: Int = 0,
        val deletedDDays: Int = 0,
        val deletedAlarms: Int = 0,
    )

    /** The number of entries an earlier run wrote that are still in the database. */
    suspend fun recordedSampleCount(): Int = recordedDiaryIds().count { id -> context.diaryRepository.getDiaryById(id) != null }

    /** The number of D-Days an earlier run wrote that are still in the database. */
    suspend fun recordedDDayCount(): Int {
        val storedIds = context.dDayRepository.getAllDDays().map { it.id }.toSet()
        return recordedDDayIds().count { id -> id in storedIds }
    }

    /** The number of schedules an earlier run wrote that are still in the database. */
    suspend fun recordedAlarmCount(): Int {
        val storedIds = context.alarmRepository.getAllAlarms().map { it.alarmId }.toSet()
        return recordedAlarmIds().count { id -> id in storedIds }
    }

    /**
     * Writes every entry of [locale].
     *
     * The catalogs and sample photos are assets of the `lab` flavor only, so a build of any other flavor writes
     * nothing and reports an empty result instead of failing on a missing asset.
     *
     * @param replaceExisting when true, the entries recorded by an earlier run are removed first, which is what the
     * `Replace` answer of the confirmation dialog asks for. When false the new entries are added beside them.
     */
    suspend fun generate(
        locale: SampleDiaryLocale,
        replaceExisting: Boolean = false,
    ): SeedResult {
        if (!BuildConfig.IS_LAB) {
            return SeedResult(inserted = 0, tagsCreated = 0, removedBeforeGenerate = 0)
        }
        val removed = if (replaceExisting) deleteSamples().deletedDiaries else 0
        val specs = SampleDiaryCatalog.load(context, locale)
        val ddaySpecs = SampleDiaryCatalog.loadDDays(context, locale)
        val scheduleSpecs = SampleDiaryCatalog.loadSchedules(context, locale)
        val tagIdsBefore = context.tagRepository.getAllTags().map { it.tagId }.toSet()
        val now = ZonedDateTime.now()
        val photoSelections =
            SamplePhotoPicker.selectForEntries(
                pool = samplePhotoAssetNames(),
                entryCount = specs.size,
                random = Random.Default,
            )
        val ddayTargets =
            ddaySpecs.map { spec ->
                spec.title to now.toLocalDate().plusDays(spec.daysOffset.toLong()).atStartOfDay(now.zone).toInstant().toEpochMilli()
            }
        val ddayIdsBefore = context.dDayRepository.getAllDDays().map { it.id }.toSet()
        val alarmIds = nextFreeAlarmIds(context.alarmRepository.getAllAlarms().map { it.alarmId }.toSet(), scheduleSpecs.size)

        val writtenIds = mutableListOf<Long>()
        val writtenPhotos = mutableListOf<String>()
        val writtenAlarmIds = mutableListOf<Int>()
        try {
            specs.forEachIndexed { index, spec ->
                val photos = mutableListOf<PhotoUri>()
                photoSelections.getOrNull(index).orEmpty().forEach { assetName ->
                    copySamplePhoto(assetName)?.let { copied ->
                        photos += copied.first
                        writtenPhotos += copied.second
                    }
                }
                val diary =
                    Diary(
                        currentTimeMillis = SampleDiaryCatalog.timeMillis(spec, now, index),
                        title = spec.title,
                        contents = spec.contents,
                        symbolSequence = spec.symbol,
                        tags = spec.tags.map { name -> Tag(name = name) },
                        photoUris = photos,
                        isAllDay = spec.isAllDay,
                    )
                writtenIds += context.diaryRepository.addDiary(diary)
            }
            ddayTargets.forEach { (title, targetTimeStamp) ->
                context.dDayRepository.insertDDay(DDay(targetTimeStamp = targetTimeStamp, title = title))
            }
            // Every cataloged schedule is switched off (parseSchedules rejects an enabled one), so writing them
            // registers no live alarm and starts no backup. The schedule page shows them as they are.
            scheduleSpecs.zip(alarmIds).forEach { (spec, alarmId) ->
                context.alarmRepository.insertAlarm(
                    Alarm(
                        alarmId = alarmId,
                        timeInMinutes = spec.timeInMinutes,
                        days = spec.days,
                        isEnabled = spec.isEnabled,
                        label = spec.label,
                        workMode = spec.workMode,
                    ),
                )
                writtenAlarmIds += alarmId
            }
        } catch (e: Exception) {
            // The copies and D-Days of this run are not on the record yet, so remove them before the failure is reported.
            writtenPhotos.forEach { fileName -> deleteSamplePhotoFile(fileName) }
            runCatching {
                writtenDDays(ddayIdsBefore, ddayTargets).forEach { dDay -> context.dDayRepository.deleteDDayById(dDay.id) }
            }
            runCatching {
                writtenAlarmIds.forEach { alarmId -> context.alarmRepository.deleteAlarmById(alarmId) }
            }
            throw e
        }

        val createdTagIds =
            context.tagRepository
                .getAllTags()
                .filter { tag -> tag.tagId !in tagIdsBefore }
                .map { tag -> tag.tagId }
        val writtenDDayIds = writtenDDays(ddayIdsBefore, ddayTargets).map { dDay -> dDay.id }

        recordSamples(
            diaryIds = recordedDiaryIds() + writtenIds,
            tagIds = recordedTagIds() + createdTagIds,
            photoFiles = recordedPhotoFiles() + writtenPhotos,
            dDayIds = recordedDDayIds() + writtenDDayIds,
            alarmIds = recordedAlarmIds() + writtenAlarmIds,
        )

        return SeedResult(
            inserted = writtenIds.size,
            tagsCreated = createdTagIds.size,
            removedBeforeGenerate = removed,
            photosAttached = writtenPhotos.size,
            ddaysInserted = writtenDDayIds.size,
            schedulesInserted = writtenAlarmIds.size,
        )
    }

    /** The D-Days this run inserted: stored D-Days whose id was not there before and whose title and day it wrote. */
    private suspend fun writtenDDays(
        idsBefore: Set<Int>,
        targets: List<Pair<String, Long>>,
    ): List<DDay> =
        context.dDayRepository
            .getAllDDays()
            .filter { dDay ->
                dDay.id !in idsBefore &&
                    targets.any { target -> dDay.title == target.first && dDay.targetTimeStamp == target.second }
            }

    /**
     * Removes the entries an earlier run recorded, the tag rows the seeding created that no entry carries any
     * more, and the photo copies it wrote into the photo folder. Diaries and photos the user made are never touched:
     * a sequence or a file name is removed only when it is on the record.
     */
    suspend fun deleteSamples(): DeleteResult {
        val recordedDiaryIds = recordedDiaryIds()
        // Every recorded entry that is still stored goes in one transaction; the count says how many were removed.
        val deleted = context.diaryRepository.deleteDiariesByIds(recordedDiaryIds)
        // The record holds distinct ids, so when the delete reported all of them every recorded entry is gone and
        // there is nothing to ask the database about. Only a short count (or an entry written again since) needs
        // the per-id check, which keeps on the record what could not be removed.
        val remainingDiaryIds =
            if (deleted == recordedDiaryIds.size) {
                emptyList()
            } else {
                recordedDiaryIds.filter { id -> context.diaryRepository.getDiaryById(id) != null }
            }

        val recordedTagIds = recordedTagIds()
        // The one-shot count query instead of collecting the tag-count flow, which is all this call needs.
        val tagUseCount = context.tagRepository.getTagsWithCount().associate { it.tag.tagId to it.diaryCount }
        var removedTags = 0
        var keptTags = 0
        recordedTagIds.forEach { tagId ->
            when {
                tagUseCount[tagId] == null -> Unit // already gone
                tagUseCount[tagId] == 0 -> {
                    context.tagRepository.deleteTag(tagId)
                    removedTags++
                }

                else -> keptTags++
            }
        }

        val (removedPhotos, keptPhotoFiles) = removeRecordedPhotos(recordedPhotoFiles())

        val recordedDDayIds = recordedDDayIds()
        val storedDDayIds = context.dDayRepository.getAllDDays().map { it.id }.toSet()
        var deletedDDays = 0
        recordedDDayIds.forEach { id ->
            if (id in storedDDayIds) {
                context.dDayRepository.deleteDDayById(id)
                deletedDDays++
            }
        }
        val keptDDayIds =
            context.dDayRepository
                .getAllDDays()
                .map { it.id }
                .filter { id -> id in recordedDDayIds }

        // A sample schedule the user switched on has a registered alarm clock behind it; cancel it before the row
        // goes, so the system is not left with an alarm that points at a schedule that no longer exists.
        val recordedAlarmIds = recordedAlarmIds()
        var deletedAlarms = 0
        context.alarmRepository.getAllAlarms().forEach { alarm ->
            if (alarm.alarmId in recordedAlarmIds) {
                runCatching { context.cancelAlarmClock(alarm) }
                context.alarmRepository.deleteAlarmById(alarm.alarmId)
                deletedAlarms++
            }
        }
        val keptAlarmIds =
            context.alarmRepository
                .getAllAlarms()
                .map { it.alarmId }
                .filter { id -> id in recordedAlarmIds }

        // Only what could not be removed stays on the record, so a later press still removes it.
        recordSamples(
            diaryIds = remainingDiaryIds,
            tagIds = recordedTagIds.filter { id -> tagUseCount[id]?.let { it > 0 } ?: false },
            photoFiles = keptPhotoFiles,
            dDayIds = keptDDayIds,
            alarmIds = keptAlarmIds,
        )
        return DeleteResult(
            deletedDiaries = deleted,
            removedTags = removedTags,
            keptTags = keptTags,
            removedPhotos = removedPhotos,
            deletedDDays = deletedDDays,
            deletedAlarms = deletedAlarms,
        )
    }

    private fun recordedDiaryIds(): List<Long> = readIds(KEY_SAMPLE_DIARY_IDS)

    private fun recordedTagIds(): List<Long> = readIds(KEY_SAMPLE_TAG_IDS)

    private fun recordedDDayIds(): List<Int> = readIds(KEY_SAMPLE_DDAY_IDS).map { id -> id.toInt() }

    private fun recordedAlarmIds(): List<Int> = readIds(KEY_SAMPLE_ALARM_IDS).map { id -> id.toInt() }

    /**
     * The ids [count] sample schedules are stored with: the smallest positive ids no stored alarm uses, the same slot
     * the schedule page gives a new schedule. A sample schedule therefore never takes the id of a schedule the user
     * saved, and the schedule page lists the samples after the schedules already there.
     */
    private fun nextFreeAlarmIds(
        usedIds: Set<Int>,
        count: Int,
    ): List<Int> {
        val used = usedIds.toMutableSet()
        val ids = mutableListOf<Int>()
        var candidate = 1
        while (ids.size < count) {
            if (used.add(candidate)) ids += candidate
            candidate++
        }
        return ids
    }

    private fun recordedPhotoFiles(): List<String> =
        context
            .getSharedPrefs()
            .getString(KEY_SAMPLE_PHOTO_FILES, null)
            ?.split(SEPARATOR)
            ?.map { value -> value.trim() }
            ?.filter { value -> value.isNotEmpty() }
            ?.distinct()
            ?: emptyList()

    /**
     * The image file names of `assets/sample_photos/`, which only the `lab` flavor ships. A missing folder (or a
     * flavor that merged no such folder) lists nothing and leaves every entry text-only.
     */
    private fun samplePhotoAssetNames(): List<String> {
        val names =
            try {
                context.assets.list(SAMPLE_PHOTO_ASSET_DIRECTORY)?.toList().orEmpty()
            } catch (e: IOException) {
                emptyList()
            }
        return SamplePhotoPicker.filterImageNames(names)
    }

    /**
     * Copies one image of `assets/sample_photos/` into the app's `Photos/` folder under a fresh UUID name, the way
     * the editor stores an attached photo, and returns the photo to store and the file name to record.
     *
     * The name carries no extension on purpose: the app resolves a stored photo through [PhotoUri.getFilePath],
     * which takes the base name without its extension, so an extension would make the file unfindable. The MIME type
     * travels in the [PhotoUri] instead. Returns `null` when the asset cannot be read; nothing is recorded then.
     */
    private fun copySamplePhoto(assetName: String): Pair<PhotoUri, String>? {
        val mimeType = SamplePhotoPicker.mimeTypeFor(assetName) ?: return null
        val photoPath = EasyDiaryUtils.getApplicationDataDirectory(context) + DIARY_PHOTO_DIRECTORY + UUID.randomUUID().toString()
        val destFile = File(photoPath)
        return try {
            destFile.parentFile?.mkdirs()
            context.assets.open("$SAMPLE_PHOTO_ASSET_DIRECTORY/$assetName").use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            }
            PhotoUri(photoUri = FILE_URI_PREFIX + photoPath, mimeType = mimeType) to destFile.name
        } catch (e: IOException) {
            destFile.delete()
            null
        }
    }

    /**
     * Deletes the recorded photo copies that are still in the photo folder and reports how many went away and which
     * names are still there. A name that is not a plain file name (it could not have been written by this class) or
     * a file that is already gone simply leaves the record.
     */
    private fun removeRecordedPhotos(fileNames: List<String>): Pair<Int, List<String>> {
        var removed = 0
        val kept = mutableListOf<String>()
        fileNames.forEach { fileName ->
            when (deleteSamplePhotoFile(fileName)) {
                true -> removed++
                false -> if (samplePhotoFile(fileName)?.exists() == true) kept += fileName
                null -> Unit
            }
        }
        return removed to kept
    }

    /** Deletes one recorded copy; `null` when [fileName] is not a plain file name inside the photo folder. */
    private fun deleteSamplePhotoFile(fileName: String): Boolean? {
        val file = samplePhotoFile(fileName) ?: return null
        return if (file.isFile && file.delete()) true else false
    }

    private fun samplePhotoFile(fileName: String): File? {
        if (fileName.isEmpty() || fileName.contains('/') || fileName.contains('\\')) return null
        if (fileName == "." || fileName == "..") return null
        return File(EasyDiaryUtils.getApplicationDataDirectory(context) + DIARY_PHOTO_DIRECTORY, fileName)
    }

    private fun readIds(key: String): List<Long> =
        context
            .getSharedPrefs()
            .getString(key, null)
            ?.split(SEPARATOR)
            ?.mapNotNull { value -> value.trim().toLongOrNull() }
            ?.distinct()
            ?: emptyList()

    /** Replaces the record with what the callers pass; they include what an earlier run left there as well. */
    private fun recordSamples(
        diaryIds: List<Long>,
        tagIds: List<Long>,
        photoFiles: List<String>,
        dDayIds: List<Int>,
        alarmIds: List<Int>,
    ) {
        context.getSharedPrefs().edit {
            putString(KEY_SAMPLE_DIARY_IDS, diaryIds.distinct().joinToString(SEPARATOR))
            putString(KEY_SAMPLE_TAG_IDS, tagIds.distinct().joinToString(SEPARATOR))
            putString(KEY_SAMPLE_PHOTO_FILES, photoFiles.distinct().joinToString(SEPARATOR))
            putString(KEY_SAMPLE_DDAY_IDS, dDayIds.distinct().joinToString(SEPARATOR))
            putString(KEY_SAMPLE_ALARM_IDS, alarmIds.distinct().joinToString(SEPARATOR))
        }
    }

    companion object {
        /** The preference that holds the sequences of the entries the sample seeding wrote. */
        const val KEY_SAMPLE_DIARY_IDS = "setting_dev_sample_diary_ids"

        /** The preference that holds the ids of the tag rows the sample seeding created. */
        const val KEY_SAMPLE_TAG_IDS = "setting_dev_sample_tag_ids"

        /** The preference that holds the file names of the photo copies the sample seeding wrote. */
        const val KEY_SAMPLE_PHOTO_FILES = "setting_dev_sample_photo_files"

        /** The preference that holds the ids of the D-Day rows the sample seeding inserted. */
        const val KEY_SAMPLE_DDAY_IDS = "setting_dev_sample_dday_ids"

        /** The preference that holds the ids of the schedule rows the sample seeding inserted. */
        const val KEY_SAMPLE_ALARM_IDS = "setting_dev_sample_alarm_ids"

        /** The asset folder the `lab` flavor ships the sample photos in. */
        const val SAMPLE_PHOTO_ASSET_DIRECTORY = "sample_photos"

        private const val SEPARATOR = ","
    }
}
