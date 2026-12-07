# Personal sideload signing key

This key signs the personal arm64 APK, both in `.github/workflows/personal-apk.yml` and in a
local `./gradlew :android:assembleRelease` (settings in `signing.properties`).
Every build signed with it installs as an update over the previous one, so keep this file
(and the password below) unchanged. It is only meant for installing the app on your own phone,
not for Play Store or public distribution.

- File: `teledrive-personal.p12` (PKCS12)
- Alias: `teledrive`
- Store / key password: `hIgH3C2dh-wVHzq5bkOxNXxu`
