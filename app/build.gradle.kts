plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
    kotlin("plugin.serialization") version "2.1.0"
}

android {
    namespace = "com.brayandeveloper.tuyyojoyeria"
    compileSdk = 36 // Cambiado de 36 a 35 (versión estable actual)

    defaultConfig {
        applicationId = "com.brayandeveloper.tuyyojoyeria"
        minSdk = 24 // Recomendado aumentar de 23 a 24
        targetSdk = 35 // Cambiado de 36 a 35
        versionCode = 4
        versionName = "1.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Mover la configuración KSP fuera de defaultConfig
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose BOM - asegúrate de que esté definido en libs.versions.toml
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Firebase BOM - asegúrate de que esté definido en libs.versions.toml
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.storage)

    // Google Sign-In
    implementation(libs.google.signin)

    // QR Code - Verifica que estas librerías estén en libs.versions.toml
    implementation(libs.zxing.core)
    implementation(libs.zxing.android)

    // ML Kit for Barcode Scanning (versión actualizada)
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    // PDF Generation
    implementation(libs.itext.core)

    // Camera X
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    // Versión actualizada de camera-mlkit-vision
    implementation("androidx.camera:camera-mlkit-vision:1.4.0-rc01")

    // Work Manager
    implementation(libs.androidx.work.runtime.ktx)

    // Hilt Dependency Injection
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.hilt.compiler)

    // Image Loading
    implementation(libs.coil.compose)

    // JSON Parsing
    implementation(libs.gson)

    // Kotlinx Serialization (versión actualizada)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1")

    // Google AdMob (versión actualizada)
    implementation("com.google.android.gms:play-services-ads:23.5.0")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}