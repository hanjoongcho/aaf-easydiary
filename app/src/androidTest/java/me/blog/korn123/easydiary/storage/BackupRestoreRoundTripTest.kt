package me.blog.korn123.easydiary.storage

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.runBlocking
import me.blog.korn123.easydiary.data.local.mapper.toDomain
import me.blog.korn123.easydiary.data.local.mapper.toEntity
import me.blog.korn123.easydiary.domain.model.ActionLog
import me.blog.korn123.easydiary.domain.model.Alarm
import me.blog.korn123.easydiary.domain.model.CustomSymbol
import me.blog.korn123.easydiary.domain.model.DDay
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.DiaryTagLink
import me.blog.korn123.easydiary.domain.model.Location
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.enums.ActionLogKey
import me.blog.korn123.easydiary.extensions.diaryRepository
import me.blog.korn123.easydiary.extensions.generateRoomDataMap
import me.blog.korn123.easydiary.helper.SETTING_DATETIME_FORMAT
import me.blog.korn123.easydiary.helper.SETTING_TIME_FORMAT
import me.blog.korn123.easydiary.utils.CustomSymbolBackup
import me.blog.korn123.easydiary.utils.CustomSymbolRestore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Round trip of the database export (TC-SMOKE-06, TC-SMOKE-07, TC-BAK-01, TC-BAK-03, TC-BAK-05, TC-BAK-08).
 *
 * `generateRoomDataMap()` writes the backup JSON and `importRoomData()` reads it back. Both rely on the Gson
 * field names of `Diary`, `PhotoUri`, `Location`, `Tag`, `DiaryTagLink`, `Alarm`, `DDay`, `ActionLog` and
 * `CustomSymbol` (the code base has no `@SerializedName`), which is what the R8 keep rules of PR #562 protect.
 * These tests pin those names and the restore parsing of `importRoomData()` against a real device so a
 * renamed or missing field is caught before it reaches a release build.
 *
 * `importRoomData()` itself is NOT called here: it replaces the whole database (and cancels and reschedules
 * alarms) of the device it runs on, which is the user's own data. The tests only read with
 * `generateRoomDataMap()` and run the same JSON steps the import runs, through TypeToken lists of each model.
 */
