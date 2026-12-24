package me.blog.korn123.easydiary.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.data.local.dao.CustomSymbolDao
import me.blog.korn123.easydiary.data.local.mapper.toDomain
import me.blog.korn123.easydiary.data.local.mapper.toEntity
import me.blog.korn123.easydiary.domain.model.CustomSymbol
import me.blog.korn123.easydiary.domain.model.CustomSymbolCache
import me.blog.korn123.easydiary.domain.model.CustomSymbolCategory
import me.blog.korn123.easydiary.domain.model.CustomSymbolMigration
import me.blog.korn123.easydiary.domain.model.CustomSymbolMigrationItem
import me.blog.korn123.easydiary.domain.model.CustomSymbolRules
import me.blog.korn123.easydiary.domain.model.CustomSymbolPhotoCrop
import me.blog.korn123.easydiary.domain.model.SymbolPhotoCropTransform
import me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.extensions.applyExifOrientation
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.cropCenter
import me.blog.korn123.easydiary.extensions.cropToSymbolSquare
import me.blog.korn123.easydiary.helper.SYMBOL_EASTER_EGG
import me.blog.korn123.easydiary.helper.USER_CUSTOM_SYMBOL_DIRECTORY
import me.blog.korn123.easydiary.utils.CustomSymbolImageFile
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The custom symbols of issue #352, kept in `custom_symbols` and in the `CustomSymbols/` folder.
 *
 * The folder is under `WORKING_DIRECTORY` so a full backup archives the pictures with the rest of the diary data, and
 * the relative `imagePath` of a row is what the renderers resolve against the application data directory - the same
 * way a diary photo is resolved. Every file this class removes is checked to be inside that folder first: an
 * `imagePath` that points at a diary photo must never let a symbol delete the photo.
 */
