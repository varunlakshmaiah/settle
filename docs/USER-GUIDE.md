# Settle: user guide

How to use Settle as it is built today (prototype 1, milestones M0 to M5, plus what was added on the night of 11 November 2026).

This guide describes what the app does. Most of it has been tested on an emulator with made-up data, and not yet checked by hand on a real phone. Where a phone's own apps are involved (clock, camera, gallery, calendar, dialer), what you see depends on the phone.

## Contents

1. [The idea](#1-the-idea)
2. [Getting started](#2-getting-started)
3. [The resting screen](#3-the-resting-screen)
4. [Moving around](#4-moving-around)
5. [Type: search and commands](#5-type-search-and-commands)
6. [People: calls, texts and contacts](#6-people-calls-texts-and-contacts)
7. [Waiting: notifications](#7-waiting-notifications)
8. [Camera](#8-camera)
9. [Settings and themes](#9-settings-and-themes)
10. [Permissions](#10-permissions)
11. [Privacy](#11-privacy)
12. [Leaving Settle, and when something goes wrong](#12-leaving-settle-and-when-something-goes-wrong)
13. [Known limits](#13-known-limits)

## 1. The idea

Settle replaces your phone's home screen. The home screen shows a clock and at most one thing that needs you. Everything else is one swipe away:

| Swipe | Opens | What it is for |
|---|---|---|
| Up | Type | Finding apps and people, and typed commands |
| Right | People | Calls, texts and contacts, together per person |
| Down | Waiting | Missed calls, unread texts and notifications |
| Left | Camera | Your phone's own camera app |

There is no grid of app icons, no badges and no counts.

Your phone's own Phone, Messages, Camera and Clock apps stay installed and keep working. Settle sits in front of them.

## 2. Getting started

1. Install the app and open it. Android asks whether Settle should be your home app. Choose Settle.
2. Press Home. You are on the resting screen.
3. Swipe right to People. Three lines explain what Settle needs to read, each with its own "Allow" button. Tap the ones you want.
4. Swipe down to Waiting and follow the two steps there to give notification access.

Nothing asks for a permission until you tap an "Allow" button. Every screen still works, with less on it, if you refuse.

## 3. The resting screen

The resting screen shows:

- **The date and the clock.** Tap the clock for your alarms, and the date for today's events.
- **At most one item**, if something needs you.
- **The gesture hint**, a small reminder of the four directions.

### The one item

Settle picks one thing to show, in this order:

1. The newest missed call nobody has returned.
2. The newest unread text nobody has answered.
3. A chat message from someone you chose (see below).
4. A low battery: 15 per cent or less, and not charging.
5. The next calendar event, if it starts within two hours.
6. A birthday today, of a contact with a phone number.
7. The next alarm, if it rings within twelve hours.

A person waiting on you is labelled "Waiting for you". An event or alarm is labelled "Coming up". A low battery or a birthday is labelled "Worth knowing".

Each item has two controls:

| Item | Main button | What it does |
|---|---|---|
| Missed call | Call Priya | Places the call |
| Unread text | Reply to Priya | Opens that person in People |
| Chat message | Open in WhatsApp | Opens the chat in its app, as tapping its notification would; it sends nothing |
| Calendar event | Open event | Opens it in your calendar app |
| An event with a meeting link, from 15 minutes before it starts to 10 minutes after | Join the meeting | Opens the link in whatever app handles it |
| Birthday | Text Priya | Opens that person in People; it sends nothing |
| Alarm | Open the alarm list | Opens your clock app's alarms |
| Low battery | Open battery settings | Opens Android's battery page |

**Reminders to call or text.** Type `remind me to call mum at 6` and save the event in your calendar app. From two hours before until the event ends, the card shows it with "Call Mum" (or "Text Mum" for `text`). Tapping "Call Mum" calls her; nothing happens without that tap. If she has more than one number, it opens her conversation so you choose. This works when the event's name starts with call, ring, phone, text, message or SMS, followed by a name only one contact has.

**Reply later.** Hold someone's newest text and choose "Reply later". It stays on the card, after unread texts, with "Reply to <name>", until you send them a text, from Settle or any other app. "Not this" on that card lets it go for good, and so does "Don't remind me to reply" in the same hold menu. This works for contacts only.

**Chats from people you choose.** Chat apps are left off the card, except for people you pick: hold someone in People and choose "Show their chats on the resting screen". A message from them in a chat app (not a group) then shows on the card, after texts. It is found by the name the chat app gives the sender, so that must match their name in your contacts. Settle needs notification access for this, as Waiting does. Settings lists who you chose; tap one to stop. Nothing of the message is kept.

**"Not this"** hides the item and shows the next one. It does not answer anything: the item stays in Waiting, and comes back to the card if Settle restarts.

### The gesture hint

Each label in the hint is also a button. Tapping "Type" does the same as swiping up. You can hide the hint in settings; the swipes keep working.

## 4. Moving around

- **Swipe** from anywhere on the resting screen. The screen follows your finger. Let go after a quick flick, or after dragging about a fifth of the way, and it carries on. Let go sooner and it returns.
- **Swipe back** the way you came to return to the resting screen.
- **Back** returns to the resting screen. On the resting screen it does nothing.
- **Home** returns to the resting screen from anywhere.
- **Coming back from another app always lands on the resting screen**, not where you left.
- **Hold on something to see what else you can do with it.** A menu floats up from the bottom, with the thing's name at the top. Nothing happens until you tap one of its rows. Tap outside it, or go back, to close it.

  | Hold on | The menu offers |
  |---|---|
  | The resting screen, away from the card | Settle settings, Home app settings, System settings |
  | A person, in People, the dial pad or Type | Call, Text, Copy their number, Edit contact |
  | A person in Waiting | The same, and Dismiss |
  | An app in Type | Open, App info, Uninstall |
  | A notification in Waiting | Open, Copy text, Dismiss |
  | A message in a conversation | Copy text |

- **Swipe a row sideways for its buttons.** In Type, People and Waiting, swiping a row to the right slides it aside to show icon buttons for what you are likely to do with it: a phone and a message bubble for a person, an "i" for app info and a bin for uninstall on an app, two sheets for copying a notification's text. The row's name stays beside them, so you can see who a call goes to. In Type, a swipe to the left shows the rest of the hold menu, such as "Copy 5550100001". The swipe only shows the buttons. Nothing happens until you tap one, so a swipe can never call or send by itself. Tap the row, or swipe it back, to close it.

  | Swipe on | Right shows (as icons) | Left |
  |---|---|---|
  | A person in Type | Call, Text | Copy their number |
  | An app in Type | App info, Uninstall | Make the typed word open it |
  | A person in People | Call, Text | Returns to the resting screen, as always |
  | A notification in Waiting | Copy text, or Call and Text for a person | Dismisses it |

  Favourites have no swipe, since each theme lays them out differently. Hold them instead.
- **What you can press looks raised.** Buttons and cards stand off the background, a text action is underlined, and a row that opens something ends in a small arrow. Mono and Ink show it with a heavier outline, since they have no shadows.
- **A short tick in the hand** marks the moment a swipe carries on, if your phone has touch feedback switched on.

Inside a scrolling list, a swipe scrolls the list. To leave the screen by swiping, start the swipe when the list is already at its end: the top of the list in Type, the bottom in Waiting.

Press and hold on an empty part of the resting screen opens its menu, with settings and the way back to another launcher.

## 5. Type: search and commands

Swipe up. The keyboard opens and the cursor is ready.

Each row starts with an icon: an app's own, or one for what the row does, such as a phone for a call. Hold menus, buttons and settings have the same icons beside their words.

### Finding an app

- With nothing typed, every app is listed from A to Z with its real icon. Once you have opened a few apps from Type, up to four you open most are shown first under "Often opened". An app installed in the last day shows above them under "Just installed" until you open it.
- When the list is longer than the screen, letters run down the right edge. Tap a letter, or slide your finger along them, to jump to the apps starting with it. Apps whose names start with a number or another alphabet are under `#`.
- **Type learns.** When several apps match equally well, the one you open most often comes first. Typing `c` soon puts your usual `c` app on top. Only a count per app is kept, on the phone.
- Start typing and the list narrows at once. The best match is shown large at the top, labelled "Enter opens".
- Press Enter to open the top result, or tap any result.
- Part of a name works ("calc" finds Calculator), and so does a later word ("maps" finds Google Maps).
- From four letters on, a typing slip still finds the app ("clac", "cmaera").
- The cross on the right clears what you typed.
- **Hold an app** for "Open", "App info", "Uninstall" and "Hide from the list". App info and Uninstall open Android's own screens, and nothing is removed until you confirm there. A hidden app leaves the list, and typing its name still finds it. Settings lists hidden apps and brings them back. The menu also says how often you opened the app from Settle today, and offers "Pause before opening".
- **Pause before opening.** The app then shows its name, how often you opened it today and a five-second wait before "Open". "Not now" is there from the start. It applies however you open the app from Settle, a swipe included.
- **When nothing matches**, two rows offer to search the web or your app store for the words. They act only when you tap them. Enter does nothing, so a mistyped name is not sent anywhere.
- **Hold a person** in the results for "Call", "Text" and "Copy" their number.
- With a hardware keyboard attached, typing a letter on the resting screen opens Type with it.

### Web apps and shortcuts

When another app asks to add something to the home screen, such as a web app from your browser, Settle asks first. Added, it is found in Type by its name, and a hold on it removes it again. Shortcuts that apps offer, such as a new chat, are found by their names too. Apps from a work or second profile say so.

Names written in Hindi are also found in English letters: `priya` finds प्रिया.

### Finding a person

Once you have allowed contacts in People, typing a name shows matching contacts above the apps. When both match, contacts take the top half of the screen and apps the bottom half; each half scrolls on its own. Choosing one opens that person in People. When a person is the best match, "Call <name>" and "Text <name>" sit right under them; Enter still only opens the person.

With nothing typed, your last five searches show first as "Searched before". Tap one to fill it in again. Hold or swipe one to remove it, or to clear them all. They are kept in memory only, so restarting the phone clears them.

### Commands

Type a command in full. It appears at the top as a row that says exactly what it will do, labelled "Enter does this". Nothing happens until you press Enter or tap the row.

| Type | The row says | What happens when you choose it |
|---|---|---|
| `timer 10` | Start a timer for 10 min | Starts a 10 minute timer in your clock app |
| `timer 45s`, `timer 1h30` | Start a timer for 45 s, or 1 h 30 min | Seconds and hours need their unit. Up to 24 hours |
| `alarm 6:30` | Set an alarm for 06:30 | Sets the alarm in your clock app |
| `alarm in 20 min` | Set an alarm for 14:46 | An alarm that long from now, rounded up to the minute |
| `alarm 6:30 weekdays gym` | Set an alarm for 06:30, weekdays | Repeats on those days. Also `daily`, `weekends` and named days (`mon wed`) |
| `alarms` | Open the alarm list | Opens your clock app's alarms |
| `today` | Today's events | Lists today's calendar events; tap one to open it |
| `tomorrow`, `agenda` | The events | Tomorrow's events, or the next seven days with each day named |
| `mono` | Switch to the Mono theme | Any theme's name. It comes after an app or a person of that name |
| `photos` | Open photos | Opens your gallery |
| `torch` | Turn the torch on, or off | Switches the torch |
| `call priya` | Call Priya Sharma, with the number | Places the call |
| `text priya` | Text Priya Sharma | Opens the conversation; it sends nothing |
| `settings` | Settle settings | Opens Settle settings |
| `help` | The list of commands | A tap puts that command in the field |
| `12*7` | 12*7 = 84 | Copies the answer |
| `wifi` | Open Wi-Fi settings | Opens that page of Android's settings |
| `search train times` | Search the web for "train times" | Hands the words to your browser |
| `map city market` | Show "city market" on the map | Hands the place to your maps app |
| `youtube 20` | Open YouTube for 20 min | Opens the app and starts a 20 minute timer |
| `call 98765 43210` | Call 9876543210 | Places the call |

Details:

- **A command must be complete.** `torch` is the command; `tor` is an ordinary search.
- **`timer`** takes minutes unless you write `s` or `h`, up to 24 hours.
- **`alarm`** accepts `6:30`, `6.30`, `630`, `7`, and `am` or `pm` (`alarm 6:30pm`). Without `am` or `pm` the time is read as 24-hour, so `alarm 6:30` is in the morning.
- **Timers and alarms** are set in your phone's clock app, which rings them. Settle tries to set them without opening the clock app and shows a short confirmation. Some clock apps open anyway, with the values filled in.
- **`call`** shows up to three matching contacts, with a row for each number (up to three), the one you use most first. If Settle may not make calls yet, the row opens the person in People.
- **An event in a list** opens in your calendar app. Hold it to join its meeting or see its place on the map, when it has them.
- **`today`** asks for the calendar the first time, with an "Allow calendar" button. All-day events come first.
- **Sums** understand `+`, `-`, `*`, `/`, `^`, brackets and `%` (`240*15%` is 36). A number on its own is not a sum.
- **Settings words:** `wifi`, `bluetooth`, `battery`, `display`, `sound`, `storage`, `location`, `flight mode`, `date`, `accessibility`, `apps`.
- **`search` and `map`** pass what you typed to another app, which does the looking up. Settle itself still cannot use the internet.
- **An app name and a number of minutes** (up to 180) opens the app with a timer running in your clock app. When the timer rings, the time is up; Settle does not close the app. The row is offered only when what you typed is not itself an app's name.

### In plain words

Many requests can be typed or spoken as you would say them. They show the same row as the command, and nothing happens until you choose it. It is done with patterns on the phone: there is no model, and nothing is sent anywhere. An app whose name you typed stays on top, so "phone pe" opens PhonePe. The words of a message or a note are never changed.

| Say or type | It means |
|---|---|
| "Set a timer for ten minutes", "timer for half an hour" | `timer 10 min`, `timer 30 min` |
| "Wake me at half past six", "set an alarm for six thirty every weekday" | `alarm 6:30`, repeating if you say so |
| "Remind me to call the bank tomorrow at 5pm" | A new event for that time, in your calendar app |
| "What do I have tomorrow?", "show me my calendar for this week" | `tomorrow`, `agenda` |
| "How many days until Christmas?", "what time is it in Tokyo" | The answer |
| "What is fifteen percent of 240", "how many km in a mile" | The answer |
| "Text Priya I am late", "tell Priya that I'm late" | Opens Priya with those words as a draft. It is sent only when you tap Send |
| "Phone Priya", "open camera", "take me to city market", "turn on the torch" | `call`, the app, `map`, `torch` |

### Speaking

Tap the microphone beside the field and speak; tap it again to stop. The words appear as if you had typed them. Nothing runs by itself. The first time, Settle asks for the microphone. Your phone's own recogniser listens on the phone, and no sound is kept. A phone without one opens its own speech screen instead, which may use the internet; Settle does not.

### Answers, shortcuts and switches

Everything here works without the internet. Answers appear as a row like a sum: tap it, or press Enter, to copy the answer.

| Type | You get |
|---|---|
| `gm`, `yt`, `wa` | Apps by their initials: Google Maps, YouTube, WhatsApp |
| `yt cats` | Search YouTube for "cats", in YouTube. Works with any app that has a search screen other apps may open |
| `gmail` | Gmail, and under it the shortcuts Gmail offers, such as "Compose" |
| `98765 43210` | Copy, Call and Text that number. Copy is on top, so Enter copies; a call starts only from a tap on "Call". People whose number contains those digits are listed under it |
| `5 km in mi`, `70 f to c`, `2 cups in ml` | The conversion. Length, weight, volume, speed, area, data size, time, temperature, pressure, energy, power, angle, frequency and fuel use (`30 mpg in kmpl`) |
| `days until 25 dec`, `days since 1 jan`, `today + 90 days`, `week 46` | The count of days, the date, or the week's dates. `25/12` is the 25th of December |
| `age 12 mar 1990` | Years, months and days since then |
| `coin`, `dice`, `roll 2d6`, `pick tea, coffee` | What chance says, shown and copied when you choose the row |
| `password 16` | Copies a new password of that length. It is never shown |
| `note buy milk` | Hands the words to your notes app |
| `sqrt(2)`, `2*pi` | Roots and pi in sums |
| `hotspot`, `vpn`, `language`, `keyboard`, `sim`, `data usage`, `default apps`, `notifications`, `security`, `developer`, `about` | That page of Android's settings |
| `time in tokyo`, `london time`, `9pm london in delhi` | The time there |
| `15% of 2400`, `2400 + 15%`, `tip 18% 1250` | The amount |
| `255 in hex`, `0xff`, `2026 in roman`, `1234 in words` | The number in that form |
| `:fire` | Emoji with that name; tap one to copy it |
| `wifi`, `internet`, `nfc`, `volume` | Android's small panel for that switch |
| `dnd` | Turns Do not disturb on or off. Needs notification access |
| `rotate`, `brightness 30` | Turns auto-rotate on or off, or sets the brightness. The first time, Android asks you to allow Settle to modify system settings |
| `play`, `pause`, `next`, `previous` | Acts on whatever is playing, like the buttons on headphones |
| `play blue in green` | Asks your music app to find and play it |
| `timer 10 tea`, `alarm 6:30 gym` | A timer or alarm with that name, in the clock app |
| `timers`, `stopwatch` | The clock app's timers. Android has no standard way to open a stopwatch directly |
| `event lunch fri 1pm` | Your calendar app's new-event screen, filled in. Nothing is saved until you save it there |

When both people and apps match, people take the top half of the screen and apps the bottom half.

**Your own shortcuts**, in Settle settings:

- **Short words for apps.** Type a word, hold an app in the results, and choose "Make … open …". From then on that word puts the app first. Settings lists them, with a button to remove each.
- **Quick links.** A word and a link. With `gh` and `https://github.com/{query}`, typing `gh oneos` opens github.com/oneos. A link without `{query}` opens as it is when you type the word alone.
- **Snippets.** Text you copy often, such as an address, saved under a name. Typing the name offers to copy it. Snippets are kept only on this phone.

## 6. People: calls, texts and contacts

Swipe right.

### The list

- **Favourites**: up to six people at the top. They are those you chose in Settle, then the contacts you have starred, then the people you call and text most. Hold a person for "Add to favourites", "Put first in favourites" or "Remove from favourites".
- **A mark on a favourite** means they have a missed call or an unread text you have not answered. Opening them clears it.
- **Recent**: the latest call or text with each person, newest first. A missed call is marked. A number that is not a contact shows as the number.
- **Search**, at the top under the title, finds any contact by part of their name or number. From three letters it also looks inside your texts, listed under "In messages"; tapping one opens that conversation at that text. A text further back than the last 300 in its conversation opens at the newest instead.
- **A half-written text** shows as "Draft" in Recent and is still there when you open the person. It is kept until you send or clear it, and restarting the phone clears it.
- **Dial pad**, beside it, is for numbers that are not contacts.

Tap a favourite, a recent row or a search result to open that person.

### A person

- **A text that was not sent** shows "Not sent" and, while it is the newest thing in the list, a "Send again to ..." button.
- **Which SIM is used**, on a phone with two SIMs in use. The call button says it ("Call Asha · SIM 1"), and under the number are "Calls go out on SIM 1 (name)" and "Texts go out on SIM 2 (name)". If Android is set to ask each time, it says so, and Android will ask when you call. When your calls and texts with this person have used both SIMs, each one in the list ends with the SIM it used; when they all used one, it is left out. To use one SIM for this person, tap "More", then "Use SIM 2 ... for Priya" (Android 11 on): every call button for them then names it, and their texts go out on it. "Let Android choose" takes it back. If that SIM cannot be used, the call is not placed on another. For everyone else Android's default is used. The first time, tap "Show which SIM is used" to allow it.
- **Their name**, with the number Settle will use under it. That is the number you last called or texted them on. If they have other numbers, "Use ... for calls and texts" switches to one of them.
- **Call Priya** places the call. Android's own call screen takes over.
- **Edit contact** opens your phone's contact editor. For a number that is not a contact, **Add to contacts** opens a new contact with the number filled in.
- **More** shows what else the contact holds: "Email ...", the address on the map, and the birthday.
- **Open in ...** appears beside it for each chat app that knows this contact, and opens the conversation there. Settle does not read it, and never offers a link that would start a call.
- **The timeline** shows texts and calls with this person in one list, newest at the bottom, under a heading for each day: "Today", "Yesterday", or the date itself, such as "Tue 10 Nov". A call is one quiet line: an arrow for its direction (down-left for incoming and missed, up-right for outgoing), "Missed call" in the theme's attention colour, its length once it reaches a minute, and the time at the end. New texts appear as they arrive.
- **The reply field** and **Send to Priya** send a text. The button appears once you start typing. If it could not be sent, the message shows "Not sent", or a line above the field says so.

The first time you tap a Call or Send button, Settle shows why it needs the permission, with an "Allow" button. After you allow it, tap Call or Send again. A call or text never goes out by itself.

Back returns to the list.

### What is in a text

Hold a text to copy a code in it, open a web address, or look at a number in People. The whole address is shown, and only web addresses are offered. "Forward this text" asks whom it is for and makes it their draft. A tap on a text does nothing.

### Services

Recents lists people. Banks, shops and short codes are apart: tap "Services" beside "Recent", and "People" to come back. A row with something new has a small mark. Search finds services by name too, and a typed number that is nobody's gets a row that opens its own page, as it does on the dial pad ("Open ...").

### Sharing to a person

Share text from another app and choose Settle. People asks "Who is it for?"; whoever you choose gets it as a draft, after anything half-written. It is sent only when you tap Send.

### Settle as the default SMS app

Off unless you choose it, in settings under "Texts". Read what it says first:

- **RCS chats in Google Messages stop** while Settle is the default, because Android gives them to no other app. People who write to you over RCS may take a while to fall back to SMS.
- Settle then saves and announces your texts. They are kept in the phone's own store, so any SMS app you choose later finds them.
- Settle sends to one person at a time: words, or one picture with words. It does not send group messages.

Tap "Make Settle the default SMS app" and agree in Android's dialog, which also lists the permissions that come with it. If Android says the setting is restricted, the row says what to do. "Choose another SMS app" takes it back at any time.

As the default SMS app:

- **Each text is announced** with the person's name. A tap opens them. If a text could not be saved, its notification says so, has all of it and a "Copy text" button, and stays until you dismiss it.
- **Opening someone marks their texts read**, for every app.
- **Hold a text** and choose "Delete this text", then "Delete it for good".
- **Send a picture**: tap "Add a picture" under the text field and choose one in Android's picker. Settle sees only that picture. It shows small with "Remove picture"; type words too if you like, then tap "Send to" and the name. Big photos are made smaller to fit what your operator takes. If it does not go, it says "Not sent".
- **Picture messages** come by themselves. While roaming, or when one could not be fetched, tap "Get it". A message sent to a group says so, and a reply goes to its sender only. If you go back to another SMS app, it is in the conversation with its sender.
- **"Reply with message" on an incoming call** is sent by the phone app, as before. A phone app that leaves it to Settle gets a draft: a notification says it is not sent yet, and a tap on it opens the person with the words ready.

Pictures and group messages that arrived in another app are shown in People whether or not Settle is the default.

### Blocking, deleting and older texts

Hold a number that is not in your contacts to block it. As the default SMS app Settle adds it to Android's own list after a second tap; otherwise the row copies the number and opens that list. As the default SMS app, a hold can also delete every text with them, after a tap that says how many; calls stay. "Earlier texts" at the top of a conversation reads further back.

With two SIMs, the same hold offers the call on the other SIM, this once.

### The dial pad

Tap the keys. The number builds up above them in a field you can edit: tap in it to move the cursor, and the keys type there. Hold on the field for Android's own Paste, Copy and Select all. A pasted number keeps only what can be dialled, so "+91 98765-43210" becomes "+919876543210". The phone's keyboard does not come up; the keys are the keyboard. The key beside the number takes back the digit before the cursor, or whatever is selected; hold it to clear the whole number. Hold 0 for the plus sign that starts an international number. The wide button at the bottom shows the number it will call.

Once three digits are in, up to three contacts are listed above: those whose name the keys spell (2 7 4 finds Asha), and those whose number contains the digits. Tap one to open that person.

For an emergency number, a code such as `*#06#`, or before you have allowed calls, the dial pad offers "Open the phone's own dial pad", with the number in it.

## 7. Waiting: notifications

Swipe down.

### People first

Anyone waiting on an answer is at the top:

- **A missed call** has a "Call Priya" button.
- **An unread text** shows the message, with a reply field and "Send to Priya" right there.

Tap the person's name to open them in People.

Someone counts as waiting when all of these are true:

- The latest call or text with them is a missed call or an unread text.
- You have not read it in your phone's own Phone or Messages app.
- You have not called or texted them since.
- You have not opened them in People or swiped them away here.
- It is less than a week old.
- The sender is a phone number. Banks, shops and short codes are not treated as people.

### Other notifications

Below the people are your current notifications, grouped under each app's name.

- **"Clear all" asks once.** The button changes to "Yes, clear all 7" for a few seconds. A second tap clears. Cleared notifications cannot be brought back.
- **Tap** one to open it in its app.
- **Copy a code.** When a notification holds a one-time code, a "Copy 482913" button is under it.
- **Reply without opening the app.** When the app accepts typed replies, as most chat apps do, "Reply to Priya" is under the notification. It opens a field and "Send to Priya". The reply goes through the app itself, exactly as it would from Android's notification shade.
- **Swipe it left** to dismiss it. Swipe it right for its buttons, such as "Copy text". "Undo" shows at the bottom for six seconds, and only after that is it dismissed in Android. Leaving Waiting ends the wait. If a newer message arrives in the same notification meanwhile, it stays. A notification an app marks as ongoing cannot be swiped.
- **Hold it** for more: "Show all of it" when there is more text than the row shows, the app's own buttons such as "Mark as read" (never one that calls), and when to see it again: in an hour, this evening or tomorrow morning. What you put off is listed under "Coming back".
- **Clear all**, at the top right, dismisses everything that can be dismissed, and everyone waiting.

Swiping a person away removes them from Waiting and from the resting card. Their messages and calls are untouched in your phone's own apps.

Hold an app's name to clear everything from that app, or to open Android's settings for its notifications.

### Held notifications

Off unless you turn it on in settings. When on, notifications that are not from people and not urgent are put away as they arrive and delivered together: on the hour, or at 9, 12, 3, 6 and 9.

- Calls, messages, conversations, alarms, reminders, navigation, music and anything in progress always come through at once.
- Waiting lists what is being held, under "Held until ...". Tap one to open it early. Hold one for "Never hold ...", which lets that app through from then on. Settings lists those apps and removes them.
- A held notification may still make a brief sound as it arrives. It sounds again when delivered.
- There is no way to deliver the held ones early, other than turning holding off for what comes next.

### Quiet hours

Off unless you turn them on in settings, under "Hold notifications". Between the hours you choose, everything that can wait is held, whether holding is on or not, and arrives when they end. Calls, messages, conversations and alarms still come through.

**Never held:** hold a person in People for "Never hold their notifications". A notification whose title is their name then comes through at once.

### Recently dismissed

Once you have dismissed something, "Recently dismissed" is at the end of Waiting. It lists the last twenty and opens them again while their app allows it. Restarting the phone clears it.

### What is playing

While music or a podcast is playing, Waiting shows what it is, with **Previous**, **Pause** or **Play**, and **Next**.

### Quick controls

At the bottom:

- **Turn the torch on** (or off).
- **Volume** opens Android's volume panel.
- **Brightness** is a slider above them. Tap it, or drag along it. The first time there is a "Brightness" button instead, which asks Android to let Settle modify system settings.

### Notification access

Android gives notification access from its own settings, not from a dialog. Waiting has a button for each step:

1. **Open notification access** and switch Settle on.
2. If Android says the setting is restricted, tap **Open Settle app info**, open the menu at the top right, and choose "Allow restricted settings". Then do step 1 again.

Step 2 is only needed when Settle was installed from a downloaded file. People waiting are shown even without notification access, because they come from your call history and messages.

## 8. Camera

Swipe left. A camera symbol slides in, and your phone's own camera app opens as the swipe completes. Back or Home returns to the resting screen.

Settle has no camera of its own and does not ask for the camera permission. If the phone has no camera app, a short message says so.

## 9. Settings and themes

Hold on the resting screen and tap "Settle settings", or type `settings`. Back or Home closes it.

### Theme

Twelve themes. Tapping one changes the whole launcher at once and it stays chosen. Screens, wording and gestures are the same in all of them; only the look changes.

| Theme | Look |
|---|---|
| Serif | Large serif type on a flat tone that follows the time of day. The default. |
| Classic | Near-black with bordered cards and a lime accent |
| Mono | Pure black, monospace type, square corners |
| Ink | Off-white and solid black, heavy type, no colour |
| Blocks | Deep navy with large rounded slabs of bright colour |
| Ticket | For bright daylight. White with navy type and rules, like a ticket coupon. Whoever is waiting is stamped in red. |
| Plain | For bright daylight. Black on white in the phone's own typeface, like the rest of Android. |
| Garden | Warm cream with sage green and terracotta, a soft serif and rounded cards |
| Clear | The easiest to read. The largest text of any theme, black on warm white, with dark outlines around everything you can press. |
| Bloom | Soft pastel tiles on blush pink, with round friendly letters |
| Wallpaper colours | Like Plain, in colours taken from your wallpaper. It changes when the wallpaper does, and turns dark when the phone does. Needs Android 12 or later; before that it looks like Plain. |
| Schematic | A light technical drawing: coordinate rails, bracketed panels, crosshair favourite faces and compass-letter hints. |
| Slate | Warm stone paper with dark slate ink and small square corners, easy on the eyes for long reading. |
| Signal | Amber on true black, dim at night and in a car mount, and kind to OLED screens. |

Ticket and Plain are the two to pick outdoors. Both use a white ground and larger text than the others. If small text is hard to read, pick Clear: it has the largest text and the strongest outlines.

### Serif tone

Shown only while Serif is chosen. Serif normally changes through the day:

| Tone | Hours |
|---|---|
| Dawn | 05:00 to 08:00 |
| Day | 08:00 to 17:00 |
| Dusk | 17:00 to 20:00 |
| Night | The rest |

Choose a tone to stay on it, or "Follow the time of day" to go back.

### While Android's dark theme is on

"Same theme", or another theme to use while Android's dark theme is on. Typing a theme's name changes whichever one is showing.

### Gesture hint

"Show the hint" or "Hide the hint" on the resting screen.

### Language

Settle speaks English and Hindi, as Android is set. From Android 13, "Language" opens Android's page for choosing it for Settle alone. The main commands can be typed in Hindi too: `टाइमर 10`, `शाम 6 बजे का अलार्म`, `आज`, `टॉर्च`, `प्रिया को कॉल करो`. Sums, dates and other answers stay in English.

### Turn with the phone

Off unless you turn it on. Then Settle follows the phone's rotation. Wider than tall, the resting screen puts the clock in one half and the item in the other. On a wide screen, such as a tablet or an unfolded phone, People shows the list and the person side by side.

### Double tap to turn the screen off

Off unless you turn it on. Then a double tap on an empty part of the resting screen turns the screen off. Android allows that only to an accessibility service, which you switch on in Android's settings with the button there. Settle's is set to be told nothing and to read nothing. Some banking apps object to any accessibility service being on; if yours does, leave this off.

### Swipes

Each of the four swipes opens its own screen: up for Type, right for People, down for Waiting, left for the camera. Under **Swipes**, tap a swipe to give it an app instead, for example the clock or a music app. The list shows "(built in)" for the swipe's own screen; choose that to set it back. The gesture hint then names the app, and the swipe opens it the moment it is made, as the left swipe opens the camera.

Opening a person from Type, Waiting or the resting card still goes to People, even if the right swipe has an app. If an app given to a swipe is removed from the phone, the swipe goes back to its own screen.

A swipe can also be given **Widgets (built in)**, the widgets page described next. The hint then says "Widgets". If you give it the left swipe, the camera is still one search away: type `camera`.

### Widgets

A page for widgets from your other apps, such as a clock, your calendar or what is playing, one under another. It is off until you give a swipe to it under **Swipes**.

- **Add a widget** lists every widget your apps offer, under each app's name, with a picture of each. Tap one. The first time, Android asks "Create widget and allow access?"; tap **Create**. Some widgets then open their own setup screen. If you cancel either, nothing is added.
- **Arrange them:** hold a widget, as on any home screen, for **Move up**, **Move down**, **Taller**, **Shorter** and **Remove**. Remove asks once more, since the widget's own settings go with it. A quick tap still works the widget itself. The strip with the widget's name under each one opens the same menu with a tap.
- A widget is drawn by its own app, so it keeps that app's look in every theme. Settle draws only the card around it.
- If you remove an app, its widget's place says "This widget's app was removed" with **Remove**.
- Back, Home, or a swipe the other way from the edge of the screen returns to rest.

### Wallpaper

"Plain background" or "Show the phone's wallpaper". With it on, your phone's wallpaper shows behind the resting screen only, under a veil of the theme's colour so the clock stays readable. A busy picture can still make the words harder to read. "Choose a wallpaper" opens Android's own chooser. Settle never reads or keeps the picture.

### Hold notifications

"Deliver as they arrive", "Hold, and deliver on the hour", or "Hold, and deliver at 9, 12, 3, 6 and 9". See Waiting above for what is held and what never is. Needs notification access.

Apps you chose never to hold, from Waiting, are listed here with a button to remove each.

### Profiles

**Work** and **Evening**, each off until you turn it on. Set the theme, holding and hidden apps the way a profile should have them, open it and tap "Take what is set now". Between its hours, on weekdays or every day, it takes over, and afterwards things go back to what you set. The apps it hides are hidden besides your own. Work comes first when both have the hour.

### Pause before opening

Shown once you have given an app a pause in Type. "Remove" beside one takes it away.

### Hidden apps

Shown once you have hidden an app in Type. "Remove" beside one puts it back in the list.

### A copy of these settings

**Save to a file** writes your theme, swipes, holding, short words, links, snippets and hidden apps to a file you name in Android's file chooser. Anyone who has the file can read it, so keep it somewhere private if your snippets are. **Read from a file** adds what such a file holds to what is here: the theme and switches come from the file, and nothing you have is removed. Where both have a short word, link or snippet of one name, yours stays. Widgets are not in the file.

### Favourite people

Explains how favourites are chosen and opens your contacts app, where you star them.

### About

Shows the installed Settle version. **Check for updates** opens Settle's GitHub Releases page in your browser. The browser checks and downloads releases; Settle does not download or install updates itself. **Report a problem** copies the last fault report, if any (and the last one from taking in texts, as the default SMS app), and opens a new GitHub issue in your browser (see section 12).

#### Getting updates automatically

Settle has no internet permission, so it cannot tell you when a new release is out. A separate, free app called Obtainium can. It watches Settle's GitHub Releases page, tells you when there is a new version, and installs it when you tap. Settle stays offline.

1. Install Obtainium from its GitHub page (github.com/ImranR98/Obtainium) or from F-Droid.
2. In Obtainium, tap **Add app** and paste `https://github.com/varunlakshmaiah/settle`.
3. Tap **Add**. Obtainium finds the latest release and its `app-release.apk`.
4. If Settle is already installed, Obtainium links it to the installed app. When a new release appears, it shows a notification. Tap **Update** and then tap **Install** on Android's screen.

Android asks you to confirm each install the first time, and asks you to let Obtainium install apps. Every Settle release is signed with the same key, so an update keeps your settings. Obtainium is not part of Settle: it uses the internet, and its own privacy policy applies.

### Home app

"Home app settings" and "System settings", the same two as in the menu a hold on the resting screen opens.

### Permissions

Each permission with "Allowed" or "Not allowed". Tap one that is not allowed to be asked for it. Tap one that is allowed to open Settle's page in Android's settings, where you can take it away.

## 10. Permissions

| Permission | Used for | Asked for |
|---|---|---|
| Read contacts | Names in People, favourites, finding people in Type | People, "Allow contacts" |
| Read call history | Recent calls, missed calls | People, "Allow call history" |
| Read SMS | Conversations, unread texts | People, "Allow reading SMS" |
| Make phone calls | Placing a call | The first tap on a Call button |
| Send SMS | Sending a text | The first tap on a Send button |
| Receive SMS, MMS and WAP push; notifications | Only as the default SMS app | Android's own dialog for the default SMS app |
| Read the calendar | `today`, and the next event on the resting card | Typing `today`, "Allow calendar" |
| Read SIM details | Which SIM a call or a text uses, on a phone with two SIMs | A person's screen, or settings |
| Notification access | The notification list in Waiting, replies, held notifications, `dnd` | Waiting, in Android's settings |
| Modify system settings | `rotate` and `brightness` in Type | The first time you use one, on Android's own page |

Setting alarms and timers needs no question from you; Android grants it at install.

Settle has no internet permission, no camera permission and no storage permission. The microphone permission is used only for speech input after you tap the microphone.

If you refuse one twice, Android stops showing its dialog. The "Allow" button then opens Settle's page in Android's settings, where you can still allow it.

## 11. Privacy

- **Nothing leaves the phone.** Settle cannot use the internet at all.
- **Your contacts, messages, call history and notifications are read from Android when a screen needs them and held in memory.** They are not copied, logged or backed up.
- **Settle stores four small things on the phone**, and Android does not copy them to a backup or a new phone:
  - your settings (themes, tone, hint, swipes, holding, wallpaper on or off, short words, links, snippets, hidden apps, apps never held, and each widget's id and height)
  - how many times you have opened each app from Type, so the usual one comes first
  - for each phone number you have looked at, the time up to which you have seen their calls and texts, so they stop showing as waiting; dropped after eight days
  - a count and a time of recent crashes, and a short report on the last one: Settle's and Android's versions, the phone's model and where in Settle's code it stopped. It holds nothing you typed or read
- **A call, a text or a reply only ever goes out from your tap** on a button that names the action and the person.
- **`search` and `map` hand your words to your browser or maps app.** That app may send them over the internet. Settle does not.

## 12. Leaving Settle, and when something goes wrong

### Switching back to another launcher

Any of these opens Android's home-app page, where you choose another one:

- Hold on the resting screen, away from the card, and tap "Home app settings".
- "Home app settings" in Settle settings.
- Android's own Settings, under default apps.

### If Settle crashes

- After one crash, Android starts it again and you are on the resting screen.
- If it crashes twice in a row, Android may take the home role away and ask you to choose a home app. Your other launcher is offered there.
- If you open Settle again within a minute of two crashes, it shows a plain screen with the buttons "Try Settle again", "Home app settings", "Copy fault report" and "System settings".
- To tell the maker, tap **Report a problem** under About in Settle settings. It copies the report on the last crash, if there was one, and opens a new GitHub issue in your browser. Paste the report there if you want to. Settle sends nothing itself.

### If a screen says something is missing

Each screen explains what it needs and offers a button. People, Waiting and `today` all work partly, or show only the explanation, until you allow what they ask for.

## 13. Known limits

- **RCS chats do not appear in People.** Picture messages do. A video, a voice message or a contact card in one is named but not shown.
- **Settle cannot mark things read for other apps**, or delete messages. Your Messages app still shows a text as unread after you read it in Settle.
- **A contact with several numbers:** the person screen uses the number last used with them. The `call` command shows a row for each number. The "Call" rows and menus elsewhere in Type use the first.
- **Dual SIM:** a SIM can be chosen for a contact, not for a number that is not one.
- **Two numbers that differ only in country code** are treated as one person.
- **The stacked Serif clock shows no am or pm** on a phone set to 12-hour time.
- **Chat messages can be answered from Waiting but do not appear in People.** People shows SMS and calls only.
- **A timed session does not close the app** when the timer rings.
- **Not built:** an AI assistant, a model that understands anything you type.
