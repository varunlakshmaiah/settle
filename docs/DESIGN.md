# Settle: Design

Settle has fourteen themes. Each is a complete look, and the user picks one in settings. Gestures, screen contents, wording and behaviour are the same in all of them.

The mockups are in [`design/reference/`](../design/reference/). Those files are the source markup of design artboards. They do not run on their own, but every colour, size and spacing value in them is exact, so read them when building a screen. Translate the values into the Compose theme; do not embed the HTML.

## How a theme is defined

A theme supplies four things:

1. **Colours**, by role (table below).
2. **Type:** a display family and a text family, and the size scale.
3. **Shape:** corner radius for controls and containers, rule thickness, whether containers are bordered, filled or bare, and how its icons are drawn (line weight, round or square ends).
4. **Three component variants:** the resting layout, the favourites layout in People, and the gesture hint.

Every other screen (Type, a person, Waiting, settings) is drawn from the first three alone. If a screen seems to need something a theme does not define, add a role to every theme; do not special-case one.

### Colour roles

| Role | Use |
|---|---|
| `ground` | Screen background |
| `surface` | Inputs, received message bubbles, icon tiles, filled containers |
| `line` | Dividers and outlines |
| `ink` | Primary text and icons |
| `muted` | Secondary text. Must reach 4.5:1 on both `ground` and `surface` |
| `accent` | The one primary action on a screen, and sent message bubbles |
| `onAccent` | Text and icons on `accent` |
| `attention` | Marks something unanswered (a missed call, an unread text) |
| `figure` | Numerals that are filled in, which is the clock. The same as `ink` unless a theme prints its figures in another ink |
| `action` | Plain text actions such as "Not this" and the links at the top of Type. `muted` unless a theme marks them with colour |

A small caption that is not itself an action, such as "Enter opens", has no role of its own: it takes `accent`, or `muted` in a theme whose `action` is its `accent`.

## Themes

### Serif (default)

Reference: `R1-Rest`, `R2-Type`, `R3-People`, `R4-Person`, `R5-Waiting`. This is the only theme with every screen drawn.

Large serif type on a flat tone. No borders or cards; content sits on the ground, separated by space and hairlines. Controls are fully rounded and filled with `surface`.

The tone follows the time of day (hours in open decision 9). Settings can lock one tone.

| Role | Dawn | Day | Dusk | Night |
|---|---|---|---|---|
| `ground` | `#E6ECF2` | `#EEF1EC` | `#261F33` | `#0F1113` |
| `surface` | `#D8E0E9` | `#E1E6DE` | `#332A43` | `#1B1E21` |
| `line` | `#C3CDD9` | `#CCD3C9` | `#43395A` | `#2A2D31` |
| `ink` | `#16202B` | `#17201B` | `#F5EEF4` | `#F1EEE8` |
| `muted` | `#536276` | `#586159` | `#B9ADC4` | `#A09D96` |
| `accent`, `attention` | `#A63C0A` | `#1F6B4A` | `#F4A77F` | `#E8C27A` |
| `onAccent` | `#FFFFFF` | `#FFFFFF` | `#2A150B` | `#1A1408` |

- **Type:** Instrument Serif (regular and italic) for the clock, names, titles and the resting sentence. DM Sans 400, 500, 600 for everything else.
- **Sizes:** clock 188, screen title 60, person name 46, resting sentence 34, names in lists 30, body 16, labels 13.
- **Shape:** controls fully rounded (height 48 to 58). Message bubbles radius 22 with one corner at 6. Hairlines 1 px.
- **Rest:** date, then the time stacked as two lines (hours over minutes), then one sentence describing what is waiting, with a filled primary button and a plain text "Not this".
- **Favourites:** round faces in two staggered rows, sized by how often each person is contacted (72 to 128). A small `attention` dot on anyone unanswered.
- **Gesture hint:** one faint line of four labels with chevrons along the bottom.

### Classic

Reference: `G1-Rest`, `G3-People`, `G5-Waiting`, and `Android-Search` for Type.

Near-black with bordered cards.

| Role | Value |
|---|---|
| `ground` | `#0E0F11` |
| `surface` | `#17191C` |
| `line` | `#2A2E33` |
| `ink` | `#ECEDEE` |
| `muted` | `#A1A6AD` |
| `accent`, `attention` | `#B8F25A` |
| `onAccent` | `#0E0F11` |

