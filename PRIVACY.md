# Privacy policy

**Effective date:** 2026-12-01  
**Project:** Settle, application ID `dev.oneos.launcher`

## Summary

Settle is a local Android launcher. It declares no `android.permission.INTERNET`
and has no accounts, analytics, or app-operated server. Settle itself does not
send your data over a network.

When you choose a call, message, search, share, speech fallback, export, or
other hand-off, data goes to the carrier, Android service, or app you choose
and is governed by that party.

## Permissions

Settle requests sensitive permissions only when the relevant screen is first
used. Every screen still works, with less on it, if permission is refused.

| Permission | Purpose |
|---|---|
| `READ_CONTACTS` | Show contacts and favourites |
| `READ_CALL_LOG` | Show recent calls and missed calls |
| `READ_SMS` | Read texts for conversations and search |
| `CALL_PHONE` | Place a call from an explicit tap |
| `SEND_SMS` | Send a text from an explicit tap |
| `RECEIVE_SMS`, `RECEIVE_MMS`, `RECEIVE_WAP_PUSH` | Used only if you make Settle the default SMS app |
| `POST_NOTIFICATIONS` | Show notification access guidance and related notices |
| `READ_PHONE_STATE` | Choose which SIM is used, on phones with two SIMs |
| `READ_CALENDAR` | Show today's and tomorrow's events |
| `SET_ALARM` | Set alarms and timers in your clock app |
| `REQUEST_DELETE_PACKAGES` | Open Android's own uninstall confirmation |
| `WRITE_SETTINGS` | Rotation and brightness controls, after Android's own approval |
| `RECORD_AUDIO` | Speech input. The phone's on-device recogniser listens; no sound is kept |

Settle also uses Android's notification listener and accessibility services
after explicit user approval. The accessibility service disables window-content
retrieval.

## What Settle stores

Settle stores settings and metadata locally. It does not copy raw contact, call,
message, or notification content into its own persistent files.

Stored data includes:

- Settings and user-authored snippets, links, and aliases
- Contact IDs and related preferences, including favourites and SIM choices
- Seen markers and timestamps
- App usage counts
- Widget IDs and heights
- Crash timestamp and count, and one fault report on the last crash, and one on the last crash while taking in texts (versions, phone model, error kinds and code locations; never error messages, contacts, messages or typed text). It is shared only if you paste it somewhere yourself.
- Local preferences needed for the screens you use

If Settle is the default SMS app, SMS/MMS content and pictures are written to
Android's own message store, as Android requires.

## Speech

Speech input uses your phone's on-device recogniser where available. No sound
is kept. A phone without an on-device recogniser may open Android's own speech
screen, which may use the internet. Settle does not control that fallback.

## Exports

Settings export writes the selected snippets, links, aliases, and preferences
to a document you choose through Android's file chooser. Anyone with that file
can read it. The chosen document provider may have its own storage or sync
behaviour.

## Backup and device transfer

Backup and device transfer are disabled for Settle's own app data. Exported
documents, messages in Android's message store, and other apps are governed by
their own backup and storage rules.

## No accounts or analytics

Settle has no user accounts, no analytics, no advertising, and no
app-operated server.

## Retention and deletion

Settle keeps local settings and metadata until you clear app data, uninstall
Settle, or delete the relevant item. Restarting the phone clears in-memory
search history. Exported documents remain where you saved them.

## Changes

This policy may change as Settle changes. The effective date above records
the current version.

## Contact

Report privacy questions or concerns through GitHub's private vulnerability
reporting feature, as described in [SECURITY.md](SECURITY.md).