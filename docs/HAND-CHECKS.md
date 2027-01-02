# Hand checks on the phone, in order

One list of what is still open on the real phone, taken from every checklist in `docs/`. Each line names where it came from, so a result can be written back there. The source files stay the record; this is the order to do them in.

Work from the top. Part 1 is about 20 minutes and finds the faults that would make Settle unsafe or unusable as a daily launcher. Stop and report anything in it before going on. Parts 2 and 3 are an evening. Part 4 needs things a normal evening does not have.

Before starting: install the latest release (`adb install -r android/app/build/outputs/apk/release/app-release.apk`, or by Obtainium), and keep Settle's SMS role off. Call and text only a person who knows you are testing. Never read real contacts or messages into a Claude session while doing this.

Write down, for every failure: the theme, what you did just before, and what you saw. A screenshot helps. After a crash, Settings › About › Report a problem copies the fault report.

## Part 1: safe and never stuck (about 20 minutes)

- [ ] A hold on the resting screen offers "Settle settings", "Home app settings" and "System settings"; each opens the right page. From "Home app settings" another home app can be chosen, and Settle chosen again. (overnight: escape route; L-5)
- [ ] Home from an app, from Type, from People and from Waiting lands on rest. Recents then Home, and gesture Home, never leave a blank or dead screen. (M1 9; night)
- [ ] The four swipes: up Type, right People, down Waiting, left camera. Each follows the finger; Back returns. (M1 4, 10, 11, 14, 17)
- [ ] Three-button navigation (Android settings › Gestures): all four swipes still work. Switch back after. (M1 21)
- [ ] Type quickly with the on-screen keyboard in Type: no letter is lost. Enter opens the top result. (november; T-5)
- [ ] A swipe on a person's row shows a phone icon and a message icon; the swipe alone never calls. A hold menu's "Call …" calls only when tapped. `call <name>` in Type calls only when its row is tapped. (overnight G-10, G-8; M4 8; rule 2)
- [ ] `112` on the dial pad offers the phone's own dialler. **Do not call.** (night; P-37)
- [ ] Call one person, then open another straight away: the page shows only the second one's texts and number. (november)
- [ ] "Clear all" in Waiting needs a second tap on "Yes, clear all …". (overnight)

## Part 2: the everyday screens (about 40 minutes)

People (M2 checklist)
- [ ] Favourites: starred contacts first, then who you call and text most; photos where contacts have them. (M2 5; M5 15)
- [ ] Recent: newest first, missed calls marked, unknown numbers as the number. Scrolling is smooth with your real history. (M2 6, 20)
- [ ] A person: texts and calls in one list, older days with their date. A contact with two numbers shows both in one timeline. (M2 7, 18; overnight P-4)
- [ ] Call a willing person from "Call …"; the call is in their timeline afterwards. (M2 9)
- [ ] Send them a text; it shows in the thread and in Google Messages. One over 160 letters arrives whole. (M2 10, 11)
- [ ] Flight mode, send a text: "Not sent" and "Send again to …", and the words are still there. (M2 12; november; overnight)
- [ ] A text arriving while the thread is open appears there, and does not come back on rest. (M2 13; november)
- [ ] The dial pad: keys tick and stay still while typing, delete removes one digit, holding 0 gives +, three digits list matching contacts, paste drops spaces. The phone's keyboard never comes up. (M2 15; overnight dial pad)

Waiting (M3 checklist)
- [ ] With notification access given: notifications grouped by app, people first, no repeats of a person's own notices. (M3 4 to 6)
- [ ] A tap opens the notification's app. A swipe dismisses it in Android too; Undo brings it back. (M3 7, 8; november W-11)
- [ ] A missed call or unread text: on the resting card, "Not this" moves on, calling back or reading it in the phone's own app takes it off. (M3 13 to 16)
- [ ] Bank and shop texts never appear as people waiting. (M3 17)
- [ ] A one-time code shows "Copy …". Android 15 and later may hide codes from other apps; note what happens. (overnight; night)
- [ ] A reply from a chat app's notification arrives, sent only from "Send to …". (overnight W-9)

Type and commands (M4 checklist, overnight)
- [ ] `timer 10`, `timer 45s`, `alarm 6:30`, `alarm 6:30pm`, `alarm in 5 min`: each is set in this phone's clock app. Note whether the clock app opens. (M4 2 to 4; november)
- [ ] `alarms`, `photos`, `torch`, `wifi`, `bluetooth`, `battery`, `search train times`, `map city market` open the right thing. (M4 5 to 7; overnight)
- [ ] `today` asks for the calendar first, then lists today's events; an event within two hours is on the resting card. (M4 11, 14)
- [ ] `12*7` shows 84 and a tap copies it. (overnight)
- [ ] Install an app, then remove it: Type's list follows without restarting Settle. (M1 18)

Themes (M5, themes checklist)
- [ ] In the theme you will use: rest, Type, People, a person, the dial pad, Waiting and settings are readable and nothing is cut off, by day and at night. (M5 8; D6)
- [ ] With the system font size at its largest, the same screens are usable. (M5 21)
- [ ] If you use Serif: dawn, day and dusk look right (lock them in Settings to see). (M1 20; M5 11)

## Part 3: the rest of daily use

- [ ] A day of normal use: battery no worse than your previous launcher. (M3 21; M5 24; november)
- [ ] Cold start: the resting screen is up within a second. (M5 19)
- [ ] Music playing: Waiting shows it with Previous, Pause and Next, and they work. (M5 17)
- [ ] Put a notification off for an hour; it comes back. "Mark as read" from a chat notification. (november W-12, W-14)
- [ ] Quiet hours overnight: what can wait is held; calls, messages and alarms come through. (november)
- [ ] A half-written text survives opening another app and turning the phone. (november P-17)
- [ ] Share text from a browser to Settle: it becomes a draft and is not sent. (november)
- [ ] Save settings to a file and read it back. (november N-8)
- [ ] Widgets: add one of your own, resize it, force-stop Settle, it is still there. (widgets 10 to 12)
- [ ] Double tap turns the screen off; your banking apps still open. (november)
- [ ] An event with a meeting link: "Join the meeting" opens the right app. `event lunch fri 1pm` lands on the right day. (november R-8)

## Part 4: needs something special

- [ ] TalkBack on every screen: headings, hold menus, row actions, "Dismiss", the letter strip. (M1 22; M3 19; M5 13, 14b, 22; night; widgets 4)
- [ ] Two SIMs: the call button names the SIM, the call and text go out on it, the dial pad's other-SIM button. (november; overnight P-15; night)
- [ ] Ticket and Plain outdoors in direct sun, and on a mount. Clear read by someone who needs reading glasses. (M5 D8 to D10; themes 6)
- [ ] Hindi, read by someone who speaks it; Hindi contacts typed in English letters. (november; night)
- [ ] A work or cloned app: its name in Type, and uninstalling the right one. A web app added from the browser. (night)
- [ ] Speaking into Type. (november T-48)
- [ ] **Settle as the default SMS app:** only on a spare phone and SIM, the whole of `docs/sms-checklist.md`. Never on the daily phone before that passes.

## Open question

An earlier hand-check session reported problems for M1 to M3 without listing them. If any of them are remembered, add them here first.
