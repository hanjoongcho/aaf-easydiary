package me.blog.korn123.commons.utils

import me.blog.korn123.easydiary.utils.JasyptUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for JasyptUtils.
 *
 * [legacyVectors] are real ciphertexts produced by jasypt 1.9.3 `BasicTextEncryptor` (the library the app used
 * before #359 4.1) and must keep decrypting: they stand for the encrypted diaries users already have in their
 * database and backups. They were generated with the jasypt 1.9.3 jar on JDK 17 — do not regenerate them with
 * JasyptUtils itself, or the test would no longer prove compatibility.
 */
class JasyptUtilsTest {

    private val plainText = "apple and banana"
    private val keyString = "test-password-string"

    private data class LegacyVector(
        val name: String,
        val plainText: String,
        val key: String,
        val cipherText: String,
    )

    private val legacyVectors = listOf(
        LegacyVector("english phrase", "apple and banana", "test-password-string", "0baMRddwVf6zoxEthaU5hU7wY5vjeQ8eAqdzm4voUHM="),
        LegacyVector("korean sentence", "오늘은 비가 내렸다. 우산을 챙기지 못해 옷이 젖었다.", "123456", "cCKZP1Ev5H69UhmxpavWoIFe34EYFQurBoAzf08EKYlxjBeWfuGnIVo6H3q0N1sNPI3235AyVbIdeci0/B3KW6ezCUV0YHT7ouTFbgEd78jGshYFhOPbFA=="),
        LegacyVector("emoji line", "🌧️ 비 오는 날 ☔️ 기록 📝 — diary ✨", "987654", "f8QLmHg33H2a+J8pQ/CyC1PAUGKVVx31xpLLA/2HXAlFx4RDGSZa/O3M5ISWv/bsNFHLw1Gib1YhVNRPde6FAQ=="),
        LegacyVector("long body", "아주 긴 일기 본문입니다. (0) 아주 긴 일기 본문입니다. (1) 아주 긴 일기 본문입니다. (2) 아주 긴 일기 본문입니다. (3) 아주 긴 일기 본문입니다. (4) 아주 긴 일기 본문입니다. (5) 아주 긴 일기 본문입니다. (6) 아주 긴 일기 본문입니다. (7) 아주 긴 일기 본문입니다. (8) 아주 긴 일기 본문입니다. (9) 아주 긴 일기 본문입니다. (10) 아주 긴 일기 본문입니다. (11) 아주 긴 일기 본문입니다. (12) 아주 긴 일기 본문입니다. (13) 아주 긴 일기 본문입니다. (14) 아주 긴 일기 본문입니다. (15) 아주 긴 일기 본문입니다. (16) 아주 긴 일기 본문입니다. (17) 아주 긴 일기 본문입니다. (18) 아주 긴 일기 본문입니다. (19) 아주 긴 일기 본문입니다. (20) 아주 긴 일기 본문입니다. (21) 아주 긴 일기 본문입니다. (22) 아주 긴 일기 본문입니다. (23) 아주 긴 일기 본문입니다. (24) 아주 긴 일기 본문입니다. (25) 아주 긴 일기 본문입니다. (26) 아주 긴 일기 본문입니다. (27) 아주 긴 일기 본문입니다. (28) 아주 긴 일기 본문입니다. (29) 아주 긴 일기 본문입니다. (30) 아주 긴 일기 본문입니다. (31) 아주 긴 일기 본문입니다. (32) 아주 긴 일기 본문입니다. (33) 아주 긴 일기 본문입니다. (34) 아주 긴 일기 본문입니다. (35) 아주 긴 일기 본문입니다. (36) 아주 긴 일기 본문입니다. (37) 아주 긴 일기 본문입니다. (38) 아주 긴 일기 본문입니다. (39) ", "000000", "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"),
        LegacyVector("six-digit pin key", "PIN 123456 entry", "123456", "KewAKIP6w8NHkIEG1jwbHvt5CDQDbW8tdmV2ooSDNLg="),
        LegacyVector("newlines and tabs", "line1\nline2\ttabbed\r\n끝", "555555", "jZua6xdDpC8xlBBxAaTI6xLNCiKeuMb+Q/416jd0fdA="),
        LegacyVector("single character", "a", "0", "DZrxfaue0JIqo5q5iQjA3A=="),
        LegacyVector("korean title", "제목만", "000000", "JfB8+LlkEsB+EJFFhxT/ELZdO7bluFSc"),
        LegacyVector("surrounding spaces", "  leading and trailing  ", "1234", "m5DuIOq2BO30yTwQ7Kw3PHcv2dVEf0u5TO2ltGCeIwrDYtD7VQhVPw=="),
        LegacyVector("emoji only", "emoji only 😀😀😀😀😀😀😀😀", "42", "W9MK7ZGfPdI5Z6YnI1og8HwcRWrhKvMZx1V9G9/Qs4IxjQbys/uhgt6Lfl0x4IDDwBR6UMd0HSY="),
    )

    @Test
    fun `encrypt and decrypt roundtrip restores original plain text`() {
        val cipherText = JasyptUtils.encrypt(plainText, keyString)
        assertNotNull(cipherText)
        assertNotEquals(plainText, cipherText)

        val decryptedText = JasyptUtils.decrypt(cipherText, keyString)
        assertEquals(plainText, decryptedText)
    }

    @Test
    fun `encrypt writes the ENC2 format with a fresh salt and iv`() {
        val first = JasyptUtils.encrypt(plainText, keyString)
        val second = JasyptUtils.encrypt(plainText, keyString)

        assertTrue(first.startsWith("ENC2:"))
        assertNotEquals(first, second)
        assertEquals(plainText, JasyptUtils.decrypt(second, keyString))
    }

    @Test
    fun `encrypt with empty plain text returns empty string`() {
        val cipherText = JasyptUtils.encrypt("", keyString)
        assertEquals("", cipherText)
    }

    @Test
    fun `decrypt with empty cipher text returns empty string`() {
        val decryptedText = JasyptUtils.decrypt("", keyString)
        assertEquals("", decryptedText)
    }

    @Test
    fun `decrypt rejects a wrong passphrase on the ENC2 format`() {
        val cipherText = JasyptUtils.encrypt(plainText, keyString)
        assertThrows(Exception::class.java) {
            JasyptUtils.decrypt(cipherText, "wrong-passphrase")
        }
    }

    @Test
    fun `decrypt rejects a tampered ENC2 payload`() {
        val cipherText = JasyptUtils.encrypt(plainText, keyString)
        val tampered = cipherText.dropLast(4) + "AAAA"
        assertThrows(Exception::class.java) {
            JasyptUtils.decrypt(tampered, keyString)
        }
    }

    @Test
    fun `decrypt reads every value written by jasypt 1 9 3 BasicTextEncryptor`() {
        legacyVectors.forEach { vector ->
            assertEquals(
                "legacy vector failed: ${vector.name}",
                vector.plainText,
                JasyptUtils.decrypt(vector.cipherText, vector.key),
            )
        }
    }

    @Test
    fun `decrypt rejects a wrong passphrase on a jasypt payload`() {
        val vector = legacyVectors.first { it.name == "korean sentence" }
        assertThrows(Exception::class.java) {
            JasyptUtils.decrypt(vector.cipherText, "654321")
        }
    }

    @Test
    fun `decrypt reads a legacy payload wrapped with line breaks or spaces`() {
        val vector = legacyVectors.first { it.name == "korean sentence" }
        val wrapped = vector.cipherText.chunked(40).joinToString("\r\n")
        val spaced = vector.cipherText.chunked(40).joinToString(" ")

        assertEquals(vector.plainText, JasyptUtils.decrypt(wrapped, vector.key))
        assertEquals(vector.plainText, JasyptUtils.decrypt(spaced, vector.key))
    }

    @Test
    fun `decrypt reads an ENC2 payload wrapped with line breaks`() {
        val cipherText = JasyptUtils.encrypt(plainText, keyString)
        val wrapped = "ENC2:" + cipherText.removePrefix("ENC2:").chunked(40).joinToString("\n")

        assertEquals(plainText, JasyptUtils.decrypt(wrapped, keyString))
    }

    @Test
    fun `decrypt rejects plain text that was never encrypted`() {
        // A draft the editor saved in plain text (isEncrypt = false) is not handed to decrypt() any more
        // (decryptionPassForEditor); decrypt() itself still rejects it instead of returning it as it is.
        // "Illegal base64 character 20" is the first space of such a draft (Play Console, v1.4.364).
        assertThrows(IllegalArgumentException::class.java) {
            JasyptUtils.decrypt("shopping list for today", "123456")
        }
        assertThrows(IllegalArgumentException::class.java) {
            JasyptUtils.decrypt("오늘 장 볼 것", "123456")
        }
    }

    @Test
    fun `a value re-encrypted from a jasypt payload keeps its plain text`() {
        legacyVectors.forEach { vector ->
            val migrated = JasyptUtils.encrypt(JasyptUtils.decrypt(vector.cipherText, vector.key), vector.key)
            assertTrue(migrated.startsWith("ENC2:"))
            assertEquals(vector.plainText, JasyptUtils.decrypt(migrated, vector.key))
        }
    }

    @Test
    fun `isValidPassword accepts the passphrase of an ENC2 entry that keeps no hash`() {
        val title = JasyptUtils.encrypt(plainText, keyString)
        val contents = JasyptUtils.encrypt("body of the entry", keyString)

        assertTrue(JasyptUtils.isValidPassword(title, contents, null, keyString))
    }

    @Test
    fun `isValidPassword rejects a wrong passphrase on an ENC2 entry`() {
        val cipherText = JasyptUtils.encrypt(plainText, keyString)

        assertFalse(JasyptUtils.isValidPassword(cipherText, cipherText, null, "wrong-passphrase"))
    }

    @Test
    fun `isValidPassword reads an empty title against the body`() {
        val cipherText = JasyptUtils.encrypt(plainText, keyString)

        assertTrue(JasyptUtils.isValidPassword("", cipherText, null, keyString))
        assertFalse(JasyptUtils.isValidPassword("", cipherText, null, "wrong-passphrase"))
    }

    @Test
    fun `isValidPassword accepts an entry that holds no ciphertext`() {
        assertTrue(JasyptUtils.isValidPassword("", "", null, "123456"))
    }

    @Test
    fun `isValidPassword decides a jasypt entry by the hash it still carries`() {
        val vector = legacyVectors.first { it.name == "korean sentence" }

        assertTrue(JasyptUtils.isValidPassword(vector.cipherText, vector.cipherText, JasyptUtils.sha256(vector.key), vector.key))
        assertFalse(JasyptUtils.isValidPassword(vector.cipherText, vector.cipherText, JasyptUtils.sha256("654321"), vector.key))
    }

    @Test
    fun `isValidPassword decrypts a jasypt entry that carries no hash`() {
        val vector = legacyVectors.first { it.name == "english phrase" }

        assertTrue(JasyptUtils.isValidPassword(vector.cipherText, vector.cipherText, null, vector.key))
        assertFalse(JasyptUtils.isValidPassword(vector.cipherText, vector.cipherText, null, "654321"))
    }

    @Test
    fun `isValidPassword ignores the stored hash once the entry is ENC2`() {
        val cipherText = JasyptUtils.encrypt(plainText, keyString)

        // A hash an earlier version wrote must not be able to lock the entry once its values were re-encrypted
        assertTrue(JasyptUtils.isValidPassword(cipherText, cipherText, JasyptUtils.sha256("654321"), keyString))
    }

    @Test
    fun `isValidPassword requires every stored value of a jasypt entry to decrypt`() {
        val openable = legacyVectors.first { it.name == "english phrase" }
        val other = legacyVectors.first { it.name == "six-digit pin key" }

        assertTrue(JasyptUtils.isValidPassword(openable.cipherText, openable.cipherText, null, openable.key))
        assertFalse(JasyptUtils.isValidPassword(openable.cipherText, other.cipherText, null, openable.key))
    }

    @Test
    fun `sha256 returns correct hash for input string`() {
        val input = "test"
        val expectedHash = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"
        val result = JasyptUtils.sha256(input)
        assertEquals(expectedHash, result)
    }

    @Test
    fun `md5 returns correct hash for input string`() {
        val input = "test"
        val expectedHash = "098f6bcd4621d373cade4e832627b4f6"
        val result = JasyptUtils.md5(input)
        assertEquals(expectedHash, result)
    }
}
