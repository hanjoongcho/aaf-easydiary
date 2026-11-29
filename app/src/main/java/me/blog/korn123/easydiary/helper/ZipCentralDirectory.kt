package me.blog.korn123.easydiary.helper

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * What the central directory of a zip says about its entries, read without touching the entries themselves.
 *
 * A zip ends with its directory, and every name in it is written in clear even when each entry is AES encrypted, so
 * the names cost a few small reads at the end of the file: no password, no extraction, and no copy of an archive that
 * may be many gigabytes large.
 */
internal class ZipCentralDirectory(
    /** Every entry name in archive order, with the separator normalized to `/`. */
    val entryNames: List<String>,
    /** Whether the directory marks at least one entry as password protected. */
    val hasEncryptedEntry: Boolean,
)

/**
 * Reads the central directory of the archive [channel] holds.
 *
 * Returns null when there is no such directory to read - the file is too small for a zip, does not end with an end of
 * central directory record, or records offsets this reader will not follow - so the caller can fall back to a
 * weaker check instead of deciding on a guess. [channel] is read by position only and its own position is left
 * alone; an [IOException] is passed on when the channel cannot be read that way at all, as a stream that cannot be
 * seeked does not answer a central directory.
 */
internal fun readZipCentralDirectory(channel: FileChannel): ZipCentralDirectory? {
    val size = channel.size()
    val endOfCentralDirectoryOffset = findEndOfCentralDirectoryOffset(channel, size) ?: return null
    val endOfCentralDirectory = readBytes(channel, endOfCentralDirectoryOffset, END_OF_CENTRAL_DIRECTORY_SIZE)

    var entryCount = unsignedValueAt(endOfCentralDirectory, 10, 2)
    var directorySize = unsignedValueAt(endOfCentralDirectory, 12, 4)
    var directoryOffset = unsignedValueAt(endOfCentralDirectory, 16, 4)
    if (entryCount == UINT16_MAX_VALUE || directorySize == UINT32_MAX_VALUE || directoryOffset == UINT32_MAX_VALUE) {
        val zip64Record = readZip64EndOfCentralDirectory(channel, endOfCentralDirectoryOffset) ?: return null
        entryCount = zip64Record.entryCount
        directorySize = zip64Record.directorySize
        directoryOffset = zip64Record.directoryOffset
    }

    if (entryCount == 0L) return ZipCentralDirectory(emptyList(), false)
    // An entry costs at least its fixed header, so a directory too small to hold that many entries is not one.
    if (directorySize < entryCount * CENTRAL_DIRECTORY_ENTRY_HEADER_SIZE || directoryOffset + directorySize > size) {
        return null
    }

    val entryNames = ArrayList<String>()
    var hasEncryptedEntry = false
    var position = directoryOffset
    var index = 0L
    while (index < entryCount) {
        if (position + CENTRAL_DIRECTORY_ENTRY_HEADER_SIZE > size) return null
        val header = readBytes(channel, position, CENTRAL_DIRECTORY_ENTRY_HEADER_SIZE)
        if (unsignedValueAt(header, 0, 4) != SIGNATURE_CENTRAL_DIRECTORY_ENTRY) return null
        val flags = unsignedValueAt(header, 8, 2).toInt()
        val nameLength = unsignedValueAt(header, 28, 2).toInt()
        val extraFieldLength = unsignedValueAt(header, 30, 2).toInt()
        val commentLength = unsignedValueAt(header, 32, 2).toInt()
        val nameOffset = position + CENTRAL_DIRECTORY_ENTRY_HEADER_SIZE
        if (nameLength == 0 || nameOffset + nameLength > size) return null
        // Names without the UTF-8 flag are written in the code page of the writer; every name this app matches is
        // ASCII, which both charsets decode the same way.
        val fileNameCharset = if (flags and FLAG_UTF8_FILE_NAME != 0) Charsets.UTF_8 else Charsets.ISO_8859_1
        entryNames += String(readBytes(channel, nameOffset, nameLength), fileNameCharset).replace('\\', '/')
        hasEncryptedEntry = hasEncryptedEntry || flags and FLAG_ENCRYPTED != 0
        position = nameOffset + nameLength + extraFieldLength + commentLength
        index++
    }
    return ZipCentralDirectory(entryNames, hasEncryptedEntry)
}

/**
 * Finds the end of central directory record, which closes a zip and therefore sits at its very end apart from the
 * archive comment; null when the file does not end with one.
 */
