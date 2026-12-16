plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ir.moghadamnegar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.moghadamnegar.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 11
        versionName = "1.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
