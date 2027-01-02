# Settle

**A calm, offline-first, open-source Android launcher.**  
No app grid. No notification badges. No unread counts. Zero internet permission.

[![Release](https://img.shields.io/github/v/release/varunlakshmaiah/settle?label=release)](https://github.com/varunlakshmaiah/settle/releases/latest)
[![License](https://img.shields.io/badge/license-Apache--2.0-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-9%2B%20(API%2028--37)-green.svg)](android/app/build.gradle.kts)
[![Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-purple.svg)](android/app/build.gradle.kts)
[![Zero Internet](https://img.shields.io/badge/INTERNET%20permission-none-brightgreen.svg)](PRIVACY.md)

Settle replaces the busy Android home screen with a clock, the date, and **at most one card** showing what matters right now. Everything a phone does sits within one or two steps through four fixed swipes.

> **[Download the latest signed APK (v0.15.0)](https://github.com/varunlakshmaiah/settle/releases/latest)**
>
> For automatic update checks, add `https://github.com/varunlakshmaiah/settle` to [Obtainium](https://github.com/ImranR98/Obtainium) (see [Getting updates automatically](docs/USER-GUIDE.md#getting-updates-automatically)). Settle itself stays offline.

---

## Core Screens

<table>
  <tr>
    <td align="center"><b>Rest</b><br/>Clock + one relevant card</td>
    <td align="center"><b>Type</b> (Swipe Up)<br/>Search & offline commands</td>
    <td align="center"><b>People</b> (Swipe Right)<br/>Favourites, calls & SMS</td>
    <td align="center"><b>Person</b><br/>Unified call + text timeline</td>
    <td align="center"><b>Waiting</b> (Swipe Down)<br/>People-first notifications</td>
  </tr>
  <tr>
    <td><img src="android/app/src/androidTest/assets/screens/Serif-rest.png" width="165" alt="Settle Rest Screen"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Serif-type.png" width="165" alt="Settle Type Screen"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Serif-people.png" width="165" alt="Settle People Screen"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Serif-person.png" width="165" alt="Settle Person Timeline"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Serif-waiting.png" width="165" alt="Settle Waiting Screen"/></td>
  </tr>
</table>

---

## Four Swipes, Zero Clutter

| Swipe | Opens | Purpose |
|---|---|---|
| **Up** | **Type** | Search apps, contacts, and shortcuts; run offline commands, math, unit conversions, and timers |
| **Right** | **People** | Favourites, recents, T9 dial pad, and per-person call + SMS timelines |
| **Down** | **Waiting** | People-first missed calls and unread texts with inline reply, grouped notifications, media, torch, and volume |
| **Left** | **Camera** | Hands off directly to your phone's own camera app |

Any of the four swipes can also be reassigned to open a chosen app or Settle's **Widgets** page.

---

## Features

### Resting Screen
- **One Relevant Card:** Surfaces the single highest-priority item—a missed call, unread text, "Reply later" message, reminder (`remind me to call mum at 6`), upcoming calendar event (with one-tap **Join meeting** or **Map**), alarm within 12 hours, contact birthday, or low battery (≤ 15%). Always includes an explicit **Not this** dismiss.
- **Quick Hand-Offs & Lock:** Tap the clock for alarms, tap the date for today's events, or double-tap to lock the screen.
- **Optional Wallpaper & Veil:** Keep a clean solid ground or show your phone's wallpaper behind a theme-matched veil.

### Type — Search & Offline Command Bar
- **Instant App & Contact Search:** Typo-tolerant matching, initials (`gm` → Google Maps), learned **Often opened** ranking, custom short-word aliases, app hiding, and a **Pause before opening** mindful delay.
- **App Shortcuts & Search Inside Apps:** Surfaces pinned/dynamic app shortcuts and lets you search directly inside apps (`yt cats`).
- **Offline Commands & Utilities (No Network Required):**
  - **Clock & Calendar:** `timer 10`, `timer 1h30`, `alarm 6:30 weekdays gym`, `stopwatch`, `today`, `tomorrow`, `agenda`, `event lunch fri 1pm`.
  - **Math & Conversions:** Arithmetic & percentages (`240*15%`), 14 unit categories (length, weight, volume, speed, area, data, time, temperature, pressure, energy, power, angle, frequency, fuel), base conversions (hex, binary, octal, Roman numerals).
  - **Dates & Time Zones:** `days until 25 dec`, `today + 90 days`, `week 46`, `age 12 mar 1990`, `time in tokyo`, `9pm london in delhi`.
  - **Tools & Text:** `coin`, `dice`, `pick`, `password`, `note`, `:fire` emoji copy, saved text snippets, custom `{query}` quick links, system settings shortcuts (`wifi`, `dnd`, `rotate`, `brightness 30`), media keys (`play`, `next`), and on-device speech input.

### People — Calls, Contacts & SMS
- **Unified Timeline:** Calls and texts for each person live together in one chronological thread.
- **T9 Dial Pad & Dual-SIM Clarity:** Editable dial pad with contact suggestions and explicit SIM labels on every call/send button.
- **Explicit Actions Only:** A call is placed or an SMS sent only from a tap on a control that names the action and the person.
- **Optional Default SMS App:** Opt-in support for full SMS/MMS handling, picture messages, read state, blocking, and deleting—kept off until you explicitly choose it.
- **Swipe & Hold Menus:** Swipe rows for quick actions or hold for full options, contact details (email, address, birthday), and "Open in" chat-app links.

### Waiting — Calm Notifications & Quick Controls
- **People First:** Missed calls (with **Call back**) and unread texts (with **inline reply**) appear above app notifications.
- **Notification Holding & Profiles:** Hold notifications hourly or 3-hourly, let chosen apps or chosen people break through, snooze individual notifications, or review recently dismissed items with **Undo**.
- **Built-In Controls:** Media playback controls (Previous, Play/Pause, Next), Torch toggle, and Volume/Brightness adjustments right in Waiting.

### Widgets & Profiles
- **Dedicated Widgets Page:** Host Android app widgets on their own clean page (reachable via any swipe you assign) without cluttering the resting clock.
- **Time-of-Day Profiles:** Automatically switch themes, notification hold rules, and quiet hours across the day.

---

## 14 Built-In Themes

Every theme defines its own colours, typography, shapes, icon stroke, resting layout, favourites layout, and gesture hint—while enforcing **≥ 4.5:1 text contrast** and **≥ 48 dp touch targets** via unit and device tests.

<table>
  <tr>
    <td align="center"><b>Serif</b> (Default)</td>
    <td align="center"><b>Classic</b></td>
    <td align="center"><b>Mono</b></td>
    <td align="center"><b>Ink</b></td>
    <td align="center"><b>Blocks</b></td>
  </tr>
  <tr>
    <td><img src="android/app/src/androidTest/assets/screens/Serif-rest.png" width="155" alt="Serif"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Classic-rest.png" width="155" alt="Classic"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Mono-rest.png" width="155" alt="Mono"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Ink-rest.png" width="155" alt="Ink"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Blocks-rest.png" width="155" alt="Blocks"/></td>
  </tr>
  <tr>
    <td align="center"><b>Ticket</b> (Daylight)</td>
    <td align="center"><b>Plain</b> (Daylight)</td>
    <td align="center"><b>Garden</b></td>
    <td align="center"><b>Clear</b> (Large Text)</td>
    <td align="center"><b>Bloom</b></td>
  </tr>
  <tr>
    <td><img src="android/app/src/androidTest/assets/screens/Ticket-rest.png" width="155" alt="Ticket"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Plain-rest.png" width="155" alt="Plain"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Garden-rest.png" width="155" alt="Garden"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Clear-rest.png" width="155" alt="Clear"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Bloom-rest.png" width="155" alt="Bloom"/></td>
  </tr>
  <tr>
    <td align="center"><b>Schematic</b></td>
    <td align="center"><b>Slate</b></td>
    <td align="center"><b>Signal</b> (OLED)</td>
    <td align="center" colspan="2"><b>Wallpaper Colours</b></td>
  </tr>
  <tr>
    <td><img src="android/app/src/androidTest/assets/screens/Schematic-rest.png" width="155" alt="Schematic"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Slate-rest.png" width="155" alt="Slate"/></td>
    <td><img src="android/app/src/androidTest/assets/screens/Signal-rest.png" width="155" alt="Signal"/></td>
    <td colspan="2" align="center">Adapts dynamically to your phone's Material You wallpaper palette in light or dark mode (<code>TH-14</code>).</td>
  </tr>
</table>

---

## Privacy, Security & Accessibility

- **No Internet Permission:** Settle does not declare `android.permission.INTERNET`. There are no accounts, analytics, telemetry, or app-operated servers.
- **Local-Only Data:** Contacts, call history, SMS, and notification contents are read in memory only and never logged or written to Settle's own files (when Settle is the default SMS app, messages are written only to Android's own message store).
- **Explicit Permissions:** Each permission is requested only when its screen is first used, and every screen renders gracefully if refused.
- **Accessible by Design:** Verified ≥ 4.5:1 contrast, ≥ 48 dp touch targets, TalkBack headings and custom actions, elevated font-scale support, and non-gesture navigation equivalents for every swipe.
- **Always Escapable:** A long-press on Rest, Settings, or the crash recovery screen always links directly to Android's default home-app settings.

See [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md) for full details.

---

## Status

Prototype 1 is complete in source and verified via unit tests, Android lint, and 86 automated device/accessibility/screenshot tests on an emulator with made-up data. Milestones M2 to M5 have not yet passed all real-phone hand checks. The optional default-SMS role is off by default and not recommended for daily use until the spare-phone checks in [docs/sms-checklist.md](docs/sms-checklist.md) pass.

Current release: **[v0.15.0](https://github.com/varunlakshmaiah/settle/releases/tag/v0.15.0)** (`versionCode` 22), published as a signed APK on GitHub Releases.

---

## Documents

| File | What it covers |
|---|---|
| [docs/USER-GUIDE.md](docs/USER-GUIDE.md) | Every feature and how to use it |
| [docs/HAND-CHECKS.md](docs/HAND-CHECKS.md) | Every open check on a real phone, in the order to do them |
| [REQUIREMENTS.md](REQUIREMENTS.md) | Requirements, priorities, safety rules, milestones, open decisions |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, navigation, phone/SMS architecture, permissions |
| [PRODUCT.md](PRODUCT.md) | Product truth and constraints |
| [docs/DESIGN.md](docs/DESIGN.md) | Theme specifications: colours, type, shape, layouts |
| [design/reference/](design/reference/) | Source markup for UI mockups |
| [docs/BUILD.md](docs/BUILD.md) | Portable contributor build instructions |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to contribute |
| [SECURITY.md](SECURITY.md) | Supported versions and private vulnerability reporting |
| [PRIVACY.md](PRIVACY.md) | Privacy policy and local data handling |
| [CHANGELOG.md](CHANGELOG.md) | Release history |
| [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) | Third-party licenses and notices |

---

## Building & Contributing

See [docs/BUILD.md](docs/BUILD.md) for build instructions (a physical phone is not required for unit tests or lint).  
Contributions are welcome—please read [CONTRIBUTING.md](CONTRIBUTING.md) first and never include real contacts, messages, call logs, or screenshots in issues or pull requests.

## License

Settle's own code, documentation, designs, and original artwork are licensed under the **Apache License, Version 2.0**. See [LICENSE](LICENSE) and [NOTICE](NOTICE).  
Fonts, icons, and libraries retain their own licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
