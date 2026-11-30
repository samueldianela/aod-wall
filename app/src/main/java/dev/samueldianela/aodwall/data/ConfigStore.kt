package dev.samueldianela.aodwall.data

import android.content.Context
import android.graphics.Bitmap
import dev.samueldianela.aodwall.common.AodWallContract
import java.io.File
import java.io.FileOutputStream

class ConfigStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(LOCAL_PREFS, Context.MODE_PRIVATE)

    fun load(): AodSettings = AodSettings(
        enabled = prefs.getBoolean(KEY_LOCAL_ENABLED, true),
        fitMode = FitMode.fromContract(prefs.getString(KEY_LOCAL_FIT, AodWallContract.FIT_COVER)),
        dim = prefs.getFloat(KEY_LOCAL_DIM, 0.2f).coerceIn(0f, 1f),
        aggressiveHooks = prefs.getBoolean(KEY_LOCAL_AGGRESSIVE, false),
    )

    fun save(settings: AodSettings) {
        prefs.edit()
            .putBoolean(KEY_LOCAL_ENABLED, settings.enabled)
            .putString(KEY_LOCAL_FIT, settings.fitMode.contractValue)
            .putFloat(KEY_LOCAL_DIM, settings.dim.coerceIn(0f, 1f))
            .putBoolean(KEY_LOCAL_AGGRESSIVE, settings.aggressiveHooks)
            .apply()
    }

    /** The baked portrait JPEG that the hook reads. */
    fun imageFile(): File = File(appContext.filesDir, AodWallContract.IMAGE_FILE)

    /** The un-cropped source copy used for previews and re-baking. */
    fun sourceFile(): File = File(appContext.filesDir, SOURCE_FILE)

    fun hasImage(): Boolean = imageFile().let { it.exists() && it.length() > 0L }

    fun hasSource(): Boolean = sourceFile().let { it.exists() && it.length() > 0L }

    fun imageBytes(): Long = imageFile().let { if (it.exists()) it.length() else 0L }

    fun saveSource(bitmap: Bitmap) = write(bitmap, sourceFile())

    fun saveImage(bitmap: Bitmap) = write(bitmap, imageFile())

    fun clearImages() {
        imageFile().delete()
        sourceFile().delete()
    }

    private fun write(bitmap: Bitmap, target: File) {
        val temporary = File(appContext.filesDir, "aodwall_tmp.jpg")
        FileOutputStream(temporary).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                "Could not encode the wallpaper"
            }
        }
        if (target.exists()) target.delete()
        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    private companion object {
        const val LOCAL_PREFS = "aodwall_local"
        const val KEY_LOCAL_ENABLED = "local_enabled"
        const val KEY_LOCAL_FIT = "local_fit"
        const val KEY_LOCAL_DIM = "local_dim"
        const val KEY_LOCAL_AGGRESSIVE = "local_aggressive"
        const val SOURCE_FILE = "aodwall_source.jpg"
    }
}
