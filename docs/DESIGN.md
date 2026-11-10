# OneOS: Design

OneOS has five themes. Each is a complete look, and the user picks one in settings. Gestures, screen contents, wording and behaviour are the same in all of them.

The mockups are in [`design/reference/`](../design/reference/). Those files are the source markup of design artboards. They do not run on their own, but every colour, size and spacing value in them is exact, so read them when building a screen. Translate the values into the Compose theme; do not embed the HTML.

## How a theme is defined

A theme supplies four things:

1. **Colours**, by role (table below).
2. **Type:** a display family and a text family, and the size scale.
3. **Shape:** corner radius for controls and containers, rule thickness, and whether containers are bordered, filled or bare.
4. **Three component variants:** the resting layout, the favourites layout in People, and the gesture hint.

Every other screen (Type, a person, Waiting, settings) is drawn from the first three alone. If a screen seems to need something a theme does not define, add a role to all five themes; do not special-case one.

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
| `accent`, `attention` | `#B5440F` | `#1F6B4A` | `#F4A77F` | `#E8C27A` |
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

Review these three themes on a real phone once built, since they have not been drawn in full.

## Shared rules

- **Layout:** screen side padding 16 to 32 depending on theme. Touch targets at least 48 high. Primary controls sit in the lower half of the screen.
- **Rest shows no icons, badges or counts**, in any theme.
- **App icons** are each app's real icon, shown inside the theme's icon tile shape. The letter tiles in the mockups are placeholders.
- **Faces** show the contact photo when there is one, initials otherwise.
- **Motion:** destinations follow the finger and settle in about 200 ms. A theme change cross-fades in about 200 ms. Respect the system "remove animations" setting.
- **No shadows, gradients or blur** in any theme.
- **Empty states** say what the screen is for and what to do, in one sentence.

## Screen structure (all themes)

- **Rest:** date, clock, at most one item with a primary action and "Not this", the gesture hint.
- **Type:** results directly above the input, which sits on the keyboard. Commands first, then people, then apps. With an empty input, all apps.
- **People:** title, favourites, Recents, then a search field and a dial-pad button at the bottom.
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
- Permission requests say why in one line: "To show your messages here, OneOS needs to read SMS."
