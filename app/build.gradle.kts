import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("com.google.gms.google-services")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

// ─── Читання local.properties ─────────────────────────────────
//
// Тут визначаємо ДВА URL для бекенду — один для емулятора, інший для
// фізичного телефона. Це дозволяє одне APK безшовно працювати на обох
// типах пристроїв: клієнтський код під час виконання визначає де він
// запущений (Environment.isEmulator()) і обирає правильний URL.
//
// Якщо у твоєму local.properties цих ключів немає — використовуються
// дефолти. Дефолт для емулятора — 10.0.2.2 (NAT-адреса хоста з AVD).
// Дефолт для телефона — placeholder, ОБОВ'ЯЗКОВО заміни на справжній
// IP свого комп'ютера у локальній мережі, інакше телефон не зможе
// з'єднатись з бекендом.
//
// Приклад local.properties (НЕ комітиться в git):
//   backendUrlEmulator=http://10.0.2.2:8080
//   backendUrlDevice=http://192.168.1.42:8080
val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        load(localPropertiesFile.inputStream())
    }
}

val backendUrlEmulator: String = localProperties.getProperty("backendUrlEmulator")
    ?: "http://10.0.2.2:8080"

val backendUrlDevice: String = localProperties.getProperty("backendUrlDevice")
    ?: "http://10.0.2.2:8080"   // дефолт == emulator, якщо ще не задано

val backendUrlRelease: String = localProperties.getProperty("backendUrlRelease")
    ?: "https://your-backend.onrender.com"   // production деплой

android {
    namespace = "com.cineopt"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.cineopt"
        minSdk        = 26
        targetSdk     = 34
        versionCode   = 1
        versionName   = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }

        // Доступні через BuildConfig.BASE_URL_EMULATOR / .BASE_URL_DEVICE / .BASE_URL_RELEASE
        buildConfigField("String", "BASE_URL_EMULATOR", "\"$backendUrlEmulator\"")
        buildConfigField("String", "BASE_URL_DEVICE",   "\"$backendUrlDevice\"")
        buildConfigField("String", "BASE_URL_RELEASE",  "\"$backendUrlRelease\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += "-Xskip-metadata-version-check"
    }

    buildFeatures {
        compose     = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.02.00")
    implementation(composeBom)

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.navigation:navigation-compose:2.7.7")

    implementation("com.google.dagger:hilt-android:2.50")
    ksp("com.google.dagger:hilt-android-compiler:2.50")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

    implementation(platform("com.google.firebase:firebase-bom:34.13.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.android.gms:play-services-auth:21.0.0")

    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")

    implementation("io.coil-kt:coil-compose:2.5.0")

    implementation("androidx.datastore:datastore-preferences:1.0.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
}
