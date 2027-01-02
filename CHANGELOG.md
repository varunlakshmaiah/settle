# Changelog

## 0.15.1 (2027-01-02)

On the emulator only. The three faults the audit left (`docs/AUDIT-2026-12-31.md`, items 6 to 8), and upkeep.

- Counting a conversation for "Delete all" no longer asks the store for every picture message's addresses each time. They are remembered by message and date while Settle runs (P-30).
- Waiting builds a note once for each notification posted, not every note again on each new one. Whether music is playing is still read fresh (W-1, N-4).
- A crash while taking in texts, as the default SMS app, now leaves a fault report too. "Report a problem" copies it with the launcher's (U-2).
- `docs/HAND-CHECKS.md`: every open check on a real phone, from all eleven checklists, in one order.
- The stored-screens test tries a capture again when Android's PixelCopy misses its one-second wait, instead of failing on a busy emulator.
- Gradle 9.9.4 and the Compose compiler plugin 2.5.0. The Compose BOM 2026.12.00 is left out: it needs compile SDK 37.1.

## 0.15.0 (2026-12-31)

On the emulator only. From a whole-repo audit (`docs/AUDIT-2026-12-31.md`).

- Added a fault report (U-2). After a crash Settle keeps one short report: the versions of Settle and Android, the phone's model, and the kind and code location of each error. It never holds an error's message, so nothing typed or read can be in it (rule 3). "Report a problem" under About copies it and opens a new GitHub issue in the browser; the plain screen after repeated crashes offers "Copy fault report". Settle sends nothing itself and still has no Internet permission.
- Fixed the plain screen after repeated crashes (N-6) being unreadable on a dark wallpaper: its text was drawn straight on the wallpaper. It now has Android's own light background.
- "Try Settle again" on the plain screen clears only the crash count, so the report survives to be shared.
- Type stays fast with large contact books. The cache of prepared names held 2,000 and was read in the same order on every letter, so with more names than that every name was taken apart and transliterated again on each letter. It now holds 20,000 (about 4 MB at most).
- About reads the installed version once, not on every redraw.
- Documented the Slate and Signal themes (TH-16, TH-17) in `REQUIREMENTS.md`, `docs/DESIGN.md`, `docs/ARCHITECTURE.md` and the user guide, and corrected "twelve themes" to fourteen.

## 0.14.1 (2026-12-04)

- Fixed the dial pad jumping up and down while typing digits: lowered the short-screen threshold in `DialPad` from `760.dp` to `540.dp` so keys stay pinned at the bottom on standard phones, and gave the matches container a fixed `112.dp` scrollable height on genuinely short screens.

## 0.14.0 (2026-12-04)

On the emulator only.

- Added the Schematic theme: coordinate rails, a split clock, bracketed panels, crosshair favourite faces and compass-letter hints (TH-15).
- Added the Slate (warm-stone paper) and Signal (true-black OLED amber) themes, verified for 4.5:1 text contrast and recorded in golden screenshots.
- Settings has an About section with the installed version and Check for updates, which opens GitHub Releases in the browser. Settle still downloads and installs nothing itself (U-1).
- Optimized full-screen swipe transitions in `GestureHost` to use `graphicsLayer` instead of layout `offset`.
- Scoped `LauncherActivity` side effects and memoized `themeFor` across minute ticks.
- Bounded in-memory caches for app icons, shortcut icons, contact photos, contact details, and normalized search names using LRU limits.
- Added a one-tap clear button in `Field` and People search, auto-hiding the keyboard when scrolling People or Type lists, and visual threshold feedback on `HandOff` swipes.
- Enabled Gradle configuration cache and parallel execution for faster builds.

## 0.13.2 (2026-12-02)

Open-source project preparation and dependency updates. No application behaviour changes.

- Added the Apache License, Version 2.0, notice, and preliminary third-party notices.
- Added contributor, security, privacy, build, and release documentation.
- Added issue and pull-request templates and CI workflows.
- Hardened repository ignore rules.
- Sanitized public-facing history and documentation.
- Updated Gradle to 9.9.3, Android Gradle Plugin to 9.5.3, and GitHub Actions to their latest reviewed versions.
- The Compose BOM update was reviewed but not merged because it requires a newer compile SDK.

## 0.13.1 (2026-12-01)

Repository cleanup with no change in behaviour.

