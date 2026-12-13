// `testFixtures { }` AGP masih @Incubating, tetapi inilah cara resmi berbagi helper uji antarmodul.
@file:Suppress("UnstableApiUsage")

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "id.sigapri.designsystem"
    compileSdk = 37

    defaultConfig {
        minSdk = 29  // MATERI_MTS.md §0.2.3
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        // Bahasa Indonesia tidak punya bentuk jamak gramatikal ("1 laporan", "23 laporan"), jadi saran plurals tidak relevan.
        disable += "PluralsCandidate"
        // AGP & Gradle sengaja dipatok ke versi yang didukung Android Studio pemilik proyek (CLAUDE.md » Stack).
        disable += "AndroidGradlePluginVersion"
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { it.systemProperty("sigap.repoRoot", rootProject.projectDir.parentFile.absolutePath) }
        }
    }
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // View system (CLAUDE.md #31, MATERI_MTS.md §0.2): tema Material3 + komponen XML.
    api(libs.material)
    api(libs.androidx.appcompat)
    api(libs.androidx.constraintlayout)
    api(libs.androidx.recyclerview)
    api(libs.androidx.fragment.ktx)


    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.junit.rule)
}
