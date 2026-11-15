# M5 checklist: themes and polish

Done when: settings screen with the theme picker, the other four themes, Serif time-of-day tones (5.11). Remaining P1 items, performance targets, accessibility pass in every theme, crash recovery.

Runs so far:

- Emulator: Medium Phone, API 37, 2026-11-11, driven over adb, with made-up data. It was night throughout, so the Serif dawn, day and dusk tones have not been seen.
- Real phone: test phone, Android 16. The M5 build is installed. Nothing else has been run on it.

The design document asks for Mono, Ink and Blocks to be reviewed on a real phone, because their Type, person and Waiting screens were never drawn. Every "By hand" check below is still open.

## Themes and settings

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 1 | Unit tests pass (`./gradlew test`), including contrast of at least 4.5:1 for every theme, every Serif tone and every Blocks slab, and no literal colour, font, text size or corner shape in any screen | TH-3, TH-5 | | Pass (35 tests in all) |
| 2 | Typing `settings` shows "Settle settings". Choosing it, or the "Settle settings" link at the top of Type, opens the settings screen. Back and Home close it | 5.10 | Pass | By hand |
| 3 | The theme list shows a small preview of each theme. Tapping one changes the whole launcher at once, with no restart, and it is still chosen after Settle restarts | TH-1 | Pass (survived a reinstall) | By hand |
| 4 | Classic: clock and date centred, one bordered card, the compass hint | TH-2 | Pass (resting screen seen) | By hand |
| 5 | Mono: date and week, the clock, the day's progress bar, a ruled panel with two side-by-side buttons, the four-cell hint | TH-2 | Pass (resting screen and Type seen) | By hand |
| 6 | Ink: date between rules, heavy clock, the item as a headline, an outlined "Not this", the ruled hint, no colour anywhere | TH-2 | Pass (resting screen seen) | By hand |
| 7 | Blocks: a slab with the date and clock, a yellow slab with the item, four coloured hint tiles | TH-2 | Pass (resting screen and People seen) | By hand |
| 8 | In each of the four new themes, look at People, a person's thread, the dial pad, Waiting and settings. Nothing is unreadable, cut off or the wrong shape | TH-2, TH-5 | People in Blocks and Type in Mono only | By hand |
| 9 | Favourites follow the theme: staggered faces (Serif), a grid of faces (Classic), a numbered list (Mono), outlined tiles (Ink), slabs (Blocks) | TH-2, P-1 | Blocks only | By hand |
| 10 | Under Serif, "Serif tone" can lock dawn, day, dusk or night, and "Follow the time of day" returns to the clock | TH-4 | Lock stored and applied; the dawn screen was not looked at | By hand |
| 11 | Dawn, day and dusk each look right and stay readable | TH-4, TH-5 | Not seen | By hand |
| 12 | "Hide the hint" removes the hint from the resting screen. All four swipes still work | R-4 | Pass | By hand |
| 13 | With the hint hidden, TalkBack still offers "Open Type", "Open People", "Open Waiting" and "Open the camera" as actions on the resting screen | N-5 | Not run | By hand |
| 14 | Settings lists each permission as "Allowed" or "Not allowed". Tapping one that is not allowed asks for it | 5.10, L-6 | List seen, all allowed | By hand |

## Daylight themes (added after M5)

Ticket and Plain were added on 2026-11-11 for bright daylight (TH-8). Seen on the emulator only, indoors on a monitor. The whole point of these two is sunlight, which only the phone can show.

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| D1 | Ticket: a navy tab with the day and date, the clock in purple in a ruled box, the item as a coupon with a red stamp, four stubs along the bottom | TH-2 | Pass | By hand |
| D2 | Ticket: tapping "Not this" slides the coupon away and the next one appears. With "Remove animations" on, it changes at once | G-6 | Not seen (a still capture cannot show it) | By hand |
| D3 | Ticket: People shows favourites as stubs, with "Missed call" or "New text" and a red square on anyone waiting | P-1, TH-2 | Pass | By hand |
| D4 | Plain: date, a bold clock, the item with a blue button, the plain hint line. It looks like the phone's own screens | TH-2 | Pass | By hand |
| D5 | Plain: People shows favourites as round faces four to a row | P-1, TH-2 | Pass | By hand |
| D6 | Both: People, a thread, Type, Waiting and settings are readable and nothing is cut off | TH-2, TH-5 | Pass (settings not looked at) | By hand |
| D7 | Both: with the system font size raised, the resting screen still fits | N-5 | Pass at 1.3 | By hand |
| D8 | Both: outdoors in direct sun, the clock and the one item can be read at arm's length in a second or two. Compare with Serif at the same moment | TH-8 | Cannot be tested | By hand |
| D9 | Both: on a mount while riding or driving, the same | TH-8 | Cannot be tested | By hand |
| D10 | Both: indoors at night, note whether the white ground is too bright to live with | TH-8 | Cannot be tested | By hand |

