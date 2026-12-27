import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.hacknyang.pvm"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.hacknyang.pvm"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "0.2.0"
    }

    // The release key lives outside the repository. local.properties (never committed) may name its
    // properties file with pvm.signing=...; without it, release builds stay unsigned.
    val signing = rootProject.file("local.properties").takeIf { it.exists() }
        ?.let { f -> Properties().apply { f.inputStream().use(::load) }.getProperty("pvm.signing") }
        ?.let(::file)?.takeIf { it.exists() }
        ?.let { f -> Properties().apply { f.inputStream().use(::load) } }
    signingConfigs {
        if (signing != null) create("release") {
            storeFile = file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.all {
            // Argon2id at 64 MiB needs headroom in the test JVM.
            it.maxHeapSize = "1g"
            it.systemProperty("pvm.interopDir", layout.buildDirectory.dir("interop").get().asFile.path)
        }
    }
}

dependencies {
    implementation("org.bouncycastle:bcprov-jdk18on:1.87")
    implementation("app.keemobile:kotpass:0.13.0")
    implementation("com.squareup.okio:okio:3.15.0")
    implementation("androidx.biometric:biometric:1.4.0")
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.camera:camera-camera2:1.7.0")
    implementation("androidx.camera:camera-lifecycle:1.7.0")
    implementation("androidx.camera:camera-view:1.7.0")
    implementation("com.google.zxing:core:3.5.3")
    constraints {
        // CameraX brings Guava 33.3.1, which has a known weakness (CVE-2026-102554, fixed in 33.7.2).
        implementation("com.google.guava:guava:33.7.2-android")
    }

    // Screens. Versions of the Compose libraries come from the BOM.
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.12.4")

    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test-junit"))
}
