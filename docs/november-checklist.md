# Checklist: releases 0.4.0 to 0.8.1 (2026-11-25)

Built in one unattended session at the owner's request, from an audit of 0.3.1 and then new features. Everything below was tried on the emulator `Medium_Phone_API_37.0` with made-up contacts, texts, events and a made-up chat app. **0.8.1 was installed on the phone (test phone) over 0.3.1 on 2026-11-25, at the owner's request.** The update went in and kept the permissions, the home role and notification access, and its process started without a crash. The phone was locked, so no screen of it was seen. None of the checks below has been done there.

## Shown on the emulator

| What | How it was shown |
|---|---|
| Fixed answers, timers and parser crashes | `AuditTest`, each test failing before its fix |
| Search ten times faster, same results | 400,000 random comparisons with the old code, no difference |
| Texts arriving on rest, in an open conversation and while away | Simulated texts |
| Letters typed quickly | 8 words in Type and on rest, with the processor kept busy: 0 and 1 right before, 8 and 8 after |
| Every Type line of T-37 to T-44 and TH-7 | Typed, the alarm seen in the clock app |
| Drafts, dial pad names, message search, chat link | By hand; the draft was searched for on disk and not found; a call link was never offered |
| Undo, a newer message under the same notification, leaving early | Posted notifications, checked in Android's own list |
| Putting off, full text, app buttons, never hold | Posted notifications and the clock app's timer |
| Birthday, join, event menu, dark theme, settings file | Made-up contact and event; the file saved and read back |
| All ten themes at normal and at the largest font | Screenshots of rest, Type, a person and Waiting |
| The shrunk release | Driven through Type, People and Waiting |
| 18,000 random inputs | No crash in Settle |
| The 13 findings of an independent review of 0.8.0 | Tests that failed first for six; the device-only ones tried by hand on the emulator. The wrong-person window (finding 1) was closed by construction and not seen |

## 0.9.0 (icons, TH-13)

Looked at on the emulator in all ten themes, at normal size and at font scale 2.0. Installed on the phone over 0.8.1 on 2026-11-25: the permissions, the home role and notification access were kept, and Settle came to the front and drew with no crash. Its screens were not looked at there, since they hold real data.

- [ ] Icons are clear at arm's length and in daylight, in the theme you use.
- [ ] With TalkBack, a row reads the same as before: the icons are silent.

## 0.10.0 (features A to C)

Built in one go on 2026-11-25 at the owner's request, and tried on the emulator only. **It was installed on the phone (test phone) over 0.9.0 the same day, at the owner's request.** The update kept the permissions, the home role and notification access, and its process started without a crash. No screen of it was seen there, and none of the checks below has been done. Shown by unit tests, by the device tests (`android/device-tests.sh`), and by hand on the emulator where the table says so. Measured: reading texts takes a third of the time with a limit (22.9 to 7.6 ms over 40,000 texts, on a copy of the query on a desktop); the fonts are 1.8 MB, not 3.3, and 120 screens look the same; a startup profile of Settle's own code made no clear difference (408, 400 and 433 ms without, 382, 379 and 432 with), so it is not shipped; 0.3.1, 0.9.0 and this start alike under the same conditions.

| What | How it was shown |
|---|---|
| The faults an independent review found (in the changelog) | Unit and device tests that failed first, and by hand: turning on Type and on a person, sharing, the keyboard on its side |
| Rule 2, on every screen that can call or send | Device tests, and a planted fault they caught |
| Pause before opening, favourites, dismissed list, quiet hours, profiles, never held, slider, details, SIM choice, sharing, speech, locking, wide layouts | Device tests on made-up data |
| Clock and date taps, pause, double tap, sharing, plain requests, Hindi, landscape | By hand on the emulator |
| Two SIMs, and a real microphone | **Not shown.** The emulator has one SIM and no recogniser |

- [ ] Quiet hours overnight: what can wait is held and arrives in the morning. A call, a message and an alarm come through.
- [ ] A profile takes over and leaves at its hours, with Settle in front and behind.
- [ ] Someone never held: a mail from them comes at once while holding is on.
- [ ] **Two SIMs:** choose one for a contact. The call button names it and the call goes out on it; a text too. Take that SIM out: the call goes by Android's default and the button says so.
- [ ] Speak "set a timer for ten minutes": the words appear and nothing runs until the row is tapped. The microphone's green dot goes when it stops.
- [ ] Double tap turns the screen off. The banking apps you use still open.
- [ ] Pause before opening, from Type and from a swipe.
- [ ] Share text from a browser to Settle. It is a draft, and is not sent.
- [ ] Turn with the phone, with a half-written text on screen: it is still there.
- [ ] Hindi, read by someone who speaks it.
- [ ] The brightness slider, at both ends.

## By hand, on the phone

Never read real messages or contacts into a session while doing these.

- [ ] Install the 0.8.1 release over 0.3.1 with `adb install -r`. Settings, favourites and widgets are still there.
- [ ] The app icon shows in Settings and in the old launcher.
- [ ] Home, the four swipes and Back, as before. The clock is full size after using Type.
- [ ] Type quickly with the on-screen keyboard: no letter is lost.
- [ ] `timer 45s`, `timer 1h30`, `alarm in 5 min` and `alarm 6:30 weekdays` in this phone's clock app (K-1, T-37). Note whether it opens the clock app (K-5).
- [ ] Call one person, then open another straight away: the page shows only the second one's texts and number.
- [ ] A real text while its conversation is open does not come back on rest (P-6).
- [ ] A text sent with no signal says so, and what was typed is still there (P-5).
- [ ] A declined call says "Declined call" (P-16).
- [ ] A half-written text survives opening another app (P-17).
- [ ] Searching inside texts is quick enough with a full message store (P-19).
- [ ] "Open in WhatsApp" (or another chat app) opens the conversation and does not call (P-20).
- [ ] Swipe a notification away, Undo, and swipe it again (W-11). With TalkBack on, there is time to reach Undo.
- [ ] Put a notification off for an hour. It comes back (W-12), also with holding on.
- [ ] "Mark as read" from a chat app's notification (W-14).
- [ ] "Never hold" for one app, with holding on (W-15).
- [ ] An event with a meeting link: "Join the meeting" opens the right app (R-8).
- [ ] An all-day event made with `event <title> <day>` falls on the right day in this phone's calendar app. It starts at local midnight, and some calendar apps read that as the day before.
- [ ] A second theme with Android's dark theme (TH-12).
- [ ] Save settings to a file, and read it back (N-8).
- [ ] Battery use over a day is no worse than before (N-4).
