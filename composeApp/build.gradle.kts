plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    android {
        namespace = "app.bazilo.composeapp"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        withHostTest {}
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }
    // Desktop JVM for the preview window and the recorded play-throughs only; never shipped.
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core)
            implementation(projects.data)
            implementation(projects.ui)
            implementation(projects.games.outsider)
            implementation(projects.games.timeBomb)
            implementation(projects.games.pantomime)
            implementation(projects.games.bussen)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.navigation3.ui)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
        }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
        }
    }
}

compose.desktop.application {
    mainClass = "app.bazilo.MainKt"
}

// Scripted play-throughs (jvmTest, app.bazilo.playthrough) with frames, key frames and videos in build/recordings.
val jvmTest = tasks.named<Test>("jvmTest")
tasks.register<Test>("recordPlaythroughs") {
    group = "verification"
    description = "Plays every game on the desktop target and records it to build/recordings."
    testClassesDirs = jvmTest.get().testClassesDirs
    classpath = jvmTest.get().classpath
    useJUnit()
    filter { includeTestsMatching("app.bazilo.playthrough.*") }
    val recordings = layout.buildDirectory.dir("recordings")
    systemProperty("bazilo.recordings", recordings.get().asFile.absolutePath)
    outputs.dir(recordings)
    outputs.upToDateWhen { false }
}

// Raw app screens for the store listings (StoreShotsTest), framed by scripts/store-screenshots.py.
tasks.register<Test>("storeShots") {
    group = "verification"
    description = "Captures the store screenshot screens to docs/store/screenshots/raw."
    testClassesDirs = jvmTest.get().testClassesDirs
    classpath = jvmTest.get().classpath
    useJUnit()
    filter { includeTestsMatching("app.bazilo.playthrough.StoreShotsTest") }
    systemProperty("bazilo.storeShots", rootProject.file("docs/store/screenshots/raw").absolutePath)
    outputs.upToDateWhen { false }
}
