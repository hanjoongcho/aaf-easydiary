package me.blog.korn123.easydiary.enums

/**
 * The launcher icon / theme presets. [aliasSuffix] is the tail of the `<activity-alias>` name the manifest declares for
 * the preset - `.activities.DiaryMainActivity.EasyDiary` and its siblings - which `Context.launcherEntry()` builds the
 * component from and the alias targets the activity carrying that preset's splash theme (issue #441).
 */
enum class Launcher(
    val aliasSuffix: String,
) {
    EASY_DIARY("EasyDiary"),
    DARK("Dark"),
    GREEN("Green"),
    BROWN("Brown"),
    DEBUG("Debug"),
}
