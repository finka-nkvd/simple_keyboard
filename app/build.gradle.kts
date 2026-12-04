plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.simplekb"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.simplekb"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0-alpha.1"
    }

    // Постоянный ключ в репозитории: все сборки подписаны одинаково,
    // поэтому новая версия ставится поверх старой без потери настроек.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            storeType = "pkcs12"
        }
    }

    buildTypes {
        release {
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
