# Android release (signed App Bundle)

Issue #20. The workflow `.github/workflows/android-release.yml` (manual run) builds a signed `.aab` for Google Play. The version comes from `iosApp/Configuration/Config.xcconfig` (`MARKETING_VERSION` → `versionName`, `CURRENT_PROJECT_VERSION` → `versionCode`). Raise `CURRENT_PROJECT_VERSION` before each new upload: Play refuses a version code it has seen before.

Without the signing secrets, `./gradlew :androidApp:bundleRelease` still builds, but unsigned (fine for local checks, not for Play).

## One-time setup (owner, on a Mac)

1. Create the upload key. Pick a strong password and use it for both the keystore and the key when asked:

   ```sh
   keytool -genkeypair -v -keystore bazilo-upload.jks -alias bazilo-upload -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Back up `bazilo-upload.jks` and the password in your password manager. Never commit the file (`*.jks` is in `.gitignore`). If you lose it, Play support has to reset the upload key.
3. Copy the keystore as base64:

   ```sh
   base64 -i bazilo-upload.jks | pbcopy
   ```

4. On GitHub: repo **Settings > Secrets and variables > Actions > New repository secret**, add:

   | Secret | Value |
   |---|---|
   | `ANDROID_UPLOAD_KEYSTORE_B64` | the base64 text from step 3 |
   | `ANDROID_UPLOAD_KEYSTORE_PASSWORD` | the keystore password |
   | `ANDROID_UPLOAD_KEY_ALIAS` | `bazilo-upload` |
   | `ANDROID_UPLOAD_KEY_PASSWORD` | the key password (same as the keystore password if you used one) |

## Each release

1. GitHub **Actions > Android release > Run workflow** (on `main`). If a secret is missing, the first step fails and names it.
2. Open the finished run and download the artifact **bazilo-release-aab** (a zip with the `.aab`).
3. Play Console > Bazilo > **Testing > Closed testing** > create or pick a track > **Create new release** > upload the `.aab`. The first time, accept Play App Signing (Google keeps the app signing key; your file is only the upload key).
4. Add testers (an email list or Google Group) on the track's **Testers** tab, save, send the release for review, then share the opt-in link with friends.
