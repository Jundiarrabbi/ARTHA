plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.jundi.fintrack"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.jundi.fintrack"
        minSdk = 23
        targetSdk = 35
        versionCode = 8
        versionName = "1.3.4"
    }

    signingConfigs {
        create("release") {
            val storeFilePath = System.getenv("FINTRACK_KEYSTORE_FILE")
            if (!storeFilePath.isNullOrBlank()) {
                storeFile = file(storeFilePath)
                storePassword = System.getenv("FINTRACK_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("FINTRACK_KEY_ALIAS")
                keyPassword = System.getenv("FINTRACK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
