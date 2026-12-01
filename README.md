# AOD Wall

A different wallpaper for **Always On Display** on Samsung **One UI 8.0–9.x**, with a live
preview before you apply it.

[![Android CI](https://github.com/samueldianela/aod-wall/actions/workflows/android.yml/badge.svg)](https://github.com/samueldianela/aod-wall/actions/workflows/android.yml)

Samsung has no public API for an AOD-only wallpaper. AOD Wall is a small LSPosed module plus a
companion app: the app prepares the photo and writes it through LSPosed's remote preferences and
remote file support, and the module substitutes it while Always On Display is visible. When the
module is disabled, One UI falls back to your normal lock screen wallpaper.

## Requirements

- Samsung device on One UI **8.0–9.x**
- Root and a recent **LSPosed** build (libxposed API 101+)
- Always On Display enabled (AOD Wall forces **Show lock screen wallpaper** while enabled)
- A photo you want on AOD

## Install

1. Download the APK from [Releases](../../releases) and install it.
2. Open LSPosed, enable **AOD Wall**, and add **AOD Service** (`com.samsung.android.app.aodservice`)
   and **System UI** (`com.android.systemui`) to its scope. The app's Setup screen can request this
   for you.
3. Open AOD Wall and pick a photo. Cover fills the frame; Fit letterboxes on black.
4. Press **Apply to AOD**, then turn the screen off and on to refresh AOD.

If your build ignores the standard wallpaper hooks, enable **Aggressive fallback** in the app.
It probes wallpaper-shaped methods inside AOD Service and is more likely to catch vendor changes.

## What it does

- Separate image for AOD, independent of the home and lock screen wallpapers.
- WYSIWYG live preview with a clock, date, battery, and preview dim slider.
- Cover or Fit framing; the baked JPEG is exactly what the module draws.
- One UI–inspired, monochrome design with no Material components.
- Fail-open: if the module is off, the service is unavailable, or the image is missing, the normal
  system wallpaper stays in place.

The AOD clock and battery styling are drawn by One UI; the app only supplies the wallpaper and a
preview of how it will sit behind that system UI.

## Why root

The AOD wallpaper is resolved inside Samsung's AOD Service. There is no supported override. AOD
Wall hooks the wallpaper lookup in the scoped processes (see [docs/HOOKS.md](docs/HOOKS.md)) and
returns its own bitmap while AOD is showing. The app itself never requests root.

## Build

Requires JDK 21 and Gradle 9.8.2 (AGP 9.5.1 requires Gradle 9.6+).

```bash
gradle --no-daemon :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. CI builds debug and release
APKs on every push and publishes them to a GitHub Release for `v*` tags. Release APKs are signed
with the debug keystore so they can be sideloaded; do not publish them on a store.

## Limitations

- One UI 8.0–9.x only; vendor hook points can change between builds, which is what Aggressive
  fallback and the Diagnostics log are for.
- No per-contact or time-based wallpaper switching yet.
- The module's scope includes System UI; LSPosed hiding and banking-app compatibility are the
  user's responsibility.

## License

Source is Apache-2.0. The bundled Inter typeface is under the SIL Open Font License; see
[third_party_inter_OFL.txt](third_party_inter_OFL.txt). Not affiliated with Samsung. No Samsung
assets are used.
