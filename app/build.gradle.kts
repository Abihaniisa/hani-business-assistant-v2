plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.abihaniisa.hani"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.abihaniisa.hani"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("hani") {
            val keystorePath = System.getenv("HANI_KEYSTORE_FILE")
                ?: throw GradleException("HANI_KEYSTORE_FILE is not set")

            storeFile = file(keystorePath)
            storePassword = System.getenv("HANI_STORE_PASSWORD")
                ?: throw GradleException("HANI_STORE_PASSWORD is not set")
            keyAlias = System.getenv("HANI_KEY_ALIAS")
                ?: throw GradleException("HANI_KEY_ALIAS is not set")
            keyPassword = System.getenv("HANI_KEY_PASSWORD")
                ?: throw GradleException("HANI_KEY_PASSWORD is not set")
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("hani")
        }

        release {
            signingConfig = signingConfigs.getByName("hani")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.google.gson)
    debugImplementation(libs.androidx.ui.tooling)
}