- Removed 34 unused imports and the unused Help and Scan icon definitions.
- Unit tests, Android lint and device-test compilation pass. Not installed or tried on a phone.

## 0.13.0 (2026-11-26)

On the emulator only.

- A reminder to call or text someone takes the card: `remind me to call mum at 6` saves an event, and from two hours before it the card says "Call Mum at 6:00" with "Call Mum" (R-12).
- "Reply later" in the hold menu of someone's newest text keeps it on the card until you text them back (R-13).

## 0.12.0 (2026-11-26)

On the emulator only.

- As the default SMS app, a picture can be sent: "Add a picture" opens Android's photo picker, and "Send to" the person sends it with any words (P-43). The emulator has no operator, so only a real phone can show that it arrives.
- A theme in your wallpaper's colours, "Wallpaper colours": Plain's look, light or dark as the phone is (TH-14).
- Removing a widget from its hold menu takes a second tap, since its settings go with it (WG-3).
- Settle's own code is compiled ahead after an update, from a profile recorded on the emulator. Its fastest cold starts there went from about 1.6 s to 1.2 s (N-1). Not measured on a phone.

## 0.11.1 (2026-11-26)

On the emulator only.

- The dial pad keys and Call stay still while a number is typed: suggestions, "Text or save" and the phone's own dialler appear above the number, and the other SIM's button is always there with two SIMs (P-8, P-36).
- A chat message from someone you choose can take the resting card, after missed calls and texts. Hold them in People and choose "Show their chats on the resting screen". The card opens the chat; it sends nothing (R-11).
- A search under "Searched before" can be removed with a hold or a swipe, or all of them cleared (T-35).

## 0.11.0 (2026-11-26)

The night's work and the SMS role, at the owner's request before any of it was checked by hand. On the emulator only. The SMS role stays off until it is asked for in settings.

### Night of 2026-11-26

From research on other launchers and an audit of this one (`docs/night-2026-11-26.md`). On the emulator only.

- The resting card says the hour of tomorrow's alarm or event, not only the date (R-1).
- Waiting does not move while a reply is being typed, or while it is read further down (W-1).
- A double tap on "Clear all" no longer clears everything (W-4).
- "Clear all" keeps Settle's own notices of what is saved nowhere else (P-26).
- A sender with a name, such as a bank, has no Call and no reply: its letters would have been dialled as a stranger's number (rule 2).
- A text to a number written with spaces is in its conversation (P-4).
- Call on a row calls the number the row is about, and elsewhere the number last used or the contact's own first choice (rule 2, P-14).
- Contacts that share a number are no longer merged, nor is a draft. A short second number no longer hides someone who is waiting. A withheld caller is listed as "Private number" (P-7, P-17, W-2).
- As the default SMS app, a bank's code is in Waiting and its notice has "Copy" (W-8).
- Uninstalling a work or cloned app names that one (T-10).
- With TalkBack, a hold menu is all that is heard while it is open, each screen says its name, and what a swipe shows is on the row, the message and the clock themselves (N-5). Not yet tried by ear.
- The letter strip never clips a letter, and a tap and a drag at one height mean the same one (T-36).
- A hold on a text offers the code, web addresses and numbers in it, and forwarding (P-32).
- Recents lists people, with services apart; what is new has a mark (P-33, P-34).
- Any typed number has a page to call, text or save it from; search finds senders by name (P-35).
- Web apps and shortcuts can be added, and are found in Type by their names (T-50).
- Work and second-profile apps say so (T-51); `battery` says its level (T-53); Hindi names are found in English letters (T-54).
- A hold on an app's name in Waiting clears it or opens its notification settings (W-19).
- Block a number, delete a conversation, read earlier texts, one call on the other SIM (P-36, P-38 to P-40).
- The phone's own dialler is offered for emergency numbers and codes (P-37).
- As the default SMS app: services and offers apart from people, several texts in one notice, Do not disturb knows the person, "Mark as read" (P-41).
- A reply that could not be sent says so under the reply (P-5). In large text, or over the keyboard, Waiting's controls scroll with the list (N-5).
- From an independent review of the above: Call uses the contact's own number and not one that ends alike; no menu row has focus when a keyboard opens it; a number in a text ends where it ends; an address in a text cannot hide where it leads; short codes keep their conversation; "New" does not come back after a week; only-copy notices survive clearing one app; and eight smaller ones (rule 2, P-26, P-32 to P-35, T-50).
- The tick comes where letting go will act (G-7); Back leans the screen before it goes (Android 14 on); edge swipes work on rest (G-11).
- Numbers say Mobile or Work where a person has several (P-14); a long text says how many it is (P-42); a hold on a call copies its number.
- Trimmed after a critic counted what had been added: a person's hold menu is shorter and never offers to block a contact, "Block" says what it really does, offered shortcuts give way to apps and people, the dial pad keeps room for Call, plainer words. A timer on the pause screen was taken out again.
- Twelve findings of a second review: numbers in pairs stay whole, letters after a number are not an extension, deleting takes only what was counted and only that exact number, a notice keeps its newest text and its code, and a failed reply is always said (P-5, P-32, P-39, P-41).
- From an audit of Type, answers and the calendar: an app whose name is typed comes before a web search ("google pay"); `timer 1 min 30 sec`, `100+50+10%`, `alarm 7 in the evening` and reminders "in 20 minutes" or at a time already past are right; declined and cancelled events are left out, a repeating event opens on its own day, and a refused event makes room for the next (T-7, T-21, T-33, D-1, D-2, R-3).
- From an audit of Waiting and the rest: the code in a bank's text and not the card's last digits (W-8); someone dismissed does not come back as their app's notice (W-4); holding never takes messages with their summary (W-10); the player that plays is the one shown (W-5); a reply never goes to the next chat in the same notification (rule 2); choosing a theme keeps the place and what is typed (TH-1); dark mode at sunset no longer sends you to rest; less work for each notification (N-4).
- Twelve findings of a third review: codes in more of the ways banks write them, lengths of three parts, a group chat's reply kept while others write, and only the phone's own notices going with a person who was dismissed (T-7, W-4, W-8, W-9).
- Eight findings of a fourth review, tried on 80 made-up bank, delivery and login texts and 117 typed lines (T-7, W-4, W-8).

