plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.altabus.motorista"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.altabus.motorista"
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
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    // Biblioteca do Google para pegar o GPS
    implementation("com.google.android.gms:play-services-location:21.0.1")
    // Biblioteca para fazer requisições de internet (comunicar com Supabase)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Biblioteca para ler e criar JSON facilmente
    implementation("com.google.code.gson:gson:2.10.1")
}