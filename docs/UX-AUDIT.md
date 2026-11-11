# UX audit, 2026-11-11

An audit of prototype 1 at commit `ae76e66`. It reports and scores. It fixes nothing.

## Status

Fixed on 2026-11-11 after this audit: findings 1 to 12 and 14. Left as it is: 13. Drawing nothing until the settings are read is deliberate, so the wrong theme never flashes, and the wait has not been measured as a problem. The "Held until" time moving on (11) was not seen on the emulator.

Seen working on the emulator: `help`, wrapping buttons at the largest font (Ticket and Ink), the "Clear all" confirmation, the press fade. Not seen: "Send again" (the emulator would not fail a text), the focus outline, the 600 dp cap on a wide screen. The scores below are from before the fixes.

## How it was done

- Every screen file under `ui/` was read, with the manifest, the view models and the contrast test.
- Six screens were captured on the emulator (411 dp wide, Ticket theme, made-up data) at the largest system font size.
- Not done: listening with TalkBack, the other six themes at large font, any timing on a real phone, any tablet or foldable.

The project's deliberate choices are not counted as defects: no Material components, no internet, hand-offs for camera and alarms, and calls and texts only from a labelled tap.

## Scores

### Technical quality: 15 out of 20 (good)

| Dimension | Score | Main finding |
|---|---|---|
| Accessibility | 3 / 4 | Button labels cut short at large font; one unnamed button |
| Performance | 3 / 4 | Sound by reading; never measured on a phone |
| Appearance and theming | 4 / 4 | All appearance comes from `OneTheme`, enforced by a test |
| Platform conformance | 3 / 4 | Press and focus feedback is the library's fallback, not the theme's |
| Adaptivity | 2 / 4 | Never laid out for a wide screen, and the portrait lock does not hold there |

### Usability heuristics (Nielsen): 30 out of 40

| Heuristic | Score | Why |
|---|---|---|
| Visibility of system status | 3 | Sending, missed and held states are shown; press feedback is weak |
| Match with the real world | 4 | Plain words that name the real thing |
| User control and freedom | 2 | "Clear all" and swipe-away cannot be undone; held notifications cannot be released |
| Consistency and standards | 3 | One set of controls throughout; no platform ripple |
| Error prevention | 3 | The labelled-tap rule is strong; "Clear all" is one tap |
| Recognition rather than recall | 2 | The typed commands are listed nowhere in the app |
| Flexibility and efficiency | 4 | Enter runs the top result, ranking learns, commands, keyboard |
| Aesthetic and minimalist design | 4 | One card, one primary action per screen |
| Recovering from errors | 3 | Messages say what to do next; a failed text has no "send again" |
| Help and documentation | 2 | The guide exists only in the repository |

## Findings

No finding blocks a task (P0).

### P1: fix before relying on it

**1. The typed commands cannot be discovered.**
`ui/type/TypeScreen.kt:213`. The only clue is the placeholder "Type an app, a name or a sum". `timer`, `alarm`, `torch`, `today`, `search`, `map`, the settings words and timed sessions must be remembered from `docs/USER-GUIDE.md`.
Fix: a `help` (and `?`) command whose rows are the commands, each runnable or filling the field. Mention it in the placeholder.

**2. Button labels are cut short, including the ones that name a person.**
`ui/Controls.kt:117, 218, 235` set one line; the button rows at `ui/waiting/WaitingScreen.kt:269` and `ui/type/TypeScreen.kt:317` do not wrap. Seen at the largest font: "Reply to 5…". A long contact or app name does the same at normal size ("Send to …", "Uninstall …"). This weakens rule 2, which depends on the label naming who.
Fix: let button rows wrap (`FlowRow`) and let a label take two lines.

### P2: fix in the next pass

**3. "Clear all" acts on one tap and cannot be undone.**
`ui/waiting/WaitingScreen.kt:91`, `ui/waiting/WaitingViewModel.kt:71`. It sits beside the title. Notifications cannot be restored once dismissed.
Fix: the first tap changes the button to "Clear 7 notifications"; the second tap clears.

