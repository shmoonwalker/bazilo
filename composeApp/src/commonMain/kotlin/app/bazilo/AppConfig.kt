package app.bazilo

/**
 * App identity shown in Settings (S18).
 * Keep [VERSION] in sync with `iosApp/Configuration/Config.xcconfig` MARKETING_VERSION
 * and the Android `versionName` derived from that file.
 */
object AppConfig {
    const val NAME = "Bazilo"
    const val VERSION = "0.1.0"

    /** Short OFL notice for bundled fonts (full text in `:ui` licences/). */
    const val FONT_LICENCES =
        "Outfit and DM Sans are licensed under the SIL Open Font License, Version 1.1."
}
