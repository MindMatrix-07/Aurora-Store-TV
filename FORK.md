# Aurora Store TV fork

Modified on **2026-12-07** by the Aurora Store TV fork contributors.
This is an independent, modified fork of Aurora Store, distributed under
**GPL-3.0-or-later**. The retained [LICENSE](LICENSE) contains GPL version 3;
the upstream SPDX notices specify the option to use a later version.

## Provenance and modifications

Upstream repository: <https://gitlab.com/AuroraOSS/AuroraStore.git>.
These are the exact locally recorded upstream commits, resolved with
`git rev-parse` on 2026-12-07, rather than claims about the latest remote state:

| Reference | Commit | Role |
| --- | --- | --- |
| `upstream/master` | `bcd6a76bf5131e9ef12615bfb008fb7483ad2621` | Imported base of this fork's current master |
| `upstream/feat/tv-variant` | `837fbe895e9ce5a80c91e4274c2f9b6498902043` | Source of the TV flavor being ported |

```powershell
git rev-parse upstream/master
git rev-parse upstream/feat/tv-variant
```

The fork ports the upstream TV flavor onto the current base and APIs, with
a dark Play Store style interface, top navigation, featured app, browsing rows,
search, details, downloads, updates, permission handling, and About notices.
It also routes notification entry points into TV screens and disables the
official phone self-update feed for the independent TV package. It also fixes
the storage-settings fallback below Android 11 and migrates existing locale
tests to the current language APIs. This is an
initial TV implementation; device QA and full phone-feature parity remain
outstanding. See [the design notes](android%20tv%20play%20store%20design.md).

AI disclosure: OpenAI Codex assistance is used for this fork's development,
including drafting these documents and the CI workflow. Maintainers remain
responsible for reviewing, testing, and approving changes; AI assistance is
not evidence of correctness or legal verification.

## Development build 2

The TV flavor now has its own version code 78 and version suffix `-tv-dev.2`.
Core update preferences and permission shortcuts are accessible through Settings.
Accounts supports session refresh, additions, active-account changes, removal,
and sign-out with confirmations. Active-account changes reconcile the DB and
legacy preferences before restarting the TV launcher so old catalog state is
not retained. Personal Google login reuses Aurora's existing authentication
helpers through a TV WebView screen or supported microG device accounts.
The web flow checks the exact HTTPS Google account origin before reading login
results, adds no credential logging, keeps tokens out of UI state, and reports unavailable
WebView or failed sign-in. Live Google/microG login remains device-unverified.

The header keeps four browsing tabs and Settings, with Accounts/About nested
inside Settings. Focus restoration and recovery of a search after process death
are improved. Query cancellation also cancels the old paging producer. New
unit and instrumentation tests cover update scheduling, login input validation,
header navigation, and settings controls. AI assistance continues to be used.

## Development build 3

Version code 79, version suffix `-tv-dev.3`. The TV settings entry now reuses the
upstream settings screens and controllers, replacing the limited development-2
settings implementation. Installation → Installation method exposes upstream
Shizuku/Sui support when a supported provider is installed; its service must be
running and permission granted to select it. The existing installer fallback
behavior is retained. Other provider-dependent options follow upstream availability.

The shared screens gain TV-only focus outlines, while retaining touch controls.
TV buttons/cards use Material3 pointer and keyboard interactions and no focus
scaling; primary onboarding actions are compact. Search explicitly routes Down
from the text field into loaded results and focuses results after submission.
The details screen has fixed Back/Downloads actions and restores the complete
header when its install control receives focus. The greeting is “Welcomes You”.
Google sign-in host chrome is compact, with optional help and a fit-to-width web
viewport; Google’s page, code and assets are not modified or bundled.

The new TV download manager is linked from Settings and app details, observes
Aurora’s real download records and uses its cancellation, retry and preferred
installer helpers. It shows state, progress, total size, speed and actions.
Optional tracker/permission warnings now review individual and bulk updates
before enqueueing; dismissed requests are omitted. Settings for appearance,
default tab, For You and app lock now affect the TV activity. The microG opt-out
also hides the TV Accounts device-account additions.

New instrumentation tests exercise search Down/Select, settings category
navigation, touch activation without button expansion, download-state actions,
and permission-review confirmation. These require a connected device to run;
compiling their APK does not establish runtime correctness. Live Google login,
Shizuku permissions/installation and visual fidelity remain unverified.

## Development build 4

