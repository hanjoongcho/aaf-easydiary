package me.blog.korn123.easydiary.activities

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke test of the main screen.
 *
 * It used to type into `R.id.query`, the search field of the XML layout around 2017. That view no longer exists - the
 * search field of the main screen is the Compose one in the bottom sheet - so the class stopped compiling and the whole
 * `androidTest` source set went with it. What is left checks the part that is still worth checking without Espresso
 * timing: the main screen comes up and stays open.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class DiaryMainActivityTest {

    @Test
    fun mainScreen_startsAndStaysOpen() {
        val scenario = ActivityScenario.launch(DiaryMainActivity::class.java)
        try {
            assertEquals("DiaryMainActivity must be resumed", Lifecycle.State.RESUMED, scenario.state)
            scenario.onActivity { activity ->
                assertFalse("DiaryMainActivity must not finish while opening", activity.isFinishing)
                assertFalse("DiaryMainActivity must not be destroyed while opening", activity.isDestroyed)
            }
        } finally {
            scenario.close()
        }
    }
}
