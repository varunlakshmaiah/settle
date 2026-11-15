# M0 checklist: skeleton

Done when: a Compose app builds, installs, registers as a launcher and shows the clock. The escape route works.

Run on a real phone. Record the phone model, Android version and date for each run.

Runs so far:

- Emulator: Medium Phone, API 37, 2026-11-11.
- Real phone: test phone, Android 16 (API 36), gesture navigation, 2026-11-11. Driven over adb (taps and key events), not by hand.

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 1 | `./gradlew assembleDebug` succeeds | | Pass | |
| 2 | `./gradlew installDebug` installs the app | | Pass | Pass |
| 3 | Settle is listed under Settings > Apps > Default apps > Home app and can be chosen | L-1 | Pass | Pass |
| 4 | With Settle as the home app, pressing Home from another app shows the clock and date | L-3, R-1 | Pass | Pass |
| 5 | The clock changes when the minute changes, and is correct after the screen has been off for a while | R-1 | Minute change only | Pass (screen off for 100 seconds) |
| 6 | Back on the resting screen does nothing | L-4 | Pass | Pass |
| 7 | "Home app settings" opens Android's home-app chooser, and the stock launcher can be chosen again | L-5 | Pass | Pass |
| 8 | "System settings" opens Android's settings | L-5 | Not run | Pass (see note) |
| 9 | No app icons, badges or counts on the screen | R-5 | Pass | Pass |
| 10 | The app has no internet permission (command below) | Safety rule 1 | Pass | |

Note on check 8: if the Settings app is already open on some page, Android brings that page forward instead of the top of Settings. That is Android's behaviour for this intent and is acceptable for an escape route.

Check 10, after building:

```
~/Library/Android/sdk/build-tools/36.0.0/aapt2 dump permissions android/app/build/outputs/apk/debug/app-debug.apk
```

The only permission listed should be `dev.oneos.launcher.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, which AndroidX adds and which grants nothing.

## Not in M0

- The first-run offer to become the default launcher (L-2) comes with M1.
- The look is a placeholder. The theme system comes with M1.
