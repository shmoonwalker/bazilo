# CI/CD and mobile distribution plan

## Continuous integration (M04)
Once a real Gradle/Kotlin Multiplatform project exists, add GitHub Actions for pull requests and main pushes. Pin supported toolchain versions; use Gradle wrapper, caching and least-privilege permissions. Run shared unit tests, formatting/static analysis (evaluate ktlint and Detekt), Android debug build on Linux, and iOS simulator compile/tests on macOS with appropriate Xcode. Publish test reports and debug artifacts. Confirm actual Gradle tasks before wiring them. Avoid workflows that fail against an empty repository.

Status: initial workflow `.github/workflows/ci.yml` exists (#13) — shared tests, Android debug APK, iOS simulator tests and build; no distribution. See [toolchain](../development/toolchain.md).

## Repository workflow
Use main as stable branch; short-lived feature branches and PRs. Add required CI checks after successful runs. Evaluate Dependabot when dependency manifests exist. Keep releases tagged and documented. No deployment on every PR.

## Beta and release (M08, preparation during foundation)
Android: signed AAB, Google Play internal testing, then required testing tracks and production review.
iOS: signed archive, App Store Connect/TestFlight, then production review.
Use manually dispatched or tagged release workflows and environment approval where supported. Evaluate Fastlane or native tooling. Store credentials in GitHub Secrets or protected environments, never repository files. Verify app IDs, signing keys, certificates, provisioning and store accounts before enabling distribution. Keep signing keys backed up securely.

## Cost and security
Private repository runner quotas, especially macOS minutes, must be checked before enabling frequent iOS builds. Restrict release secrets from untrusted PRs; redact logs. No backend hosting, Docker or cloud deployment for offline V1.

## Acceptance
CI passes for both targets; tests and artifacts accessible; beta builds install on physical devices; release workflow requires explicit approval and uses secured signing; store requirements rechecked at submission. No live CI or deployment is configured until prerequisites exist.
