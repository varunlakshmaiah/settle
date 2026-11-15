# Widgets page and letter scroller: design

Date: 2026-11-15. Status: waiting for the owner's approval.

## Why

The owner wants to use other apps' widgets (weather, calendar, music and so on) in one place in Settle, reached by a swipe. They also want to find an app quickly in Type's long A to Z list.

## Approaches considered for where the widgets live

| | Approach | Trade-off |
|---|---|---|
| **A (chosen)** | "Widgets" becomes something a swipe can open in settings, beside the app choice G-9 already offers. The camera stays the default on the left swipe. | The default design is unchanged; whoever wants widgets turns them on. The camera is then reached by typing `camera` or from the lock screen. |
| B | The left swipe always opens Widgets; the camera moves to a button on that page. | Simpler for the owner, but changes a core gesture for everyone and breaks "four swipes lead to the core phone functions". |
| C | Widgets below the card on the resting screen. | No gesture change, but fills the calm home screen Settle exists to keep empty. |

The owner chose A on 2026-11-15.

## Goals

1. A Widgets screen, reachable from any swipe the user assigns to it, holding widgets from any installed app.
2. Add, remove, reorder and resize widgets from inside Settle.
3. In Type, with nothing typed, a strip of letters beside the A to Z list that jumps to the first app starting with that letter.

## Non-goals

- Widgets on the resting screen, in People or in Waiting.
- A free grid, stacks, or drag and drop placement. One column, top to bottom.
- A widget for Settle itself on other launchers.
- Restyling widget contents to the theme. A widget draws itself; the theme draws only the frame around it.

## Anti-goals (a failure even if it works)

- The resting screen gains anything.
- The camera becomes harder to reach for someone who never touches settings.
- A widget can trap the user: Back and Home must always leave the Widgets screen (L-3, L-4).
- Settle stores or logs what a widget shows (rule 3).

## Constraints

- **Rule 1:** Settle still declares no internet permission. A widget's own app does any network work.
- **Rule 3:** Settle stores only, per widget: its id, its provider's component name and its height. Never its contents.
- **Rule 4:** there is no runtime permission. Android asks the user to allow each widget with its own bind dialog the first time.
- **Rule 5:** the escape route is unaffected.
- **TH-3:** the frame uses theme values only. Widget contents are drawn by the other app, so they are exempt; DESIGN.md says so.
- **G-9:** extended, not replaced. "Opening a person from anywhere still shows People" still holds.
- Package visibility: `AppWidgetManager.getInstalledProviders` may be filtered on Android 11+. **Verify on the emulator first.** If the list comes back short, add a `<queries>` entry for the `android.appwidget.action.APPWIDGET_UPDATE` action and check again. Do not add `QUERY_ALL_PACKAGES`.

## Design

### Requirements to add (REQUIREMENTS.md v0.8)

| ID | Requirement | Priority |
|---|---|---|
| G-9 (changed) | Each swipe can be given an app or the Widgets screen instead of its own screen. The gesture hint names what it opens. | P1 |
| WG-1 | The Widgets screen shows the user's widgets in one column, each the full width of the screen, in the order the user chose. It scrolls when they do not fit. | P1 |
| WG-2 | "Add a widget" at the end of the list opens Settle's own list of every widget installed apps offer, grouped by app, each with its name and Android's preview picture. Choosing one adds it, after Android's bind dialog and the widget's own setup screen if it has them. Cancelling either adds nothing and leaves no orphan id. | P1 |
| WG-3 | A hold on a widget's frame offers Move up, Move down, Taller, Shorter and Remove (G-8). Taller and Shorter step within the sizes the widget allows and tell it its new size. A hold never removes by itself. | P1 |
| WG-4 | With no widgets, the screen says what it is for and shows "Add a widget". | P1 |
| WG-5 | The list and each widget's height are remembered across restarts. A widget whose app has been removed shows "This widget's app was removed" with Remove. | P1 |
| WG-6 | Back, Home and the reverse swipe return to rest. The reverse swipe starts on the screen's own frame or edge, so widgets that scroll sideways still work. | P0 |
| T-36 | In Type, with nothing typed and more than one screen of apps, a strip of letters runs down the right edge beside the A to Z list. Tapping or dragging over a letter scrolls the first app with that letter to the top, and a large letter shows while dragging. Only letters that have apps are shown; names starting with anything else go under `#`. The strip disappears once something is typed. With a screen reader, each letter is a button named "Jump to C". | P1 |

### How it is built

- **Host:** one `AppWidgetHost` with a fixed id, created once in `OneOsApplication` like the repositories. `startListening` when the activity starts, `stopListening` when it stops.
- **Repository:** a `WidgetsRepository` interface with an Android implementation, the only code that touches `AppWidgetManager` and `AppWidgetHost` (convention: repositories are the only code that touches Android data APIs). It lists providers, allocates, binds and deletes ids, and stores the column (id, component, height) in `SettingsStore` under a new `widget.` prefix.
- **Binding flow:** allocate an id, then `bindAppWidgetIdIfAllowed`; if refused, launch `ACTION_APPWIDGET_BIND`; then, if the provider has a configure activity, start it with `startAppWidgetConfigureActivityForResult`. On any cancel, `deleteAppWidgetId`. The activity results come back through `LauncherActivity`.
- **Drawing:** each widget is an `AppWidgetHostView` inside an `AndroidView`, in a frame drawn with the theme's container shape, `surface` and `lift`, clipped to the container shape.
- **Height:** the default is the provider's `minHeight` (or its target cell height on Android 12+). Taller and Shorter step by a fixed amount between `minResizeHeight` and `maxResizeHeight`, and call `updateAppWidgetSize` / `updateAppWidgetOptions`.
- **Picker:** a screen in Settle's own style, not Android's, so it follows the theme. Grouped by app label, A to Z, with `loadPreviewImage` (or the app icon when there is none).
- **Swipe setting:** `swipeApps` keeps app keys; Widgets is stored as a reserved value (for example `@widgets`) in the same map, so no new setting is needed.
- **Letter strip (T-36):** computed in pure Kotlin from the sorted app list (first letter of each name, normalised, `#` for the rest) with a unit test; the strip itself is a column of letters over the list, using `LazyListState.scrollToItem`.

### Documents to update in the same commits

REQUIREMENTS.md (v0.8: WG-1 to WG-6, T-36, G-9), DESIGN.md (the Widgets screen and picker in all ten themes; widget contents are exempt from TH-3), ARCHITECTURE.md (host, repository, binding flow), USER-GUIDE.md, FEATURES.md, and a new `docs/widgets-checklist.md`.

### Testing

- Unit tests: the letter index (T-36), and the stored column surviving a round trip through `SettingsStore`.
- Emulator: add a clock widget and a calendar widget; refuse the bind dialog once; cancel a setup screen; reorder, resize and remove; restart Settle; uninstall a widget's app; check all ten themes and the largest font size.
- Phone, by hand: the same with the owner's own widgets, and that the camera is still reachable when the left swipe is Widgets.

## Calls made by Claude, not the owner

1. One column at full width, rather than a grid. Simplest to build, to use and to read with a screen reader.
2. Reorder and resize through the hold menu, not drag handles. Same pattern as everywhere else (G-8), and accessible.
3. Settle's own picker instead of Android's, so it follows the theme.
4. The reverse swipe only from the frame or edge, so a sideways-scrolling widget keeps working.
5. The letter strip appears only when the list is longer than one screen.

## Left to the builder

Step sizes for Taller and Shorter, the letter bubble's look in each theme, and the empty-state wording within the "plain, sentence case" rule.
