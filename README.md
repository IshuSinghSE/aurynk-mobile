<div align="center">

<img src="store/play/icon-512.png" width="112" alt="Aurynk icon">

# Aurynk for Android

**Your Android phone, connected to your Mac.**

Notifications, files, clipboard and more, over your own Wi‑Fi. No account, no cable.

![Android 6.0+](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin and Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Licence: GPL](https://img.shields.io/badge/licence-GPL--2.0%20%7C%203.0-blue)

<br>

<img src="store/play/phone-screenshots/01-home.png" width="24%" alt="Connected to a Mac">
<img src="store/play/phone-screenshots/02-features.png" width="24%" alt="Feature switches">
<img src="store/play/phone-screenshots/03-discover.png" width="24%" alt="Finding a computer">
<img src="store/play/phone-screenshots/04-pairing.png" width="24%" alt="Pairing">

</div>

## Features

| | Feature | What it does |
|---|---|---|
| 🔔 | **Notifications** | Read, reply to and dismiss phone notifications on your Mac |
| 📁 | **Files and links** | Send them from phone to Mac and back |
| 📋 | **Clipboard** | Copy on one device, paste on the other |
| 🎵 | **Media controls** | Control what is playing on your phone from your Mac |
| 🗂️ | **Phone files** *(Beta)* | Browse and manage phone files in Finder. Off by default |
| 🔊 | **Find my phone** | Ring your phone from your Mac |
| 🔋 | **Battery** | See your phone's charge on your computer |
| 📡 | **Ping** | Check the two devices can reach each other |

## Getting started

1. Install Aurynk on your Mac and on your phone.
2. Put both on the same Wi‑Fi network.
3. Open both apps, choose your computer on the phone, and request pairing.
4. Check that the code matches, then accept.

If the computer does not appear, use **Settings › Add by IP address**.

## Privacy

Your data goes directly between your phone and your computer, over an encrypted connection. The app has no accounts, ads or analytics. A computer can do nothing until you pair it, and you can switch off any feature.

## Build

You need JDK 17 and the Android SDK.

```bash
./gradlew testDebugUnitTest   # unit tests
./gradlew assembleDebug       # debug APK
./gradlew assembleFast        # optimised APK, signed with the debug key
```

The release bundle is signed with a key kept **outside this repository**. Point the build at a properties file holding `storeFile`, `storePassword`, `keyAlias` and `keyPassword`:

```bash
./gradlew bundleRelease -Paurynk.signing=/path/to/key.properties
```

Without it, the release build is left unsigned. Never commit keys or passwords here.

The store listing and its images are in [`store/play`](store/play).

## Contributing

This is a fork of [KDE Connect for Android](https://invent.kde.org/network/kdeconnect-android). To make KDE's updates easy to merge:

- Keep changes small, and in new files where possible.
- Merge from upstream; do not rebase or force-push.
- Keep KDE's licence files and copyright notices.

Aurynk ships only some KDE Connect features; see `shippedPlugins` in [`PluginFactory.kt`](src/main/java/org/kde/kdeconnect/plugins/PluginFactory.kt).

## Credits and licence

Built on [KDE Connect](https://kdeconnect.kde.org/) by the KDE community. Icons by [Lucide](https://lucide.dev/) (ISC).

Licensed under the [GNU GPL v2](https://www.gnu.org/licenses/old-licenses/gpl-2.0.html) or [v3](https://www.gnu.org/licenses/gpl-3.0.html); see [`COPYING`](COPYING) and [`LICENSES`](LICENSES).

Aurynk is not affiliated with or endorsed by KDE or Google.
