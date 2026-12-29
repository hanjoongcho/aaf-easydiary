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

// CI(GitHub Actions 등)에서 서명 키 없이 CI용 APK(fossRelease·gmsProdRelease·labRelease)를 만들기 위한 스위치.
// -PciBuild=true 일 때만 동작하며, 그 외 빌드(F-Droid fossRelease, 로컬 labRelease, 일반 gmsProdRelease)는 기존과 동일하다.
val isCiBuild = providers.gradleProperty("ciBuild").orNull?.toBoolean() ?: false

// Dev Console 및 내보내기 메타데이터(META)에 표시할 짧은 커밋 해시와 커밋 제목.
// .git 이 없는 소스 타르볼(F-Droid) 빌드나 git 실행이 실패하면 "unknown" 으로 대체한다.
val gitCommitHash =
    runCatching {
        providers
            .exec {
                commandLine("git", "rev-parse", "--short", "HEAD")
                isIgnoreExitValue = true
            }.standardOutput.asText
            .get()
    }.getOrNull().orEmpty().trim().ifEmpty { "unknown" }

// BuildConfig 문자열 리터럴에 넣을 수 있도록 역슬래시·큰따옴표를 이스케이프하고 줄바꿈은 공백으로 바꾼다.
val gitCommitTitle =
    runCatching {
        providers
            .exec {
                commandLine("git", "log", "-1", "--format=%s")
                isIgnoreExitValue = true
            }.standardOutput.asText
            .get()
    }.getOrNull()
        .orEmpty()
        .trim()
        .ifEmpty { "unknown" }
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "")
        .replace("\n", " ")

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

    // gmsProd 의 비공개 리소스(Flaticon 아이콘·keys.xml)는 git 에서 제외돼 새 클론에는 없다.
    // lab 을 CI용(-PciBuild=true)으로 빌드할 때 비공개 리소스가 없으면 공개된 gmsDev 구성으로 컴파일한다.
    val gmsProdDrawableCount = file("src/gmsProd/res/drawable").listFiles()?.size ?: 0
    val labUsesPublicResources =
        isCiBuild && (!file("src/gmsProd/res/values/keys.xml").exists() || gmsProdDrawableCount <= 1)

    defaultConfig {
        applicationId = "me.blog.korn123.easydiary"
        minSdk = 26
        targetSdk = appCompileSdk
        // F-Droid 의 checkupdates 봇은 이 파일에 적힌 versionCode/versionName 리터럴을 읽는다.
        // 변수로 빼면 버전을 파싱하지 못해 MR 이 생성되지 않으므로 이 두 줄은 리터럴로 유지한다.
        versionCode = 367
        versionName = "1.4.367.202612xx0"
        buildConfigField("String", "GIT_COMMIT_HASH", "\"$gitCommitHash\"")
        buildConfigField("String", "GIT_COMMIT_TITLE", "\"$gitCommitTitle\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // 앱 이름은 매니페스트가 `${appLabel}` 로 받는다. 기본값은 기존과 같은 `@string/app_name` 이고,
        // CI 빌드(-PciBuild=true)에서만 아래 foss·gmsProd·lab 플레이버가 접미사를 붙인 이름으로 바꾼다.
        manifestPlaceholders["appLabel"] = "@string/app_name"
    }

    flavorDimensions += "mode"
    productFlavors {
        create("gmsProd") {
            dimension = "mode"
            buildConfigField("Boolean", "IS_FOSS", "false")
            buildConfigField("Boolean", "IS_LAB", "false")
            if (isCiBuild) {
                // 기존 gmsProdRelease(me.blog.korn123.easydiary)와 나란히 설치할 수 있도록 패키지를 분리한다.
                applicationIdSuffix = ".ci.gms"
                versionNameSuffix = "-ci.gms"
                // 나란히 설치했을 때 앱 목록·런처에서 어느 쪽이 CI 빌드인지 보이도록 이름에 접미사를 붙인다.
                // 로케일별 `app_name_ci_gms` 리소스가 각 언어의 `app_name` 뒤에 " (ci.gms)"를 붙인 이름을 제공한다.
                manifestPlaceholders["appLabel"] = "@string/app_name_ci_gms"
            }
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
                // 나란히 설치했을 때 앱 목록·런처에서 어느 쪽이 CI 빌드인지 보이도록 이름에 접미사를 붙인다.
                // 로케일별 `app_name_ci` 리소스가 각 언어의 `app_name` 뒤에 " (ci.foss)"를 붙인 이름을 제공한다.
                manifestPlaceholders["appLabel"] = "@string/app_name_ci"
            }
        }
        create("lab") {
            dimension = "mode"
            buildConfigField("Boolean", "IS_FOSS", "false")
            buildConfigField("Boolean", "IS_LAB", "true")
            if (isCiBuild) {
                // 기존 labRelease(me.blog.korn123.easydiary)와 나란히 설치할 수 있도록 패키지를 분리한다.
                applicationIdSuffix = ".ci.lab"
                versionNameSuffix = "-ci.lab"
                // 나란히 설치했을 때 앱 목록·런처에서 어느 쪽이 CI 빌드인지 보이도록 이름에 접미사를 붙인다.
                // 로케일별 `app_name_ci_lab` 리소스가 각 언어의 `app_name` 뒤에 " (ci.lab)"를 붙인 이름을 제공한다.
                manifestPlaceholders["appLabel"] = "@string/app_name_ci_lab"
            }
        }
    }

    sourceSets {
        getByName("gmsProd") {
            manifest.srcFile("src/gms/AndroidManifest.xml")
            kotlin.directories.addAll(listOf("src/main/java", "src/gms/java", "src/dummy/java"))
            // gmsProd keeps its existing local weather drawables (issue #511).
        }
        getByName("gmsDev") {
            manifest.srcFile("src/gms/AndroidManifest.xml")
            kotlin.directories.addAll(listOf("src/main/java", "src/gms/java", "src/dummy/java"))
            // Shared flat vector weather symbols (issue #511): only foss and gmsDev share the 15 weather vectors.
            res.directories.add("src/weatherCommon/res")
        }
        getByName("foss") {
            manifest.srcFile("src/foss/AndroidManifest.xml")
            kotlin.directories.addAll(listOf("src/main/java", "src/dummy/java"))
            // Shared flat vector weather symbols (issue #511): only foss and gmsDev share the 15 weather vectors.
            res.directories.add("src/weatherCommon/res")
        }
        getByName("lab") {
            manifest.srcFile("src/gms/AndroidManifest.xml")
            if (labUsesPublicResources) {
                // 비공개 리소스가 없는 CI 클론에서는 공개된 gmsDev 구성(weatherCommon 벡터·gmsDev FlavorUtils)으로 컴파일한다.
                kotlin.directories.addAll(listOf("src/main/java", "src/gms/java", "src/gmsDev/java"))
                res.directories.addAll(listOf("src/weatherCommon/res", "src/gmsDev/res"))
            } else {
                kotlin.directories.addAll(listOf("src/main/java", "src/gmsProd/java", "src/gms/java"))
                res.directories.add("src/gmsProd/res")
                // lab keeps its existing gmsProd weather drawables (issue #511).
            }
        }
        getByName("androidTest") {
            assets.directories.add("$projectDir/schemas")
        }
    }

    buildFeatures {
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
            // Play Console 의 네이티브 디버그 기호 누락 경고에 대응해
            // 릴리스 AAB 에 네이티브 라이브러리 심벌 테이블을 함께 넣는다.
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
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
            excludes += "META-INF/DEPENDENCIES"
            // google-auth-library-credentials 와 google-auth-library-oauth2-http 가
            // 같은 META-INF/INDEX.LIST 를 담고 있어 gms 빌드의 자원 병합에서 충돌한다.
            excludes += "META-INF/INDEX.LIST"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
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
            // versionName 은 defaultConfig 값에 빌드 타입/플레이버의 versionNameSuffix(-ci.foss)까지
            // 반영된 최종 값이라, CI 빌드에서도 파일명이 app-<variant>-<versionName>.apk 로 유지된다.
            output.outputFileName.set("app-${variant.name}-${output.versionName.get()}.apk")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // androidx
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.cardview)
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
    // The dashboard pages its ranking and chart cards one at a time. It used to reach ViewPager2 only through
    // bannerviewpager, so the dashboard's own pager was a dependency nobody had declared.
    implementation(libs.androidx.viewpager2)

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
        libs.google.android.play.review,
        libs.google.android.play.review.ktx,
        libs.google.api.client.android,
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

    // etc.
    implementation(libs.com.kizitonwose.calendar.compose)
    implementation(libs.com.tbuonomo.dotsindicator)
    implementation(libs.com.github.zhpanvip.bannerviewpager)
    implementation(libs.com.github.skydoves.landscapist.glide)
    implementation(libs.net.lingala.zip4j)

    // io.noties (Markwon)
    implementation(libs.io.noties.markwon.core)
    implementation(libs.io.noties.markwon.ext.tables)
    implementation(libs.io.noties.markwon.image)
    implementation(libs.io.noties.markwon.image.glide)
    implementation(libs.io.noties.markwon.html)
    implementation(libs.io.noties.markwon.ext.strikethrough)
    implementation(libs.io.noties.markwon.linkify)

    // Retrofit is used only by the `lab` flavor's remote API scaffolding.
    listOf(
        libs.com.squareup.retrofit2.retrofit,
        libs.com.squareup.retrofit2.converter.gson,
        libs.com.squareup.retrofit2.converter.scalars,
    ).forEach { lib -> add("labImplementation", lib) }

    // test
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.ext.junit.ktx)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core) {
        // Leftover of the support-library era: Espresso 3.7.0 declares no com.android.support
        // artifact, but the androidTest classpath is not resolved by the FOSS Release CI, so
        // dropping this guard waits for a pass that can check that classpath.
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
