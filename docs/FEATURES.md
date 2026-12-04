# Settle feature list

Every feature built in prototype 1, one line each, with its requirement ID. `REQUIREMENTS.md` has the exact wording and `docs/USER-GUIDE.md` explains how to use each one.

Status for all of them: built and tried on the emulator with made-up data. None has passed its hand checks on the real phone yet (see the checklists in `docs/`).

## Launcher basics

| ID | Feature |
|---|---|
| L-1, L-2 | Registers as a home app and offers to become the default with Android's own dialog |
| L-3, L-4 | Home always returns to rest; Back returns from any screen and does nothing on rest |
| L-5 | Escape route: a hold on rest, settings and the crash screen all open Android's home-app and system settings |
| L-6 | Each permission asked for only when its screen first needs it, with a reason; every screen still works when refused |
| N-6 | Crash recovery: after repeated crashes, a plain screen with "Try Settle again" and the escape links |

## Resting screen

| ID | Feature |
|---|---|
| R-1 | Large clock and the date |
| R-2, R-3 | One card with the single most relevant item: missed call, unread text, low battery, event within two hours, alarm within twelve hours. One action and "Not this" |
| R-4 | Gesture hint naming the four swipes, in the theme's style; can be hidden |
| R-5 | No app icons, badges or counts |
| R-11 | Chat messages from people you choose on the card, "Open in <app>" |
| R-12 | A reminder to call or text someone ("remind me to call mum at 6") on the card with "Call Mum" or "Text Mum" |
| R-13 | "Reply later" on a text keeps it on the card until you reply |
| R-10 | Double tap to turn the screen off |
| R-9 | Tap the clock for alarms, the date for today's events |
| R-7 | A contact's birthday today on the card |
| R-8, D-3 | "Join the meeting" on the card and in event lists; an event's place on the map |
| R-6 | Low battery (15% or less, not charging) on the card |
| TH-10 | Optional phone wallpaper behind rest, under a veil of the theme's colour |

## Gestures

| ID | Feature |
|---|---|
| G-1 to G-4 | Swipe up: Type. Right: People. Down: Waiting. Left: the phone's camera app |
| G-5, G-6 | Reverse swipe, Back or Home returns; screens follow the finger and respect "Remove animations" |
| G-7 | A short tick when a swipe commits |
| G-8 | Hold menus on rest, people, apps, notifications and messages; a hold never calls, sends or dismisses by itself |
| G-9 | Any of the four swipes can open an app of your choice, or the Widgets page, instead |
| G-10 | Swipe a row right for icon buttons (call, text, app info, copy …), left for more in words; the swipe never acts by itself |

## Widgets

| ID | Feature |
|---|---|
| WG-1, WG-4 | A page of widgets from other apps, one under another; an empty page says what it is for |
| WG-2 | Settle's own widget list with previews; cancelling leaves nothing behind |
| WG-3 | Move up, Move down, Taller, Shorter, Remove from the strip under each widget |
| WG-5, WG-6 | Remembered across restarts; a removed app's widget says so; Back, Home and the swipe always leave |

## Type: search

| ID | Feature |
|---|---|
| T-1 to T-6 | Field at the top with the keyboard up; apps, people and commands, typo-tolerant; Enter runs the top result; empty field lists all apps A to Z |
| T-2 | When people and apps both match, people fill the top half and apps the bottom half |
| T-8 | Choosing a person opens them in People |
| T-9 | Learns: often-opened apps rank first and show under "Often opened" |
| T-10 | Hold an app: Open, App info, Uninstall |
| T-15 | A hardware keyboard on rest starts a search |
| T-16 | `help` lists the commands |
| T-17 | Initials: `gm` finds Google Maps |
| T-18 | Search inside an app: `yt cats` |
| T-19 | The best app's own shortcuts under it ("Compose" in Gmail) |
| T-20 | People you call and text most rank first among equal matches |
| T-29 | Short words: make a word always open an app |
| T-34 | A person on top gets "Call <name>" and "Text <name>" rows |
| T-35 | Last five searches when the field is empty, kept in memory only; hold or swipe to remove one or clear all |
| T-36 | A letter strip beside the A to Z list jumps to a letter |
| T-38 | Typed digits find the people whose number contains them |
| T-39 | When nothing matches: search the web or the app store, by tap only |
| T-42 | "Just installed" apps show first for a day |
| T-45 | Pause before opening an app |
| T-49 | How often an app was opened today |
| T-44 | `call` offers each of a person's numbers |
| T-43 | Hide an app from the list; its name still finds it |

## Type: answers and commands

| ID | Feature |
|---|---|
| T-7, K-1 to K-5 | `timer 10`, `timer 1h30`, `alarm 6:30` set silently in the clock app; `alarms` opens the list |
| T-37 | `alarm in 20 min`, `alarm 6:30 weekdays gym` |
| T-40 | `tomorrow` and `agenda` (seven days) |
| T-47 | Requests in plain words, understood on the phone |
| T-48 | Speak into Type, on the phone's own recogniser |
| T-46 | `coin`, `dice`, `pick`, `password`, `note`, `sqrt`, more settings words |
| TH-7 | A theme's name switches to it |
| T-33 | Labelled timers and alarms, `stopwatch`, `event lunch fri 1pm` |
| T-7 | `call <name>`, `text <name>`, `torch` |
| C-4 | `photos` opens the gallery |
| D-1, D-2 | `today` lists today's events; the next event goes on the card |
| T-11 | Sums: `12*7`, `240*15%`; tap to copy |
| T-22, T-41 | Units: length, weight, volume, speed, area, data, time, temperature, pressure, energy, power, angle, frequency, fuel use |
| T-23, T-41 | Dates: `days until 25 dec`, `today + 90 days`, `week 46`, `age 12 mar 1990` |
| T-24 | Time zones: `time in tokyo`, `9pm london in delhi` |
| T-25 | Percentages and tips |
| T-26 | Hex, binary, octal, Roman numerals, words |
| T-27 | Emoji by name: `:fire` |
| T-21 | A typed number offers Copy, Call, Text (Enter copies) |
| T-12, T-31 | Settings words (`wifi`, `battery` …), quick panels, `dnd`, `rotate`, `brightness 30` |
| T-32 | Media keys (`play`, `pause`, `next`) and `play <song>` |
| T-13 | `search <words>` and `map <place>` hand off to the browser and maps app |
| T-14 | `youtube 20`: open an app with a timer |
| T-28 | Quick links with `{query}`, set in settings |
| T-30 | Snippets: saved texts copied by name |

