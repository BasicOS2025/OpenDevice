# Hardware data provenance

Exact platform identifiers only; no marketing-name guess from a GPU. Starter catalogue is intentionally small and does not cover all chipsets.

- Snapdragon 439: https://www.qualcomm.com/content/dam/qcomm-martech/dm-assets/documents/snapdragon_product_brief_439.pdf
- Snapdragon 845: https://www.qualcomm.com/smartphones/products/8-series/snapdragon-845-mobile-platform
- Tensor: https://en.wikipedia.org/wiki/Google_Tensor
- Exynos 9810 / Kirin 970: vendor identifiers and specifications require continued catalogue validation.
- MediaTek MT6769 family: family identifier alone is ambiguous; only MT6769Z is mapped to G85.
- Vulkan flags: https://developer.android.com/reference/android/content/pm/PackageManager#FEATURE_VULKAN_HARDWARE_VERSION

CPU utilization is sampled from /proc/stat (often blocked on modern Android); GPU utilization is exposed only if a readable Qualcomm percentage node exists. Missing samples are gaps, not zero. Graph history is in memory and resets when switching tabs. Vulkan version is OS-declared, not a native driver probe.