### Default SMS app

Settle can be the phone's default SMS app (P-25 to P-31). It is not until the user asks in settings and agrees in Android's own dialog; before that Settle is not even in Android's list of SMS apps.

- An arriving text is saved in the phone's own store before anything else, in a process of its own, and then announced. One that cannot be saved is shown in full.
- A sent text is recorded as sending, sent or not sent. Seen texts are marked read. A hold on a text can delete it, after a second tap.
- Picture messages appear with their words and pictures, also when another app is the default. As the default, the notice is kept before anything is fetched, Android does the fetching, and the data passes through memory. Settle still has no internet permission.
- A link to text a number opens that person with a draft. "Reply with message" is sent by the phone app as before; where one leaves it to the SMS app, it becomes a draft and says it is not sent.
- Not built: sending pictures, group messages, RCS (Android gives it to no other app).
- An independent review found eighteen faults in the first version, all fixed. The worst: a half-saved picture message could be taken for a whole one and its notice thrown away, contact cards were saved empty, a store that refused was taken for one that had saved, and a picture message made to do harm could close the launcher.
- New permissions, used only as the default SMS app: receive SMS, MMS and WAP push, and notifications. Android's dialog also gives Settle the other permissions it declares among contacts, phone, SMS and microphone.

Tried on the emulator only. Not to be given the role on a phone in daily use before `docs/sms-checklist.md`.

## 0.10.0 (2026-11-25)

Features:

- Settle can turn with the phone, and People is two halves on a wide screen (N-11).
- Requests in plain words (T-47) and speaking into Type (T-48), both on the phone with no network.
- Double tap to turn the screen off, through an accessibility service that is told nothing (R-10).
- Choose the SIM for a person (P-24), share text to a person as a draft (P-22), and a contact's email, address and birthday (P-23).
- Quiet hours (W-16), people never held (W-17), recently dismissed (W-18) and a brightness slider (W-7).
- Work and Evening profiles (N-9).
- Pause before opening an app (T-45), and how often it was opened today (T-49).
- Choose favourites in Settle (P-21).
- Tap the clock for alarms and the date for today's events (R-9).
- `coin`, `dice`, `pick`, `password`, `note`, `sqrt`, `pi` and eleven more settings words (T-46).

Settle in Hindi (N-10): its screens, and the main typed commands (`टाइमर 10`, `प्रिया को कॉल करो`). Answers stay in English.

From an independent review of all of the above, before release. Every one was in this branch only:

