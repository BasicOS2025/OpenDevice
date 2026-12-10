# OpenDevice

**Know your device. Own your data.**

Independent open-source Android hardware information and diagnostics. Native Java, purple tabbed interface, no internet permission, ads or analytics. ACCESS_WIFI_STATE is used for supported Wi-Fi standards only; no network identifiers are collected.

## 0.1.0-alpha (versionCode 1)

- SoC, CPU frequencies, microarchitecture and process for known identifiers; GPU, system, RAM, battery, sensors, storage and thermal state.
- Live CPU/GPU and battery graphs where readings are available; OpenGL ES and Android-declared Vulkan capabilities.
- Local CPU benchmark, display and touch tests; consent-based report sharing.
- Turkish/English, AMOLED, custom accent, text size, refresh interval, row density, visible tabs and individual fields, startup tab and reset.
- Non-root GPU utilization/clock (SOC only), battery design capacity (Battery), and SELinux mode (System) where readable.
- SYSTEM includes Android modding, codec enumeration and compatibility. CAMERA, CONNECTIVITY and DISPLAY are separate tabs in both builds.
- Offline Google Material Icons, configurable tab icons, custom toolbar icon imported from local images; pinned custom home-screen shortcut on Android 8+ where supported. The installed launcher icon cannot be changed arbitrarily.
- Root tab: explicit superuser request, read-only hardware snapshots, manual refresh; available in both builds.
- Android 2.2+ is the compatibility goal; Legacy provides basic data and limited customization.

See [customization](docs/customization.md) and [hardware data](docs/hardware-sources.md). Hardware coverage is incomplete; inaccessible values remain unavailable. Modern Android often blocks CPU/GPU load. Translation is partial.

## Build

JDK 17, Gradle 9.3.1, Android Gradle Plugin 9.1.1, Android SDK 37, Build Tools 36.0.0.

```sh
gradle :app:assembleRelease :legacy:assembleRelease :app:lintRelease :legacy:lintRelease
```

Modern: minSdk 23, targetSdk 37. Legacy: minSdk 8, targetSdk 37, both APKs use application ID `org.basicos.opendevice` (they are alternatives, not side-by-side installs). Use Modern on newer devices. The API 37 target does not establish runtime compatibility with either Android 17 or old Android versions; physical-device testing is required. Changing the application ID means the old package is not upgraded in place. The Legacy target is an experimental compatibility goal, not verified on Android 2.2. CI builds both variants in release mode and signs them with a fixed, intentionally public TEST-only key. Both APKs share the same test certificate across CI runs. Never use this key for production, app stores, or sensitive deployments. See [test signing policy](docs/signing.md). Build and device compatibility are not yet verified. [F-Droid preparation](docs/fdroid.md).

## License

Apache 2.0.
