package me.blog.korn123.easydiary.utils

import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.extensions.decryptionPassForEditor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for the pass the diary editor decrypts a loaded entry with (Play Console crash of v1.4.364).
 *
 * `BaseDiaryEditingActivity.initData` used to call `JasyptUtils.decrypt` whenever the editor intent carried a
 * PIN. A draft written before drafts were encrypted is stored in plain text with `isEncrypt = false` even for
 * an encrypted entry, and restoring such a draft threw `IllegalArgumentException: Illegal base64 character 20`
 * on its first space and crashed the editor. Drafts written now are encrypted (`DiaryDraftEncryptionTest`).
 */
class DiaryEditorDecryptionTest {
    private val pin = "123456"

    @Test
    fun `an encrypted diary is opened with the pin the reading screen passed`() {
        val diary = Diary(title = "ciphertext", contents = "ciphertext", isEncrypt = true)

        assertEquals(pin, diary.decryptionPassForEditor(pin))
    }

    @Test
    fun `a plain diary is shown as stored even when the editor carries a pin`() {
        val diary = Diary(title = "shopping list for today", contents = "milk and eggs", isEncrypt = false)

        assertNull(diary.decryptionPassForEditor(pin))
    }

    @Test
    fun `an old plain draft of an encrypted entry is shown as the plain text the editor stored`() {
        val draft =
            DiaryDraftSnapshot(title = "shopping list for today", contents = "milk and eggs")
                .toDiary(originDiaryId = 7L)

        assertFalse(draft.isEncrypt)
        assertNull(draft.decryptionPassForEditor(pin))
    }

    @Test
    fun `an encrypted diary without a pin is not handed to decrypt`() {
        val diary = Diary(title = "ciphertext", contents = "ciphertext", isEncrypt = true)

        assertNull(diary.decryptionPassForEditor(null))
    }
}