- **Type:** Space Grotesk 500, 600 for the clock and titles. Inter 400, 500, 600 for text.
- **Sizes:** clock 96, screen title 32, card title 20, body 16, labels 13.
- **Shape:** containers are `surface` with a 1 px `line` border, radius 16. Buttons radius 12. Chips and faces fully round.
- **Rest:** clock and date centred, then one bordered card with an accent label, the item, a filled primary button and an outlined "Not this".
- **Favourites:** six equal round faces (88) in a three-column grid. An `attention` ring on anyone unanswered.
- **Gesture hint:** a compass, four labels around a centre. Leave out the "Hold to speak" ring shown in the mockup.

### Mono

Reference: `A1-Mono-Rest`, `A2-Mono-People`.

Pure black, monospace, square. Reads like an instrument panel.

| Role | Value |
|---|---|
| `ground` | `#000000` |
| `surface` | `#000000` (containers are outlined, not filled) |
| `line` | `#2B2B2B` |
| `ink` | `#F2F2F2` |
| `muted` | `#9A9A9A` |
| `accent` | `#F2F2F2` |
| `onAccent` | `#000000` |
| `attention` | `#FF5A36` |

- **Type:** JetBrains Mono 200 for the clock and titles, 400 and 500 for text. One family throughout.
- **Sizes:** clock 112, screen title 44, list names 24, body 18, labels 12 to 13.
- **Shape:** radius 0 everywhere. Containers are 1 px `line` outlines divided by 1 px rules. The primary button is a solid `ink` rectangle.
- **Rest:** date and week number, the clock, a 2 px bar showing how much of the day has passed, then a ruled panel with a header line ("01 waiting"), the message, and two full-width buttons side by side.
- **Favourites:** a numbered list (01 to 06), name at 24, last contact on the right. An 8 px `attention` square on anyone unanswered.
- **Gesture hint:** a four-cell outlined grid along the bottom.

### Ink

Reference: `B1-Ink-Rest`, `B2-Ink-People`.

Off-white and solid black, no colour at all. Reads like a printed page.

| Role | Value |
|---|---|
| `ground` | `#F3F3F0` |
| `surface` | `#F3F3F0` (containers are outlined, not filled) |
| `line` | `#0B0B0B`, 2 px |
| `ink` | `#0B0B0B` |
| `muted` | `#5A5A57` |
| `accent` | `#0B0B0B` |
| `onAccent` | `#F3F3F0` |
| `attention` | Inversion: solid `ink` background with `ground` text |

- **Type:** Archivo 800 for the clock, titles and names. Archivo 400 and 600 for text.
- **Sizes:** clock 124, screen title 60, headline 32, tile names 30, body 17, labels 13.
- **Shape:** radius 4. Rules and outlines are 2 px `ink`. The primary button is solid `ink`; the secondary is a 2 px outline.
- **Rest:** a date line between rules, the clock, a rule, then a "Next" label, a heavy headline, the quoted message and two buttons.
- **Favourites:** a two-column grid of outlined tiles (height 128) with the last contact at the top and the name at the bottom. Anyone unanswered is inverted.
- **Gesture hint:** one line of four labels above a rule at the bottom.

Because this theme has no accent colour, never rely on colour to show state. Use inversion, weight or an outline.

### Blocks

Reference: `C1-Blocks-Rest`, `C2-Blocks-People`.

Deep navy with large rounded slabs of flat colour.

| Role | Value |
|---|---|
| `ground` | `#12162B` |
| `surface` | `#1E2445` |
| `line` | `#2B3260` |
| `ink` | `#FFFFFF` |
| `muted` | `#B4B9D6` |
| `accent`, `attention` | `#FFD23F` |
| `onAccent` | `#1F1700` |

This theme also has a slab palette, used for tiles and for the gesture hint. Each slab has its own text colour:

| Slab | Fill | Text |
|---|---|---|
| Sun | `#FFD23F` | `#1F1700` |
| Coral | `#FF7A66` | `#2B0A05` |
| Mint | `#86E3B5` | `#06281A` |
| Lilac | `#B9A7FF` | `#1A1040` |

