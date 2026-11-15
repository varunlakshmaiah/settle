# Widgets and letter strip checklist (WG-1 to WG-6, T-36, G-9)

Built on 2026-11-15 on branch `widgets-and-letters`. Emulator: `Medium_Phone_API_37.0` with made-up contacts. Not yet on the phone.

| # | Check | ID | Emulator | Phone |
|---|---|---|---|---|
| 1 | In Type with nothing typed, letters run down the right edge; tapping M puts Maps at the top | T-36 | Pass | By hand |
| 2 | Dragging along the letters shows the letter large and jumps as the finger moves; the screen does not move | T-36 | Pass | By hand |
| 3 | No letter is cut at font scale 2.0; the strip goes once something is typed | T-36, N-5 | Pass | By hand |
| 4 | TalkBack reads each letter as "Jump to C" | T-36 | Seen in the accessibility tree, not with TalkBack on | By hand |
| 5 | Settings > Swipes > Swipe left > "Widgets (built in)": the hint says "Widgets" and the swipe opens the page, not the camera | G-9 | Pass | By hand |
| 6 | The empty page explains itself and offers "Add a widget" | WG-4 | Pass | By hand |
| 7 | The picker lists every app's widgets with pictures | WG-2 | Pass (Calendar, Chrome, Clock to YouTube Music) | By hand |
| 8 | Cancel in Android's "Create widget" dialog adds nothing and leaves no id (`dumpsys appwidget`: Settle's host stays at its count) | WG-2 | Pass | n/a |
| 9 | Back in a widget's setup screen adds nothing and leaves no id | WG-2 | Pass | n/a |
| 10 | Create, then setup: the widget appears and draws live | WG-1, WG-2 | Pass (Clock "Analog", Calendar "schedule") | By hand, with the owner's own widgets |
| 11a | Holding a widget itself opens its menu; a quick tap still reaches the widget (Calendar's "Sign in" opened its sign-in screen); Remove from that menu clears it and frees its id | WG-3 | Pass, 0.3.1 | By hand |
| 11 | The strip under a widget offers only the moves and sizes that change something; Taller, Move down work | WG-3 | Pass | By hand |
| 12 | After force-stopping Settle the column and heights are the same | WG-5 | Pass | By hand |
| 13 | A widget whose app is disabled shows "This widget's app was removed"; Remove clears it and frees its id | WG-5 | Pass (Clock app disabled, then enabled again) | By hand |
| 14 | Back, Home, a swipe from the side gutter, and a swipe across a widget all return to rest | WG-6 | Pass | By hand |
| 15 | Typing `camera` still finds the camera app | G-9 | Pass | By hand |
| 16 | The page looks right in all ten themes, and the picker title wraps at font scale 2.0 | WG-1, N-5 | Pass | By hand |

## Found while building

1. At font scale 2.0 a 32 dp strip cut D, G and M to "…". The strip now sizes to its letters and sits beside the list.
2. Using a widget's minimum height cut the Clock widget short. The starting height now uses the target cell height Android 12 widgets give.
3. The picker title was cut at font scale 2.0; it now wraps to two lines.
4. Inside a widget, the widget's own text can be clipped at a large font size (the Calendar widget's "Sign in"). That is the widget's own drawing; Taller fixes it.
6. On the emulator, after another app was made the home app and Settle made home again, Android had dropped Settle's widget: it showed "This widget's app was removed". Switching home apps on the phone may do the same; the widget then has to be added again.
5. After a widget's setup screen the user lands on rest, not on Widgets, because leaving Settle always resets to rest (L-3).
