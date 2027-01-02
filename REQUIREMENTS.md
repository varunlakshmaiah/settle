# Settle: Requirements

| | |
|---|---|
| Status | Draft v0.11 (core scope, system-app hand-offs, ten themes, Type learns and does more, chat replies and held notifications moved in from Later) |
| Date | 2026-11-10 |
| Stage | Prototype 1: Android launcher, core phone functions only |
| Related | [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/DESIGN.md](docs/DESIGN.md) |

**What changed from v0.1:** the AI router, voice, the MCP gateway and the web-view UI are moved to "Later" (section 10). Prototype 1 is a native launcher that reaches the functions every phone has out of the box through a small set of gestures.

**What changed from v0.2:** the launcher builds People, Waiting and Type itself. The camera and the clock are handed to the phone's own apps, because a built-in camera would take worse photos and a built-in alarm that fails once is too costly. See section 2.

**What changed from v0.3:** the launcher ships five selectable themes (section 5.11). The theme system is built in M1 with the default theme, and the other four are added in M5.

**What changed from v0.4:** two themes for bright daylight, Ticket and Plain, join the original five (section 5.11). L-5 and P-3 were also tightened during the build.

**What changed from v0.5:** on 2026-11-11 the owner handed over the application for a night of unattended work, with the instruction to add features that fit the principles in section 3. Everything added is listed with its own ID: T-9 to T-15, P-13, P-14, W-8 to W-10, R-6, G-7 and N-7. Three items moved in from section 10 in a reduced form: timed sessions (T-14), replies to chat apps from their notifications (W-9), and held notifications (W-10). None of it has been run on a real phone.

**What changed from v0.8:** on 2026-11-25 the owner asked for optimisation and more features. Added, each with its own ID and date: T-37 to T-44, P-16 to P-20, W-11 to W-15, R-7, R-8, D-3, N-8 and TH-12. K-1 takes seconds and hours. Two items moved in from section 10 in a reduced form: opening a contact's conversation in a chat app (P-20), and apps that are never held (W-15). None of it has been run on a real phone.

**What changed from v0.10:** on 2026-11-25 the owner decided open decision 3: Settle may be the default SMS app. Added: P-25 to P-31, an exception to rule 3 for the phone's own message store, and open decision 10. Rule 1 (no network) and rule 2 (explicit actions) are unchanged.

**What changed from v0.9:** on 2026-11-25 the owner asked for three lists of work, all of them: features (A), quality (B) and larger changes (C). Added: T-45 to T-48, W-16 to W-18, W-7 built, P-21 to P-24, P-11 built, R-9, R-10, TH-13, N-9 to N-12. Moved in from section 10 in a reduced form: voice (T-48, on the phone's own recogniser), plain-language requests (T-47, by local patterns and no model), people who are always let through (W-17). Not built: the default SMS role (open decision 3), because a fault there loses messages and picture messages cannot be tested on an emulator. Rule 1 (no internet) is unchanged.

## 1. Vision

Settle is a calmer way to use a phone. The home screen shows almost nothing. Everything a phone does by default (calls, texts, contacts, camera, clock, calendar, notifications, opening apps) is reachable in one or two steps through a fixed set of gestures, without hunting through apps.

The long-term direction is one interface for any device, with requests understood by an AI router and tools connected through MCP. That is not part of this prototype.

## 2. Scope of prototype 1

**In scope:** a native Android launcher with a resting screen and four gestures.

| Function | Approach |
|---|---|
| Calls, SMS, contacts (People) | Built into the launcher. This is the part no other launcher has. |
| Notifications (Waiting) | Built into the launcher. |
| App and contact search, typed commands (Type) | Built into the launcher. |
| Camera | One swipe opens the phone's own camera app. |
| Alarms and timers | Typed commands set them in the phone's own clock app. |
| Calendar | Read-only: the next event on the resting card and a `today` list. |

The stock Phone, Messages, Camera and Clock apps stay installed and keep working. The launcher never takes the default phone role. It can be the default SMS app only when the user makes it so (P-25). Until then nothing is lost if the launcher misbehaves.

**Out of scope for now:** see section 10. In short: no AI, no voice, no network features, no chat-app integration, no notification batching, no app time limits.

## 3. Principles

1. **Few steps.** Every core function is reachable from the resting screen in at most two actions.
2. **Calm by default.** No icon grid, no badges, no unread counts on the resting screen, no feeds.
3. **One place for people.** Calls, texts and notifications are handled inside the launcher. Where the phone's own app does a job better (camera, alarms), the launcher gets you there in one step instead of rebuilding it.
4. **Nothing happens by accident.** A call is placed or a message sent only from an explicit tap on a clearly labelled control.
5. **Private.** Everything stays on the phone. The app has no internet permission.
6. **Always escapable.** The user can get to Android's settings and switch launchers at any time.

## 4. Platform

- Android phone, portrait. Minimum Android 9 (API 28). Target the current stable SDK at build time.
- Native Kotlin with Jetpack Compose. One Gradle project, no web layer.
- Sideloaded personal build. Not intended for the Play Store.
- Design reference frame: 412 x 915.

## 5. Functional requirements

Priority: **P0** = the prototype is not usable without it, **P1** = should be in the prototype, **P2** = after the prototype works.

### 5.1 Launcher shell

| ID | Requirement | Priority |
|---|---|---|
| L-1 | The app registers as a home screen and can be set as the default launcher. | P0 |
| L-2 | On first run it offers to become the default launcher, using the system dialog. | P0 |
| L-3 | Pressing Home from anywhere returns to the resting screen. | P0 |
| L-4 | Back from a gesture destination returns to the resting screen. On the resting screen it does nothing. | P0 |
| L-5 | A way to open Android's home-app settings and system settings exists in every build: a hold on the resting screen offers both, Settle settings (also reached by typing `settings`) has both as buttons, and the crash screen has both. Until 2026-11-11 they were links at the top of Type; the owner moved them to the hold menu. They are no longer in plain sight. | P0 |
| L-6 | Each permission is requested only when the first screen that needs it opens, with a one-line reason. If refused, the screen says what is missing and offers to ask again. | P0 |

### 5.2 Resting screen

| ID | Requirement | Priority |
|---|---|---|
| R-1 | Shows a large clock and the date. | P0 |
| R-2 | Shows one card with the single most relevant item, or no card when there is nothing. Candidates in priority order: missed call, unread SMS, a text kept to reply to later (R-13), a chat message from someone chosen (R-11), low battery (R-6), next calendar event within two hours, a birthday today (R-7), next alarm within twelve hours. | P1 |
| R-3 | The card has one primary action (Call back, Reply, Open) and a "Not this" control that shows the next candidate. | P1 |
| R-4 | Shows a small gesture hint naming the four directions, in the form the active theme defines. It can be turned off in settings. | P0 |
| R-5 | Shows no app icons, badges or counts. | P0 |
| R-6 | A battery at or under 15 per cent and not charging is a candidate for the card, after people and before the next event. It is shown rounded down to five per cent so the card does not tick. | P1 |
| R-7 | A contact with a phone number whose birthday is today is a candidate for the card. Its action opens their conversation; it sends nothing. A birthday on 29 February shows on the 28th in other years. Added 2026-11-25. | P2 |
| R-8 | The next event's action is "Join" from fifteen minutes before it starts to ten minutes after, when its place or notes hold a link to a meeting (Meet, Zoom, Teams, Webex, Jitsi). The link opens in whatever app handles it. Otherwise the action is "Open event". Added 2026-11-25. | P1 |
| R-9 | A tap on the clock opens the clock app's alarms, and a tap on the date lists today's events. Both are named for TalkBack. Added 2026-11-25. | P2 |
| R-11 | A contact can be chosen, from their hold menu in People, to have their chat messages on the card. The newest message in a chat app's notification, in a chat with them alone and sent by their name as the contact has it (the notification's title where the app names no sender), is a candidate after unread texts. Its action is "Open in <app>", which opens the notification as tapping it would; it sends nothing. Needs notification access. Settings lists those chosen. Only contact ids are stored; the message is held in memory only. Added 2026-11-26 at the owner's request. | P1 |
| R-12 | An event whose title asks to call or text one contact ("Call mum", "text Asha Rao about Sunday", as `remind me to call mum at 6` makes) takes the event's place on the card, with "Call <name>" or "Text <name>". It is a candidate from two hours before it starts until it ends. "Call <name>" calls from that tap only, and only a contact with one number; one with several, and "Text <name>", open their conversation. It sends nothing. A name two contacts share, or nobody has, leaves it an ordinary event. Added 2026-11-26 at the owner's request. | P1 |
| R-13 | Holding someone's newest text, when it is theirs, offers "Reply later". Their newest text is then a candidate for the card, after unread texts, with "Reply to <name>", until a text to them is sent after it, from Settle or any other app (one that failed does not count). "Not this" on it lets it go for good, and the hold menu offers "Don't remind me to reply". Contacts only; only the contact id and the time are stored. Added 2026-11-26 at the owner's request. | P1 |
| R-10 | A double tap on the resting screen can turn the screen off, off by default. It needs an Android accessibility service that is set to receive nothing and read nothing, and only presses Android's lock. Settings says so, and that some banking apps object to any such service. Added 2026-11-25. | P2 |

