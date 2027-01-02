# Settle

A calm Android launcher. The home screen shows a clock and one card. Four swipes lead to the core phone functions. Three are built into the launcher: type (search and commands), people (calls, SMS, contacts) and waiting (notifications). The fourth opens the phone's own camera app. Alarms and timers are set in the phone's own clock app through typed commands.

Do not build a camera or an alarm scheduler into the launcher. Those are deliberate hand-offs (see `REQUIREMENTS.md` section 2).

Prototype 1 is native Kotlin and Jetpack Compose. There is no AI, no voice, no web layer and no network access. Those are listed under "Later" in the requirements and must not be built yet.

## Read first

- `REQUIREMENTS.md` is the source of truth for what to build, in what order (section 8), and the safety rules (section 6).
- `docs/ARCHITECTURE.md` describes the modules, navigation, and how phone and SMS work without the default-app roles.
- `docs/USER-GUIDE.md` describes every feature as built, for the person using the phone. A change in behaviour updates it in the same commit.
- `docs/DESIGN.md` specifies the fourteen themes (colours, type, shape, variants) and which mockup files belong to each. `design/reference/` holds the exact mockup markup.

## Current state

M0 is built: a Compose skeleton in `android/` that registers as a launcher, shows the clock and date, and has the escape route (L-5). M0 is done: it passed `docs/M0-checklist.md` on a real phone (test phone, Android 16).

M1 is built: the theme system with Serif, the resting screen, the four gestures, and app search and launch in Type. People and Waiting are placeholders. On the phone it passed every check in `docs/M1-checklist.md` that can be driven over adb. The checks marked "By hand" there are still open.

M2 is built, at the owner's request before M1's hand checks were confirmed: People with favourites, recents, a person's timeline, calls, the dial pad, reading and sending SMS, contact search, and contacts in Type. It passed `docs/M2-checklist.md` on an emulator with made-up data. On the real phone it is installed and nothing more: every phone check in that file is "By hand". M2 is not done.

M3 is built, again at the owner's request ahead of the hand checks: Waiting with people first, notifications grouped by app, swipe to dismiss and "Clear all", and the resting card for a missed call or an unread text. It passed `docs/M3-checklist.md` on an emulator with made-up data. On the real phone it is installed and nothing more. M3 is not done.

M4 is built: typed commands (`timer`, `alarm`, `alarms`, `photos`, `torch`, `call`, `text`, `today`), the calendar, and the next event and alarm on the resting card. It passed `docs/M4-checklist.md` on an emulator. On the real phone it is installed and nothing more. M4 is not done.

M5 is built: the settings screen, the Classic, Mono, Ink and Blocks themes, the Serif tone lock, the gesture hint switch, contact photos, contact editing, media controls, torch and volume in Waiting, crash recovery, and (added afterwards) the attention mark on favourites. It passed the parts of `docs/M5-checklist.md` that an emulator can show. On the real phone it is installed and nothing more. M5 is not done.

On the night of 2026-11-11 the owner asked for unattended feature work. Added, on the emulator only: the Ticket and Plain themes, learned app ranking and "Often opened", app actions on hold, sums, settings words, `search`, `map`, timed sessions, copying codes, replies to chat notifications, held notifications, dial pad suggestions, number choice, the low battery card, and screen-reader headings (`REQUIREMENTS.md` v0.6, `docs/overnight-checklist.md`). On the real phone it is installed and nothing more. Release 0.11.1 (2026-11-26) adds clearing searches (T-35), chats from chosen people on the resting card (R-11) and a dial pad that holds still. Release 0.12.0 (2026-11-26, from the branch `features/next`) adds sending a picture as the default SMS app (P-43), a recorded startup profile (N-1), the Wallpaper colours theme (TH-14), a second tap to remove a widget (WG-3) and accessibility checks in the device tests (N-5). Release 0.13.0 (2026-11-26, from the branch `features/reminders`) adds reminders to call or text on the resting card (R-12) and "Reply later" (R-13). Release 0.13.1 (2026-12-01) removes unused imports and two unused icon definitions, with no change in behaviour. Release 0.13.2 (2026-12-02) prepares the project for open-source publication and updates build tooling, with no application behaviour changes. Release 0.14.0 (2026-12-04) adds the Slate, Signal and Schematic themes (TH-15 to TH-17) and About with "Check for updates" (U-1); 0.14.1 stops the dial pad jumping. Release 0.15.0 (2026-12-31, from the branch `features/audit-2026-12`) follows a whole-repo audit: a fault report the user can copy and paste into a GitHub issue (U-2), a readable plain screen after crashes on a dark wallpaper, Type staying fast with very large contact books, and the docs brought up to the fourteen themes. Release 0.15.1 (2027-01-02, from `features/hardening-2027-01`) fixes the audit's three left items and adds `docs/HAND-CHECKS.md`. The phone has release 0.11.1 (installed 2026-11-26 over 0.11.0).

