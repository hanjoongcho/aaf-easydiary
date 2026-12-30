package me.blog.korn123.easydiary.extensions

import android.content.Context
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.JasyptUtils

/**
 * The instant the day of this diary starts at in the device time zone (issue #214).
 *
 * An 'All day' diary keeps its date in [Diary.dateString], and [Diary.currentTimeMillis] is only the
 * moment the day was saved at (00:00 of that day in the time zone the device was in then). A time zone
 * change moves that instant to another day - 00:00 in UTC+12 is the previous day in UTC+2 - which is how
 * entries appeared to change their date after a flight. The stored date string is therefore the
 * authority for an all-day diary, and this returns the start of that day in the current time zone.
 *
 * A diary that is not all day keeps its date and time from [Diary.currentTimeMillis], and so does an
 * all-day diary whose date string is missing or unreadable.
 */
fun Diary.dateAnchorTimeMillis(): Long {
    if (!isAllDay) return currentTimeMillis
    return DateUtils.startOfDayTimeMillis(dateString) ?: currentTimeMillis
}

/**
 * Whether the card, the timeline row or the reading screen shows the D-Day badge for this diary.
 *
 * An 'All day' diary holds a day, not a time: its anchor ([dateAnchorTimeMillis]) is 00:00 of that day, so
 * comparing it with the current instant hid the badge all through the day it fell on. An all-day diary is
 * therefore compared by day - shown for today and later, hidden from yesterday back. A diary with a time
 * keeps the millisecond comparison it always had.
 *
 * When the elapsed-days setting is on, every diary shows the badge whatever its date, as before.
 *
 * @param enableElapsedDays the user's elapsed-days setting (D-Day badge on past entries too)
 * @param nowMillis the current instant, for a diary that is not all day
 * @param todayStartMillis 00:00 of today in the device time zone, for an all-day diary
 */
fun Diary.shouldShowDDayBadge(
    enableElapsedDays: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
    todayStartMillis: Long = DateUtils.startOfTodayTimeMillis(),
): Boolean {
    if (enableElapsedDays) return true
    val anchorTimeMillis = dateAnchorTimeMillis()
    return when (isAllDay) {
        true -> anchorTimeMillis >= todayStartMillis
        false -> anchorTimeMillis > nowMillis
    }
}

/**
 * Whether this diary keeps its title and body as ciphertext, so no screen may draw them (issue #430).
 *
 * `isEncrypt` is the flag the reading screen clears when the entry is decrypted, so an entry that carries it
 * holds its values as written by [JasyptUtils.encrypt]. A value that still starts with the `ENC2:` prefix is
 * ciphertext even when the flag was lost on the way, which is why both are checked here.
 */
val Diary.previewIsEncrypted: Boolean
    get() = isEncrypt || JasyptUtils.isEncryptedValue(title) || JasyptUtils.isEncryptedValue(contents)

/**
 * The title a card, the widget or a notification may show (issue #430).
 *
 * An encrypted entry keeps its title to itself: the notice [previewContents] writes already speaks for it, and
 * showing both would print the same line twice.
 */
fun Diary.previewTitle(): String =
    when (previewIsEncrypted) {
        true -> String.EMPTY
        false -> title
    }

/**
 * The body a card, the widget, the reading screen or a notification may show (issue #430).
 *
 * An encrypted entry is replaced by a localized notice of its encryption state, so the `ENC2:` ciphertext never
 * reaches a screen. Only the drawing is replaced: the stored value is still what the reading screen decrypts,
 * what the editor writes back and what the backup carries.
 */
fun Diary.previewContents(context: Context): String =
    when (previewIsEncrypted) {
        true -> context.getString(R.string.diary_encrypted_notice)
        false -> contents
    }

/**
 * The pass the editor has to decrypt this entry with before it shows [title] and [contents], or null when the
 * editor shows the stored values as they are.
 *
 * The editor holds plain text, so an entry whose stored values are ciphertext (`isEncrypt`) is opened through
 * [JasyptUtils.decrypt] with [encryptionPass], the PIN the reading screen passed in. The flag alone decides:
 * - A plain entry, and an autosaved draft written before drafts were encrypted (issue #261; `isEncrypt = false`
 *   even when it was taken while editing an encrypted entry), is shown as stored and is never handed to
 *   decrypt(). Decrypting such a draft's spaces threw `IllegalArgumentException: Illegal base64 character 20`
 *   and crashed the restore (Play Console, v1.4.364).
 * - A draft of an encrypted entry is now stored encrypted too (`isEncrypt = true`, `DiaryDraftSnapshot.toDiary`),
 *   so it comes back through decrypt() with the same PIN the entry is saved with.
 *
 * Callers that draw the values should go through [editorText], which also turns a ciphertext this function
 * cannot open (no PIN, wrong PIN) into [EditorDiaryText.Locked] instead of letting decrypt() throw.
 */
fun Diary.decryptionPassForEditor(encryptionPass: String?): String? =
    when {
        isEncrypt && encryptionPass != null -> encryptionPass
        else -> null
    }

/**
 * What the editor puts into its title and body fields for a loaded diary (see [editorText]).
 *
 * [Readable] is the plain text the fields show: the stored values of a plain diary (or a draft written before
 * drafts were encrypted), or the decrypted values of an encrypted diary or encrypted draft. [Locked] is
 * ciphertext the editor cannot open with the PIN it holds (no PIN, or a PIN that does not decrypt it): the
 * fields must not draw it, and the editor must not save over it.
 */
sealed interface EditorDiaryText {
    data class Readable(
        val title: String,
        val contents: String,
    ) : EditorDiaryText

    data object Locked : EditorDiaryText
}

/**
 * Resolves what the editor shows for this diary, given [encryptionPass] (the PIN the reading screen passed in,
 * or null when the entry was opened without one).
 *
 * - A plain diary, and an autosaved draft written before drafts were encrypted (issue #261; `isEncrypt = false`),
 *   is [EditorDiaryText.Readable] with its stored values: [decryptionPassForEditor] returns null for both, so
 *   neither is handed to [JasyptUtils.decrypt].
 * - An encrypted diary or encrypted draft (`isEncrypt = true`) is decrypted with the PIN. A missing PIN gives
 *   [EditorDiaryText.Locked], and so does any failure of [JasyptUtils.decrypt] (wrong PIN, malformed ciphertext),
 *   so `IllegalArgumentException` or a Jasypt/`AEADBadTagException` never escapes to the screen and ciphertext is
 *   never drawn in the editor fields.
 */
fun Diary.editorText(encryptionPass: String?): EditorDiaryText {
    val decryptionPass = decryptionPassForEditor(encryptionPass)
    if (decryptionPass == null) {
        return when (isEncrypt) {
            true -> EditorDiaryText.Locked
            false -> EditorDiaryText.Readable(title = title, contents = contents)
        }
    }
    return try {
        EditorDiaryText.Readable(
            title = JasyptUtils.decrypt(title, decryptionPass),
            contents = JasyptUtils.decrypt(contents, decryptionPass),
        )
    } catch (_: Exception) {
        EditorDiaryText.Locked
    }
}
