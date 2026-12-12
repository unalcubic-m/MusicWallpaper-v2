plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.lucasvinicius.musicwallpaper2"
    compileSdk {
        version = release(37)
    }

    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.lucasvinicius.musicwallpaper2.personal"
        minSdk = 29
        targetSdk = 37
        versionCode = providers.gradleProperty("personalVersionCode").orNull?.toInt() ?: 27
        versionName = "3.3.1-personal"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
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
    constraints {
        implementation("com.google.guava:guava:33.8.0-android") {
            because("CVE-2026-102554 affects older transitive Media3 versions of Guava")
        }
    }
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation("androidx.test:runner:1.7.0")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.11.1")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
}