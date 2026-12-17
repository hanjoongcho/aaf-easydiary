package me.blog.korn123.easydiary.activities

import dagger.hilt.android.AndroidEntryPoint

/**
 * The launcher entry of the EasyDiary preset: [DiaryMainActivity] under `@style/SplashScreenTheme.EasyDiary`, so a
 * cold start from this icon opens with the preset's own splash colour (issue #441).
 *
 * The entries have to be activities rather than `<activity-alias>` elements, because only an activity carries an
 * `android:theme` of its own, and the splash background is read from that theme before the app's code runs.
 */
@AndroidEntryPoint
class DiaryMainActivityEasyDiary : DiaryMainActivity()
