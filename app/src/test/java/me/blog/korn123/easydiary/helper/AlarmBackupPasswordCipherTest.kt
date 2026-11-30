package me.blog.korn123.easydiary.helper

import me.blog.korn123.easydiary.domain.model.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The envelope of [AlarmBackupPasswordCipher] is what the schedule row, every database export and the platform backup
 * carry, so its parsing rules are tested on the JVM with a plain AES-GCM key standing in for the Android Keystore one:
 * the format itself, the round trip, the passthrough of a password saved before the envelope, every shape of value
 * that must come back as null instead of an exception, and what a restore keeps of a row this device cannot open.
 */
class AlarmBackupPasswordCipherTest {
    private val cipher = AlarmBackupPasswordCipher(JceAead())

    @Test
    fun encrypt_producesTheVersionedEnvelope() {
        val envelope = requireNotNull(cipher.encrypt(PASSWORD))

        assertTrue("The envelope starts with its version prefix: $envelope", envelope.startsWith(PREFIX))
        // A base64 body never carries the separator, so a stored value always splits into exactly the format's parts.
        val parts = envelope.substring(PREFIX.length).split(SEPARATOR)
        assertEquals(2, parts.size)
        assertEquals("The IV is the 96 bit one AES-GCM uses", 12, decode(parts[0]).size)
        assertTrue("The ciphertext carries its 128 bit tag", decode(parts[1]).size > 16)
        assertFalse("The typed password must not survive in the stored value", envelope.contains(PASSWORD))
    }

    @Test
    fun encryptThenDecrypt_returnsThePlaintext() {
        listOf(PASSWORD, "123456", " 암호 with spaces ", "비밀번호🔐").forEach { plain ->
            val envelope = requireNotNull(cipher.encrypt(plain))

            assertEquals(plain, cipher.decrypt(envelope))
        }
    }

    @Test
    fun encrypt_drawsANewIvForEveryCall() {
        val first = requireNotNull(cipher.encrypt(PASSWORD))
        val second = requireNotNull(cipher.encrypt(PASSWORD))

        assertNotEquals("The same password must not produce the same stored value", first, second)
        assertEquals(PASSWORD, cipher.decrypt(first))
        assertEquals(PASSWORD, cipher.decrypt(second))
    }

    @Test
    fun encrypt_ofNullOrEmpty_isNull() {
        assertNull(cipher.encrypt(null))
        assertNull(cipher.encrypt(""))
    }

    @Test
    fun encrypt_whenTheKeystoreFails_isNull() {
        val failing = AlarmBackupPasswordCipher(JceAead(failSeal = true))

        assertNull(failing.encrypt(PASSWORD))
    }

    @Test
    fun decrypt_ofNullOrEmpty_isNull() {
        assertNull(cipher.decrypt(null))
        assertNull(cipher.decrypt(""))
    }

    @Test
    fun decrypt_ofALegacyPlaintext_returnsItUnchanged() {
        // A schedule saved before the envelope existed keeps the password as the user typed it.
        assertEquals(PASSWORD, cipher.decrypt(PASSWORD))
        assertEquals("123456", cipher.decrypt("123456"))
    }

    @Test
    fun decrypt_ofAnEnvelopeOfAnotherDevice_isNull() {
        val otherDevice = AlarmBackupPasswordCipher(JceAead())
        val envelope = requireNotNull(otherDevice.encrypt(PASSWORD))

        assertNull("A key that never left the other device cannot open its envelope", cipher.decrypt(envelope))
    }

    @Test
    fun decrypt_ofAlteredCiphertext_isNull() {
        val envelope = requireNotNull(cipher.encrypt(PASSWORD))
        val parts = envelope.substring(PREFIX.length).split(SEPARATOR)
        val ciphertext = decode(parts[1])
        ciphertext[ciphertext.size - 1] = (ciphertext[ciphertext.size - 1].toInt() xor 0x01).toByte()
        val altered = PREFIX + parts[0] + SEPARATOR + encode(ciphertext)

        assertNull("A value that fails its tag must not open", cipher.decrypt(altered))
    }

    @Test
    fun decrypt_ofAMalformedEnvelope_isNull() {
        val validIv = encode(ByteArray(12))
        val validCiphertext = encode(ByteArray(32))
        listOf(
            PREFIX,
            "ks1:$validIv",
            "ks1:$validIv$SEPARATOR",
            "ks1:$SEPARATOR$validCiphertext",
            "ks1:$validIv:$validCiphertext$SEPARATOR$validCiphertext",
            "ks1:not base64!:$validCiphertext",
            "ks1:$validIv:not base64!",
            // An IV of a length AES-GCM is not started with here, which the parser has to refuse as a shape of its own.
            "ks1:${encode(ByteArray(16))}:$validCiphertext",
            // A well formed envelope whose ciphertext is shorter than the tag it must end with.
            "ks1:$validIv:${encode(ByteArray(8))}",
        ).forEach { stored ->
            assertNull("Malformed value must not open: $stored", cipher.decrypt(stored))
        }
    }

