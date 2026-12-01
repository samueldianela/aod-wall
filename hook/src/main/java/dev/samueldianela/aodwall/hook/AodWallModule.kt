package dev.samueldianela.aodwall.hook

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import dev.samueldianela.aodwall.common.AodWallContract
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import java.lang.reflect.Method

/**
 * Read-only hook side of AOD Wall.
 *
 * The companion app owns all configuration and the processed JPEG. This module only:
 *  - reads the framework-provided remote preferences / remote file,
 *  - intercepts the AOD wallpaper lookup and substitutes that JPEG.
 *
 * One UI 8.x and 9.x AOD_Service builds differ, so the override is layered: a generic
 * WallpaperManager/BitmapFactory layer for every build, plus opt-in ("aggressive") probing of
 * wallpaper-shaped methods inside the AOD package.
 */
class AodWallModule : XposedModule() {

    @Volatile
    private var aodProcess = false

    @Volatile
    private var dozing = false

    @Volatile
    private var lastPrefsRead = 0L

    @Volatile
    private var lastEnabled = false

    @Volatile
    private var settingForcedLogged = false

    private var cachedBitmap: Bitmap? = null
    private var cachedVersion = Long.MIN_VALUE

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        val process = param.processName
        aodProcess = process == AodWallContract.AOD_PACKAGE ||
            process.startsWith(AodWallContract.AOD_PACKAGE + ":")
        info("loaded pid=${android.os.Process.myPid()} process=$process aod=$aodProcess oneUi=${oneUiVersion()}")
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (!param.isFirstPackage) return
        val pkg = param.packageName
        if (pkg != AodWallContract.AOD_PACKAGE && pkg != AodWallContract.SYSTEMUI_PACKAGE) return

        info("package ready: $pkg sdk=${Build.VERSION.SDK_INT}")
        if (pkg == AodWallContract.SYSTEMUI_PACKAGE) hookDozing(param.classLoader)

