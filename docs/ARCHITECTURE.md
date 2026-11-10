# OneOS: Architecture (prototype 1, Android core)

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
| `SmsRepository` | Reads threads, sends messages, listens for incoming ones. Tracks "seen" locally. |
| `NotificationRepository` | Backed by a `NotificationListenerService`. Exposes current notifications as a flow, plus dismiss and media controls. |
| `CalendarRepository` | Upcoming events. |
| `SystemApps` | The only place that launches other apps for a job: camera, gallery, set alarm, set timer, show alarms. Reports whether a handler exists. Also reads the next alarm time from Android. |
| `Search` | Fuzzy matching over apps and contacts. |
| `CommandParser` | Turns typed text into a command (`timer 10`, `call priya`) or nothing. Pure function, no side effects. |
| `RestCardRanker` | Picks the one item for the resting card from the candidates in R-2. Pure function. |
| `Settings` | Preferences in DataStore, including the chosen theme. |
| `OneTheme` | The active theme: colours, type, shape and the three component variants. Provided to the whole Compose tree. |

Rules:

- Repositories expose Kotlin flows. Screens observe them and never query Android directly.
- All data access is off the main thread.
- Nothing read from the system is written to disk by the app, except the "seen" markers and favourites.
- The app runs no background work of its own beyond the notification listener and the SMS receiver.

## Navigation and gestures

- The resting screen is the centre. Type, People and Waiting are each one drag away: up, right, down.
- Use one draggable container with a two-axis offset, so the destination follows the finger and settles on release. Lock to one axis once the drag passes the touch slop.
- The left swipe has no screen of its own. Show a brief camera affordance following the finger, and launch the camera app when the drag commits. If the user returns with Back or Home, they land on rest.
- Start gestures inside the content area. Android reserves the left and right edges for Back and the bottom edge for Home when gesture navigation is on. Test with both gesture and three-button navigation.
- Back and Home always return to rest. The activity is single-instance for its task so Home lands on the same screen.
- Provide accessibility actions on the resting screen for each destination, so TalkBack users can reach them without swiping (N-5).

## Theming

Five themes are specified in [DESIGN.md](DESIGN.md). Build the theme system in M1 with Serif only; add the others in M5. Getting the structure right in M1 is what makes M5 cheap.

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
- Fonts are bundled as resources. Seven families across the five themes; confirm each licence permits bundling.

Do not use Material theming for colours or type. Material components may be used where convenient, styled entirely from `OneTheme`.

## Screens

| Screen | Notes |
|---|---|
| Rest | Clock, date, at most one item, gesture hint, laid out by the theme's `RestLayout`. Recomposes once a minute, not continuously. |
| Type | Keyboard up on arrival. A single lazy list of results. |
| People | Grid of favourites, then Recents, a dial-pad button and a search field. |
| Person | A merged timeline of SMS and calls for one contact, with a reply field and a Call button. |
| Waiting | Sections: people (missed calls, unread SMS), media, everything else grouped by app. |
| Settings | Reached by typing `settings`, or from the escape route. |

## Phone and SMS without the default-app roles

The launcher is deliberately not the default phone app or default SMS app. That avoids building an in-call screen and a full messaging stack, and it means the stock apps keep working as a fallback.

- **Calls:** started with the call intent after an explicit tap. The system dialer shows the in-call screen and writes the call log, which the launcher reads.
- **Incoming calls:** handled entirely by the system dialer. They reach the launcher afterwards through the call log and the missed-call notification.
- **Reading SMS:** from the system message provider.
- **Sending SMS:** through the SMS manager. The system records the sent message in the provider.
- **Incoming SMS:** received through the SMS broadcast for live updates. The default messaging app still receives and stores it.
- **Not possible without the role:** deleting messages, marking them read for other apps, multimedia messages, and RCS chats. See open decision 3.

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

## Notifications

A `NotificationListenerService` needs the user to grant notification access in system settings. On recent Android versions a sideloaded app must first be allowed "restricted settings" from its app-info page before that toggle can be enabled. Explain both steps in the onboarding for Waiting.

Sensitive notifications such as one-time codes may be redacted for third-party listeners on Android 15 and later. Show them as the system provides them.

## Permissions

Requested when first needed (L-6). Verify each against current Android documentation before relying on it.

| Screen | Permissions |
|---|---|
| Type | Package visibility for launcher intents; set-alarm (both manifest only, no prompt) |
| People | Read contacts, read call log, call phone, read SMS, send SMS, receive SMS |
| Waiting | Notification access (special access, granted in settings) |
| Calendar | Read calendar |
| Brightness (P2) | Modify system settings (special access) |

The manifest must not declare the internet permission (safety rule 1). It also declares no camera, microphone, storage or exact-alarm permission in this prototype.

SMS and call-log permissions are restricted on the Play Store. That does not matter for a sideloaded build.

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
      ui/               one package per screen
      ui/theme/         OneTheme, one file per theme, the three variant components
      data/             repositories and SystemApps
      domain/           Search, CommandParser, RestCardRanker
      service/          notification listener, SMS receiver
```

## Testing

- Unit tests for `CommandParser`, `RestCardRanker`, `Search`, and SMS thread merging.
- A test that computes contrast for `ink` and `muted` on `ground` and `surface`, and `onAccent` on `accent`, for every theme and tone (TH-5).
- Screenshot tests of Rest and People in each theme, once the themes exist.
- Repositories and `SystemApps` sit behind interfaces so screens can be tested with fakes.
- A manual checklist per milestone, run on a real phone and kept in `docs/`. Calls, SMS and the system-app hand-offs cannot be trusted from an emulator alone.