Version code 80, version suffix `-tv-dev.4`. Home navigation displays the original
colored `ic_logo_alt` artwork in place of the text wordmark. App details use a
single title inside a compact header panel, a separately aligned install action,
smaller screenshot thumbnails and consistent content margins. Unavailable
version/size/date metadata is omitted instead of showing misleading zero values
or empty badges. Existing download, installer, touch and remote behavior is retained.
The details Back action is also available during loading or failure. Device
screenshots of this revision are still needed to verify its final appearance.

## Identity, attribution, and signing

This fork is not an official Aurora OSS or Google release. Google, Google Play,
Aurora OSS, and the upstream Aurora Store maintainers do not sponsor or endorse
this fork; names and visual references do not imply affiliation or approval.
The upstream README is retained in docs/upstream/README.md for project history and
attribution; the obsolete phone screenshot gallery is omitted. Its download links, support channels, and certificate fingerprints
describe upstream, not this fork. **No official upstream release fingerprint
applies to this fork.**

The TV release application ID is `com.aurora.store.tv`. With the current Gradle
debug suffix, `tvDebug` installs as `com.aurora.store.tv.debug`; the source
namespace remains `com.aurora.store`.

Use a fork-owned private release signing key for releases, retain it securely
for compatible updates, and publish the fork release certificate's SHA-256
fingerprint with each distribution. The existing release configuration reads
the root `signing.properties` file (`KEY_ALIAS`, `KEY_PASSWORD`, `STORE_FILE`;
the current configuration uses `KEY_PASSWORD` for both key and store passwords).
Keep signing credentials and private keystores out of version control and CI
artifacts. Never use upstream release credentials or the bundled public AOSP
test key for fork releases. Current debug builds use that public test key and
are for testing only; CI does not provision a release signing key.

Retain upstream copyrights, author attributions, SPDX headers, REUSE metadata,
license texts, and warranty notices, including credits to Aurora OSS, Rahul
Kumar Patel, The Calyx Institute, translators, and other credited contributors.
Fork notices supplement those credits and do not replace them.

## Updating the TV fork

The TV flavor's self-update worker skips the official Aurora phone update feed
because its APKs have a different package identity and signing certificate.
Until a fork-owned update feed is implemented, install TV fork updates manually
from the fork's distribution location. Use an APK with the same application ID
and signing certificate as the installed fork build for an in-place update.
Upstream defaults remain unchanged for the other flavors. This concerns updates
to the store itself, not updates to apps managed through the store.

## Build and checks

### Development build 2 validation

Validated on 2026-12-07: version `4.8.5-tv-dev.2`, version code 78, package
`com.aurora.store.tv.debug`, minimum SDK 23. Both the app APK and its
instrumentation-test APK built successfully. Unit tests: **21 passed, 2 skipped**
(the skipped tests require a Play-served frosting fixture). Android lint passed
offline with **0 errors and 219 warnings**. Kotlin style and REUSE checks passed;
REUSE covers 1,506 source/document files. The APK signature verifies with the
existing public AOSP test key, allowing updates over the initial debug build.

APK SHA-256: `9ce2f5ff6140d7e68c9ed705f6c424844a928702856ca1d4befc7c7ab68a0c18`.
Local deliverables are `dist/aurora-store-tv-dev2-debug.apk` and
`dist/aurora-store-tv-dev2-source.zip`. The snapshot contains the tested source;
its build uses the recorded Git metadata plus these working-tree changes.
Instrumentation tests compiled but were not executed because no TV/emulator is
connected. Google WebView sign-in, microG consent, restart behavior, and visual
focus still require validation on TV firmware. No production release is claimed.

The GitHub workflow also overrides setup-android's default package list with
`platform-tools`; the first remote run failed trying to install the retired
`tools` package before reaching compilation. The updated workflow is subject to
its next GitHub Actions run.

### Initial development build

Local validation on 2026-12-07 produced a signed TV debug APK. Its package is
`com.aurora.store.tv.debug`, version `4.8.5-tv` (77), minimum SDK 23.
The APK signature and merged TV launcher manifest were verified. The unit-test
reports contain 9 passed tests and 2 skipped frosting-fixture tests. Kotlin
style checks passed, and REUSE found copyright/license information for all
1,492 files. Android lint passed offline with **0 errors and 212 warnings**,
and the instrumentation-test APK compiled successfully. The combined app build,
test-APK build, unit-test, and lint invocation completed successfully. No TV or
emulator is connected; instrumentation-test execution,
end-to-end authentication/install behavior, and visual fidelity are unverified.

