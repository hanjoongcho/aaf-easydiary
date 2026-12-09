import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.devtools.ksp)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.dagger.hilt.android)
}

val appCompileSdk = 37
val appVersionCode = 359
val appVersionName = "1.4.359.202612xx0"

// CI(GitHub Actions 등)에서 서명 키 없이 fossRelease APK를 만들기 위한 스위치.
// -PciBuild=true 일 때만 동작하며, 그 외 빌드(F-Droid fossRelease, 로컬 labRelease, gmsProdRelease)는 기존과 동일하다.
val isCiBuild = providers.gradleProperty("ciBuild").orNull?.toBoolean() ?: false

// AGP 9.0+ / 10.0+ 대응을 위한 ApplicationExtension 적용
configure<ApplicationExtension> {
    compileSdk = appCompileSdk

    val properties =
        Properties().apply {
            val localPropertiesFile = rootProject.file("local.properties")
            if (localPropertiesFile.exists()) {
                load(localPropertiesFile.inputStream())
            }
        }

    signingConfigs {
        create("config") {
            keyAlias = "android"
            keyPassword = properties.getProperty("storePassword", "")
            storeFile = file(properties.getProperty("storeFile", "dummy.jks"))
            storePassword = properties.getProperty("storePassword", "")
        }
    }

    // 서명 키(local.properties 의 storeFile, 없으면 dummy.jks)가 없는 CI 환경에서는
    // AGP 기본 debug 서명으로 폴백한다. -PciBuild=true 가 아니면 기존과 같이 config 를 쓴다.
    val releaseKeyStoreFile = file(properties.getProperty("storeFile", "dummy.jks"))
    val buildSigningConfig = if (isCiBuild && !releaseKeyStoreFile.exists()) "debug" else "config"

    defaultConfig {
        applicationId = "me.blog.korn123.easydiary"
        minSdk = 26
        targetSdk = appCompileSdk
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    flavorDimensions += "mode"
    productFlavors {
        create("gmsProd") {
            dimension = "mode"
            buildConfigField("Boolean", "IS_FOSS", "false")
            buildConfigField("Boolean", "IS_LAB", "false")
        }
        create("gmsDev") {
            dimension = "mode"
            buildConfigField("Boolean", "IS_FOSS", "false")
            buildConfigField("Boolean", "IS_LAB", "false")
        }
        create("foss") {
            dimension = "mode"
            buildConfigField("Boolean", "IS_FOSS", "true")
            buildConfigField("Boolean", "IS_LAB", "false")
            if (isCiBuild) {
                // 기존 labRelease(me.blog.korn123.easydiary)와 나란히 설치할 수 있도록 패키지를 분리한다.
                applicationIdSuffix = ".ci.foss"
                versionNameSuffix = "-ci.foss"
            }
        }
        create("lab") {
            dimension = "mode"
            buildConfigField("Boolean", "IS_FOSS", "false")
            buildConfigField("Boolean", "IS_LAB", "true")
        }
    }

    sourceSets {
        getByName("gmsProd") {
            manifest.srcFile("src/gms/AndroidManifest.xml")
            kotlin.directories.addAll(listOf("src/main/java", "src/gms/java", "src/dummy/java"))
        }
        getByName("gmsDev") {
            manifest.srcFile("src/gms/AndroidManifest.xml")
            kotlin.directories.addAll(listOf("src/main/java", "src/gms/java", "src/dummy/java"))
        }
        getByName("foss") {
            manifest.srcFile("src/foss/AndroidManifest.xml")
            kotlin.directories.addAll(listOf("src/main/java", "src/dummy/java"))
        }
        getByName("lab") {
            manifest.srcFile("src/gms/AndroidManifest.xml")
            kotlin.directories.addAll(listOf("src/main/java", "src/gmsProd/java", "src/gms/java"))
            res.directories.add("src/gmsProd/res")
        }
        getByName("androidTest") {
            assets.directories.add("$projectDir/schemas")
        }
    }

    buildFeatures {
        dataBinding = true
        viewBinding = true
        compose = true
        buildConfig = true
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName(buildSigningConfig)
        }
        getByName("debug") {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName(buildSigningConfig)
        }
    }

    packaging {
        resources {
            excludes +=
                setOf(
                    "META-INF/commons_release.kotlin_module",
                    "META-INF/rxjava.properties",
                    "META-INF/DEPENDENCIES",
                )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_18
        targetCompatibility = JavaVersion.VERSION_18
    }

    namespace = "me.blog.korn123.easydiary"

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val fileNameSuffix = if (isCiBuild) "-ci.foss" else ""
            output.outputFileName.set("app-${variant.name}-$appVersionName$fileNameSuffix.apk")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_18)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

configurations.all {
    exclude(group = "com.android.support")
}

afterEvaluate {
    configurations.configureEach {
        exclude(group = "org.jetbrains", module = "annotations-java5")
    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar"))))

    // androidx
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.vectordrawable)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.splashscreen)

    // compose
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.runtime.livedata)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.fragment.compose)
    implementation(libs.androidx.compose.material3.windowsizeclass)

    // room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // hilt
    implementation(libs.dagger.hilt.android)
    ksp(libs.dagger.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // gms (for gmsProd, gmsDev, lab)
    listOf(
        libs.google.android.gms.play.services.auth,
        libs.google.android.play.review,
        libs.google.android.play.review.ktx,
        libs.google.api.client.android,
        libs.google.android.gms.play.services.drive,
        libs.google.apis.google.api.services.drive,
        libs.google.apis.google.api.services.calendar,
        libs.google.http.client.gson,
        libs.androidx.credentials.play.services.auth,
        libs.google.android.libraries.identity.googleid,
    ).forEach { lib ->
        add("gmsProdImplementation", lib)
        add("gmsDevImplementation", lib)
        add("labImplementation", lib)
    }

    // google components common
    implementation(libs.google.android.flexbox)
    implementation(libs.google.android.material)
    implementation(libs.google.code.gson)
    //noinspection NewerVersionAvailable
    implementation(libs.google.guava)

    // etc.
    implementation(libs.com.kizitonwose.calendar.compose)
    implementation(libs.com.tbuonomo.dotsindicator)
    //noinspection NewerVersionAvailable
    implementation(libs.id.zelory.compressor) // Version Change Prohibited
    implementation(libs.org.jetbrains.kotlin.kotlin.stdlib.jdk7)
    implementation(libs.com.github.philjay.mpandroidchart)
    implementation(libs.com.github.chrisbanes.photoview)
    implementation(libs.com.github.zhpanvip.bannerviewpager)
    implementation(libs.com.github.skydoves.landscapist.glide)
    implementation(libs.jp.wasabeef.glide.transformations) {
        exclude(group = "com.github.bumptech.glide", module = "glide")
    }
    implementation(libs.com.github.ksoichiro.android.observablescrollview)
    implementation(libs.com.nineoldandroids.library)
    implementation(libs.com.simplecityapps.recyclerview.fastscroll)
    implementation(libs.org.jasypt.jasypt)
    implementation(libs.net.lingala.zip4j)

    // io.noties (Markwon & Prism4j)
    implementation(libs.io.noties.markwon.core)
    implementation(libs.io.noties.markwon.syntax.highlight)
    implementation(libs.io.noties.markwon.ext.tables)
    implementation(libs.io.noties.markwon.image)
    implementation(libs.io.noties.markwon.html)
    implementation(libs.io.noties.markwon.ext.strikethrough)
    implementation(libs.io.noties.markwon.linkify)
    implementation(libs.io.noties.prism4j)

    implementation(libs.com.squareup.seismic)
    implementation(libs.com.squareup.retrofit2.retrofit)
    implementation(libs.com.squareup.retrofit2.converter.gson)
    implementation(libs.com.squareup.retrofit2.converter.scalars)

    // test
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.ext.junit.ktx)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core) {
        exclude(group = "com.android.support", module = "support-annotations")
    }

    testImplementation(libs.junit)
}