- **Type:** Bricolage Grotesque 700 for the clock, titles and names; 400 and 600 for text.
- **Sizes:** clock 116, screen title 52, headline 32, tile names 30, body 17, labels 14.
- **Shape:** slabs radius 36 to 40. Buttons and inputs fully rounded (height 52 to 60). No borders.
- **Rest:** three stacked slabs with 12 px gaps: a `surface` slab with the date and clock, a Sun slab with what is waiting and its buttons, then four small tiles.
- **Favourites:** a two-column grid of slabs (height 148). Unanswered people take Sun or Coral with a small dark label ("New text", "Missed call"); recent contacts take Mint and Lilac; the rest are `surface`.
- **Gesture hint:** four tiles (Coral, Lilac, Mint, `surface`), each with a chevron and a label.

Slab colours carry no meaning on their own. The label always says what the state is.

### Ticket

Reference: none. There is no mockup. The decision sketch is `.impeccable/mocks/decision/challenger-ticket.html`, a working file that is not committed.

White coupon stock printed in one navy, with square corners, ruled boxes and dashed perforations. For bright daylight.

| Role | Value |
|---|---|
| `ground` | `#FFFFFF` |
| `surface` | `#FFFFFF` (containers are outlined, not filled) |
| `line` | `#14235A`, 1.5 px |
| `ink` | `#14235A` |
| `muted` | `#4F5A8A` |
| `accent` | `#14235A` |
| `onAccent` | `#FFFFFF` |
| `attention` | `#C8102E` |
| `figure` | `#4B3B8F` |

- **Type:** Archivo at three-quarter width (the Ink font file, width axis at 75): 700 for titles, names, headlines and buttons, 500 for text and labels. Courier Prime Bold for the clock only.
- **Sizes:** clock 108, screen title 48, person name 36, headline 29, names in lists 21, body 18, labels 15, buttons 17. Body and labels are larger than in the first five themes as built (body 16 to 17, labels 12 to 14).
- **Shape:** radius 0 everywhere, faces and icon tiles included. Containers are 1.5 px `line` outlines. A perforation is a dashed `line` rule of the same thickness, 6 on and 5 off. The primary button is a solid navy rectangle; the secondary is outlined. Screen side padding 22.
- **Rest:** a solid navy tab with the weekday on the left and the date on the right, then a ruled box with the clock on one line in `figure`, then the one item as a coupon. The coupon is an outlined box with a perforation 14 from its left edge, a stamp at the top right, the headline, the quoted message, a filled primary button and an outlined "Not this". The stamp is the item's label in a 2 px outline, tilted 5 degrees, in `attention` when a person is waiting and in `muted` otherwise.
- **Favourites:** a two-column grid of outlined stubs (height 76 or more, 12 px gaps), each with a perforation 10 from its left edge and the name at 21. Anyone unanswered has an 8 px `attention` square and "New text" or "Missed call" in `attention` under the name.
- **Gesture hint:** one outlined strip of four stubs divided by perforations, each a chevron over a label in `ink`.
- **Motion:** one authored motion. On "Not this" the part of the coupon to the right of the perforation slides away to the right and fades in 260 ms, and the next settles in with a 180 ms fade. The stub and the perforation stay put. It ends at once when the system has animations removed.

Red is the only second colour for state, and it never stands alone. The stamp and the stub labels say in words what is waiting.

### Plain

Reference: none. There is no mockup. The decision sketch is `.impeccable/mocks/decision/canon.html`, a working file that is not committed.

Black on white in the phone's own typeface with one blue, to sit alongside stock Android. For bright daylight.

| Role | Value |
|---|---|
| `ground` | `#FFFFFF` |
| `surface` | `#F0F4F9` |
| `line` | `#C4C7C5` (dividers only; nothing is outlined) |
| `ink` | `#000000` |
| `muted` | `#3C3C3C` |
| `accent`, `action` | `#0B57D0` |
| `onAccent` | `#FFFFFF` |
| `attention` | `#B3261E` |

- **Type:** the phone's own sans; no font is bundled for this theme. 700 for the clock, 500 for titles, names, headlines, labels and buttons, 400 for text.
- **Sizes:** clock 112, screen title 45, person name 32, headline 28, names in lists 20, body 17, labels 14, buttons 16. Body is as large as the largest of the first five themes as built (Ink and Blocks at 17) and darker, with `muted` close to black.
- **Shape:** buttons fully rounded. Containers and inputs are filled with `surface`, radius 28, no border. Message bubbles radius 20, icon tiles radius 12, faces round. Hairlines 1 px. Screen side padding 24.
- **Rest:** the date, then the clock on one line, left-aligned, then the item: its label, the headline, the quoted message, a filled blue button and a plain blue "Not this". When a person is waiting the label is in `attention` with a dot beside it.
- **Favourites:** round faces (68) four to a row, with the first name below. A small `attention` dot on anyone unanswered.
- **Gesture hint:** the same line as Serif: four labels with chevrons along the bottom, in `muted`.

