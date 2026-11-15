# Widgets Page and Letter Scroller Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Let any swipe open a Widgets screen that hosts other apps' widgets in one column, and give Type's A to Z list a letter strip that jumps to a letter.

**Architecture:** A `WidgetsRepository` (the only code touching `AppWidgetManager`/`AppWidgetHost`) owns one host created in `OneOsApplication`. The column (widget id and height, in order) is stored in `SettingsStore`. A `WidgetsScreen` draws each widget as an `AppWidgetHostView` inside an `AndroidView`, framed by the theme. Swipes opt in through the existing `swipeApps` map with the reserved value `@widgets`. The letter strip is computed by pure Kotlin and drawn over Type's list.

**Tech Stack:** Kotlin, Jetpack Compose (BOM 2026.09.00), `android.appwidget`, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-11-15-widgets-and-letter-scroller-design.md`

## Global Constraints

- No internet permission; no `QUERY_ALL_PACKAGES` (rule 1, spec "Constraints").
- Settle stores per widget only its id and height (the provider is read back from `AppWidgetManager`). Never its contents, never logged (rule 3).
- No literal colour, font, size or radius outside `ui/theme` (`ThemeTest.screensTakeAllAppearanceFromTheTheme`). Widget contents are drawn by the other app and are exempt.
- User-facing text is plain, sentence case, and names the real thing. New strings go in `res/values/strings.xml`.
- Reference IDs in commits: WG-1 to WG-6, T-36, G-9.
- Build and test with `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` and `cd android && ./gradlew test`. Emulator: `ANDROID_SERIAL=emulator-5554`, made-up contacts only.
- Every new screen is looked at in all ten themes and at font scale 2.0.

## Review Focus

1. A widget id allocated and then abandoned (bind refused, setup cancelled, Back pressed in the setup screen) must be deleted, never left in the column. Test: Task 3 `cancelledBindLeavesNothing` on the emulator, and the repository's `discard(id)` is called on every non-OK result.
2. A stored widget whose app was uninstalled: `getAppWidgetInfo(id)` returns null. The screen must show "This widget's app was removed" with Remove, not crash. Emulator check in Task 4.
3. A corrupt or old `widgets` preference string (empty, `"x:y"`, `"5"`) must decode to the valid entries only. Unit test in Task 2.
4. Apps whose names start with a digit, an accent (`Éclair`) or a non-Latin letter must land under `#` or their base letter, and the strip must never list a letter with no apps. Unit test in Task 1.
5. The reverse swipe out of Widgets when the column is full of widgets: Back and Home must always work, and the swipe must work from the side gutters. Emulator check in Task 5.

---

### Task 1: Letter strip in Type (T-36)

**Files:**
- Create: `android/app/src/main/java/dev/oneos/launcher/domain/Letters.kt`
- Create: `android/app/src/main/java/dev/oneos/launcher/ui/type/LetterStrip.kt`
- Modify: `android/app/src/main/java/dev/oneos/launcher/ui/type/TypeScreen.kt` (the main `LazyColumn` at about line 277, inside a `Box`)
- Modify: `android/app/src/main/res/values/strings.xml`
- Test: `android/app/src/test/java/dev/oneos/launcher/LettersTest.kt`

**Interfaces:**
- Produces: `object Letters { fun of(name: String): Char; fun index(names: List<String>): List<Pair<Char, Int>> }`. `of` returns the upper-case base letter A to Z (accents stripped with `java.text.Normalizer` NFD), otherwise `'#'`. `index` returns, in list order, each letter once with the position of its first name.

- [ ] **Step 1: Write the failing test**

```kotlin
class LettersTest {
    @Test fun baseLetterOrHash() {
        assertEquals('E', Letters.of("Éclair"))
        assertEquals('G', Letters.of("gmail"))
        assertEquals('#', Letters.of("1Password"))
        assertEquals('#', Letters.of("微信"))
        assertEquals('#', Letters.of(""))
    }
    @Test fun firstPositionOfEachLetterOnly() {
        assertEquals(
            listOf('#' to 0, 'A' to 1, 'C' to 3),
            Letters.index(listOf("1Password", "Asha", "Atlas", "Calendar", "Camera")),
        )
    }
}
```

- [ ] **Step 2: Run it and see it fail**