- Typing "open cam" with two matching apps crashed the home screen (T-47).
- A request in plain words came before the app whose name was typed, so Enter on "phone pe" could call someone called Pe... (T-47).
- A draft could lose words or marks that were typed, as in "text Priya that is fine" (T-47). The same for notes and messages in Hindi (N-10).
- Turning the phone on Type, People or Waiting left the screen empty or torn (N-11).
- Another app could crash Settle with what it shared, and styled text was dropped (P-22). Shared or spoken words could go to a second Settle behind the one in front.
- People never held were held after a restart, until Settle was next on screen (W-17).
- "At night" meant noon and afternoon for twelve to four (T-47), and "two houses" was taken for two o'clock.
- Asking for the calendar in other words never offered its permission (T-14).
- A phone with no speech model for its language could never be spoken to (T-48).
- A timed session's timer started before the pause ended (T-45), and the hold menu kept offering the pause it already had.
- On a phone on its side, or with "More" open over the keyboard, the reply and Send had no room (N-11).
- A swipe up that began on the brightness slider changed it (W-7).
- "Turn off the torch" turned it on when it was off. The same for Do not disturb.
- A theme chosen while a profile showed its own changed nothing on screen, what a profile held could come after its end (N-9), and two switches were not in the settings file (N-8).
- Back from the dial pad threw away what was being shared (P-22).
- Below Android 11 a SIM is no longer offered for a person, since a call there could not use it (P-24).

Quality first, so what follows cannot quietly break calls, texts or layouts:

- Tests on a device (N-12, `android/device-tests.sh`): no swipe, hold, scroll, typing or Enter places a call or sends a text, and the one tap that should does. They run on an emulator only and refuse a phone.
- A short swipe goes a fifth of the way, not a third (G-1 to G-5).
- Reading texts asks the phone's store only for as many as are used (N-4).
- The main screens are compared with 120 stored pictures (N-12). Looking at them found four faults at the largest text, now fixed: Serif's card buttons ran under the hint, a number in Type broke across lines, Mono cut a favourite's name and Clear cut a person's number (N-5, R-3).
- The fonts are trimmed from 3.3 to 1.8 MB with no visible change.
- In Ink, Mono and the slab themes a favourite's "New text" no longer runs into the name in the largest font (N-5).

## 0.9.0 (2026-11-25)

- Icons (TH-13): a line icon beside the words of every row in Type that is not an app, every hold menu row, and the buttons and headings in People, Waiting, Widgets and settings. Drawn in each theme's own line. Notifications are grouped under their app's own icon. The resting screen has none.
- The icons are Lucide's (ISC), shipped as paths with their licence. No dependency was added.
- A row's quieter words in Type no longer take a third of it, and a person's row no longer repeats "Messages and calls". The arrow of a settings row sits at its end (TH-9).

Tried on the emulator only, in all ten themes at normal and at the largest font.

## 0.8.1 (2026-11-25)

From an independent review of 0.8.0. The first two were in every release before it.

- For a moment after opening a person, their page could still hold the last person's texts and number, and Call and Send would have used it (rule 2).
- Enter pressed straight after the last letter could run the row for the line before it, a call included (rule 2). It now waits for its own line.
- A reply half-typed in Waiting was wiped when the same person texted again. It is now the same draft as in People (P-17).
- "Copy" could offer the older of two codes in one notification (W-8).
- A notification that was held or put off could be held again when it came back, or stay listed after it had (W-10, W-12).
- Putting off, or pressing an app's button, could act on a newer message that nobody had seen (W-12, W-14).
- An app's button is offered from an app that could call only when it is known to be harmless, in any language (W-14, rule 2).
- `alarm 6:30 every day` rang once. `alarm in 24h` rang at once (T-37).
- A late undo could mark a conversation just read as unread (W-11).
- Reading a settings file could replace a newer snippet of the same name. What is on the phone now wins (N-8).
- A sum built to hide its size could crash Settle (T-11).
- Serif's tone can be locked when Serif is only the dark theme (TH-4, TH-12). Typing on rest works straight after settings (T-15).

## 0.8.0 (2026-11-25)

Fixed, all seen in ten themes at the largest font:

- The clock could shrink to a third of its size after Type was used, until the minute changed (R-1).
- The Ticket theme lost "Not this" when its button did not fit beside the other (R-3).
- A quieter line in Type was cut short ("Opens the conv…"), and so could be a number a row would call (T-7).
- The resting card lagged the clock by up to a minute (R-2).

