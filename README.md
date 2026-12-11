<p align="center">
  <img src="./koler/src/main/ic_launcher-web.png" width="160" height="160" alt="Rekoler icon">
</p>

<h1 align="center">Rekoler</h1>

<p align="center"><b>Another phone app revived.</b></p>

Rekoler is a free and open source Android dialer, revived from
[Koler](https://github.com/Chooloo/koler) by Chooloo. The original project went
quiet; Rekoler picks it up, modernises it and keeps it libre under the GPL-3.0.

> **Alpha.** This is early software. Test it before you make it your default
> phone app, and keep your stock dialer installed.

## What's new compared with Koler

- Material 3 look across the main screen, contacts, recents, contact card,
  dialpad, settings and the in-call screen.
- Recents grouped by Today, Yesterday and date, with call-type icons and a
  one-tap call back button.
- Contacts with favourites first, coloured letter avatars and fast scrolling.
- Call screen with clear labelled controls, a caller avatar fallback, hold,
  swap, merge and audio routing.
- Edge-to-edge layout, larger touch targets and TalkBack labels throughout.
- Up-to-date toolchain: AGP 9, Kotlin 2, compileSdk 37, Material Components 1.14.

## Install

Download the latest APK from
[Releases](https://github.com/abusayed0206/rekoler/releases).

- Application ID: `dev.abusayed.rekoler`. It installs next to Koler or any
  other dialer; nothing is replaced.
- Alpha builds are **debug-signed**. Later builds signed with a release key
  will need a fresh install.
- To use it for calls, open Rekoler and accept the "default phone app" prompt.

## Build

Builds run on GitHub Actions (`.github/workflows/build.yml`): debug APKs, unit
tests and lint on every push. Pushing a `v*` tag runs
`.github/workflows/release.yml`, which publishes a pre-release with the APKs.

Locally, with JDK 17+ and the Android SDK:

```sh
./gradlew :koler:assembleDebug
./gradlew :chooloolib:testDebugUnitTest
```

The code layout is described in [CLAUDE.md](CLAUDE.md), and the current state,
known issues and next steps are in [HANDOVER.md](HANDOVER.md).

## Credits

Rekoler is built on Koler by [Chooloo](https://github.com/Chooloo) and its
contributors, and on its community translations. All credit for the original
app goes to them.

## License

[![GNU GPLv3](https://www.gnu.org/graphics/gplv3-127x51.png)](https://www.gnu.org/licenses/gpl-3.0.en.html)

Rekoler is licensed under the GNU General Public License v3.0, like Koler.
