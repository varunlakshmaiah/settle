# Security policy

## Supported versions

Security fixes are made for the latest release and the current `main` branch.
Older releases may receive fixes at the maintainer's discretion.

| Version | Supported |
|---|---|
| 0.13.1 | Yes |
| Earlier releases | No |

## Reporting a vulnerability

Please report security vulnerabilities privately using GitHub's private
vulnerability reporting feature:

https://github.com/varunlakshmaiah/settle/security/advisories/new

Do not open a public issue for a suspected vulnerability. Include enough
detail to reproduce the problem, but do not include real personal data.

## Safe research

- Do not use real contacts, phone numbers, call history, SMS/MMS contents,
  notification contents, screenshots, logs, or device identifiers.
- Use made-up data and an emulator.
- Do not take the SMS role on an attached personal phone.
- Do not run `connectedAndroidTest` on a machine with a personal phone
  attached.
- Do not attempt to bypass device-test guards or release-signing controls.
- Do not test against real phone numbers or carrier services.

## Coordinated disclosure

Please allow reasonable time for a fix before public disclosure. The
maintainer will acknowledge and address reports on a best-effort basis. There
is no guaranteed response time or bounty.

## Security design notes

Settle declares no `android.permission.INTERNET`. It has no accounts,
analytics, or app-operated server. Calls, messages, searches, shares, exports,
and speech fallback may hand data to another app, Android service, or carrier
and are governed by that party.

Release artifacts are signed with the maintainer's private key. Published
releases include a SHA-256 checksum and the public certificate fingerprint
for verification. Private keys and signing passwords are never stored in this
repository.