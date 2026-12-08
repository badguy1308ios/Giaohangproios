plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val versionCodeOffset = rootProject.file("version-code-offset.txt").readText().trim().toInt()
val ciBuildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.plus(versionCodeOffset)

android {
    namespace = "com.example.giaohangpro"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.giaohangpro.capturetest"
        minSdk = 24
        targetSdk = 35
        versionCode = ciBuildNumber ?: 1
        versionName = if (ciBuildNumber != null) "1.0.$ciBuildNumber" else "1.0-dev"
    }

    // Ký mọi APK bằng cùng một key trong repo để các bản GitHub Actions
    // có thể cài đè/nâng cấp lên nhau mà không bị xung đột chữ ký.
    signingConfigs {
        create("persistentDebug") {
            storeFile = file("keystore/giaohangpro-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("persistentDebug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("org.maplibre.gl:android-sdk:11.8.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