The initial build needed JDK 21 installed. A later combined verification run
exhausted native memory after APK generation and unit tests. On constrained
machines use a single worker, compile Kotlin in-process, and allow a 512 MB
JVM code cache; local offline lint
avoids unrelated online dependency-version lookups. These are execution options,
not lowered compiler or lint requirements.

Install JDK 21 and Android SDK command-line tools. Set `JAVA_HOME` to JDK 21
and configure the SDK through `ANDROID_HOME` or an untracked `local.properties`.
The inspected project targets and compiles SDK 37 with minor API level 0.
It does not explicitly set `buildToolsVersion`; this fork's CI explicitly
installs Build Tools 37.0.0 alongside platform 37 and platform tools:

```powershell
sdkmanager "platform-tools" "platforms;android-37.0" "build-tools;37.0.0"
sdkmanager --licenses
.\gradlew :app:assembleTvDebug lintTvDebug testTvDebugUnitTest
```

Use the checked-in Gradle wrapper. On Linux, the equivalent invocation is
`bash ./gradlew :app:assembleTvDebug :app:lintTvDebug :app:testTvDebugUnitTest`.
Successful builds write the APK under `app/build/outputs/apk/tv/debug/`; lint reports are under
`app/build/reports/`, unit-test HTML under
`app/build/reports/tests/testTvDebugUnitTest/`, and test XML under
`app/build/test-results/testTvDebugUnitTest/`.

[GitHub TV CI](.github/workflows/android-tv.yml) runs on pushes, pull requests,
and manual dispatch. It builds, lints, tests, and uploads debug APKs with the
matching tracked source snapshot, plus available reports even after a failed
check. It does not publish releases. CI artifacts expire after 14 days; that
temporary retention is not a source-hosting plan for later redistributions.

For lower memory use on Windows:

```powershell
.\gradlew :app:assembleTvDebug :app:assembleTvDebugAndroidTest :app:testTvDebugUnitTest :app:lintTvDebug --no-daemon --max-workers=1 '-Dorg.gradle.jvmargs=-Xmx1536m -XX:ActiveProcessorCount=2 -XX:ReservedCodeCacheSize=512m' '-Pkotlin.compiler.execution.strategy=in-process'
```

The local source snapshot contains the working-tree changes based on the
recorded upstream commit; it is not a tagged fork release. Commit and review
those changes before publishing a release. A source ZIP excludes `.git`; after
extracting, initialize a Git repository and make a local commit before invoking
the wrapper, because the upstream build reads Git metadata. That local commit
changes build metadata; the ZIP is a buildable source snapshot, not a claim of
byte-for-byte reproducibility.

The tested debug APK has SHA-256 `3e1ed4bcd950376c1db917c7bcb14cf5c4811bcdc2498953c158ceaae1fc7e69`
and is signed with the bundled public AOSP test key. It is a testing artifact,
not a privately signed production release. The supplied
`dist/aurora-store-tv-source.zip` captures its source files and these documents.

## Redistributing source and APKs

The following operational guidance is based on the retained LICENSE, especially
sections 1, 4, 5, and 6. It is not a legal verification of this fork.

1. Keep LICENSE, LICENSES/, applicable third-party licenses, copyright and SPDX
   notices, attribution, and warranty disclaimers with source distributions.
   License the covered modified work as a whole under GPL-3.0-or-later; preserve
   applicable licenses for separately licensed components. Keep prominent
   modification notices and dates current, including notices in modified files
   where appropriate. Preserve applicable interactive legal notices.
2. For every distributed APK, record the exact fork commit and any additional
   patches, and provide its complete machine-readable Corresponding Source:
   the modified source, required interfaces, build and installation scripts,
   wrapper, dependency/version information, and instructions needed to generate,
   install, and run the covered work. An upstream-only link or a moving branch
   is not the source for a modified APK. Include any required source that is not
   present in a plain Git archive; review dependencies and generated inputs.
3. For network downloads, use the section 6(d) route: offer equivalent access to
   that Corresponding Source at no further charge through the same download
   location, or place clear directions beside the APK to an equivalent source
   download on another server. Keep that source available for as long as the
   license requires. Attach a versioned source archive and LICENSE beside every
   manually published fork APK, and identify its exact commit. A CI artifact
   includes a `git archive` snapshot, but maintainers must check completeness
   before redistributing it and preserve source access beyond artifact expiry.
4. If distributing physical products or media, or using another distribution
   method, follow the applicable section 6 provisions rather than assuming the
   network-download procedure covers it. Supply Installation Information when
   section 6's User Product conditions apply. Do not impose additional
   restrictions on recipients' GPL rights.

