<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Aurora Store logo" width="88" height="88">
</p>
<h1 align="center">Aurora Store TV</h1>
<p align="center"><strong>Your apps. Your remote. Your big screen.</strong></p>
<p align="center">Browse apps and games, manage accounts, and choose how you install.<br>A community-maintained Android TV adaptation of Aurora Store.</p>
<p align="center">
  <a href="https://github.com/MindMatrix-07/Aurora-Store-TV/releases/latest"><strong>Download APK</strong></a> ·
  <a href="docs/FEATURES.md">All features</a> ·
  <a href="https://github.com/MindMatrix-07/Aurora-Store-TV/releases">Release notes</a> ·
  <a href="https://github.com/MindMatrix-07/Aurora-Store-TV/issues">Report an issue</a>
</p>
<p align="center"><strong>Android 6.0+</strong> &nbsp; · &nbsp; <strong>GPL-3.0-or-later</strong></p>

---

## Made for the big screen

Aurora Store TV brings the Aurora Store experience to Android TV and compatible set-top boxes: horizontal app rows, a fading featured carousel, clear remote focus, compact app details, and touch-friendly controls.

Maintained by **[Mindmatrix-07](https://github.com/MindMatrix-07)**. Based on **[Aurora OSS Aurora Store](https://gitlab.com/AuroraOSS/AuroraStore)**.

> **Independent community fork.** This project is not endorsed by Aurora OSS or the catalog service provider. Upstream authorship, copyright and license notices are preserved.

## Take a look

<p><img src="docs/screenshots/home.png" alt="TV home screen with featured apps and horizontal browsing rows" width="100%"></p>
<table>
  <tr>
    <td width="50%"><img src="docs/screenshots/app-details.png" alt="App details with installation controls and screenshot gallery" width="100%"></td>
    <td width="50%"><img src="docs/screenshots/adb-installer.png" alt="Built-in ADB connection setup" width="100%"></td>
  </tr>
  <tr><td align="center"><strong>Explore before you install</strong></td><td align="center"><strong>Choose your installation method</strong></td></tr>
</table>

Screenshots show the TV interface; labels and layouts may evolve between releases. Catalog images, app names and artwork belong to their respective owners. [Screenshot notice](LICENSES/LicenseRef-Documentation-Screenshots.txt).

## Everything at a glance

| Area | What you can do |
| --- | --- |
| **TV navigation** | Browse with a D-pad, select with a remote, or use touch/mouse input. Clear focus outlines, icon actions and restored app focus support navigation. |
| **Discovery** | Browse Apps and Games, scroll horizontal rows, load more results, and watch featured suggestions fade between unique apps from all loaded sections. Rotation pauses while the featured action is focused or the page is inactive. |
| **TV-only catalog** | Switch to Play’s TV feed under Security. TV and general catalogs keep separate state, and the setting applies without restarting the app. |
| **Device-compatible discovery** | Under Security, enable **Show device compatible apps only** to hide unavailable or unverified results using real device ABI/API information and Play availability. It works alongside TV-only mode; initial loading may take longer. |
| **Search** | Search by app name, keyword or exact package name, with suggestions, paged results and D-pad navigation between the field and results. |
| **App details** | See a TV badge for identified TV apps, version information, available size/date/download metadata, pricing and ads labels, changelog, expandable description, screenshots, ratings and reviews. Availability depends on the listing. |
| **Installation** | Choose the session installer, built-in ADB TCP, Shizuku, root or other supported upstream integrations, depending on device capabilities. APK and split-package handling are retained. |
| **Downloads** | Real device ABI/Android-version reporting and catalog-matched compatibility retries for eligible free apps. Track progress and status, cancel active work, retry failed/cancelled downloads, install ready downloads and open their app details. |
| **Updates** | Check for updates, update individual apps or all eligible apps, cancel queued work, review permission/tracker changes where available, and manage ignored updates. |
| **Accounts** | Use anonymous or personal accounts, add supported device accounts through microG, select an active account, refresh sessions, remove accounts or sign out. |
| **Preferences** | Manage permissions, installation, languages, appearance, notifications, networking, update scheduling/restrictions and security. Open **Settings → Spoof Manager** for device profiles and configuration import/export. |
| **Security & provenance** | Use supported app-lock authentication, confirm external links, inspect release checksums/public certificates, and access matching source and license notices. |

**[Explore the complete feature guide →](docs/FEATURES.md)** — controls, installer requirements, account behavior and every settings category.

## Get started

**Setting up a new device? Read the [first-time installation and ADB setup guide](docs/SETUP.md).** It covers ordinary installation, devices with blocked installer prompts, computer-assisted setup and connection errors.

1. Open **[Latest release](https://github.com/MindMatrix-07/Aurora-Store-TV/releases/latest)** and download the `Aurora-Store-TV-<version>.apk` asset.
2. Install it on your Android TV device using an installation method your firmware permits.
3. Complete onboarding, choose an account, review permissions and select your preferred installer.
4. Use **Apps**, **Games**, **Search** and **Updates** from the top navigation. The gear opens settings; the profile icon opens accounts.

| Requirement | Detail |
| --- | --- |
| Android | 6.0 / API 23 or newer |
| Stable package | `com.aurora.store.tv` |
| Input | Remote/D-pad, touch or mouse |
| Connectivity | Internet for catalog access and downloads |
| Store updates | Download new versions from this repository’s releases |

Existing stable installations can update with the same signing identity while retaining their app data. Older development APKs use `com.aurora.store.tv.debug` and install separately.

### Pick an installer

| Method | Requirements / behavior |
| --- | --- |
| **Session installer** | Android package-install sessions, including split APKs. Firmware confirmation and installation permission may be required. |
| **Built-in ADB (TCP)** | Authorized legacy debugging connection to the same device. No separate Shizuku app/server is needed for this mode. |
| **Shizuku** | A supported, running Shizuku service and authorization. |
| **Root** | Root access granted to Aurora. |
| **Other upstream methods** | Availability depends on installed services, device-owner status and firmware. The installer picker shows applicable options; legacy methods retain their upstream limitations. |

**Built-in ADB setup:** Settings → Installation → Installation method → Built-in ADB (TCP). Aurora automatically looks for an existing legacy connection on this device. Select **Connect to this device** and approve Aurora’s key if prompted. **Search again** retries detection; **Manual address and port** handles custom setups. Detection does not enable debugging or support wireless pairing/TLS.

USB debugging alone does not enable TCP access. Follow the [step-by-step setup guide](docs/SETUP.md#option-2-enable-legacy-tcp-debugging-from-an-authorized-computer) if your device requires a computer to enable it.

ADB mode uses authorized shell access and raw binary streams for package-manager sessions. It preserves its own app-private identity outside backups and reports failures explicitly. Legacy ADB TCP is unencrypted: use a trusted connection and disable debugging when finished. Wireless pairing/TLS is not implemented. Firmware may require debugging to be re-enabled after a reboot.

## Know before you install

- A TV interface or TV catalog listing does not guarantee every app will work with a remote or be downloadable for your device profile, account and region.
- TV-only search is limited to discovered TV catalog entries or explicit TV metadata, so some compatible apps may be omitted.
- Personal-account login depends on the account provider accepting the embedded sign-in flow and the device’s WebView.
- Installer permissions and firmware policy still apply. Built-in ADB cannot enable debugging or override package-manager restrictions.
- Test coverage varies by release. Check the release notes and manifest for the exact build, test and device-verification status; the latest patch does not claim completed end-to-end installation testing.
- The fork has no automatic store self-update feed. Get updates from this repository’s releases.

## Build, contribute and get help

Use **JDK 21**, **Android SDK 37** and the included Gradle wrapper:

```sh
bash ./gradlew :app:assembleTvDebug
```

A production APK uses `:app:assembleTvRelease` with your own private signing configuration. Source archives exclude private release signing credentials and build output. Initialize Git after extracting an archive because the upstream build reads commit metadata.

- [Build, signing and fork provenance](FORK.md)
- [Contribution guidelines and verification commands](CONTRIBUTING.md)
- [Bug reports](https://github.com/MindMatrix-07/Aurora-Store-TV/issues/new/choose)
- [Private security reporting](SECURITY.md)
- [TV privacy notes](POLICY-TV.md) and [upstream privacy policy](POLICY.md)

## Credits and license

Aurora OSS, Rahul Kumar Patel, The Calyx Institute, translators and upstream contributors created the foundation of this project. **Mindmatrix-07** maintains the TV fork. Development uses AI assistance; maintainers remain responsible for review and releases.

Licensed **GPL-3.0-or-later**. Releases provide the matching app source, exact GPL dependency source, available third-party notices, checksums and a public signing certificate. Private release signing keys are never distributed.

[License](LICENSE) · [License texts](LICENSES) · [Third-party components](THIRD_PARTY.md) · [Upstream disclaimer](DISCLAIMER.md) · [Historical upstream README](docs/upstream/README.md)