Blue means "tap here" in this theme. Because text actions already take the blue, captions that are not actions stay `muted`.

### Garden

Reference: none. Added on 2026-11-15 (TH-11) for people who find the other themes cold.

Warm cream, sage and terracotta, with a soft serif and rounded filled cards.

| Role | Value |
|---|---|
| `ground` | `#F4EFE4` |
| `surface` | `#E9E1CF` |
| `line` | `#D3C7AE` |
| `ink` | `#2B2A22` |
| `muted` | `#5C5646` |
| `accent` | `#3D6B4F` |
| `onAccent` | `#FFFFFF` |
| `attention` | `#A4432A` |

- **Type:** Fraunces throughout: 400 for the clock and text, 500 for titles, names, headlines and list names, 600 for labels and buttons.
- **Sizes:** clock 104, screen title 44, person name 36, headline 28, names in lists 21, body 17, labels 14, buttons 16.
- **Shape:** buttons fully rounded. Containers and inputs filled with `surface`, radius 24, with a soft shadow (lift 2). Bubbles radius 20, icon tiles 14, faces round. Hairlines 1 px. Screen side padding 24.
- **Rest:** Classic's layout: the clock and date centred, then the one item in a filled card.
- **Favourites:** Classic's grid of equal round faces, three to a row.
- **Gesture hint:** the line, as in Serif.

### Clear

Reference: none. Added on 2026-11-15 (TH-11) for older eyes, low vision and first-time smartphone users.

The easiest theme to read: the largest type of any theme, black on warm white, one deep blue, and dark outlines.

| Role | Value |
|---|---|
| `ground` | `#FFFDF8` |
| `surface` | `#F1EDE4` |
| `line` | `#6B6B6B`, 2 px |
| `ink` | `#000000` |
| `muted` | `#2E2E2E` |
| `accent`, `action` | `#0A3D91` |
| `onAccent` | `#FFFFFF` |
| `attention` | `#A0001C` |

- **Type:** Atkinson Hyperlegible Next, made by the Braille Institute for legibility: 700 for the clock, titles, names, list names, labels and buttons, 400 for text.
- **Sizes:** clock 120, screen title 44, person name 38, headline 32, names in lists 26, body 22, labels 18, buttons 22. The largest body text and labels of any theme.
- **Shape:** buttons and containers radius 16, inputs 12. Containers are outlined with a 2 px `line` border. Faces round. Screen side padding 20.
- **Rest:** Plain's layout: the date, the clock on one line, then the item.
- **Favourites:** Classic's grid of equal round faces, three to a row, with the first name below. Its wide cells keep the largest names whole at the largest font size.
- **Gesture hint:** Ink's ruled line of four labels.
- **Attention:** a ring around the face, larger than a dot.

Blue means "tap here", as in Plain, so captions that are not actions stay `muted`.

### Bloom

Reference: none. Added on 2026-11-15 (TH-11) for anyone who likes something cheerful and gentle.

Blocks made light: soft pastel slabs on blush, with round friendly letters.

| Role | Value |
|---|---|
| `ground` | `#FFF6F1` |
| `surface` | `#FBE4EA` |
| `line` | `#EFC9D3` |
| `ink` | `#3B1F3F` |
| `muted` | `#6B4870` |
| `accent`, `attention` | `#9C2F64` |
| `onAccent` | `#FFFFFF` |

| Slab | Fill | Text |
|---|---|---|
| Peach | `#FFC9AE` | `#4A1A06` |
| Lavender | `#DCCBFF` | `#2B1652` |
| Mint | `#BEEBD2` | `#0D3B26` |
| Butter | `#FFE9A3` | `#3E2E00` |

- **Type:** Nunito: 800 for the clock, titles, names and headlines, 700 for list names, labels and buttons, 400 for text.
- **Sizes:** clock 112, screen title 48, person name 38, headline 30, names in lists 20, body 17, labels 14, buttons 16.
- **Shape:** slabs radius 32, buttons fully rounded, inputs 28, bubbles 24. No lines. Screen side padding 16.
- **Rest, favourites and gesture hint:** Blocks' slabs. The item sits on a berry `accent` slab; a missed call takes Peach and a text Butter in favourites, each with its label.