Run: `cd android && ./gradlew test --tests dev.oneos.launcher.LettersTest`
Expected: FAIL, `Unresolved reference: Letters`.

- [ ] **Step 3: Implement `Letters` in `domain/Letters.kt`**

- [ ] **Step 4: Run it and see it pass**

Same command. Expected: PASS.

- [ ] **Step 5: Draw the strip**

`@Composable fun LetterStrip(letters: List<Pair<Char, Int>>, onJump: (Int) -> Unit, modifier: Modifier)` in `LetterStrip.kt`: a column of letters in `theme.type.label`, `theme.colors.action`, each at least 48 dp tall in total touch height divided across the strip (use `weight(1f)` per letter inside a `fillMaxHeight` column, minimum width 32 dp). Tap or vertical drag (`pointerInput` with `detectVerticalDragGestures`) picks the letter under the finger and calls `onJump`. While dragging, a bubble shows the letter in `theme.type.title` on `theme.colors.surface` with `theme.shape.container`, to the left of the strip. Each letter has `semantics { role = Role.Button; contentDescription = "Jump to $letter" }` (string `type_jump_to`, `"Jump to %1$s"`).

In `TypeScreen`, wrap the main `LazyColumn` in a `Box`. When `query.isBlank()` and `list.layoutInfo.totalItemsCount > list.layoutInfo.visibleItemsInfo.size`, compute `Letters.index` over the names of the non-`often` `TypeResult.Installed` entries in `shown`, offset by their positions in `shown`, and show `LetterStrip` aligned `CenterEnd`; `onJump` calls `list.scrollToItem(position)` in a coroutine. Add 32 dp end padding to rows only while the strip shows, so names never run under it. The drag must not reach the gesture host: consume the pointer changes.

- [ ] **Step 6: Run all tests**

Run: `cd android && ./gradlew test`
Expected: PASS, including `ThemeTest.screensTakeAllAppearanceFromTheTheme`.

- [ ] **Step 7: Check on the emulator**

Install, open Type with nothing typed: the strip shows; tapping `C` puts Calendar at the top; dragging shows the bubble; typing hides the strip; TalkBack reads "Jump to C". Check Serif, Clear and Bloom at font scale 1.0 and 2.0.

- [ ] **Step 8: Docs and commit**

Add T-36 to `REQUIREMENTS.md` (Type table) and bump the status line to v0.8; add a line to `docs/FEATURES.md` and to the Type section of `docs/USER-GUIDE.md`.

```bash
git add -A && git commit -m "Type: a letter strip beside the A to Z list (T-36)"
```

### Task 2: Stored widget column

**Files:**
- Create: `android/app/src/main/java/dev/oneos/launcher/domain/Widgets.kt`
- Modify: `android/app/src/main/java/dev/oneos/launcher/data/SettingsStore.kt`
- Test: `android/app/src/test/java/dev/oneos/launcher/WidgetsTest.kt`

**Interfaces:**
- Produces: `data class PlacedWidget(val id: Int, val heightDp: Int)`; `object WidgetColumn { const val SWIPE_VALUE = "@widgets"; fun encode(column: List<PlacedWidget>): String; fun decode(stored: String?): List<PlacedWidget>; fun move(column: List<PlacedWidget>, id: Int, by: Int): List<PlacedWidget>; fun resize(column: List<PlacedWidget>, id: Int, heightDp: Int): List<PlacedWidget>; fun remove(column: List<PlacedWidget>, id: Int): List<PlacedWidget> }`. Format: `"12:180,7:110"`.
- Produces: `Settings.widgets: List<PlacedWidget> = emptyList()`, stored under the preference key `"widgets"`.

- [ ] **Step 1: Write the failing test**

```kotlin
class WidgetsTest {
    private val a = PlacedWidget(12, 180); private val b = PlacedWidget(7, 110)
    @Test fun roundTrip() = assertEquals(listOf(a, b), WidgetColumn.decode(WidgetColumn.encode(listOf(a, b))))
    @Test fun badEntriesAreDropped() {
        assertEquals(emptyList<PlacedWidget>(), WidgetColumn.decode(null))
        assertEquals(emptyList<PlacedWidget>(), WidgetColumn.decode(""))
        assertEquals(listOf(a), WidgetColumn.decode("x:y,5,12:180,:"))
    }
    @Test fun moveStaysInBounds() {
        assertEquals(listOf(b, a), WidgetColumn.move(listOf(a, b), 12, +1))
        assertEquals(listOf(a, b), WidgetColumn.move(listOf(a, b), 12, -1))
    }
    @Test fun resizeAndRemove() {
        assertEquals(listOf(PlacedWidget(12, 240), b), WidgetColumn.resize(listOf(a, b), 12, 240))
        assertEquals(listOf(b), WidgetColumn.remove(listOf(a, b), 12))
    }
}
```

