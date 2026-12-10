# Permanent APK signing

Both build variants use the application ID `org.basicos.opendevice` and share ONE signing key. Never create a new key on each runner. Keep the private keystore and its passwords offline, with a secure backup. Never commit a key, password or base64 keystore to this public repository.

## One-time setup (repository owner)

If an existing production key for OpenDevice exists, reuse it. Otherwise create a dedicated RSA key locally with JDK 17:

```sh
keytool -genkeypair -v -keystore opendevice-release.jks -storetype JKS -alias opendevice -keyalg RSA -keysize 2048 -validity 10000
keytool -list -v -keystore opendevice-release.jks -alias opendevice
```

Use strong passwords, keep them private. Save the displayed certificate SHA-256 fingerprint permanently. On Windows PowerShell, with GitHub CLI authenticated as the owner:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\opendevice-release.jks))) | gh secret set OPENDEVICE_KEYSTORE_BASE64 --repo BasicOS2025/OpenDevice
gh secret set OPENDEVICE_KEYSTORE_PASSWORD --repo BasicOS2025/OpenDevice
gh secret set OPENDEVICE_KEY_ALIAS --repo BasicOS2025/OpenDevice
gh secret set OPENDEVICE_KEY_PASSWORD --repo BasicOS2025/OpenDevice
gh variable set OPENDEVICE_CERT_SHA256 --repo BasicOS2025/OpenDevice --body "PASTE_CERTIFICATE_SHA256_HERE"
```

Enter the exact keystore password, key alias (opendevice for the example), and key password at the prompts. Alternatively, configure the four repository Actions secrets and one repository Actions variable in Settings > Secrets and variables > Actions. Never send private values in chat.

The workflow resolves main at checkout and records the actual commit in the artifact (a newer push may supersede the original trigger). It runs on main pushes or manual dispatch, never on fork PRs with secrets. It assembles release APKs, uses apksigner with the same key, verifies each certificate against the pinned fingerprint, and uploads only verified signed APKs and checksums. V1 is enabled for the Android 2.2 compatibility target; V2/V3 are enabled for newer devices. Missing credentials, build failure, or a mismatched certificate block publication.

Both APKs are alternatives, not side-by-side installs. Version remains 0.1.0-alpha / 1 until a version change is explicitly authorized. Equal versionCode may allow manual reinstall with the same signing key but is not a higher-version store update. Debug-signed or old-package installs are not guaranteed to upgrade in place.
