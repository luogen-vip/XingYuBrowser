plugins {
    id("com.android.application")
}

android {
    namespace = "com.luogen.xingyu"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.luogen.xingyu.browser"
        minSdk = 26
        targetSdk = 34
        versionCode = 5
        versionName = "1.0.4"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
        resourceConfigurations += listOf("zh", "en")
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore/xingyu-release.p12")
            storePassword = "luogen1793"
            keyAlias = "luogen"
            keyPassword = "luogen1793"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf("META-INF/DEPENDENCIES", "META-INF/LICENSE", "META-INF/NOTICE", "META-INF/*.kotlin_module")
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation("org.mozilla.geckoview:geckoview:140.0.20250707120347")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.documentfile:documentfile:1.0.1")
}