- [ ] **Step 2: Run it and see it fail**

Run: `cd android && ./gradlew test --tests dev.oneos.launcher.WidgetsTest`
Expected: FAIL, `Unresolved reference: PlacedWidget`.

- [ ] **Step 3: Implement `Widgets.kt`, then add `widgets` to `Settings`, read it with `WidgetColumn.decode(preferences.getString("widgets", null))` and write it with `putString("widgets", WidgetColumn.encode(settings.widgets))`**

- [ ] **Step 4: Run all tests and see them pass**

Run: `cd android && ./gradlew test`. Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "Widgets: the stored column of widget ids and heights (WG-5)"
```

### Task 3: Widget repository and host

**Files:**
- Create: `android/app/src/main/java/dev/oneos/launcher/data/WidgetsRepository.kt`
- Modify: `android/app/src/main/java/dev/oneos/launcher/OneOsApplication.kt`
- Modify: `android/app/src/main/java/dev/oneos/launcher/LauncherActivity.kt`
- Modify: `android/app/src/main/AndroidManifest.xml` (only if Step 1 shows it is needed)

**Interfaces:**
- Consumes: `PlacedWidget` (Task 2).
- Produces:

```kotlin
/** A widget an installed app offers, as shown in Settle's picker. */
data class WidgetOffer(val provider: ComponentName, val label: String, val appName: String, val minHeightDp: Int)

