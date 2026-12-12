package me.blog.korn123.easydiary.extensions

import android.widget.TextView

val TextView.value: String get() = text.toString().trim()
