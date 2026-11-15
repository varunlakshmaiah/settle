# Checklist for the night of 2026-11-11

Everything here was built unattended and tried on an emulator with made-up data only. Nothing was installed on the phone. Every line is "By hand", on the phone.

Install first: `cd android && ./gradlew installDebug`.

## Themes (TH-8)

- [ ] Settings lists the themes (seven when this was written, ten since TH-11). Ticket and Plain can be chosen and every screen is readable in each, outdoors.
- [ ] Ticket: the clock fits on one line in 12-hour and 24-hour time. "Not this" tears the card off.

## Type (T-9 to T-15, G-7)

- [ ] After opening a few apps from Type, "Often opened" shows them first, and a one-letter search puts the usual app on top.
- [ ] Hold an app: "App info" and "Uninstall" open Android's screens. Nothing is removed without confirming there.
- [ ] `12*7` shows 84 and a tap copies it. `240*15%` shows 36.
- [ ] `wifi`, `bluetooth`, `battery` open the right settings page on this phone.
- [ ] `search train times` opens the browser. `map city market` opens the maps app.
- [ ] `youtube 20` opens the app and a 20 minute timer is running in the clock app.
- [ ] `call` and a number shows "Call ..." and calls only on the tap.
- [ ] A swipe that carries on gives one short tick.

## Waiting (W-8 to W-10)

- [ ] A one-time code in a notification shows "Copy ...", and pasting gives the code.
- [ ] A chat app's notification shows "Reply to ...". The reply arrives, sent only from "Send to ...". Not tried with any real chat app.
- [ ] With holding on, an ordinary app's notification goes under "Held until ..." and comes back at the time. Calls, messages and alarms are never held.
- [ ] Note whether a held notification still sounds as it arrives.

## People and rest (P-13, P-14, R-6)

- [ ] Three digits on the dial pad list matching contacts.
- [ ] A person with two numbers offers "Use ... for calls and texts", and the call button then names that number.
- [ ] At 15 per cent or less and not charging, the card says so. It goes when the charger is plugged in.
- [ ] Changing the phone's time zone updates the clock at once.

## After the audit

- [ ] `help` lists the commands. Tapping "call" leaves the cursor after it, ready for a name.
- [ ] "Clear all" needs a second tap on "Yes, clear all ...".
- [ ] Every button dims while pressed, in a dark theme too.
- [ ] With no signal, a text shows "Not sent" and "Send again to ...", and that button sends it once.
- [ ] A long contact name on a button wraps to a second line or a new row, and is not cut.

## Hold menus (G-8)

- [ ] A hold on the resting screen, a favourite, a recent person, an app, a notification and a message each opens a menu, with a short buzz.
- [ ] "Call ..." in the menu calls only when tapped. Holding alone never calls.
- [ ] A tap outside the menu, and Back, both close it. A swipe does nothing while it is open.
- [ ] Holding does not get in the way of swiping between screens or scrolling a list.
- [ ] The menu is readable in every theme, Mono and Ink included.

## Dial pad and wallpaper (P-8, TH-10)

- [ ] The dial pad's keys look raised and give a light tick. The delete key removes one digit; holding it clears the number.
- [ ] Copy a number somewhere else, hold on the dial pad's field and paste it. Spaces and dashes are dropped.
- [ ] Tap in the middle of the number: the next key goes in there, and delete removes the digit before the cursor.
- [ ] The phone's keyboard never comes up on the dial pad.
- [ ] The call button shows the number and calls only when tapped.
- [ ] Settings, Wallpaper: "Show the phone's wallpaper" shows it on the resting screen only. The clock and hint are still readable over your picture, in your theme.
- [ ] "Choose a wallpaper" opens Android's chooser. "Plain background" hides the wallpaper again.

## Escape route after the move (L-5)

- [ ] Type has no links at its top.
- [ ] A hold on the resting screen offers "Settle settings", "Home app settings" and "System settings", and each opens the right page.
- [ ] From "Home app settings" another home app can be chosen, and Settle can be chosen again.

## SIM details (P-15), on a phone with two SIMs in use

- [ ] Open a person and tap "Show which SIM is used". It may be allowed with no dialog.
- [ ] The call button reads "Call ... · SIM n", and the SIM is the one Android's settings give as the default for calls.
- [ ] With Android set to ask each time, the button names no SIM, the line under the number says Android asks, and Android does ask.
- [ ] "Texts go out on SIM n" matches Android's default SIM for texts.
- [ ] In a conversation, past calls and texts end with the SIM they used. Note whether calls show it on this phone.
- [ ] The dial pad, Waiting, the resting card, Type and the hold menu all name the same SIM on their Call controls.

## Swipes (G-9)

- [ ] Settings, Swipes: tap "Swipe right", choose an app. The hint on rest names that app, and a right swipe opens it.
- [ ] With the right swipe on an app, open a person from Type or from the resting card: People opens on that person.
- [ ] Give the up swipe an app. Hold the resting screen, open Settle settings, and set "Swipe up" back to "Type (built in)".
- [ ] TalkBack's actions on rest say "Open <app>" for a swipe given an app.

## A person's timeline (P-4), on the phone

- [ ] Days older than yesterday show their date ("Tue 10 Nov"), not "3 days ago".
- [ ] Calls are single lines with an arrow and the time at the right; missed ones in the attention colour.
- [ ] With one SIM used for this person, no "SIM 1" on any line. With both used, each line names its SIM.
- [ ] "Send to <name>" appears only once something is typed.

## Swipe rows (G-10), on the phone

- [ ] Type a name, swipe the top result right: a phone icon and a message icon show, beside the name. The swipe alone never calls. Tap the message icon: the person opens. Tap the phone icon only when asked to try a call.
- [ ] Swipe an app in Type right: an "i" icon (App info) and a bin (Uninstall <app>, which Android confirms). Left, with a word typed: "Make … open …".
- [ ] People: swipe a recent person right for Call and Text. Swipe left on a closed row: back to rest. Swipe left on an open row: it only closes.
- [ ] Waiting: swipe a notification left, it is dismissed. Right shows "Copy text".
- [ ] A tap on an open row closes it and opens nothing. Scrolling a list still works with rows in it.
- [ ] TalkBack: the row's actions list Call, Text and the others.

## Search like a command bar (T-17 to T-35), on the phone

- [ ] Type a favourite's name: "Call <name>" and "Text <name>" show under them. Enter opens the person and does not call.
- [ ] Open something from Type, come back: the line shows under "Searched before". Restart the phone: it is gone.

- [ ] `yt cats` searches inside YouTube. Try the apps you use for "<app> <words>".
- [ ] `gmail` shows Gmail's shortcuts under it; tapping one opens it. (Needs Settle as the home app.)
- [ ] A number: the rows are Copy, Call, Text. Enter copies. "Call" calls only when tapped.
- [ ] `dnd` switches Do not disturb both ways, with notification access on.
- [ ] `rotate` and `brightness 30`: the first time, Android's "Modify system settings" page opens; after allowing, they work.
- [ ] `pause` and `next` with music playing.
- [ ] `play <a song>` starts it in your music app.
- [ ] `event lunch fri 1pm` opens the calendar app filled in; nothing is saved until saved there.
- [ ] `timer 10 tea` names the timer in the clock app.
- [ ] Settings: add a quick link and a snippet, use each from Type, then remove them.

## TalkBack (N-5)

- [ ] Section titles are read as headings. The chosen theme is read as selected. The back arrow is read by name.
