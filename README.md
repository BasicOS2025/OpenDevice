# OpenDevice

**Know your device. Own your data.**

A lightweight, open-source Android hardware information utility inspired by the familiar tabbed layout of hardware information apps. Independent project; not affiliated with CPU-Z or AIDA64.

## 0.1.0-alpha

- SOC: hardware identifier, CPU core count, ABI, per-core frequency when readable, OpenGL ES GPU information.
- Device: manufacturer, model, board, display metrics and RAM.
- System: Android version, security patch, kernel, architecture, uptime.
- Battery: level, status, health status, temperature, voltage, current and remaining charge where exposed.
- Sensors: installed sensors and vendors.
- Storage: internal data volume capacity and free space.
- Thermal: Android system thermal status (Android 10+).
- Purple toolbar, scrollable tabs, two-column information rows and periodic foreground refresh.
- Native Java UI, no third-party runtime libraries, no internet permission, no ads or analytics.

Android 6.0+ (API 23) intended; not yet device-tested. Values blocked by the OS appear as `Unavailable`; no invented SoC, GPU load, or temperature values. RAM and storage refer to OS-reported values. Battery health status is not a measured capacity percentage.

## Build

JDK 17, Android SDK 35, Gradle 8.9. This starter uses installed Gradle (no wrapper is bundled).

```sh
gradle :app:assembleDebug :app:lintDebug
```

The GitHub Actions workflow builds a debug-signed test APK; release signing is not configured. No production APK is claimed yet.

## Roadmap

- Dark/AMOLED theme and Turkish localization.
- Verified SoC identification database, GPU load and CPU topology where exposed.
- Sensor live readings, thermal and battery history, export with user approval.
- Test Android 6–current and low-RAM devices; measure APK and memory footprint.

## License

Apache License 2.0.