### 5.3 Gestures

All start on the resting screen, away from the screen edges that Android reserves.

| ID | Gesture | Opens | Priority |
|---|---|---|---|
| G-1 | Swipe up | Type (5.4) | P0 |
| G-2 | Swipe right | People (5.5) | P0 |
| G-3 | Swipe left | The phone's camera app (5.6) | P0 |
| G-4 | Swipe down | Waiting (5.7) | P0 |
| G-5 | The reverse swipe, Back or Home returns to rest from any destination. | | P0 |
| G-7 | A short touch-feedback tick when a swipe commits to a destination, if the phone has touch feedback on. | | P2 |
| G-8 | A hold on a person, an app, a notification, a message or the resting screen opens a floating menu that names the thing and lists what can be done with it. The hold itself does nothing else: a call, a send or a dismissal happens only from a tap on a row of the menu (rule 2). Added 2026-11-11 at the owner's request. | | P1 |
| G-9 | In settings, each of the four swipes can be given an app to open instead of its own screen, as the left swipe opens the camera app. Default: each swipe's own screen. The gesture hint names the app. Opening a person from anywhere still shows People, and a key typed on rest still opens Type. Holding the resting screen still leads to settings (L-5), so a swipe can always be set back. Added 2026-11-11 at the owner's request. Since 2026-11-15 a swipe can also be given the Widgets screen (5.12); the hint then says "Widgets", and the camera is still found by typing `camera`. | | P1 |
| G-10 | A sideways swipe on a row slides it aside to show buttons: the actions its hold menu (G-8) offers, the first two behind a swipe right, as icons (phone, message, copy, app info, uninstall), and the next two behind a swipe left, in words. Type results, people in People (recents and search results) and notifications in Waiting have them. The swipe only shows the buttons: whatever happens, happens from a tap on a button that names it (rule 2), and a full swipe never acts by itself. A direction with nothing behind it is left to the screen, so in People a swipe left still returns to rest (G-5); there, rows open only to the right. In Waiting, a swipe left dismisses (W-4) and a swipe right shows the buttons. A tap on an open row closes it. TalkBack offers the same actions on the row. Favourite tiles have no swipe, since their layout changes with the theme. Added 2026-11-13 at the owner's request. | | P1 |
| G-11 | On the resting screen a swipe that starts at the very edge, at the height of a thumb, is Settle's, since Back does nothing there. Elsewhere the edges stay Android's. Added 2026-11-26. | P1 |
| G-6 | Transitions follow the finger and complete in about 200 ms. They respect the system "remove animations" setting. | | P1 |

Press and hold is reserved for voice (section 10) and does nothing in this prototype.

### 5.4 Type

