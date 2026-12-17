# Stress tests

Overflow menu > Stress tests (Stres testleri). Two bounded runs, each 20 seconds:

- CPU stress: one busy integer loop per logical core. Reports total iterations, first-3-second vs last-3-second throughput drop, average core clock range from cpufreq, and thermal status before and after.
- GPU stress: offscreen EGL pbuffer (1024 × 1024) with a per-pixel shader drawn repeatedly, glFinish per frame. Reports frames, average FPS, renderer and thermal status.

Both stop early on Critical thermal status, and when the app is paused. Results are device-local measurements, not standardized scores. Clock values show "Unavailable" when cpufreq is not readable.
