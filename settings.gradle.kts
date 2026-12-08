rootProject.name = "bazilo"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

include(":androidApp", ":composeApp", ":core", ":data", ":ui")
include(":games:outsider")
include(":games:time-bomb")
include(":games:pantomime")
include(":games:bussen")