Release signing and a distinct package name do not replace these source and
notice obligations. This documentation does not certify license compliance,
trademark clearance, or permission to redistribute Google Play content or
third-party apps; their separate terms are not granted by this fork's GPL.

## Development build 5 (2026-12-08)

Version code 81. Adds profile/gear navigation, consistent settings icons, fork
maintainer credit and repository link, scrolling icon controls on details,
rounded rating summaries and a featured carousel (7-second interval, 600-ms
fade). Featured rendering uses an offscreen clipped layer to avoid image/scrim
corner seams. Rotation pauses when focused, off-screen or backgrounded.

Security → Show Android TV apps only is opt-in. Catalog browsing, featured
suggestions, public charts and search require a Play device-surface entry for
TV; missing metadata is resolved through cached, bounded detail lookups.
Unknown or unavailable compatibility is hidden, so some compatible apps may
not appear. This does not remove installed apps or suppress their updates.
It does not infer compatibility from the app title. Physical-device visual,
frame-rate, account-photo and compatibility verification remain outstanding.

## Development build 6: built-in ADB TCP installer

Version code 82, `-tv-dev.6`. A small in-process legacy ADB transport uses the
platform RSA provider and Java sockets; no native executable, new library or
Shizuku service is required by this mode. Other existing installer modes remain
available. The transport authenticates with a per-install RSA key stored
atomically in the app-private no-backup directory. It uses raw exec streams for
APK bytes, bounded packet/output sizes, connection/read timeouts, protocol
checksum validation and serialized install sessions. Split APKs and required
shared-library APK sessions are supported. Cancellation closes the active
connection and attempts to abandon any uncommitted session.

Configure under Settings → Installation → Installation method → Built-in ADB (TCP). The default is `127.0.0.1:5555`, connecting to the current box.
Only loopback or an address assigned to the current STB is accepted; this is
a local installer, not a remote-device manager. Use the actual port exposed by
the STB. Enable network debugging using the
firmware's controls or an already authorized administrative setup, then approve
Aurora's own debugging key. The test must receive shell/root identity before
saving the endpoint and selecting the installer. No debug server is enabled by
Aurora, no system APK is modified, and installation policy remains enforced by
the system package manager. A server restart may require re-enabling debugging.

This implementation supports traditional authorized ADB TCP, not the newer
wireless pairing/TLS protocol. Legacy TCP is unencrypted; use only a trusted
connection and disable network debugging when no longer needed. Keys are not
exported or included in backups. Loss of authorization produces an explicit
error rather than falling back to an OEM installer that may be blocked.

The firmware-specific InstallStart behavior was reported by the user, not independently
reproduced here. Shizuku succeeding as shell is evidence that a direct ADB shell
installer may work on that box, not a guarantee for all STBs. RSA challenge and
binary-stream protocol tests use a local simulated daemon. Live authorization,
installation, reboot, cancellation and firmware policy need STB verification.

## Development build 7 (2026-12-08)

Version code 83, `-tv-dev.7`. Home navigation places the gear before the account
avatar. Settings uses 24 dp leading icons and the monochrome About glyph,
replacing an illustration whose 200 dp intrinsic size and tint produced a large
solid circle. ADB setup opens from the Built-in ADB installer row; the redundant
configuration entry is removed. The setup dialog has scrolling content and
minimum field heights so short displays do not collapse the port input.

## Public release 1.0.0 (2026-12-08)

Version code 84, stable package `com.aurora.store.tv`. The release build uses a
new fork-owned private signing identity, never the bundled AOSP test key.
Earlier `.tv.debug` builds install separately and do not share account data.
Private signing material stays outside the repository, and signing.properties
is ignored. Back up the keystore and its credentials securely: losing them
prevents updates signed with the same identity. Public release assets include
the APK, exact tracked source archive, LICENSE and checksum/certificate metadata.

Accounts has compact Material3 cards, one anonymous label, aligned account
actions, and compact wrapping add/refresh controls. Featured suggestions take
turns across every loaded section, removing the top-row-first six-app cap;
new sections join as their catalog data loads. Ranking within each section and
the TV-only policy are retained. Regression tests cover cross-section order,
deduplication and empty catalogs.

The release presentation uses only user-supplied screenshots 2–4; the Accounts
capture is excluded. No third-party catalog artwork has been relicensed by
this fork. Stable describes the release channel, not certification on every
TV/STB. Physical-device QA, Google login and live STB ADB installation retain
the limitations recorded in README.md and the release notes.
