// A small app that lets the computer read the screen and press buttons on a phone (see README.md here).
// It is only for the test phones and is never published.
plugins {
    id("com.android.application")
}

// Which computer may drive the phones: the public half of its key, made by `python keys.py`. The private half never
// leaves that computer's user folder. Without a key the app is built but refuses every connection.
val publicKey = File(System.getProperty("user.home"), ".senioren-phonetest/public.pem").let { f ->
    if (f.exists()) f.readLines().filterNot { it.startsWith("-----") }.joinToString("") { it.trim() } else ""
}

android {
    namespace = "com.seniorenlauncher.phonetest"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.seniorenlauncher.phonetest"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "3"
        buildConfigField("String", "PUBLIC_KEY", "\"$publicKey\"")
    }

    buildFeatures { buildConfig = true }

    // Not debuggable: nobody can attach a debugger to get around the key.
    buildTypes { debug { isDebuggable = false } }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