    @Test
    fun decrypt_ofAnEnvelopeWithoutTheExactPrefix_isNotTreatedAsAnEnvelope() {
        val envelope = requireNotNull(cipher.encrypt(PASSWORD))
        val upperCased = "KS1:" + envelope.substring(PREFIX.length)

        // Anything that is not the envelope is a password of its own, so it comes back unchanged rather than as null.
        assertEquals(upperCased, cipher.decrypt(upperCased))
        assertFalse(cipher.isEncrypted(upperCased))
    }

    @Test
    fun isEncrypted_tellsTheEnvelopeFromALegacyPassword() {
        val envelope = requireNotNull(cipher.encrypt(PASSWORD))

        assertTrue(cipher.isEncrypted(envelope))
        assertFalse(cipher.isEncrypted(PASSWORD))
        assertFalse(cipher.isEncrypted("123456"))
        assertFalse(cipher.isEncrypted(""))
        assertFalse(cipher.isEncrypted(null))
    }

    @Test
    fun repairBackupPasswordForRestore_keepsWhatThisDeviceCanUse_andDropsTheRest() {
        val otherDevice = AlarmBackupPasswordCipher(JceAead())
        val envelope = requireNotNull(cipher.encrypt(PASSWORD))
        val foreignEnvelope = requireNotNull(otherDevice.encrypt(PASSWORD))

        // Kept as it stands: storing the plaintext instead would only move the secret back into the database.
        val openable = Alarm(backupPassword = envelope, isEnabled = true)
        assertFalse(cipher.repairBackupPasswordForRestore(openable))
        assertEquals(envelope, openable.backupPassword)
        assertTrue("A schedule whose password still opens must stay on", openable.isEnabled)

        val legacy = Alarm(backupPassword = PASSWORD, isEnabled = true)
        assertFalse(cipher.repairBackupPasswordForRestore(legacy))
        assertEquals(PASSWORD, legacy.backupPassword)
        assertTrue(legacy.isEnabled)

        val none = Alarm(backupPassword = null, isEnabled = true)
        assertFalse(cipher.repairBackupPasswordForRestore(none))
        assertTrue(none.isEnabled)

        // A row restored onto a device whose key cannot open it becomes a schedule with no password, turned off: left
        // on, its next run would write the plain archive the user set a password to prevent.
        val foreign = Alarm(backupPassword = foreignEnvelope, isEnabled = true)
        assertTrue("The restore has to report the schedule it turned off", cipher.repairBackupPasswordForRestore(foreign))
        assertNull("The envelope text must not stay as if it were a password", foreign.backupPassword)
        assertFalse(foreign.isEnabled)

        // A schedule that was already off only loses the value, silently: there is no run to explain.
        val alreadyOff = Alarm(backupPassword = foreignEnvelope, isEnabled = false)
        assertFalse(cipher.repairBackupPasswordForRestore(alreadyOff))
        assertNull(alreadyOff.backupPassword)
        assertFalse(alreadyOff.isEnabled)

        val malformed = Alarm(backupPassword = "ks1:$PREFIX:broken", isEnabled = true)
        assertTrue(cipher.repairBackupPasswordForRestore(malformed))
        assertNull(malformed.backupPassword)
        assertFalse(malformed.isEnabled)
    }

    private fun decode(value: String): ByteArray = Base64.getDecoder().decode(value)

    private fun encode(value: ByteArray): String = Base64.getEncoder().encodeToString(value)

    /** Stands in for [AndroidKeystoreAead], which only exists on a device. */
    private class JceAead(
        private val failSeal: Boolean = false,
        private val key: SecretKey = generateKey(),
    ) : AlarmBackupPasswordCipher.Aead {
        override fun seal(plain: ByteArray): SealedPassword {
            if (failSeal) throw IllegalStateException("The Keystore key is gone")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.updateAAD(AlarmBackupPasswordCipher.AAD.toByteArray(Charsets.UTF_8))
            return SealedPassword(cipher.iv, cipher.doFinal(plain))
        }

        override fun open(
            iv: ByteArray,
            ciphertext: ByteArray,
        ): ByteArray {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            cipher.updateAAD(AlarmBackupPasswordCipher.AAD.toByteArray(Charsets.UTF_8))
            return cipher.doFinal(ciphertext)
        }

        private companion object {
            const val TRANSFORMATION = "AES/GCM/NoPadding"
            const val TAG_LENGTH_BITS = 128
            const val KEY_SIZE_BITS = 256

            fun generateKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(KEY_SIZE_BITS) }.generateKey()
        }
    }

    private companion object {
        const val PREFIX = "ks1:"
        const val SEPARATOR = ":"
        const val PASSWORD = "correct horse battery staple"
    }
}
