import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
}

// Kredensial Supabase diisi pemilik proyek di android/local.properties (tidak di-commit, tidak pernah ditulis Claude):
//   sigap.supabase.url=https://<proyek>.supabase.co
//   sigap.supabase.anonKey=<anon key>
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun localProp(key: String): String = localProps.getProperty(key, "")

android {
    namespace = "id.sigapri"
    compileSdk = 37

    defaultConfig {
        applicationId = "id.sigapri"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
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
            buildConfigField("String", "SUPABASE_URL", "\"${localProp("sigap.supabase.url")}\"")
            buildConfigField("String", "SUPABASE_ANON_KEY", "\"${localProp("sigap.supabase.anonKey")}\"")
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
            all { it.systemProperty("sigap.repoRoot", rootProject.projectDir.parentFile.absolutePath) }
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

    // Varian prod: Supabase (Auth OTP, Postgrest RPC, Storage resumable/TUS, Realtime) di atas Ktor.
    "prodImplementation"(platform(libs.supabase.bom))
    "prodImplementation"(libs.supabase.auth)
    "prodImplementation"(libs.supabase.postgrest)
    "prodImplementation"(libs.supabase.storage)
    "prodImplementation"(libs.supabase.realtime)
    "prodImplementation"(libs.ktor.client.okhttp)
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
