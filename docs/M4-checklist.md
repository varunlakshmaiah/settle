# M4 checklist: commands, clock, calendar

Done when: typed commands, timers and alarms set in the clock app, calendar and next alarm on the card, `today` (T-7, 5.8, 5.9, C-4).

Runs so far:

- Emulator: Medium Phone, API 37, 2026-11-11, driven over adb, with Google's Clock, Photos and Calendar apps, made-up contacts and two made-up calendar events.
- Real phone: test phone, Android 16. The M4 build is installed. Nothing else has been run on it.

The hand-offs to the clock, gallery and calendar apps differ from phone to phone, so the emulator result does not stand in for the phone. Every "By hand" check below is still open. Record what the phone's clock app does in checks 2, 3 and 4.

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 1 | Unit tests pass (`./gradlew test`): command patterns, today's events, the next event, the card's order | T-7, D-1, D-2, R-2 | | Pass (33 tests in all) |
| 2 | `timer 10` shows "Start a timer for 10 min". Choosing it starts the timer in the clock app without opening it, and says "Timer started for 10 min." | K-1, T-7 | Pass (Google Clock stayed closed; its timer notification appeared) | By hand |
| 3 | `alarm 6:30` shows "Set an alarm for 06:30". Choosing it sets the alarm without opening the clock app, and says so. `alarm 6:30pm` sets 18:30 | K-2, T-7 | Pass (06:30 only) | By hand |
| 4 | If the clock app opens anyway, the values are filled in | K-5 | Did not arise | By hand |
| 5 | `alarms` opens the clock app's alarm list | K-3 | Pass | By hand |
| 6 | `photos` opens the gallery | C-4 | Pass (Google Photos) | By hand |
| 7 | `torch` shows "Turn the torch on", lights the torch, and the row then reads "Turn the torch off" | T-7 | Pass | By hand |
| 8 | `call <name>` shows "Call <full name>" with the number under it. Nothing happens until the row is chosen. Choosing it places the call | T-7, rule 2 | Pass | By hand |
| 9 | `text <name>` shows "Text <full name>" and opens that person's conversation. It sends nothing | T-7, rule 2 | Pass | By hand |
| 10 | A half-typed command (`tor`, `timer`, `call`) is an ordinary search and puts no command on top | T-7 | Unit test; `call zzz` showed "Nothing matches" | By hand |
| 11 | `today` first shows why the calendar is needed, with "Allow calendar". After allowing, it lists today's events with their times, all-day ones first | D-2, L-6 | Pass (two timed events) | By hand |
| 12 | Tapping an event opens it in the calendar app | D-2 | The calendar app was started on the event, then closed itself: the emulator has no calendar account | By hand |
| 13 | With no events, `today` says "Nothing is in your calendar today." | D-2 | Not run | By hand |
| 14 | An event starting within two hours appears on the resting card as "Coming up", with "Open event" | D-1, R-2 | Pass | By hand |
| 15 | An alarm due within twelve hours appears on the card when nothing else does, with "Open the alarm list" | K-4, R-2 | Pass | By hand |
| 16 | A missed call or unread text still takes the card ahead of an event or alarm | R-2 | Unit test only | By hand |
| 17 | The app has no internet permission and no camera permission | Rules 1 and 4, 5.6 | | Pass (`aapt2 dump permissions`) |

Notes:

1. On the emulator, typing on a hardware keyboard while the resting screen is showing can press the first hint label ("Camera") with the space bar. It happened when a test typed before Type had opened. It cannot happen from the on-screen keyboard, which only appears in Type.

## Choices made here that the requirements do not spell out

- **A command must be typed in full.** `torch` is the command; `tor` is a search. Otherwise a half-typed app name would put a command on top, where Enter runs it.
- **`timer` takes minutes**, from 1 to 1440. `alarm` takes `6:30`, `6.30`, `630`, `7`, and an optional `am` or `pm`. Without `am` or `pm` the time is read as 24-hour, so `alarm 6:30` is in the morning.
- **`call <name>` offers up to three matching contacts**, each as its own "Call ..." row, and calls the contact's first number, shown under the name. `text <name>` opens the conversation and does not send.
- **The next alarm shows on the card only within twelve hours of ringing.** R-2 gives no range. Without one, anyone with a daily alarm would have a card on the resting screen all day.
- **Events and alarms are labelled "Coming up"**, with no attention mark. "Waiting for you" and the mark are kept for people.
- **The torch** uses Android's torch switch, which needs no camera permission and opens no camera, so 5.6 still holds.

## Not in M4

- `settings` and theme-name commands (TH-7) come with the settings screen in M5.
- Torch and volume controls in Waiting (W-6) are M5.
