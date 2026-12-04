plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.studywithme.android"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.studywithme.android"
        minSdk = 26
        // targetSdk 36 avoids Android 17 (API 37) Local Network Protection blocking emulator 10.0.2.2 / LAN backend
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080/\"")
        buildConfigField("String", "WS_CHAT_URL", "\"ws://10.0.2.2:8080/ws-chat\"")
    }

    buildTypes {
        release {
            val prodApiUrl = (project.findProperty("API_BASE_URL") as String?) ?: "https://api.studywithme.vn/"
            val prodWsUrl = (project.findProperty("WS_CHAT_URL") as String?) ?: "wss://api.studywithme.vn/ws-chat"
            buildConfigField("String", "API_BASE_URL", "\"$prodApiUrl\"")
            buildConfigField("String", "WS_CHAT_URL", "\"$prodWsUrl\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.recyclerview)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
