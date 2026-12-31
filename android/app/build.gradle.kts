plugins {
    id("com.android.application")
    id("kotlin-android")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 12

android {
    namespace = "com.voicefinance.app"
    compileSdk = 35
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    defaultConfig {
        applicationId = "com.voicefinance.app"
        minSdk = 26
        targetSdk = 35
        // versionCode siempre creciente para actualizar encima sin perder datos SQLite
        versionCode = ciRunNumber + 10
        versionName = "3.0.$ciRunNumber"
    }

    // Firma fija permanente (misma llave que v2.1 para conservar datos al actualizar)
    signingConfigs {
        getByName("debug") {
            storeFile = file("saldovoz-debug.keystore")
            storePassword = "saldovoz123"
            keyAlias = "saldovoz"
            keyPassword = "saldovoz123"
        }
        create("release") {
            storeFile = file("saldovoz-debug.keystore")
            storePassword = "saldovoz123"
            keyAlias = "saldovoz"
            keyPassword = "saldovoz123"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
}

flutter {
    source = "../.."
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // Motor oficial ONNX Runtime para ejecutar OpenWakeWord 100% offline en C++
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
}