## Remaining P1 items

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 14a | A favourite with a missed call or an unread text is marked: a dot on the face (Serif), a ring (Classic), "Missed call" or "New text" with a square (Mono), an inverted tile with the label (Ink), a coral or yellow slab with the label (Blocks). Opening the person clears it | P-1, TH-2 | Pass in all five themes (Mono by its text only). Clearing: pass | By hand |
| 14b | TalkBack says "Missed call" or "New text" on a marked face | N-5 | Not run | By hand |
| 15 | A favourite with a contact photo shows the photo, others show an initial | P-10 | Not run (no photos on the emulator) | By hand |
| 16 | On a contact's screen, "Edit contact" opens the phone's contact editor. On an unknown number, "Add to contacts" opens a new contact with the number filled in | P-12 | Edit: pass. Add: not run | By hand |
| 17 | While music or a podcast plays, Waiting shows what is playing with "Previous", "Pause" or "Play", and "Next", and they work | W-5 | Not run (nothing to play on the emulator) | By hand |
| 18 | Waiting's bottom row turns the torch on and off, and "Volume" opens Android's volume panel | W-6 | Pass | By hand |

## Performance, accessibility, crash recovery

| # | Check | Requirement | Emulator | Real phone |
|---|---|---|---|---|
| 19 | The resting screen is up within 1 s of a cold start | N-1 | 173, 339 and 482 ms | By hand |
| 20 | Search results keep up with typing | N-2 | Unit test: ranking 500 names takes well under 50 ms | By hand |
| 21 | With the system font size at its largest, the resting screen, Type and People are still usable in every theme | N-5 | Pass on 2026-11-12 in all seven themes at 2.0, after fixing cut-off rows in Type and settings, the hint labels in Mono and Blocks, and the theme previews | By hand |
| 22 | TalkBack can reach and name every control on every screen | N-5 | Every tappable control on rest, Type, People, a person, the dial pad, Waiting and settings has a name (screen dump, 2026-11-12). TalkBack itself not run | By hand |
| 23 | After two crashes within a minute, Settle opens as a plain screen that explains itself and offers "Try Settle again", "Home app settings" and "System settings". All three work | N-6, rule 5 | Pass | Not to be forced on a daily phone without a reason |
| 24 | A day of use does not drain the battery more than the previous launcher | N-4 | Not run | By hand |

Notes:

1. **What Android does when a home app crashes.** On the emulator, the first crash dropped back to Android's recent-apps screen. After the second, Android showed "Settle keeps stopping", took the home role away from Settle, and asked "Select a Home app" at the next Home press. So Android itself never leaves the phone without a home screen. Settle's plain screen is the second layer: it appears if Settle is chosen again within a minute of the two crashes.
2. Twice, straight after the emulator's cold boot and a fresh install, the first swipe was ignored while typed keys still worked. A second swipe a few seconds later worked. Warm restarts have never shown it. The cause is still not known.

## Differences from the design document

- **Mono's panel header** is drawn as "01 waiting" in the mockup. That is a count, and R-5 forbids counts on the resting screen, so the header reads "Waiting for you".
- **Classic's compass** leaves out the "Hold to speak" ring, as the design document says.
- **Sent message bubbles in Mono** are filled with the accent, where the design table says outlined. Every theme fills sent bubbles with its accent.
- **Mono's input** has no `>` prompt.
- **The Blocks favourites** give coral to a missed call and sun to a new text, each with its label. The design does not say which colour goes with which. The first two tiles that are not waiting take mint and lilac by position.
- **Mono's favourites list** has no "last contact" on the right. **Ink's tiles** have no "last contact" at the top.
- **Serif face sizes** follow the favourite's place in the list. Open decision 8 (size by how often, changing at most weekly) is not built.

## Not built

- TH-7 (typing a theme's name to switch) and W-7 (brightness) are P2.
- "Favourite people" in settings explains that favourites are your starred contacts and opens the contacts app. Favourites cannot be picked inside Settle.
