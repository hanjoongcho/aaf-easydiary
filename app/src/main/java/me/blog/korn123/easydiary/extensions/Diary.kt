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
 * [JasyptUtils.decrypt] with [encryptionPass], the PIN the reading screen passed in. An autosaved draft
 * (issue #261) is the editor's own plain text and is stored with `isEncrypt = false`, even when it was written
 * while editing an encrypted entry, so the flag alone decides and a restored draft is never handed to decrypt().
 * Decrypting a draft's spaces threw `IllegalArgumentException: Illegal base64 character 20` and crashed the
 * restore (Play Console, v1.4.364).
 */
fun Diary.decryptionPassForEditor(encryptionPass: String?): String? =
    when {
        isEncrypt && encryptionPass != null -> encryptionPass
        else -> null
    }
