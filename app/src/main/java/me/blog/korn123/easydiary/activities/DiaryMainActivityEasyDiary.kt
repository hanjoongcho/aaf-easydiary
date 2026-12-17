package me.blog.korn123.easydiary.activities

import dagger.hilt.android.AndroidEntryPoint

/**
 * What the `.activities.DiaryMainActivity.EasyDiary` launcher alias targets: [DiaryMainActivity] carrying
 * `@style/SplashScreenTheme.EasyDiary`, so a cold start from that icon opens with the preset's own splash colour
 * (issue #441).
 *
 * The theme cannot sit on the alias itself - an activity-alias takes its `android:theme` from the activity it targets -
 * and the splash background is read from that theme before the app's code runs, so each preset needs an activity of its
 * own to point at. This class holds nothing beyond that manifest entry.
 */
@AndroidEntryPoint
class DiaryMainActivityEasyDiary : DiaryMainActivity()
