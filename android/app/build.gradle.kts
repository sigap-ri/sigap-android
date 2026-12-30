import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
}

// Konfigurasi varian prod diisi pemilik proyek di android/local.properties atau local.properties di root repo (tidak di-commit, tidak pernah ditulis Claude):
//   sigap.api.url=https://<sigap-be>        # backend di laptop: http://localhost:3000 + adb reverse tcp:3000 tcp:3000. sigap-ai dipanggil sigap-be, bukan aplikasi.
val localProps = Properties().apply {
    listOf("../local.properties", "local.properties").map(rootProject::file).filter { it.exists() }
        .forEach { f -> f.inputStream().use { load(it) } }
}
fun localProp(key: String): String = localProps.getProperty(key, "").trim()

android {
    namespace = "id.sigapri"
    compileSdk = 37

    defaultConfig {
        applicationId = "id.sigapri"
        minSdk = 29  // MATERI_MTS.md §0.2.3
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
            buildConfigField("String", "SIGAP_API_URL", "\"${localProp("sigap.api.url")}\"")
        }
    }

    buildFeatures {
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
    // View system (CLAUDE.md #31, MATERI_MTS.md): Fragment (S8), RecyclerView (S5), Preference (S6), lifecycleScope.
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.camera.view)
    implementation(libs.coil.core)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    // Peta: MapLibre + tile OpenFreeMap (style dari tools/map-style/gen-styles.mjs). Atribusi © OpenStreetMap wajib.
    implementation(libs.maplibre.android)
    // Kamera mode foto (CameraX PreviewView) dan pratinjau foto draf (Coil, [T3]). Galeri lewat Photo Picker sistem.
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Varian prod: REST sigap-be lewat Retrofit + Gson di atas OkHttp (MATERI S10).
    "prodImplementation"(libs.retrofit)
    "prodImplementation"(libs.retrofit.converter.gson)
    "prodImplementation"(libs.okhttp)
    "prodImplementation"(libs.coil.network.okhttp) // [T3] foto dari server
    "testProdImplementation"(libs.okhttp.mockwebserver)

    // Helper uji bersama: lingkungan outbox (:core).
    testImplementation(testFixtures(project(":core")))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.roborazzi)
    testImplementation(libs.androidx.work.testing)
}
