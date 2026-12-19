# Akash for Android

Phone app for Akash: opens the PC's control page (Start/Stop TV, Clipboard, Files, Sound, Display, Power) and updates itself from the GitHub releases.

- Build: open this folder in Android Studio, or run `gradle assembleRelease` (JDK 21).
- Release: raise `versionCode`/`versionName` in `app/build.gradle`, then run `.\release.ps1`. It publishes `Akash-x.y.z.apk` on arakash-developer/akashtv-app-host with the tag `android-vX`.
- Signing: needs `keystore/` (gitignored). Keep a backup; without it the app can never be updated.

The desktop app lives in [akashtv](https://github.com/arakash-developer/akashtv).
