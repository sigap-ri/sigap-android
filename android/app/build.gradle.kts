import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
}

// Konfigurasi varian prod diisi pemilik proyek di android/local.properties (tidak di-commit, tidak pernah ditulis Claude)
// atau lewat `-P<kunci>=<nilai>` (CI). Semuanya opsional; tanpa nilai aplikasi tetap jalan (lihat docs/setup-backend.md):
//   sigap.api.url=https://api.<domain>          # kosong: debug → http://10.0.2.2:3000 (backend lokal), rilis → offline
//   sigap.firebase.appId / apiKey / projectId / senderId   # push FCM; disalin dari google-services.json proyek Firebase
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun setting(key: String): String = (findProperty(key) as String?) ?: localProps.getProperty(key, "")
fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Kunci tanda tangan rilis (Play Store) di android/keystore.properties — dibuat & disimpan pemilik proyek, tidak di-commit
// (.gitignore: keystore.properties, *.jks). Isi: storeFile=<path .jks>, storePassword, keyAlias, keyPassword.
// Tanpa file ini build rilis tetap jadi, tetapi ditandatangani kunci debug (tidak bisa diunggah ke Play Store).
val releaseKeys = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "id.sigapri"
    compileSdk = 37

    defaultConfig {
        applicationId = "id.sigapri"
        minSdk = 26
        targetSdk = 37
        // Naikkan setiap unggah ke Play Store: -Psigap.versionCode=… / -Psigap.versionName=… (atau local.properties).
        versionCode = setting("sigap.versionCode").ifBlank { "1" }.toInt()
        versionName = setting("sigap.versionName").ifBlank { "0.1.0" }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "env"
    productFlavors {
        create("mock") {
            dimension = "env"
            applicationIdSuffix = ".mock"
            versionNameSuffix = "-mock"
        }
        create("prod") {
            dimension = "env"
            buildConfigField("String", "FIREBASE_APP_ID", quoted(setting("sigap.firebase.appId")))
            buildConfigField("String", "FIREBASE_API_KEY", quoted(setting("sigap.firebase.apiKey")))
            buildConfigField("String", "FIREBASE_PROJECT_ID", quoted(setting("sigap.firebase.projectId")))
            buildConfigField("String", "FIREBASE_SENDER_ID", quoted(setting("sigap.firebase.senderId")))
        }
    }

    signingConfigs {
        if (releaseKeys.getProperty("storeFile") != null) {
            create("release") {
                storeFile = rootProject.file(releaseKeys.getProperty("storeFile"))
                storePassword = releaseKeys.getProperty("storePassword")
                keyAlias = releaseKeys.getProperty("keyAlias")
                keyPassword = releaseKeys.getProperty("keyPassword")
            }
        }
    }

    // Alamat backend NestJS (dibaca varian prod). Build debug boleh HTTP ke emulator host (res/xml debug), rilis wajib HTTPS.
    buildTypes {
        debug {
            buildConfigField("String", "SIGAP_API_URL", quoted(setting("sigap.api.url").ifBlank { "http://10.0.2.2:3000" }))
        }
        release {
            buildConfigField("String", "SIGAP_API_URL", quoted(setting("sigap.api.url")))
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            // R8: buang kode & resource yang tidak terpakai, perkecil APK (materi MTS S13). Aturan tambahan: proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.systemProperty("sigap.repoRoot", rootProject.projectDir.parentFile.absolutePath)
                // Uji asap ke backend lokal (LiveBackendSmokeTest): -Psigap.liveApi=http://localhost:3000; kosong → dilewati.
                // Log OTP backend: bawaan ../SIGAPRI_BE/.data/dev-local.log, atau -Psigap.liveOtpLog=<path>.
                (findProperty("sigap.liveApi") as String?)?.let { test.systemProperty("sigap.liveApi", it) }
                (findProperty("sigap.liveOtpLog") as String?)?.let { test.systemProperty("sigap.liveOtpLog", it) }
            }
        }
    }
    lint {
        // Bahasa Indonesia tidak punya bentuk jamak gramatikal ("1 laporan", "23 laporan") — sama dengan :designsystem.
        disable += "PluralsCandidate"
        // AGP & Gradle sengaja dipatok ke versi yang didukung Android Studio pemilik proyek (CLAUDE.md » Stack).
        disable += "AndroidGradlePluginVersion"
        // Versi pustaka dipin di libs.versions.toml dan dinaikkan sengaja (bukan oleh peringatan lint yang butuh jaringan).
        disable += "NewerVersionAvailable"
    }
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation(project(":designsystem"))
    implementation(project(":core"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    // Peta: MapLibre + tile OpenFreeMap (style dari tools/map-style/gen-styles.mjs). Atribusi © OpenStreetMap wajib.
    implementation(libs.maplibre.android)
    // Kamera mode foto (CameraX + camera-compose) dan pratinjau foto draf (Coil). Galeri lewat Photo Picker sistem.
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)
    implementation(libs.coil.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    // Varian prod: backend NestJS lewat REST (Ktor + OkHttp), push FCM, foto kejadian dari server (Coil + OkHttp).
    "prodImplementation"(libs.ktor.client.okhttp)
    "prodImplementation"(platform(libs.firebase.bom))
    "prodImplementation"(libs.firebase.messaging)
    "prodImplementation"(libs.coil.network.okhttp)
    "testProdImplementation"(libs.ktor.client.mock)

    // Helper uji bersama: screenshot + audit semantics (:designsystem), lingkungan outbox (:core).
    testImplementation(testFixtures(project(":designsystem")))
    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.work.testing)
}