| ID | Requirement | Priority |
|---|---|---|
| T-1 | Opens with the keyboard up and the input focused. | P0 |
| T-2 | Typing shows results under the input, which sits at the top of the screen: commands first, then contacts, then apps. When both contacts and apps match, commands and contacts fill the top half of the screen and apps the bottom half, each scrolling on its own. | P0 |
| T-3 | App and contact matching is local, instant, and tolerant of typos, partial names and missing accents (`zoe` finds Zoë). | P0 |
| T-4 | Every installed, launchable app is listed with its real icon and name, and the list stays current. | P0 |
| T-5 | Enter runs the top result. Tapping any result runs it. | P0 |
| T-6 | With an empty input, shows all apps in alphabetical order. | P0 |
| T-7 | Typed commands, matched by local patterns: `timer 10`, `alarm 6:30`, `call <name>`, `text <name>`, `torch`. A command shows as a result row saying exactly what it will do, and runs only when chosen. | P1 |
| T-8 | Selecting a contact opens that person in People. | P0 |
| T-9 | Type learns. Among equally good matches, the app opened most often from Type comes first. With an empty input, up to four apps opened most come first under "Often opened", then all apps from A to Z. Only an app's identifier and a count are stored, on the phone. | P1 |
| T-10 | Holding an app's row offers "Open", "App info" and "Uninstall" in the hold menu (G-8). Both open Android's own screens; nothing is removed without Android's confirmation. | P1 |
| T-11 | A typed sum (`12*7`, `(3+4.5)/2`, `240*15%`) shows its answer as a row. Choosing it copies the answer. The whole part of an answer is never rounded. | P1 |
| T-12 | A typed settings word (`wifi`, `bluetooth`, `battery`, `display`, `sound`, `storage`, `location`, `flight mode`, `date`, `accessibility`) opens that page of Android's settings. | P1 |
| T-13 | `search <words>` hands the words to the phone's browser, and `map <place>` hands the place to the phone's maps app. The launcher itself still has no internet permission and sends nothing anywhere. | P1 |
| T-14 | `<app> <minutes>` (for example `youtube 20`) opens the app and starts a timer for that long in the clock app. Up to 180 minutes. The row is offered only when the whole line is not itself an app's name. | P1 |
| T-15 | With a hardware keyboard, a letter or digit typed on the resting screen opens Type with it. | P2 |
| T-16 | `help` (or `?`) lists the typed commands. Choosing one puts it in the field; nothing runs from the list. | P1 |

**T-17 to T-35** were added 2026-11-12 at the owner's request: search that works like a command bar, all of it on the phone and offline.

