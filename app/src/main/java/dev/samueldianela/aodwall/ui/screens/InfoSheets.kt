package dev.samueldianela.aodwall.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.samueldianela.aodwall.BuildConfig
import dev.samueldianela.aodwall.common.AodWallContract
import dev.samueldianela.aodwall.data.AodSettings
import dev.samueldianela.aodwall.data.XposedState
import dev.samueldianela.aodwall.ui.components.Glyph
import dev.samueldianela.aodwall.ui.components.GlyphIcon
import dev.samueldianela.aodwall.ui.components.OneUiSheet
import dev.samueldianela.aodwall.ui.components.PillButton
import dev.samueldianela.aodwall.ui.components.SheetBody
import dev.samueldianela.aodwall.ui.components.SheetDivider
import dev.samueldianela.aodwall.ui.components.SheetRow
import dev.samueldianela.aodwall.ui.components.SheetTitle
import dev.samueldianela.aodwall.ui.components.ThinDivider
import dev.samueldianela.aodwall.ui.theme.OneUi
import dev.samueldianela.aodwall.ui.theme.OneUiText

@Composable
fun MenuSheet(
    xposed: XposedState,
    onSetup: () -> Unit,
    onDiagnostics: () -> Unit,
    onAbout: () -> Unit,
    onDismiss: () -> Unit,
) {
    OneUiSheet(onDismiss = onDismiss) {
        SheetTitle("AOD Wall")
        SheetRow(
            label = "Setup guide",
            value = if (xposed.ready) "Ready" else "Action needed",
            onClick = onSetup,
        )
        SheetRow(
            label = "Diagnostics",
            value = if (xposed.connected) "Connected" else "Offline",
            onClick = onDiagnostics,
        )
        SheetDivider()
        SheetRow(label = "About & license", onClick = onAbout)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun SetupSheet(
    xposed: XposedState,
    onRequestScope: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lsposedIntent = remember {
        context.packageManager.getLaunchIntentForPackage(AodWallContract.LSPOSED_PACKAGE)
    }

    OneUiSheet(onDismiss = onDismiss) {
        SheetTitle("Setup")
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Step("1", "Root the phone and install LSPosed with libxposed API 101+.")
            Step("2", "Enable AOD Wall in LSPosed and add AOD Service and System UI to its scope.")
            Step("3", "In Samsung Settings, turn on Always On Display and “Show lock screen wallpaper”.")
            Step("4", "Pick a photo here, press Apply, then turn the screen off and on.")
        }

        Spacer(Modifier.height(14.dp))
        BasicText(
            text = "SCOPE",
            style = OneUiText.Label,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )
        ScopeRow("AOD Service", AodWallContract.AOD_PACKAGE in xposed.scope)
        ScopeRow("System UI", AodWallContract.SYSTEMUI_PACKAGE in xposed.scope)

        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillButton(
                text = "Add to scope",
                onClick = onRequestScope,
                modifier = Modifier.fillMaxWidth(),
                primary = true,
                enabled = xposed.connected,
                height = 46.dp,
            )
            PillButton(
                text = "Open LSPosed",
                onClick = {
                    lsposedIntent?.let {
                        context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = lsposedIntent != null,
                height = 46.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
        SheetBody(
            "AOD Wall never asks for root itself. The module only applies while AOD is visible; " +
                "when disabled, One UI uses your normal lock screen wallpaper.",
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ScopeRow(label: String, present: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(
            glyph = if (present) Glyph.Check else Glyph.Close,
            size = 14.dp,
            tint = if (present) OneUi.Accent else OneUi.Danger,
        )
        Spacer(Modifier.width(10.dp))
        BasicText(text = label, style = OneUiText.Body)
        Spacer(Modifier.weight(1f))
        BasicText(
            text = if (present) "in scope" else "missing",
            style = OneUiText.Secondary,
        )
    }
}

@Composable
private fun Step(index: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(OneUi.CardHeld),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(text = index, style = OneUiText.Label.copy(color = OneUi.TextPrimary))
        }
        Spacer(Modifier.width(10.dp))
        BasicText(text = text, style = OneUiText.Secondary.copy(color = OneUi.TextPrimary))
    }
}

@Composable
fun DiagnosticsSheet(
    xposed: XposedState,
    settings: AodSettings,
    hasImage: Boolean,
    imageBytes: Long,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val report = buildString {
        appendLine("AOD Wall ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("connected=${xposed.connected}")
        appendLine("framework=${xposed.frameworkName} ${xposed.frameworkVersion}")
        appendLine("api=${xposed.apiVersion}")
        appendLine("remote=${xposed.remoteCapable}")
        appendLine("scope=${xposed.scope.joinToString()}")
        appendLine("enabled=${settings.enabled}")
        appendLine("fit=${settings.fitMode.contractValue}")
        appendLine("aggressive=${settings.aggressiveHooks}")
        appendLine("hasImage=$hasImage bytes=$imageBytes")
    }

    OneUiSheet(onDismiss = onDismiss) {
        SheetTitle("Diagnostics")
        InfoRow("Connection", if (xposed.ready) "Ready" else if (xposed.connected) "No remote support" else "Offline")
        InfoRow("Framework", listOfNotNull(xposed.frameworkName, xposed.frameworkVersion).joinToString(" ").ifBlank { "—" })
        InfoRow("API level", xposed.apiVersion?.toString() ?: "—")
        InfoRow("Remote prefs", if (xposed.remoteCapable) "Supported" else "Unsupported")
        InfoRow("Scope", if (xposed.scope.isEmpty()) "—" else xposed.scope.joinToString())
        InfoRow("Module enabled", if (settings.enabled) "Yes" else "No")
        InfoRow("Fit", settings.fitMode.label)
        InfoRow(
            "Applied image",
            if (hasImage) "${imageBytes / 1024} KB" else "None",
        )
        ThinDivider()
        Column(Modifier.padding(16.dp)) {
            PillButton(
                text = "Copy report",
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("AOD Wall diagnostics", report))
                },
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        BasicText(text = label, style = OneUiText.Label)
        BasicText(
            text = value,
            style = OneUiText.Secondary.copy(color = OneUi.TextPrimary),
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
fun AboutSheet(onDismiss: () -> Unit) {
    OneUiSheet(onDismiss = onDismiss) {
        SheetTitle("About")
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicText(text = "AOD Wall 0.1.0", style = OneUiText.CardTitle)
            BasicText(
                text = "A different wallpaper for Always On Display on Samsung One UI 8.0–9.x, " +
                    "delivered by a small LSPosed module.",
                style = OneUiText.Secondary.copy(color = OneUi.TextPrimary),
            )
            BasicText(
                text = "The look is a clean-room, One UI-inspired design. No Samsung assets or code " +
                    "are used, and this project is not affiliated with Samsung.",
                style = OneUiText.Secondary,
            )
            BasicText(
                text = "Inter font: SIL Open Font License. Source: Apache-2.0.",
                style = OneUiText.Secondary,
            )
            BasicText(
                text = "github.com/samueldianela/aod-wall",
                style = OneUiText.Secondary.copy(color = OneUi.Accent),
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.padding(horizontal = 20.dp)) {
            PillButton(
                text = "Close",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
