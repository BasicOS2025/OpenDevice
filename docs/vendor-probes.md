# Vendor hardware probes

Independent Java implementation, based on Linux/Android hardware interfaces observed during static APK inspection. No CPU-Z source, DEX, resources or binaries are included. No new dependency, permission, root request or network access.

SOC: KGSL busy/total counter ratio, KGSL frequency and devfreq GPU current/min/max; recognized Mali and Tegra driver raw values where units are unclear. DEVICE: recognized DDR devfreq current/min/max (reported clock, not effective transfer rate). THERMAL: bounded enumeration of thermal zones and HWMON standard millidegree Celsius readings, plus raw Exynos vendor temperature values when readable. Legacy now has a THERMAL tab. SELinux or vendor restrictions may block these paths. Do not infer unavailable values or turn them into zero.

UI: official Apache-2.0 Material Icons paths rendered with winding fill and aspect-preserving scaling; 24dp icons above tab labels, wrap-content height, selected color and configurable visibility. No proprietary icon artwork copied.

API 8 is a runtime compatibility target; hardware coverage and physical devices remain unverified.
