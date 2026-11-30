package me.blog.korn123.easydiary.helper

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import me.blog.korn123.easydiary.domain.model.Alarm
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** One sealed value: the IV generated for a single encryption, and the ciphertext with its GCM tag appended. */
class SealedPassword(
    val iv: ByteArray,
    val ciphertext: ByteArray,
)

/**
 * The at-rest form of the zip password a schedule keeps.
 *
 * A scheduled backup has no UI to ask for a password (#314), so the password is stored on the schedule row itself. A row
 * does not stay on the device, though: every database export carries it in the `ALARM` section of `easy_diary_all.json`,
 * and the platform backup copies `databases/easy_diary.db` to Google and to a new device. Sealing the value with a key
 * that never leaves the Android Keystore is what keeps the typed password out of all of those copies, while the archive
 * is still written with the password the user chose.
 *
 * The stored shape is the versioned envelope `ks1:<base64(iv)>:<base64(ciphertext)>`, written into the same `TEXT`
 * column the plaintext used, so no Room migration is needed. The base64 encoder never emits `:` and a user-typed
 * password never starts with `ks1:`, so a stored value is always recognisable without guessing - and a value without
 * the prefix is a password saved before this change (#314), returned unchanged so old schedules keep running.
 *
 * Every failure - no key, a value sealed by another device, a tag that does not verify, a malformed envelope - comes
 * back as null instead of an exception: the callers are an unattended alarm run and a restore, neither of which may
 * crash, and an empty password is a legal, existing state that writes a plain archive.
 */
class AlarmBackupPasswordCipher(
    private val aead: Aead = AndroidKeystoreAead(),
) {
    /** The platform side of the envelope: the Keystore primitive a test can stand in for outside of Android. */
    interface Aead {
        fun seal(plain: ByteArray): SealedPassword

        fun open(
            iv: ByteArray,
            ciphertext: ByteArray,
        ): ByteArray
    }

    /**
     * Seals [plain] into a fresh envelope, or returns null for a null or empty password and for a Keystore failure.
     *
     * Every call draws a new IV, so saving a schedule again never produces the same stored value for the same password.
     */
    fun encrypt(plain: String?): String? {
        val password = plain?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching { aead.seal(password.toByteArray(Charsets.UTF_8)) }
            .getOrNull()
            ?.let { Envelope.encode(it.iv, it.ciphertext) }
    }

    /**
     * Opens [stored]: the plaintext of an envelope of this device, a legacy plaintext password as it stands, or null
     * for a null or empty value and for an envelope this device cannot open.
     */
    fun decrypt(stored: String?): String? {
        val value = stored?.takeIf { it.isNotEmpty() } ?: return null
        if (!isEncrypted(value)) return value
        val sealed = Envelope.parse(value) ?: return null
        return runCatching { String(aead.open(sealed.iv, sealed.ciphertext), Charsets.UTF_8) }.getOrNull()
    }

    /** Whether [stored] is an envelope of this change rather than a password saved before it, or nothing at all. */
    fun isEncrypted(stored: String?): Boolean = stored?.startsWith(Envelope.PREFIX) == true

    /**
     * What a restore keeps of one restored row, and whether that row's schedule had to be turned off.
     *
     * A row arrives here from another device, from a device-to-device transfer or from the platform backup, and the
     * Keystore key that sealed its password never leaves the device that sealed it, so the envelope may well be one
     * nothing here can open. Keeping it would hand the envelope text to the archive writer as if it were the password
     * and lock every later archive with a value nobody knows, so it is dropped. A schedule that was on is turned off
     * too, and the caller tells the user: a run without the password would write the archive in plain form, which is
     * exactly what the user asked not to happen when they set one. A row that was already off only loses the value,
     * silently - there is no run to explain and turning off what is off says nothing.
     *
     * A value this device can open, a legacy plaintext password and a row without one are left as they are: the first
     * two keep working, and the last has nothing to repair.
     *
     * @return true when the row's schedule was turned off and the user has to be told.
     */
    fun repairBackupPasswordForRestore(alarm: Alarm): Boolean {
        val stored = alarm.backupPassword ?: return false
        if (!isEncrypted(stored) || decrypt(stored) != null) return false
        alarm.backupPassword = null
        if (!alarm.isEnabled) return false
        alarm.isEnabled = false
        return true
    }

    /** The envelope format alone, so the parsing rules can be reasoned about without a Keystore. */
    private object Envelope {
        const val PREFIX = "ks1:"
        private const val SEPARATOR = ":"

        /** AES-GCM with a 96-bit IV and a 128-bit tag, the shape [AndroidKeystoreAead] always produces. */
        private const val IV_LENGTH = 12

        fun encode(
            iv: ByteArray,
            ciphertext: ByteArray,
        ): String = PREFIX + encodeBytes(iv) + SEPARATOR + encodeBytes(ciphertext)

        fun parse(stored: String): SealedPassword? {
            if (!stored.startsWith(PREFIX)) return null
            val parts = stored.substring(PREFIX.length).split(SEPARATOR)
            if (parts.size != 2) return null
            val iv = decodeBytes(parts[0]) ?: return null
            val ciphertext = decodeBytes(parts[1]) ?: return null
            if (iv.size != IV_LENGTH || ciphertext.isEmpty()) return null
            return SealedPassword(iv, ciphertext)
        }

        private fun encodeBytes(value: ByteArray): String = Base64.getEncoder().encodeToString(value)

        private fun decodeBytes(value: String): ByteArray? =
            try {
                Base64.getDecoder().decode(value)
            } catch (e: IllegalArgumentException) {
                null
            }
    }

    companion object {
        /** Bound into every encryption, so a ciphertext cannot be moved to another purpose of the same key. */
        const val AAD = "easy_diary.backupPassword"
    }
}

