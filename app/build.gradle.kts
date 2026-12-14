
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.alfran.golzera"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.alfran.golzera"
        minSdk = 26
        targetSdk = 35

        versionCode = 11
        versionName = "1.1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "SUPABASE_URL",
            "\"https://gdhiiftjazombkydljbz.supabase.co\""
        )

        buildConfigField(
            "String",
            "SUPABASE_KEY",
            "\"sb_publishable_oify67-46yZ1BIGbh5u34w_KJqmPlLo\""
        )
    }

    signingConfigs {
        create("release") {
            storeFile = file("golzera-release.jks")
            storePassword =
                System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
            keyAlias =
                System.getenv("ANDROID_KEY_ALIAS") ?: ""
            keyPassword =
                System.getenv("ANDROID_KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")

    implementation("androidx.compose.ui:ui:1.8.2")
    implementation("androidx.compose.ui:ui-tooling-preview:1.8.2")
    implementation("androidx.compose.material3:material3:1.3.2")

    // Transmissão RTMP/RTMPS para Facebook Live com composição OpenGL do placar
    implementation("com.github.pedroSG94.RootEncoder:library:2.8.2")

    // CameraX
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")

    // Gravação de vídeo e áudio
    implementation("androidx.camera:camera-video:1.4.2")

    // Sobreposição gráfica nos quadros da câmera
    implementation("androidx.camera:camera-effects:1.4.2")

    debugImplementation("androidx.compose.ui:ui-tooling:1.8.2")
}
