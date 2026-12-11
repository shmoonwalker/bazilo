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

    // Upload key from env (android-release.yml); without it release builds unsigned so local/CI builds keep working.
    val keystorePath = System.getenv("ANDROID_UPLOAD_KEYSTORE_PATH")
    val uploadSigning =
        keystorePath?.takeIf { it.isNotBlank() }?.let {
            signingConfigs.create("upload") {
                storeFile = file(it)
                storePassword = System.getenv("ANDROID_UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_UPLOAD_KEY_PASSWORD")
            }
        }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = uploadSigning
        }
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(libs.androidx.activity.compose)
}
