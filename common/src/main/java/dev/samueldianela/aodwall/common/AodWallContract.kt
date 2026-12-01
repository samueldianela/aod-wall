package dev.samueldianela.aodwall.common

/**
 * Shared contract between the companion app (writer) and the LSPosed hook (reader).
 *
 * The app writes preferences through the libxposed service; the hook receives a read-only
 * snapshot via [io.github.libxposed.api.XposedInterface.getRemotePreferences].
 */
object AodWallContract {
    const val PREFS_GROUP = "aodwall"

    /** Remote file holding the processed AOD wallpaper (JPEG). */
    const val IMAGE_FILE = "aodwall_wallpaper.jpg"

    const val KEY_ENABLED = "enabled"
    const val KEY_FIT = "fit"
    const val KEY_DIM = "preview_dim"
    const val KEY_AGGRESSIVE = "aggressive_hooks"
    const val KEY_VERSION = "config_version"
    const val KEY_IMAGE_VERSION = "image_version"

    /** Samsung Secure setting that makes AOD paint the lock-screen wallpaper. */
    const val KEY_AOD_WALLPAPER_SETTING = "aod_show_lockscreen_wallpaper"

    const val FIT_COVER = "cover"
    const val FIT_CONTAIN = "contain"

    const val AOD_PACKAGE = "com.samsung.android.app.aodservice"
    const val SYSTEMUI_PACKAGE = "com.android.systemui"
    const val LSPOSED_PACKAGE = "org.lsposed.manager"

    /** Only attached to a debug log; never used to change state. */
    const val LOG_TAG = "AodWall"
}