private fun findEndOfCentralDirectoryOffset(channel: FileChannel, size: Long): Long? {
    if (size < END_OF_CENTRAL_DIRECTORY_SIZE) return null
    val tailLength = minOf(size, (MAX_COMMENT_SIZE + END_OF_CENTRAL_DIRECTORY_SIZE).toLong()).toInt()
    val tailOffset = size - tailLength
    val tail = readBytes(channel, tailOffset, tailLength)
    for (index in tailLength - END_OF_CENTRAL_DIRECTORY_SIZE downTo 0) {
        if (unsignedValueAt(tail, index, 4) != SIGNATURE_END_OF_CENTRAL_DIRECTORY) continue
        // The real record is followed by its comment and nothing else, so it is the one whose comment is exactly the
        // rest of the file - a signature inside the comment of a later record cannot satisfy that as well.
        val commentLength = unsignedValueAt(tail, index + 20, 2)
        if (index + END_OF_CENTRAL_DIRECTORY_SIZE + commentLength == tailLength.toLong()) return tailOffset + index
    }
    return null
}

/** The three counts of the zip64 record, which replace the 16-bit and 32-bit ones when a value does not fit them. */
private class Zip64EndOfCentralDirectory(
    val entryCount: Long,
    val directorySize: Long,
    val directoryOffset: Long,
)

/**
 * Reads the zip64 record that follows the end of central directory record, which an archive needs as soon as it holds
 * more than 65535 entries or grows past 4 GB - both reachable for a backup of a long diary with photos.
 */
private fun readZip64EndOfCentralDirectory(
    channel: FileChannel,
    endOfCentralDirectoryOffset: Long,
): Zip64EndOfCentralDirectory? {
    if (endOfCentralDirectoryOffset < ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR_SIZE) return null
    val locatorOffset = endOfCentralDirectoryOffset - ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR_SIZE
    val locator = readBytes(channel, locatorOffset, ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR_SIZE)
    if (unsignedValueAt(locator, 0, 4) != SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR) return null
    val recordOffset = longValueAt(locator, 8)
    if (recordOffset < 0 || recordOffset + ZIP64_END_OF_CENTRAL_DIRECTORY_SIZE > endOfCentralDirectoryOffset) return null
    val record = readBytes(channel, recordOffset, ZIP64_END_OF_CENTRAL_DIRECTORY_SIZE)
    if (unsignedValueAt(record, 0, 4) != SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY) return null
    return Zip64EndOfCentralDirectory(
        entryCount = longValueAt(record, 32),
        directorySize = longValueAt(record, 40),
        directoryOffset = longValueAt(record, 48),
    )
}

/** Reads exactly [length] bytes at [offset], staying within the file. */
private fun readBytes(channel: FileChannel, offset: Long, length: Int): ByteArray {
    if (offset < 0) throw IOException("The archive does not hold a record at $offset")
    val bytes = ByteArray(length)
    val buffer = ByteBuffer.wrap(bytes)
    var position = offset
    while (buffer.hasRemaining()) {
        val read = channel.read(buffer, position)
        if (read <= 0) throw IOException("The archive ends before its record at $position")
        position += read
    }
    return bytes
}

/** Reads [length] (2 or 4) bytes at [offset] little endian as an unsigned value. */
private fun unsignedValueAt(bytes: ByteArray, offset: Int, length: Int): Long {
    var value = 0L
    for (index in length - 1 downTo 0) {
        value = (value shl 8) or (bytes[offset + index].toLong() and 0xFF)
    }
    return value
}

/** Reads 8 bytes at [offset] little endian. */
private fun longValueAt(bytes: ByteArray, offset: Int): Long = unsignedValueAt(bytes, offset, 8)

private const val SIGNATURE_CENTRAL_DIRECTORY_ENTRY = 0x02014b50L
private const val SIGNATURE_END_OF_CENTRAL_DIRECTORY = 0x06054b50L
private const val SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY = 0x06064b50L
private const val SIGNATURE_ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR = 0x07064b50L
private const val END_OF_CENTRAL_DIRECTORY_SIZE = 22
private const val ZIP64_END_OF_CENTRAL_DIRECTORY_SIZE = 56
private const val ZIP64_END_OF_CENTRAL_DIRECTORY_LOCATOR_SIZE = 20
private const val CENTRAL_DIRECTORY_ENTRY_HEADER_SIZE = 46
private const val MAX_COMMENT_SIZE = 0xFFFF
private const val UINT16_MAX_VALUE = 0xFFFFL
private const val UINT32_MAX_VALUE = 0xFFFFFFFFL
private const val FLAG_ENCRYPTED = 0x0001
private const val FLAG_UTF8_FILE_NAME = 0x0800
