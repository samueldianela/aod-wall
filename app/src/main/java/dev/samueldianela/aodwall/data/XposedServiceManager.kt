package dev.samueldianela.aodwall.data

import android.os.ParcelFileDescriptor
import dev.samueldianela.aodwall.common.AodWallContract
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class XposedState(
    val connected: Boolean = false,
    val frameworkName: String? = null,
    val frameworkVersion: String? = null,
    val apiVersion: Int? = null,
    val remoteCapable: Boolean = false,
    val scope: Set<String> = emptySet(),
) {
    val ready: Boolean get() = connected && remoteCapable
}

sealed interface ApplyResult {
    data object Success : ApplyResult
    data object NotConnected : ApplyResult
    data object NoRemote : ApplyResult
    data object NoImage : ApplyResult
    data class Failed(val message: String) : ApplyResult
}

object XposedServiceManager {
    private const val CONFIG_VERSION = 1

    private val _state = MutableStateFlow(XposedState())
    val state: StateFlow<XposedState> = _state.asStateFlow()

    @Volatile
    private var service: XposedService? = null

    @Volatile
    private var started = false

    fun start() {
        if (started) return
        started = true
        XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
            override fun onServiceBind(bound: XposedService) {
                service = bound
                val properties = runCatching { bound.frameworkProperties }.getOrDefault(0L)
                _state.value = XposedState(
                    connected = true,
                    frameworkName = runCatching { bound.frameworkName }.getOrNull(),
                    frameworkVersion = runCatching { bound.frameworkVersion }.getOrNull(),
                    apiVersion = runCatching { bound.apiVersion }.getOrNull(),
                    remoteCapable = (properties and XposedService.PROP_CAP_REMOTE) != 0L,
                    scope = runCatching { bound.scope.toSet() }.getOrDefault(emptySet()),
                )
            }

            override fun onServiceDied(died: XposedService) {
                if (service === died) service = null
                _state.value = _state.value.copy(connected = false, scope = emptySet())
            }
        })
    }

    fun apply(settings: AodSettings, image: File?): ApplyResult {
        val bound = service ?: return ApplyResult.NotConnected
        if (!_state.value.remoteCapable) return ApplyResult.NoRemote
        if (image != null && !image.exists()) return ApplyResult.NoImage

        return runCatching {
            if (image != null) {
                runCatching { bound.deleteRemoteFile(AodWallContract.IMAGE_FILE) }
                val descriptor = bound.openRemoteFile(AodWallContract.IMAGE_FILE)
                ParcelFileDescriptor.AutoCloseOutputStream(descriptor).use { output ->
                    image.inputStream().use { input -> input.copyTo(output) }
                }
            }
            val prefs = bound.getRemotePreferences(AodWallContract.PREFS_GROUP)
            val committed = prefs.edit()
                .putBoolean(AodWallContract.KEY_ENABLED, settings.enabled)
                .putString(AodWallContract.KEY_FIT, settings.fitMode.contractValue)
                .putFloat(AodWallContract.KEY_DIM, settings.dim)
                .putBoolean(AodWallContract.KEY_AGGRESSIVE, settings.aggressiveHooks)
                .putInt(AodWallContract.KEY_VERSION, CONFIG_VERSION)
                .putLong(AodWallContract.KEY_IMAGE_VERSION, System.currentTimeMillis())
                .commit()
            if (!committed) {
                ApplyResult.Failed("The framework rejected the preferences write")
            } else {
                ApplyResult.Success
            }
        }.getOrElse {
            ApplyResult.Failed(it.message ?: it.javaClass.simpleName)
        }
    }

    fun requestScope(onResult: (Boolean, String) -> Unit) {
        val bound = service ?: run {
            onResult(false, "LSPosed service is not connected")
            return
        }
        runCatching {
            bound.requestScope(
                listOf(AodWallContract.AOD_PACKAGE, AodWallContract.SYSTEMUI_PACKAGE),
                object : XposedService.OnScopeEventListener {
                    override fun onScopeRequestApproved(approved: List<String>) {
                        refreshScope()
                        onResult(true, "Added to scope: ${approved.joinToString()}")
                    }

                    override fun onScopeRequestFailed(message: String) {
                        onResult(false, message)
                    }
                },
            )
        }.onFailure { onResult(false, it.message ?: "Scope request failed") }
    }

    fun refreshScope() {
        val bound = service ?: return
        _state.value = _state.value.copy(
            scope = runCatching { bound.scope.toSet() }.getOrDefault(emptySet()),
        )
    }
}
