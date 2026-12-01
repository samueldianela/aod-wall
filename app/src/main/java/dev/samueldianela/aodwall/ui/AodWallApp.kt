package dev.samueldianela.aodwall.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.samueldianela.aodwall.data.AodSettings
import dev.samueldianela.aodwall.data.ApplyResult
import dev.samueldianela.aodwall.data.ConfigStore
import dev.samueldianela.aodwall.data.XposedServiceManager
import dev.samueldianela.aodwall.media.WallpaperProcessor
import dev.samueldianela.aodwall.ui.components.Glyph
import dev.samueldianela.aodwall.ui.components.GlyphIcon
import dev.samueldianela.aodwall.ui.screens.AboutSheet
import dev.samueldianela.aodwall.ui.screens.DiagnosticsSheet
import dev.samueldianela.aodwall.ui.screens.HomeScreen
import dev.samueldianela.aodwall.ui.screens.MenuSheet
import dev.samueldianela.aodwall.ui.screens.PreviewOverlay
import dev.samueldianela.aodwall.ui.screens.SetupSheet
import dev.samueldianela.aodwall.ui.theme.OneUi
import dev.samueldianela.aodwall.ui.theme.OneUiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Overlay { None, Menu, Setup, Diagnostics, About }

@Composable
fun AodWallApp() {
    val context = LocalContext.current
    val store = remember { ConfigStore(context) }
    val scope = rememberCoroutineScope()
    val xposed by XposedServiceManager.state.collectAsState()

    var settings by remember { mutableStateOf(store.load()) }
    var hasImage by remember { mutableStateOf(store.hasImage()) }
    var sourceTick by remember { mutableIntStateOf(if (store.hasSource()) 1 else 0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var overlay by remember { mutableStateOf(Overlay.None) }
    var showPreview by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { XposedServiceManager.start() }

    val sourceBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = sourceTick) {
        value = withContext(Dispatchers.IO) {
            if (store.hasSource()) {
                BitmapFactory.decodeFile(store.sourceFile().path)?.asImageBitmap()
            } else {
                null
            }
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    val source = WallpaperProcessor.decodeSource(context, uri)
                    try {
                        store.saveSource(source)
                        val baked = WallpaperProcessor.bake(source, settings.fitMode)
                        try {
                            store.saveImage(baked)
                        } finally {
                            baked.recycle()
                        }
                    } finally {
                        source.recycle()
                    }
                }
            }
            outcome
                .onSuccess {
                    hasImage = true
                    sourceTick += 1
                    message = "Photo ready. Press Apply to AOD."
                }
                .onFailure { message = it.message ?: "Could not load that photo." }
            busy = false
        }
    }

    fun persist(next: AodSettings) {
        settings = next
        store.save(next)
    }

    fun applyToAod() {
        scope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) {
                if (store.hasSource()) {
                    val source = BitmapFactory.decodeFile(store.sourceFile().path)
                    if (source != null) {
                        try {
                            val baked = WallpaperProcessor.bake(source, settings.fitMode)
                            try {
                                store.saveImage(baked)
                            } finally {
                                baked.recycle()
                            }
                        } finally {
                            source.recycle()
                        }
                    }
                }
                XposedServiceManager.apply(
                    settings = settings,
                    image = store.imageFile().takeIf { store.hasImage() },
                )
            }
            hasImage = store.hasImage()
            message = when (result) {
                ApplyResult.Success -> "Applied. Turn the screen off and on; if unchanged, reboot once to restart AOD Service."
                ApplyResult.NotConnected -> "LSPosed service is not connected. Open Setup."
                ApplyResult.NoRemote -> "This framework build has no remote preferences support."
                ApplyResult.NoImage -> "Choose a photo first."
                is ApplyResult.Failed -> result.message
            }
            busy = false
        }
    }

    fun requestScope() {
        busy = true
        XposedServiceManager.requestScope { ok, text ->
            scope.launch {
                message = text
                busy = false
                if (ok) overlay = Overlay.None
            }
        }
    }

    LaunchedEffect(message) {
        val current = message
        if (current != null) {
            delay(6_000)
            if (message == current) message = null
        }
    }

    LaunchedEffect(overlay) {
        if (overlay != Overlay.None) XposedServiceManager.refreshScope()
    }

    Box(Modifier.fillMaxSize().background(OneUi.Black)) {
        HomeScreen(
            settings = settings,
            hasImage = hasImage,
            preview = sourceBitmap,
            xposed = xposed,
            busy = busy,
            onSettingsChange = { persist(it) },
            onPick = {
                picker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onPreview = {
                if (hasImage && sourceBitmap != null) {
                    showPreview = true
                } else {
                    message = "Choose a photo first."
                }
            },
            onApply = { applyToAod() },
            onMenu = { overlay = Overlay.Menu },
            onSetup = { overlay = Overlay.Setup },
        )

        if (showPreview) {
            PreviewOverlay(
                bitmap = sourceBitmap,
                settings = settings,
                onDimChange = { persist(settings.copy(dim = it)) },
                onDismiss = { showPreview = false },
            )
        }

        when (overlay) {
            Overlay.None -> Unit
            Overlay.Menu -> MenuSheet(
                xposed = xposed,
                onSetup = { overlay = Overlay.Setup },
                onDiagnostics = { overlay = Overlay.Diagnostics },
                onAbout = { overlay = Overlay.About },
                onDismiss = { overlay = Overlay.None },
            )
            Overlay.Setup -> SetupSheet(
                xposed = xposed,
                onRequestScope = { requestScope() },
                onDismiss = { overlay = Overlay.None },
            )
            Overlay.Diagnostics -> DiagnosticsSheet(
                xposed = xposed,
                settings = settings,
                hasImage = hasImage,
                imageBytes = store.imageBytes(),
                onDismiss = { overlay = Overlay.None },
            )
            Overlay.About -> AboutSheet(onDismiss = { overlay = Overlay.None })
        }

        message?.let { text ->
            MessageBar(text = text, onDismiss = { message = null })
        }
    }
}

@Composable
private fun MessageBar(text: String, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(OneUi.Card)
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = text,
                modifier = Modifier.weight(1f),
                style = OneUiText.Secondary.copy(color = OneUi.TextPrimary),
            )
            Spacer(Modifier.width(12.dp))
            GlyphIcon(Glyph.Close, size = 14.dp, tint = OneUi.TextSecondary)
        }
    }
}
