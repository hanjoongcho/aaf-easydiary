package me.blog.korn123.easydiary.activities

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.diaryRepository
import me.blog.korn123.easydiary.extensions.getSharedPrefs
import me.blog.korn123.easydiary.helper.AAF_PIN_LOCK_PAUSE_MILLIS
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import me.blog.korn123.easydiary.helper.PREVIOUS_ACTIVITY
import me.blog.korn123.easydiary.helper.SETTING_LOCATION_INFO
import me.blog.korn123.easydiary.testutil.PrefGuard
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import kotlin.math.abs

/**
 * Diary write/edit smoke and the leave confirmation dialog (TC-SMOKE-03, TC-SMOKE-04, TC-EDIT-01, TC-EDIT-02,
 * TC-EDIT-03, TC-EDIT-04, TC-DRAFT-01, TC-DRAFT-03).
 *
 * The activities are started on the installed app, so the database belongs to the user. Every entry a test
 * creates uses a unique title and is deleted again in [tearDown]; drafts written while the editor pauses are
 * deleted for the test titles. The location lookup of the editor is switched off for the duration of the test
 * (and put back afterwards) so saving does not wait on a geocoder.
 *
 * A test that opens the new diary writer is skipped when the user still has an unsaved draft for a new diary:
 * the writer would offer that draft, and the test must not overwrite or discard the user's draft.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class DiaryCrudTest {
    private lateinit var context: Context
    private lateinit var locationPref: PrefGuard
    private lateinit var previousActivityPref: PrefGuard
    private lateinit var lockPausePref: PrefGuard
    private var userNewDiaryDraft: Diary? = null
    private val createdDiaryIds = mutableListOf<Long>()
    private val uniqueTitle = "ANDROIDTEST-DIARY-${UUID.randomUUID()}"
    private val uniqueContents = "androidTest diary body ${UUID.randomUUID()}"

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        locationPref = PrefGuard(context.getSharedPrefs(), SETTING_LOCATION_INFO)
        previousActivityPref = PrefGuard(PreferenceManager.getDefaultSharedPreferences(context), PREVIOUS_ACTIVITY)
        lockPausePref = PrefGuard(context.getSharedPreferences(LOCK_PREFS_NAME, Context.MODE_PRIVATE), AAF_PIN_LOCK_PAUSE_MILLIS)
        context.config.enableLocationInfo = false
        userNewDiaryDraft =
            runBlocking { context.diaryRepository.getDiariesWithPhotos() }
                .firstOrNull { diary -> diary.originDiaryId == DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY }
    }

    @After
    fun tearDown() {
        // Let a draft write the closing editor dispatched on the application scope land before it is removed.
        Thread.sleep(300)
        deleteTestLeftovers()
        Thread.sleep(200)
        deleteTestLeftovers()
        if (this::locationPref.isInitialized) locationPref.restore()
        if (this::previousActivityPref.isInitialized) previousActivityPref.restore()
        if (this::lockPausePref.isInitialized) lockPausePref.restore()
    }

    /**
     * Removes what a test wrote under [uniqueTitle], including a diary or draft a test left behind after
     * failing before it could record the id, and the new-diary draft the DiaryWritingActivity tests leave.
     */
    private fun deleteTestLeftovers() {
        val leftover = diariesWithTitle(uniqueTitle)
        runBlocking {
            if (userNewDiaryDraft == null) {
                context.diaryRepository.deleteTemporaryDiaryByOriginId(DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY)
            }
            createdDiaryIds.toList().forEach { diaryId ->
                context.diaryRepository.deleteTemporaryDiaryByOriginId(diaryId)
                context.diaryRepository.deleteDiaryById(diaryId)
            }
            leftover.forEach { diary ->
                if (diary.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT) {
                    context.diaryRepository.deleteDiaryById(diary.diaryId)
                } else if (userNewDiaryDraft == null || diary.originDiaryId != DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY) {
                    context.diaryRepository.deleteTemporaryDiaryByOriginId(diary.originDiaryId)
                }
            }
        }
    }

    @Test
    fun leaveDialog_showsMessageAndThreeButtons_cancelStaysInEditor() {
        assumeNoUserNewDiaryDraft()
        val scenario = ActivityScenario.launch(DiaryWritingActivity::class.java)
        try {
            waitUntil(description = "the writing editor fields") {
                editTextValue(scenario, R.id.diaryTitle) != null
            }
            replaceEditorText(scenario, R.id.diaryTitle, uniqueTitle)
            replaceEditorText(scenario, R.id.diaryContents, uniqueContents)

            openLeaveDialog(scenario)

            waitForDialogText(R.string.back_pressed_confirm)
            waitForDialogText(R.string.save)
            waitForDialogText(R.string.cancel)
            waitForDialogText(R.string.dont_save)
            assertDialogButtonOrderWhenDrawnInOneRow()

            clickDialogButton(R.string.cancel)

            assertEquals("Cancel must keep the editor resumed", Lifecycle.State.RESUMED, scenario.state)
            scenario.onActivity { activity -> assertFalse("Cancel must keep the editor open", activity.isFinishing) }
            assertEquals(uniqueTitle, editTextValue(scenario, R.id.diaryTitle))
            assertEquals(uniqueContents, editTextValue(scenario, R.id.diaryContents))

            // Empty the editor again so leaving it does not store the test text as a draft.
            replaceEditorText(scenario, R.id.diaryTitle, "")
            replaceEditorText(scenario, R.id.diaryContents, "")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun leaveDialog_dontSave_finishesWithoutDiaryAndOffersDraftNextTime() {
        assumeNoUserNewDiaryDraft()
        val scenario = ActivityScenario.launch(DiaryWritingActivity::class.java)
        try {
            waitUntil(description = "the writing editor fields") {
                editTextValue(scenario, R.id.diaryTitle) != null
            }
            replaceEditorText(scenario, R.id.diaryTitle, uniqueTitle)
            replaceEditorText(scenario, R.id.diaryContents, uniqueContents)

            openLeaveDialog(scenario)
            clickDialogButton(R.string.dont_save)

            waitUntil(description = "the editor to finish after Don't save") {
                isEditorFinished(scenario)
            }
        } finally {
            scenario.close()
        }

        waitUntil(description = "the draft written when the editor paused") {
            diariesWithTitle(uniqueTitle).any { diary ->
                diary.originDiaryId == DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY
            }
        }
        val stored = diariesWithTitle(uniqueTitle)
        assertTrue(
            "Don't save must not store the entry as a diary",
            stored.none { diary -> diary.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT },
        )
        val draft = stored.first { diary -> diary.originDiaryId == DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY }
        assertEquals(uniqueContents, draft.contents)
    }

    @Test
    fun leaveDialog_save_storesDiaryAndClearsDraft() {
        assumeNoUserNewDiaryDraft()
        val scenario = ActivityScenario.launch(DiaryWritingActivity::class.java)
        try {
            waitUntil(description = "the writing editor fields") {
                editTextValue(scenario, R.id.diaryTitle) != null
            }
            replaceEditorText(scenario, R.id.diaryTitle, uniqueTitle)
            replaceEditorText(scenario, R.id.diaryContents, uniqueContents)

            openLeaveDialog(scenario)
            clickDialogButton(R.string.save)

            waitUntil(timeoutMillis = 15_000, description = "the editor to finish after Save") {
                isEditorFinished(scenario)
            }
        } finally {
            scenario.close()
        }

        waitUntil(description = "the diary saved by the Save button") {
            diariesWithTitle(uniqueTitle).any { diary ->
                diary.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT
            }
        }
        val saved = diariesWithTitle(uniqueTitle).first { diary ->
            diary.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT
        }
        createdDiaryIds += saved.diaryId
        assertTrue("A saved diary must have a positive sequence: ${saved.diaryId}", saved.diaryId > 0L)
        assertEquals(uniqueTitle, saved.title)
        assertEquals(uniqueContents, saved.contents)

        waitUntil(description = "the draft to be cleared after Save") {
            diariesWithTitle(uniqueTitle).none { diary ->
                diary.originDiaryId == DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY
            }
        }
    }

    @Test
    fun leaveDialog_saveWithEmptyContents_staysInEditor() {
        assumeNoUserNewDiaryDraft()
        val scenario = ActivityScenario.launch(DiaryWritingActivity::class.java)
        try {
            waitUntil(description = "the writing editor fields") {
                editTextValue(scenario, R.id.diaryTitle) != null
            }
            replaceEditorText(scenario, R.id.diaryTitle, uniqueTitle)
            replaceEditorText(scenario, R.id.diaryContents, "")

            openLeaveDialog(scenario)
            clickDialogButton(R.string.save)
            Thread.sleep(500)

            scenario.onActivity { activity -> assertFalse("Empty contents must keep the editor open", activity.isFinishing) }
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            assertTrue(
                "An empty body must not be stored as a diary",
                diariesWithTitle(uniqueTitle).none { diary ->
                    diary.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT
                },
            )
            replaceEditorText(scenario, R.id.diaryTitle, "")
        } finally {
            scenario.close()
        }
    }

    @Test
    fun draftRecoveryDialog_afterDontSave_offersDraftAndCancelDiscardsIt() {
        assumeNoUserNewDiaryDraft()
        val firstScenario = ActivityScenario.launch(DiaryWritingActivity::class.java)
        try {
            waitUntil(description = "the writing editor fields") {
                editTextValue(firstScenario, R.id.diaryTitle) != null
            }
            replaceEditorText(firstScenario, R.id.diaryTitle, uniqueTitle)
            replaceEditorText(firstScenario, R.id.diaryContents, uniqueContents)

            openLeaveDialog(firstScenario)
            clickDialogButton(R.string.dont_save)
            waitUntil(description = "the editor to finish after Don't save") {
                isEditorFinished(firstScenario)
            }
        } finally {
            firstScenario.close()
        }
        waitUntil(description = "the draft written when the editor paused") {
            diariesWithTitle(uniqueTitle).any { diary ->
                diary.originDiaryId == DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY
            }
        }

        val secondScenario = ActivityScenario.launch(DiaryWritingActivity::class.java)
        try {
            waitForDialogText(R.string.load_auto_save_diary_title, timeoutMillis = 15_000)
            waitForDialogText(R.string.load_auto_save_diary_description)

            clickDialogButton(R.string.cancel)

            waitUntil(description = "the discarded draft to be deleted") {
                diariesWithTitle(uniqueTitle).none { diary ->
                    diary.originDiaryId == DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY
                }
            }
        } finally {
            secondScenario.close()
        }
    }

    @Test
    fun editingActivity_editAndSave_storesTheEditedEntry() {
        val originalContents = "androidTest edit original ${UUID.randomUUID()}"
        val diaryId =
            runBlocking {
                context.diaryRepository.addDiary(
                    Diary(
                        title = uniqueTitle,
                        contents = originalContents,
                        currentTimeMillis = System.currentTimeMillis() - 60_000L,
                    ),
                )
            }
        createdDiaryIds += diaryId

        val editedTitle = "$uniqueTitle-edited"
        val editedContents = "androidTest edit body ${UUID.randomUUID()}"
        val intent =
            Intent(context, DiaryEditingActivity::class.java).apply {
                putExtra(DIARY_SEQUENCE, diaryId)
            }
        val scenario = ActivityScenario.launch<DiaryEditingActivity>(intent)
        try {
            waitUntil(timeoutMillis = 15_000, description = "the editor to load the stored diary") {
                editTextValue(scenario, R.id.diaryTitle) == uniqueTitle
            }
            replaceEditorText(scenario, R.id.diaryTitle, editedTitle)
            replaceEditorText(scenario, R.id.diaryContents, editedContents)

            openLeaveDialog(scenario)
            waitForDialogText(R.string.back_pressed_confirm)
            clickDialogButton(R.string.save)

            waitUntil(timeoutMillis = 15_000, description = "the editor to finish after Save") {
                isEditorFinished(scenario)
            }
        } finally {
            scenario.close()
        }

        waitUntil(description = "the edited diary to be stored") {
            val stored = runBlocking { context.diaryRepository.getDiaryById(diaryId) }
            stored != null && stored.title == editedTitle && stored.contents == editedContents
        }
        val restored =
            runBlocking { context.diaryRepository.getDiaryById(diaryId) }
                ?: throw AssertionError("The edited diary $diaryId was not found")
        assertEquals(editedTitle, restored.title)
        assertEquals(editedContents, restored.contents)
    }

    private fun assumeNoUserNewDiaryDraft() {
        assumeTrue(
            "The user has an unsaved draft for a new diary, which this editor test would overwrite; " +
                "restore or discard that draft and run the test again",
            userNewDiaryDraft == null,
        )
    }

    /** The stored rows with exactly [title], drafts included; read through the repository the list reads. */
    private fun diariesWithTitle(title: String): List<Diary> =
        runBlocking { context.diaryRepository.getDiariesWithPhotos(query = title) }
            .filter { diary -> diary.title == title }

    private fun waitUntil(
        timeoutMillis: Long = 10_000L,
        description: String,
        condition: () -> Boolean,
    ) {
        val deadline = SystemClock.uptimeMillis() + timeoutMillis
        var lastFailure: Throwable? = null
        while (SystemClock.uptimeMillis() < deadline) {
            try {
                if (condition()) return
            } catch (error: Exception) {
                lastFailure = error
            }
            Thread.sleep(100)
        }
        throw AssertionError("Timed out waiting for $description", lastFailure)
    }

    private fun <A : Activity> isEditorFinished(scenario: ActivityScenario<A>): Boolean {
        if (scenario.state == Lifecycle.State.DESTROYED) return true
        var finished = false
        try {
            scenario.onActivity { activity ->
                if (activity.isFinishing || activity.isDestroyed) {
                    finished = true
                }
            }
        } catch (_: Exception) {
            finished = true
        }
        return finished
    }

    private fun <A : Activity> editTextValue(scenario: ActivityScenario<A>, viewId: Int): String? {
        var value: String? = null
        scenario.onActivity { activity ->
            val editText = activity.findViewById<EditText>(viewId)
            value = editText?.text?.toString()
        }
        return value
    }

    private fun <A : Activity> replaceEditorText(scenario: ActivityScenario<A>, viewId: Int, value: String) {
        scenario.onActivity { activity ->
            activity.findViewById<EditText>(viewId)?.setText(value)
        }
    }

    private fun <A : ComponentActivity> openLeaveDialog(scenario: ActivityScenario<A>) {
        scenario.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
    }

    private fun waitForDialogText(textRes: Int, timeoutMillis: Long = 5_000L) {
        waitUntil(timeoutMillis, "the dialog to show \"${context.getString(textRes)}\"") {
            try {
                onView(withText(textRes)).inRoot(isDialog()).check(matches(isDisplayed()))
                true
            } catch (error: RuntimeException) {
                false
            }
        }
    }

    private fun clickDialogButton(textRes: Int) {
        waitForDialogText(textRes)
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(150)
        onView(withText(textRes)).inRoot(isDialog()).perform(click())
    }

    /**
     * The leave dialog passes Save as the neutral button, Cancel as the negative one and Don't save as the
     * positive one, which Android draws left to right. When the buttons are laid out in one row of a
     * left-to-right screen, their order is checked here; a stacked or right-to-left bar is left to the device run.
     */
    private fun assertDialogButtonOrderWhenDrawnInOneRow() {
        val save = dialogButtonBounds(R.string.save)
        val cancel = dialogButtonBounds(R.string.cancel)
        val dontSave = dialogButtonBounds(R.string.dont_save)
        val isLeftToRight = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_LTR
        val inOneRow = abs(save.top - cancel.top) < 8 && abs(save.top - dontSave.top) < 8
        if (isLeftToRight && inOneRow) {
            assertTrue("Save must be left of Cancel: save=$save cancel=$cancel", save.left < cancel.left)
            assertTrue("Cancel must be left of Don't save: cancel=$cancel dontSave=$dontSave", cancel.left < dontSave.left)
        }
    }

    private fun dialogButtonBounds(textRes: Int): Rect {
        val bounds = Rect()
        onView(withText(textRes)).inRoot(isDialog()).check { view, _ ->
            val location = IntArray(2)
            view.getLocationInWindow(location)
            bounds.set(location[0], location[1], location[0] + view.width, location[1] + view.height)
        }
        return bounds
    }

    private companion object {
        /** The lock preferences file of `Config.LOCK_PREFS_NAME`, which `pauseLock()` writes while the editor closes. */
        const val LOCK_PREFS_NAME = "aaf_lock_prefs"
    }
}
