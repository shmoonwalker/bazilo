# Toolchain and project setup

Issue #13. Versions live in [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml) and the Gradle wrapper; this page mirrors them.

## Supported toolchain
| Tool | Version |
|---|---|
| JDK | 21 (Temurin in CI) |
| Gradle (wrapper) | 9.9.3 |
| Kotlin | 2.5.0 |
| Compose Multiplatform | 1.13.0 (Material 3 1.13.0) |
| Android Gradle Plugin | 9.5.3 |
| Android compileSdk | 37.1 (required by Compose 1.13 / androidx dependencies) |
| Android targetSdk / minSdk | 36 / 26 (Android 8.0) |
| iOS deployment target | 16.0 |
| Xcode | 26.x (CI: `macos-26` runner default) |

OS minimums were decided on 2026-12-08 (see [decisions](../product/decisions.md)); change them in `libs.versions.toml` (Android) and `iosApp/Configuration/Config.xcconfig` (iOS).

App version: `MARKETING_VERSION` (0.1.0) and `CURRENT_PROJECT_VERSION` (1) in `iosApp/Configuration/Config.xcconfig` are the single source; Android `versionName`/`versionCode` are read from that file.

## Layout
| Path | What |
|---|---|
| `:androidApp` | Android application: `MainActivity`, manifest, build types. Thin; shows `App()` |
| `:composeApp` | Shared Compose UI (`App()`), iOS `MainViewController`, builds the `ComposeApp` iOS framework |
| `:core` | Pure Kotlin, no Compose; `commonTest` runs on the JVM host and the iOS simulator |
| `iosApp/` | Xcode project hosting the `ComposeApp` framework (not a Gradle module) |

AGP 9 no longer allows an Android application inside a Kotlin Multiplatform module, so the Android entry point lives in `:androidApp` and `:composeApp`/`:core` use the `com.android.kotlin.multiplatform.library` plugin.

## Android
Android Studio: open the repository root, set Gradle JDK to 21 (Settings > Build Tools > Gradle), let it create `local.properties` with `sdk.dir` (or write it yourself; it is gitignored). Run the `androidApp` configuration.

```sh
./gradlew :androidApp:assembleDebug   # androidApp/build/outputs/apk/debug/androidApp-debug.apk
./gradlew :androidApp:installDebug    # to a connected device/emulator
```

## iOS (macOS only)
Open `iosApp/iosApp.xcodeproj` in Xcode, pick an iOS simulator, Run. The first build runs Gradle (`:composeApp:embedAndSignAppleFrameworkForXcode`) and takes a few minutes. For a device, set `TEAM_ID` in `Config.xcconfig` locally.

```sh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
  -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build
```

## Tests
```sh
./gradlew :core:testAndroidHostTest      # JVM host, any OS
./gradlew :core:iosSimulatorArm64Test    # macOS only
./gradlew :core:allTests                 # both where supported
```
On Linux, iOS Kotlin compiles (`compileKotlinIos*`) but framework linking and simulator tests are skipped.

## Code style
[ktlint](https://pinterest.github.io/ktlint/) via the `org.jlleitschuh.gradle.ktlint` plugin, applied to every Gradle project from the root `build.gradle.kts` (all source sets, including iOS and tests, plus `*.gradle.kts`). Rules live in [`.editorconfig`](../../.editorconfig); `@Composable` functions may be PascalCase. Generated sources and `game-lab/` are not linted.

```sh
./gradlew ktlintCheck    # what CI runs; also part of ./gradlew check
./gradlew ktlintFormat   # auto-fix what can be fixed, then re-run the check
```

## Dependency updates
Dependabot (`.github/dependabot.yml`) opens weekly PRs: one for Gradle dependencies, one for GitHub Actions. Kotlin, Compose Multiplatform and AGP arrive as their own grouped PR (`kotlin-compose-agp`) because they must move together:
- Kotlin and Compose Multiplatform: check the Compose release notes for the Kotlin version it supports; the Compose compiler plugin uses the `kotlin` version.
- AGP: check its required Gradle version (wrapper) and compileSdk; raising compileSdk (and `compileSdkMinor`) may be required by newer androidx/Compose AARs.
- Update the Kotlin version in `game-lab/` (README and the CI download) and the table above in the same PR.
Merge only with CI green; if the group does not build, close it and upgrade by hand.

## CI
`.github/workflows/ci.yml` on pull requests and pushes to `main` (doc-only changes skipped):
- `android` (ubuntu-latest): `ktlintCheck`, `:core:testAndroidHostTest`, `:androidApp:assembleDebug`, then the `game-lab/` host suites on the Kotlin 2.5.0 CLI (downloaded from the GitHub release, SHA-256 checked, cached); uploads the debug APK and test reports.
- `ios` (macos-26): `:core:iosSimulatorArm64Test`, simulator `xcodebuild`; uploads test reports.

Build and tests only; no signing or distribution.
