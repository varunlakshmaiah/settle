# Contributing to Settle

Thank you for considering a contribution. Settle is a small, maintainer-led project with
deliberately narrow scope. Please read this guide and [`REQUIREMENTS.md`](REQUIREMENTS.md)
before proposing changes.

## Before you start

- Discuss larger changes in an issue before implementing them.
- Keep changes focused. One concern per pull request is easier to review.
- Preserve Settle's safety model. Changes that can place a call, send a message, open
  another app, or change permissions require extra care and explicit labelled controls.
- Do not add network access. `android.permission.INTERNET` must never be declared, and
  no runtime dependency may require network access.
- Do not build a camera, alarm scheduler, AI assistant, voice layer, web layer, or
  network feature unless `REQUIREMENTS.md` is updated first.

## Development setup

See [docs/BUILD.md](docs/BUILD.md). You do not need Android Studio, a phone, or a
signing key for the normal contributor checks.

## Project rules

- `REQUIREMENTS.md` is the source of truth for behaviour, priorities, safety rules,
  milestones, and open decisions.
- A change that alters behaviour or structure updates the relevant document in the
  same commit.
- User-facing text is plain, in sentence case, and names the real thing being acted
  on.
- Every string exists in both `android/app/src/main/res/values/strings.xml` and
  `android/app/src/main/res/values-hi/strings.xml`.
- Appearance comes from `OneTheme`. Screen code must not contain literal colours,
  fonts, text sizes, or corner radii.
- A new or changed screen must be reviewed in all twelve themes.
- Repositories are the only code that touches Android data APIs. Screens use
  repository interfaces so they can be tested with fakes.
- Text that a ViewModel also holds is drawn with `rememberTyped`, never from a
  collected flow.

## Safety rules

1. A call or SMS is placed only from an explicit tap on a control labelled with the
   action and the person.
2. Contacts, messages, call history, and notification contents are never logged,
   never written to Settle's own disk storage, and never included in crash output.
   The exception is Settle's role as the default SMS app, where texts are written
   to Android's own message store.
3. Each permission is requested only when its screen is first used. Every screen
   must still render, with an explanation, when permission is refused.
4. The escape route to Android's home-app settings must work in every build.
5. Use made-up contacts, messages, notifications, events, and chat apps in tests
   and examples. Never use real personal data, real phone numbers, real messages,
   or real notification contents.
6. Never take the SMS role on an attached personal phone from a script.
7. Never run `connectedAndroidTest` on a machine with a personal phone attached.
   Use `android/device-tests.sh` on an emulator only.

## Tests

Run these before opening a pull request:

```sh
cd android
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew assembleDebugAndroidTest
```

`assembleRelease` produces an unsigned APK when no private signing material is
present. That is expected for contributors.

Device tests run on an emulator only:

```sh
cd android
./device-tests.sh emulator-5554
```

The helper refuses any serial that does not begin with `emulator-`.

## Commit messages

- Reference requirement IDs where applicable, for example `P-4`, `W-2`, or `R-12`.
- Keep commits focused and explain why, not only what.
- Update documentation in the same commit as a behaviour or structure change.

## Pull requests

- Explain the problem and the approach.
- Link related issues and requirement IDs.
- List the checks you ran.
- Confirm that no real personal data, screenshots, logs, or device identifiers
  are included.
- Do not add a contributor licence agreement or code-of-conduct bot without
  maintainer approval.

## Licensing

By submitting a pull request, you agree that your contribution is licensed under
the Apache License, Version 2.0, the same license as Settle. See [LICENSE](LICENSE).

## Language and themes

- Hindi strings belong in `values-hi/strings.xml`.
- Test all user-facing changes in all twelve themes where practical.
- Plain, sentence-case user-facing text. Name the real thing being acted on.

## Maintainer-led project

Settle is maintained on a best-effort basis. There is no guaranteed response
time. The maintainer makes final decisions on scope, safety rules, and releases.