**4. The clear button in Type has no name for a screen reader.**
`ui/type/TypeScreen.kt:224`. It has a click label but no description, so TalkBack reads "button".
Fix: `contentDescription`, as the back arrow now has.

**5. Press and focus feedback is not designed.**
No file sets an indication. Compose's fallback darkens the pressed control by 30 per cent black and a focused one by 10 per cent. On the dark grounds (Serif at night, Ink's inverted rows) that is close to invisible, and focus is hard to see with a keyboard or switch access in every theme. Found by reading; not seen on screen.
Fix: one indication provided at the root, drawn from `OneTheme` (ink at low alpha, and a visible focus outline).

**6. A text that failed has no "send again".**
`ui/people/PersonScreen.kt:133, 211`. The message stays visible as "Not sent", but the field was cleared, so it must be typed again.
Fix: a "Send again to Asha" button under the failed bubble.

**7. Wide screens were never considered.**
`AndroidManifest.xml:41` locks portrait. With target SDK 37, Android ignores that lock on screens 600 dp or wider, so a tablet or an unfolded phone gets full-width rows and a landscape layout nobody has looked at.
Fix: cap the content at about 600 dp, centred, in `GestureHost`. Then look at it on a tablet emulator.

**8. One colour pair is under the contrast target.**
Serif at dawn: `attention` on `surface` is 4.15 to 1, against the 4.5 to 1 of TH-5. The check was dropped from `ThemeTest` on the night it was found.
Fix: darken the dawn attention colour slightly and restore the check.

**9. The placeholder in Type is cut short at large font.**
`ui/type/TypeScreen.kt:212`. Seen: "Type an app, a name or …".
Fix: a shorter placeholder, or the body size for it.

**10. Ink's gesture hint may not fit at large font.**
`ui/rest/GestureHints.kt:83` is a plain row, where the Serif hint was changed to wrap. Found by reading; not seen.
Fix: the same `FlowRow`.

### P3: polish

**11.** "Held until 11:00" is worked out once and does not move on when the hour passes with Waiting open (`ui/waiting/WaitingScreen.kt:296`). The screen also reads the listener directly, against the repository convention.

**12.** At large font the third escape link, "System settings", is off the right edge with nothing to show the row scrolls (`ui/type/TypeScreen.kt:150`). "Home app settings" (L-5) stays in view.

**13.** Nothing is drawn until settings have loaded (`LauncherActivity.kt`). On a slow start that is a blank frame. Not measured.

**14.** `ThemeTest` does not check the `action` colour or `attention` on `surface`.

## Patterns

- **One-line labels.** Findings 2, 9 and 10 share a cause: text that must fit one line in a row that does not wrap.
- **Things only the guide explains.** Commands, hold-for-app-actions and holding 0 for plus are all invisible until read about (finding 1).
- **No way back.** Dismissing, clearing and a failed send all lose something with one touch (findings 3 and 6).

## What works

- Every tap target is 48 dp or more.
- The layouts hold at the largest font size on all six screens captured: nothing overlaps and nothing important leaves the screen.
- Every permission is asked for where it is first needed, with the reason, and each screen draws without it.
- Calls and texts leave only from a button that names the action and the person, on every path read.
- Lists are lazy and keyed; data is read off the main thread; icons and photos are cached.
- The resting screen offers each swipe as a TalkBack action, section titles are headings, and settings choices announce what is selected.
- Animation runs on the system's clock, so "remove animations" is respected.
- No colour, font or corner is set outside `ui/theme`, and a test keeps it so.

## Suggested order

1. Findings 2, 9, 10 together: wrapping rows and two-line labels.
2. Finding 1: the `help` command.
3. Findings 3 and 6: confirm "Clear all", "Send again".
4. Findings 4, 5, 8: screen-reader name, indication, dawn contrast.
5. Finding 7: the width cap, then a tablet emulator.

Then run this audit again, with TalkBack and all seven themes at large font.
