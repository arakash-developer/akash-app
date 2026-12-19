# Akash for Android

Phone app for Akash: opens the PC's control page (Start/Stop TV, Clipboard, Files, Sound, Display, Power) and updates itself from the GitHub releases.

- Build: open this folder in Android Studio, or run `gradle assembleRelease` (JDK 21).
- Release: automatic. Every push to `main` builds the signed APK and publishes the next version (`android-vX`, `Akash-x.y.z.apk`) on arakash-developer/akash-app-host; installed apps then show Update. Run it by hand from the Actions tab ("Release Android").
- Signing: needs `keystore/` (gitignored; CI gets it from the `KEYSTORE_B64` and `KEYSTORE_PROPERTIES` secrets). Keep a backup; without it the app can never be updated.

The desktop app lives in [akashtv](https://github.com/arakash-developer/akashtv).
