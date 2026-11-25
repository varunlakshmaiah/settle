# Checklist: Settle as the default SMS app (P-25 to P-31)

Built on 2026-11-25 on the branch `features/sms-app`, at the owner's request. **Not on the phone.** It is not to be given the role on a phone in daily use before the checks "With a spare phone" have passed: a fault here loses real messages, and RCS chats stop while Settle has the role.

## Shown on the emulator

| What | How |
|---|---|
| Not in Android's list before it is asked for, listed while asking, gone when refused; Google Messages keeps the role | By hand |
| The role taken through Settle's settings and Android's dialog, and kept | By hand |
| A text saved and announced with the launcher open, and with every process of Settle killed | By hand, `adb emu sms send` |
| A long text, Hindi, a named sender, ten at once | By hand |
| Saved whole, sent states, read state for the right person only, deleting one and no other, notices once, pictures, groups, duplicates | `TextsTest`, on the emulator's real store |
| A picture message fetched by Android's own service, kept, and answered to the operator; one cut short keeps its notice and can be asked for again | `TextsTest` with a server on the Mac and the `enabledMMS` override |
| Damaged and random picture messages: 150,000 of them, none crashes | `MmsTest` |
| An independent review's eighteen findings | Tests that catch the faults planted back (row 0, a late report, an empty contact card, a lost notice), and by reading |
| A link with a draft, a link for two people, a sent text recorded as sent, a picture in a conversation | By hand |
| "Reply with message" becomes a notification and nothing is sent | `TextsTest` |

## With a spare phone and SIM

Have Google Messages on it, and a second phone to write from.

- [ ] Before: note an RCS chat. Make Settle the default. What Android's dialog says is as the user guide says it.
- [ ] A text arrives: saved, announced with sound, on the resting card and in Waiting. Screen off; after a restart before the first unlock; with Settle swiped away; with battery saver on.
- [ ] A one-time code from a bank, and a text from an email address or a service name.
- [ ] A long text (over 160 letters) and one in Hindi, both ways.
- [ ] Two SIMs: a text to each is saved with the right SIM; a reply goes out on the SIM the button names.
- [ ] No signal: a text sent says "Sending", then "Not sent". "Send again" sends it once.
- [ ] A blocked number (Android's own list): nothing arrives.
- [ ] A picture message arrives, with and without words; from a group; with a video; mobile data off, then "Get it"; while roaming.
- [ ] Delete one. Open Google Messages: it is gone there, and the others are not.
- [ ] Reject a call with "Reply with message": the phone app sends it, and it is in the conversation. (Or, where the phone app leaves it to Settle, a notification says it is not sent.)
- [ ] Choose "Don't ask again" in Android's dialog, refuse, and ask again: Settle says where to choose it.
- [ ] Make Google Messages the default again: every text, picture message, read state and unfetched notice is there. RCS comes back.
- [ ] Uninstall Settle while it has the role: Android gives it back, and texts arrive.
- [ ] A day of use with nothing missing, against the second phone.
