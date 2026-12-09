#noinspection ShrinkerUnresolvedReference
-keep class me.blog.korn123.easydiary.** { *; }
-dontwarn me.blog.korn123.easydiary.**

-keep class com.simplemobiletools.** { *; }
-dontwarn com.simplemobiletools.**

# Guava is not declared directly any more; it still arrives through google-http-client,
# which the Drive/Calendar REST clients use.
-keep class com.google.common.** { *; }
-dontwarn com.google.common.**

-keep class com.google.api.** { *; }
-dontwarn com.google.api.**

-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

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

-keep class jp.wasabeef.glide.** { *; }

-dontwarn java.awt.**
-dontwarn javax.swing.**
-dontwarn javax.imageio.**

-dontwarn kotlinx.coroutines.flow.**inlined**

# Markwon's image module ships optional SVG/GIF decoders that reference libraries we do not bundle.
-dontwarn com.caverock.androidsvg.SVG
-dontwarn com.caverock.androidsvg.SVGParseException
-dontwarn pl.droidsonroids.gif.GifDrawable

# jasypt normalizes through ICU4J when it is on the classpath.
-dontwarn com.ibm.icu.**

# jasypt stays a dependency and ships web helper classes that need servlet/spring.
-dontwarn org.jasypt.web.**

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

# Keep your data classes used with Gson
-keep class me.blog.korn123.easydiary.models.** { *; }
