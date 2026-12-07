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
| Theme | Upstream appearance and dynamic-color preferences mirrored into Material3 and TV theme locals |
| Text and accent | Derived from the selected upstream color scheme |
| Header | Original colored Aurora Store logo, flexible space, Search / Apps / Games / Updates tabs and a Settings button; 48 dp horizontal and 20 dp vertical padding |
| Tabs | Select activates; selected fill persists, focus uses a visible outline without enlargement |
| Hero | First available catalog app, live artwork, dark scrim, title, developer, View app; 236 dp height, 48 dp side inset |
| Rows | Real catalog titles and app artwork; vertical catalog list containing horizontal app lists |
| App cards | 240 dp width, 16:9 media, app icon/name/developer over a scrim; touch/keyboard Card with focus outline and raised drawing order |
| Row clearance | 20 dp between cards, 12 dp vertical content padding, 24 dp between rows |
| Pagination | Remote-accessible Load more buttons for rows and catalog |
| Search | Text field, explicit Search button and IME action, suggestions, adaptive result grid, loading/empty/error/retry states |
| Details | Single title in a compact icon/developer/action panel; omit unavailable version/size/date fields; compact metadata, 144 dp screenshot thumbnails, fixed Back/Downloads navigation, privacy and compatibility sections |
| Updates | Check/update actions, status, optional permission/tracker review, installation permission and errors |
| Downloads | Live real queue/history, progress/speed/size, cancel/retry/install/details, clear finished; accessible from details and Settings |
| Settings | Original Aurora categories and subpages, including installer selection/Shizuku, language, appearance, network, notifications, update policy/source filters, security, Accounts, Downloads and About |
| Accounts | Saved accounts and active badge, add/refresh/switch/remove/sign-out controls, confirmation and restart handling |
| Personal sign-in | Compact fixed header, optional help and fit-to-width scrollable WebView; existing Google flow and supported microG accounts |
| About | Retained upstream information, fork attribution, version, GPL notice and license/source links |
| Onboarding | “Welcomes You”, compact Next/Finish actions accepting touch and remote, permissions and Back to welcome |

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
are being exchanged or saved. Dialogs provide explicit actions. Installation uses the chosen upstream installer
and its permission requirements; silent behavior depends on that installer and
the device. Touch taps, text input, web-form scrolling and list scrolling remain
available throughout. Details keep their navigation outside the scrolling list;
focusing Install restores the top of the details header. Search Down explicitly
leaves the editor for loaded results.

## Validation still required on a TV

- Test launcher, onboarding, anonymous login, catalog loading, search, details,
  screenshots, download/cancel/install, opening an installed app, and updates.
- Verify focus restoration, root Back, IME dismissal, system permission screens,
  session expiry, process recreation, and offline retry with only a remote.
- Check clipping and safe margins at 960 by 540 and 1280 by 720 dp, including
  overscan, focus outlines, long translations, RTL, and larger text.
- Capture the fork and the reference on the same TV and viewport before claiming
  visual fidelity. Resource inspection alone is insufficient.
- Validate personal Google sign-in and supported microG device-account consent
  on actual TV firmware, including a missing WebView, denied consent, and network
  errors. Anonymous sign-in remains available. Test restored settings, Shizuku
  permission/fallback, optional update warning dialogs and app lock.

Build/lint/unit checks and instrumentation-test compilation are separate from
device QA. See [the GitHub workflow](.github/workflows/android-tv.yml) and
[FORK.md](FORK.md) for commands and recorded validation.
