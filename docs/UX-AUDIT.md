# UX audit, second run, 2026-11-11

An audit of prototype 1 at commit `4ff6fa9`, after the fixes to the first run. It reports and scores. It fixes nothing. The first run's full report is in git at `eddd1e6`.

## Status

Fixed after this run, and seen on the emulator at the largest font: A (labels shrink to fit), B ("Clear all" drops under the title), C (the outline is drawn under the text) and D (the hint is now "Search"). E is left on purpose. The scores below are from before these fixes.

## How it was done

- The screen files changed since the first run were read again, with the favourites layouts and the permission code, which the first run had not read.
- On the emulator (411 dp wide, made-up data) the resting screen, People and Waiting were captured in all seven themes at the largest system font size.
- Keyboard focus was captured on the resting screen, and People in a tablet-sized window (1066 dp wide).
- Not done: listening with TalkBack, any timing on a real phone, landscape, a failed text, a held notification.

The project's deliberate choices are not counted as defects: no Material components, no internet, hand-offs for camera and alarms, and calls and texts only from a labelled tap.

## Scores

### Technical quality: 16 out of 20 (good). First run: 15.

| Dimension | Score | First run | Main finding |
|---|---|---|---|
| Accessibility | 3 / 4 | 3 | Destination labels cut short in two themes at the largest font |
| Performance | 3 / 4 | 3 | Sound by reading; never measured on a phone |
| Appearance and theming | 4 / 4 | 4 | All appearance comes from `OneTheme`, enforced by a test |
| Platform conformance | 3 / 4 | 3 | Press and focus feedback now designed; the focus outline covers text on small controls |
| Adaptivity | 3 / 4 | 2 | Width is capped on wide screens, seen working; landscape never looked at |

### Usability heuristics (Nielsen): 34 out of 40. First run: 30.

| Heuristic | Score | First run | Why |
|---|---|---|---|
| Visibility of system status | 3 | 3 | Every press now shows; "Send again" and the held time are unseen running |
| Match with the real world | 4 | 4 | Plain words that name the real thing |
| User control and freedom | 3 | 2 | "Clear all" asks first; a swiped-away notification still cannot come back |
| Consistency and standards | 3 | 3 | One set of controls throughout |
| Error prevention | 4 | 3 | Labelled taps, a confirmation, and a resend that cannot fire twice |
| Recognition rather than recall | 3 | 2 | `help` lists the commands; holding an app is still hidden |
| Flexibility and efficiency | 4 | 4 | Enter runs the top result, ranking learns, commands, keyboard |
| Aesthetic and minimalist design | 4 | 4 | One card, one primary action per screen |
| Recovering from errors | 3 | 3 | "Send again" exists but has never been seen running |
| Help and documentation | 3 | 2 | `help` in the app; the full guide is still only in the repository |

## What the first run found, and where it stands

| # | Finding | Now |
|---|---|---|
| 1 | Commands cannot be discovered | Fixed, seen |
| 2 | Button labels cut short | Fixed, seen in all seven themes |
| 3 | "Clear all" on one tap | Fixed, seen |
| 4 | Clear button in Type unnamed | Fixed, not heard |
| 5 | Press and focus feedback | Fixed, both seen; see new finding C |
| 6 | Failed text has no retry | Fixed, never seen running |
| 7 | Wide screens | Fixed, seen at 1066 dp |
| 8 | Serif dawn contrast | Fixed, by test |
| 9 | Placeholder cut short | Fixed, seen |
| 10 | Ink's gesture hint | Fixed, seen |
| 11 | "Held until" does not refresh | Fixed, never seen running |
| 12 | Third link off-screen | Fixed, seen |
| 13 | Blank first frame | Left on purpose |
| 14 | Contrast test gaps | Fixed |

## New findings

Nothing blocks a task (P0) and nothing is P1.

### P2: fix in the next pass

**A. Destination labels are cut short in Mono and Blocks at the largest font.**
`ui/rest/GestureHints.kt:139`. Seen: "Waiti…" in Mono's grid, "Cam…" and "Waiti…" in Blocks' tiles. The label is one line inside a quarter-width cell. These labels are the non-gesture way to each screen.
Fix: let the label shrink to fit (`autoSize`, as the clock does), or stack the four cells two by two when they do not fit.

**B. The "Waiting" title breaks in the middle of the word in Mono at the largest font.**
`ui/waiting/WaitingScreen.kt:89`. Seen: "Waiti / ng" beside "Clear all".
Fix: keep the title on one line and let "Clear all" drop below it when both do not fit.

**C. The focus outline covers the text of small controls.**
`ui/Indication.kt`. Seen: with focus on "Type" in the hint, the inner line hides the last letter. The outline is drawn inside the control, and the hint labels have no padding.
Fix: draw the outline just outside the control's edge.

### P3: polish

**D.** The search field's hint in People is cut short at the largest font in five themes: "Search co…" (`ui/people/PeopleScreen.kt:132`). A shorter hint, "Search", would fit.

**E.** Finding 13 from the first run stands: nothing is drawn until settings load. Deliberate, unmeasured.

## Still unverified

These cannot be closed from the emulator and need the phone or a person:

- TalkBack, by ear, on every screen.
- "Send again" on a text that really failed.
- "Held until" moving on across a delivery time.
- Speed of start and of scrolling on the phone.
- Landscape on a wide screen.

## What works

- Every tap target is 48 dp or more.
- All seven themes hold at the largest font on the three screens captured: nothing overlaps, and no button is cut.
- Buttons wrap to a new line and labels take two lines before anything is lost.
- On a wide screen the content keeps a phone's width, centred.
- Every press dims the control, in dark themes too.
- Calls and texts leave only from a button that names the action and the person.
- No colour, font or corner is set outside `ui/theme`, and a test keeps it so.

## Suggested order

1. A and B together: both are one-line text in a space too narrow at large font.
2. C: one change in `Indication.kt`.
3. D.
4. The hand checks in `docs/overnight-checklist.md`, which close most of "Still unverified".