## People

| ID | Feature |
|---|---|
| P-1 | Up to six favourites, laid out by the theme, marked when someone is waiting |
| P-7 | Recents across calls and texts |
| P-2, P-4 | A person's texts and calls in one timeline |
| P-3 | Calls from a button that names the person, through Android's in-call screen |
| P-5, P-6 | Read and send SMS, long texts split, failures shown, new texts appear live |
| P-8, P-13 | Dial pad with an editable number, paste, and contact suggestions after three digits |
| P-9 | Contact search at the top |
| P-10, P-12 | Contact photos; edit or add a contact in the phone's editor |
| P-14 | Choose which number to use for a person |
| P-16 | Declined calls say so; blocked calls are not shown |
| P-17 | Half-written texts are kept, in memory only |
| P-18 | The dial pad finds names by the letters on its keys |
| P-19 | Search inside texts |
| P-22 | Share text to a person, as a draft |
| P-23 | A contact's email, address and birthday |
| P-11, P-24 | Choose the SIM for a person |
| P-32 | Codes, links and numbers in a text, from a hold; forward |
| P-33 to P-35 | Services apart, a mark for what is new, a page for any number |
| T-50 to T-54 | Web apps and shortcuts in Type; work apps named; battery level; Hindi names in English letters |
| W-19 | Clear one app's notifications, or open their settings |
| P-43 | Send a picture, as the default SMS app |
| P-36 to P-41 | One call on the other SIM; the phone's own dialler for emergencies and codes; earlier texts; delete a conversation; block; quieter offers |
| P-25 to P-31 | Settle as the default SMS app (off until chosen): saves and announces texts, picture messages, read state, deleting, links |
| P-21 | Choose favourites in Settle |
| P-20 | "Open in" a chat app that knows the contact |
| P-11, P-15 | Dual SIM: every call control names the SIM |

## Waiting

| ID | Feature |
|---|---|
| W-1, W-3 | Notifications from all apps, grouped by app; tap to open |
| W-2 | People first: missed calls with Call back, unread texts with an inline reply |
| W-4 | Swipe left to dismiss, "Clear all" with a confirmation |
| W-5 | What is playing, with Previous, Pause or Play, Next |
| W-6 | Torch and volume |
| W-8 | One-time codes get a "Copy" button |
| W-9 | Reply to chat apps' notifications |
| W-10 | Held notifications, delivered at set times; calls, messages and alarms never held |
| W-11 | Undo a dismissal for six seconds |
| W-12 | Put a notification off: an hour, this evening, tomorrow morning |
| W-13 | Show all of a long notification |
| W-14 | An app's own buttons, never one that calls |
| W-7 | Brightness slider |
| W-16 | Quiet hours |
| W-17 | People who are never held |
| W-18 | Recently dismissed, in memory only |
| W-15 | Apps that are never held |

## Camera

| ID | Feature |
|---|---|
| C-1 to C-3 | Left swipe opens the phone's own camera, with a message if there is none |

## Themes and settings

| ID | Feature |
|---|---|
| TH-1, TH-2, TH-15 | Twelve themes: Serif, Classic, Mono, Ink, Blocks, Ticket, Plain, Garden, Clear, Bloom, Wallpaper colours, Schematic; switch at once from settings |
| TH-13 | Line icons beside the words of rows, menus and buttons, drawn in each theme's own line; none on the resting screen |
| TH-12 | A second theme while Android's dark theme is on |
| N-10 | English and Hindi |
| N-11 | Turns with the phone; People in two halves on a wide screen |
| N-9 | Work and Evening profiles |
| N-8 | Save settings to a file and read them back |
| TH-14 | Wallpaper colours: Plain in the wallpaper's colours, light or dark |
| TH-11 | Garden (warm), Clear (largest text, for older eyes) and Bloom (soft pastels) |
| TH-4 | Serif changes tone with the time of day, or locks to one |
| TH-5, TH-9 | Contrast at least 4.5:1 everywhere; pressable things look pressable |
| TH-8 | Ticket and Plain made for direct sunlight |
| 5.10, U-1 | Settings: theme, tone, hint, swipes, wallpaper, held notifications, short words, quick links, snippets, permissions, home app, About and Check for updates |

## Safety and privacy

| Rule | Feature |
|---|---|
| 1 | No internet permission. Nothing leaves the phone |
| 2 | Calls and texts only from a tap on a button naming the action and the person |
| 3 | Contacts, messages, calls and notifications are never logged or written to disk |
| 4 | Permissions asked for one at a time, where needed |
| N-5 | 48 dp touch targets, TalkBack labels and headings, large font sizes |
