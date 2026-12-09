# Feature guide

This guide describes the implemented TV interface and the upstream capabilities it exposes. Service availability, listing metadata, permissions and firmware can limit individual functions. It is not a compatibility guarantee for every app or device.

[Download](https://github.com/MindMatrix-07/Aurora-Store-TV/releases/latest) · [Back to README](../README.md)

## Navigation and discovery

- Android TV launcher entry and onboarding with welcome, license, account and permission steps.
- Remote/D-pad, touch and mouse actions with visible focus outlines and compact icon controls.
- Apps, Games, Search and Updates navigation; settings gear and active-account shortcut.
- Horizontal app rows, paged catalog loading and per-row continuation actions.
- Featured carousel with deduplicated suggestions drawn in turn from all loaded sections.
- Fading transitions, paused rotation during featured-action focus and when the page is inactive/offscreen.
- Reserved two-line featured titles, consistent publisher/action positioning and accommodation for larger fonts.
- App-focus restoration when returning from details.
- In general catalog mode, compact TV badges beside app names in cards/search and details identify TV availability using TV catalog, surface metadata or a successful TV-profile retry. Badges update when new evidence arrives. TV-only mode and the rotating featured banner never show these badges.
- General catalog and TV-only catalog with separate cached stream state and fixed request form factors.
- TV-only switching within the running app; no forced process restart for this preference.
- Optional **Show device compatible apps only** under Security, off by default and independent of TV-only mode. Applies to Apps, Games, featured suggestions, charts and search, using the real OS ABI list/API level and the same account/profile rules as downloads.
- Device filtering checks Play availability metadata and, for unbound free apps, anonymous delivery-file availability without fetching APKs. Paid or explicitly account-bound listings use device availability metadata without acquisition or purchase. Unavailable and unverified entries are hidden. This is not a guarantee of installation, remote input, DRM, hardware or Play Services support.
- Compatibility lookups use up to four concurrent requests, bounded timeouts and a 1000-entry cache (five-minute positive and one-minute negative entries). Transient failures are not cached as incompatibility. Approved results appear in ordered batches; checking/retry states and pagination remain accessible.
- Security shows the detected architectures and Android API level. Updates and download history remain accessible regardless of the discovery filter.
- Top-chart alternative when For You is disabled in general mode; TV-only mode uses the TV feed.

## Search

- App-name/keyword search, autocomplete suggestions and paged results.
- Exact package-name lookup.
- D-pad movement from the search field into the result grid, plus touch/keyboard submission.
- TV-only results restricted to discovered TV catalog entries or explicit TV metadata.
- Search backend filters include ads, price, service dependency, rating and install count; the TV screen does not expose every upstream filter control.

## App details

- Icon, title, publisher and available version information.
- Listing-provided rating, download count, size, update date, pricing and advertising labels.
- Changelog and expandable full description.
- Screenshot strip and full-screen screenshot viewing.
- Ratings/review section and upstream review interactions where account and app eligibility permit.
- Available compatibility information and related app content.
- Install, update, cancel, open and install-state feedback.
- Back/download icon actions that scroll with the details content.
- Storage-availability warnings and supported update permission/tracker review prompts.
- Copyable installation failure details. Missing-version reports include the package, catalog mode, attempted metadata restrictions, real ABIs and Android API level, without account identifiers or credentials.
- Free, unbound app downloads refused with AppNotSupported (2/9) can retry matched profiles even when version metadata is positive. Package, requested version, certificate/patch inputs and real ABI/API remain unchanged. Bound accounts and paid/region/SDK refusals are respected; failed attempts are included in copied diagnostics, and delivery-refusal messages show the package and actual ABI/API near the top. This does not establish that every refused version is downloadable.
- Missing download-version metadata is re-fetched before delivery; unresolved version zero is rejected with an explanatory error. Explicit positive version selections are preserved.

## Downloads and updates

- Download history with active work listed before finished items.
- Progress, status and app/package identification; cancellation, retry and installation of ready files.
- Entry points back to app details.
- APK and split-package delivery with the existing Aurora verification/installation pipeline.
- Download profiles retain the device operating system's supported ABI list and Android API level, including when a spoof is selected. A 64-bit chipset running a 32-bit OS is treated as a 32-bit device.
- Free apps refused as device-incompatible with missing version metadata receive bounded account-free compatibility retries matched to the real ABI and Android version. General mode tries a mobile profile followed by a TV profile if the same package is still explicitly device-incompatible; TV-only mode tries only a TV profile, including when the store runs on a phone. The package name and selected browsing profile stay unchanged; explicit app/account bindings do not use this retry. This does not override paid-app, country or account restrictions, and a mobile app may require touch input.
- Individual and bulk update actions, update checks, cancellation and ignored-update management.
- Automatic update mode/frequency and network, charging, battery or idle restrictions offered by the upstream settings.
- Installer-source filtering, alternative-source filtering and extended update visibility.
- Optional warnings about new permissions and trackers in app updates, when supporting data is available.
- App-level account bindings retained by the upstream download/account backend.

## Accounts

- Anonymous access and personal-account sign-in through the TV sign-in flow.
- Multiple saved accounts with active/available status and default-account selection.
- Add anonymous accounts, sign in to another account and add supported device accounts through microG.
- Refresh all account sessions and reload saved account state.
- Remove individual saved accounts or sign out of all accounts, with confirmations.
- Profile image or initial in the header when available.
- App account bindings are cleared when their account is removed. Removing a saved store account does not remove the device account.
- Certain active-account changes deliberately restart the store to rebuild its authenticated session. This is separate from TV-only mode, which switches without restarting.

## Device profiles

**Settings → Spoof Manager** exposes the upstream device-profile screen in the TV interface. The original phone UI opens this screen from its More menu.

- Select the real/default device or an available bundled/imported profile, with checked selection preserved when reopening the screen.
- Use the screen's menu to import validated `.properties` profiles or export the running device configuration through Android's document picker. A missing system picker is reported instead of crashing.
- Select **Restart** after changing a profile to reload store sessions and browsing state.
- The TV build preserves the real supported ABI list and Android API level for download requests. Profile rows display template values; selecting a profile does not change the hardware or upgrade Android. The screen displays this distinction and the actual runtime.
- Device-compatible discovery filtering and automatic download-profile retries remain available.

## Installation options

| Option | Capability and conditions |
| --- | --- |
| Session | Android package-manager sessions for APKs/splits; confirmation can be required. |
| Built-in ADB TCP | Authorized shell installation on the current device; raw binary upload, per-app install sessions and explicit failure reporting. |
| Shizuku | Installation through a supported running service with user authorization. |
| Root | Installation through granted root access. |
| Other upstream integrations | The installer model also includes native/legacy, service, App Manager and microG methods. The picker conditions availability on the required environment. |

Built-in ADB automatically detects existing local legacy endpoints, offers a Connect to this device action, and retains manual host/port setup and a connection/access check, app-private RSA identity retained across launches, serialized installation work, cancellation/abandon handling and bounded packet/output validation. It handles delayed close packets belonging to completed streams so later installation commands are not mistaken for rejected services. It does not silently fall back to the system installer.

Traditional authorized TCP is supported. Pairing-code/TLS wireless debugging, automatic debugging enablement and installation-policy overrides are not supported. A running ADB endpoint and valid authorization are still required.

## Settings reference

| Category | Available controls |
| --- | --- |
| Permissions | Upstream permission management for installation and supported background/storage/link behavior. Requirements vary with Android version. |
| Installation | Installer selection, post-install APK deletion and device-owner controls where applicable. |
| Languages | View, add and manage preferred content languages. |
| Customization | Theme, supported dynamic colors, default landing tab and For You preference. Some upstream preferences can have limited effect on the dedicated TV layout. |
| Notifications | Download-progress notifications and notification categories/system permission access. |
| Networking | Anonymous-session dispensers, proxy configuration, supported device-account sign-in integration and store-client version preference. |
| Updates | Automatic-update behavior and frequency, execution restrictions, source filtering, extended updates and permission/tracker warnings. The upstream self-update preference is retained; this fork has no automatic self-update feed. |
| Security | TV-only catalog, device-compatible discovery filter with detected ABI/API information, supported app-lock authentication and external-link confirmation. |
| Spoof Manager | Default/bundled/imported device profiles, import/export and session restart. |
| Downloads | TV download manager and download actions. |
| Accounts | Saved accounts and session/account-management actions. |
| About | Fork maintainer, repository link, upstream source and license information. |

## Distribution and transparency

- Stable application ID: `com.aurora.store.tv`; older debug builds use a separate package.
- A fork-owned private signing identity for stable updates, with a public certificate and SHA-256 checksums.
- Matching tracked app-source archives and exact GPL dependency source alongside releases.
- Upstream credits, GPL-3.0-or-later licensing, third-party notices, privacy information and security-reporting guidance.
- Release-specific verification records: build, tests and device checks are described individually rather than claiming universal certification.

For limitations and setup requirements, see the [README](../README.md#know-before-you-install). For source and signing instructions, see [FORK.md](../FORK.md).
