import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.aether.dynamic"
    compileSdk = 36
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.aether.dynamic"
        minSdk = 29
        targetSdk = 36
        versionCode = 19
        versionName = "0.5.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 正式簽章：只接受 CI 由 GitHub Secrets 注入的 keystore
    // （ANDROID_KEYSTORE_PATH / ANDROID_KEYSTORE_PASSWORD /
    //  ANDROID_KEY_ALIAS / ANDROID_KEY_PASSWORD，且 workflow 必須
    //  設定 ANDROID_SIGNING_FORMAL=true）。repo 內不放任何金鑰與密碼；
    // 舊 fallback 金鑰已公開，視同外洩，永不重用。
    val envKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    val formalSigning = System.getenv("ANDROID_SIGNING_FORMAL") == "true"

    signingConfigs {
        create("release") {
            val envFile = envKeystorePath?.takeIf { it.isNotBlank() }?.let { file(it) }
            if (formalSigning && envFile != null && envFile.exists()) {
                storeFile = envFile
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "aetherdynamic"
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: storePassword
                storeType = System.getenv("ANDROID_KEYSTORE_TYPE") ?: "PKCS12"
            }
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    // 缺正式簽章 secrets 時，Release 建置明確失敗並說明，不靜默用其他金鑰
    gradle.taskGraph.whenReady {
        val releaseRequested = allTasks.any {
            it.name.contains("Release") && !it.name.contains("Test")
        }
        if (releaseRequested && !formalSigning) {
            throw GradleException(
                "缺少正式簽章：請在 GitHub repo Settings > Secrets and variables > Actions " +
                    "設定 ANDROID_KEYSTORE_BASE64 / ANDROID_KEYSTORE_PASSWORD / " +
                    "ANDROID_KEY_ALIAS / ANDROID_KEY_PASSWORD，並由 workflow 設定 " +
                    "ANDROID_SIGNING_FORMAL=true。步驟見 README「正式簽章」。"
            )
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            applicationIdSuffix = ""
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.savedstate.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