### Wallpaper colours

Reference: none. Added on 2026-11-26 (TH-14) for anyone who wants Settle to match the rest of the phone.

Plain in every way but colour. The colours are Android's own palettes from the wallpaper (Android 12 and later), read as `android.R.color.system_*`, and change with it. Android gives each shade the same lightness whatever its hue, so the pairs below keep 4.5:1 for any wallpaper. Before Android 12 it is Plain's colours. `ui/theme/Colours.kt`.

| Role | Light | Dark |
|---|---|---|
| `ground` | neutral1 10 | neutral1 900 |
| `surface` | neutral2 50 | neutral1 800 |
| `line` | neutral2 200 | neutral2 600 |
| `ink` | neutral1 900 | neutral1 50 |
| `muted` | neutral2 700 | neutral2 200 |
| `accent`, `action` | accent1 600 | accent1 200 |
| `onAccent` | accent1 0 | accent1 800 |
| `attention` | `#B3261E` | `#F2B8B5` |

It follows Android's dark theme by itself; a second theme for dark (TH-12) still wins when chosen.

Slab colours carry no meaning on their own, as in Blocks. The label always says what the state is.


### Schematic

Added on 2026-12-02 (TH-15).

Reference: `S1-Schematic-Rest`, `S2-Schematic-Type`, `S3-Schematic-People`, `S4-Schematic-Waiting`.

A futuristic technical drawing rather than a neon interface: warm ivory ground,
cobalt registration marks, coordinate rails, bracketed panels and indexed rows.
It is deliberately lighter and more editorial than Settle's dark themes. Like every
other theme, Schematic uses no gradients, blur or shadows.

| Role | Value |
|---|---|
| `ground` | `#F4F1E9` |
| `surface` | `#E8E4D9` |
| `line` | `#9BA4AA` |
| `ink`, `figure` | `#17212B` |
| `muted` | `#556069` |
| `accent`, `action` | `#2457FF` |
| `onAccent` | `#FFFFFF` |
| `attention` | `#B3321F` |

- **Type:** Space Grotesk for the clock, titles and names; Inter for text; JetBrains Mono for labels, coordinates and metadata.
- **Sizes:** clock 102, screen title 42, person name 30, headline 30, names in lists 18, body 17, labels 10 to 11.
- **Shape:** containers are `surface` with a 1 px `line` border, radius 0. Primary buttons are solid `accent`, radius 0. Faces are circular with a crosshair registration mark. Icons use 1.8 px strokes with square ends.
- **Rest:** a vertical coordinate rail, a split clock (`18 / 42`), then one bracketed panel with a cobalt primary action and an underlined "Not this".
- **Favourites:** four circular "docking ports" with crosshair marks; attention uses the `attention` colour and words.
- **Gesture hint:** four ruled cells labelled `W / CAMERA`, `N / TYPE`, `S / WAITING`, `E / PEOPLE`.
- **Motion:** the coordinate rail settles with the same destination transition as the other themes; no extra animation is added.

### Slate

Added on 2026-12-04 (TH-16). No mockup: the theme file `Slate.kt` is the reference.

Matte warm-stone paper with crisp rules and slate ink, for long reading with little glare.

| Role | Value |
|---|---|
| `ground` | `#EAE7DF` |
| `surface` | `#DCD8CE` |
| `line` | `#B5AFA2` |
| `ink` | `#1C1C1A` |
| `muted` | `#4B4A45` |
| `accent`, `action` | `#2B3A42` |
| `onAccent` | `#FFFFFF` |
| `attention` | `#9E2A2B` |

- **Type:** Android's sans serif. Clock 108 with tabular figures, title 42, name 32, headline 26, item 20, body 17, label 14, button 16.
- **Shape:** 4 dp corners on controls, containers, fields, tiles and faces; 6 dp on bubbles. Bordered containers, 1 dp rules, no lift. Attention is a dot; emphasis is large type.
- **Variants:** centred card on rest, favourites as a numbered list, gesture hint as a ruled line.

### Signal

Added on 2026-12-04 (TH-17). No mockup: the theme file `Signal.kt` is the reference.

True black for OLED screens with warm amber text, for night and for a phone in a car mount.

| Role | Value |
|---|---|
| `ground` | `#000000` |
| `surface` | `#12120E` |
| `line` | `#3D3418` |
| `ink`, `accent`, `action` | `#FFB000` |
| `muted` | `#C48800` |
| `onAccent` | `#000000` |
| `attention` | `#FF6B4A` |

