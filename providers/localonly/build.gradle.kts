plugins {
    id("com.android.library")
}

android {
    namespace = "com.music.localonly"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    // the one place that decides which network calls local-only mode lets through; every client in the app passes through it
    api(libs.ktor.client.core)
    api(libs.ktor.client.okhttp)
    testImplementation(libs.junit)

    coreLibraryDesugaring(libs.desugaring)
}
