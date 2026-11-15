# Settle

A calm Android launcher. The home screen shows a clock and one card. Four swipes reach everything a phone does by default:

| Swipe | Opens |
|---|---|
| Up | Type: search apps and contacts, run commands like `timer 10` |
| Right | People: calls, SMS and contacts, together per person |
| Left | The phone's own camera app |
| Down | Waiting: missed calls, unread texts, notifications |

People, Waiting and Type are built into the launcher. The camera and the clock stay with the phone's own apps.

Ten themes to choose from: Serif (the default, which shifts tone with the time of day), Classic, Mono, Ink and Blocks, Ticket and Plain for bright daylight, Garden for warmth, Clear for the largest text, and Bloom for soft pastels.

No AI, no accounts, no internet permission. Everything stays on the phone.

## Status

Milestone M0 (project skeleton) is done. Milestone M1 (rest and type) is built and runs on a real phone: the Serif theme, the resting screen, the four swipes, and app search. Milestone M2 (people) is built and installed: calls, SMS, contacts, the dial pad, and contacts in search. Milestone M3 (waiting) is built and installed too: notifications, people waiting on an answer, and the resting card. Milestone M4 (commands, clock, calendar) is built and installed as well: typed commands such as `timer 10`, `alarm 6:30` and `today`, and the next event and alarm on the resting card. M2, M3 and M4 have been tested on an emulator with made-up data only. Milestone M5 (themes and polish) is built and installed too: the settings screen, all five themes, contact photos, media controls and crash recovery.

Every milestone of prototype 1 is now built. M2 to M5 have been tested on an emulator with made-up data only. What is left is the hand checks in the five checklists under [docs/](docs/), on the phone, and fixing what they find.

## Documents

| File | What it covers |
|---|---|
| [docs/USER-GUIDE.md](docs/USER-GUIDE.md) | Every feature and how to use it |
| [REQUIREMENTS.md](REQUIREMENTS.md) | What to build, priorities, safety rules, milestones, open decisions, what comes later |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, navigation, phone and SMS approach, permissions |
| [PRODUCT.md](PRODUCT.md) | A short record of product truth, read by the design tooling |
| [docs/DESIGN.md](docs/DESIGN.md) | The ten themes: colours, type, shape, layouts, and which mockups belong to each |
| [design/reference/](design/reference/) | Source markup of the UI mockups |
| [CLAUDE.md](CLAUDE.md) | Working instructions for Claude Code |

## Getting started with Claude Code

Open a terminal in this folder and start Claude Code. A good first prompt:

> Read REQUIREMENTS.md and docs/ARCHITECTURE.md, check that this machine has what M0 needs, then build milestone M0.

## What you need on this machine

- Android Studio or the Android command-line tools, with an SDK installed
- A JDK supported by the current Android Gradle plugin
- An Android phone with USB debugging on. Calls and SMS need a real phone, not an emulator.
