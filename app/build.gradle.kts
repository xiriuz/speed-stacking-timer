plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.xiriuz.speedstackingtimer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.xiriuz.speedstackingtimer"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "1.2.0"
    }

    signingConfigs {
        create("release") {
            // 개인 사이드로드용 키. Play 스토어 배포에 쓰지 않으므로 저장소에 포함한다.
            storeFile = file("keystore.jks")
            storePassword = "speedstacking"
            keyAlias = "release"
            keyPassword = "speedstacking"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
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

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
}
