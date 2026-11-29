package me.blog.korn123.easydiary.helper

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ZipCentralDirectoryTest {
    private val archives = mutableListOf<File>()

    @After
    fun tearDown() {
        archives.forEach { it.delete() }
    }

    @Test
    fun plainArchive_listsEveryEntryNameWithoutEncryption() {
        val archive = createPlainArchive(DATABASE_ENTRY to "database", PHOTO_ENTRY to "photo", "diary.realm_" to "realm")

        val directory = requireNotNull(read(archive))

        assertEquals(listOf(DATABASE_ENTRY, PHOTO_ENTRY, "diary.realm_"), directory.entryNames)
        assertFalse("A plain archive must not be reported as encrypted", directory.hasEncryptedEntry)
    }

    @Test
    fun aesArchive_listsEntryNamesAndReportsEncryption() {
        val archive = createEncryptedArchive(DATABASE_ENTRY to "database", PHOTO_ENTRY to "photo")

        val directory = requireNotNull(read(archive))

        assertEquals(listOf(DATABASE_ENTRY, PHOTO_ENTRY), directory.entryNames)
        assertTrue("An AES archive must be reported as encrypted", directory.hasEncryptedEntry)
    }

    @Test
    fun entryNameWithBackslashSeparator_isNormalized() {
        val archive = createPlainArchive("Backup\\Database\\easy_diary.db_20261129_110000.zip" to "database")

        val directory = requireNotNull(read(archive))

        assertEquals(listOf(DATABASE_ENTRY), directory.entryNames)
    }

    @Test
    fun archiveWithOnlyAComment_keepsTheDirectoryReadable() {
        val archive = newArchive()
        ZipOutputStream(FileOutputStream(archive)).use { output ->
            output.putNextEntry(ZipEntry(DATABASE_ENTRY))
            output.write("database".toByteArray())
            output.closeEntry()
            // The comment carries the signature of the end of central directory record, which must not be taken for it.
            output.setComment("PK\u0005\u0006 comment of a valid archive")
        }

        val directory = requireNotNull(read(archive))

        assertEquals(listOf(DATABASE_ENTRY), directory.entryNames)
    }

    @Test
    fun emptyArchive_hasNoEntryName() {
        val archive = createPlainArchive()

        val directory = requireNotNull(read(archive))

        assertTrue("An empty archive lists no entry", directory.entryNames.isEmpty())
        assertFalse(directory.hasEncryptedEntry)
    }

    @Test
    fun fileThatIsNotAnArchive_hasNoDirectory() {
        val archive = newArchive()
        archive.writeText("This is not a zip archive at all, it is only text repeated so that the file has some length. ".repeat(4))

        assertNull(read(archive))
    }

    @Test
    fun zip64Archive_listsEntryNames() {
        val archive = newArchive()
        archive.writeBytes(zip64Archive(DATABASE_ENTRY))

        val directory = requireNotNull(read(archive))

        assertEquals(listOf(DATABASE_ENTRY), directory.entryNames)
        assertFalse(directory.hasEncryptedEntry)
    }

    private fun read(archive: File): ZipCentralDirectory? =
        FileChannel.open(archive.toPath(), StandardOpenOption.READ).use { channel ->
            readZipCentralDirectory(channel)
        }

    private fun newArchive(): File = File.createTempFile("zip-central-directory-", ".zip").also { archives += it }

    private fun createPlainArchive(vararg entries: Pair<String, String>): File {
        val archive = newArchive()
        ZipOutputStream(FileOutputStream(archive)).use { output ->
            entries.forEach { (entryName, content) ->
                output.putNextEntry(ZipEntry(entryName))
                output.write(content.toByteArray())
                output.closeEntry()
            }
        }
        return archive
    }

    private fun createEncryptedArchive(vararg entries: Pair<String, String>): File {
        val archive = newArchive()
        ZipFile(archive, PASSWORD.toCharArray()).use { zipFile ->
            entries.forEach { (entryName, content) ->
                zipFile.addStream(content.toByteArray().inputStream(), encryptedParameters(entryName))
            }
        }
        return archive
    }

    private fun encryptedParameters(entryName: String) =
        ZipParameters().apply {
            fileNameInZip = entryName
            isEncryptFiles = true
            encryptionMethod = EncryptionMethod.AES
            aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
            compressionMethod = CompressionMethod.DEFLATE
        }

    /**
     * A one entry archive written with the zip64 records, which a writer emits once an archive grows past 4 GB or holds
     * more than 65535 entries - both reachable for a backup of a long diary with photos. Its end of central directory
     * record carries the markers that point at those records.
     */
    private fun zip64Archive(entryName: String): ByteArray {
        val name = entryName.toByteArray()
        val content = "database".toByteArray()
        val localHeader =
            LittleEndianBytes()
                .int(SIGNATURE_LOCAL_FILE_HEADER)
                .short(VERSION_NEEDED)
                .short(0) // general purpose flags: neither a data descriptor nor encryption
                .short(COMPRESSION_STORED)
                .short(0) // modification time
                .short(0) // modification date
                .int(0) // crc
                .int(content.size)
                .int(content.size)
                .short(name.size)
                .short(0) // extra field length
                .bytes(name)
                .toByteArray()
        val centralDirectoryOffset = (localHeader.size + content.size).toLong()
        val centralDirectory =
            LittleEndianBytes()
                .int(SIGNATURE_CENTRAL_DIRECTORY_ENTRY)
                .short(VERSION_NEEDED) // version made by
                .short(VERSION_NEEDED)
                .short(0) // general purpose flags: neither a data descriptor nor encryption
                .short(COMPRESSION_STORED)
                .short(0) // modification time
                .short(0) // modification date
                .int(0) // crc
                .int(content.size)
                .int(content.size)
                .short(name.size)
                .short(0) // extra field length
                .short(0) // comment length
                .short(0) // disk number start
                .short(0) // internal attributes
                .int(0) // external attributes
                .int(0) // offset of the local header
                .bytes(name)
                .toByteArray()
        val zip64EndOfCentralDirectoryOffset = centralDirectoryOffset + centralDirectory.size
        val zip64EndOfCentralDirectory =
            LittleEndianBytes()
                .int(SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY)
                .long((ZIP64_END_OF_CENTRAL_DIRECTORY_SIZE - 12).toLong()) // size of the rest of this record
                .short(VERSION_NEEDED) // version made by
                .short(VERSION_NEEDED)
                .int(0) // number of this disk
                .int(0) // number of the disk with the central directory
                .long(1) // entries on this disk
                .long(1) // entries in total
                .long(centralDirectory.size.toLong())
                .long(centralDirectoryOffset)
                .toByteArray()
        val locator =
            LittleEndianBytes()
                .int(SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR)
                .int(0) // number of the disk with the zip64 record
                .long(zip64EndOfCentralDirectoryOffset)
                .int(1) // total number of disks
                .toByteArray()
        val endOfCentralDirectory =
            LittleEndianBytes()
                .int(SIGNATURE_END_OF_CENTRAL_DIRECTORY)
                .short(0) // number of this disk
                .short(0) // number of the disk with the central directory
                .short(UINT16_MAX)
                .short(UINT16_MAX)
                .int(UINT32_MAX)
                .int(UINT32_MAX)
                .short(0) // comment length
                .toByteArray()
        return localHeader + content + centralDirectory + zip64EndOfCentralDirectory + locator + endOfCentralDirectory
    }

    /** Writes the little endian records a zip is made of. */
    private class LittleEndianBytes {
        private val output = ByteArrayOutputStream()

        fun short(value: Int) =
            apply {
                output.write(value and 0xFF)
                output.write((value ushr 8) and 0xFF)
            }

        fun int(value: Int) =
            apply {
                repeat(4) { index -> output.write((value ushr (8 * index)) and 0xFF) }
            }

        fun long(value: Long) =
            apply {
                repeat(8) { index -> output.write(((value ushr (8 * index)) and 0xFF).toInt()) }
            }

        fun bytes(value: ByteArray) =
            apply {
                output.write(value)
            }

        fun toByteArray(): ByteArray = output.toByteArray()
    }

    private companion object {
        const val PASSWORD = "123456"
        const val DATABASE_ENTRY = "Backup/Database/easy_diary.db_20261129_110000.zip"
        const val PHOTO_ENTRY = "Photos/2026/11/photo.jpg"
        const val VERSION_NEEDED = 45
        const val COMPRESSION_STORED = 0
        const val SIGNATURE_LOCAL_FILE_HEADER = 0x04034b50
        const val SIGNATURE_CENTRAL_DIRECTORY_ENTRY = 0x02014b50
        const val SIGNATURE_END_OF_CENTRAL_DIRECTORY = 0x06054b50
        const val SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY = 0x06064b50
        const val SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR = 0x07064b50
        const val ZIP64_END_OF_CENTRAL_DIRECTORY_SIZE = 56
        const val UINT16_MAX = 0xFFFF

        /** 0xFFFFFFFF as the signed Int the record writers take. */
        val UINT32_MAX = 0xFFFFFFFFL.toInt()
    }
}
