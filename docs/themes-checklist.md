# Garden, Clear and Bloom checklist (TH-11)

Added on 2026-11-15. Tried on the emulator (`Medium_Phone_API_37.0`, made-up contacts) at font scale 1.0 and 2.0: rest, Type, People, a person, the dial pad, Waiting and settings in each theme. Not yet on the phone.

| # | Check | ID | Emulator | Phone |
|---|---|---|---|---|
| 1 | Settings lists Garden, Clear and Bloom with a preview; tapping one changes the launcher at once and it is still chosen after a restart | TH-1 | Pass | By hand |
| 2 | Every colour pair meets 4.5:1 (`ThemeTest`) | TH-5 | Pass | n/a |
| 3 | Fraunces, Atkinson Hyperlegible Next and Nunito are bundled, with their licences in `assets/licenses` | TH-6 | Pass | n/a |
| 4 | Each font draws at the weight asked for: Garden's clock is a regular serif, Clear's labels are bold, Bloom's clock is heavy and round | TH-2 | Pass, after setting the weight axis | By hand |
| 5 | At the largest font size, names under faces, buttons and the gesture hint are whole in all three | N-5 | Pass, after Clear moved to three faces to a row | By hand |
| 6 | Clear is readable at arm's length by someone who usually needs reading glasses | TH-11 | Not run | By hand |
| 7 | Bloom and Garden: a missed call and an unread text are still told apart by their words, not only by colour | TH-11 | Not run | By hand |

## Found while building

1. The three fonts are variable fonts. Asking for a weight without setting the weight axis drew Nunito at its thinnest and Fraunces at its heaviest. Each theme now sets the axis, as Ticket does. Classic's Space Grotesk, Serif's DM Sans and Blocks' Bricolage Grotesque are loaded the old way and may have the same fault; that has not been checked.
2. At font scale 2.0 Clear's gesture hint wraps to two lines. All four labels stay whole, so it is left as is.