interface WidgetsRepository {
    fun offers(): List<WidgetOffer>                  // grouped by app name, then label, A to Z
    fun preview(offer: WidgetOffer): Drawable?       // loadPreviewImage, else the app icon
    fun allocate(): Int
    fun bindIfAllowed(id: Int, provider: ComponentName): Boolean
    fun bindIntent(id: Int, provider: ComponentName): Intent      // ACTION_APPWIDGET_BIND
    fun needsSetup(id: Int): Boolean                 // provider has a configure activity
    fun discard(id: Int)                             // deleteAppWidgetId
    fun info(id: Int): AppWidgetProviderInfo?        // null when the app was removed
    fun createView(context: Context, id: Int): AppWidgetHostView
    fun resizeRange(id: Int): IntRange               // dp, from minResizeHeight..maxResizeHeight, falling back to minHeight..(minHeight * 3)
    fun tellSize(id: Int, widthDp: Int, heightDp: Int)  // updateAppWidgetSize / updateAppWidgetOptions
    fun startListening(); fun stopListening()
}
class AndroidWidgetsRepository(context: Context) : WidgetsRepository  // one AppWidgetHost, HOST_ID = 1
```

- [ ] **Step 1: Check package visibility first**

Add a temporary log-free check: in a debug build, call `AppWidgetManager.getInstance(this).installedProviders.size` from a unit of code you run once on the emulator (or read it in the picker in Task 4) and compare with `adb shell dumpsys appwidget | grep -c "provider="`. If Settle sees fewer, add to `<queries>`:

```xml
<intent><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent>
```

and check again. Record the result in `docs/ARCHITECTURE.md`.

- [ ] **Step 2: Implement `AndroidWidgetsRepository`**

- [ ] **Step 3: Create it once in `OneOsApplication` (`val widgets: WidgetsRepository by lazy { AndroidWidgetsRepository(this) }`), call `startListening()` in `LauncherActivity.onStart` and `stopListening()` in `onStop` (before `host.reset()`)**

- [ ] **Step 4: Add the add-a-widget flow to `LauncherActivity`**

`fun addWidget(offer: WidgetOffer)`: allocate an id; if `bindIfAllowed` is false, launch `bindIntent` with a `StartActivityForResult` launcher; on OK (or if already allowed), launch the setup screen when `needsSetup(id)` through `AppWidgetHost.startAppWidgetConfigureActivityForResult` and `onActivityResult`; on OK append `PlacedWidget(id, offer.minHeightDp)` to `settings.widgets`; on any other result call `discard(id)`. Expose it to Compose as a `(WidgetOffer) -> Unit`.

- [ ] **Step 5: Run tests, build, commit**

Run: `cd android && ./gradlew test assembleDebug`. Expected: PASS and a built APK.

```bash
git add -A && git commit -m "Widgets: one host, the repository and the add flow (WG-2)"
```

### Task 4: Widgets screen and picker

**Files:**
- Create: `android/app/src/main/java/dev/oneos/launcher/ui/widgets/WidgetsScreen.kt`
- Create: `android/app/src/main/java/dev/oneos/launcher/ui/widgets/WidgetPicker.kt`
- Modify: `android/app/src/main/res/values/strings.xml`

**Interfaces:**
- Consumes: `WidgetsRepository`, `PlacedWidget`, `WidgetColumn` (Tasks 2 and 3); `HoldMenu(title, actions)` and `LocalHoldMenu` from `ui/HoldMenu.kt`; `themedSurface`, `PrimaryButton`, `Rule`, `SectionLabel`-style helpers from `ui/Controls.kt`.
- Produces: `@Composable fun WidgetsScreen(widgets: WidgetsRepository, column: List<PlacedWidget>, onColumnChange: (List<PlacedWidget>) -> Unit, onAdd: (WidgetOffer) -> Unit)`.

- [ ] **Step 1: Strings**

`widgets_title` "Widgets"; `widgets_empty` "Put widgets from your apps here, one under another."; `widgets_add` "Add a widget"; `widgets_removed_app` "This widget's app was removed"; `widget_move_up` "Move up"; `widget_move_down` "Move down"; `widget_taller` "Taller"; `widget_shorter` "Shorter"; `widget_remove` "Remove"; `widgets_pick_title` "Choose a widget"; `widgets_none_offered` "None of your apps offer widgets."

- [ ] **Step 2: `WidgetsScreen`**

A title row, then a `LazyColumn` with `theme.shape.screenPadding` on both sides (the gutters the reverse swipe uses, WG-6). Each entry: `info(id)` null shows the removed-app row with a Remove button; otherwise an `AndroidView(factory = { widgets.createView(it, id) })` at `heightDp`, full width, inside a frame using `themedSurface(theme.shape.container, raised = true)` and `clip(theme.shape.container)`. Call `tellSize` when the measured width or the height changes. A hold on the frame (G-8, `combinedClickable` on the frame's padding area, plus a 24 dp handle row under the widget labelled with the widget's name) opens `HoldMenu` with Move up, Move down, Taller, Shorter (steps of 40 dp within `resizeRange`), Remove; each calls `onColumnChange` with the `WidgetColumn` function, and Remove also calls `widgets.discard(id)`. Empty column: `widgets_empty` and the add button. The last item is always `PrimaryButton(widgets_add)` which opens the picker.

- [ ] **Step 3: `WidgetPicker`**

Replaces the column while open (a local `var picking` in `WidgetsScreen`); Back closes it. Offers grouped under each `appName` (`SectionLabel`), each row with the `preview` drawable (drawn with `rememberDrawablePainter`-free code: `AndroidView` of an `ImageView`, or `drawable.toBitmap().asImageBitmap()`), the label, and an arrow. Tapping a row calls `onAdd(offer)` and closes the picker. No offers: `widgets_none_offered`.

- [ ] **Step 4: Run all tests**

Run: `cd android && ./gradlew test`. Expected: PASS, including the TH-3 literal check.

- [ ] **Step 5: Commit**

```bash
git add -A && git commit -m "Widgets: the screen, the picker and the hold menu (WG-1, WG-3, WG-4, WG-5)"
```

### Task 5: A swipe can open Widgets (G-9, WG-6)

**Files:**
- Modify: `android/app/src/main/java/dev/oneos/launcher/ui/GestureHost.kt`
- Modify: `android/app/src/main/java/dev/oneos/launcher/ui/settings/SettingsScreen.kt` (the G-9 swipe choices, about line 129)
- Modify: `android/app/src/main/java/dev/oneos/launcher/ui/rest/GestureHints.kt` (`HintEntry.name()`), `ui/rest/RestScreen.kt` (the TalkBack names, about line 131)
- Modify: `android/app/src/main/java/dev/oneos/launcher/LauncherActivity.kt` (pass `app.widgets` and `addWidget`)
- Test: `android/app/src/test/java/dev/oneos/launcher/GestureHostTest.kt`

**Interfaces:**
- Consumes: `WidgetColumn.SWIPE_VALUE`, `WidgetsScreen` (Task 4), `addWidget` (Task 3).
- Produces: `val LocalSwipeWidgets = staticCompositionLocalOf<Set<Destination>> { emptySet() }` in `GestureHints.kt`; `fun widgetSwipes(swipeApps: Map<String, String>): Set<Destination>` in `GestureHost.kt`.

- [ ] **Step 1: Write the failing test** in `GestureHostTest.kt`

```kotlin
@Test fun aSwipeGivenWidgetsIsNotAnApp() {
    val swipes = mapOf("Camera" to WidgetColumn.SWIPE_VALUE, "Type" to "com.example/.Main")
    assertEquals(setOf(Destination.Camera), widgetSwipes(swipes))
}
```

- [ ] **Step 2: Run it and see it fail**

Run: `cd android && ./gradlew test --tests dev.oneos.launcher.GestureHostTest`. Expected: FAIL, unresolved `widgetSwipes`.

- [ ] **Step 3: Implement**

In `GestureHost`: compute `widgetSwipes(settings.swipeApps)`; in the layer for a destination in that set, draw `WidgetsScreen` instead of the hand-off or built-in screen (for Camera, instead of `HandOff`); in the `LaunchedEffect(state.destination)` skip `openCamera()` and `typeViewModel.open` for such a destination. Provide `LocalSwipeWidgets`. In `GestureHints.kt`, `HintEntry.name()` returns `stringResource(R.string.widgets_title)` when the destination is in `LocalSwipeWidgets`; in `RestScreen` the TalkBack action reads "Open Widgets" (string `open_widgets`). In settings, under each swipe's choices, add `Choice("Widgets", chosen = value == SWIPE_VALUE)` after the built-in choice, setting `swipeApps + (key to SWIPE_VALUE)`; `StateRow` shows "Widgets" when chosen.

- [ ] **Step 4: Run all tests and see them pass**

Run: `cd android && ./gradlew test`. Expected: PASS.

- [ ] **Step 5: Emulator checks (the whole feature)**

On `emulator-5554`, set Swipe left to Widgets. Then:
1. Swipe left: Widgets shows, empty, with "Add a widget". The hint says "Widgets".
2. Add the Clock app's widget and the Calendar app's widget; the bind dialog appears for the first, allow it.
3. Add another and refuse the bind dialog: nothing is added (`adb shell dumpsys appwidget` shows no extra id for Settle).
4. Add one with a setup screen and press Back in it: nothing is added.
5. Move up, Move down, Taller, Shorter, Remove each work; restart Settle (`adb shell am force-stop dev.oneos.launcher`, then Home): the column is the same.
6. Uninstall a widget's app (`adb uninstall` a test app with a widget, or disable it): the removed-app row shows; Remove clears it.
7. Back, Home, and a swipe right started in the side gutter all return to rest.
8. Typing `camera` in Type still finds the camera app.
9. Look at Widgets and the picker in all ten themes, at font scale 1.0 and 2.0 (extend `.work/sweep.sh` with a `widgets` shot, or take them by hand).

- [ ] **Step 6: Docs and commit**

`REQUIREMENTS.md`: G-9 changed, WG-1 to WG-6 (new section 5.x "Widgets"), widget contents exempt from TH-3. `docs/DESIGN.md`: the Widgets screen and picker, built from each theme's container, surface and lift. `docs/ARCHITECTURE.md`: the host, the repository, the bind flow, the package-visibility result from Task 3. `docs/USER-GUIDE.md`: how to turn Widgets on, add, arrange and remove, and that the camera is then found by typing `camera`. `docs/FEATURES.md`, `CHANGELOG.md` (Unreleased), and a new `docs/widgets-checklist.md` with the checks above, emulator results, and "By hand" for the phone.

```bash
git add -A && git commit -m "Widgets: any swipe can open the Widgets screen (G-9, WG-6)"
```