| ID | Requirement | Priority |
|---|---|---|
| T-17 | A name's initials find it: `gm` finds Google Maps, `yt` finds YouTube. | P1 |
| T-18 | An app's name or short word, then words, offers to search inside that app (`yt cats`), for apps that have a search screen Android lets other apps open. | P1 |
| T-19 | Under the best-matching app, up to four of the shortcuts it offers the home screen (for example "Compose" in Gmail). Only possible while Settle is the home app. | P1 |
| T-20 | Among people who match equally well, those called and texted most in recent history come first. | P1 |
| T-21 | A typed phone number offers Copy, Call and Text, in that order, so Enter copies and never calls (rule 2). | P1 |
| T-22 | Units are converted: length, weight, volume, speed, area, data size, time and temperature (`5 km in mi`). | P1 |
| T-23 | Dates: `days until 25 dec`, `days since 1 jan`, `today + 90 days`, `week`, `week 46`. Day before month in numeric dates. | P1 |
| T-24 | Time zones: `time in tokyo`, `london time`, `9pm london in delhi`, from Java's own zone data. | P1 |
| T-25 | Percentages: `15% of 2400`, `2400 + 15%`, `tip 18% 1250`, `30 is what % of 120`. | P1 |
| T-26 | Number forms: hex, binary, octal, Roman numerals and words (`255 in hex`, `0xff`). | P2 |
| T-27 | `:fire` lists emoji by name; choosing one copies it. | P2 |
| T-28 | Quick links: a word and a link, set in settings. `{query}` in the link is replaced by the words typed after the word. The link opens in whatever app handles it. | P1 |
| T-29 | Short words: with a word typed, holding an app offers "Make <word> open <app>". That app then comes first for that word. Listed and removed in settings. | P1 |
| T-30 | Snippets: texts the user saves by name in settings; typing the name offers to copy the text. Kept only on the phone, copied as sensitive. | P1 |
| T-31 | Phone switches: `wifi`, `internet`, `nfc` and `volume` open Android's quick panels; `dnd` switches Do not disturb through notification access; `rotate` and `brightness 30` change system settings once the user allows "Modify system settings" on Android's own page, asked for the first time one is used (L-6). | P1 |
| T-32 | Media: `play`, `pause`, `next`, `previous` act like headset keys on whatever is playing; `play <words>` asks a music app to find and play them, unless the words name an app. | P1 |
| T-33 | Clock and calendar: `timer 10 tea` and `alarm 6:30 gym` carry a label; `timers` or `stopwatch` opens the clock app's timers; `event lunch fri 1pm` opens the calendar app's new-event screen filled in, and nothing is saved until the user saves it there. | P1 |
| T-34 | When a person is the top result, two more rows sit under it: "Call <name>" and "Text <name>". Each acts only when tapped (rule 2); Enter still only opens the person. | P1 |
| T-35 | With nothing typed, the last five lines that led somewhere show first, as "Searched before". Tapping one fills it in; holding or swiping one offers "Remove from searches" and "Clear all searches" (added 2026-11-26 at the owner's request). They are held in memory only and never written to disk, so a restart clears them. | P2 |
| T-36 | With nothing typed and more apps than fit on the screen, a strip of letters runs down the right edge beside the A to Z list. Tapping or dragging over a letter scrolls the first app under it to the top, and the letter shows large while dragging. Only letters that have apps are shown; names starting with anything other than A to Z go under `#`. The strip goes once something is typed. With a screen reader each letter is a button, "Jump to C". | P1 |

**T-37 to T-44** were added 2026-11-25, at the owner's request for more features.

| ID | Requirement | Priority |
|---|---|---|
| T-37 | `alarm in 20 min` sets an alarm that long from now, never sooner. `alarm 6:30 weekdays`, `weekends`, `daily` or named days (`alarm 6:30 mon wed gym`) repeats on those days, in the clock app. | P1 |
| T-38 | Three or more typed digits also find the people whose number contains them, under the rows of T-21. People's own search does the same. | P1 |
| T-39 | When nothing matches, two rows offer to search the web for the words and to look for them in the app store. Each acts only when tapped: Enter does nothing, so a mistyped name is never sent anywhere. | P1 |
| T-40 | `tomorrow` lists tomorrow's events and `agenda` the next seven days', each with its day. | P1 |
| T-41 | More answers: pressure, energy, power, angle, frequency and fuel use (`30 mpg in kmpl`), and `age 12 mar 1990`. | P2 |
| T-42 | With nothing typed, up to three apps installed in the last day and not yet opened show first, under "Just installed". | P2 |
| T-44 | `call <name>` offers a row for each of the person's numbers, up to three, the one used most in recent history first. | P1 |
| T-45 | An app can be given a pause: opening it from Settle shows its name, how often it was opened today and a five-second wait, then "Open <app>" and "Not now". Set from the app's hold menu, listed in settings. Added 2026-11-25. | P1 |
| T-46 | More words: settings pages (`hotspot`, `vpn`, `language`, `keyboard`, `sim`, `data usage`, `default apps`, `notifications`, `security`, `developer`, `about`), `sqrt(2)` and `pi` in sums, `coin`, `dice`, `roll 2d6`, `pick tea, coffee`, `password 16` (copied as sensitive, never shown) and `note <words>` for the phone's notes app. Added 2026-11-25. | P2 |
| T-47 | A request in plain words is understood by local patterns and shown as the same row as its command: "wake me at half past six", "set a timer for ten minutes", "remind me to call the bank tomorrow at 5pm", "how many days until christmas". Nothing runs until its row is chosen. It stays under an app whose own name was typed, never offers to call someone whose name was not, and never changes the words of a message or a note. No model and no network. Added 2026-11-25. | P1 |
| T-48 | A microphone beside the field listens once and puts the words in it, as if typed. It uses the phone's own on-device recogniser and the microphone permission, asked for on the first tap; a phone without one hands over to its own speech screen. Nothing runs until a row is chosen, and no sound is kept. Added 2026-11-25. | P1 |
| T-49 | An app's hold menu says how often it was opened from Settle today. Only a count per app and the day are stored. Added 2026-11-25. | P2 |
| T-50 | Another app may ask to add a shortcut, such as a web app. Settle names it and asks; added, it is found in Type by its own name, with its own picture, and a hold removes it. Shortcuts that apps offer are found by their names too, when no app or person has that name. Added 2026-11-26. | P1 |
| T-51 | An app from a work or second profile says so in words, as Android names it. Added 2026-11-26. | P1 |
| T-52 | Withdrawn the night it was added: a timer offered by the pause screen. It repeated T-14 and moved the buttons it stood under. | |
| T-53 | The row for `battery` says its level. Added 2026-11-26. | P2 |
| T-54 | A name in another script is also found as it sounds in English letters (Android 10 on). Added 2026-11-26. | P1 |
| T-43 | Holding an app offers "Hide from the list". A hidden app leaves the lists shown with nothing typed and is still found by typing its name. Settings lists hidden apps and brings them back. | P1 |

### 5.5 People (phone, SMS, contacts)

| ID | Requirement | Priority |
|---|---|---|
| P-1 | Shows up to six favourite people, laid out as the active theme defines (faces, a list, or tiles). Default set: starred contacts, then most contacted. | P0 |
| P-2 | Tap a face to open that person: their SMS thread and recent calls together, newest last. | P0 |
| P-3 | Tap Call on a person to place a call. Holding a face does not call, because a call needs a labelled control (section 6, rule 2). Android's own in-call screen handles the call. | P0 |
| P-4 | Shows the SMS conversation with a person, sent and received, from the phone's message store. | P0 |
| P-5 | Sends an SMS from the reply field. Long messages are split correctly. Delivery failure is shown. | P0 |
| P-6 | New incoming SMS appear in an open thread without refreshing. | P1 |
| P-7 | "Recents" lists recent calls and conversations across everyone, newest first. | P0 |
| P-8 | A dial pad for calling a number that is not a contact. Twelve raised keys with their letters, a delete key beside the number (a hold clears it), and one full-width call button that shows the number. The number is an editable field with a cursor and Android's copy and paste; pasted text keeps only digits, +, * and #. | P0 |
| P-9 | A search field finds any contact. | P0 |
| P-10 | Shows contact photos when they exist, initials otherwise. | P1 |
| P-11 | On dual-SIM phones, calls and texts use the system default SIM, or the one chosen for the person (P-24). | P2 |
| P-12 | Adding and editing contacts opens the system contacts editor. | P1 |
| P-13 | The dial pad suggests up to three contacts whose number contains the digits typed, once three digits are in. Tapping one opens that person. | P1 |
| P-14 | A person with several numbers shows "Use <number> for calls and texts" for each other number. Until one is picked, the number last used with them is used. | P1 |
| P-15 | On a phone with two SIMs in use, every control that places a call also says which SIM the call goes out on ("Call Asha · SIM 1"), when Android has a default SIM for calls. The person screen says which SIM calls and texts go out on, or that Android asks each time. Each past call and text in a conversation says which SIM it used. With one SIM, nothing about SIMs is shown. Settle shows the SIM; it does not choose it. It reads each SIM's slot and name, never its phone number. Needs the permission to read the phone's SIM state, asked for only from the person screen or settings. Added 2026-11-11 at the owner's request. | P1 |
| P-16 | A call the user declined says "Declined call". A call Android blocked is not shown. Added 2026-11-25. | P1 |
| P-17 | A half-written text is kept until it is sent or cleared, and Recents says "Draft". Kept in memory only, never on disk, so a restart clears it. Added 2026-11-25. | P1 |
| P-18 | The dial pad also finds people by the letters on its keys (`274` finds Asha), three digits in. Added 2026-11-25. | P2 |
| P-19 | From three letters, People's search also looks inside texts and lists up to twenty under "In messages". Tapping one opens that conversation at that text. Read from the phone's message store as it is typed, never indexed or stored. Added 2026-11-25. | P1 |
| P-20 | A contact known to a chat app shows "Open in <app>", which opens that conversation in the app. It uses the link the app itself put on the contact. Only links that open a conversation are offered, never one that starts a call (rule 2). Nothing of the chat is read. Added 2026-11-25. | P1 |
| P-21 | Favourites can be chosen in Settle: a person's hold menu adds or removes them, or puts them first. Chosen ones come before starred ones. Only contact ids are stored. Added 2026-11-25. | P1 |
| P-22 | Text shared from another app to Settle asks whom it is for and becomes that person's draft. It is never sent without the tap on Send (rule 2). Added 2026-11-25. | P1 |
| P-23 | A contact's page shows their email addresses, postal addresses and birthday from their contact, opened in the phone's mail and maps apps. Read when the page opens, never stored. Added 2026-11-25. | P2 |
| P-24 | On a phone with two SIMs in use, a person's page can set which SIM their calls and texts use. Every call control there names that SIM (P-15). Stored by contact id. Offered from Android 11, since before it a call cannot be given a SIM. Built for P-11 on 2026-11-25. | P1 |
| P-25 | Settle can be the phone's default SMS app. It is not until the user asks in settings and agrees in Android's own dialog. The row there says first what changes: RCS chats stop, since Android gives them to no other app, and Settle is then what saves and announces texts. Any other app can be chosen again at any time, and finds every text in the phone's own store. Added 2026-11-25 (open decision 3). | P1 |
| P-26 | As the default SMS app, an arriving text is saved in the phone's own store before anything else is done, in a process of its own so that a fault in a screen cannot lose it. Then it is announced, with the person's name. One that cannot be saved is shown in full in its notification, never dropped. A text is never held (W-10). | P0 once P-25 |
| P-27 | As the default SMS app, a sent text is recorded as sending, then as sent or as not sent. | P0 once P-25 |
| P-28 | A picture message appears in its person's timeline with its words and its pictures. As the default SMS app, the notice of one is stored before it is fetched, so that one Settle cannot fetch or read can still be fetched by another messaging app. Android does the fetching. While roaming it waits for a tap on "Get it". Sending pictures is P-43. A message to a group is shown as one, and a reply goes to its sender only, as it says. In the phone's store it is kept with its sender, since Settle does not know the phone's own number: another SMS app then shows it there and not in the group. | P1 |
| P-29 | As the default SMS app, a text that has been seen is marked read in the phone's store. | P1 |
| P-30 | As the default SMS app, a hold on a text can delete it, after a second tap that says so. | P1 |
| P-31 | A link to text a number opens that person with the words as a draft. "Reply with message" on an incoming call is sent by the phone app itself, as before. Where a phone app leaves it to the SMS app, it becomes a draft and a notification that says it is not sent yet (rule 2). | P1 |
| P-32 | A hold on a text offers what is in it: a code to copy, a web address to open (shown whole, web addresses only), a number to look at in People. It can also be forwarded, as a draft to whoever is chosen. A tap on a text does nothing. Added 2026-11-26. | P1 |
| P-33 | Recents lists people. Senders with a name or a short number are apart, under "Services", a word that is there only when there are any. Added 2026-11-26. | P1 |
| P-34 | A row in Recents whose call or text is new has the theme's attention mark. No count. Added 2026-11-26. | P1 |
| P-35 | A number that is nobody's, typed in search or on the dial pad, has a page to call, text or save it from. Search also finds senders by name. Added 2026-11-26. | P1 |
| P-36 | With two SIMs in use, and one of them Android's choice, a hold on a person, and the dial pad, also offer this one call on the other SIM, named on the control (Android 11 on). Added 2026-11-26. | P1 |
| P-37 | The dial pad offers the phone's own dialler, with the number in it, for an emergency number, a code with * or #, and when calling is not allowed. Nothing is dialled from Settle. Added 2026-11-26. | P0 |
| P-38 | A conversation can be read further back, three hundred texts at a time up to six thousand, and so far a text found by searching is gone to. Added 2026-11-26. | P1 |
| P-39 | As the default SMS app, a hold on a person can delete all texts with them, after a second tap that says how many. By their exact numbers, never by thread, and none that came since they were counted. Calls stay. Added 2026-11-26. | P1 |
| P-40 | A hold on a number that is nobody's can block it. As the default SMS app it goes on Android's own list, after a second tap that says what that does. Otherwise the row says what it does: copies the number and opens that list. Added 2026-11-26. | P1 |
| P-41 | As the default SMS app: texts from people, from services and offers have their own notification kinds, an offer is quiet unless it holds a code, several from one person are kept together, Do not disturb knows the person, and a notification can be marked read. Added 2026-11-26. | P1 |
| P-43 | As the default SMS app, "Add a picture" beside a person's text field opens Android's own photo picker, so Settle sees only the one picture chosen. It is shown small with "Remove picture" until it goes. "Send to <name>" sends it with any words typed, as one picture message, only from that tap (rule 2). It is made small enough for the operator's limit and kept in the phone's store as on its way, then sent or not sent; one that has not gone in ten minutes is not sent. One picture at a time, to one person. Added 2026-11-26. | P1 |
| P-42 | Where a text will be charged as more than one, the number of texts is said beside Send. Nothing is said for one. Added 2026-11-26. | P2 |

Known limits, accepted for the prototype:

- RCS chats do not appear. Android gives them to no other app.
- Unless it is the default SMS app (P-25), the launcher cannot delete messages or mark them read for other apps. It tracks "seen" itself. A text that lands while its conversation is open counts as seen.

### 5.6 Capture (camera)

| ID | Requirement | Priority |
|---|---|---|
| C-1 | Swipe left opens the phone's default camera app, ready to take a photo. | P0 |
| C-2 | Back or Home from the camera returns to the resting screen. | P0 |
| C-3 | If no camera app can be found, the swipe shows a one-line message instead of doing nothing. | P0 |
| C-4 | Typing `photos` opens the phone's gallery app. | P1 |

The launcher does not request the camera permission and contains no camera code.

### 5.7 Waiting (notifications)

| ID | Requirement | Priority |
|---|---|---|
| W-1 | Lists current notifications from all apps, using notification access. | P0 |
| W-2 | People come first: missed calls with Call back, unread SMS with an inline reply field. | P0 |
| W-3 | Other notifications are grouped by app. Tapping one opens it in its app. | P0 |
| W-4 | A notification can be dismissed by swiping it to the left. A swipe to the right shows its other actions (G-10). "Clear all" dismisses everything that can be dismissed. | P0 |
| W-5 | Media playback shows play, pause and skip controls. | P1 |
| W-6 | Quick controls at the top: torch, and volume. | P1 |
| W-7 | Brightness control: a slider in Waiting, set by a tap or a drag along it and never by a swipe across it, once the user allows "Modify system settings". | P2 |
| W-8 | A notification whose text holds a one-time code gets a "Copy 482913" button. The code is found on the phone by pattern and copied only on that tap, marked as sensitive. | P1 |
| W-9 | A notification from an app that accepts typed replies (most chat apps) gets "Reply to <name>". That opens a field and "Send to <name>", which sends through the app's own reply action, exactly as replying from Android's notification shade does. Nothing is sent without the tap on Send. | P1 |
| W-10 | Held notifications, off by default. When on, a notification that is not from a person and not urgent is held and delivered with the others at the next delivery time: on the hour, or at 9, 12, 3, 6 and 9. Calls, messages, conversations, alarms, reminders, navigation, media and anything in progress are never held. Waiting lists what is being held, and a held notification can be opened early. | P1 |
| W-11 | A dismissed notification or person can be brought back with "Undo" for six seconds, shown at the bottom of Waiting. Until then nothing is dismissed in Android. Leaving Waiting ends the wait. A newer message in the same notification is never dismissed with the old one. "Clear all" still asks once and has no undo. Added 2026-11-25. | P1 |
| W-12 | Holding a notification that can be dismissed offers to show it again in an hour, this evening at 6 (until 5), or tomorrow at 9. Android keeps it and posts it again. Waiting lists it under "Coming back". Added 2026-11-25. | P1 |
| W-13 | Holding a notification with more text than its row shows offers "Show all of it". Codes (W-8) are looked for in all of it. Added 2026-11-25. | P1 |
| W-14 | Holding a notification offers up to three of its app's own buttons ("Mark as read", "Archive"). Never one that calls, and none from the phone or messages app (rule 2). From an app that could place a call, only buttons known to be harmless. Added 2026-11-25. | P1 |
| W-15 | While holding is on (W-10), holding a notification down offers "Never hold <app>". Settings lists those apps and removes them. Added 2026-11-25. | P1 |
| W-16 | Quiet hours, off by default: what W-10 would hold is held from the chosen evening hour to the chosen morning hour and delivered then, with holding on or off. Added 2026-11-25. | P1 |
| W-17 | A contact can be chosen as never held: a notification whose title is their name comes through at once. Settings lists them. Only the contact's id is stored. Added 2026-11-25. | P1 |
| W-18 | The last twenty notifications dismissed in Settle are listed on request at the end of Waiting and can be opened again while their app allows it. In memory only. Added 2026-11-25. | P2 |
| W-19 | A hold on an app's name in Waiting clears everything from it (they are then in "Recently dismissed") or opens Android's page for its notifications. Added 2026-11-26. | P1 |

Unless holding is turned on (W-10), notifications arrive and sound as Android normally delivers them.

Known limits of W-9 and W-10, accepted:

- A reply goes through whatever the app put on its notification. If the app withdraws it, the reply fails and the screen says so.
- Android tells the launcher about a notification only after posting it, so a held notification may make a brief sound before it is put away. It sounds again when delivered.
- A held notification cannot be delivered early, only opened early. Android offers no way to release one.
- There is no list of chosen people who are let through. Apps can be (W-15).

### 5.8 Clock

| ID | Requirement | Priority |
|---|---|---|
| K-1 | `timer 10` starts a 10 minute timer in the phone's clock app without opening it, and confirms with a short message. Seconds and hours need their unit: `timer 45s`, `timer 1h30`, `timer 1 hour 20 min`. Up to 24 hours. Before 2026-11-25 `timer 30 seconds` started 30 minutes. | P1 |
| K-2 | `alarm 6:30` sets an alarm in the phone's clock app without opening it, and confirms with a short message. | P1 |
| K-3 | Typing `alarms` opens the clock app's alarm list. | P1 |
| K-4 | The next alarm time, as reported by Android, is a candidate for the resting card. | P1 |
| K-5 | If the clock app does not support silent setting, the command opens it with the values filled in. | P1 |

Ringing, snoozing and stopping are handled by the clock app. Its running timers and alarms appear in Waiting as ordinary notifications, as "In progress" when the clock app gives them no words. The launcher schedules nothing itself.

### 5.9 Calendar

| ID | Requirement | Priority |
|---|---|---|
| D-1 | Reads events from the phone's calendars and feeds the next one to the resting card. | P1 |
| D-2 | Typing `today` shows today's events. Tapping an event opens it in the calendar app. | P1 |
| D-3 | Holding an event offers to open it, to join its meeting when it has a link (R-8), and to show its place in the maps app when it has one. Added 2026-11-25. | P2 |

### 5.10 Settings

One screen, reached by typing `settings` or from the escape route in L-5: theme, favourite people, gesture hint on or off, what each swipe opens (G-9), default-launcher shortcut, and a list of permissions with their state.

| ID | Requirement | Priority |
|---|---|---|
| N-9 | Two profiles, Work and Evening, off by default. Each keeps a theme, a holding mode and hidden apps, and takes over between its hours, on weekdays or every day. What one holds comes no later than when it ends. Added 2026-11-25. | P2 |
| N-10 | Settle speaks the language Android gives it: English and Hindi. The main typed commands work in Hindi too. Added 2026-11-25. | P2 |
| N-11 | Settle can turn with the phone, off by default, and lays the resting screen out in two halves when it is wider than tall. On a wide screen People shows the list and the person side by side. Added 2026-11-25. | P2 |
| N-12 | Tests on a device show that no swipe, hold, scroll or Enter places a call or sends a text, and compare the main screens in every theme with stored pictures. Added 2026-11-25. | P1 |
| N-8 | Settings can be saved to a file the user names in Android's file chooser, and read back from one. Reading one back adds to what is there and removes nothing: themes and switches come from the file, and short words, links, snippets, hidden apps and apps let through are joined, what is here winning where both have one. Widgets, counts of opened apps and seen marks are never in the file. Added 2026-11-25. | P2 |

### 5.11 Themes

Fourteen themes, each a complete look. Gestures, screens, wording and behaviour are identical in all of them. Full specifications are in [docs/DESIGN.md](docs/DESIGN.md).

| Theme | Look |
|---|---|
| Serif (default) | Large serif type on a flat tone that follows the time of day: dawn, day, dusk, night |
| Classic | Near-black with bordered cards and a lime accent |
| Mono | Pure black, monospace type, square corners, one signal colour |
| Ink | Off-white and solid black, heavy type, thick rules, no colour |
| Blocks | Deep navy with large rounded slabs in four bright colours |
| Ticket | For bright daylight. White coupon stock, navy type and rules, the clock in carbon purple, the one item as a stamped coupon |
| Plain | For bright daylight. Black on white in the phone's own typeface with one blue, to match stock Android |
| Garden | Warm cream, sage and terracotta, a soft serif and rounded cards |
| Clear | The easiest to read: the largest type, black on warm white, one deep blue, dark outlines |
| Bloom | Soft pastel slabs on blush with round friendly letters |
| Wallpaper colours | Plain's type and shapes in the colours Android takes from the phone's wallpaper, light or dark as the phone is |
| Schematic | A light technical drawing: coordinate rails, bracketed panels, crosshair favourite faces and indexed labels |

| ID | Requirement | Priority |
|---|---|---|
| TH-1 | The theme is chosen in settings from a list showing a small preview of each. The change applies at once, with no restart, and is remembered. | P1 |
| TH-2 | A theme supplies colours, type, shape, and a variant for three components: the resting layout, the favourites layout in People, and the gesture hint. Every other screen is drawn from the theme's colours, type and shape alone. | P0 |
| TH-3 | No screen contains a colour, font or corner radius that does not come from the active theme. Widgets on the Widgets screen are drawn by their own apps and are exempt; their frames are not (WG-1). | P0 |
| TH-4 | The Serif theme changes tone with the time of day. Settings can lock it to one tone. | P1 |
| TH-5 | Every theme meets the contrast and touch-target rules in N-5, in every tone. | P0 |
| TH-6 | All fonts are bundled in the app. Check each font's licence allows bundling before adding it. | P0 |
| TH-10 | A setting shows the phone's own wallpaper behind the resting screen, off by default. The picture is chosen in Android's wallpaper chooser; Settle never reads or stores it. A veil of the theme's ground colour sits over it. With it on, TH-5's contrast promise cannot be kept for every picture, and the setting says so. Every other screen stays opaque. Added 2026-11-11 at the owner's request. | P2 |
| TH-9 | What can be pressed looks pressable, in every theme. Buttons and cards stand off the ground; a text action is underlined; a row that opens something ends in a small arrow; a field is not raised. A theme shows this its own way: a soft shadow where it has shadows, a heavier outline in ink where it has none (Mono, Ink). Layouts do not change. Added 2026-11-11 at the owner's request. | P1 |
| TH-8 | At least one theme stays readable in direct sunlight at arm's length: a light ground, text contrast well above the minimum, and body text larger than the dark themes use. Ticket and Plain are built for this. | P1 |
| TH-7 | Typing a theme's name (`mono`, `ink`) offers "Switch to this theme" as a command. | P2 |
| TH-13 | Rows and buttons that do something carry a line icon beside their words. The words always stay: only the swipe buttons (G-10), a cross, a back arrow and a delete key are an icon alone, and each is named for TalkBack. One set of icons, drawn in each theme's own line weight and ends, growing with the text. The resting screen has none but the arrows of its hint (R-5). In very large text a tight row keeps its words and drops its icon (N-5). Added 2026-11-25 at the owner's request. | P1 |
| TH-12 | A second theme can be chosen for while Android's dark theme is on. Off by default. Added 2026-11-25. | P2 |
| TH-14 | Wallpaper colours: a theme in the colours Android 12 and later take from the wallpaper, so it changes when the wallpaper does, and turns dark with the phone. Plain's type, shapes and layouts. Each colour role takes a shade whose lightness keeps TH-5's contrast for any wallpaper. Before Android 12 it is Plain. Settle never reads the wallpaper itself. Added 2026-11-26. | P2 |
| TH-11 | Three themes for people the first seven miss, added on 2026-11-15: Garden for anyone who finds the others cold, Clear for older eyes and low vision (the largest body text and labels of any theme), and Bloom for anyone who wants something cheerful and gentle. | P1 |
| TH-15 | Schematic: a light technical-drawing theme with coordinate rails, a split clock, bracketed panels, crosshair favourite faces and compass-letter gesture labels. It uses the same screen contents, gestures and safety rules as the other themes, with no gradients, blur or shadows. Added 2026-12-02. | P2 |
| TH-16 | Slate: matte warm-stone paper, slate ink, 4 dp corners and bordered containers, for long reading with little glare. Added 2026-12-04, recorded here 2026-12-31. | P2 |
| TH-17 | Signal: true black for OLED screens with warm amber text, for night and for a phone in a car mount. Added 2026-12-04, recorded here 2026-12-31. | P2 |

Not themeable: gesture directions, what each screen contains, and the safety rules.

### 5.12 Widgets

Added on 2026-11-15 at the owner's request. Off unless a swipe is given the Widgets screen in settings (G-9). Settle hosts the widgets; it adds no permission, and it stores only each widget's id and height, never what it shows.

| ID | Requirement | Priority |
|---|---|---|
| WG-1 | The Widgets screen shows the user's widgets in one column, each the full width of the screen, in the order the user chose. It scrolls when they do not fit. | P1 |
| WG-2 | "Add a widget" opens Settle's own list of every widget installed apps offer, under each app's name, with Android's preview. Choosing one adds it, after Android's "Create widget" dialog and the widget's own setup screen if it has them. Cancelling either adds nothing and leaves no widget id behind. | P1 |
| WG-3 | A hold anywhere on a widget, as on any home screen, or a tap or hold on the named strip under it, offers Move up, Move down, Taller, Shorter and Remove, each only when it would change something (G-8). Remove takes a second tap that says its settings go too (changed 2026-11-26). Taller and Shorter step 40 dp within the sizes the widget allows. A quick tap or a scroll still goes to the widget. | P1 |
| WG-4 | With no widgets, the screen says what it is for and shows "Add a widget". | P1 |
| WG-5 | The column and each height are remembered across restarts. A widget whose app is gone shows "This widget's app was removed" with Remove. | P1 |
| WG-6 | Back, Home and the reverse swipe return to rest. The side gutters stay empty so the swipe can start there. | P0 |

### 5.13 Updates

| ID | Requirement | Priority |
|---|---|---|
| U-1 | Settings has an About section naming the installed version. "Check for updates" opens Settle's GitHub Releases page in the user's browser. Settle does not download or install updates itself and keeps no Internet permission. | P2 |
| U-2 | When Settle crashes it keeps one fault report: the versions of Settle and Android, the phone's model, the kind of each error and the places in Settle's code. The process that takes in texts (P-26) keeps its own. Never an error's message, which can hold what was typed or read (rule 3). "Report a problem" in About copies the last report, if there is one, and opens a new GitHub issue in the browser. The plain screen after repeated crashes (N-6) offers "Copy fault report". Nothing is sent by Settle. | P2 |

## 6. Safety and privacy rules

These are requirements, not guidelines.

1. **No network.** The app does not declare the internet permission. Fonts and all assets are bundled.
2. **Explicit actions only.** A call is placed or an SMS sent only from a tap on a control labelled with the action and the person. One exception, at the owner's request on 2026-11-14: the call button a swipe shows on a row (G-10) is a phone icon, with the person's name on the row beside it and "Call <name>" as its spoken label. Typed commands show what they will do and run only when chosen.
3. **Data stays put.** Contacts, messages, call history and notifications are read from the system and never copied off the phone, logged, or written to files that are backed up. Nothing Settle stores goes to a cloud backup or to a new phone. The one thing written is what Android asks of the default SMS app (P-25): texts, in the phone's own message store, and a number the user blocks, in Android's own list (P-40).
4. **Least permission.** A permission is requested only when its screen is first used. Every screen degrades to a clear explanation without its permission.
5. **Escape route.** L-5 works in every build, including when a screen crashes.

## 7. Non-functional requirements

| ID | Requirement |
|---|---|
| N-1 | The resting screen is usable within 300 ms of pressing Home when the process is alive, and within 1 s from cold start. |
| N-2 | Search results update within 50 ms of a keystroke. |
| N-3 | The camera app is launched the moment the left swipe completes, with no intermediate screen. |
| N-4 | Idle battery use is indistinguishable from a stock launcher. |
| N-5 | Touch targets are at least 48 dp. Text contrast is at least 4.5:1. Works with TalkBack and with the system font size raised. Every gesture has a non-gesture equivalent for accessibility. |
| N-6 | A crash in any screen returns to a working resting screen. The phone is never left without a usable home screen. |

## 8. Milestones

Each milestone ends with a build installed on a real phone.

| | Milestone | Done when |
|---|---|---|
| M0 | Skeleton | A Compose app builds, installs, registers as a launcher and shows the clock. The escape route works. |
| M1 | Rest and Type | The theme system with the Serif theme only (TH-2, TH-3). Resting screen with gesture hint, the four gestures (left opens the camera app, the others lead to placeholder screens), full app search and launch (5.1, R-1, R-4, R-5, 5.3, T-1 to T-6, C-1 to C-3). Usable as a daily launcher from here on. |
| M2 | People | Favourites, person view, call log, placing calls, dial pad, reading and sending SMS, contact search (P-1 to P-9, T-8). |
| M3 | Waiting | Notification list, missed calls and unread SMS first, dismiss, clear all (W-1 to W-4). Resting card for missed call and unread SMS (R-2, R-3). |
| M4 | Commands, clock, calendar | Typed commands, timers and alarms set in the clock app, calendar and next alarm on the card, `today` (T-7, 5.8, 5.9, C-4). |
| M5 | Themes and polish | Settings screen with the theme picker, the other four themes, Serif time-of-day tones (5.11). Remaining P1 items, performance targets, accessibility pass in every theme, crash recovery. |

From M1, use the build as the daily launcher so problems surface early. Keep the stock launcher installed as the way back.

## 9. Open decisions

Defaults are in place so work is not blocked. Change them here when decided.

| # | Question | Default for now |
|---|---|---|
| 1 | App package name | `dev.oneos.launcher` |
| 2 | How favourites are chosen | Starred contacts, topped up with most contacted, editable in settings |
| 3 | Should the launcher become the default SMS app later, to show multimedia messages and manage read state? | Yes, decided by the owner on 2026-11-25 (P-25 to P-31). It is not to be given the role on a phone in daily use before it has been tried with a spare one. |
| 10 | Where a phone app leaves "Reply with message" to the SMS app, may Settle send it at once? | No: it becomes a draft, since rule 2 asks for a control of Settle's own that names the send. Android's own phone app does not ask Settle. |
| 4 | What press-and-hold does until voice exists | Nothing |
| 5 | Default theme | Serif |
| 6 | Should the gesture hint fade after the first week? | Stays until turned off |
| 7 | Is People useful enough with SMS and calls only, or do chat-app replies need to move up from "Later"? | Moved up in part on 2026-11-11: chat messages can be answered from Waiting (W-9). They still do not appear in People. |
| 8 | In the Serif theme, should favourite faces be sized by how often you contact each person? | Yes. Positions stay fixed; only sizes change, and no more than once a week. |
| 9 | When does each Serif tone apply? | Dawn 05:00 to 08:00, day 08:00 to 17:00, dusk 17:00 to 20:00, night otherwise. Fixed hours, not sunrise, so no location is needed. |

## 10. Later

Not part of prototype 1. Listed so the design leaves room for them.

- **Built-in camera:** only if the stock camera hand-off proves too slow or awkward. A built-in camera loses the manufacturer's image processing.
- **Built-in alarms and timers:** only if silent setting through the clock app proves unreliable on the target phone.
- **Voice, further:** press and hold anywhere to speak. Speaking into Type is now T-48.
- **AI router:** requests routed to a tool by a model (plain requests by local patterns are now T-47), with a "Needs your OK" step for anything that sends or changes data.
- **MCP gateway:** cloud services reached through MCP servers, with results drawn as panels.
- **Chat apps:** fuller integration where a service offers an official API. Replies from notifications are now W-9, and opening a contact's conversation in its app is P-20.
- **Held notifications, further:** choosing people who are always let through. The basic holding is now W-10, and choosing apps is W-15.
- **Timed sessions, further:** closing or blocking the app when the time is up. Opening an app with a timer is now T-14.
- **Device owner mode:** real app blocking and single-app pinning on a dedicated phone.
- **Other devices:** a Mac shell and a minimal Linux image. A shared web UI layer would be reconsidered then.
