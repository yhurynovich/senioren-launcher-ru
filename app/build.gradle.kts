import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

android {
    namespace = "com.seniorenlauncher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.seniorenlauncher"
        minSdk = 26
        targetSdk = 36
        versionCode = 25
        versionName = "1.8.0"
    }

    // Telegram API credentials: read from telegram.properties (git-ignored). See TELEGRAM.md.
    val telegramProps = Properties().apply {
        val f = rootProject.file("telegram.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    defaultConfig {
        buildConfigField("int", "TELEGRAM_API_ID", (telegramProps.getProperty("apiId") ?: "0").trim().ifEmpty { "0" })
        buildConfigField("String", "TELEGRAM_API_HASH", "\"" + (telegramProps.getProperty("apiHash") ?: "").trim() + "\"")
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // Optional Firebase push for Telegram: firebase.properties (git-ignored). See TELEGRAM.md.
    // Without it the app builds normally and Telegram stays connected via TgKeepAliveService.
    val firebaseProps = Properties().apply {
        val f = rootProject.file("firebase.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    defaultConfig {
        fun fb(key: String) = "\"" + (firebaseProps.getProperty(key) ?: "").trim() + "\""
        buildConfigField("String", "FIREBASE_APP_ID", fb("appId"))
        buildConfigField("String", "FIREBASE_API_KEY", fb("apiKey"))
        buildConfigField("String", "FIREBASE_PROJECT_ID", fb("projectId"))
        buildConfigField("String", "FIREBASE_SENDER_ID", fb("senderId"))
    }

    sourceSets.getByName("main").jniLibs.srcDir(File(rootProject.projectDir, "app/build/tdlib/jniLibs"))

    // Release signing: reads keystore.properties (git-ignored) from the project root.
    // See SIGNING.md. Without that file the release build is left unsigned.
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    val hasSigning = keystoreProps.getProperty("storePassword").orEmpty().isNotEmpty()

    signingConfigs {
        if (hasSigning) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword").orEmpty().ifEmpty { keystoreProps.getProperty("storePassword") }
            }
        }
    }

    buildTypes {
        release {
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Only for the test phone: records which code runs (phonetest/README.md). Signed like the release, so it
        // installs over it and keeps the data. It is debuggable: never publish it. Needs -PphoneCoverage.
        create("coverage") {
            initWith(getByName("debug"))
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
            enableAndroidTestCoverage = true
        }
        // -PunitCoverage: the tests on the computer record it too.
        debug { enableUnitTestCoverage = project.hasProperty("unitCoverage") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Compress libtdjson.so inside the APK (much smaller download; extracted at install)
    packaging { jniLibs { useLegacyPackaging = true } }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testCoverage { jacocoVersion = "0.8.14" }
    // Android only adds the recorder to the build type that is tested on a phone: build the "coverage" one with -PphoneCoverage.
    if (project.hasProperty("phoneCoverage")) testBuildType = "coverage"

    // Screen tests (src/test/.../ui/UiTest.kt) run the real screens on the computer with Robolectric.
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
            it.maxParallelForks = minOf(3, Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
            it.systemProperty("uiShots", layout.buildDirectory.dir("ui-shots").get().asFile.path)
            // Robolectric loads the app's classes itself; without this JaCoCo skips them.
            it.extensions.findByType(JacocoTaskExtension::class.java)?.apply {
                isIncludeNoLocationClasses = true
                excludes = listOf("jdk.internal.*")
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Room writes the schema of every database version here; commit it (see data/db/Migrations.kt).
room {
    schemaDirectory("$projectDir/schemas")
}

// Downloads the prebuilt TDLib (libtdjson.so) at a pinned version and verifies its SHA-256.
val tdlibVersion = "v1.8.65"
val tdlibSha256 = "eb777d3e7baedeb02871c691b2090daa1bc51baf9215a81bc55bf54edb76df2b"
val fetchTdlib by tasks.registering {
    val archive = layout.buildDirectory.file("tdlib/jniLibs.tar.gz")
    val outDir = layout.buildDirectory.dir("tdlib/jniLibs")
    outputs.dir(outDir)
    doLast {
        val f = archive.get().asFile
        f.parentFile.mkdirs()
        fun sha(file: File) = MessageDigest.getInstance("SHA-256")
            .digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        if (!f.exists() || sha(f) != tdlibSha256) {
            URI("https://github.com/up9cloud/android-libtdjson/releases/download/$tdlibVersion/jniLibs.tar.gz")
                .toURL().openStream().use { i -> f.outputStream().use { o -> i.copyTo(o) } }
        }
        check(sha(f) == tdlibSha256) { "TDLib archive SHA-256 mismatch" }
        copy {
            from(tarTree(resources.gzip(f))) { include("jniLibs/arm64-v8a/**", "jniLibs/armeabi-v7a/**"); eachFile { relativePath = RelativePath(true, *relativePath.segments.drop(1).toTypedArray()) }; includeEmptyDirs = false }
            into(outDir)
        }
    }
}
tasks.named("preBuild") { dependsOn(fetchTdlib) }

// The tests run on the debug build. Its Compose must be the release's: the release once had an older one for scrolling
// and animation, because only the test libraries asked for the newer.
val sameCompose by tasks.registering {
    fun compose(variant: String) = configurations.named("${variant}RuntimeClasspath").flatMap { it.incoming.resolutionResult.rootComponent }.map { root ->
        val seen = mutableSetOf<org.gradle.api.artifacts.result.ResolvedComponentResult>()
        val todo = ArrayDeque(listOf(root))
        while (todo.isNotEmpty()) todo.removeFirst().takeIf(seen::add)?.dependencies
            ?.filterIsInstance<org.gradle.api.artifacts.result.ResolvedDependencyResult>()?.forEach { todo.add(it.selected) }
        seen.mapNotNull { it.moduleVersion }.filter { it.group.startsWith("androidx.compose") }.associate { "${it.group}:${it.name}" to it.version }
    }
    val debug = compose("debug")
    val release = compose("release")
    doLast {
        val tested = debug.get()
        val different = release.get().filter { (name, version) -> tested[name] != null && tested[name] != version }
        check(different.isEmpty()) { "The tests use another Compose than the release: " + different.map { "${it.key} ${it.value} (tests ${tested[it.key]})" } }
    }
}
tasks.matching { it.name == "testDebugUnitTest" }.configureEach { dependsOn(sameCompose) }

// One report for the tests on the computer and on the phones together (phonetest/README.md, "Coverage").
if (project.hasProperty("unitCoverage")) {
    val jacocoTool = configurations.detachedConfiguration(dependencies.create("org.jacoco:org.jacoco.ant:0.8.14"))
    tasks.register<JacocoReport>("allCoverageReport") {
        mustRunAfter("testDebugUnitTest")
        dependsOn("compileDebugKotlin", "compileDebugJavaWithJavac")
        jacocoClasspath = jacocoTool
        executionData.from(
            fileTree(layout.buildDirectory.dir("outputs/unit_test_code_coverage")) { include("**/*.exec") },
            fileTree(layout.buildDirectory.dir("phone-coverage")) { include("*.ec") },
        )
        classDirectories.from(
            fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")),
            fileTree(layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")),
        )
        sourceDirectories.from("src/main/java")
        reports {
            xml.required.set(true)
            xml.outputLocation.set(layout.buildDirectory.file("reports/coverage/all/report.xml"))
            html.outputLocation.set(layout.buildDirectory.dir("reports/coverage/all/html"))
        }
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    // Held back on purpose: 1.4 (in this BOM) changes how sliders, switches and fields look.
    implementation(libs.androidx.compose.material3) { version { strictly("1.3.1") } }
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.material)
    implementation(libs.coil.compose)

    // Telegram calls: media engine (WebRTC) for TDLib private calls. LGPL-3.0. See TELEGRAM.md.
    implementation("io.github.pytgcalls:ntgcalls:3.0.7")
    // Optional Telegram push (only used when firebase.properties exists)
    implementation("com.google.firebase:firebase-messaging:26.0.2")
    // Gemini Nano on the phone (AICore) for "tidy up"; does nothing on phones without it
    implementation("com.google.mlkit:genai-prompt:1.0.0-beta5")

    // QR code for Telegram sign-in with a helper
    implementation("com.google.zxing:core:3.5.3")

    // Retrofit for Updates
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)

    // CameraX for Magnifier
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // Media3 for Radio Playback
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
