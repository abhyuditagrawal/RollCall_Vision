plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.vision.rollcall_vision"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vision.rollcall_vision"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // Existing dependencies
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // Your custom dependencies
    implementation("com.google.android.material:material:1.9.0")
    implementation("androidx.core:core-splashscreen:1.0.1")

    // ↓↓↓ ADD ALL FIREBASE DEPENDENCIES BELOW ↓↓↓

    // Firebase BoM (Bill of Materials) - manages all Firebase library versions
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))

    // Firebase Authentication - for sign up and login
    implementation("com.google.firebase:firebase-auth")

    // Cloud Firestore - for database (user data, timetables, attendance)
    implementation("com.google.firebase:firebase-firestore")

    // Firebase Storage - for storing timetable images
    implementation("com.google.firebase:firebase-storage")

    // Firebase Analytics - optional but recommended for tracking
    implementation("com.google.firebase:firebase-analytics")
}
