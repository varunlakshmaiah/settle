# Product

<!-- impeccable:product-schema 1 -->

Product truth for design work. `REQUIREMENTS.md` remains the source of truth for what to build and in what order; this file is the short record the design tooling reads. If the two disagree, `REQUIREMENTS.md` wins and this file is corrected.

## Platform

android

## Users

The owner first, as a daily launcher on their own phone (a test phone, Android 16). Other people who want a calmer phone come later, so choices should hold up beyond one person's habits.

The phone is used outdoors as well as indoors. Confirmed situations in bright light:

- walking or commuting, phone in one hand, a glance at the time or who is waiting
- riding or driving, phone on a mount in direct sun, read at arm's length in a second or two
- sitting outside or by a window, reading a thread, replying, searching for an app

## Product Purpose

Settle is a calmer way to use a phone. It replaces the home screen with a clock and at most one thing that needs the user, and puts everything a phone does by default within one or two steps through a fixed set of gestures. Success is using it as the daily launcher without missing the old one.

## Positioning

A launcher with no app grid, no badges and no counts, where calls, texts and notifications are handled inside the launcher, per person. The camera and the clock are handed to the phone's own apps on purpose.

## Operating Context

- Four swipes from the resting screen: up to Type (search and typed commands), right to People (calls, SMS, contacts), down to Waiting (notifications), left to the phone's camera app.
- One activity, native Kotlin and Jetpack Compose. No web layer.
- Sideloaded personal build, not on the Play Store.
- The stock Phone, Messages, Camera and Clock apps stay installed as the fallback.

## Capabilities and Constraints

- No internet permission. Fonts and all assets are bundled, and each font's licence must allow bundling.
- A call is placed or an SMS sent only from a tap on a control labelled with the action and the person.
- The resting screen shows no app icons, badges or counts.
- Rows and buttons that act carry a line icon beside their words, from one set drawn in each theme's own line. The words always stay, and the resting screen has none.
- Every theme supplies colours, type, shape, and a variant for three components: the resting layout, the favourites layout, and the gesture hint. A theme may change how something looks, never what a screen contains or what a gesture does.
- All appearance comes from `OneTheme`. Screen code holds no literal colour, font, text size or corner shape. The project does not use Material theming for colours or type.
- Text contrast of at least 4.5:1 and touch targets of at least 48 dp in every theme. A unit test enforces the contrast.
- Not built, and not to be built without the requirements changing first: a model that answers requests, network features, chat-app integration, a built-in camera or alarm scheduler, sending pictures, RCS. Requests in plain words and speech are understood on the phone.

## Brand Commitments

- The name is Settle.
- Writing is plain, in sentence case, and names the real thing being acted on ("Call Priya", not "Confirm").
- Ten themes: Serif (the default), Classic, Mono, Ink and Blocks, specified in `docs/DESIGN.md` with mockups in `design/reference/`, plus two added for bright daylight on 2026-11-11 (Ticket, Plain) and three on 2026-11-15 for people the others miss (Garden, Clear, Bloom). Ten in all.

## Evidence on Hand

- `REQUIREMENTS.md`, `docs/ARCHITECTURE.md`, `docs/DESIGN.md`, `docs/USER-GUIDE.md`.
- Mockup markup for the first five themes in `design/reference/`.
- One checklist per milestone in `docs/`. Only M0 has passed on a real phone; later milestones have been tested on an emulator with made-up data.
- There are no users other than the owner, and no testimonials, usage figures or reviews. None may be invented.

## Product Principles

1. Few steps: every core function within two actions of the resting screen.
2. Calm by default: nothing competes with the clock and the one item.
3. Nothing happens by accident: explicit, labelled actions only.
4. Private: everything stays on the phone.
5. Always escapable: the way back to another launcher works in every build.

## Accessibility & Inclusion

Text contrast at least 4.5:1, touch targets at least 48 dp, usable with TalkBack and with the system font size raised, every gesture with a non-gesture equivalent, and state never shown by colour alone.
