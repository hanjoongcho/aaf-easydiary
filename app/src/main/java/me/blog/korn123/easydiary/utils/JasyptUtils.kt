package me.blog.korn123.easydiary.utils

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts the title and body of a PIN-protected diary.
 *
 * Two formats are understood by [decrypt]:
 *
 * - `ENC2:` + Base64(`salt[16]` + `iv[12]` + AES/GCM ciphertext + tag[16]) — what [encrypt] writes now.
 *   The AES-256 key comes from PBKDF2-HMAC-SHA256 (100,000 iterations) over the passphrase and the random salt.
 * - Anything else is a value written by jasypt 1.9.3 `BasicTextEncryptor` (PBEWithMD5AndDES, 1,000 iterations)
 *   before this class replaced the library. Those are read-only: [decryptLegacy] reproduces the jasypt layout
 *   (Base64 of `salt[8]` + DES/CBC/PKCS5Padding ciphertext) so existing encrypted entries keep opening.
 *
 * The class and method names are kept from the jasypt-based version so no call site had to change.
 */
class JasyptUtils {
    companion object {
        /** Marks the AES-GCM format. Not part of the Base64 alphabet, so a legacy value can never start with it. */
        private const val CURRENT_PREFIX = "ENC2:"

        private const val CURRENT_ALGORITHM = "AES/GCM/NoPadding"
        private const val CURRENT_KEY_ALGORITHM = "AES"
        private const val CURRENT_KEY_DERIVATION = "PBKDF2WithHmacSHA256"
        private const val CURRENT_ITERATIONS = 100_000
        private const val CURRENT_KEY_BITS = 256
        private const val CURRENT_SALT_BYTES = 16
        private const val CURRENT_IV_BYTES = 12
        private const val CURRENT_TAG_BITS = 128

        /** jasypt 1.9.3 `BasicTextEncryptor` defaults: PBEWithMD5AndDES, 1,000 iterations, random 8-byte salt. */
        private const val LEGACY_ALGORITHM = "DES/CBC/PKCS5Padding"
        private const val LEGACY_KEY_DERIVATION = "MD5"
        private const val LEGACY_ITERATIONS = 1_000
        private const val LEGACY_SALT_BYTES = 8
        private const val LEGACY_BLOCK_BYTES = 8

        private val secureRandom = SecureRandom()

        fun encrypt(
            plainText: String,
            keyString: String,
        ): String {
            if (plainText.isEmpty()) return ""

            val salt = ByteArray(CURRENT_SALT_BYTES).also(secureRandom::nextBytes)
            val iv = ByteArray(CURRENT_IV_BYTES).also(secureRandom::nextBytes)
            val cipher = Cipher.getInstance(CURRENT_ALGORITHM)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                deriveCurrentKey(keyString, salt),
                GCMParameterSpec(CURRENT_TAG_BITS, iv),
            )
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val payload = salt + iv + encrypted
            return CURRENT_PREFIX + Base64.getEncoder().encodeToString(payload)
        }

        fun decrypt(
            cipherText: String,
            keyString: String,
        ): String {
            if (cipherText.isEmpty()) return ""
            return if (cipherText.startsWith(CURRENT_PREFIX)) {
                decryptCurrent(cipherText, keyString)
            } else {
                decryptLegacy(cipherText, keyString)
            }
        }

        /**
         * Whether [value] is a value [encrypt] wrote (`ENC2:` + Base64) rather than the plain text of an entry that
         * is not encrypted.
         *
         * [decrypt] tells the two formats apart by this prefix, and so does a preview that refuses to draw a
         * ciphertext whose entry lost its `isEncrypt` flag (issue #430).
         */
        fun isEncryptedValue(value: String?): Boolean = value?.startsWith(CURRENT_PREFIX) == true

        fun md5(targetString: String): String = hashString(targetString, "MD5")

        fun sha256(targetString: String): String = hashString(targetString, "SHA-256")

        /**
         * Whether [keyString] is the passphrase [title] and [contents] were encrypted with.
         *
         * An `ENC2:` value proves the passphrase itself: AES-GCM rejects a wrong key on its 128-bit tag, and the
         * tag covers the whole ciphertext, so a successful [decrypt] cannot be a coincidence.
         *
         * A jasypt value cannot prove it that way. `DES/CBC/PKCS5Padding` accepts about one wrong key in 256 (the
         * padding check passes on average once per 256 random last blocks), and a six-digit PIN is small enough
         * to search, so a value written before #359 4.1 is decided by the unsalted `SHA-256` of its PIN that the
         * entry still carries in [legacyKeyHash] — exact, and already stored, so comparing it discloses nothing
         * new. Without that hash every stored value has to decrypt, so a coincidence on one field alone cannot
         * pass and no caller writes a wrongly decrypted entry back. An entry whose title and body are both empty
         * holds no ciphertext at all: opening it discloses nothing and refusing would lock it for good.
         */
        fun isValidPassword(
            title: String,
            contents: String,
            legacyKeyHash: String?,
            keyString: String,
        ): Boolean {
            if (legacyKeyHash != null && !title.startsWith(CURRENT_PREFIX) && !contents.startsWith(CURRENT_PREFIX)) {
                return legacyKeyHash == sha256(keyString)
            }

            val encryptedValues = listOf(title, contents).filter { it.isNotEmpty() }
            return encryptedValues.all { decryptsWith(it, keyString) }
        }

