# PUBLIC TEST signing policy

Both Modern and Legacy release-mode APKs are signed in CI with the same OpenDevice-specific, intentionally public RSA 2048 test key. The private test key is published here for repeatable testing and is NOT a secret or production credential. Anyone can sign an APK with it, so do not trust its signature as evidence of publisher identity. Never use it for production, sensitive deployments, or app-store releases.

Certificate SHA-256: 16f9451f80685723d6745883bbe3265123bb761ac59e933f5d9b6743ff262f91

CI aligns APKs, signs with V1/V2/V3 as applicable, verifies signatures at each minimum SDK and compares certificate fingerprints, and uploads both test-signed APKs. No signing secrets required. Existing unsigned or differently signed installations cannot be upgraded in place. Both variants share the package and are alternatives, not separate installs. Production distribution requires a separate securely managed key. Version remains 0.1.0-alpha / 1.
