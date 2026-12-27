package me.blog.korn123.easydiary.testutil

import android.content.SharedPreferences

/**
 * Keeps the original value of one entry of a SharedPreferences file so a test can change a setting and
 * put the exact previous state back in `@After`, including the case where the key was not stored at all.
 *
 * The tests run against the app installed on a real device, where the preferences belong to the user.
 */
internal class PrefGuard(
    private val prefs: SharedPreferences,
    private val key: String,
) {
    private val existed: Boolean = prefs.contains(key)
    private val original: Any? = prefs.all[key]

    @Suppress("UNCHECKED_CAST")
    fun restore() {
        val editor = prefs.edit()
        when {
            !existed -> editor.remove(key)
            original is String -> editor.putString(key, original)
            original is Boolean -> editor.putBoolean(key, original)
            original is Int -> editor.putInt(key, original)
            original is Long -> editor.putLong(key, original)
            original is Float -> editor.putFloat(key, original)
            original is Set<*> -> editor.putStringSet(key, original as Set<String>)
            else -> editor.remove(key)
        }
        editor.commit()
    }
}
