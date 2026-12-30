plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.sonali.aipersonalassistant"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.sonali.aipersonalassistant"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    // Hilt dependency injection
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.11.0")

// Gson Converter
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

// Logs API calls in Logcat (version matches the OkHttp used by Retrofit 2.11.0)
    implementation("com.squareup.okhttp3:logging-interceptor:3.14.9")

// ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")

// Lifecycle
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

// RecyclerView
    implementation("androidx.recyclerview:recyclerview:1.3.2")

// Markdown formatting in AI replies
    implementation("io.noties.markwon:core:4.6.2")

// WorkManager
    implementation("androidx.work:work-runtime-ktx:2.10.5")
}