@Singleton
class CustomSymbolRepositoryImpl
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val customSymbolDao: CustomSymbolDao,
        private val diaryRepository: DiaryRepository,
    ) : CustomSymbolRepository {
        private val applicationDataDirectory: String
            get() = EasyDiaryUtils.getApplicationDataDirectory(context)

        /** The folder the pictures of the symbols are kept in, with the separators of the platform. */
        private val symbolDirectory: File
            get() = File(applicationDataDirectory + USER_CUSTOM_SYMBOL_DIRECTORY)

        override fun observeAll(): Flow<List<CustomSymbol>> =
            customSymbolDao.observeAll().map { entities -> entities.map { it.toDomain() } }

        override suspend fun warmUpCache(): List<CustomSymbol> =
            withContext(Dispatchers.IO) {
                refreshCache()
            }

        override suspend fun getAllCustomSymbols(): List<CustomSymbol> =
            withContext(Dispatchers.IO) {
                refreshCache()
            }

        override suspend fun getCustomSymbols(category: String): List<CustomSymbol> =
            withContext(Dispatchers.IO) {
                customSymbolDao.selectByCategory(CustomSymbolCategory.of(category)).map { it.toDomain() }
            }

        override suspend fun getCustomSymbol(sequence: Int): CustomSymbol? =
            withContext(Dispatchers.IO) {
                customSymbolDao.selectBySequence(sequence)?.toDomain()
            }

        override suspend fun addCustomSymbol(
            category: String,
            description: String,
            sourceFile: File,
            crop: SymbolPhotoCropTransform?,
        ): CustomSymbol? =
            withContext(Dispatchers.IO) {
                val sequence = CustomSymbolRules.nextSequence(customSymbolDao.getMaxSequence())
                val imagePath = writeSymbolImage(sourceFile, sequence, crop) ?: return@withContext null
                val symbol =
                    CustomSymbol(
                        sequence = sequence,
                        category = CustomSymbolCategory.of(category),
                        description = description.trim(),
                        imagePath = imagePath,
                        createdAt = System.currentTimeMillis(),
                    )
                try {
                    customSymbolDao.insert(symbol.toEntity())
                    refreshCache()
                    symbol
                } catch (e: CancellationException) {
                    deleteSymbolFile(imagePath)
                    throw e
                } catch (e: Exception) {
                    // The row is what a diary points at, so a picture without one would only take up space.
                    Log.w(TAG, "Failed to store the symbol of sequence $sequence", e)
                    deleteSymbolFile(imagePath)
                    null
                }
            }

        override suspend fun updateCustomSymbol(symbol: CustomSymbol) {
            withContext(Dispatchers.IO) {
                customSymbolDao.update(
                    symbol.copy(category = CustomSymbolCategory.of(symbol.category)).toEntity(),
                )
                refreshCache()
            }
        }

        override suspend fun deleteCustomSymbol(sequence: Int) {
            withContext(Dispatchers.IO) {
                val stored = customSymbolDao.selectBySequence(sequence) ?: return@withContext
                customSymbolDao.deleteBySequence(sequence)
                refreshCache()
                deleteSymbolFile(stored.imagePath)
            }
        }

        override suspend fun restoreCustomSymbols(symbols: List<CustomSymbol>) {
            withContext(Dispatchers.IO) {
                // Row by row the backup replaces what is here, the way it replaces the diaries: a symbol added after
                // the backup was written is not part of the state the user asked to restore. The files stay, because
                // a database-only backup names the pictures of this device and a full backup restores its own folder.
                customSymbolDao.deleteAll()
                customSymbolDao.insertAll(symbols.map { it.toEntity() })
                refreshCache()
            }
        }

        override suspend fun migrateLegacyCustomSymbolsIfNeeded() {
            withContext(Dispatchers.IO) {
                if (context.config.customSymbolMigrationDone) return@withContext
                try {
                    migrateLegacyCustomSymbols()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // The old behaviour is intact when this fails: the easter egg photos are still where they were and
                    // the renderers still read them, so the launch goes on and the next one tries again.
                    Log.w(TAG, "Failed to migrate the easter egg custom symbols", e)
                }
            }
        }

        private suspend fun migrateLegacyCustomSymbols() {
            val legacyImagePaths = legacyCustomSymbolImagePaths()
            if (legacyImagePaths.isEmpty()) {
                // Nothing was ever added through the easter egg diary, so there is nothing to copy and no reason to
                // look again on the next launch.
                context.config.customSymbolMigrationDone = true
                return
            }
            val storedSequences = customSymbolDao.selectSequences().toSet()
            val items =
                CustomSymbolMigration.plan(
                    sourceImagePaths =
                        legacyImagePaths.map { imagePath ->
                            // A photo the user removed from the diary is skipped, and the symbols after it keep their
                            // own number instead of moving up into the one it left behind.
                            imagePath.takeIf { File(applicationDataDirectory + it).isFile }
                        },
                    storedSequences = storedSequences,
                    createdAt = System.currentTimeMillis(),
                )

            val stored = items.mapNotNull { item -> copyIntoSymbolDirectory(item)?.toEntity() }
            customSymbolDao.insertAll(stored)

            // A photo that could not be copied leaves its symbol out, and the run is repeated on the next launch so
            // the user does not lose a picture because the storage was busy once. A row that is already stored is
            // skipped by the plan, so a repeated run only copies what is missing.
            context.config.customSymbolMigrationDone = stored.size == items.size
            refreshCache()
            Log.i(TAG, "Migrated ${stored.size} of ${items.size} easter egg custom symbols")
        }

        /**
         * The photos of the easter egg diary, in the order a diary that used them numbered its symbols.
         *
         * The diary itself is read, because it is where the symbols came from: the setting of earlier versions held the
         * same list, written on every screen the user opened, and is only a fallback for a device whose diary row is
         * gone but whose photos are still listed.
         *
         * [SYMBOL_EASTER_EGG] is read here, and the constant is kept for it: the diary of that symbol is the only place
         * where those pictures are still indexed by number, because `10001`, `10002`, ... are the positions of its
         * photos. A database of version 10 or earlier has no `custom_symbols` table, so a backup of one restores only
         * the diaries, and the numbers they store still mean "the photo at that position of the easter egg diary".
         * `CustomSymbolRestore.Unchanged` in `extensions/Context.kt` puts this migration back to "not run" for such a
         * file and runs it right away against the diaries that were just restored, which is why the query and the copy
         * of those photos into `CustomSymbols/` stay after the symbol itself was retired (issue #353).
         */
        private suspend fun legacyCustomSymbolImagePaths(): List<String> {
            val diaryImagePaths =
                diaryRepository
                    .getDiariesWithPhotos(symbolSequence = SYMBOL_EASTER_EGG)
                    .firstOrNull()
                    ?.photoUris
                    ?.map { it.getFilePath() }
                    .orEmpty()
            return diaryImagePaths.ifEmpty { context.config.customSymbolPaths.map { it.getFilePath() } }
        }

        /**
         * Reads the whole table into [CustomSymbolCache], the copy the renderers resolve a sequence from.
         *
         * @return the symbols that were read, in sequence order.
         */
        private suspend fun refreshCache(): List<CustomSymbol> {
            val symbols = customSymbolDao.selectAll().map { it.toDomain() }
            CustomSymbolCache.replaceAll(symbols)
            return symbols
        }

        /**
         * Writes the picture of [sourceFile] as the image of [sequence].
         *
         * A GIF keeps its own bytes under a `.gif` name, because the frames that animate it are the whole reason the
         * user picked it: running it through [BitmapFactory] into a PNG would keep only its first frame. The editor
         * copies every picked picture into its cache as `.img`, so the kind is read from the magic bytes
         * (`GIF87a` / `GIF89a`) rather than from the file name. The GIF is still checked to decode to a picture of real
         * dimensions, so a file that merely starts with those bytes does not become a symbol that can never be drawn.
         *
         * Every other picture is written as a PNG, because the picture is an icon the user picked for what it is: a
         * logo, a drawing, an emoji sticker, most often with a transparent background. JPEG has no alpha channel and
         * paints that background black on the way in, which is what a symbol added from a transparent PNG looked like
         * on a device (issue #353). PNG keeps the transparency, and at the 512 pixel size of a symbol it stays a small
         * file.
         *
         * @param crop the square the user chose in the crop dialog, or `null` to cut the centre square as before.
         * @return the path of the written file, relative to the application data directory, or `null` when the
         * picture cannot be read or written.
         */
        private fun writeSymbolImage(
            sourceFile: File,
            sequence: Int,
            crop: SymbolPhotoCropTransform?,
        ): String? {
            if (!sourceFile.isFile) return null
            return if (CustomSymbolImageFile.isGif(sourceFile)) {
                writeGifSymbol(sourceFile, sequence)
            } else {
                writePngSymbol(sourceFile, sequence, crop)
            }
        }

        /** Copies the GIF at [sourceFile] byte for byte, so the frames of the animation stay in the stored symbol. */
        private fun writeGifSymbol(
            sourceFile: File,
            sequence: Int,
        ): String? {
            if (!isDecodableImage(sourceFile)) return null
            val target = File(symbolDirectory.apply { mkdirs() }, "${sequence}-${UUID.randomUUID()}.gif")
            return try {
                sourceFile.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                USER_CUSTOM_SYMBOL_DIRECTORY + target.name
            } catch (e: Exception) {
                Log.w(TAG, "Failed to write the symbol GIF of sequence $sequence", e)
                target.delete()
                null
            }
        }

        /** Decodes the picture to the square PNG icon of a symbol, at most [SYMBOL_IMAGE_MAX_SIZE] pixels a side. */
        private fun writePngSymbol(
            sourceFile: File,
            sequence: Int,
            crop: SymbolPhotoCropTransform?,
        ): String? {
            val bitmap = decodeSymbolBitmap(sourceFile, crop) ?: return null
            val target = File(symbolDirectory.apply { mkdirs() }, "${sequence}-${UUID.randomUUID()}.png")
            return try {
                FileOutputStream(target).use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, SYMBOL_IMAGE_QUALITY, output)
                }
                USER_CUSTOM_SYMBOL_DIRECTORY + target.name
            } catch (e: Exception) {
                Log.w(TAG, "Failed to write the symbol image of sequence $sequence", e)
                target.delete()
                null
            } finally {
                bitmap.recycle()
            }
        }

        /** Whether [sourceFile] holds an image the platform can decode, with dimensions of at least one pixel. */
        private fun isDecodableImage(sourceFile: File): Boolean =
            try {
                val bounds =
                    BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                        BitmapFactory.decodeFile(sourceFile.absolutePath, this)
                    }
                bounds.outWidth > 0 && bounds.outHeight > 0
            } catch (e: OutOfMemoryError) {
                false
            } catch (e: Exception) {
                false
            }

        /**
         * Decodes [sourceFile] as a square of at most [SYMBOL_IMAGE_MAX_SIZE] pixels, the icon of a symbol.
         *
         * The picture is read at a smaller sample first and only then cropped and scaled, so a camera photo does not
         * have to fit in memory at its full size. The EXIF orientation is applied before the crop: a picture of a phone
         * held on its side is stored with its pixels sideways and the direction in its EXIF tag, so cropping the
         * pixels as they are would cut the wrong axis and store the icon turned (#359 P3.6).
         *
         * [crop] is the square the user chose in the crop dialog (issue #352). It is measured in relative values, so
         * it is applied to the upright pixels at the same place the dialog showed them whatever size the picture was
         * read at. A picture read for a chosen crop is kept at [CustomSymbolPhotoCrop.SOURCE_MAX_SIZE] rather than at
         * the icon size, so that even a crop zoomed in four times still holds enough pixels for the 512 pixel icon.
         * `null` keeps the centre crop the symbols were stored with before the dialog existed.
         */
        private fun decodeSymbolBitmap(
            sourceFile: File,
            crop: SymbolPhotoCropTransform?,
        ): Bitmap? {
            if (!sourceFile.isFile) return null
            return try {
                val bounds =
                    BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                        BitmapFactory.decodeFile(sourceFile.absolutePath, this)
                    }
                if (bounds.outWidth < 1 || bounds.outHeight < 1) return null

                val options =
                    BitmapFactory.Options().apply {
                        inSampleSize =
                            if (crop == null) {
                                sampleSizeFor(bounds.outWidth, bounds.outHeight)
                            } else {
                                // The longest side decides the sample, so a camera photo is read about a quarter
                                // smaller and then fitted to the crop source size instead of being held whole.
                                cropSampleSizeFor(bounds.outWidth, bounds.outHeight)
                            }
                    }
                val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, options) ?: return null
                var working: Bitmap = decoded
                if (crop != null) {
                    val bounded = scaleToFit(decoded, CustomSymbolPhotoCrop.SOURCE_MAX_SIZE)
                    if (bounded !== decoded) {
                        decoded.recycle()
                        working = bounded
                    }
                }
                val upright = working.applyExifOrientation(sourceFile.absolutePath)
                if (upright !== working) working.recycle()
                if (crop != null) {
                    val cropped = upright.cropToSymbolSquare(crop, SYMBOL_IMAGE_MAX_SIZE)
                    if (upright !== cropped) upright.recycle()
                    cropped
                } else {
                    val cropped = upright.cropCenter()
                    val side = minOf(cropped.width, cropped.height, SYMBOL_IMAGE_MAX_SIZE)
                    val scaled = Bitmap.createScaledBitmap(cropped, side, side, true)
                    if (upright !== cropped) upright.recycle()
                    if (cropped !== scaled) cropped.recycle()
                    scaled
                }
            } catch (e: OutOfMemoryError) {
                Log.w(TAG, "Failed to decode the symbol image ${sourceFile.name}: out of memory")
                null
            } catch (e: Exception) {
                Log.w(TAG, "Failed to decode the symbol image ${sourceFile.name}", e)
                null
            }
        }

        private fun sampleSizeFor(
            width: Int,
            height: Int,
        ): Int {
            var sampleSize = 1
            while (width / (sampleSize * 2) >= SYMBOL_IMAGE_MAX_SIZE && height / (sampleSize * 2) >= SYMBOL_IMAGE_MAX_SIZE) {
                sampleSize *= 2
            }
            return sampleSize
        }

        /** The power-of-two sample that brings the longest side of a crop source close to [CustomSymbolPhotoCrop.SOURCE_MAX_SIZE]. */
        private fun cropSampleSizeFor(
            width: Int,
            height: Int,
        ): Int {
            var sampleSize = 1
            while (maxOf(width, height) / (sampleSize * 2) >= CustomSymbolPhotoCrop.SOURCE_MAX_SIZE) {
                sampleSize *= 2
            }
            return sampleSize
        }

        /** Scales [bitmap] down to [maxSize] on its longest side, keeping the aspect ratio, when it is larger. */
        private fun scaleToFit(
            bitmap: Bitmap,
            maxSize: Int,
        ): Bitmap {
            val longest = maxOf(bitmap.width, bitmap.height)
            if (maxSize <= 0 || longest <= maxSize) return bitmap
            val scale = maxSize.toFloat() / longest
            val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, width, height, true)
        }

        /**
         * Copies the photo of [item] into the symbol folder, keeping the sequence in the file name.
         *
         * A target that is already there is written again instead of kept: the name carries the sequence, so a file of
         * that name can be the copy of a picture this device migrated before, and a restore of an older backup replaces
         * the symbols with the photos of that file - the photo is what belongs under the name afterwards, and keeping
         * the old file would show a picture the restored diary never held. Only a run that was interrupted before its
         * rows were written repeats the copy, once per photo.
         */
        private fun copyIntoSymbolDirectory(item: CustomSymbolMigrationItem): CustomSymbolMigrationItem? {
            val source = File(applicationDataDirectory + item.sourceImagePath)
            val target = File(applicationDataDirectory + item.imagePath)
            return try {
                symbolDirectory.mkdirs()
                source.copyTo(target, overwrite = true)
                item
            } catch (e: Exception) {
                Log.w(TAG, "Failed to copy ${item.sourceImagePath} for the custom symbol ${item.sequence}", e)
                null
            }
        }

        /**
         * Removes a file of this folder, and nothing else.
         *
         * The check is on the canonical path, so a stored path that points outside `CustomSymbols/` (a diary photo, a
         * font, anything a damaged row names) is never deleted.
         */
        private fun deleteSymbolFile(imagePath: String) {
            try {
                val file = File(applicationDataDirectory + imagePath).canonicalFile
                val directory = symbolDirectory.canonicalFile
                if (file.parentFile == directory && file.isFile) {
                    if (!file.delete()) Log.w(TAG, "Failed to delete the symbol image ${file.name}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to delete the symbol image $imagePath", e)
            }
        }

        companion object {
            private const val TAG = "CustomSymbolRepository"

            /** The longest side of a stored symbol picture, in pixels. */
            const val SYMBOL_IMAGE_MAX_SIZE = 512

            /**
             * The quality handed to the encoder. PNG is lossless and ignores it, so it is the highest value: the
             * transparency of the picture is kept whatever the size of the icon.
             */
            const val SYMBOL_IMAGE_QUALITY = 100
        }
    }
