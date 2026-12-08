# Aurora Store TV privacy notes

The upstream privacy policy is retained in POLICY.md. This fork uses Aurora's
Google Play and anonymous-account services; requests necessarily expose network
information and may include searches and package identifiers. Google sign-in
also contacts Google's account service. Review upstream policy and Google's
terms before using personal accounts. This project does not grant rights to
third-party apps or catalog content.

Accounts and authentication state are stored locally by the existing Aurora
backend. The TV profile header loads the active account's picture URL when
available. GitHub is opened when you follow repository or release links.

The TV-only filter may request app details to determine supported device
surfaces. Built-in ADB connects only to the current device and stores its own
RSA identity in app-private no-backup storage. Host/port settings are local.
No ADB keys or signing credentials are included in release source archives.

When reporting bugs, redact account information and connection identifiers.
