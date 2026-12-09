# First-time setup

Set up Aurora Store TV on your own device or with the device owner's permission. **Built-in ADB is optional; start with the Session installer when Android's installation prompts work.**

[Download the latest APK](https://github.com/MindMatrix-07/Aurora-Store-TV/releases/latest) · [Back to README](../README.md)

## Choose a setup path

| Device behavior | Setup path |
| --- | --- |
| Android allows the normal installation prompt | Use the Session installer. No debugging setup is needed. |
| Normal prompts are blocked, but legacy network debugging is available | Use Built-in ADB after enabling and authorizing that connection. |
| Only USB debugging is available | An authorized computer may be needed to enable legacy TCP debugging. |
| Only pairing-code wireless debugging is available | Aurora cannot pair directly in the current implementation. Use another supported installer or a supported computer-assisted path to legacy TCP, if the firmware permits it. |
| Neither installation prompts nor an authorized installation/debugging method is available | Aurora cannot install itself or other apps on that device by itself. |

## Normal setup: Session installer

1. Download `Aurora-Store-TV-<version>.apk` from this repository's releases.
2. Transfer it to the TV/STB using a method the device supports and open the APK.
3. Allow the app opening that APK to install unknown apps if Android requests it, then approve the installation.
4. Open Aurora Store TV, complete onboarding and choose an account.
5. Allow **Aurora Store TV** to install unknown apps when requested. This is separate from the permission used to install Aurora itself.
6. Open **Settings → Installation → Installation method → Session installer**.
7. Download an app and approve Android's installation prompt.

Some firmware blocks or removes the installer prompt. In that case, granting the unknown-apps permission alone may not help; use a supported alternative below.

## Optional setup: Built-in ADB (TCP)

This installer connects to an authorized **legacy ADB TCP endpoint on the same device**. It does not need a separate Shizuku app/server, but it cannot enable debugging or approve its own authorization.

You need all three:

- A running legacy TCP debugging listener.
- The correct device address and port.
- Authorization for **Aurora's own ADB key**.

**USB debugging and network debugging are different.** Turning on USB debugging alone does not make `127.0.0.1:5555` available.

### Option 1: Enable legacy network debugging in device settings

1. With the owner's permission, enable Developer options. The menu location and activation steps depend on the firmware; they commonly involve selecting the build number repeatedly in the device's About screen.
2. Look for a setting explicitly providing **network/TCP debugging** and enable it.
3. Note the actual listening port. Use `5555` only if that is the port the device is configured to use.
4. Continue to [Configure Aurora](#configure-aurora).

A setting called **Wireless debugging** with pairing codes and changing ports may use TLS. That is a different protocol and is not supported directly by Aurora's current TCP installer. Entering a TLS pairing or connection port here will not add pairing support.

### Option 2: Enable legacy TCP debugging from an authorized computer

Use this path only if the device supports it. A USB socket on an STB does not necessarily provide a computer-facing ADB connection; follow the firmware's supported connection method.

1. Install the official [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) on the computer and open a terminal in the directory containing `adb`.
2. Enable USB debugging on the device and connect it through a supported data/debugging connection.
3. Run:

   ```sh
   adb devices
   ```

4. The owner must approve the computer's authorization prompt on the device if shown. Continue only when the intended device is listed as `device`, rather than `unauthorized` or `offline`.
5. If Aurora cannot be installed through the normal installer, install the downloaded APK from this authorized connection:

   ```sh
   adb -s DEVICE_SERIAL install -r "path/to/Aurora-Store-TV-VERSION.apk"
   ```

6. Enable the legacy TCP listener:

   ```sh
   adb -s DEVICE_SERIAL tcpip 5555
   ```

   Replace `DEVICE_SERIAL` with the intended device's identifier from `adb devices`, and replace the APK path/version with your downloaded file. In Windows PowerShell, replace `adb` with `.\adb.exe` when running directly from the Platform-Tools directory.

7. ADB may briefly disconnect while its daemon restarts in TCP mode. If the firmware accepts the command, continue to [Configure Aurora](#configure-aurora).

The command requires an **already working, authorized ADB connection**. It cannot bootstrap itself through the same refused TCP port. An authorized connection using another computer-supported transport can also be used if the firmware permits changing to legacy TCP mode.

Some firmware rejects TCP mode, restricts its listening address or resets it after reboot. Aurora cannot override those restrictions.

### Configure Aurora

1. Open **Settings → Installation → Installation method → Built-in ADB (TCP)**.
2. Aurora automatically looks for an already-running legacy ADB listener on this device and displays a detected address and port.
3. Select **Connect to this device**. Approve Aurora’s authorization prompt if shown. The computer’s authorization and Aurora’s authorization use different keys.
4. A successful shell-access check saves the connection and selects the installer.
5. If no endpoint is detected, enable legacy network debugging and choose **Search again**. Aurora cannot enable debugging automatically.
6. For custom setups, select **Manual address and port**, enter the device’s own address and configured legacy TCP port, then select **Test connection and select**. Do not enter the computer’s address or another device’s address.

Detection checks loopback and this device’s local interface addresses using the saved port, readable legacy ADB port properties and the default port 5555. It does not scan other devices or every possible port. Unreported custom ports may require manual entry. Discovery itself does not offer a key or request authorization; authorization is attempted after you choose Connect.

Keep the debugging connection on a trusted network and disable it when no longer needed. Legacy TCP is unencrypted. Aurora stores its ADB identity in app-private, non-backup storage; clearing its data or reinstalling after uninstalling can require fresh authorization.

## After setup

Later installations can use the saved address, port and identity while the listener and authorization remain available. The initial permission/debugging setup is not universally one-click.

After a reboot, firmware changes or revoked authorization, you may need to re-enable debugging or authorize the connection again. Updating an existing stable Aurora installation with the same signing identity preserves its app data; uninstalling first can remove it.

## Troubleshooting

| Message or symptom | Meaning / next step |
| --- | --- |
| `ECONNREFUSED` / Connection refused | The connection was refused at that address/port, before key authorization. Check that legacy TCP debugging is listening and that the address/port are correct. USB debugging alone is insufficient. |
| Connection timeout | Check the listening address, network availability and firmware restrictions. A timeout alone does not establish that a key was rejected. |
| Authorization rejected or not completed | Check the device for Aurora's authorization prompt. Approve it with the owner's permission and retry. |
| Pairing/TLS endpoint required | This TCP installer cannot perform modern wireless pairing. Use a supported legacy endpoint or another installer. |
| `ADB exec service unavailable` on an older release | Update to v1.0.3 or newer, which includes handling for delayed close packets between installation commands. A genuine daemon/service restriction can still cause a command to fail. |
| No compatible APK version / `AppNotSupported` | A delivery/availability issue, separate from installer setup. Version 1.0.7 includes real-ABI/API-matched retries for eligible free apps: mobile then TV profiles in general mode, and a TV profile in TV-only mode. A TV version can appear in the general catalog too. This also handles TV catalog downloads on phones, such as Spotify's separate TV package. Update the store and retry the failed download. Package names and explicit account bindings are preserved; country/account availability and package-manager requirements still apply. A catalog listing does not guarantee a downloadable APK. |
| Installation rejected by the package manager | Check the reported reason, such as signature mismatch, incompatible Android version, storage or firmware policy. Debugging does not bypass package-manager policy. |
| Normal installation confirmation cannot be selected | Use an owner-authorized alternative supported by that device, such as Built-in ADB, Shizuku or root. Aurora cannot repair or replace a blocked system installer by itself. |

## Reference

The official [ADB command reference](https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/docs/user/adb.1.md) distinguishes USB mode, TCP mode, network connections and pairing. Device-specific menu names and firmware behavior can vary.

## Optional device compatibility filter

Open **Settings → Security → Show device compatible apps only**. This is off by default and works with either catalog mode. The same screen shows the detected OS architectures and Android API level; manual architecture spoofing is not required.

When enabled, discovery/search only shows entries that can be verified against the current device profile and download compatibility retries. Unbound free apps additionally need an anonymous delivery file list; no APK is downloaded for this check. Paid or explicitly account-bound entries use Play availability metadata without acquisition or purchase. The filter does not ensure that an app works with a remote, Play Services, DRM or all hardware features.

Initial results may take longer. Unknown results are hidden; connection failures offer a retry instead of becoming persistent incompatible decisions. Empty filtered pages do not end search pagination, and home browsing retains **Load more** when another catalog page exists. Turn the option off to see the full catalog again. It does not hide existing downloads or installed-app update management.

## Device profiles / Spoof Manager

Open **Settings → Spoof Manager**. Select the default device or a bundled/imported profile, then select **Restart** in the message to rebuild store sessions. The screen's menu imports validated `.properties` files and exports the running device configuration; a compatible system document picker is required for these file actions.

Profiles alter the identity/features reported to Play. This TV build retains the actual operating system ABI list and Android API level for download requests; the screen shows the effective runtime, while profile rows show their template values. A different profile cannot add CPU support or upgrade Android. Returning to the default profile removes the manual device spoof.

## AppNotSupported with a positive version

A message such as **Version 3924 is not available** from `AnonymousDeliveryApi.resolve` is a Play delivery refusal before APK download; it is not Android's package installer reporting an ABI mismatch. Version 1.0.10 adds bounded matched-profile retries for eligible free, unbound downloads in this path, retaining the exact requested version, package, real ABI/API and installation certificate/patch inputs. Paid, country, SDK or explicitly bound-account restrictions are not overridden. If every eligible profile refuses that exact version, the download still fails; copied details now include the attempted profile results. No successful Into the Dead installation is claimed.

Version **1.0.11** forces fresh delivery responses to avoid receiving a split for a different device architecture. It checks explicitly named native splits against the operating system's supported ABIs before download and installation. Retrying replaces incompatible split files left by an earlier failed download. Universal APK contents are not inspected by this filename check.

To retry a failed download:

1. Install `Aurora-Store-TV-1.0.11.apk` over your existing Aurora Store TV installation. Keep your app data and accounts.
2. For Into the Dead, turn **Settings → Security → Show Android TV apps only** off so the matching mobile profile can be tried. The game is not available to the tested TV profile.
3. Open **Downloads** and retry the failed item. If the old item still fails, remove that failed download and start again from the app details page.
4. Leave your preferred installer selected. Built-in ADB still requires an available, authorized debugging connection; changing the delivery profile does not configure it.

The targeted live check for Into the Dead version 3924 passed with an ARMv7/Android API 30 profile, returning `base.apk` and `config.armeabi_v7a.apk`, including after an ARM64 request. Five focused offline checks also passed. Installation, gameplay and availability on every device/account are not verified by these checks.
