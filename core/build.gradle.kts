plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "app.bazilo.core"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        withHostTest {}
    }
    iosArm64()
    iosSimulatorArm64()
    // Desktop JVM for tests and recordings only (README, "See the app without a phone"); never shipped.
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
        }
        commonTest {
            // Prototypes compiled into the tests to prove real games fit the plug.
            kotlin.srcDir("../game-lab/only-if-i-say/src")
            kotlin.srcDir("../game-lab/code-crackers/src")
            kotlin.srcDir("../game-lab/last-pebble/src")
            kotlin.srcDir("../game-lab/twin-spot/src")
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}
