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
        versionCode = 3
        versionName = "0.1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // 簽章比照 AetherFiles：CI 有 secrets 就用正式金鑰，
    // 沒有就用 repo 內的開源 fallback 金鑰（signing/ 目錄，CI 解碼後以環境變數傳入）。
    val envKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    val fallbackKeystoreFile = file("${rootDir}/signing/aetherdynamic-fallback.keystore")

    signingConfigs {
        create("release") {
            val envFile = envKeystorePath?.takeIf { it.isNotBlank() }?.let { file(it) }
            when {
                envFile != null && envFile.exists() -> {
                    storeFile = envFile
                    storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: "aetherdynamic2026"
                    keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "aetherdynamic"
                    keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: storePassword
                    // fallback 金鑰是 PKCS12；JDK 的 PKCS12 實作也能讀 JKS，兩種都相容
                    storeType = "PKCS12"
                }
                fallbackKeystoreFile.exists() -> {
                    storeFile = fallbackKeystoreFile
                    storePassword = "aetherdynamic2026"
                    keyAlias = "aetherdynamic"
                    keyPassword = "aetherdynamic2026"
                    storeType = "PKCS12"
                }
                else -> {
                    val debugConfig = signingConfigs.getByName("debug")
                    storeFile = debugConfig.storeFile
                    storePassword = debugConfig.storePassword
                    keyAlias = debugConfig.keyAlias
                    keyPassword = debugConfig.keyPassword
                }
            }
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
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
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
