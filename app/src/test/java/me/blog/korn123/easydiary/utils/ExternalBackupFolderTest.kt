package me.blog.korn123.easydiary.utils

import me.blog.korn123.easydiary.helper.AlarmConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A timestamped full backup may now keep only the newest archives of its folder, so what a run counts as one of its
 * own archives and which of them it deletes are decided here, on the JVM: the name it writes in each file mode, the
 * names that are one of its timestamped archives and the ones that only look like it (the fixed `easy_diary.zip`, the
 * temporary document of a run in progress, a file the user keeps next to the backups), the order that comes from the
 * timestamp and not from the folder, and the plan that leaves the chosen number behind.
 */
class ExternalBackupFolderTest {
    @Test
    fun archiveFileName_writesTheFixedNameInTheOverwriteMode() {
        assertEquals(
            "easy_diary.zip",
            ExternalBackupFolder.archiveFileName(BASE_NAME, AlarmConstants.BACKUP_FILE_MODE_OVERWRITE, TIMESTAMP),
        )
    }

    @Test
    fun archiveFileName_putsTheTimestampInTheTimestampedMode() {
        assertEquals(
            "easy_diary_20261208_093000.zip",
            ExternalBackupFolder.archiveFileName(BASE_NAME, AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED, TIMESTAMP),
        )
    }

    @Test
    fun timestampedArchiveTimestamp_readsTheTimestampOfAnArchiveOfItsOwn() {
        assertEquals(
            "20261208_093000",
            ExternalBackupFolder.timestampedArchiveTimestamp(BASE_NAME, "easy_diary_20261208_093000.zip"),
        )
    }

    @Test
    fun timestampedArchiveTimestamp_followsTheBaseNameOfTheArchive() {
        assertEquals(
            "20261208_093000",
            ExternalBackupFolder.timestampedArchiveTimestamp("my_diary", "my_diary_20261208_093000.zip"),
        )
        assertNull(
            "The base name is part of the name, so a folder of another backup is not this schedule's",
            ExternalBackupFolder.timestampedArchiveTimestamp("my_diary", "easy_diary_20261208_093000.zip"),
        )
    }

    @Test
    fun timestampedArchiveTimestamp_ignoresNamesThatAreNotAnArchiveOfItsOwn() {
        listOf(
            // The fixed name of the overwrite mode, and the document a run is still writing.
            "easy_diary.zip",
            ".easy_diary.part",
            // A name the app used before the file name was simplified, which a folder may still hold.
            "easy_diary_backup_20261208_093000.zip",
            // The app's own archive with anything added to the name.
            "easy_diary_20261208_093000.zip.tmp",
            "easy_diary_20261208_093000 (1).zip",
            "x_easy_diary_20261208_093000.zip",
            "easy_diary_20261208_093000.zip ",
            "Easy_Diary_20261208_093000.zip",
            // Any other file the user keeps in the folder.
            "notes.txt",
            "easy_diary_20261208_093000.txt",
            "photo.jpg",
        ).forEach { name ->
            assertNull("\"$name\" is not a timestamped archive of the app", ExternalBackupFolder.timestampedArchiveTimestamp(BASE_NAME, name))
        }
    }

    @Test
    fun timestampedArchiveTimestamp_requiresARealDateAndTime() {
        listOf(
            "easy_diary_20261208_0930.zip",
            "easy_diary_20261208_0930000.zip",
            "easy_diary_20261308_093000.zip",
            "easy_diary_20261232_093000.zip",
            "easy_diary_20261208_240000.zip",
            "easy_diary_20261208_096000.zip",
            "easy_diary_20261208_093060.zip",
            "easy_diary_00000000_000000.zip",
        ).forEach { name ->
            assertNull("\"$name\" does not carry a yyyyMMdd_HHmmss the app writes", ExternalBackupFolder.timestampedArchiveTimestamp(BASE_NAME, name))
        }
    }

    @Test
    fun retentionDeletionPlan_keepsEveryArchiveWhenTheCountIsUnlimited() {
        val names = archives(5)

        assertTrue(
            "A schedule that keeps every archive deletes nothing",
            ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, AlarmConstants.BACKUP_RETENTION_UNLIMITED).isEmpty(),
        )
        assertTrue(
            "A count below zero cannot delete anything either",
            ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, -1).isEmpty(),
        )
    }

    @Test
    fun retentionDeletionPlan_deletesNothingWhileTheFolderFits() {
        val names = archives(3)

        assertTrue(ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, 3).isEmpty())
        assertTrue(ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, 5).isEmpty())
        assertTrue(ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, emptyList(), 3).isEmpty())
    }

    @Test
    fun retentionDeletionPlan_deletesTheOldestArchivesFirst() {
        val names = archives(5)

        assertEquals(
            listOf("easy_diary_20261201_093000.zip", "easy_diary_20261202_093000.zip"),
            ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, 3),
        )
    }

    @Test
    fun retentionDeletionPlan_ordersByTheTimestampAndNotByTheList() {
        val names =
            listOf(
                "easy_diary_20261203_093000.zip",
                "easy_diary_20261201_093000.zip",
                "easy_diary_20261202_093000.zip",
            )

        assertEquals(
            "The oldest archive is the one of the earliest timestamp, wherever it sits in the folder listing",
            listOf("easy_diary_20261201_093000.zip"),
            ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, 2),
        )
    }

    @Test
    fun retentionDeletionPlan_countsOnlyTheArchivesAndNeverTheOtherFiles() {
        val names =
            listOf(
                "easy_diary.zip",
                ".easy_diary.part",
                "notes.txt",
                "easy_diary_20261201_093000.zip",
                "easy_diary_20261202_093000.zip",
                "easy_diary_20261203_093000.zip",
            )

        assertEquals(
            "Two archives remain, so the one archive over the count of two goes and no other file is named",
            listOf("easy_diary_20261201_093000.zip"),
            ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, 2),
        )
    }

    @Test
    fun retentionDeletionPlan_keepsTheNewestArchiveWhenTheCountIsOne() {
        val names = archives(4)

        assertEquals(
            listOf(
                "easy_diary_20261201_093000.zip",
                "easy_diary_20261202_093000.zip",
                "easy_diary_20261203_093000.zip",
            ),
            ExternalBackupFolder.retentionDeletionPlan(BASE_NAME, names, 1),
        )
    }

    /** [count] timestamped archive names of consecutive days, oldest first. */
    private fun archives(count: Int): List<String> =
        (1..count).map { day ->
            ExternalBackupFolder.archiveFileName(
                BASE_NAME,
                AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED,
                "2026120${day}_093000",
            )
        }

    private companion object {
        private const val BASE_NAME = "easy_diary"
        private const val TIMESTAMP = "20261208_093000"
    }
}
