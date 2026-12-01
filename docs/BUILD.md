# Building Settle

This guide is for contributors. It does not require Android Studio, a phone, or
a signing key.

## Requirements

- JDK 17. Android Gradle Plugin 9.5.3 requires JDK 17.
- Android SDK with:
  - `platforms;android-37`
  - `build-tools;36.0.0`
  - `platform-tools` (optional, for `adb`)
- Gradle wrapper 9.9.3, included in the repository.

Set `ANDROID_HOME`, or create an ignored `android/local.properties` file:

```properties
sdk.dir=/path/to/Android/sdk
```

The JDK can be provided through `JAVA_HOME` or your shell's normal `java`.

## First build

```sh
cd android
./gradlew --no-daemon testDebugUnitTest
```

The first build downloads dependencies from Google Maven and Maven Central.

## Normal checks

```sh
cd android
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon lintDebug
./gradlew --no-daemon assembleDebug
./gradlew --no-daemon assembleRelease
./gradlew --no-daemon assembleDebugAndroidTest
```

`assembleRelease` produces an unsigned APK when no private signing material is
present. That is expected for contributors.

## Device tests

Device tests run on an emulator only:

```sh
cd android
./device-tests.sh emulator-5554
```

The helper refuses any serial that does not begin with `emulator-`. Never run
`connectedAndroidTest` on a machine with a personal phone attached.

## Release builds

Official release signing uses a private key outside this repository. A
contributor build is unsigned. See [RELEASING.md](RELEASING.md) for the
maintainer process.