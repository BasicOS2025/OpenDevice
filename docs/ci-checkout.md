# CI checkout

OpenDevice uses SHA-256 Git object IDs. The default checkout action initialized a SHA-1 repository and failed with `mismatched algorithms: client sha1; server sha256`. CI now initializes an explicit matching object format using the event commit ID length, fetches the public main branch history, and checks out exactly the triggering commit. No Git credentials are persisted. Both APKs remain unsigned. A future repository-format migration is handled by recognizing 40-character SHA-1 and 64-character SHA-256 IDs. A successful build still requires Actions verification.
