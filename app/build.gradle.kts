plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "id.kdkmp.kit"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.kdkmp.kit"
        minSdk = 24
        targetSdk = 35
        versionCode = 9
        versionName = "1.5.1"
    }

    // A dedicated keystore is restored from GitHub Actions cache. This keeps
    // the APK signing identity identical between separate hosted runners.
    signingConfigs {
        create("stableDebug") {
            storeFile = file(
                System.getenv("KDKMP_SIGNING_KEY_FILE")
                    ?: "${System.getProperty("user.home")}/.android/kdkmp-kit.keystore"
            )
            storePassword = "kdkmpkit2026"
            keyAlias = "kdkmpkit"
            keyPassword = "kdkmpkit2026"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("stableDebug")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