/**
 * The Keystore key behind [AlarmBackupPasswordCipher]: AES-256-GCM in AndroidKeyStore.
 *
 * The key is created on first use and is deliberately usable without the user: a scheduled backup fires from an alarm,
 * after `BOOT_COMPLETED`, and while the screen is locked, so a key that needed biometric or device authentication -
 * which is what the fingerprint lock of this app uses - would turn every unattended backup into a failure.
 *
 * The AAD is fixed rather than bound to the alarm id: a restore re-inserts alarms with an auto-generated primary key, so
 * the id of a row is not stable across devices and must not be part of what the ciphertext verifies against.
 */
class AndroidKeystoreAead : AlarmBackupPasswordCipher.Aead {
    override fun seal(plain: ByteArray): SealedPassword {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        cipher.updateAAD(AlarmBackupPasswordCipher.AAD.toByteArray(Charsets.UTF_8))
        val ciphertext = cipher.doFinal(plain)
        return SealedPassword(cipher.iv, ciphertext)
    }

    override fun open(
        iv: ByteArray,
        ciphertext: ByteArray,
    ): ByteArray {
        // A value sealed by another device must not leave a key behind here, so the absence of the key is a failure of
        // its own rather than the moment to create one.
        val key = findKey() ?: throw IllegalStateException("This device holds no key for the stored password")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        cipher.updateAAD(AlarmBackupPasswordCipher.AAD.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(ciphertext)
    }

    /** The existing key, or a new one. A decrypt never creates a key, so nothing is sealed under a key it did not use. */
    private fun getOrCreateKey(): SecretKey = findKey() ?: synchronized(KEY_LOCK) { findKey() } ?: generateKey()

    private fun findKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        return (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec
                .Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setUserAuthenticationRequired(false)
                .build(),
        )
        return synchronized(KEY_LOCK) {
            // A second run may have created the alias while this one waited for the monitor; its key is as good, and
            // reusing it is what keeps a value sealed twice from ending up under two different keys.
            findKey() ?: generator.generateKey()
        }
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "easy_diary_alarm_backup_password"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE_BITS = 256
        const val TAG_LENGTH_BITS = 128
        val KEY_LOCK = Any()
    }
}

/** What a scheduled run should do with the password its row carries. */
sealed interface ScheduledBackupPassword {
    /**
     * The password to write the archive with; null writes the plain archive, which is what a schedule without a
     * password asks for and what every schedule written before the envelope produced.
     */
    data class Opened(
        val password: String?,
    ) : ScheduledBackupPassword

    /**
     * The row holds an envelope this device cannot open, so the run must not write an archive at all: a plain archive
     * would be exactly what the user believed was encrypted, and the envelope text itself is not a password anyone
     * knows. The run turns the schedule off instead - see `disableScheduleWithUnreadableBackupPassword`.
     */
    data object Unavailable : ScheduledBackupPassword
}

/**
 * The password a scheduled run writes its archive with, or the reason it must not write one.
 *
 * The row holds the envelope, so an unattended run has to open it before the archive writer sees the value - handing
 * the envelope text itself to `exportRoomData()` or `BackupOperations` would lock the archive with a password nobody
 * knows. A legacy value without the prefix is returned as it stands, which keeps schedules saved before this change
 * writing the archives they always wrote.
 *
 * An envelope this device cannot open [ScheduledBackupPassword.Unavailable] rather than an empty password: the user
 * asked for an encrypted archive, so falling back to a plain one would leave a readable copy where they expect a
 * locked one. The row is left untouched here; the caller turns the schedule off and reports it, so a run that cannot
 * open the password is skipped instead of repeated.
 */
fun Context.resolveScheduledBackupPassword(alarm: Alarm): ScheduledBackupPassword {
    val stored = alarm.backupPassword
    val cipher = AlarmBackupPasswordCipher()
    if (!cipher.isEncrypted(stored)) return ScheduledBackupPassword.Opened(stored)
    return cipher.decrypt(stored)
        ?.let { ScheduledBackupPassword.Opened(it) }
        ?: ScheduledBackupPassword.Unavailable
}
