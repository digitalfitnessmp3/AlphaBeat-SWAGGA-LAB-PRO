# Android signing and App Links — 2.3 release gate

The owner's supplied APK was examined offline: package com.alphabeat.daw.swaggalab, versionName 2.2.2, versionCode 12. APK Signature Scheme v2 RSA signature, certificate public key and chunked SHA-256 content digest verified. Certificate subject CN=Android Debug,O=Android,C=US. SHA-256 certificate fingerprint:
8B:93:77:77:4F:EC:00:A0:79:98:6E:82:57:C4:8A:9D:1F:89:FB:CD:A7:15:81:BD:A4:A7:29:71:F6:B0:96:65

This is not a production signing certificate. Do not publish this fingerprint on the production identity domain. Do not commit any keystore, passwords or private keys.

## On the original build machine
Run:
```sh
keytool -list -v -keystore "$HOME/.android/debug.keystore" -alias androiddebugkey -storepass android
```
Compare SHA256 with the fingerprint above. A matching original key may permit a local QA upgrade, but a new production key will normally require a separately planned migration or reinstall; back up local projects first. Do not delete the installed app automatically. If this path does not exist, locate the actual original build keystore privately.

## Production
Generate or select a dedicated release signing key locally, keep a secure backup, build and verify the actual signed 2.3 APK (versionCode >= 13) using Android SDK apksigner verify --verbose --print-certs. Confirm signing/update compatibility with distributed versions. Use the actual release fingerprint to prepare the Digital Asset Links JSON for com.alphabeat.daw.swaggalab; preserve any existing domain associations and publish only after reviewing them. Serve /.well-known/assetlinks.json over HTTPS as application/json without redirects. Verify the callback route and Android domain state before releasing the APK. No debug fingerprint on the production domain.

QA can use an isolated application ID/domain with a separately registered OAuth client if release signing is not ready. Never silently change the production package or OAuth redirect.

References: https://developer.android.com/training/app-links/configure-assetlinks and https://developer.android.com/studio/publish/app-signing.
