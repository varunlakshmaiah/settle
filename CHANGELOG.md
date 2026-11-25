# Changelog

## Unreleased

Fixed, from the audit of 2026-11-25. Each has a test that failed first.

- `timer 30 seconds` started 30 minutes and `timer 1 hour` started one minute. Timers now take seconds, minutes and hours (K-1).
- `15% of 50` answered 8. Percentages keep their decimals (T-25).
- A large whole-number answer was rounded and looked exact. It is now exact (T-11, T-22, T-25).
- Crashes while typing: a label or title with `İ`, a sum with thousands of brackets, a unit with hundreds of digits. Stacked powers no longer hang (T-11, T-22, T-33).
- `2^4294967296` answered 1. It now has no answer (T-11).
- `event buy 2 marbles` became "buy" on 2 March. Only real month names count (T-23, T-33).
- `days until 29 feb` had no answer outside a leap year (T-23).
- Names are found without their accents (T-3).

Faster:

- Matching names is 10 to 25 times faster with 2,000 contacts, with the same results on 400,000 random comparisons (N-2).

## 0.3.1 (2026-11-15)

- Hold a widget to move, resize or remove it, as on any home screen (WG-3). Before, only the small strip under it opened the menu. Tried on the emulator only.

## 0.3.0 (2026-11-15)

- Widgets page (WG-1 to WG-6): give any swipe "Widgets" in settings (G-9) to get a page of widgets from your other apps, added from Settle's own list and arranged from the strip under each. Tried on the emulator only.
- Type: a letter strip beside the A to Z list jumps to a letter (T-36). Tried on the emulator only.

## 0.2.0 (2026-11-15)

- Three new themes, for people the first seven miss (TH-11): Garden (warm cream, sage and terracotta, a soft serif), Clear (the largest text of any theme, for older eyes and low vision) and Bloom (soft pastel slabs on blush). Tried on the emulator only. See `docs/themes-checklist.md`.

## 0.1.0 (2026-11-15)

The first release of Settle: all of prototype 1 (milestones M0 to M5 and the work added on 11 November), signed with the release key. `docs/FEATURES.md` lists every feature with its requirement ID.

- Resting screen with the clock, the date and one card (R-1 to R-6), and the escape route to Android's home-app settings (L-5).
- Four swipes: Type, People, Waiting, and the phone's camera app (G-1 to G-10).
- Type: app and contact search, typed commands for timers, alarms, calls, texts, the calendar, sums, units and more (T-1 to T-35, K-1 to K-5, D-1, D-2).
- People: favourites, recents, a person's timeline, calls, the dial pad and SMS (P-1 to P-15).
- Waiting: people first, notifications grouped by app, replies and held notifications (W-1 to W-10).
- Seven themes, settings, and crash recovery (TH-1 to TH-10, N-1 to N-6).
- Renamed from OneOS to Settle. The package name stays `dev.oneos.launcher`.

Status: built and tried on the emulator with made-up data. No milestone has passed its hand checks on the real phone yet. No internet permission.