- **Type:** Android's monospace. Clock 96 with tabular figures, title 36, name 28, headline 22, item 18, body 16, label 13, button 15.
- **Shape:** 8 dp corners throughout, bordered containers, 1 dp rules, no lift, 2 px icon strokes. Attention is a dot; emphasis fills with the accent.
- **Variants:** panel on rest, favourites as tiles, gesture hint as a grid.

## Screens not drawn for every theme

Type, a person and Waiting are drawn only for Serif and partly for Classic. For Mono, Ink and Blocks, build them from the theme's colours, type and shape, following the Serif screens for structure:

| Element | Serif | Mono | Ink | Blocks |
|---|---|---|---|---|
| Section divider | 1 px hairline | 1 px rule | 2 px rule | 12 px gap, no line |
| Input | Filled pill | Outlined box with `>` prompt | 2 px outlined box | Filled pill |
| Sent bubble | `accent`, radius 22 | Outlined, right-aligned, radius 0 | Solid `ink`, radius 4 | Sun slab, radius 24 |
| Received bubble | `surface`, radius 22 | Outlined, left-aligned, radius 0 | 2 px outline, radius 4 | `surface`, radius 24 |
| App icon tile | Rounded square | Square outline | Square outline | Rounded square |
| Top result in Type | Largest type on screen | Inverted row | Inverted row | Sun slab |

Ticket and Plain are not drawn for these screens either: Ticket uses outlined square containers with a 1.5 px rule as the divider, a solid navy sent bubble and an inverted navy row for the top result, and Plain uses filled rounded containers with a 1 px hairline as the divider, a blue sent bubble and large type for the top result.

Garden, Clear and Bloom are not drawn either. Garden and Bloom follow Classic and Blocks for these screens in their own colours; Clear follows Plain, with outlined containers and 2 px dividers.

Review these three themes on a real phone once built, since they have not been drawn in full.

## Depth and affordance (TH-9)

Added on 2026-11-11, after the owner found the screens flat and the actions hard to tell from text. It changes no layout. It is one rule applied through the shared controls, and each theme answers it in its own material.

| What | How it shows |
|---|---|
| Primary button | The accent fill, raised by the theme's `lift` |
| Secondary button | `surface`, raised |
| Card, tile, face, message, the hold menu | Raised |
| Text field | Never raised. It is something to fill, not to press |
| Text action ("Not this", "Edit contact", the links in Type) | Underlined |
| A row that opens something | A small arrow at its end |

`lift` is one value per theme in `OneShape`, drawn as a soft shadow with an offset.

| Theme | `lift` | What "raised" looks like |
|---|---|---|
| Serif | 3 dp | Shadow by day; at dusk and night, where a shadow does not show, a faintly lit edge |
| Classic | 4 dp | Dark ground: the outline is lit in `muted` |
| Blocks | 6 dp | Dark ground: a faintly lit edge |
| Ticket | 4 dp | Shadow under the outlined box, as a ticket lying on a table |
| Plain | 3 dp | Shadow under the tonal pill |
| Mono | none | A terminal has no shadows. The outline is half as heavy again, and in `ink` |
| Ink | none | Paper has no shadows. The same heavier outline |

Fields keep the ordinary outline or fill, so in the outlined themes a button and a field no longer look the same.

## Wallpaper (TH-10)

Off by default. When on, Android draws the phone's wallpaper behind the window and the resting screen covers it with the theme's `ground` at 60 per cent, so the theme still tints it. No other screen lets it through. The clock, card and hint are drawn as before; nothing is restyled for a picture. Contrast over an arbitrary picture cannot be promised, and the setting says so.

## Wider than tall (N-11)

One resting layout for all ten themes, `WideRest`, drawn from each theme's own colours, type, shape and hint: the date and the clock in one half, the item (in the theme's container, or bare in Serif) over the hint in the other. People is two halves from 720 dp. Every other screen keeps a phone's width, 600 dp, in the middle.

## Icons (TH-13)

Added on 2026-11-25 at the owner's request. A row or a button that does something carries an icon beside its words, so it is found at a glance. The words always stay.

