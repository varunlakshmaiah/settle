# Settle: Architecture (prototype 1, Android core)

How the requirements in [REQUIREMENTS.md](../REQUIREMENTS.md) are met. This is a starting design. Where it turns out wrong during the build, fix this document in the same change.

## Overview

A single-activity native app in Kotlin and Jetpack Compose. There is no web layer, no server and no network access. Every screen reads from Android's own data stores through a repository and never copies that data elsewhere.

The launcher builds three things itself: People, Waiting and Type. The camera and the clock are handed to the phone's own apps through standard intents.

```
LauncherActivity
  GestureHost ── Rest ── Type
                  │  ├── People ── Person
                  │  ├── Waiting
                  │  └── (left swipe) ──> camera app
                  │
  ViewModels (one per screen)
                  │
  Repositories:  Apps · Contacts · CallLog · Sms · Notifications
                 Calendar · Settings
  Hand-offs:     SystemApps (camera, gallery, clock)
                  │
  Android:       LauncherApps · ContactsContract · CallLog · Telephony
                 NotificationListenerService · CalendarContract
                 AlarmClock intents · MediaStore camera intent
```

## Modules

| Module | Responsibility |
|---|---|
| `LauncherActivity` | The only activity. Declared as a home screen. Handles Home and Back. Hosts the Compose tree. |
| `GestureHost` | Owns the resting screen, the three in-launcher destinations, the drag gestures between them, and the left-swipe hand-off. |
| `AppsRepository` | Installed apps, icons and names, kept current. |
| `ContactsRepository` | Contacts, starred contacts, photos, lookup by number. |
| `CallLogRepository` | Recent and missed calls. Places calls. |
| `SmsRepository` | Reads threads, sends messages, watches the message store for new ones. Tracks "seen" locally (from M3). |
| `NotificationRepository` | Backed by a `NotificationListenerService`. Exposes current notifications as a flow, plus dismiss and media controls. |
| `CalendarRepository` | Upcoming events. |
| `SystemApps` | The only place that launches other apps for a job: camera, gallery, set alarm, set timer, show alarms, and the GitHub Releases page (U-1). Reports whether a handler exists. Also reads the next alarm time from Android. |
| `Search` | Fuzzy matching over apps and contacts. |
| `CommandParser` | Turns typed text into a command (`timer 10`, `call priya`) or nothing. Pure function, no side effects. |
| `RestCardRanker` | Picks the one item for the resting card from the candidates in R-2. Pure function. |
| `SettingsStore` | The chosen theme, the Serif tone lock and whether the gesture hint shows, in SharedPreferences. Null until read, and the launcher draws nothing until then, so no wrong theme flashes at start. |
| `CrashGuard` | Counts crashes. After two within a minute, the next start shows a plain screen with the escape route. |
| `SeenStore` | When each number's calls and texts were last seen in Settle. |
| `OneTheme` | The active theme: colours, type, shape and the three component variants. Provided to the whole Compose tree. |

Rules:

- Repositories expose Kotlin flows. Screens observe them and never query Android directly.
- All data access is off the main thread.
- `Front` (`data/Front.kt`) says when the launcher is on screen and shares each repository's reading, so one change in the phone's data is read once for every screen that shows it. While the launcher is behind other apps a change is only noted, and read when it comes back. It counts started activities, because Home can replace one opened from its icon before that one has stopped.
- A store that refuses a query gives an empty list, not a crash (N-6).
- Nothing read from the system is written to disk by the app, except the "seen" markers and favourites.
- The app runs no background work of its own beyond the notification listener.

## Navigation and gestures

- The resting screen is the centre. Type, People and Waiting are each one drag away: up, right, down.
- Use one draggable container with a two-axis offset, so the destination follows the finger and settles on release. Lock to one axis once the drag passes the touch slop.
- The left swipe has no screen of its own. Show a brief camera affordance following the finger, and launch the camera app when the drag commits. If the user returns with Back or Home, they land on rest.
- Start gestures inside the content area. Android reserves the left and right edges for Back and the bottom edge for Home when gesture navigation is on. Test with both gesture and three-button navigation.
- Back and Home always return to rest. The activity is single-instance for its task so Home lands on the same screen.
- Provide accessibility actions on the resting screen for each destination, so TalkBack users can reach them without swiping (N-5).

As built in M1 (`ui/GestureHost.kt`):

