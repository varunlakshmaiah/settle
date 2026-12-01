# Third-party notices

This file attributes works included in Settle. It does not replace `LICENSE`;
Settle's own code, documentation, designs, and original artwork are licensed
under the Apache License, Version 2.0.

Status: **preliminary index**. Runtime dependency versions, transitive
artifacts, and packaged notices should be completed before a public release
APK is promoted.

## Bundled fonts

All of the following fonts are bundled under the SIL Open Font License,
Version 1.1. Their full license texts are in
`android/app/src/main/assets/licenses/`.

| Font | License file |
|---|---|
| Archivo | `Archivo-OFL.txt` |
| Atkinson Hyperlegible Next | `AtkinsonHyperlegibleNext-OFL.txt` |
| Bricolage Grotesque | `BricolageGrotesque-OFL.txt` |
| Courier Prime | `CourierPrime-OFL.txt` |
| DM Sans | `DMSans-OFL.txt` |
| Fraunces | `Fraunces-OFL.txt` |
| Instrument Serif | `InstrumentSerif-OFL.txt` |
| Inter | `Inter-OFL.txt` |
| JetBrains Mono | `JetBrainsMono-OFL.txt` |
| Nunito | `Nunito-OFL.txt` |
| Space Grotesk | `SpaceGrotesk-OFL.txt` |

The fonts may be subsetted or trimmed for size. Their exact upstream
versions, source files, and hashes are recorded during the asset-provenance
pass before release.

## Icons

Settle's icons are Lucide 1.66.0 paths (ISC). The bundled notice is
`android/app/src/main/assets/licenses/Lucide-ISC.txt`, which also includes
the Feather MIT notice referenced by Lucide.

## Runtime libraries

The declared runtime dependencies are AndroidX libraries from Google Maven,
including Compose, Activity, and Lifecycle. They are Apache-2.0 licensed.
Their upstream license notices are available from their published artifacts.

## Build, test, and tooling dependencies

- JUnit 4 is used for unit tests under the Eclipse Public License 1.0.
- AndroidX Test, Espresso, and the Android test runner are used for
  instrumentation tests under the Apache License, Version 2.0.
- The Gradle wrapper distribution is Apache-2.0 licensed.
- Android SDK, build tools, and Android Gradle Plugin are build tools and
  are not shipped in the APK.

## Assets and design inputs

- Design mockups and reference markup in `design/reference/` are project
  design inputs.
- Android-test screenshots are generated from synthetic data and are not
  user content.
- Any third-party artwork, vectors, or screenshots added later must be
  listed here with their source and license before release.

## Not included

Settle declares no `android.permission.INTERNET`. No Firebase, Google Play
Services, advertising, analytics, or crash-reporting dependency is declared
in `android/app/build.gradle.kts`. A transitive and packaged-artifact review
is still required before claiming complete dependency compliance.