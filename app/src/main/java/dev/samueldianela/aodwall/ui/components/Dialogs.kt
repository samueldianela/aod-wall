package dev.samueldianela.aodwall.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.samueldianela.aodwall.ui.theme.OneUi
import dev.samueldianela.aodwall.ui.theme.OneUiText

@Composable
fun OneUiSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OneUi.Scrim)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(OneUi.CardRadius))
                    .background(OneUi.Card)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ) {}
                    .padding(vertical = 8.dp),
                content = content,
            )
        }
    }
}

@Composable
fun SheetTitle(text: String) {
    BasicText(
        text = text,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp),
        style = OneUiText.Body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    )
}

@Composable
fun SheetRow(
    label: String,
    value: String? = null,
    glyph: Glyph? = Glyph.Next,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = OneUiText.Body.copy(color = if (danger) OneUi.Danger else OneUi.TextPrimary),
        )
        Spacer(Modifier.weight(1f))
        if (value != null) {
            BasicText(text = value, style = OneUiText.Secondary)
        }
        if (glyph != null) {
            Spacer(Modifier.width(8.dp))
            GlyphIcon(glyph, size = 16.dp, tint = OneUi.TextSecondary)
        }
    }
}

@Composable
fun SheetDivider() {
    Box(Modifier.padding(horizontal = 20.dp)) {
        ThinDivider()
    }
}

@Composable
fun SheetBody(text: String) {
    BasicText(
        text = text,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        style = OneUiText.Secondary.copy(color = OneUi.TextSecondary),
    )
}

@Composable
fun SheetSpacer(height: Int = 8) {
    Spacer(Modifier.padding(top = (height / 2).dp))
}