@RunWith(AndroidJUnit4::class)
class BackupRestoreRoundTripTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
    }

    /** The export of the device carries every section the importer reads, and reading it changes nothing. */
    @Test
    fun generateRoomDataMap_exportsEveryBackupSectionWithoutChangingStoredData() {
        val diariesBefore = runBlocking { context.diaryRepository.getDiariesWithPhotos() }
        val roomDataMap = runBlocking { context.generateRoomDataMap() }
        val diariesAfter = runBlocking { context.diaryRepository.getDiariesWithPhotos() }

        assertEquals(
            "The export must hold exactly the sections importRoomData() reads",
            setOf(
                "PREFERENCE",
                "META",
                "ACTION_LOG",
                "ALARM",
                "D_DAY",
                "DIARY",
                "TAGS",
                "DIARY_TAG_CROSS_REF",
                CustomSymbolBackup.KEY,
            ),
            roomDataMap.keys,
        )
        assertTrue("PREFERENCE must be a map: ${roomDataMap["PREFERENCE"]}", roomDataMap["PREFERENCE"] is Map<*, *>)
        assertTrue("META must be a map: ${roomDataMap["META"]}", roomDataMap["META"] is Map<*, *>)
        assertEquals("Reading the export must not change stored diaries", diariesBefore, diariesAfter)
        assertEquals("DIARY must hold the stored diaries", diariesBefore, roomDataMap["DIARY"])

        val preference = roomDataMap["PREFERENCE"] as Map<*, *>
        assertTrue("PREFERENCE must carry $SETTING_DATETIME_FORMAT", preference.containsKey(SETTING_DATETIME_FORMAT))
        assertTrue("PREFERENCE must carry $SETTING_TIME_FORMAT", preference.containsKey(SETTING_TIME_FORMAT))
    }

    /** Every section of the device's export reads back through the exact steps importRoomData() runs. */
    @Test
    fun onDeviceExport_readsBackThroughTheImportRoomDataJsonSteps() {
        val roomDataMap = runBlocking { context.generateRoomDataMap() }
        val exportedJson = GsonBuilder().setPrettyPrinting().create().toJson(roomDataMap)
        val dataMap: Map<String, Any> =
            Gson().fromJson(
                exportedJson,
                object : TypeToken<Map<String, Any>>() {}.type,
            )

        val gson = Gson()
        val actionLogs: List<ActionLog> =
            gson.fromJson(
                gson.toJson(dataMap["ACTION_LOG"]),
                object : TypeToken<List<ActionLog>>() {}.type,
            )
        val alarms: List<Alarm> =
            gson.fromJson(
                gson.toJson(dataMap["ALARM"]),
                object : TypeToken<List<Alarm>>() {}.type,
            )
        val dDays: List<DDay> =
            gson.fromJson(
                gson.toJson(dataMap["D_DAY"]),
                object : TypeToken<List<DDay>>() {}.type,
            )
        val diaries: List<Diary> =
            gson.fromJson(
                gson.toJson(dataMap["DIARY"]),
                object : TypeToken<List<Diary>>() {}.type,
            )
        val tags: List<Tag> =
            gson.fromJson(
                gson.toJson(dataMap["TAGS"]),
                object : TypeToken<List<Tag>>() {}.type,
            )
        val tagLinks: List<DiaryTagLink> =
            gson.fromJson(
                gson.toJson(dataMap["DIARY_TAG_CROSS_REF"]),
                object : TypeToken<List<DiaryTagLink>>() {}.type,
            )
        val customSymbols: List<CustomSymbol> =
            gson.fromJson(
                gson.toJson(dataMap[CustomSymbolBackup.KEY]),
                object : TypeToken<List<CustomSymbol>>() {}.type,
            )

        assertEquals(roomDataMap["ACTION_LOG"], actionLogs)
        assertEquals(roomDataMap["ALARM"], alarms)
        assertEquals(roomDataMap["D_DAY"], dDays)
        assertEquals(roomDataMap["DIARY"], diaries)
        assertEquals(roomDataMap["TAGS"], tags)
        assertEquals(roomDataMap["DIARY_TAG_CROSS_REF"], tagLinks)
        assertEquals(roomDataMap[CustomSymbolBackup.KEY], customSymbols)
        assertEquals(CustomSymbolRestore.Replace(customSymbols), CustomSymbolBackup.plan(gson, dataMap))
    }

    /** A fixed backup written with the field names of the previous release reads every value back. */
    @Test
    fun legacyBackupFixture_readsEveryFieldOfTheNineModelsByName() {
        val gson = Gson()

        val diaryJson =
            """
            [{
              "diaryId": 42,
              "originDiaryId": 7,
              "currentTimeMillis": 1766700000000,
              "title": "fixture title",
              "contents": "fixture **contents**",
              "dateString": "2025-12-26",
              "symbolSequence": 12,
              "photoUris": [
                {"photoUri": "content://media/external/images/media/1", "mimeType": "image/jpeg"},
                {"photoUri": "", "mimeType": "image/png"}
              ],
              "linkedDiaries": [3, 4],
              "fontName": "NanumPen.ttf",
              "fontSize": 30.5,
              "isAllDay": true,
              "isEncrypt": false,
              "encryptKeyHash": "hash-value",
              "isSelected": false,
              "location": {"address": "Seoul", "latitude": 37.5665, "longitude": 126.978},
              "isHoliday": true,
              "tags": [{"tagId": 2, "name": "travel"}, {"tagId": 5, "name": "work"}]
            }]
            """.trimIndent()
        val diaries: List<Diary> =
            gson.fromJson(diaryJson, object : TypeToken<List<Diary>>() {}.type)
        val expectedDiary =
            Diary(
                diaryId = 42L,
                originDiaryId = 7L,
                currentTimeMillis = 1_766_700_000_000L,
                title = "fixture title",
                contents = "fixture **contents**",
                dateString = "2025-12-26",
                symbolSequence = 12,
                photoUris =
                    listOf(
                        PhotoUri(photoUri = "content://media/external/images/media/1", mimeType = "image/jpeg"),
                        PhotoUri(photoUri = "", mimeType = "image/png"),
                    ),
                linkedDiaries = arrayListOf(3L, 4L),
                fontName = "NanumPen.ttf",
                fontSize = 30.5F,
                isAllDay = true,
                isEncrypt = false,
                encryptKeyHash = "hash-value",
                isSelected = false,
                location = Location(address = "Seoul", latitude = 37.5665, longitude = 126.978),
                isHoliday = true,
                tags = listOf(Tag(tagId = 2L, name = "travel"), Tag(tagId = 5L, name = "work")),
            )
        assertEquals(listOf(expectedDiary), diaries)

        val alarmJson =
            """
            [{
              "alarmId": 3,
              "timeInMinutes": 485,
              "days": 62,
              "isEnabled": true,
              "vibrate": true,
              "soundTitle": "Default",
              "soundUri": "content://settings/system/alarm_alert",
              "label": "Morning",
              "workMode": 4,
              "retryCount": 2,
              "backupFolderUri": "content://com.android.externalstorage.documents/tree/primary%3ABackup",
              "backupFolderName": "Backup",
              "backupPassword": "ks1:sealed",
              "backupFileNameMode": 1,
              "backupRetentionCount": 5
            }]
            """.trimIndent()
        val alarms: List<Alarm> =
            gson.fromJson(alarmJson, object : TypeToken<List<Alarm>>() {}.type)
        assertEquals(
            listOf(
                Alarm(
                    alarmId = 3,
                    timeInMinutes = 485,
                    days = 62,
                    isEnabled = true,
                    vibrate = true,
                    soundTitle = "Default",
                    soundUri = "content://settings/system/alarm_alert",
                    label = "Morning",
                    workMode = 4,
                    retryCount = 2,
                    backupFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ABackup",
                    backupFolderName = "Backup",
                    backupPassword = "ks1:sealed",
                    backupFileNameMode = 1,
                    backupRetentionCount = 5,
                ),
            ),
            alarms,
        )

        val dDayJson = """[{"id": 8, "targetTimeStamp": 1767225600000, "title": "New Year"}]"""
        val dDays: List<DDay> =
            gson.fromJson(dDayJson, object : TypeToken<List<DDay>>() {}.type)
        assertEquals(listOf(DDay(id = 8, targetTimeStamp = 1_767_225_600_000L, title = "New Year")), dDays)

        val actionLogJson =
            """
            [{
              "id": 11,
              "className": "DiaryMainActivity",
              "signature": "onCreate",
              "key": "WARN",
              "value": "log value"
            }]
            """.trimIndent()
        val actionLogs: List<ActionLog> =
            gson.fromJson(actionLogJson, object : TypeToken<List<ActionLog>>() {}.type)
        assertEquals(
            listOf(
                ActionLog(
                    id = 11,
                    className = "DiaryMainActivity",
                    signature = "onCreate",
                    key = ActionLogKey.WARN,
                    value = "log value",
                ),
            ),
            actionLogs,
        )

        val customSymbolJson =
            """
            [{
              "sequence": 10001,
              "category": "weather",
              "description": "sunny day",
              "imagePath": "AAFactory/EasyDiary/CustomSymbols/10001-abc.jpg",
              "createdAt": 1766000000000
            }]
            """.trimIndent()
        val customSymbols: List<CustomSymbol> =
            gson.fromJson(customSymbolJson, object : TypeToken<List<CustomSymbol>>() {}.type)
        assertEquals(
            listOf(
                CustomSymbol(
                    sequence = 10001,
                    category = "weather",
                    description = "sunny day",
                    imagePath = "AAFactory/EasyDiary/CustomSymbols/10001-abc.jpg",
                    createdAt = 1_766_000_000_000L,
                ),
            ),
            customSymbols,
        )

        val tags: List<Tag> =
            gson.fromJson("""[{"tagId": 2, "name": "travel"}]""", object : TypeToken<List<Tag>>() {}.type)
        assertEquals(listOf(Tag(tagId = 2L, name = "travel")), tags)

        val tagLinks: List<DiaryTagLink> =
            gson.fromJson("""[{"diaryId": 42, "tagId": 2}]""", object : TypeToken<List<DiaryTagLink>>() {}.type)
        assertEquals(listOf(DiaryTagLink(diaryId = 42L, tagId = 2L)), tagLinks)
    }

    /** Every field of the nine models survives export and the import parsing. */
    @Test
    fun modelObjects_roundTripThroughTheExportAndImportJsonFormat() {
        val diary =
            Diary(
                diaryId = 9L,
                originDiaryId = 0L,
                currentTimeMillis = 1_766_700_000_000L,
                title = "Round trip title",
                contents = "Round trip contents",
                dateString = "2026-01-02",
                symbolSequence = 12,
                photoUris =
                    listOf(
                        PhotoUri(photoUri = "content://media/external/images/media/9", mimeType = "image/jpeg"),
                        PhotoUri(photoUri = "", mimeType = "image/png"),
                    ),
                linkedDiaries = arrayListOf(3L, 4L),
                fontName = "NanumPen.ttf",
                fontSize = 28.5F,
                isAllDay = true,
                isEncrypt = true,
                encryptKeyHash = "encrypt-hash",
                isSelected = true,
                location = Location(address = "Seoul", latitude = 37.5665, longitude = 126.978),
                isHoliday = true,
                tags = listOf(Tag(tagId = 2L, name = "travel"), Tag(tagId = 5L, name = "work")),
            )
        val alarms =
            listOf(
                Alarm(
                    alarmId = 3,
                    timeInMinutes = 485,
                    days = 62,
                    isEnabled = true,
                    vibrate = true,
                    soundTitle = "Default",
                    soundUri = "content://settings/system/alarm_alert",
                    label = "Morning",
                    workMode = 4,
                    retryCount = 2,
                    backupFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ABackup",
                    backupFolderName = "Backup",
                    backupPassword = "ks1:sealed",
                    backupFileNameMode = 1,
                    backupRetentionCount = 5,
                ),
            )
        val dDays = listOf(DDay(id = 8, targetTimeStamp = 1_767_225_600_000L, title = "New Year"))
        val actionLogs =
            listOf(
                ActionLog(id = 11, className = "DiaryMainActivity", signature = "onCreate", key = ActionLogKey.WARN, value = "log value"),
            )
        val tags = listOf(Tag(tagId = 2L, name = "travel"), Tag(tagId = 5L, name = "work"))
        val tagLinks = listOf(DiaryTagLink(diaryId = 9L, tagId = 2L), DiaryTagLink(diaryId = 9L, tagId = 5L))
        val customSymbols =
            listOf(
                CustomSymbol(
                    sequence = 10001,
                    category = "weather",
                    description = "sunny day",
                    imagePath = "AAFactory/EasyDiary/CustomSymbols/10001-abc.jpg",
                    createdAt = 1_766_000_000_000L,
                ),
            )

        val exportedJson =
            GsonBuilder().setPrettyPrinting().create().toJson(
                mapOf(
                    "ACTION_LOG" to actionLogs,
                    "ALARM" to alarms,
                    "D_DAY" to dDays,
                    "DIARY" to listOf(diary),
                    "TAGS" to tags,
                    "DIARY_TAG_CROSS_REF" to tagLinks,
                    CustomSymbolBackup.KEY to customSymbols,
                ),
            )
        val dataMap: Map<String, Any> =
            Gson().fromJson(exportedJson, object : TypeToken<Map<String, Any>>() {}.type)

        val gson = Gson()
        val restoredDiaries: List<Diary> =
            gson.fromJson(gson.toJson(dataMap["DIARY"]), object : TypeToken<List<Diary>>() {}.type)
        val restoredAlarms: List<Alarm> =
            gson.fromJson(gson.toJson(dataMap["ALARM"]), object : TypeToken<List<Alarm>>() {}.type)
        val restoredDDays: List<DDay> =
            gson.fromJson(gson.toJson(dataMap["D_DAY"]), object : TypeToken<List<DDay>>() {}.type)
        val restoredActionLogs: List<ActionLog> =
            gson.fromJson(gson.toJson(dataMap["ACTION_LOG"]), object : TypeToken<List<ActionLog>>() {}.type)
        val restoredTags: List<Tag> =
            gson.fromJson(gson.toJson(dataMap["TAGS"]), object : TypeToken<List<Tag>>() {}.type)
        val restoredTagLinks: List<DiaryTagLink> =
            gson.fromJson(gson.toJson(dataMap["DIARY_TAG_CROSS_REF"]), object : TypeToken<List<DiaryTagLink>>() {}.type)
        val restoredSymbols: List<CustomSymbol> =
            gson.fromJson(gson.toJson(dataMap[CustomSymbolBackup.KEY]), object : TypeToken<List<CustomSymbol>>() {}.type)

        assertEquals(listOf(diary), restoredDiaries)
        assertEquals(alarms, restoredAlarms)
        assertEquals(dDays, restoredDDays)
        assertEquals(actionLogs, restoredActionLogs)
        assertEquals(tags, restoredTags)
        assertEquals(tagLinks, restoredTagLinks)
        assertEquals(customSymbols, restoredSymbols)
        assertEquals(CustomSymbolRestore.Replace(customSymbols), CustomSymbolBackup.plan(gson, dataMap))
    }

    /** The Room entity mappers keep every field of the nine models, ActionLogKey included. */
    @Test
    fun modelMappers_preserveFieldsThroughRoomEntities() {
        val diary =
            Diary(
                diaryId = 9L,
                originDiaryId = 0L,
                currentTimeMillis = 1_766_700_000_000L,
                title = "Mapper title",
                contents = "Mapper contents",
                dateString = "2026-01-02",
                symbolSequence = 12,
                photoUris =
                    listOf(
                        PhotoUri(photoUri = "content://media/external/images/media/9", mimeType = "image/jpeg"),
                        PhotoUri(photoUri = "", mimeType = "image/png"),
                    ),
                linkedDiaries = arrayListOf(3L, 4L),
                fontName = "NanumPen.ttf",
                fontSize = 28.5F,
                isAllDay = true,
                isEncrypt = true,
                encryptKeyHash = "encrypt-hash",
                isSelected = true,
                location = Location(address = "Seoul", latitude = 37.5665, longitude = 126.978),
                isHoliday = true,
                tags = listOf(Tag(tagId = 2L, name = "travel"), Tag(tagId = 5L, name = "work")),
            )
        val restoredDiary =
            diary.toEntity().toDomain(
                photoUris = diary.photoUris.map { photoUri -> photoUri.toEntity(diary.diaryId).toDomain() },
                tags = diary.tags.map { tag -> tag.toEntity().toDomain() },
            )
        assertEquals(diary, restoredDiary)

        val alarm =
            Alarm(
                alarmId = 3,
                timeInMinutes = 485,
                days = 62,
                isEnabled = true,
                vibrate = true,
                soundTitle = "Default",
                soundUri = "content://settings/system/alarm_alert",
                label = "Morning",
                workMode = 4,
                retryCount = 2,
                backupFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ABackup",
                backupFolderName = "Backup",
                backupPassword = "ks1:sealed",
                backupFileNameMode = 1,
                backupRetentionCount = 5,
            )
        assertEquals(alarm, alarm.toEntity().toDomain())

        val dDay = DDay(id = 8, targetTimeStamp = 1_767_225_600_000L, title = "New Year")
        assertEquals(dDay, dDay.toEntity().toDomain())

        ActionLogKey.entries.forEach { key ->
            val actionLog =
                ActionLog(id = 11, className = "DiaryMainActivity", signature = "onCreate", key = key, value = "log value")
            val entity = actionLog.toEntity()
            assertEquals("The room column stores the enum name", key.name, entity.key)
            assertEquals(actionLog, entity.toDomain())
        }

        val customSymbol =
            CustomSymbol(
                sequence = 10001,
                category = "weather",
                description = "sunny day",
                imagePath = "AAFactory/EasyDiary/CustomSymbols/10001-abc.jpg",
                createdAt = 1_766_000_000_000L,
            )
        assertEquals(customSymbol, customSymbol.toEntity().toDomain())

        val tagLink = DiaryTagLink(diaryId = 42L, tagId = 2L)
        assertEquals(tagLink, tagLink.toEntity().toDomain())
    }
}
