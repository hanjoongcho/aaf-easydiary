package me.blog.korn123.easydiary.activities

import dagger.hilt.android.AndroidEntryPoint

/**
 * The launcher entry of the Debug icon: [DiaryMainActivity] under the default `@style/SplashScreenTheme`.
 *
 * The debug icon background is a bitmap with no preset colour of its own, so this entry keeps the splash it had while
 * the launcher entries were `<activity-alias>` elements. It is an activity like the preset entries so that
 * `Context.toggleLauncher()` can switch every launcher entry the same way (issue #441).
 */
@AndroidEntryPoint
class DiaryMainActivityDebug : DiaryMainActivity()
