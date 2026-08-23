import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.isFile) {
        localPropertiesFile.inputStream().use(::load)
    }
}

val mapsApiKey = (
    providers.gradleProperty("MAPS_API_KEY").orNull
        ?: localProperties.getProperty("MAPS_API_KEY")
        ?: ""
    ).trim()
val mapsApiKeyConfigured = mapsApiKey.isNotBlank() &&
    mapsApiKey != "YOUR_API_KEY" &&
    mapsApiKey != "DEFAULT_API_KEY"

android {
    namespace = "org.dogathon.fosterflow"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.dogathon.fosterflow"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0-demo"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey.ifBlank { "MAPS_API_KEY_NOT_CONFIGURED" }
        buildConfigField("boolean", "MAPS_API_KEY_CONFIGURED", mapsApiKeyConfigured.toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    lint {
        // Versions are intentionally pinned to the compileSdk 35 hackathon toolchain.
        disable += "GradleDependency"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")

    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    // Pinned to the official release aligned with this compileSdk 35 / Compose toolchain.
    implementation("com.google.maps.android:maps-compose:6.4.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