Added:

- Birthdays on the resting card (R-7).
- "Join the meeting" on the card and in event lists, and an event's place on the map (R-8, D-3).
- A second theme while Android's dark theme is on (TH-12).
- Settings saved to a file and read back (N-8).
- `call <name>` offers each of the person's numbers (T-44).

## 0.7.0 (2026-11-25)

Fixed:

- A running timer from the newest clock app did not show in Waiting, because it has no words (5.8).
- A notification that landed while Waiting was open went above the top of the screen (W-1).
- A long hold menu could run off the screen in the largest font (G-8).

Added:

- Undo for a dismissed notification or person (W-11).
- Put a notification off for an hour, to this evening or to tomorrow morning (W-12).
- Show all of a long notification, and find codes anywhere in it (W-13, W-8).
- An app's own buttons, never one that calls (W-14).
- Apps that are never held (W-15).

## 0.6.0 (2026-11-25)

- A half-written text is kept while you are away, and Recent says "Draft" (P-17).
- The dial pad finds people by the letters on its keys (P-18).
- People's search looks inside texts and opens the conversation there (P-19), and finds contacts by number (T-38).
- "Open in" a chat app that knows the contact, for conversations only and never a call (P-20).

## 0.5.0 (2026-11-25)

Fixed, each measured on the emulator with the processor kept busy:

- Letters typed quickly in Type were lost or changed places: 0 of 8 words came out right, now 8 of 8. The dial pad and the People search had the same fault (T-1, P-8, P-9).
- With a hardware keyboard, typing on rest lost letters, and after Type had been left once it did nothing. 1 of 8 words came out right, now 8 of 8 (T-15).

Added:

- `alarm in 20 min`, and alarms that repeat (`alarm 6:30 weekdays gym`) (T-37).
- Typed digits find the people whose number contains them (T-38).
- When nothing matches, search the web or the app store for the words, by tap only (T-39).
- `tomorrow` and `agenda` (T-40).
- Pressure, energy, power, angle, frequency, fuel use, and `age 12 mar 1990` (T-41).
- "Just installed" apps (T-42), and hiding an app from the list (T-43).
- A theme's name switches to it. TH-7 was in the requirements and had never been built.

## 0.4.0 (2026-11-25)

Fixed, from the audit of 2026-11-25. Each has a test that failed first.

- `timer 30 seconds` started 30 minutes and `timer 1 hour` started one minute. Timers now take seconds, minutes and hours (K-1).
- `15% of 50` answered 8. Percentages keep their decimals (T-25).
- A large whole-number answer was rounded and looked exact. It is now exact (T-11, T-22, T-25).
- Crashes while typing: a label or title with `İ`, a sum with thousands of brackets, a unit with hundreds of digits. Stacked powers no longer hang (T-11, T-22, T-33).
- `2^4294967296` answered 1. It now has no answer (T-11).
- `event buy 2 marbles` became "buy" on 2 March. Only real month names count (T-23, T-33).
- `days until 29 feb` had no answer outside a leap year (T-23).
- Names are found without their accents (T-3).

- A text read in an open conversation came back on the resting screen as waiting (P-6).
- A text Android refused to send was lost from the reply field. It now stays, and Waiting says when a text was not sent (P-5).
- Two contacts with the same name and number crashed Type and People (N-6).
- A phone whose message, call or calendar store refuses a query, a widget whose setup screen cannot open, and a phone with no home-app dialog no longer crash Settle (N-6, WG-2, L-2).
- Widgets could stop updating after Settle was opened from its icon and then Home was pressed (WG-1).
- Android could copy Settle's stored numbers and settings to a new phone. It no longer does (rule 3).
- A seen mark is dropped after eight days, since it does nothing after seven.
- Declined calls say so, and blocked calls are not shown (P-16). Work apps carry Android's work badge (T-4).

Added:

- An app icon, with a themed version for Android 13 and later. Settle showed Android's blank one.

Faster:

- The release is shrunk: the APK goes from 21.5 MB to 4.4 MB, and memory in use from 63.6 MB to 49.2 MB on the emulator.
- One reading of contacts, calls, texts, calendar and apps serves every screen. Each screen used to make its own. Nothing is read while Settle is behind other apps (N-1, N-4).
- A letter typed is worked out once, not twice, and no longer asks Android about Do not disturb, rotation and the top app's shortcuts each time (N-2).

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
