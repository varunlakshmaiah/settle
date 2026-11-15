# M1 checklist: rest and type

Done when: the theme system with the Serif theme only (TH-2, TH-3). Resting screen with gesture hint, the four gestures (left opens the camera app, the others lead to placeholder screens), full app search and launch (5.1, R-1, R-4, R-5, 5.3, T-1 to T-6, C-1 to C-3). Usable as a daily launcher from here on.

Runs so far:

- Emulator: Medium Phone, API 37, 2026-11-11. Driven over adb.
- Real phone: test phone, Android 16 (API 36), gesture navigation, 2026-11-11, at night (Serif night tone). Driven over adb (injected swipes, taps and keys). "By hand" below means a person still has to do it.

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 1 | Unit tests pass (`./gradlew test`): search, contrast in all four Serif tones, no literal colours or fonts in screens | T-3, TH-3, TH-5 | | Pass (12 tests) |
| 2 | Opening Settle while it is not the home app shows Android's "set as default home app" dialog | L-2 | Not run | Dialog appeared and Settle was chosen in it by hand |
| 3 | Rest shows the date, the stacked clock and the hint line, in Instrument Serif and DM Sans, with no icons or counts | R-1, R-4, R-5, TH-2 | Pass | Pass |
| 4 | Swipe up opens Type with the keyboard up and the input focused | G-1, T-1 | Pass | Pass |
| 5 | With nothing typed, Type lists every app A to Z with its real icon | T-4, T-6 | Pass | Pass (list and icons seen; the full count against the phone's 106 launchable apps was not checked) |
| 6 | Typing narrows the list at once. A typo still finds the app ("clac" found Clock and Claude, "cam" found only Camera) | T-2, T-3 | Pass | Pass |
| 7 | Enter opens the top result | T-5 | Pass | Pass |
| 8 | Tapping a result opens it | T-5 | Pass | Pass |
| 9 | Home from an opened app, and Home while on Type, both land on rest | L-3, G-5 | Pass | Pass |
| 10 | Swipe right opens the People placeholder. The reverse swipe returns | G-2, G-5 | Pass | Pass |
| 11 | Swipe down opens the Waiting placeholder. The reverse swipe and Back both return | G-4, G-5, L-4 | Pass | Pass (see note 1) |
| 12 | On Type, Back hides the keyboard, then Back again returns to rest. Back on rest does nothing | L-4 | Pass | Pass |
| 13 | On Type, swiping down from the top of the app list returns to rest | G-5 | Pass | By hand |
| 14 | Swipe left opens the phone's camera app in photo mode. Back returns to rest | G-3, C-1, C-2, N-3 | Pass | Pass (opened the phone's camera) |
| 15 | Tapping a label in the hint line opens that destination | N-5 | Not run | Pass ("Type" tapped) |
| 16 | "Home app settings" and "System settings" at the top of Type open Android's pages | L-5 | Not run | Pass |
| 17 | The screens follow the finger and settle quickly. With "Remove animations" on, they jump | G-6 | Follows the finger | By hand |
| 18 | Install or remove an app: the list in Type updates without restarting Settle | T-4 | Not run | By hand |
| 19 | A phone with no camera app shows "No camera app was found on this phone." | C-3 | Not run | Cannot be tested on this phone |
| 20 | Dawn, day and dusk tones look right on the phone | TH-2 | Not run | By hand (only night has been seen) |
| 21 | Three-button navigation: all four swipes still work | 5.3 | Not run | By hand |
| 22 | TalkBack reads the clock as a time and can reach all four destinations | N-5 | Not run | By hand |
| 23 | The app has no internet permission (`aapt2 dump permissions`, as in the M0 checklist) | Safety rule 1 | | Pass |

Notes:

1. In one automated run on the phone, the screen read back after a downward swipe was Type, not Waiting. Six repeats of the same swipe, two of them replaying the same sequence of steps, all opened Waiting. The phone was also being used by hand around that time. Watch for it in daily use.
2. Injected swipes are coarser than a finger. A short, fast injected swipe sometimes fell back to rest; long ones did not. How the swipes feel under a finger is check 17.

## Known differences from the mockups

- The gap between the date and the clock is about 55 dp; the mockup has about 25. Compose keeps the font's full ascent above the first line.
- The top result in Type shows the app's icon where the mockup shows an arrow button.
- Type has the two escape links at the top, which the mockup does not show (L-5).

## Not in M1

- People and Waiting are placeholders (M2, M3). Type finds apps only; contacts come with M2 and commands with M4.
- The gesture hint cannot be turned off yet, and a Serif tone cannot be locked. Both need the settings screen (M5).
- A change of tone at a boundary hour is a cut, not a cross-fade (M5).
