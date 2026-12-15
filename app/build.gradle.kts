plugins {
    id("com.google.gms.google-services") version "4.4.3" apply false
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Do not enable FCM until our Mattermost proxy is configured.
if (providers.gradleProperty("bolivarPush").orNull == "true") {
    require(file("google-services.json").isFile) { "Missing Bolivar Firebase config" }
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "ru.example.teamchat"
    compileSdk = 37

    defaultConfig {
        applicationId = "ru.example.teamchat"
        minSdk = 26
        targetSdk = 37
        versionCode = 22
        versionName = "0.6.16"
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("ANDROID_KEYSTORE_PATH") ?: "release-keystore.jks")
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
            keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: ""
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    for (module in listOf("camera-camera2","camera-lifecycle","camera-video","camera-view")) {
        implementation("androidx.camera:$module:1.4.2")
    }
    implementation("com.google.firebase:firebase-messaging:24.1.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    val composeBom = platform("androidx.compose:compose-bom:2026.08.00")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.core:core-ktx:1.17.0")
}
