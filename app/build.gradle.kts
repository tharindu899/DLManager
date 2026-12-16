plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Set by release.yml: -PappVersion=1.00.3 -PappVersionCode=103, env RELEASES_REPO, KEYSTORE_PATH, STORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD
val appVersionName = (project.findProperty("appVersion") as String?) ?: "0.3.0"
val appVersionCode = (project.findProperty("appVersionCode") as String?)?.toIntOrNull() ?: 1
val keystorePath: String? = System.getenv("KEYSTORE_PATH")
val releasesRepo = System.getenv("RELEASES_REPO") ?: ""

android {
    namespace = "com.example.paperdl"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.paperdl"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName
        // In-app updater: which public GitHub repo's releases to check.
        buildConfigField("String", "UPDATE_REPO", "\"$releasesRepo\"")
    }

    // Release signing comes from GitHub secrets (see release.yml). Same keystore as CashNest can be reused.
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("STORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        // Debug builds install side by side with the signed release app (separate package + name).
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = false
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
}
