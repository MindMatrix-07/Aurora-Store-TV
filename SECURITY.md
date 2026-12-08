# Security reporting

Do not post credentials, access tokens, private signing keys or ADB keys in
public issues. Use GitHub private vulnerability reporting when available, or
contact the maintainer privately before publishing sensitive details.

Use the newest stable release. No fixed response-time or lifetime support
commitment is offered. Describe the affected version and reproduce the issue
without sending real account credentials.

ADB installation requires explicit debugging authorization. It is a legacy TCP
client limited to the current device; it does not implement wireless pairing/TLS.
The identity is stored in app-private no-backup storage. Network debugging should
be enabled only on trusted connections and disabled when no longer required.
