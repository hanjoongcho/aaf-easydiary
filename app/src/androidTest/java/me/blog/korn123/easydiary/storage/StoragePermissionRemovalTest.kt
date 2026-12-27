package me.blog.korn123.easydiary.storage

import android.Manifest
import android.content.Context
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import me.blog.korn123.easydiary.activities.PostcardActivity
import me.blog.korn123.easydiary.extensions.checkPermission
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.getPermissionString
import me.blog.korn123.easydiary.extensions.getUriForFile
import me.blog.korn123.easydiary.extensions.hasPermission
import me.blog.korn123.easydiary.helper.BACKUP_DB_DIRECTORY
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.DIARY_POSTCARD_DIRECTORY
import me.blog.korn123.easydiary.helper.PERMISSION_ACCESS_FINE_LOCATION
import me.blog.korn123.easydiary.helper.USER_CUSTOM_FONTS_DIRECTORY
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Emulator checks for issue #334, which stopped asking for the storage permission.
 *
 * Everything asserted here is visible from inside the app process, so no system app, account or picker is needed and
 * the same class runs on an API 26 emulator and on API 33+. The flows that need another app - the system photo picker
 * on API <= 32, a SAF folder, the Drive backup, the share sheet - stay in the manual part of the PR checklist.
 */
@RunWith(AndroidJUnit4::class)
class StoragePermissionRemovalTest {
    private lateinit var context: Context
    private val temporaryFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.config.updatePreference = false
    }

    @After
    fun tearDown() {
        temporaryFiles.forEach { file -> file.delete() }
    }

    /**
     * The manifest no longer declares the storage permission, so a device can never grant it again. The check reads the
     * permissions of the installed APK, i.e. after the manifest merge, which is what the platform itself sees.
     */
    @Test
    fun manifest_doesNotRequestStoragePermissions() {
        val requestedPermissions = requestedPermissions()

        assertTrue(
            "The requested-permission list must be readable, otherwise this test proves nothing: $requestedPermissions",
            requestedPermissions.contains(Manifest.permission.INTERNET)
        )
        assertFalse(
            "READ_EXTERNAL_STORAGE must not be requested anymore: $requestedPermissions",
            requestedPermissions.contains(Manifest.permission.READ_EXTERNAL_STORAGE)
        )
        assertFalse(
            "WRITE_EXTERNAL_STORAGE must not be requested anymore: $requestedPermissions",
            requestedPermissions.contains(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        )
    }

    /**
     * The postcard JPEG, the attached photo and the camera capture file are all written under
     * `dataDir/AAFactory/EasyDiary`, which the `<files-path>` entries of `provider_paths.xml` reach through their
     * `../` prefix. This is the root the removed `<external-path>` used to cover as well.
     */
    @Test
    fun fileProvider_servesPostcardFileInsideAppDataDirectory() {
        assertProviderServesFile(File(appDataDirectory() + DIARY_POSTCARD_DIRECTORY))
    }

    @Test
    fun fileProvider_servesAttachedPhotoFileInsideAppDataDirectory() {
        assertProviderServesFile(File(appDataDirectory() + DIARY_PHOTO_DIRECTORY))
    }

    /** The sketchpad hands its PNG to the editor from `cacheDir/sketchpad/`, covered by the `<cache-path>` entry. */
    @Test
    fun fileProvider_servesSketchpadFileInCacheDirectory() {
        assertProviderServesFile(File(context.cacheDir, "sketchpad"))
    }

    /**
     * With the `<external-path>` root gone, shared storage is no longer shared through the provider at all. The probe
     * file is never created: [me.blog.korn123.easydiary.extensions.getUriForFile] resolves the configured roots before
     * it touches the file, so asking for a URI is enough to see the root is missing.
     */
    @Test
    fun fileProvider_hasNoRootForSharedStorage() {
        val sharedStorageFile =
            File(
                Environment.getExternalStorageDirectory(),
                "AAFactory/EasyDiary/Postcards/${UUID.randomUUID()}.jpg",
            )

        try {
            val uri = context.getUriForFile(sharedStorageFile)
            fail("Shared storage must not be shared through FileProvider anymore, but it returned $uri")
        } catch (expected: IllegalArgumentException) {
            assertFalse("The probe file must not exist on shared storage", sharedStorageFile.exists())
        }
    }

    /**
     * `initWorkingDirectory()` is the call the app makes on start-up. Without the storage permission it must still be
     * able to create the photo, postcard, font and local database backup directories inside `dataDir`, and to write,
     * read and delete a file in each of them.
     */
    @Test
    fun appDataDirectories_areCreatedAndWritableWithoutStoragePermission() {
        EasyDiaryUtils.initWorkingDirectory(context)

        val dataDirectory = File(appDataDirectory())
        assertTrue(
            "The app data directory must be the private one of the app: ${dataDirectory.absolutePath}",
            dataDirectory.canonicalPath.startsWith("/data/")
        )

        listOf(
            DIARY_POSTCARD_DIRECTORY,
            DIARY_PHOTO_DIRECTORY,
            USER_CUSTOM_FONTS_DIRECTORY,
            BACKUP_DB_DIRECTORY,
        ).forEach { directorySuffix ->
            val directory = File(appDataDirectory() + directorySuffix)
            assertTrue("$directorySuffix must be created by initWorkingDirectory()", directory.isDirectory)
            assertTrue(
                "$directorySuffix must stay inside the app data directory: ${directory.canonicalPath}",
                directory.canonicalPath.startsWith(dataDirectory.canonicalPath + File.separator)
            )

            val probeFile = File(directory, "storage-permission-probe-${UUID.randomUUID()}.txt")
            temporaryFiles += probeFile
            val contents = "written without READ_EXTERNAL_STORAGE"
            FileOutputStream(probeFile).use { output -> output.write(contents.toByteArray()) }
            assertEquals("$directorySuffix must be readable back", contents, probeFile.readText())
            assertTrue("$directorySuffix must allow deleting the file again", probeFile.delete())
        }
    }

    /**
     * The permission helpers stay in place for the location and notification flows. `checkPermission()` used to answer
     * `true` without asking for the storage array on API 33+; it is now a plain per-permission check, so it has to agree
     * with [ContextCompat.checkSelfPermission] for every permission the app still asks for.
     */
    @Test
    fun checkPermissionHelper_keepsWorkingForLocationAndNotifications() {
        val requestedPermissions = requestedPermissions()
        val runtimePermissions =
            listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        runtimePermissions.forEach { permission ->
            assertTrue(
                "$permission must still be declared in the manifest: $requestedPermissions",
                requestedPermissions.contains(permission)
            )
            assertEquals(
                "$permission must be reported the way the platform reports it",
                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED,
                context.checkPermission(arrayOf(permission)),
            )
        }

        assertEquals(
            "A multi-permission array must only pass when every permission is granted",
            runtimePermissions.all { permission ->
                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            },
            context.checkPermission(runtimePermissions.toTypedArray()),
        )

        assertTrue(
            "A normal permission that is granted at install time must still pass the helper",
            context.checkPermission(arrayOf(Manifest.permission.INTERNET)),
        )
        assertEquals(
            "The location permission id must still map to ACCESS_FINE_LOCATION",
            Manifest.permission.ACCESS_FINE_LOCATION,
            context.getPermissionString(PERMISSION_ACCESS_FINE_LOCATION),
        )
        assertEquals(
            "hasPermission() must agree with checkPermission() for the location permission",
            context.checkPermission(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)),
            context.hasPermission(PERMISSION_ACCESS_FINE_LOCATION),
        )
    }

    /**
     * `PostcardActivity` lost both permission gates on `Save` and `Share`. It is launched without a diary sequence on
     * purpose: the screen finishes its own setup and finds no diary to draw, so nothing waits on a database row, and the
     * test only has to see the screen come up without a permission request.
     */
    @Test
    fun postcardActivity_startsWithoutStoragePermission() {
        val scenario = ActivityScenario.launch(PostcardActivity::class.java)
        try {
            assertEquals("PostcardActivity must be resumed", Lifecycle.State.RESUMED, scenario.state)
            scenario.onActivity { activity ->
                assertFalse("PostcardActivity must not finish while opening", activity.isFinishing)
                assertFalse("PostcardActivity must not be destroyed while opening", activity.isDestroyed)
            }
        } finally {
            scenario.close()
        }
    }

    /**
     * Writes a probe file into [directory], asks the provider for its URI exactly like the app does and reads the bytes
     * back through the content resolver. The file is deleted again, and the directory itself is left alone because it
     * is one the app uses anyway.
     */
    private fun assertProviderServesFile(directory: File) {
        assertTrue("$directory must exist or be creatable", directory.isDirectory || directory.mkdirs())

        val probeFile = File(directory, "storage-permission-probe-${UUID.randomUUID()}.bin")
        temporaryFiles += probeFile
        val contents = "FileProvider probe ${UUID.randomUUID()}"
        FileOutputStream(probeFile).use { output -> output.write(contents.toByteArray()) }

        val uri: Uri = context.getUriForFile(probeFile)
        assertEquals(
            "The provider URI must carry the authority of the app provider",
            "${context.packageName}.provider",
            uri.authority,
        )

        val readBack =
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.readBytes().toString(Charsets.UTF_8)
            }
        assertNotNull("The provider must open $uri for reading", readBack)
        assertEquals("The bytes read through $uri must be the written ones", contents, readBack)
        assertTrue("The probe file must be deleted again", probeFile.delete())
    }

    private fun appDataDirectory(): String = EasyDiaryUtils.getApplicationDataDirectory(context)

    // `getPackageInfo(String, int flag)` is deprecated from API 33, which takes PackageInfoFlags instead; the test
    // module still runs on API levels below 33, where only this signature exists.
    @Suppress("DEPRECATION")
    private fun requestedPermissions(): List<String> {
        val packageInfo =
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_PERMISSIONS,
            )
        return packageInfo.requestedPermissions?.toList().orEmpty()
    }
}
