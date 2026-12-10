import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

// Single version source shared with Xcode (MARKETING_VERSION / CURRENT_PROJECT_VERSION).
val appVersion = Properties().apply {
    rootProject.file("iosApp/Configuration/Config.xcconfig").reader().use(::load)
}

android {
    namespace = "app.bazilo"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "app.bazilo"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersion.getProperty("CURRENT_PROJECT_VERSION").toInt()
        versionName = appVersion.getProperty("MARKETING_VERSION")
    }

    buildFeatures {
        buildConfig = true
    }

    // Debug builds always use Google's test ads, so the owner never clicks a real ad.
    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_INTERSTITIAL", "\"ca-app-pub-3940256099942544/1033173712\"")
        }
        release {
            // Signing is issue #20.
            isMinifyEnabled = false
            manifestPlaceholders["admobAppId"] = "ca-app-pub-8477009524745448~8212829524"
            buildConfigField("String", "ADMOB_INTERSTITIAL", "\"ca-app-pub-8477009524745448/7890230046\"")
        }
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.androidx.activity.compose)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.kotlinx.coroutines.core)
}
