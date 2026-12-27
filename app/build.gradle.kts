plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "uk.phoenixsoftware.nanlauncher"
    compileSdk = 35
    defaultConfig {
        applicationId = "uk.phoenixsoftware.nanlauncher"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }
    // A fixed key lets a new build install over the old one. It comes from the
    // KEYSTORE_B64 / KEYSTORE_PASSWORD repo secrets; without them it's a throwaway debug key.
    val keyFile = System.getenv("KEYSTORE_FILE")
    if (!keyFile.isNullOrEmpty()) signingConfigs.create("fixed") {
        storeFile = file(keyFile)
        storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = "nan"
        keyPassword = System.getenv("KEYSTORE_PASSWORD")
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("fixed") ?: signingConfigs.getByName("debug")
        }
    }
    lint { checkReleaseBuilds = false }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
