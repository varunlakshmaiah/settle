# Releasing Settle

This is a maintainer-only process. Contributors do not need a signing key.

## Before a release

1. Confirm the version code and version name in
   `android/app/build.gradle.kts`.
2. Add the release notes to `CHANGELOG.md`.
3. Add the Fastlane changelog at
   `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` before
   tagging.
4. Ensure the tree is clean and all required checks pass.
5. Complete the project's real-phone and SMS safety gates for that release.

## Build and sign

Build the unsigned release APK from the clean tag:

```sh
cd android
./gradlew clean assembleRelease --no-daemon
```

Sign the exact unsigned artifact privately with `apksigner`:

```sh
apksigner sign --out settle-<version>.apk app/build/outputs/apk/release/app-release.apk
apksigner verify --verbose --print-certs settle-<version>.apk
```

Publish:

- the signed APK
- its SHA-256 checksum
- release notes
- the public certificate fingerprint
- validation status

Do not publish passwords, key files, signing properties, or private commands
that contain them.

## Versioning

- `versionCode` must always increase.
- `versionName` must match the release tag.
- Tags use the form `vX.Y.Z`.
- Do not move an existing tag.

## Phone gate

A release is not production-ready merely because it builds and tests pass.
Real-phone checks, calls, SMS, and default-SMS spare-phone checks must be
completed and documented before promoting a release.