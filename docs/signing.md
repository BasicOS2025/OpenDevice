# Unsigned APK policy

OpenDevice CI generates only completely unsigned release APKs for Modern and Legacy. No debug certificate, keystore generation, private key, signing secrets, or automatic signing step is used. Each release build explicitly has no signing configuration, and artifacts are checked for v1 signature files and APK Signing Blocks before upload. The artifact contains the checked-out commit and SHA-256 file checksums (not digital signatures).

Unsigned APKs cannot normally be installed or updated on Android, or submitted as installable store releases. Sign separately outside this workflow if needed. The version remains 0.1.0-alpha / 1 and the application ID is org.basicos.opendevice.
