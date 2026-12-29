package me.blog.korn123.easydiary.utils

import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.Location
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.extensions.EditorDiaryText
import me.blog.korn123.easydiary.extensions.decryptionPassForEditor
import me.blog.korn123.easydiary.extensions.editorText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the autosaved draft of an encrypted diary (issue #261, on top of the PR #591 fix).
 *
 * The editor fields always hold plain text. While the editor edits an encrypted entry it carries the entry's
 * PIN (`DIARY_ENCRYPT_PASSWORD`), so its draft is stored with the same protection as the entry itself: title
 * and body are encrypted once (`storedDiaryText` / `DiaryDraftSnapshot.toDiary`) and `isEncrypt = true`. A
 * plain entry has no PIN and its draft stays plain (`isEncrypt = false`). Restoring goes through
 * [editorText], which never draws ciphertext and never lets a decrypt failure escape.
 */
class DiaryDraftEncryptionTest {
    private val pin = "123456"
    private val wrongPin = "654321"
    private val title = "오늘의 일기"
    private val contents = "비가 와서 우산을 챙겼다. 장도 보고 왔다."
    private val originDiaryId = 7L
    private val photo =
        PhotoUri(
            "/storage/emulated/0/Android/data/me.blog.korn123.easydiary/files/Photos/aaaa",
            "image/jpeg",
        )
    private val location = Location("Seoul", 37.5665, 126.9780)

    private fun encryptedDraft(
        title: String = this.title,
        contents: String = this.contents,
        encryptionPass: String? = pin,
    ): Diary =
        DiaryDraftSnapshot(title = title, contents = contents)
            .toDiary(originDiaryId = originDiaryId, encryptionPass = encryptionPass)

    @Test
    fun `an encrypted entry keeps its draft encrypted with the same pin`() {
        val draft = encryptedDraft()

        assertTrue(draft.isEncrypt)
        assertEquals(originDiaryId, draft.originDiaryId)
        assertNotEquals(title, draft.title)
        assertNotEquals(contents, draft.contents)
        assertEquals(title, JasyptUtils.decrypt(draft.title, pin))
        assertEquals(contents, JasyptUtils.decrypt(draft.contents, pin))
    }

    @Test
    fun `an encrypted draft with an empty title or body round trips`() {
        val emptyTitle = encryptedDraft(title = "")
        assertTrue(emptyTitle.isEncrypt)
        assertEquals("", emptyTitle.title)
        assertEquals(contents, JasyptUtils.decrypt(emptyTitle.contents, pin))
        assertEquals(EditorDiaryText.Readable(title = "", contents = contents), emptyTitle.editorText(pin))

        val emptyContents = encryptedDraft(contents = "")
        assertTrue(emptyContents.isEncrypt)
        assertEquals(title, JasyptUtils.decrypt(emptyContents.title, pin))
        assertEquals("", emptyContents.contents)
        assertEquals(EditorDiaryText.Readable(title = title, contents = ""), emptyContents.editorText(pin))

        val bothEmpty = encryptedDraft(title = "", contents = "")
        assertTrue(bothEmpty.isEncrypt)
        assertEquals("", bothEmpty.title)
        assertEquals("", bothEmpty.contents)
        assertEquals(EditorDiaryText.Readable(title = "", contents = ""), bothEmpty.editorText(pin))
    }

    @Test
    fun `a plain entry draft stays plain`() {
        val draft = DiaryDraftSnapshot(title = title, contents = contents).toDiary(originDiaryId = originDiaryId)

        assertFalse(draft.isEncrypt)
        assertEquals(title, draft.title)
        assertEquals(contents, draft.contents)
        assertNull(draft.decryptionPassForEditor(null))
        assertEquals(EditorDiaryText.Readable(title = title, contents = contents), draft.editorText(null))
    }

    @Test
    fun `an old plain draft of an encrypted entry restores and the next autosave encrypts it`() {
        // Written before drafts were encrypted: isEncrypt = false even though the entry itself is encrypted.
        val oldDraft = DiaryDraftSnapshot(title = title, contents = contents).toDiary(originDiaryId = originDiaryId)

        assertFalse(oldDraft.isEncrypt)
        assertNull(oldDraft.decryptionPassForEditor(pin))
        val restored = oldDraft.editorText(pin)
        assertEquals(EditorDiaryText.Readable(title = title, contents = contents), restored)

        // The editor still carries the PIN of the encrypted entry, so the next autosave writes an encrypted draft.
        val readable = restored as EditorDiaryText.Readable
        val nextDraft =
            DiaryDraftSnapshot(title = readable.title, contents = readable.contents)
                .toDiary(originDiaryId = originDiaryId, encryptionPass = pin)
        assertTrue(nextDraft.isEncrypt)
        assertNotEquals(title, nextDraft.title)
        assertEquals(EditorDiaryText.Readable(title = title, contents = contents), nextDraft.editorText(pin))
    }

    @Test
    fun `an encrypted draft restores with the right pin`() {
        val draft = encryptedDraft()

        assertEquals(pin, draft.decryptionPassForEditor(pin))
        assertEquals(EditorDiaryText.Readable(title = title, contents = contents), draft.editorText(pin))
    }

    @Test
    fun `an encrypted draft without a pin is locked instead of showing ciphertext`() {
        val draft = encryptedDraft()

        assertNull(draft.decryptionPassForEditor(null))
        assertEquals(EditorDiaryText.Locked, draft.editorText(null))
    }

    @Test
    fun `an encrypted draft with a wrong pin is locked without throwing`() {
        val draft = encryptedDraft()

        assertEquals(EditorDiaryText.Locked, draft.editorText(wrongPin))
    }

    @Test
    fun `an encrypted diary whose ciphertext cannot be decoded is locked without throwing`() {
        val broken = Diary(title = "ENC2:***", contents = "not base64 at all", isEncrypt = true)

        assertEquals(EditorDiaryText.Locked, broken.editorText(pin))
    }

    @Test
    fun `saving after restoring an encrypted draft encrypts exactly once`() {
        val draft = encryptedDraft()
        val restored = draft.editorText(pin) as EditorDiaryText.Readable

        // The editor holds the original plain text, never the draft's ciphertext, so the final save encrypts it
        // once: decrypting the saved values gives the original text back, while the restored text itself is
        // rejected by decrypt() because it is plain.
        assertEquals(title, restored.title)
        assertEquals(contents, restored.contents)
        assertFalse(JasyptUtils.isEncryptedValue(restored.title))
        assertFalse(JasyptUtils.isEncryptedValue(restored.contents))
        assertThrows(IllegalArgumentException::class.java) { JasyptUtils.decrypt(restored.title, pin) }

        val saved = storedDiaryText(title = restored.title, contents = restored.contents, encryptionPass = pin)

        assertTrue(saved.isEncrypt)
        assertNotEquals(title, saved.title)
        assertNotEquals(contents, saved.contents)
        assertEquals(title, JasyptUtils.decrypt(saved.title, pin))
        assertEquals(contents, JasyptUtils.decrypt(saved.contents, pin))
    }

    @Test
    fun `stored editor text without a pass stays plain`() {
        val stored = storedDiaryText(title = title, contents = contents, encryptionPass = null)

        assertFalse(stored.isEncrypt)
        assertEquals(title, stored.title)
        assertEquals(contents, stored.contents)
    }

    @Test
    fun `an encrypted draft keeps the other editor fields unchanged`() {
        val snapshot =
            DiaryDraftSnapshot(
                title = title,
                contents = contents,
                symbolSequence = 12,
                isAllDay = true,
                currentTimeMillis = 1_796_000_000_000L,
                photoUris = listOf(photo),
                location = location,
            )

        val draft = snapshot.toDiary(originDiaryId = 42L, encryptionPass = pin)

        assertTrue(draft.isEncrypt)
        assertEquals(42L, draft.originDiaryId)
        assertEquals(12, draft.symbolSequence)
        assertTrue(draft.isAllDay)
        assertEquals(1_796_000_000_000L, draft.currentTimeMillis)
        assertEquals(listOf(photo), draft.photoUris)
        assertEquals(location, draft.location)
        assertEquals(EditorDiaryText.Readable(title = title, contents = contents), draft.editorText(pin))
    }

    @Test
    fun `a photo only draft of an encrypted entry stays encrypted and restores as empty text`() {
        val snapshot = DiaryDraftSnapshot(photoUris = listOf(photo))

        val draft = snapshot.toDiary(originDiaryId = 42L, encryptionPass = pin)

        assertTrue(snapshot.isWritable)
        assertTrue(draft.isEncrypt)
        assertEquals("", draft.title)
        assertEquals("", draft.contents)
        assertEquals(listOf(photo), draft.photoUris)
        assertEquals(EditorDiaryText.Readable(title = "", contents = ""), draft.editorText(pin))
    }
}
