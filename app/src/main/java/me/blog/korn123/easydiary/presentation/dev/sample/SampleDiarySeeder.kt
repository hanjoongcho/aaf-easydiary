package me.blog.korn123.easydiary.presentation.dev.sample

import android.content.Context
import androidx.core.content.edit
import java.io.File
import java.io.IOException
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.domain.model.Tag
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
 * The photos come from `assets/sample_photos/`, a folder only the `lab` flavor ships. Every other flavor lists an
 * empty folder, so its seeding writes the same text-only entries it always has. On `lab` the folder is listed when
 * the samples are generated; when it holds no images the entries are text-only as well.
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
    )

    /** What [deleteSamples] removed. */
    data class DeleteResult(
        val deletedDiaries: Int,
        val removedTags: Int,
        val keptTags: Int,
        val removedPhotos: Int = 0,
    )

    /** The number of entries an earlier run wrote that are still in the database. */
    suspend fun recordedSampleCount(): Int = recordedDiaryIds().count { id -> context.diaryRepository.getDiaryById(id) != null }

    /**
     * Writes every entry of [locale].
     *
     * @param replaceExisting when true, the entries recorded by an earlier run are removed first, which is what the
     * `Replace` answer of the confirmation dialog asks for. When false the new entries are added beside them.
     */
    suspend fun generate(
        locale: SampleDiaryLocale,
        replaceExisting: Boolean = false,
    ): SeedResult {
        val removed = if (replaceExisting) deleteSamples().deletedDiaries else 0
        val specs = SampleDiaryCatalog.load(context, locale)
        val tagIdsBefore = context.tagRepository.getAllTags().map { it.tagId }.toSet()
        val now = ZonedDateTime.now()
        val photoSelections =
            SamplePhotoPicker.selectForEntries(
                pool = samplePhotoAssetNames(),
                entryCount = specs.size,
                random = Random.Default,
            )

        val writtenIds = mutableListOf<Long>()
        val writtenPhotos = mutableListOf<String>()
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
        } catch (e: Exception) {
            // The copies of this run are not on the record yet, so remove them before the failure is reported.
            writtenPhotos.forEach { fileName -> deleteSamplePhotoFile(fileName) }
            throw e
        }

        val createdTagIds =
            context.tagRepository
                .getAllTags()
                .filter { tag -> tag.tagId !in tagIdsBefore }
                .map { tag -> tag.tagId }

        recordSamples(
            diaryIds = recordedDiaryIds() + writtenIds,
            tagIds = recordedTagIds() + createdTagIds,
            photoFiles = recordedPhotoFiles() + writtenPhotos,
        )

        return SeedResult(
            inserted = writtenIds.size,
            tagsCreated = createdTagIds.size,
            removedBeforeGenerate = removed,
            photosAttached = writtenPhotos.size,
        )
    }

    /**
     * Removes the entries an earlier run recorded, the tag rows the seeding created that no entry carries any
     * more, and the photo copies it wrote into the photo folder. Diaries and photos the user made are never touched:
     * a sequence or a file name is removed only when it is on the record.
     */
    suspend fun deleteSamples(): DeleteResult {
        val recordedDiaryIds = recordedDiaryIds()
        var deleted = 0
        recordedDiaryIds.forEach { id ->
            if (context.diaryRepository.getDiaryById(id) != null) {
                context.diaryRepository.deleteDiaryById(id)
                deleted++
            }
        }

        val recordedTagIds = recordedTagIds()
        val tagUseCount = context.tagRepository.observeTagsWithCount().first().associate { it.tag.tagId to it.diaryCount }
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

        // Only what could not be removed stays on the record, so a later press still removes it.
        recordSamples(
            diaryIds = recordedDiaryIds.filter { id -> context.diaryRepository.getDiaryById(id) != null },
            tagIds = recordedTagIds.filter { id -> tagUseCount[id]?.let { it > 0 } ?: false },
            photoFiles = keptPhotoFiles,
        )
        return DeleteResult(
            deletedDiaries = deleted,
            removedTags = removedTags,
            keptTags = keptTags,
            removedPhotos = removedPhotos,
        )
    }

    private fun recordedDiaryIds(): List<Long> = readIds(KEY_SAMPLE_DIARY_IDS)

    private fun recordedTagIds(): List<Long> = readIds(KEY_SAMPLE_TAG_IDS)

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
    ) {
        context.getSharedPrefs().edit {
            putString(KEY_SAMPLE_DIARY_IDS, diaryIds.distinct().joinToString(SEPARATOR))
            putString(KEY_SAMPLE_TAG_IDS, tagIds.distinct().joinToString(SEPARATOR))
            putString(KEY_SAMPLE_PHOTO_FILES, photoFiles.distinct().joinToString(SEPARATOR))
        }
    }

    companion object {
        /** The preference that holds the sequences of the entries the sample seeding wrote. */
        const val KEY_SAMPLE_DIARY_IDS = "setting_dev_sample_diary_ids"

        /** The preference that holds the ids of the tag rows the sample seeding created. */
        const val KEY_SAMPLE_TAG_IDS = "setting_dev_sample_tag_ids"

        /** The preference that holds the file names of the photo copies the sample seeding wrote. */
        const val KEY_SAMPLE_PHOTO_FILES = "setting_dev_sample_photo_files"

        /** The asset folder the `lab` flavor ships the sample photos in. */
        const val SAMPLE_PHOTO_ASSET_DIRECTORY = "sample_photos"

        private const val SEPARATOR = ","
    }
}
