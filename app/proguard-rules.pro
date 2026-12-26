#noinspection ShrinkerUnresolvedReference

# --- App package: narrow keep rules (issue #549, phase 1) ---------------------------------
# Only the places where R8 shrinking, optimization or obfuscation would break code that reads names at
# runtime are kept. Manifest components, custom views named in layout XML and WorkManager Workers are
# covered by the rules AGP, AAPT2 and the libraries bring themselves; Room keeps its generated
# RoomDatabase subclasses through room-runtime's consumer rule. Library keep rules further down this
# file are left for phase 2.

# Gson / JSON serialization (the code base has no @SerializedName, so field names are the JSON keys).
# Written and read by generateRoomDataMap / importRoomData (extensions/Context.kt), the settings backup
# (Config.customSymbolPaths, Context.preferenceToJsonString / jsonStringToPreference), the dev JSON export
# (BaseDevActivity.performJsonExport) and CustomSymbolBackup.plan.
-keep class me.blog.korn123.easydiary.domain.model.Diary { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.PhotoUri { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.Location { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.Tag { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.DiaryTagLink { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.Alarm { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.DDay { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.ActionLog { <fields>; }
-keep class me.blog.korn123.easydiary.domain.model.CustomSymbol { <fields>; }

# Retrofit + Gson request/response DTOs of the `lab` flavor only (api/services/GitHubRepos.kt, extensions/ActivityLab.kt).
-keep class me.blog.korn123.easydiary.api.models.** { <fields>; }

# Enums whose constant names are persisted as strings and looked up again by name.
# ActionLogKey: Room column action_logs.key (data/local/mapper/RoomMapper.kt:224) and the ACTION_LOG section
#   of the database export JSON, read back with ActionLogKey.fromString (enums/ActionLogKey.kt:13).
# DateTimeFormat: SharedPreferences setting_datetime_format, read with DateTimeFormat.valueOf
#   (extensions/Context.kt:2878).
# TimeFormatMode: SharedPreferences setting_time_format, read with TimeFormatMode.fromName
#   (extensions/Context.kt:2880).
-keep enum me.blog.korn123.easydiary.enums.ActionLogKey { *; }
-keep enum me.blog.korn123.easydiary.enums.DateTimeFormat { *; }
-keep enum me.blog.korn123.easydiary.enums.TimeFormatMode { *; }

# Enums whose name is written into saved instance state and read back after process death or an app update.
# DiaryMode: putSerializable / getSerializable (activities/DiaryMainActivity.kt:473, 771).
# WeightChartMode: mode.name string (activities/DashboardActivity.kt:225, 331; fragments/WeightLineChartFragment.kt:105, 113).
-keep enum me.blog.korn123.easydiary.enums.DiaryMode { *; }
-keep enum me.blog.korn123.easydiary.domain.model.WeightChartMode { *; }

-dontwarn me.blog.korn123.easydiary.**

# Guava is not declared directly any more; it still arrives through google-http-client,
# which the Drive/Calendar REST clients use.
-keep class com.google.common.** { *; }
-dontwarn com.google.common.**

-keep class com.google.api.** { *; }
-dontwarn com.google.api.**

# For BannerViewPager
-keep class androidx.recyclerview.widget.**{*;}
-keep class androidx.viewpager2.widget.**{*;}

-keepattributes Signature
-keepattributes Annotation

# OkHttp/Okio come with Retrofit, which only the `lab` flavor uses.
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn java.lang.management.**
-dontwarn junit.**

-dontwarn java.awt.**
-dontwarn javax.swing.**
-dontwarn javax.imageio.**

-dontwarn kotlinx.coroutines.flow.**inlined**

# Markwon's image module ships optional SVG/GIF decoders that reference libraries we do not bundle.
-dontwarn com.caverock.androidsvg.SVG
-dontwarn com.caverock.androidsvg.SVGParseException
-dontwarn pl.droidsonroids.gif.GifDrawable

# google-http-client (gmsProd/gmsDev/lab only - the foss flavor does not include it) pulls
# org.apache.httpcomponents:httpclient:4.5.14. Its SSL and auth helpers reference JDK-only
# packages that Android does not ship, so a minified gms/lab build stops with
# "Missing classes detected while running R8":
#   javax.naming.*        (LDAP name parsing in org.apache.http.conn.ssl.DefaultHostnameVerifier)
#   org.ietf.jgss.*        (Kerberos/SPNEGO in org.apache.http.impl.auth.GGSSchemeBase)
#   org.apache.commons.logging.* (httpclient's logging facade; google-http-client excludes
#                          commons-logging from the POM, so the classes are not on the classpath)
# Only the class names are missing - httpclient's own classes are present, so these stay
# dontwarn-only rather than keep rules.
-dontwarn org.apache.http.**
-dontwarn javax.naming.**
-dontwarn org.ietf.jgss.**
-dontwarn org.apache.commons.logging.**

-keep class retrofit2.** { *; }
-dontwarn retrofit2.**

# Keep generic signatures for Gson TypeToken
-keepattributes Signature

# Keep Gson TypeToken
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# App data classes serialized with Gson are kept by exact class name in the app section at the top of this file.