        private fun decryptsWith(
            cipherText: String,
            keyString: String,
        ): Boolean =
            try {
                decrypt(cipherText, keyString)
                true
            } catch (_: Exception) {
                false
            }

        private fun decryptCurrent(
            cipherText: String,
            keyString: String,
        ): String {
            val payload = decodeBase64(cipherText.removePrefix(CURRENT_PREFIX))
            val minimumSize = CURRENT_SALT_BYTES + CURRENT_IV_BYTES + CURRENT_TAG_BITS / 8
            require(payload.size > minimumSize) { "Encrypted value is too short to be an $CURRENT_PREFIX value" }

            val salt = payload.copyOfRange(0, CURRENT_SALT_BYTES)
            val iv = payload.copyOfRange(CURRENT_SALT_BYTES, CURRENT_SALT_BYTES + CURRENT_IV_BYTES)
            val encrypted = payload.copyOfRange(CURRENT_SALT_BYTES + CURRENT_IV_BYTES, payload.size)
            val cipher = Cipher.getInstance(CURRENT_ALGORITHM)
            cipher.init(
                Cipher.DECRYPT_MODE,
                deriveCurrentKey(keyString, salt),
                GCMParameterSpec(CURRENT_TAG_BITS, iv),
            )
            return String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }

        private fun deriveCurrentKey(
            keyString: String,
            salt: ByteArray,
        ): SecretKeySpec {
            val keySpec = PBEKeySpec(keyString.toCharArray(), salt, CURRENT_ITERATIONS, CURRENT_KEY_BITS)
            return try {
                val encodedKey = SecretKeyFactory.getInstance(CURRENT_KEY_DERIVATION).generateSecret(keySpec).encoded
                SecretKeySpec(encodedKey, CURRENT_KEY_ALGORITHM)
            } finally {
                keySpec.clearPassword()
            }
        }

        /**
         * Reads a value written by jasypt 1.9.3 `BasicTextEncryptor`.
         *
         * jasypt's `StandardPBEByteEncryptor` prepends the 8-byte random salt to the ciphertext and leaves the IV to
         * PBEWithMD5AndDES, which derives both the DES key and the IV with PKCS#5 PBKDF1: MD5 over the passphrase
         * bytes followed by the salt, re-hashed 1,000 times, giving a 16-byte block (key[0..8], IV[8..16]).
         * jasypt rejects a non-ASCII passphrase ("Password is not ASCII"), so the UTF-8 bytes below are the same
         * bytes jasypt used.
         */
        private fun decryptLegacy(
            cipherText: String,
            keyString: String,
        ): String {
            val payload = decodeBase64(cipherText)
            require(payload.size > LEGACY_SALT_BYTES && (payload.size - LEGACY_SALT_BYTES) % LEGACY_BLOCK_BYTES == 0) {
                "Encrypted value is not a jasypt 1.9.3 BasicTextEncryptor payload"
            }

            val salt = payload.copyOfRange(0, LEGACY_SALT_BYTES)
            val encrypted = payload.copyOfRange(LEGACY_SALT_BYTES, payload.size)
            val derived = deriveLegacyKeyAndIv(keyString, salt)
            val cipher = Cipher.getInstance(LEGACY_ALGORITHM)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(derived.first, "DES"),
                IvParameterSpec(derived.second),
            )
            return String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }

        /**
         * Decodes a ciphertext written as Base64, ignoring whitespace.
         *
         * jasypt 1.9.3 writes its Base64 on one line, but a value that went through a MIME-style Base64 writer
         * (line breaks every 76 characters) or was pasted with a stray space still decodes here. Any other
         * character outside the alphabet stays an error; whether a value is ciphertext at all is decided by the
         * entry's `isEncrypt` flag (`decryptionPassForEditor`), not by this decoder.
         */
        private fun decodeBase64(value: String): ByteArray =
            Base64.getDecoder().decode(value.filterNot { it.isWhitespace() })

        private fun deriveLegacyKeyAndIv(
            keyString: String,
            salt: ByteArray,
        ): Pair<ByteArray, ByteArray> {
            val messageDigest = MessageDigest.getInstance(LEGACY_KEY_DERIVATION)
            var hash = messageDigest.digest(keyString.toByteArray(Charsets.UTF_8) + salt)
            repeat(LEGACY_ITERATIONS - 1) {
                hash = messageDigest.digest(hash)
            }
            return hash.copyOfRange(0, LEGACY_BLOCK_BYTES) to
                hash.copyOfRange(LEGACY_BLOCK_BYTES, LEGACY_BLOCK_BYTES * 2)
        }

        private fun hashString(
            input: String,
            algorithm: String,
        ): String =
            MessageDigest
                .getInstance(algorithm)
                .digest(input.toByteArray())
                .fold("", { str, it -> str + "%02x".format(it) })
    }
}
