# Platform diagnostics and icon settings

- SYSTEM: Treble, VNDK, A/B and virtual A/B, dynamic partitions, boot verification and lock properties, ABI, OpenGL ES/Vulkan declarations, codec names and decoder/encoder lists (API 16+), hardware/software classification on API 29+.
- CAMERA: feature declarations, camera count API 9+, Camera2 characteristics API 21+. No camera permission or live capture.
- CONNECTIVITY: declared features, baseband version, Wi-Fi standards API 30+ with ACCESS_WIFI_STATE; no network identifiers. No Internet permission. Bluetooth version and 4G/5G capability may be unavailable.
- DISPLAY: metrics and refresh rate; additional modes/HDR/color gamut gated by Android version.
- Material Icons are bundled offline and optional for tabs. Custom image becomes the in-app toolbar icon; Android 8+ Modern can request a pinned launcher shortcut. Launcher decides whether to add it. Original installed icon remains unchanged. Legacy supports the toolbar only. No storage permission required (system picker).

Properties are OS-reported and do not prove GSI compatibility or bootloader status on every device. No root needed for these sections. Older APIs and restricted fields gracefully report unavailable. Version remains 0.1.0-alpha (1).
