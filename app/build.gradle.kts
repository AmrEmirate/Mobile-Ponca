plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.secrets.gradle)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "id.amr.poncaabsensi"
    compileSdk = 37

    defaultConfig {
        applicationId = "id.amr.poncaabsensi"
        minSdk = 24
        targetSdk = 37
        versionCode = 216
        versionName = "2.1.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
    lint {
        disable.add("UseTomlInstead")
        disable.add("UnusedResources")
        disable.add("IconLocation")
        disable.add("UseKtx")
        disable.add("GradleDependency")
        disable.add("NewerVersionAvailable")
        disable.add("OldTargetApi")
        disable.add("ObsoleteSdkInt")
        abortOnError = false
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.material)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.navigation.compose)
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.biometric)
    implementation("androidx.core:core-splashscreen:1.2.0")
    
    // CameraX
    val cameraxVersion = "1.6.1"
    implementation("androidx.camera:camera-core:${cameraxVersion}")
    implementation("androidx.camera:camera-camera2:${cameraxVersion}")
    implementation("androidx.camera:camera-lifecycle:${cameraxVersion}")
    implementation("androidx.camera:camera-view:${cameraxVersion}")
    
    // Google Play Services Location & Maps
    implementation("com.google.android.gms:play-services-location:21.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.11.0")
    implementation(libs.maps.compose)
    implementation(libs.play.services.maps)
    
    // Coil for images
    implementation("io.coil-kt:coil-compose:2.7.0")
    
    // ML Kit Face Detection for Liveness
    implementation("com.google.mlkit:face-detection:16.1.7")
    
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    
    implementation(libs.androidx.ui.tooling)
}