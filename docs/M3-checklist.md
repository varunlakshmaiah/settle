# M3 checklist: waiting

Done when: notification list, missed calls and unread SMS first, dismiss, clear all (W-1 to W-4). Resting card for missed call and unread SMS (R-2, R-3).

Runs so far:

- Emulator: Medium Phone, API 37, 2026-11-11, driven over adb. Made-up contacts, texts and missed calls injected through the emulator console, test notifications posted from the shell, and calls and texts sent to made-up numbers that reach no one.
- Real phone: test phone, Android 16. The M3 build is installed. Nothing else has been run on it: reading real notifications, messages and calls is for the phone's owner to do, and so is calling or texting a real number (safety rule 2).

Every "By hand" check below is still open.

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 1 | Unit tests pass (`./gradlew test`): who is still waiting, the resting card's order, "Not this" | W-2, R-2, R-3 | | Pass (25 tests in all) |
| 2 | Without notification access, Waiting explains the two steps and "Open notification access" opens Settle's own toggle in system settings | W-1, L-6 | Pass | By hand |
| 3 | "Open Settle app info" opens the app's page, where "Allow restricted settings" lives | L-6 | Not run | By hand |
| 4 | With access given, Waiting lists current notifications, grouped under each app's name | W-1, W-3 | Pass | By hand |
| 5 | People come first: a missed call with "Call ...", an unread text with a reply field and "Send to ..." | W-2 | Pass | By hand |
| 6 | The phone and messaging apps' own notifications about a person listed at the top are not repeated below | W-3 | Pass | By hand |
| 7 | Tapping a notification opens it in its app | W-3 | Pass (a system notification) | By hand |
| 8 | Swiping a notification sideways dismisses it in Android too. A short swipe springs back. An ongoing notification cannot be swiped | W-4 | Pass (ongoing not run) | By hand |
| 9 | Swiping a person away removes them from Waiting and the resting card, and they stay away after Settle restarts | W-4 | Pass | By hand |
| 10 | "Clear all" dismisses everything that can be dismissed, and Waiting then says nothing is waiting | W-4 | Pass | By hand |
| 11 | Sending the inline reply sends the text and the person leaves Waiting | W-2 | Pass | By hand |
| 12 | "Call ..." in Waiting places the call | W-2 | Pass | By hand |
| 13 | The resting screen shows one item: the newest missed call, or failing that the newest unread text, with no count or badge | R-2, R-5 | Pass | By hand |
| 14 | "Not this" shows the next item, and after the last one the card goes | R-3 | Pass | By hand |
| 15 | "Call ..." on the card places the call. "Reply to ..." opens that person in People | R-3 | Pass | By hand |
| 16 | Calling back, replying, opening the person in People, or reading it in the phone's own app each takes the item off the card and out of Waiting | R-2, W-2 | Pass (first three; read state checked in the call log) | By hand |
| 17 | Texts from banks, shops and short codes do not appear as people waiting | W-2 | Unit test only | By hand |
| 18 | A long list scrolls without throwing you back to rest. Swiping up from the bottom of the list, or Back, returns to rest | G-5 | Pass | By hand |
| 19 | TalkBack offers "Dismiss" as an action on a notification and on a person | N-5 | Not run | By hand |
| 20 | The app has no internet permission | Rule 1 | | Pass (`aapt2 dump permissions`) |
| 21 | A day of normal use does not drain the battery more than before | N-4 | Not run | By hand |

Notes:

1. While the app was being reinstalled on the emulator, Android crashed Settle once inside its own start-up code (`ActivityThread.handleBindApplication`, before any Settle code ran), as it started the notification listener for a package that was mid-replacement. Settle restarted by itself. It has not been seen outside a reinstall.
2. Fixed while testing, and worth re-checking by hand in Type and People as well: a drag that scrolls a list no longer carries on into leaving the screen when the list reaches its end. Only a drag that starts with the list already at its end moves the screen (check 18, and M1 check 13).

## Choices made here that the requirements do not spell out

- **What counts as waiting.** A person is waiting when the latest call or text with them is a missed call or an unread text, the phone's own apps have not marked it read, nothing has been sent back since, it has not been opened or swiped away in Settle, and it is less than a week old.
- **A week.** Older missed calls and unread texts are left out, so years of unread texts do not flood the list.
- **People only.** Senders that are not phone numbers (bank and shop names, short codes) are not people. Their texts still show as the messaging app's notification.
- **"Not this" hides, it does not answer.** The item stays in Waiting, and returns to the card if Settle is restarted.
- **Opening a person counts as seeing them.** Settle cannot mark things read for other apps, so it stores, per phone number, the time up to which you have seen things. That is the only data derived from calls and messages that Settle writes to disk: a number and a time, in its private preferences, not backed up.

## Not in M3

- The attention mark on a favourite was built after M5. Its checks are 14a and 14b in `docs/M5-checklist.md`.
- Media controls (W-5), torch and volume (W-6) and brightness (W-7) are later.
- The calendar event and next alarm on the card come with M4.
