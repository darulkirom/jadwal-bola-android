plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

fun env(name: String, default: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: default

android {
    namespace = "com.darulkirom.jadwalbola"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.darulkirom.jadwalbola"
        minSdk = 26
        targetSdk = 34
        versionCode = env("VERSION_CODE", "1").toInt()
        versionName = env("VERSION_NAME", "1.0.0")

        // Base URL API (Cloudflare Worker jadwal-bola-api). Bisa dioverride lewat env API_BASE.
        val apiBase = env("API_BASE", "https://bola.catatan.dpdns.org")
        buildConfigField("String", "API_BASE", "\"$apiBase\"")
    }

    // Release sengaja TIDAK punya signingConfig: APK di-sign di GitHub Actions
    // pakai AOSP testkey lewat apksigner.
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")

    implementation("io.coil-kt:coil-compose:2.6.0")
}
