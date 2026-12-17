import kotlin.math.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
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
        versionCode = 36
        versionName = "0.6.30"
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
            versionNameSuffix = "-send-preview"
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
    implementation("io.github.webrtc-sdk:android:150.7871.10")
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

val tonesDir = layout.buildDirectory.dir("generated/bolivar-tones")
val generateChatTones by tasks.registering {
    outputs.dir(tonesDir)
    doLast {
        val raw = tonesDir.get().dir("raw").asFile.apply { mkdirs() }
        val rate = 22050
        for ((name, notes) in mapOf("retro_echo" to listOf(735,510), "retro_bell" to listOf(990,1320,990), "retro_pop" to listOf(620,930))) {
            val samples = notes.size * 4100
            val wave = ByteBuffer.allocate(44+samples*2).order(ByteOrder.LITTLE_ENDIAN)
            wave.put("RIFF".toByteArray()).putInt(36+samples*2).put("WAVEfmt ".toByteArray())
            wave.putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate*2).putShort(2).putShort(16)
            wave.put("data".toByteArray()).putInt(samples*2)
            for (note in notes) for (i in 0 until 4100) {
                val t=i.toDouble()/rate
                val phase=2*PI*note*t*(1.0+when(name) {
                    "retro_echo" -> -0.72*t
                    "retro_pop" -> 0.9*t
                    else -> 0.0
                })
                val env=minOf(1.0,i/115.0,(4099-i)/390.0)*exp(-8*t)
                wave.putShort(((sin(phase)+0.26*sin(phase*2))*env*20000).toInt().toShort())
            }
            raw.resolve("$name.wav").writeBytes(wave.array())
        }
    }
}
android.sourceSets.getByName("main").res.directories.add(tonesDir.get().asFile.path)
tasks.named("preBuild").configure { dependsOn(generateChatTones) }
