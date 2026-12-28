package me.blog.korn123.easydiary.data.local.relations

/**
 * The columns the calendar grid draws for one entry, read without its photo and tag relations.
 *
 * The grid shows only the entry's symbol and summary label, so loading [me.blog.korn123.easydiary.data.local.entity.DiaryEntity]
 * through `DiaryWithPhotos` for every entry in the visible range ran the photo and tag relation queries on
 * every swipe. The full-screen calendar keeps loading the photo relations for the selected date's cards; the
 * dashboard calendar, which shows no cards, reads these lighter rows instead.
 */
data class DiaryCalendarRow(
    val diaryId: Long,
    val currentTimeMillis: Long,
    val title: String?,
    val contents: String?,
    val dateString: String?,
    val symbolSequence: Int,
    val isEncrypt: Boolean,
    val isHoliday: Boolean,
)
