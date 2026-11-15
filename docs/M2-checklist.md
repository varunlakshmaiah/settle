# M2 checklist: people

Done when: favourites, person view, call log, placing calls, dial pad, reading and sending SMS, contact search (P-1 to P-9, T-8).

Runs so far:

- Emulator: Medium Phone, API 37, 2026-11-11, driven over adb. Three made-up contacts, texts and a missed call injected through the emulator console, and calls and texts sent to made-up numbers that reach no one.
- Real phone: test phone, Android 16. The M2 build is installed. Nothing else has been run on it: the phone was locked, and reading real contacts and messages or calling and texting real numbers is for its owner to do (safety rule 2).

Every "By hand" check below is still open. On the phone, call and text only a number you mean to.

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 1 | Unit tests pass (`./gradlew test`): number matching, timeline, recents, favourites | P-1, P-2, P-7 | | Pass (19 tests in all) |
| 2 | With nothing allowed, People shows three lines saying what is missing, each with its own "Allow" button, and asks for nothing by itself | L-6 | Pass | By hand |
| 3 | Allowing contacts and call history fills the screen at once. Refusing SMS leaves its line and button in place, and the rest still works | L-6 | Pass | By hand |
| 4 | After refusing twice, the "Allow" button opens Settle's page in system settings | L-6 | Not run | By hand |
| 5 | Up to six favourites: starred contacts first, then the people you call and text most | P-1 | Pass (one starred, two others) | By hand |
| 6 | Recent lists the latest call or text with each person, newest first. A missed call is marked. A number that is not a contact shows as the number | P-7 | Pass | By hand |
| 7 | Tapping a face or a row opens the person: texts and calls in one list, newest at the bottom | P-2, P-4 | Pass | By hand |
| 8 | The first tap on "Call ..." shows why the permission is needed. After allowing, no call starts until "Call ..." is tapped again | P-3, L-6, rule 2 | Pass | By hand |
| 9 | "Call ..." places the call and Android's in-call screen takes over. Afterwards the call is in the person's timeline | P-3 | Pass | By hand |
| 10 | "Send to ..." sends the text. It appears in the thread, and in the phone's own Messages app | P-5 | Pass (thread only) | By hand |
| 11 | A text of more than 160 characters arrives whole | P-5 | Sent and stored as one message; arrival cannot be seen on an emulator | By hand |
| 12 | With no signal or in flight mode, a send shows "That text was not sent" or "Not sent" | P-5 | Could not be tested: the emulator sends in flight mode | By hand |
| 13 | A text that arrives while the thread is open appears without leaving the screen | P-6 | Pass | By hand |
| 14 | The search field finds a contact by part of a name. No match says so | P-9 | Pass | By hand |
| 15 | The dial pad enters a number, "Delete" removes a digit, holding 0 gives +, and "Call 5551..." names the number it calls | P-8 | Pass (holding 0 not run) | By hand |
| 16 | In Type, a contact's name appears above apps. Enter or a tap opens that person in People | T-2, T-8 | Pass | By hand |
| 17 | Back from a person or the dial pad returns to the People list, then to rest. Home goes straight to rest, and People opens on its list next time | L-3, L-4 | Pass | By hand |
| 18 | A contact with two numbers: calls and texts with both appear in one timeline | P-2 | Unit test only | By hand |
| 19 | The app has no internet permission, and no receive-SMS permission | Rule 1, rule 4 | | Pass (`aapt2 dump permissions`) |
| 20 | Scrolling Recent and a long thread stays smooth with the phone's real history | N-2 | Not run | By hand |

Notes:

1. Right after the emulator's cold boot, the first launch of this build ignored every swipe and tap for about a minute, with no crash and no "not responding" report. Force-stopping and reopening cured it, and eight further cold starts all responded. The cause was not found. If the launcher ever stops responding on the phone, note what happened just before.
2. Android's SMS dialog covers reading and sending together. After "Allow reading SMS", the first "Send to ..." still shows Settle's own line and button, but Android then grants sending with no second dialog.

## Known differences from the requirements and mockups

- The People mockup says "Tap to open. Hold to call." Holding a face does not call: P-3 was changed on 2026-11-11 because a call from a hold on an unlabelled face breaks safety rule 2. A call takes two taps: the face, then "Call ...".
- The mockup's round icon buttons for call and send are text buttons that name the action and the person, for the same rule.
- Faces show initials only. Contact photos are P-10 (M5).
- Face sizes follow the favourite's place in the list. Sizing by how often you contact each person, changing at most weekly (open decision 8), needs stored state and waits for M5.
- Only SMS is shown. RCS chats and multimedia messages do not appear (known limit in section 5.5).

## Not in M2

- Unread marks and the resting card come with M3. The attention mark on a favourite was built after M5.
- `call <name>` and `text <name>` commands come with M4.
- Adding and editing contacts (P-12) and choosing a SIM (P-11) are later.