- `GestureHostState` holds the offset, the destination and the axis lock. The activity owns it, so `onStop` can reset it to rest and `onNewIntent` (Home pressed while in front) can send it to rest.
- Letting go commits to the destination after a flick in its direction, or a slow drag past a fifth of the screen (a third until 2026-11-25, which half of all short swipes missed), and the same on the way back. Otherwise it returns.
- A drag that starts on a scrolling list reaches the host through nested scrolling: the host takes only what the list cannot use. So on Type, swiping down returns to rest only when the list is already at its top. A drag that has scrolled the list never moves the host, even after the list reaches its end.
- Each label in the gesture hint is also a button. That is the non-gesture way to each destination until the hint can be turned off (M5), when accessibility actions must replace it.
- The camera is launched when the left swipe commits, not when its animation ends (N-3).
- Destinations other than rest are composed only while on screen, so the keyboard and TalkBack never see a hidden one.
- The escape route (L-5) is in the menu a hold on the resting screen opens: "Settle settings", "Home app settings" and "System settings". The same two Android pages are buttons in Settle settings and on the crash screen.
- First run (L-2): if Settle does not hold the home role when it is opened, it shows Android's role dialog. No "already asked" flag is stored. The manifest also declares a launcher icon so a fresh install can be opened from the old launcher. Settle leaves itself out of its own app list.

## Theming

Fourteen themes are specified in [DESIGN.md](DESIGN.md). Build the theme system in M1 with Serif only; add the others in M5 and later. Getting the structure right in M1 is what makes later themes cheap.

- `OneTheme` is an immutable data class holding:
  - `colors`: the eight roles (`ground`, `surface`, `line`, `ink`, `muted`, `accent`, `onAccent`, `attention`), plus an optional slab palette.
  - `type`: text styles by role (clock, title, name, body, label), each with its font family, size and weight.
  - `shape`: control radius, container radius, rule thickness, and a container style (bare, bordered or filled).
  - `variants`: three enums, `RestLayout`, `FavouritesLayout` and `GestureHint`.
- It is provided through a `CompositionLocal`. Screens read `OneTheme.current` and nothing else for appearance.
- Each theme is one file that builds a `OneTheme`. Serif builds one per tone.
- The three variant components are each a `when` over their enum, with one composable per theme. Everything else is a single composable that reads colours, type and shape.
- `attention` is a style, not only a colour, because Ink marks attention by inversion. Model it as a small sealed type (dot, ring, square, inverted) so components do not branch on the theme's name.
- The Serif tone comes from a clock-driven flow that emits only when the tone boundary is crossed, so the tree is not recomposed every minute for it.
- A lint check or a unit test should fail if a screen file contains a literal colour or font (TH-3).
- Fonts are bundled as resources. Eleven font files; confirm each licence permits bundling. A variable font must set its weight axis (`FontVariation.weight`), or it draws at its default weight whatever weight is asked for.

As built in M1:

- Type roles are `clock`, `title`, `name`, `headline`, `item`, `body` and `label`. `item` is the list-row style.
- `shape` holds ready-made shapes (`control`, `container`, `iconTile`), the rule thickness, the screen side padding, the container style and the attention style. The attention style is an enum (dot, ring, square, inverted), which is enough until a style needs data of its own.
- The variant components for rest and the gesture hint live in `ui/rest/`, not `ui/theme/`, so the TH-3 test covers them. Each variant enum has only its Serif entry until M5.
- The Serif tone is worked out from the same once-a-minute clock that drives the resting screen. The theme object is rebuilt only when the tone changes.
- `ThemeTest` is the TH-3 and TH-5 check. It scans every file under `ui/` outside `ui/theme/` for literal colours, fonts, text sizes and corner shapes, and computes contrast for every tone.
- `ui/theme/Text.kt` is the themed text composable. `ui/Glyph.kt` holds Settle's icons as paths (Lucide 1.66.0, ISC, licence in `assets/licenses/`) and draws them in the theme's line (`shape.icon`) and a colour passed from the theme. They are decorative for TalkBack: the words beside them, or a label at the call site, say the same. No Material dependency is used. A menu row or a swipe button is a `HoldAction`: a label, an icon and what it does.
- Bundled so far: Instrument Serif Regular and the DM Sans variable font, both under the SIL Open Font License 1.1. Their licence texts ship in `assets/licenses/`.

As built in M5:

