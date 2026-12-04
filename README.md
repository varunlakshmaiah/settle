# Settle

A calm Android launcher. The home screen shows a clock and one card. Four swipes reach the phone's core functions:

| Swipe | Opens | Purpose |
|---|---|---|
| Up | Type | Search apps and contacts, run commands such as `timer 10` |
| Right | People | Calls, SMS, and contacts, grouped per person |
| Down | Waiting | Missed calls, unread texts, and notifications |
| Left | Camera | Your phone's own camera app |

People, Waiting, and Type are built into the launcher. The camera and clock remain with your phone's own apps.

Settle has twelve themes: Serif (the default, whose tone shifts with the time of day), Classic, Mono, Ink, Blocks, Ticket and Plain for bright daylight, Garden for warmth, Clear for the largest text, Bloom for soft pastels, Wallpaper colours, and Schematic for a light technical-drawing look.

Settle declares no `android.permission.INTERNET`. It has no accounts, analytics, or app-operated server. Actions you choose, such as calls, messages, searches, shares, exports, or speech fallback, are handled by the carrier, Android service, or app you choose.

## Status

Prototype 1 is complete in source and has been tested on an emulator with made-up data. Milestones M2 to M5 have not yet passed their hand checks on a real phone. The default-SMS role is available only after explicit user opt-in and is not recommended for daily use until the spare-phone checks in `docs/sms-checklist.md` pass.

Current release: **0.13.2** (`versionCode` 19), published as a signed APK on GitHub Releases.

## Privacy and security

- Settle does not declare the Internet permission.
- Settle stores settings and metadata locally. It does not copy raw contact, call, message, or notification content into its own persistent files.
- When Settle is the default SMS app, SMS/MMS content is written to Android's own message store.
- Speech recognition uses your phone's on-device recogniser where available; a phone without one may open Android's own speech screen, which may use the internet.
- Settings export writes the selected snippets, links, aliases, and preferences to a document you choose.
- Backup and device transfer are disabled for Settle's own app data. Exported documents and other apps are governed by their own storage and backup rules.

See [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md).

## Documents

| File | What it covers |
|---|---|
| [docs/USER-GUIDE.md](docs/USER-GUIDE.md) | Every feature and how to use it |
| [REQUIREMENTS.md](REQUIREMENTS.md) | What to build, priorities, safety rules, milestones, open decisions, and later work |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Modules, navigation, phone and SMS approach, permissions |
| [PRODUCT.md](PRODUCT.md) | Product truth used by design tooling |
| [docs/DESIGN.md](docs/DESIGN.md) | The twelve themes: colours, type, shape, layouts, and mockup ownership |
| [design/reference/](design/reference/) | Source markup for the UI mockups |
| [docs/BUILD.md](docs/BUILD.md) | Portable contributor build instructions |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to contribute |
| [SECURITY.md](SECURITY.md) | Supported versions and private vulnerability reporting |
| [PRIVACY.md](PRIVACY.md) | Privacy policy and local data handling |
| [CHANGELOG.md](CHANGELOG.md) | Release history |
| [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) | Third-party licenses and notices |

## Building

See [docs/BUILD.md](docs/BUILD.md). A phone is not required for the normal contributor checks.

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request. Please use made-up data in tests and reports, and never include real contacts, messages, call history, notification contents, screenshots, or device logs.

## Security

Please report vulnerabilities privately using GitHub's private vulnerability reporting feature. See [SECURITY.md](SECURITY.md).

## Support

Support is best effort and volunteer-led. There is no guaranteed response time. Public issues are appropriate for bugs and feature discussion; vulnerabilities must be reported privately.

## License

Settle's own code, documentation, designs, and original artwork are licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

Fonts, icons, and libraries retain their own licenses. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).