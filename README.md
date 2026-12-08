# <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Aurora Store logo" width="36" height="36" align="top"> Aurora Store TV

A community-maintained Android TV adaptation of [Aurora Store](https://gitlab.com/AuroraOSS/AuroraStore), maintained by **Mindmatrix-07**.
Browse the Google Play catalog with a remote or touch input, manage accounts,
and install or update apps using the installer that fits your device.

**Unofficial fork.** This project is not affiliated with or endorsed by Aurora OSS,
Google, or the developers of apps shown in the catalog. The interface source is
licensed **GPL-3.0-or-later**; upstream authorship and notices are retained.

[Download the latest release](https://github.com/MindMatrix-07/Aurora-Store-TV/releases/latest) ·
[Release notes](https://github.com/MindMatrix-07/Aurora-Store-TV/releases) ·
[Report an issue](https://github.com/MindMatrix-07/Aurora-Store-TV/issues)

## Screenshots

![Home with featured suggestions and horizontal app rows](docs/screenshots/home.png)
![App details and installation controls](docs/screenshots/app-details.png)
![Built-in ADB installer setup](docs/screenshots/adb-installer.png)

These supplied captures show the TV interface. Third-party catalog content and
artwork remain the property of their respective owners. The Accounts capture
was intentionally excluded; Accounts has since been redesigned.

## Features

- Remote and touch navigation with clear focus outlines.
- Apps and games, search, and a featured carousel that takes turns across loaded sections.
- Compact app details, screenshots, ratings, download progress, and updates.
- Anonymous and Google accounts; supported microG account integration.
- Aurora settings, installer selection, update restrictions, languages, and app lock.
- Optional **Show Android TV apps only** filter under Settings → Security.
- **Built-in ADB (TCP)** installation for compatible devices, without a Shizuku app/server.

## Install

1. Download the APK from [Releases](https://github.com/MindMatrix-07/Aurora-Store-TV/releases/latest).
2. Open it on your Android TV device and follow Android's installation prompts.
3. Complete onboarding and choose an account and installer.

Requires Android 6.0 (API 23) or newer. The stable package is `com.aurora.store.tv`.
Earlier debug builds use `com.aurora.store.tv.debug`: the stable app installs
separately, so configure its accounts again. Future stable updates require the
same signing identity. APK checksums and the certificate fingerprint accompany
each release. The release APK does not use the public AOSP debug key.

### Built-in ADB

Select **Settings → Installation → Installation method → Built-in ADB (TCP)**.
Enable network debugging using your firmware's controls, use a loopback address
(default `127.0.0.1`) or the current device's own address and its actual TCP port,
and approve Aurora's debugging key. Then test and select the installer.

This mode uses authorized Android shell access to stream APKs and split APKs
into package-manager sessions. It does not patch system files, enable debugging,
or override package-manager policy. Legacy ADB TCP is unencrypted: use a trusted
connection and disable debugging when no longer needed. Wireless pairing/TLS
is not implemented. Reboots may require re-enabling network debugging.

## Compatibility and known limitations

- A TV interface does not make every catalog app compatible with a remote or TV.
- TV-only mode requests Play’s TV catalog. Search and phone-only chart APIs are restricted to discovered TV catalog entries or explicit TV metadata; this can omit compatible apps. Changing this setting restarts the store to discard the previous catalog’s cached pages.
- Google login depends on Google accepting the embedded flow and the device's WebView.
- Installer support depends on firmware and permissions. Built-in ADB has protocol tests, but live Jio/STB installation is not independently verified by this project.
- Physical-device focus, accessibility and scroll frame rates still need broader testing.
- The fork has no self-update feed; install store updates from this repository's releases.

## Build and contribute

Use JDK 21, Android SDK 37 and the checked-in Gradle wrapper:

```sh
bash ./gradlew :app:assembleTvDebug :app:testTvDebugUnitTest :app:lintTvDebug
```

A production APK uses `:app:assembleTvRelease` and your own private signing key.
See [build, provenance and signing instructions](FORK.md),
[contribution guidelines](CONTRIBUTING.md), and [security reporting](SECURITY.md).
Source archives exclude secrets and build output. Initialize Git after extracting
an archive because the upstream build reads commit metadata.

## Credits and licensing

Based on Aurora OSS Aurora Store. Credit remains with Aurora OSS, Rahul Kumar
Patel, The Calyx Institute, translators, and all other upstream contributors.
Mindmatrix-07 maintains this TV fork. Development uses AI assistance; maintainers
remain responsible for review, testing and releases.

Read [LICENSE](LICENSE), [LICENSES](LICENSES), [third-party notices](THIRD_PARTY.md), [fork provenance](FORK.md),
[TV privacy notes](POLICY-TV.md), [upstream privacy information](POLICY.md), and [upstream disclaimer](DISCLAIMER.md).
The [historical upstream README](docs/upstream/README.md) is retained for attribution;
its official downloads and signing fingerprints do not describe this fork.
Supplied screenshots have a [separate notice](LICENSES/LicenseRef-Documentation-Screenshots.txt)
covering the captures, without relicensing third-party artwork.