tasks.register<JavaExec>("syncReleaseString") {
    group = "release"
    description = "Sync release strings across locale folders"
    val compileKotlinTask = tasks.named("compileFossDebugKotlin")
    dependsOn(compileKotlinTask)
    mainClass.set("me.blog.korn123.easydiary.utils.PrepareRelease")
    classpath = files(
        compileKotlinTask.map { it.outputs.files },
    ) + configurations.getByName("fossDebugCompileClasspath")
    workingDir = projectDir
    args("sync_release_string")
    standardOutput = System.out
    errorOutput = System.out
}

tasks.register<JavaExec>("syncNewString") {
    group = "release"
    description = "Sync new strings across locale folders"
    val compileKotlinTask = tasks.named("compileFossDebugKotlin")
    dependsOn(compileKotlinTask)
    mainClass.set("me.blog.korn123.easydiary.utils.PrepareRelease")
    classpath = files(
        compileKotlinTask.map { it.outputs.files },
    ) + configurations.getByName("fossDebugCompileClasspath")
    workingDir = projectDir
    args("sync_new_string")
    standardOutput = System.out
    errorOutput = System.out
}

tasks.register<JavaExec>("syncReleaseNote") {
    group = "release"
    description = "Sync release notes from strings.xml"
    val compileKotlinTask = tasks.named("compileFossDebugKotlin")
    dependsOn(compileKotlinTask)
    mainClass.set("me.blog.korn123.easydiary.utils.PrepareRelease")
    classpath = files(
        compileKotlinTask.map { it.outputs.files },
    ) + configurations.getByName("fossDebugCompileClasspath")
    workingDir = projectDir
    args("sync_release_note")
    standardOutput = System.out
    errorOutput = System.out
}

tasks.register<JavaExec>("prepareRelease") {
    group = "release"
    description = "Sync all release strings and release notes"
    val compileKotlinTask = tasks.named("compileFossDebugKotlin")
    dependsOn(compileKotlinTask)
    mainClass.set("me.blog.korn123.easydiary.utils.PrepareRelease")
    classpath = files(
        compileKotlinTask.map { it.outputs.files },
    ) + configurations.getByName("fossDebugCompileClasspath")
    workingDir = projectDir
    standardOutput = System.out
    errorOutput = System.out
}
