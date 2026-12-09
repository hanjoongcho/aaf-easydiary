package me.blog.korn123.easydiary.helper

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.os.Build
import me.blog.korn123.easydiary.R

/**
 * Created by CHO HANJOONG on 2018-01-02.
 *
 * The transitions the app plays when it moves from one activity to another.
 *
 * `Activity.overridePendingTransition` is deprecated from Android 14 (API 34), and its replacement
 * `Activity.overrideActivityTransition` cannot take its place one for one: Android 14 reads the animation of a
 * transition from the activity that is at the top of the task while it plays, and the top one is the activity that
 * opens, not the one that starts it. So the pair of opening animations travels in the launch [ActivityOptions] below,
 * while the closing pair, which still belongs to the activity that closes, goes to `overrideActivityTransition`.
 * Below Android 14 both calls keep `overridePendingTransition`, the only one that platform knows.
 */
class TransitionHelper {
    companion object {
        fun startActivityWithTransition(
            activity: Activity?,
            intent: Intent,
            type: Int = TransitionConstants.DEFAULT,
        ) {
            activity?.run {
                when (type) {
                    TransitionConstants.DEFAULT -> startActivityWithAnimation(intent, android.R.anim.fade_in, android.R.anim.fade_out)
                    TransitionConstants.BOTTOM_TO_TOP -> startActivityWithAnimation(intent, R.anim.slide_in_up, R.anim.stay)
                    else -> startActivity(intent)
                }
            }
        }

        fun finishActivityWithTransition(
            activity: Activity?,
            type: Int = TransitionConstants.DEFAULT,
        ) {
            activity?.run {
                when (type) {
                    TransitionConstants.DEFAULT -> finishWithAnimation(android.R.anim.fade_in, android.R.anim.fade_out)
                    TransitionConstants.TOP_TO_BOTTOM -> finishWithAnimation(R.anim.stay, R.anim.slide_in_down)
                    else -> finish()
                }
            }
        }
    }
}

/**
 * Same as [TransitionHelper.startActivityWithTransition], for a caller that already has the animation pair.
 */
fun Activity.startActivityWithAnimation(
    intent: Intent,
    enterAnim: Int,
    exitAnim: Int,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        startActivity(intent, ActivityOptions.makeCustomAnimation(this, enterAnim, exitAnim).toBundle())
    } else {
        startActivity(intent)
        @Suppress("DEPRECATION")
        overridePendingTransition(enterAnim, exitAnim)
    }
}

/**
 * Same as [TransitionHelper.finishActivityWithTransition], for a caller that already has the animation pair.
 */
fun Activity.finishWithAnimation(
    enterAnim: Int,
    exitAnim: Int,
) {
    finish()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, enterAnim, exitAnim)
    } else {
        @Suppress("DEPRECATION")
        overridePendingTransition(enterAnim, exitAnim)
    }
}
