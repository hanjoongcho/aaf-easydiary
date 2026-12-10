package me.blog.korn123.easydiary.presentation.dev.sample

import android.content.Context
import androidx.core.content.edit
import com.simplemobiletools.commons.extensions.getSharedPrefs
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.extensions.diaryRepository
import me.blog.korn123.easydiary.extensions.tagRepository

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
    )

    /** What [deleteSamples] removed. */
    data class DeleteResult(
        val deletedDiaries: Int,
        val removedTags: Int,
        val keptTags: Int,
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

        val writtenIds = mutableListOf<Long>()
        specs.forEachIndexed { index, spec ->
            val diary =
                Diary(
                    currentTimeMillis = SampleDiaryCatalog.timeMillis(spec, now, index),
                    title = spec.title,
                    contents = spec.contents,
                    symbolSequence = spec.symbol,
                    tags = spec.tags.map { name -> Tag(name = name) },
                    isAllDay = spec.isAllDay,
                )
            writtenIds += context.diaryRepository.addDiary(diary)
        }

        val createdTagIds =
            context.tagRepository
                .getAllTags()
                .filter { tag -> tag.tagId !in tagIdsBefore }
                .map { tag -> tag.tagId }

        recordSamples(
            diaryIds = recordedDiaryIds() + writtenIds,
            tagIds = recordedTagIds() + createdTagIds,
        )

        return SeedResult(
            inserted = writtenIds.size,
            tagsCreated = createdTagIds.size,
            removedBeforeGenerate = removed,
        )
    }

    /**
     * Removes the entries an earlier run recorded, and the tag rows the seeding created that no entry carries any
     * more. Diaries the user wrote are never touched: a sequence is removed only when it is in the record.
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

        // Only the ids that could not be removed stay on the record, so a later press still removes them.
        recordSamples(
            diaryIds = recordedDiaryIds.filter { id -> context.diaryRepository.getDiaryById(id) != null },
            tagIds = recordedTagIds.filter { id -> tagUseCount[id]?.let { it > 0 } ?: false },
        )
        return DeleteResult(deletedDiaries = deleted, removedTags = removedTags, keptTags = keptTags)
    }

    private fun recordedDiaryIds(): List<Long> = readIds(KEY_SAMPLE_DIARY_IDS)

    private fun recordedTagIds(): List<Long> = readIds(KEY_SAMPLE_TAG_IDS)

    private fun readIds(key: String): List<Long> =
        context
            .getSharedPrefs()
            .getString(key, null)
            ?.split(SEPARATOR)
            ?.mapNotNull { value -> value.trim().toLongOrNull() }
            ?.distinct()
            ?: emptyList()

    /** Replaces the record with [diaryIds] and [tagIds]; the callers pass what an earlier run left there as well. */
    private fun recordSamples(
        diaryIds: List<Long>,
        tagIds: List<Long>,
    ) {
        context.getSharedPrefs().edit {
            putString(KEY_SAMPLE_DIARY_IDS, diaryIds.distinct().joinToString(SEPARATOR))
            putString(KEY_SAMPLE_TAG_IDS, tagIds.distinct().joinToString(SEPARATOR))
        }
    }

    companion object {
        /** The preference that holds the sequences of the entries the sample seeding wrote. */
        const val KEY_SAMPLE_DIARY_IDS = "setting_dev_sample_diary_ids"

        /** The preference that holds the ids of the tag rows the sample seeding created. */
        const val KEY_SAMPLE_TAG_IDS = "setting_dev_sample_tag_ids"

        private const val SEPARATOR = ","
    }
}
