package me.blog.korn123.easydiary.activities

import dagger.hilt.android.AndroidEntryPoint

/**
 * What the `.activities.DiaryMainActivity.Debug` launcher alias targets: [DiaryMainActivity] under the default
 * `@style/SplashScreenTheme`.
 *
 * The debug icon background is a bitmap with no preset colour of its own, so this entry keeps the splash it has always
 * had. It is an activity like the preset targets so every alias points at an activity of its own, which is where the
 * theme of a launcher entry has to live (issue #441).
 */
@AndroidEntryPoint
class DiaryMainActivityDebug : DiaryMainActivity()