- Fourteen themes exist: `Serif.kt`, `Classic.kt`, `Mono.kt`, `Ink.kt`, `Blocks.kt`, the two daylight themes `Ticket.kt` and `Plain.kt`, `Garden.kt`, `Clear.kt` and `Bloom.kt` (TH-11), `Colours.kt` (TH-14, Plain in the wallpaper's colours, passed in as `phoneColours()`), `Schematic.kt` (TH-15), `Slate.kt` (TH-16) and `Signal.kt` (TH-17). Each builds one `OneTheme`. `themeFor(name, toneLock, now)` in `OneTheme.kt` picks one.
- `OneTheme` gained a `name`, an optional slab palette on the colours (Blocks only), a `face` shape, and `emphasis` (large type, inverted, or accent fill), which decides how the top result in Type stands out.
- Each variant enum has an entry per layout. Ticket has its own resting layout (`Coupon`), favourites (`Stubs`) and hint (`Stubs`). Plain has its own resting layout and favourites (`Avatars`) and shares the plain hint line with Serif. The composables are `ui/rest/RestLayouts.kt`, `ui/rest/GestureHints.kt` and `ui/people/Favourites.kt`. The words of the resting card are worked out once (`CardText` in `RestScreen.kt`) and every layout arranges the same words.
- `Modifier.themedSurface(shape)` in `ui/Controls.kt` is the fill behind every control and container. It adds an outline in the themes whose containers are bordered (Classic, Mono, Ink). In Mono and Ink the surface is the ground, so the outline is the whole container.
- A favourite who is waiting on an answer is marked in the theme's attention style. Faces (Serif, Classic) follow `shape.attention`: a dot or square on the shoulder, a ring, or inverted colours. The list and tile layouts (Mono, Ink, Blocks) also write "Missed call" or "New text". `PeopleViewModel.waiting` supplies who is waiting, from the same `unanswered` flow as the resting card and Waiting.
- `OneColors.figure` is the colour of filled-in numerals, which is the clock. It equals `ink` unless a theme prints its figures in another ink, as Ticket does.
- Ticket reuses the bundled Archivo at three-quarter width through its width axis, and adds Courier Prime Bold for the clock. Plain uses the phone's own sans and bundles nothing.
- `Perforation` and `Stamp` in `ui/Controls.kt` are the two drawn pieces Ticket's variants use. A disabled primary button is faded as well as unfilled, in every theme.
- A theme or tone change cross-fades over 200 ms (`Crossfade` in `LauncherActivity`). The window background is set to the theme's ground as well.
- Eight font files are bundled, all under the SIL Open Font License 1.1, with licence texts in `assets/licenses/`. They take the debug APK to about 30 MB.

Do not use Material theming for colours or type. Material components may be used where convenient, styled entirely from `OneTheme`.

## Screens

| Screen | Notes |
|---|---|
| Rest | Clock, date, at most one item, gesture hint, laid out by the theme's `RestLayout`. Recomposes once a minute, not continuously. |
| Type | Keyboard up on arrival. A single lazy list of results. |
| People | Grid of favourites, then Recents, a dial-pad button and a search field. |
| Person | A merged timeline of SMS and calls for one contact, with a reply field and a Call button. |
| Waiting | Sections: people (missed calls, unread SMS), media, everything else grouped by app. |
| Settings | Reached by typing `settings`, or from the menu a hold on rest opens. It replaces the gesture screens while open, and Back or Home closes it. It reads and writes `SettingsStore` directly, with no view model of its own. |

## Phone and SMS without the default-app roles

The launcher is deliberately not the default phone app or default SMS app. That avoids building an in-call screen and a full messaging stack, and it means the stock apps keep working as a fallback.

- **Calls:** started with the call intent after an explicit tap. The system dialer shows the in-call screen and writes the call log, which the launcher reads.
- **Incoming calls:** handled entirely by the system dialer. They reach the launcher afterwards through the call log and the missed-call notification.
- **Reading SMS:** from the system message provider.
- **Sending SMS:** through the SMS manager. The system records the sent message in the provider.
- **Incoming SMS:** received through the SMS broadcast for live updates. The default messaging app still receives and stores it.
- **Not possible without the role:** deleting messages and marking them read for other apps. Settle can take the SMS role (next section). RCS chats are not possible at all.

As built in M2 (`data/PhoneData.kt`, `domain/People.kt`, `ui/people/`):

- **Calls** go through `TelecomManager.placeCall` in `CallLogRepository`, not an intent, so `SystemApps` stays the only code that starts another app's screen. Android's in-call screen still takes over.
- **Incoming SMS** reach an open thread through a content observer on the message store, not the SMS broadcast. The app therefore has no receive-SMS permission, no manifest receiver and no background work for SMS. The default messaging app stores the message and the observer fires.
- **Send failure** is shown two ways: a line above the reply field when Android reports a failed send to the app, and "Not sent" under the message when the message store marks it failed.
- **Every repository flow** is empty until its permission is held. It re-checks each time the launcher comes to the front (`Front.resumes`), which covers a grant from the dialog and a change made in system settings.
- **Matching numbers:** `People.phoneKey` compares the last ten digits, so "+91 98765 43210" and "098765 43210" are one person. Sender names and short codes are compared whole.
- **Favourites** are starred contacts by name, then the contacts with the most calls and texts in what was read (the last 500 calls and 1,000 texts). Android no longer reports a contact's own "times contacted" count.
- **A person's number:** calls and texts go to the number last used with that person, shown under their name. Choosing between numbers is P-11.
- **Limits read:** 500 calls, 1,000 recent texts for the list, 300 texts per thread.
- **People's own navigation** (list, one person, dial pad) is state in `PeopleViewModel`. Back returns to the list first, then to rest. Leaving People by any route returns it to the list.
- **A person's timeline** carries whose it is (`Timeline`), and the screen shows it only for that person. The view model can still hold the last person's for a moment.
- **Enter in Type** runs the top row only when the rows belong to the line in the field (`TypeList.line`).
- **Drafts** (P-17, `data/Drafts.kt`) are one map shared by People and Waiting, so they last as long as the process and are never in saved state or on disk.
- **Message search** (P-19) is one `LIKE` query on the message store per pause in typing, with `%` and `_` escaped.
- **Chat links** (P-20) are the rows chat apps add to a contact. `People.opensConversation` lets through only types that name a profile, contact, message or chat and never one that names a call, because opening a call row places the call at once.
- **Repositories are created once** in `OneOsApplication` and passed to the view models.

## The SMS role (P-25 to P-31)

Off until the user asks. The four manifest parts that make an app eligible (`TextTo`, `SmsArrived`, `MmsArrived`, `RespondService`) are disabled. `SystemApps.offersSms` enables them just before Android's role dialog, and disables them when the dialog is refused or, at a fresh start, when another app holds the role. Whether Settle holds it is asked of `RoleManager`: `Telephony.Sms.getDefaultSmsPackage` keeps its old answer for a while after the role is given.

- **A process of its own, `:messages`,** holds the receivers, the provider and the service. `OneOsApplication.onCreate` stops at once there, so nothing of the launcher runs in it and a fault in a screen cannot lose a text. Android forgets a text once its receiver returns, so it is saved first (three tries) and announced after. Android answers a refused insert with row 0, which is not a save. One that cannot be saved is announced in full.
- **`MessageStore`** is the only code that writes to the phone's message store, which is the one exception to rule 3.
- **Sending:** Android records a sent text itself unless Settle is the default. Then `AndroidSmsRepository` writes it to the outbox, and `SmsSent` marks it sent or failed when Android reports, which can be after the launcher is gone. One failed part of a long text is a failed text. A report touches only a row on its way out, since the store uses a deleted row's number again, and a text ten minutes in the outbox is failed at the next start.
- **Picture messages:** `Mms` reads the operator's bytes (OMA-MMS-ENC over WSP) and gives null for anything that does not read whole. `MmsArrived` keeps the notice as Android's own code would (`m_type` 130), so another SMS app can still fetch it. `Fetch` asks Android's `MmsService`, through `SmsManager.downloadMultimediaMessage`, which uses the operator's own network: no internet permission. `PduProvider` takes the bytes through a pipe into memory. A fetched message is written to the drafts box, which nothing shows, and one last update makes it an arrived message with its id: what is left when the phone dies in the middle is never taken for the whole. Only then is the notice removed. A message id is kept once. Then the operator is told (`M-NotifyResp.ind`).
- **Reading picture messages** needs only `READ_SMS`, so it works without the role. What a message holds is kept in memory by its id, since it never changes. The store cannot be asked for one person's, so the newest 200 are read.
- **Links** (`smsto:`) and the notifications open `LauncherActivity`, which hands the number and words to People once. They are only ever a draft.

## Hand-offs to system apps

All in `SystemApps`. Before each, check that an app can handle the intent, and fall back to a clear message if none can (C-3).

| Job | Intent | Notes |
|---|---|---|
| Camera | The still-image camera action | Opens the default camera app in photo mode. No camera permission needed. |
| Gallery | A view intent for images | Opens the default gallery. |
| Set timer | The alarm-clock set-timer action with length, a message, and the skip-UI extra | Needs the normal set-alarm permission in the manifest. |
| Set alarm | The alarm-clock set-alarm action with hour, minutes, and the skip-UI extra | Same permission. |
| Show alarms | The alarm-clock show-alarms action | Opens the clock app's list. |
| Next alarm | `AlarmManager`'s next-alarm-clock query | Read-only, feeds the resting card. |

Some clock apps ignore the skip-UI extra and open anyway. That is acceptable (K-5). Test on the target phone and record the behaviour in the M4 checklist.

The launcher cannot read the clock app's running timers. Those show up in Waiting through the clock app's own notification.

As built in M4 (`domain/CommandParser.kt`, `domain/Agenda.kt`, `data/CalendarRepository.kt`, `data/Torch.kt`):

- `CommandParser.parse` returns a `Command` or null. `TypeViewModel` turns a command into result rows (`TypeResult.Run` with an `Action`), placed above people and apps. A row's text says exactly what choosing it does, and nothing runs until it is chosen.
- A command is recognised only when typed in full. The patterns and their limits are listed in `docs/M4-checklist.md`.
- `call <name>` and `text <name>` expand to up to three matching contacts. The screen, which knows the permissions, runs them: a call is placed through `CallLogRepository`, and without the call permission the row opens the person in People.
- Timer, alarm, alarm list, gallery and calendar event go through `SystemApps`, which is now created once in `OneOsApplication`. A missing app gives a one-line message. The manifest declares the set-alarm permission, which Android grants at install.
- `today` lists `Agenda.today` over `CalendarRepository.upcoming` (instances from yesterday to the end of tomorrow, visible calendars only). The calendar permission is asked for from the `today` results, nowhere else. The calendar is read again each time the launcher comes to the front, so the day rolls over.
- The torch is Android's torch switch (`CameraManager.setTorchMode`), which needs no camera permission.
- Meeting links (R-8) are found by `Meetings.link`, which matches the host whole. Only the link is kept of an event's notes.
- The resting card gains two candidates after people: the next timed event starting within two hours, and the next alarm if it rings within twelve hours. `RestViewModel` re-ranks once a minute while rest is on screen, since both come into range with time alone.

## Notifications

A `NotificationListenerService` needs the user to grant notification access in system settings. On recent Android versions a sideloaded app must first be allowed "restricted settings" from its app-info page before that toggle can be enabled. Explain both steps in the onboarding for Waiting.

Sensitive notifications such as one-time codes may be redacted for third-party listeners on Android 15 and later. Show them as the system provides them.

As built in M3 (`service/OneNotificationListener.kt`, `data/NotificationRepository.kt`, `ui/waiting/`):

- The listener keeps the current notifications in a map in memory, updated as each is posted or removed. It does no other work, and the list is turned into rows only while Waiting is on screen.
- Group summaries and Settle's own notifications are left out. A notification is opened by sending its own pending intent, with the opt-in that Android 14 and later need.
- Whether access is held is read from the system's list of enabled listeners each time the launcher comes to the front.
- **People waiting** come from the call log and the message store, not from notifications, so they work without notification access. `People.unanswered` decides who is waiting; `docs/M3-checklist.md` lists the rules. The phone and messaging apps' own notifications about a person already listed are hidden by matching the notification's title or text to that person's name or number.
- **Seen marks** (`data/SeenStore.kt`): a phone number and a time, in the app's private preferences. This uses the platform's SharedPreferences, read off the main thread, not DataStore: it needed no new dependency. Settings (M5) should use the same unless it needs more.
- **The resting card** is picked by `RestCardRanker` from the same list: missed calls, then unread texts, newest first. "Not this" is kept in memory only.
- The one flow of people waiting is built in `OneOsApplication.unanswered` and shared by `RestViewModel` and `WaitingViewModel`.
- **Undo** (W-11, `domain/Undo.kt`): a dismissal is hidden at once and done after six seconds (longer when the phone asks for more time for accessibility), or on leaving Waiting. What is hidden and dismissed is a key *and* its time, so a newer message under the same key is never taken with the old one.
- **Putting off** (W-12) is Android's snooze. When each comes back is kept in memory, so after a restart the time is not shown.
- **Coming back:** `OneNotificationListener.away` holds every key seen held or put off until it is posted, so one that comes back is never held again, also after a restart or when several come back together.
- **Buttons** (W-14) from an app that asks to make calls, run its own calls or use the microphone are offered only when marked harmless or known by title, since titles come in any language. They are found again by title when pressed, and only among those `NoteActions.offered` lets through.
- A running notification with no words, as the API 37 clock app posts for a timer, shows as "In progress".
- Sideways swipe-to-dismiss is `SwipeToDismiss` in `ui/Controls.kt`, with a TalkBack action of the same name.

## Permissions

Requested when first needed (L-6). Verify each against current Android documentation before relying on it.

| Screen | Permissions |
|---|---|
| Type | Package visibility for launcher intents; set-alarm (both manifest only, no prompt) |
| People | Read contacts, read call log, read SMS (each asked from its own line on the People list); call phone (asked on the first tap of a Call button); send SMS (asked on the first tap of Send). No receive-SMS permission. |
| Waiting | Notification access (special access, granted in settings) |
| Calendar | Read calendar (asked from the `today` results in Type) |
| Brightness (P2) | Modify system settings (special access) |
| Type, speaking | Record audio (asked on the first tap of the microphone) |
| Rest, double tap | An accessibility service that receives nothing (special access, off by default) |

The manifest must not declare the internet permission (safety rule 1). It also declares no camera, storage or exact-alarm permission. The microphone is declared for T-48 and asked for on its first tap.

SMS and call-log permissions are restricted on the Play Store. That does not matter for a sideloaded build.

How a permission is asked (`ui/Permission.kt`): the screen shows one line saying why, with an "Allow ..." button. Nothing is requested until that button is tapped. After a grant made from a Call or Send tap, the call or text does not go by itself; the user taps Call or Send again (safety rule 2). If Android no longer shows its dialog, the button opens Settle's page in system settings.

Since Android 15, an app installed from a downloaded APK file cannot be given the SMS permission until the user chooses "Allow restricted settings" on the app's page in system settings. A build installed over adb is exempt (seen on the API 37 emulator: the SMS permissions carry the installer-exempt flag). Before handing anyone an APK file, add that step to the People screen's explanation.

## Project layout

```
OneOS/
  REQUIREMENTS.md
  CLAUDE.md
  README.md
  docs/                 architecture, design, per-milestone test checklists
  design/reference/     source markup of the UI mockups
  android/              Gradle project
    app/src/main/java/dev/oneos/launcher/
      ui/               GestureHost, the minute clock, glyphs, and one package per screen
      ui/theme/         OneTheme, one file per theme, themed text
      data/             repositories and SystemApps
      domain/           Search, People, CommandParser, RestCardRanker
      service/          notification listener
```

## Added on the night of 2026-11-11

Built unattended at the owner's request, on an emulator only. Requirement IDs are in `REQUIREMENTS.md` v0.6.

- **Type learns (T-9).** `UsageStore` keeps a count per app key in SharedPreferences. `Usage.afterOpening` halves every count once one passes 100, so old habits fade. `Search.rank` takes an optional weight that breaks ties between equally good matches; an empty query stays alphabetical. `Usage.often` picks up to four apps for the "Often opened" rows.
- **More commands (T-11 to T-14).** `CommandParser` gained sums (`Calculator`, a small recursive-descent parser over `BigDecimal`), settings words (`SettingsPage`), `search`, `map`, and `<app> <minutes>` sessions. Web search and maps are intents through `SystemApps`; the launcher still declares no internet permission. A session row is offered only when the whole line matches no app.
- **App actions (T-10).** A hold on an app row shows "App info" (`LauncherApps.startAppDetailsActivity`, which works for work-profile apps) and "Uninstall" (`ACTION_DELETE`, which needs the install-time permission `REQUEST_DELETE_PACKAGES`).
- **Keyboard from rest (T-15).** `GestureHost` previews key events on rest and sends a typed letter or digit to Type. Without this, the first key press went to whichever button held focus.
- **Codes (W-8).** `Codes.find` looks for four to eight digits in a text that also uses a word such as "code" or "OTP", skipping amounts of money. `NotificationRepository` attaches the result to each `Note`. The copy is marked sensitive for the clipboard.
- **Replies (W-9).** `NotificationRepository.reply` fills the notification's own `RemoteInput` action and sends its pending intent. `Note.canReply` says whether one exists. The screen sends only from the tap on "Send to ...".
- **Held notifications (W-10).** `Holding.shouldHold` is the rule and `Holding.nextDelivery` the schedule, both pure. `OneNotificationListener` snoozes a held notification until the next delivery time; Android itself re-posts it. Nothing is held in the first two minutes after a delivery time, which is how re-posted notifications get through without any stored list. The hold mode reaches the listener through a static set from `OneOsApplication`, because Android can start the listener with no screen open.
- **`ReplyBox`** in `ui/Controls.kt` is a reply field with its Send button that scrolls itself above the keyboard. Waiting uses it for people and for notifications.
- **People (P-13, P-14).** `People.withNumberContaining` feeds the dial pad's suggestions. The person screen keeps a picked number in saved UI state.
- **Rest (R-6).** `SystemApps.lowBattery` reads Android's standing battery report. `RestCardRanker` places a low battery after people and before the next event.
- **Clock.** `currentMinute` also listens for the time, date and zone change broadcasts.
- **Haptics (G-7).** A tick through Compose's haptic feedback when the destination changes away from rest.

## SIM details (P-15)

`AndroidSimRepository` reads the SIMs in use (`SubscriptionManager.getActiveSubscriptionInfoList`, which needs `READ_PHONE_STATE`) and Android's default SIM for calls and for texts, each time the launcher comes to the front. `Sims` in `domain/` is the pure part: it answers "which SIM" only when two or more are in use. The activity collects it and provides it as `LocalSims`; `callLabel()` in `ui/Sims.kt` is the one place a call control's text is built. A past call's SIM comes from `CallLog.Calls.PHONE_ACCOUNT_ID`, which recent Android writes as the subscription id; where a phone writes something else there, the SIM is simply not shown. A past text's SIM comes from `Telephony.Sms.SUBSCRIPTION_ID`. Settle never passes a SIM to Android when calling or texting: Android uses its default, or asks.

## Crash recovery

How N-6 and safety rule 5 are met:

1. A crash kills the process. Android starts the home app again, and Settle always starts on rest.
2. Android has its own protection for a home app that keeps crashing. Seen on the API 37 emulator: after the second crash it shows "Settle keeps stopping", takes the home role away, and asks "Select a Home app" at the next Home press.
3. `CrashGuard` is Settle's own layer. It records a time and a count when the process crashes. If there were two crashes within a minute, the next start shows a plain screen built from Android's own views, with none of Settle's screens, themes or data, offering "Try Settle again", "Home app settings" and "System settings".

## Settings file (N-8)

`SettingsFile` writes and reads Java properties, so any key or text survives, and needs no Android. The file chooser is launched from the activity: opening it stops Settle, which closes the settings screen. Reading joins maps and sets and replaces single choices. Widgets are left out because their ids mean nothing on another phone.

## Rest and the keyboard

`RestFrame` pads for the system bars and the cutout, not the keyboard. It once used all of Android's safe insets, so Type's keyboard squeezed the resting screen underneath, and a clock that shrank to fit stayed small until the minute changed.

## Width and rotation (N-11)

The manifest keeps the activity upright, and `LauncherActivity` asks for the user's rotation only while the setting is on. Rotation is handled without making the activity again, so nothing half-done is lost. `GestureHost` may be up to 1,200 dp wide; `Readable` keeps its lists to 600.

## Plain words and speech (T-47, T-48)

`PlainWords.command` turns a sentence into the typed command that means the same, and `CommandParser.parse` then reads that. So a sentence can do nothing a command cannot, and its row says the same. A sentence whose command means nothing is an ordinary search. One that only `PlainWords` knows is a guess: `typeResults` puts it under any app whose name was typed, and a guessed call offers only people whose name was. A form that carries the user's own words (`asTyped`) sees the line exactly as typed. `Speech` puts words in the field and nothing else. `AndroidSpeech` uses only `createOnDeviceSpeechRecognizer`; a phone without it hands over to its own speech screen.

## Turning the screen off (R-10)

`LockService` is an accessibility service whose configuration names no events and no window content (`dumpsys accessibility` shows no event types and no capabilities), so Android tells it nothing. It only calls `GLOBAL_ACTION_LOCK_SCREEN`.

## Which SIM (P-24)

`Sims.forCallsTo(person)` is what a button names and `Sims.chosenFor(person)` is what is passed to `placeCall` and `send`, so the two cannot part. A chosen SIM Android has no account for means the call is not placed, never that it goes out on another.

## Shared text (P-22)

`LauncherActivity` takes a `SEND` intent of plain text, at most 2,000 characters, and `GestureHost` hands it to People once. Any app can send one, so it can only ever become a draft, and `sharedText` reads it without trusting it. Only the activity in front takes it, since Home can leave a second one behind.

## By the hour (W-16, N-9)

`Hours` is a stretch of the day that may pass midnight. `Settings.at(now)` lays the profile of the hour over what is stored. Only what shows or holds uses it: the theme in `LauncherActivity`, `OneNotificationListener.rule`, and the hidden apps in Type, worked out each time Type is arrived at. Every change is made to what is stored, so leaving a profile's hours brings it back. Nothing is scheduled: each is worked out when it is looked at, and held notifications come back by Android's own snooze.

## Pausing (T-45)

`TypeViewModel.opening` is the one way an app is opened from Settle: rows, shortcuts, searches inside an app, sessions and swipes. An app in `Settings.paused` becomes a `Pausing` there instead, which `GestureHost` shows in place of the screens. The count for today is in its own preferences file, forgotten with the day.

## Release builds

A release is shrunk by R8 (`isMinifyEnabled`, `isShrinkResources`), with no keep rules of its own. That needs the larger heap in `gradle.properties`: with Gradle's default the build runs out of memory. A debug build is not shrunk, so a release must be looked at once by itself before it goes on a phone.

## Fonts

The eleven fonts are trimmed by `android/trim-fonts.py` to Latin and its signs, with every axis no theme sets fixed where it stood: 3.3 MB became 1.8 MB with no visible change. A font that is added or updated goes through it. Cyrillic, Greek and other scripts are drawn in the phone's own font.

## Device tests (N-12)

`android/device-tests.sh emulator-5554` installs the debug build and runs `androidTest` there. It refuses anything that is not an emulator. Gradle's `connectedAndroidTest` must not be used: it runs on every device attached, and a phone with the release would lose it. `Phone` in `Fakes.kt` is a made-up phone behind the repository interfaces that records anything that would have left it. `SafetyTest` is rule 2. `ScreensTest` compares nine screens in ten themes at two text sizes with 180 stored pictures; a meant change is stored with `record`, and looked at first. A screen that can call or send gets a test there.

A quick injected swipe (`adb shell input swipe ... 200`) is a poor test of the gestures: the emulator's slow frames drop the end of it and it always reports no speed, so it can stop short of where it was sent.

`TextsTest` takes the SMS role for the length of each test and gives it back. It checks `MessageStore` against the emulator's real store. Two things it cannot do: Android lets nobody else announce an arriving message, so arrival is tried with `adb emu sms send`; and the emulator's SIM does not allow MMS, so fetching was tried once by hand with the `enabledMMS` override and a server on the Mac reached over `adb reverse` (an app may not reach 10.0.2.2 from Android 17 on).

## Testing

- Unit tests for `CommandParser`, `RestCardRanker`, `Search`, and SMS thread merging.
- A test that computes contrast for `ink` and `muted` on `ground` and `surface`, and `onAccent` on `accent`, for every theme and tone (TH-5).
- Screenshot tests of Rest and People in each theme, once the themes exist.
- Repositories and `SystemApps` sit behind interfaces so screens can be tested with fakes.
- A manual checklist per milestone, run on a real phone and kept in `docs/`. Calls, SMS and the system-app hand-offs cannot be trusted from an emulator alone.

## Search like a command bar (T-17 to T-35)

Recent searches (T-35) live in `TypeViewModel` as a flow in memory, never in `SettingsStore`.

`domain/Answers.kt` (units through `Units.kt`, dates through `Dates`, time zones through `Zones`, percentages, number forms) and `domain/Emoji.kt` are pure and tested in `AnswersTest`. `CommandParser.parse(text, now)` tries them after its other commands and turns an answer into `Command.Calculate`, so every answer is a row that copies. `typeResults` in `ui/type/TypeViewModel.kt` adds the rows that need the user's own data, passed in `TypeExtras`: short words (aliases), quick links, snippets, the apps with a search screen, and a count of recent calls and texts per number for ranking people. The view model puts the best-matching app's shortcuts under it (`LauncherApps.getShortcuts`, which only the home app may call). The manifest asks package visibility for `android.intent.action.SEARCH`, so `AppsRepository.searchable()` can tell which apps take an in-app search, and declares `WRITE_SETTINGS`, which the user grants on Android's own page the first time `rotate` or `brightness` is used. Media keys go through `AudioManager.dispatchMediaKeyEvent`, which needs no permission; Do not disturb goes through the notification listener.

## Typed text (T-15)

A field whose text a view model also holds is drawn with `rememberTyped` (`ui/Controls.kt`), never from the collected flow: that runs a frame late, and letters typed quickly were lost or changed places. Rest holds focus itself (`restFocus` in `GestureHost`), because keys from a hardware keyboard arrive only while something has focus, and Type clears it on leaving. Keys that come between the first one and Type's field taking focus are added to the line.

## Widgets (WG-1 to WG-6)

- `WidgetsRepository` (`data/WidgetsRepository.kt`) is the only code that touches `AppWidgetManager` and `AppWidgetHost`. One `AndroidWidgetsRepository` is created in `OneOsApplication`, with one host (id 1). `LauncherActivity` starts the host listening in `onStart` and stops it in `onStop`.
- The column is `Settings.widgets`, a list of `PlacedWidget(id, heightDp)`, stored as `"id:height,id:height"` under the preference `widgets` (`domain/Widgets.kt`, `WidgetColumn`). A malformed entry is dropped when read. The provider is never stored; it is read back with `getAppWidgetInfo(id)`, which is null once the app is gone.
- A swipe opens the screen when `swipeApps` holds the reserved value `@widgets` (`WidgetColumn.SWIPE_VALUE`) for it. `widgetSwipes()` in `GestureHost.kt` picks those out; that layer then draws `WidgetsScreen` instead of the swipe's screen or hand-off, and opens nothing.
- **Adding** (`LauncherActivity.addWidget`): allocate an id, `bindAppWidgetIdIfAllowed`, else Android's `ACTION_APPWIDGET_BIND` dialog; then, if the widget has a setup screen that is not optional, `AppWidgetHost.startAppWidgetConfigureActivityForResult`, whose result arrives only in `onActivityResult` (the one use of that deprecated method). On any result other than OK the id is deleted. The id being added is kept in the saved instance state.
- **Starting height:** the larger of the widget's minimum height and its target cell height × 100 dp (Android 12 on). Taller and Shorter step 40 dp between `minResizeHeight` and `maxResizeHeight` (or three times the minimum). The width and height are passed to the widget with `updateAppWidgetOptions`.
- **Package visibility:** with the existing `<queries>` for launcher activities, the picker showed widgets from apps across the alphabet, System UI included, on the API 37 emulator on 2026-11-15. It was not compared entry by entry with `dumpsys appwidget`. If an app's widgets are missing on a phone, add a `<queries>` entry for `android.appwidget.action.APPWIDGET_UPDATE`; never `QUERY_ALL_PACKAGES`.
- **Holding a widget** (`holdFirst` in `WidgetsScreen.kt`) watches the touch in the initial pass, before the widget's own view. A tap or a move past the touch slop is left alone; a finger still for the long-press time opens the menu, and the rest of that touch is consumed, which sends the widget a cancel.
- Leaving Settle for a setup screen resets the gesture host to rest (L-3), so after setup the user lands on rest, not on Widgets.

## Startup profile (N-1)

`android/app/src/main/baseline-prof.txt` lists the Settle methods that the emulator used while opening the resting screen, Type, People, a person and Waiting with a debug build (`pm dump-profiles --dump-classes-and-methods`, lines under `dev/oneos/launcher/` only). The release build carries it, mapped through R8, so Android compiles that code ahead of the first use after an update. On the emulator the fastest cold starts went from about 1.6 s to about 1.2 s; the spread there is wide, and it has not been measured on a phone. Record it again when screens change a lot. Methods that no longer exist are ignored.

## Sending a picture (P-43)

People saves the chosen picture, made small enough for the operator, into the phone's store as a message on its way out, then asks `SendPicture` in the `:messages` process to send it. That process reads the message back from the store, writes the bytes Android needs (`Mms.sendRequest`) and hands them over through `PduProvider` in memory. Android's report moves it to sent or failed. Nothing but the store holds the picture (rule 3).
