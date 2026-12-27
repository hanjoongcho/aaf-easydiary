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

# Google API client
## 1. 리플렉션·제네릭·중첩 클래스 메타데이터 유지
-keepattributes Signature,RuntimeVisibleAnnotations,AnnotationDefault,InnerClasses,EnclosingMethod

## 2. @Key 어노테이션 및 필드명 유지 (JSON 키 매핑 보존)
-keep class com.google.api.client.util.Key
-keepclassmembers class * {
    @com.google.api.client.util.Key <fields>;
}

## 3. GenericJson 기반 모델(Drive 등) 및 GoogleJsonError 계열 클래스·기본 생성자 유지
-keep class com.google.api.client.json.GenericJson { *; }
-keep class * extends com.google.api.client.json.GenericJson {
    <init>();
}
-keep class com.google.api.client.googleapis.json.** {
    <init>();
    @com.google.api.client.util.Key <fields>;
}

-keepattributes Signature
-keepattributes Annotation

# OkHttp/Okio & Retrofit dontwarns (consumer rules handle keep rules)
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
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
# packages that Android Does not ship, so a minified gms/lab build stops with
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

# Keep Gson TypeToken
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# App data classes serialized with Gson are kept by exact class name in the app section at the top of this file.

# For BannerViewPager 3.5.17 (setScrollDuration -> ReflectLayoutManager / ScrollDurationManger reflection)
# The library swaps the ViewPager2 layout manager by reflection, so R8 must keep the exact names of these
# members. This is a narrow keep instead of the old androidx.recyclerview.widget.** / androidx.viewpager2.widget.** rules.
#   ReflectLayoutManager: RecyclerView$LayoutManager.mRecyclerView,
#     ViewPager2.mLayoutManager / mPageTransformerAdapter / mScrollEventAdapter,
#     PageTransformerAdapter.mLayoutManager, ScrollEventAdapter.mLayoutManager
#   ScrollDurationManger: mParent.getClass().getDeclaredMethod("calculateExtraLayoutSpace", State, int[]).
#     mParent is ViewPager2$LinearLayoutManagerImpl; recyclerview 1.3.1 declares calculateExtraLayoutSpace on
#     LinearLayoutManager (and ViewPager2 overrides it in LinearLayoutManagerImpl), not on RecyclerView$LayoutManager.
-keepclassmembers class androidx.recyclerview.widget.RecyclerView$LayoutManager {
    androidx.recyclerview.widget.RecyclerView mRecyclerView;
}
-keepclassmembers class androidx.viewpager2.widget.ViewPager2 {
    androidx.recyclerview.widget.LinearLayoutManager mLayoutManager;
    androidx.viewpager2.widget.PageTransformerAdapter mPageTransformerAdapter;
    androidx.viewpager2.widget.ScrollEventAdapter mScrollEventAdapter;
}
-keepclassmembers class androidx.viewpager2.widget.PageTransformerAdapter {
    androidx.recyclerview.widget.LinearLayoutManager mLayoutManager;
}
-keepclassmembers class androidx.viewpager2.widget.ScrollEventAdapter {
    androidx.recyclerview.widget.LinearLayoutManager mLayoutManager;
}
-keepclassmembers class androidx.viewpager2.widget.ViewPager2$LinearLayoutManagerImpl {
    void calculateExtraLayoutSpace(androidx.recyclerview.widget.RecyclerView$State, int[]);
}
-keepclassmembers class androidx.recyclerview.widget.LinearLayoutManager {
    void calculateExtraLayoutSpace(androidx.recyclerview.widget.RecyclerView$State, int[]);
}