On 2026-11-15, at the owner's request, three themes (Garden, Clear, Bloom, TH-11), a Widgets page any swipe can open (WG-1 to WG-6) and a letter strip in Type (T-36) were added, on the emulator only.

On 2026-11-25, at the owner's request, an audit of 0.3.1 was fixed and features added, as releases 0.4.0 to 0.8.1: wrong answers and timers, lost letters, shared reading of the phone's data, shrunk releases, an app icon, T-37 to T-44, P-16 to P-20, W-11 to W-15, R-7, R-8, D-3, N-8, TH-7 and TH-12. On the emulator only. `docs/november-checklist.md` says what was shown and what is left to do by hand. They were merged into `main` on 2026-11-25. 0.8.1 is tagged (`v0.8.1`, on GitHub's Releases page with its APK). 0.9.0 (icons, TH-13) was on the phone for a few hours and is not tagged.

Later on 2026-11-25 the owner asked for three lists of work in one go: features (A), quality (B) and larger changes (C). They are release 0.10.0: T-45 to T-49, W-7, W-16 to W-18, P-11, P-21 to P-24, R-9, R-10, N-9 to N-12, and the fixes from an independent review of them. It was merged into `main` and tagged `v0.10.0` the same day, at the owner's request and before its hand checks, which are open. On the phone it is installed and nothing more. The owner then said yes to Settle as the default SMS app (open decision 3). It is built on the branch `features/sms-app` (P-25 to P-31), on the emulator only, and is not on the phone. Never give Settle the role on the phone in daily use before the checks with a spare phone in `docs/sms-checklist.md`. Never take the SMS role on any attached phone from a script.

On the night of 2026-11-26, at the owner's request, research on other launchers and an audit led to the branch `features/night` (on top of `features/sms-app`): P-32 to P-42, T-50, T-51, T-53, T-54, W-19, G-11 and many faults fixed. At the owner's request, with `features/sms-app`, it is release 0.11.0, merged into `main` and tagged `v0.11.0` on 2026-11-26 before any hand check. On the phone it is installed and nothing more; the SMS role is off until the user asks for it. `docs/night-2026-11-26.md` says what was chosen, what was refused, and what is left to try by hand.

Every milestone of prototype 1 is now built, and none has passed its hand checks on the phone. The next work is those checks and fixing what they find, not new features.

Open problem: an earlier hand-check discussion reported problems for M1 to M3 without listing them, and M4 and M5 were built afterward. Those problems remain unknown and should be confirmed with the maintainer before release.

When testing People or Waiting, never read real contacts, messages or notifications into a session, and never call or text a real number. Use the emulator with made-up contacts.

Before building, check the machine: Android SDK location, JDK version, and whether a phone is reachable with `adb devices`. Report what is missing instead of working around it.

## How to work here

- Work one milestone at a time. Do not start the next until the current one runs on a real phone and its "done when" line is met.
- Reference requirement IDs (for example `P-4`, `W-2`) in commit messages and when reporting progress.
- If a requirement is unclear or turns out to be wrong, say so and propose a change to `REQUIREMENTS.md`. Do not silently build something different.
- Keep the documents current. A change that alters behaviour or structure updates the relevant document in the same commit.
- Android APIs change between versions. Check current documentation for launcher registration, package visibility, SMS, notification access, exact alarms and full-screen intents before relying on what `docs/ARCHITECTURE.md` says.
- Open decisions are in `REQUIREMENTS.md` section 9 with defaults. Use the default and move on, unless the choice is costly to reverse.
- Calls, SMS and the hand-offs to the camera and clock apps must be tested on a real phone. Say clearly when something has only been tried on an emulator.

## Layout

```
android/   Gradle project (Kotlin, Compose)
docs/      Architecture, design, per-milestone test checklists
design/    Mockup reference markup
```

## Commands

Gradle needs a JDK. This machine has no system JDK, so use the one inside Android Studio. The SDK location comes from `android/local.properties` (`sdk.dir=...`), which is not committed.

```
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
cd android && ./gradlew assembleDebug      # build
cd android && ./gradlew installDebug       # install on the connected phone
cd android && ./gradlew test               # unit tests
cd android && ./gradlew assembleRelease    # signed release APK, shrunk by R8, see below
cd android && ./gradlew lintDebug          # no errors expected
cd android && ./device-tests.sh emulator-5554   # rule 2, features and 180 stored screens; refuses a phone
```

The emulator used for testing is the AVD `Medium_Phone_API_37.0`. `docs/` has one checklist per milestone; `docs/HAND-CHECKS.md` puts every open phone check from them in one order.

`TextsTest` takes the SMS role on the emulator while it runs.

Release builds are signed with the key in `~/.android/settle-release.jks`, whose passwords are in `~/.android/settle-release.properties`. Neither is in the repo; without them a release build is unsigned. Every update to an installed release must be signed with this key. The phone has the release build, so `installDebug` fails there with a signature mismatch: install the release APK with `adb install -r android/app/build/outputs/apk/release/app-release.apk` instead. Bump `versionCode` and `versionName` in `android/app/build.gradle.kts` and add a `CHANGELOG.md` entry for each release.

Versions: Gradle 9.9.4, Android Gradle plugin 9.5.3 with its built-in Kotlin, Compose BOM 2026.09.00, compile and target SDK 37, minimum SDK 28.

## Rules that must not be broken

1. The manifest never declares the internet permission. No dependency that needs network access at run time.
2. A call is placed or an SMS sent only from an explicit tap on a control labelled with the action and the person. The one exception is the phone icon a swipe shows on a row that names the person (G-10, changed at the owner's request on 2026-11-14). Never from a gesture alone, never automatically, never in a test against a real number without being asked.
3. Contacts, messages, call history and notification contents are never logged, never written to disk by the app, and never included in crash output. One exception (P-25): as the default SMS app, texts are written to the phone's own message store, and nowhere else.
4. Each permission is requested only when its screen is first used. Every screen must still render, with an explanation, when its permission is refused.
5. The escape route to Android's home-app settings (`L-5`) must work in every build.
6. Nothing from "Later" (section 10) is built without the requirements being updated first.

## Conventions

- One activity. Compose for all UI. State in ViewModels, exposed as flows.
- `SystemApps` is the only code that launches another app to do a job.
- Never run `connectedAndroidTest`: it runs on every device attached, and would replace the release on the phone. Use `device-tests.sh`.
- Every string is in `values/` and `values-hi/`; lint fails if one is missing.
- Text a view model also holds is drawn with `rememberTyped` (`ui/Controls.kt`), never from a collected flow: letters typed quickly are lost.
- Repositories are the only code that touches Android data APIs. They sit behind interfaces so screens can be tested with fakes.
- `CommandParser`, `RestCardRanker` and `Search` are pure Kotlin with unit tests.
- Coroutines for async work. No blocking calls on the main thread.
- The launcher has fourteen themes (`docs/DESIGN.md`). All appearance comes from `OneTheme`. No literal colours, fonts or corner radii in screen code.
- All fourteen themes exist. Never write a screen in a way that assumes one of them. A new screen must be looked at in all of them.
- Ticket and Plain were added on 2026-11-11 with the impeccable design skill. Its working files are in `.impeccable/` (surface brief, decision sketches, review screenshots), and `PRODUCT.md` is the product record it reads.
- A theme may change how something looks, never what a screen contains or what a gesture does.
- User-facing text is plain, in sentence case, and names the real thing being acted on.
