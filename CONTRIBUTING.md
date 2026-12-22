# Contributing

Thanks for helping out. Please open an issue first for anything bigger than a small fix, so we can agree on the approach.

## Setup

- JDK 21 and Android Studio
- `./gradlew :desktop:run` starts the desktop app
- `./gradlew :android:installDebug` installs on a connected device

## Before opening a pull request

- Run `./gradlew :shared:desktopTest :ui:desktopTest :desktop:test`
- Run `./gradlew spotlessCheck detekt` and fix what they report
- Add new strings to every `values-*` folder, not only English
- Keep one class per file and follow the existing package layout

## Pull request builds

Tests run on every pull request. Installers and APKs are built only after a maintainer adds the `build` label.