        hookWallpaperSetting()
        hookWallpaperManager()
        hookBitmapFactory()
        hookAodCandidates(param.classLoader)
    }

    /**
     * Samsung only paints the lock wallpaper in AOD when this Secure setting is on. Reporting it
     * as on inside the AOD/SystemUI processes lets AOD Wall work without another enabler module.
     */
    private fun hookWallpaperSetting() {
        for (name in SETTING_CLASSES) {
            val cls = runCatching {
                Class.forName(name, false, javaClass.classLoader)
            }.getOrNull() ?: continue
            cls.declaredMethods
                .filter { it.name in SETTING_GETTERS }
                .forEach { method ->
                    hookSafely(method) { chain ->
                        val key = chain.args.getOrNull(1) as? String
                        if (key != null && isWallpaperSetting(key) && enabled()) {
                            if (!settingForcedLogged) {
                                settingForcedLogged = true
                                info("forcing $key=1 for AOD wallpaper")
                            }
                            if (method.returnType == java.lang.Integer.TYPE) 1 else "1"
                        } else {
                            chain.proceed()
                        }
                    }
                }
        }
    }

    private fun hookWallpaperManager() {
        val cls = runCatching {
            Class.forName("android.app.WallpaperManager", false, javaClass.classLoader)
        }.getOrNull() ?: return

        cls.declaredMethods
            .filter { it.name == "getDrawable" || it.name == "getBitmap" }
            .forEach { method ->
                hookSafely(method) { chain ->
                    if (!shouldOverride()) return@hookSafely chain.proceed()
                    val bitmap = loadBitmap() ?: return@hookSafely chain.proceed()
                    when {
                        Drawable::class.java.isAssignableFrom(method.returnType) ->
                            BitmapDrawable(android.content.res.Resources.getSystem(), bitmap)
                        Bitmap::class.java.isAssignableFrom(method.returnType) -> bitmap
                        else -> chain.proceed()
                    }
                }
            }
    }

    /**
     * Samsung usually decodes the lock wallpaper from a file. Only paths that clearly name a
     * wallpaper are replaced so icons and AOD assets are never touched.
     */
    private fun hookBitmapFactory() {
        val cls = runCatching {
            Class.forName("android.graphics.BitmapFactory", false, javaClass.classLoader)
        }.getOrNull() ?: return

        cls.declaredMethods
            .filter { it.name == "decodeFile" && it.parameterTypes.firstOrNull() == String::class.java }
            .forEach { method ->
                hookSafely(method) { chain ->
                    val path = chain.args.firstOrNull() as? String
                    if (path != null && looksLikeWallpaper(path)) {
                        info("decodeFile wallpaper candidate: $path")
                        if (shouldOverride()) {
                            loadBitmap()?.let { return@hookSafely it }
                        }
                    }
                    chain.proceed()
                }
            }
    }

    /**
     * Opt-in fallback for AOD_Service builds whose wallpaper never reaches WallpaperManager or
     * BitmapFactory. Methods whose name contains "wall" and that return a bitmap/drawable are
     * replaced while AOD is showing.
     */
    private fun hookAodCandidates(loader: ClassLoader) {
        for (name in CANDIDATE_CLASSES) {
            val cls = runCatching { Class.forName(name, false, loader) }.getOrNull() ?: continue
            info("candidate class present: $name")
            cls.declaredMethods
                .filter { method ->
                    (Bitmap::class.java.isAssignableFrom(method.returnType) ||
                        Drawable::class.java.isAssignableFrom(method.returnType)) &&
                        method.name.contains("wall", ignoreCase = true) &&
                        method.parameterCount <= 2
                }
                .forEach { method ->
                    info("candidate hook: ${cls.name}#${method.name}")
                    hookSafely(method) { chain ->
                        if (!aggressive() || !shouldOverride()) return@hookSafely chain.proceed()
                        val bitmap = loadBitmap() ?: return@hookSafely chain.proceed()
                        if (Drawable::class.java.isAssignableFrom(method.returnType)) {
                            BitmapDrawable(android.content.res.Resources.getSystem(), bitmap)
                        } else {
                            bitmap
                        }
                    }
                }
        }
    }

    private fun hookDozing(loader: ClassLoader) {
        val cls = runCatching {
            Class.forName("com.android.systemui.doze.PluginAODManager", false, loader)
        }.getOrNull() ?: run {
            info("PluginAODManager not found in SystemUI")
            return
        }
        cls.declaredMethods
            .filter { it.name == "setIsDozing" || it.name == "setDozing" }
            .forEach { method ->
                hookSafely(method) { chain ->
                    val result = chain.proceed()
                    (chain.args.firstOrNull() as? Boolean)?.let { dozing = it }
                    result
                }
            }
    }

    private fun hookSafely(method: Method, hooker: (XposedInterface.Chain) -> Any?) {
        try {
            method.isAccessible = true
            hook(method).intercept { chain -> hooker(chain) }
        } catch (t: Throwable) {
            error("failed to hook ${method.declaringClass.name}#${method.name}", t)
        }
    }

    private fun shouldOverride(): Boolean {
        if (!enabled()) return false
        if (aodProcess) return true
        return dozing || calledFromAod()
    }

    private fun enabled(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastPrefsRead < PREFS_TTL_MS) return lastEnabled
        lastPrefsRead = now
        lastEnabled = prefs()?.getBoolean(AodWallContract.KEY_ENABLED, false) == true
        return lastEnabled
    }

    private fun aggressive(): Boolean =
        prefs()?.getBoolean(AodWallContract.KEY_AGGRESSIVE, false) == true

    private fun prefs(): SharedPreferences? = try {
        getRemotePreferences(AodWallContract.PREFS_GROUP)
    } catch (t: Throwable) {
        error("remote preferences unavailable", t)
        null
    }

    @Synchronized
    private fun loadBitmap(): Bitmap? {
        val preferences = prefs() ?: return null
        val version = preferences.getLong(AodWallContract.KEY_IMAGE_VERSION, -1L)
        val cached = cachedBitmap
        if (version == cachedVersion && cached != null && !cached.isRecycled) return cached

        val bitmap = try {
            val descriptor: ParcelFileDescriptor = openRemoteFile(AodWallContract.IMAGE_FILE)
            ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (t: Throwable) {
            error("cannot read ${AodWallContract.IMAGE_FILE}", t)
            null
        }

        if (bitmap != null) {
            cachedBitmap = bitmap
            cachedVersion = version
            info("wallpaper loaded ${bitmap.width}x${bitmap.height} version=$version")
        }
        return bitmap
    }

    private fun looksLikeWallpaper(path: String): Boolean {
        val lower = path.lowercase()
        return lower.contains("wallpaper") || lower.contains("wall_") || lower.contains("lock_wall")
    }

    private fun isWallpaperSetting(key: String): Boolean {
        val lower = key.lowercase()
        return lower == AodWallContract.KEY_AOD_WALLPAPER_SETTING ||
            (lower.contains("aod") && lower.contains("wallpaper"))
    }

    private fun calledFromAod(): Boolean {
        val stack = Thread.currentThread().stackTrace
        for (frame in stack) {
            val name = frame.className.lowercase()
            if (name.contains("aod") || name.contains("doze") || name.contains("alwayson")) return true
        }
        return false
    }

    private fun oneUiVersion(): String = try {
        val cls = Class.forName("android.os.SystemProperties")
        val get = cls.getMethod("get", String::class.java)
        (get.invoke(null, "ro.build.version.oneui") as? String)?.ifBlank { "unknown" } ?: "unknown"
    } catch (_: Throwable) {
        "unknown"
    }

    private fun info(message: String) = log(Log.INFO, AodWallContract.LOG_TAG, message)

    private fun error(message: String, t: Throwable) =
        log(Log.ERROR, AodWallContract.LOG_TAG, message, t)

    private companion object {
        const val PREFS_TTL_MS = 1_000L

        val SETTING_CLASSES = listOf(
            "android.provider.Settings\$Secure",
            "android.provider.Settings\$System",
            "android.provider.Settings\$Global",
        )

        val SETTING_GETTERS = setOf("getInt", "getIntForUser", "getString", "getStringForUser")

        val CANDIDATE_CLASSES = listOf(
            "com.samsung.android.app.aodservice.AODService",
            "com.samsung.android.app.aodservice.AODMainService",
            "com.samsung.android.app.aodservice.utils.AODUtils",
            "com.samsung.android.app.aodservice.utils.WallpaperUtils",
            "com.samsung.android.app.aodservice.aod.AODManager",
            "com.samsung.android.app.aodservice.aod.AODService",
            "com.samsung.android.app.aodservice.aod.AODWallpaperManager",
            "com.samsung.android.app.aodservice.wallpaper.AODWallpaper",
            "com.samsung.android.app.aodservice.wallpaper.AODWallpaperHelper",
            "com.samsung.android.app.aodservice.wallpaper.AODWallpaperManager",
            "com.samsung.android.app.aodservice.wallpaper.WallpaperManager",
            "com.samsung.android.uniform.wallpaper.WallpaperManager",
            "com.android.systemui.aod.AODWallpaperController",
        )
    }
}