- **Where:** every row in Type that is not an app (apps keep their own icon, in the same tile, so a mixed list has one left edge); every hold menu row; the buttons on a person, in Waiting and in settings; the quiet line of a row in Recents; headings in Waiting (an app's own icon, or a bell) and in settings; the search field.
- **Where not:** the resting screen, which keeps only the arrows of its hint (R-5). "Not this", "Clear all" and the swipe-left buttons, which are words alone. A label is never replaced by an icon.
- **Colour:** `ink` in a row or a menu, the label's own colour in a button, `muted` in a heading. Never a colour of its own, and never the only sign of a state.
- **Size:** a quarter taller than the text beside it, growing with it to 28 dp. In a tile, just over half of the tile. In very large text (over 1.3) a row that holds two things side by side drops its icon and keeps its words.
- **Line:** each theme draws the set its own way, through `shape.icon`.

| Theme | Weight on the 24 grid | Ends and corners |
|---|---|---|
| Serif | 1.6 | Round |
| Classic, Garden | 1.8 | Round |
| Plain | 2.0 | Round |
| Blocks | 2.5 | Round |
| Clear, Bloom | 2.4 | Round |
| Mono | 1.5 | Square |
| Ticket | 2.1 | Square |
| Ink | 2.6 | Square |

Looked at in all ten themes at normal size and at font scale 2.0 on 2026-11-25.

## Widgets screen (WG-1 to WG-6)

Built from each theme's parts, like the screens above; there is no mockup.

- **Screen:** the title in `title`, then the widgets one under another with 16 dp between them, then "Add a widget" as the primary button. Side padding is the theme's `screenPadding`, and that gutter stays empty (WG-6).
- **Each widget:** a card in the theme's `container` shape, `surface` fill or outline and `lift`, clipped to its shape. The widget fills the top at its own height; under it, a 48 dp strip with the widget's name in `label`, `muted`, and a row arrow. A hold anywhere on the card, or a tap on the strip, opens the hold menu.
- **Inside the card** the widget draws itself, in its own app's colours and type. This is the one exemption from TH-3.
- **Picker:** a back row titled "Choose a widget" (it wraps to two lines rather than being cut, N-5), then each app's name as a `label` heading, then a row per widget: Android's preview picture scaled to 88 dp at most, the name in `item`, and an arrow.
- Looked at in all ten themes on 2026-11-15, and in Clear at font scale 2.0.

## Shared rules

- **Layout:** screen side padding 16 to 32 depending on theme. Touch targets at least 48 high. Primary controls sit in the lower half of the screen.
- **Rest shows no icons, badges or counts**, in any theme.
- **Settle's icons** (TH-13) are one set of line drawings on a 24 unit grid, from Lucide 1.66.0 (ISC). See "Icons" below.
- **App icons** are each app's real icon, shown inside the theme's icon tile shape. The letter tiles in the mockups are placeholders.
- **Faces** show the contact photo when there is one, initials otherwise.
- **Motion:** destinations follow the finger and settle in about 200 ms. A theme change cross-fades in about 200 ms. Respect the system "remove animations" setting.
- **No shadows, gradients or blur** in any theme.
- **Empty states** say what the screen is for and what to do, in one sentence.

## Screen structure (all themes)

- **Rest:** date, clock, at most one item with a primary action and "Not this", the gesture hint.
- **Type:** the input at the top of the screen, results directly under it. Commands first, then people, then apps. With an empty input, all apps.
- **People:** title, then a search field and a dial-pad button, then favourites and Recents.
- **A person:** name and a Call button at the top; one timeline of texts and calls, newest at the bottom, calls as small centred lines; a reply field at the bottom.
- **Waiting:** title and "Clear all"; people first, each with their message or missed call and one action; then other notifications grouped by app; torch and volume at the bottom.
- **Camera:** not a screen. As the finger drags left, a camera icon and the word "Camera" slide in on `ground`. When the drag commits, the phone's camera app opens.

## Not in prototype 1

These mockups show later features. Keep them as reference for where the design is heading.

- `G4-Capture.dc.html`: a built-in camera.
- `G2-Listen.dc.html`: voice.
- `G6-Session.dc.html`: timed sessions.
- `Android-Home.dc.html`, `Android-Work.dc.html`, `Main.dc.html`: the earlier panel-based design with the intent bar and AI router.

## Writing

The same in every theme.

- Plain, short sentences. Sentence case everywhere.
- Name the real thing: "Call Priya", not "Confirm".
- Errors say what went wrong and what the user can do next.
- Permission requests say why in one line: "To show your messages here, Settle needs to read SMS."
