# Android TV Play Store design reference

Modified for Aurora Store TV on 2026-12-07. This describes the implemented TV
layout and the evidence behind it. It does not claim an exact visual match.
See [FORK.md](FORK.md) for upstream attribution, licensing, and release steps.

## Reference inspected

The user supplied Play Store for Android TV **54.4.10-24 [8] [PR] 1025667668**,
version code **85441008**, in an APKMirror APKM bundle. Its SHA-256 is
`af1585695d4abee183f2854be1af8fa4a51dbfa98a8134c2c2d99dc5bb2dafc8`.
The base APK declares minimum SDK 31, target SDK 37, a Leanback launcher, and
no required touchscreen. These are reference attributes, not Aurora requirements.

Resource inspection with apktool 2.12.0 (`-s`, without bytecode disassembly)
identified the following structures despite obfuscated resource names:

| Reference resource | Observation |
| --- | --- |
| `layout/APKTOOL_DUMMYVAL_0x7f0e004c.xml` | Horizontal brand/spacer/tab header with a sibling tabs pager |
| Its referenced default dimensions | Header height 78 dp, top padding 30 dp, start/end padding 54/56 dp |
| `layout/APKTOOL_DUMMYVAL_0x7f0e054a.xml`, `...057c.xml` | Horizontal cluster recycler views |
| `layout/APKTOOL_DUMMYVAL_0x7f0e057b.xml` | Focusable card frame and thumbnail; one default template is 149 by 84 dp |
| `layout/APKTOOL_DUMMYVAL_0x7f0e052e.xml` | Entity metadata and action-button group |
| `layout/APKTOOL_DUMMYVAL_0x7f0e056f.xml` | TV search and speech components |

These are individual resource templates and defaults. Runtime configuration,
server flags, and feed content determine which layouts are actually displayed.
The reference was not installed or captured on a TV. No resource measurements
establish a pixel-perfect match to its running interface. No Google source,
XML, artwork, fonts, or icons are included in this fork. Extracted material
remains outside the repository.

No pre-existing design Markdown was found in the workspace. GitHub code search
required login; Reddit and APKMirror requests were blocked. General guidance
was retrieved from [Navigation on TV](https://developer.android.com/design/ui/tv/guides/foundations/navigation-on-tv),
[TV components](https://developer.android.com/design/ui/tv/guides/components), and
[Create and run a TV app](https://developer.android.com/training/tv/get-started/create).
These describe platform patterns, not the proprietary Play Store implementation.

## Implemented layout

The fork uses an original Play Store style TV interface, with Aurora branding
and Aurora's real catalog, authentication, download, and installation services.
The larger cards and simplified navigation below are deliberate fork choices.

| Element | Implementation |
| --- | --- |
| Theme | Always dark; background `#101318`, surface `#1B2028`, raised surface `#252D38` |
| Text and accent | Text `#E3E7EF`, primary `#A8C7FA`, on-primary `#102544` |
| Header | Aurora wordmark, flexible space, Search / Apps / Games / Updates tabs and a Settings button; 48 dp horizontal and 20 dp vertical padding |
| Tabs | Select activates; selected fill persists, focused colors come from TV button states |
| Hero | First available catalog app, live artwork, dark scrim, title, developer, View app; 236 dp height, 48 dp side inset |
| Rows | Real catalog titles and app artwork; vertical catalog list containing horizontal app lists |
| App cards | 240 dp width, 16:9 media, app icon/name/developer over a scrim; TV Card focus scale and raised drawing order |
| Row clearance | 20 dp between cards, 12 dp vertical content padding, 24 dp between rows |
| Pagination | Remote-accessible Load more buttons for rows and catalog |
| Search | Text field, explicit Search button and IME action, suggestions, adaptive result grid, loading/empty/error/retry states |
| Details | App icon/title/developer, install or update/open/cancel, progress, metadata, description, screenshot controls, privacy and compatibility sections |
| Updates | Check/update actions, per-app status, installation permission and error handling |
| Settings | Update mode/interval/restrictions, APK cleanup, system permissions, Accounts and About links |
| Accounts | Saved accounts and active badge, add/refresh/switch/remove/sign-out controls, confirmation and restart handling |
| Personal sign-in | Existing Google web flow with TV header/retry and WebView failure handling; supported device accounts through microG |
| About | Retained upstream information, fork attribution, version, GPL notice and license/source links |
| Onboarding | Remote-focused Next and Finish actions, permissions, Back to welcome |

Phone layouts retain their original source set. The TV variant uses
`androidx.tv.material3` and shares Aurora's backend and installers. The package
is `com.aurora.store.tv` (`.debug` suffix for debug builds), requires Leanback,
and launches a landscape TV activity. Notification and confirmed app-listing
intents route to TV details after onboarding/session validation.

## Remote behavior

Use D-pad to move, Select to activate, and Back to return. The home header is
outside scrolling content. Back from focused home content returns to the active
header button; root Back should leave the app. Browse cards remember their
focus target and list state when returning from details; section state is saved.
Search supports a system TV keyboard without requiring voice services. Settings
and Accounts are separate destinations; Back returns through Settings to the
previous home header focus. Changing the active account restarts the store after
DB and preference reconciliation. Sign-in cannot be dismissed while credentials
are being exchanged or saved. Dialogs
provide explicit actions. Install requires system permission and confirmation;
there is no silent-install promise.

## Validation still required on a TV

- Test launcher, onboarding, anonymous login, catalog loading, search, details,
  screenshots, download/cancel/install, opening an installed app, and updates.
- Verify focus restoration, root Back, IME dismissal, system permission screens,
  session expiry, process recreation, and offline retry with only a remote.
- Check clipping and safe margins at 960 by 540 and 1280 by 720 dp, including
  overscan, focused card scale, long translations, RTL, and larger text.
- Capture the fork and the reference on the same TV and viewport before claiming
  visual fidelity. Resource inspection alone is insufficient.
- Validate personal Google sign-in and supported microG device-account consent
  on actual TV firmware, including a missing WebView, denied consent, and network
  errors. Anonymous sign-in remains available. Advanced settings and optional
  tracker/permission-change warning dialogs still need TV work.

Build/lint/unit checks and instrumentation-test compilation are separate from
device QA. See [the GitHub workflow](.github/workflows/android-tv.yml) and
[FORK.md](FORK.md) for commands and recorded validation.
