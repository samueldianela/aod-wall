# How the hook works

AOD Wall has two halves in one APK:

- the **app** (`dev.samueldianela.aodwall`): Compose UI, photo processing, settings, and the
  writer side of LSPosed's service.
- the **hook** (`dev.samueldianela.aodwall.hook.AodWallModule`): loaded by LSPosed into the scoped
  processes, with read-only access to the app's remote data.

## Module metadata

- `META-INF/xposed/module.prop`: `minApiVersion=101`, `targetApiVersion=101`,
  `staticScope=false`.
- `META-INF/xposed/java_init.list`: entry class name.
- `META-INF/xposed/scope.list`: default scope is AOD Service and System UI.

## Data contract

The app and hook share `dev.samueldianela.aodwall.common.AodWallContract`.

- Remote preferences group: `aodwall`
  - `enabled` (bool)
  - `fit` (`cover` / `contain`)
  - `preview_dim` (float, preview only)
  - `aggressive_hooks` (bool)
  - `config_version`, `image_version` (longs)
- Remote file: `aodwall_wallpaper.jpg` — the baked, processed JPEG.

On Apply the app deletes any old remote file, streams the new JPEG through
`XposedService.openRemoteFile`, then commits the preferences with a fresh `image_version`. The
hook caches the decoded bitmap by version and re-reads preferences at most once per second.

## Hook layers

Scope: `com.samsung.android.app.aodservice` (all its processes) and `com.android.systemui`.

1. **AOD wallpaper setting** — `Settings.Secure/System/Global.getInt*` and `getString*` report
   `aod_show_lockscreen_wallpaper` as `1` in the scoped processes while enabled, so a separate
   lock-screen-wallpaper enabler module is not required.
2. **WallpaperManager** — all `getDrawable` / `getBitmap` overloads. If AOD is active, returns a
   `BitmapDrawable` / `Bitmap` of the AOD image.
3. **BitmapFactory.decodeFile(String, …)** — only for paths containing `wallpaper`, `wall_`, or
   `lock_wall`, so icons and AOD assets are never replaced.
4. **System UI dozing** — hooks `com.android.systemui.doze.PluginAODManager.setIsDozing` /
   `setDozing` to track when AOD is visible.
5. **Aggressive fallback (opt-in)** — for known AOD classes, hooks methods whose name contains
   `wall` and that return a `Bitmap` or `Drawable` (at most two parameters).

The module is considered active when:

- the current process belongs to AOD Service, **or**
- System UI is dozing, **or**
- the call stack mentions `aod`, `doze`, or `alwayson`.

In all other cases the original call proceeds untouched, which is why disabling the module or
clearing the photo falls back to the lock screen wallpaper.

## Fail-open behavior

Every hook is wrapped. A missing class, a failed `hook()`, a missing remote file, or a bitmap
decode error is logged and the original method continues. The module never throws into Samsung's
call path on purpose.

## Logs

The module logs to the LSPosed log with tag `AodWall`:

- `loaded pid=... process=... aod=... oneUi=...`
- `package ready: ...`
- `candidate class present: ...` / `candidate hook: ...`
- `decodeFile wallpaper candidate: ...`
- `forcing aod_show_lockscreen_wallpaper=1 for AOD wallpaper`
- `wallpaper loaded 1080x2400 version=...`
- `failed to hook ...`

Use the in-app Diagnostics sheet to see the service state, API level, scope, and whether the
applied image exists. If AOD is unchanged, check the log for `candidate class present` and the
`failed to hook` lines first.

## Notes

- `WallpaperManager` hooks are broad by design in the scoped processes. While AOD is showing,
  wallpaper lookups in AOD Service and System UI return the AOD image.
- AOD brightness is system-controlled; the dim slider only affects the preview.
- The bundle has no native code and no legacy Xposed API calls.
