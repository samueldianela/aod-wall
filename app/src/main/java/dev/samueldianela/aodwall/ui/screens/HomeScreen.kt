package dev.samueldianela.aodwall.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.samueldianela.aodwall.data.AodSettings
import dev.samueldianela.aodwall.data.FitMode
import dev.samueldianela.aodwall.data.XposedState
import dev.samueldianela.aodwall.ui.components.CircleIconButton
import dev.samueldianela.aodwall.ui.components.Glyph
import dev.samueldianela.aodwall.ui.components.GlyphIcon
import dev.samueldianela.aodwall.ui.components.OneUiCard
import dev.samueldianela.aodwall.ui.components.OneUiSlider
import dev.samueldianela.aodwall.ui.components.OneUiSwitch
import dev.samueldianela.aodwall.ui.components.PillButton
import dev.samueldianela.aodwall.ui.components.ThinDivider
import dev.samueldianela.aodwall.ui.theme.OneUi
import dev.samueldianela.aodwall.ui.theme.OneUiText
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    settings: AodSettings,
    hasImage: Boolean,
    preview: ImageBitmap?,
    xposed: XposedState,
    busy: Boolean,
    onSettingsChange: (AodSettings) -> Unit,
    onPick: () -> Unit,
    onPreview: () -> Unit,
    onApply: () -> Unit,
    onMenu: () -> Unit,
    onSetup: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OneUi.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(OneUi.Toolbar)
                .padding(start = OneUi.ToolbarStart, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text = "AOD Wall", style = OneUiText.Title)
            Spacer(Modifier.weight(1f))
            CircleIconButton(glyph = Glyph.More, onClick = onMenu)
        }

        Column(
            modifier = Modifier.padding(horizontal = OneUi.Gutter),
            verticalArrangement = Arrangement.spacedBy(OneUi.Gap),
        ) {
            StatusCard(xposed = xposed, onClick = onSetup)
            WallpaperCard(hasImage = hasImage, preview = preview, onPick = onPick)
            OptionsCard(settings = settings, onSettingsChange = onSettingsChange)

            PillButton(
                text = when {
                    busy -> "Working…"
                    else -> "Apply to AOD"
                },
                onClick = onApply,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
                enabled = !busy,
            )
            BasicText(
                text = "Writes the photo and settings to the module. Turn the screen off and on to refresh AOD.",
                style = OneUiText.Secondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(OneUi.Gap)) {
                PillButton(
                    text = "Live preview",
                    onClick = onPreview,
                    modifier = Modifier.weight(1f),
                    enabled = hasImage && !busy,
                    height = 44.dp,
                )
                PillButton(
                    text = "Setup",
                    onClick = onSetup,
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                )
            }

            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(
                    text = "One UI 8.0+ · rooted device · LSPosed (libxposed API 101+)",
                    style = OneUiText.Label.copy(color = OneUi.TextDisabled),
                )
                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = "AOD Wall 0.1.0 · Apache-2.0",
                    style = OneUiText.Label.copy(color = OneUi.TextDisabled),
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusCard(xposed: XposedState, onClick: () -> Unit) {
    val dot = when {
        xposed.ready -> OneUi.Accent
        xposed.connected -> OneUi.Warning
        else -> OneUi.Danger
    }
    val title = when {
        xposed.ready -> "Module connected"
        xposed.connected -> "Remote preferences unavailable"
        else -> "LSPosed not connected"
    }
    val framework = listOfNotNull(xposed.frameworkName, xposed.frameworkVersion)
        .filter { it.isNotBlank() }
        .joinToString(" ")
    val subtitle = when {
        xposed.ready -> listOf(framework, "API ${xposed.apiVersion ?: "-"}")
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        xposed.connected -> "This framework build reports no remote support"
        else -> "Tap for the 3-step setup"
    }

    OneUiCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(dot))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                BasicText(text = title, style = OneUiText.CardTitle)
                BasicText(
                    text = subtitle,
                    style = OneUiText.Secondary,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            GlyphIcon(Glyph.Next, size = 16.dp, tint = OneUi.TextDisabled)
        }
    }
}

@Composable
private fun WallpaperCard(hasImage: Boolean, preview: ImageBitmap?, onPick: () -> Unit) {
    OneUiCard(contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 84.dp, height = 112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(OneUi.Black)
                    .clickable(onClick = onPick),
                contentAlignment = Alignment.Center,
            ) {
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    BasicText(
                        text = "No photo",
                        style = OneUiText.Label.copy(color = OneUi.TextDisabled),
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                BasicText(text = "AOD wallpaper", style = OneUiText.CardTitle)
                BasicText(
                    text = if (hasImage) "Portrait 1080 × 2400 · JPEG" else "Choose a photo to start",
                    style = OneUiText.Secondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                PillButton(
                    text = if (hasImage) "Change photo" else "Choose photo",
                    onClick = onPick,
                    height = 38.dp,
                )
            }
        }
    }
}

@Composable
private fun OptionsCard(
    settings: AodSettings,
    onSettingsChange: (AodSettings) -> Unit,
) {
    OneUiCard(contentPadding = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                BasicText(text = "Enable on AOD", style = OneUiText.CardTitle)
                BasicText(
                    text = "Off falls back to the lock screen wallpaper",
                    style = OneUiText.Secondary,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            OneUiSwitch(
                checked = settings.enabled,
                onCheckedChange = { onSettingsChange(settings.copy(enabled = it)) },
            )
        }

        ThinDivider()

        Column(Modifier.padding(16.dp)) {
            BasicText(text = "Fit", style = OneUiText.CardTitle)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FitMode.entries.forEach { mode ->
                    PillButton(
                        text = mode.label,
                        onClick = { onSettingsChange(settings.copy(fitMode = mode)) },
                        primary = settings.fitMode == mode,
                        height = 38.dp,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "Preview dim", style = OneUiText.CardTitle)
                Spacer(Modifier.weight(1f))
                BasicText(
                    text = "${(settings.dim * 100).roundToInt()}%",
                    style = OneUiText.Secondary,
                )
            }
            OneUiSlider(
                value = settings.dim,
                onValueChange = { onSettingsChange(settings.copy(dim = it)) },
            )
            BasicText(
                text = "Preview only. System AOD brightness stays in control.",
                style = OneUiText.Label.copy(color = OneUi.TextDisabled),
            )

            Spacer(Modifier.height(16.dp))
            ThinDivider()
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(text = "Aggressive fallback", style = OneUiText.CardTitle)
                    BasicText(
                        text = "Probe every wallpaper-shaped AOD method. Use only if the default hooks fail.",
                        style = OneUiText.Secondary,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                OneUiSwitch(
                    checked = settings.aggressiveHooks,
                    onCheckedChange = { onSettingsChange(settings.copy(aggressiveHooks = it)) },
                )
            }
        }
    }
}
