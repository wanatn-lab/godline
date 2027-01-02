plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.waterpipe"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.momyishere"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "1.6.0"
    }

    signingConfigs {
        create("thai") {
            val ks = System.getenv("GL_KS")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("GL_KS_PASS")
                keyAlias = System.getenv("GL_KS_ALIAS") ?: "godline"
                keyPassword = System.getenv("GL_KS_PASS")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".kaijupreview"
            versionNameSuffix = "-preview"
        }
        release {
            signingConfig = signingConfigs.getByName("thai")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    lint {
        abortOnError = true
        checkReleaseBuilds = false
        warningsAsErrors = false
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation("org.json:json:20180813")
}
