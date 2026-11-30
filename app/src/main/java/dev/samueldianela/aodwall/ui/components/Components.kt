package dev.samueldianela.aodwall.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.samueldianela.aodwall.ui.theme.Inter
import dev.samueldianela.aodwall.ui.theme.OneUi
import dev.samueldianela.aodwall.ui.theme.OneUiText

enum class Glyph { More, Back, Next, Close, Check }

@Composable
fun GlyphIcon(
    glyph: Glyph,
    modifier: Modifier = Modifier,
    tint: Color = OneUi.TextPrimary,
    size: Dp = 20.dp,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        when (glyph) {
            Glyph.More -> {
                val r = w * 0.055f
                drawCircle(tint, r, Offset(w / 2f, h * 0.22f))
                drawCircle(tint, r, Offset(w / 2f, h * 0.50f))
                drawCircle(tint, r, Offset(w / 2f, h * 0.78f))
            }
            Glyph.Back -> {
                drawLine(tint, Offset(w * 0.62f, h * 0.20f), Offset(w * 0.38f, h * 0.50f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.62f, h * 0.80f), stroke, StrokeCap.Round)
            }
            Glyph.Next -> {
                drawLine(tint, Offset(w * 0.38f, h * 0.20f), Offset(w * 0.62f, h * 0.50f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.62f, h * 0.50f), Offset(w * 0.38f, h * 0.80f), stroke, StrokeCap.Round)
            }
            Glyph.Close -> {
                drawLine(tint, Offset(w * 0.25f, h * 0.25f), Offset(w * 0.75f, h * 0.75f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.75f, h * 0.25f), Offset(w * 0.25f, h * 0.75f), stroke, StrokeCap.Round)
            }
            Glyph.Check -> {
                drawLine(tint, Offset(w * 0.22f, h * 0.52f), Offset(w * 0.43f, h * 0.72f), stroke, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.43f, h * 0.72f), Offset(w * 0.80f, h * 0.30f), stroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
fun CircleIconButton(
    glyph: Glyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .size(OneUi.Control)
            .clip(CircleShape)
            .background(OneUi.Card)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, size = 18.dp, tint = OneUi.TextPrimary)
    }
}

@Composable
fun OneUiCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OneUi.CardRadius))
            .background(OneUi.Card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun OneUiSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val thumbStart by animateDpAsState(
        targetValue = if (checked) 21.5.dp else 3.5.dp,
        animationSpec = tween(160),
        label = "switchThumb",
    )
    val track by animateColorAsState(
        targetValue = when {
            !enabled -> OneUi.TrackDisabled
            checked -> OneUi.Accent
            else -> OneUi.TrackOff
        },
        animationSpec = tween(160),
        label = "switchTrack",
    )
    val thumb by animateColorAsState(
        targetValue = when {
            !enabled -> OneUi.TextDisabled
            checked -> Color.White
            else -> OneUi.ThumbOff
        },
        animationSpec = tween(160),
        label = "switchThumbColor",
    )

    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(CircleShape)
            .background(track)
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .padding(start = thumbStart)
                .size(21.dp)
                .clip(CircleShape)
                .background(thumb),
        )
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    height: Dp = OneUi.PillHeight,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.975f else 1f,
        animationSpec = tween(80),
        label = "pillScale",
    )
    val shape = RoundedCornerShape(percent = 50)
    val fill = when {
        !enabled -> OneUi.DisabledFill
        primary -> OneUi.Accent
        else -> OneUi.PillFill
    }
    val stroke = when {
        !enabled -> OneUi.DisabledStroke
        primary -> Color.Transparent
        else -> OneUi.PillStroke
    }
    val textColor = when {
        !enabled -> OneUi.TextDisabled
        primary -> OneUi.OnAccent
        else -> OneUi.PillText
    }

    Box(
        modifier = modifier
            .height(height)
            .scale(scale)
            .clip(shape)
            .background(fill)
            .then(
                if (stroke != Color.Transparent) Modifier.border(0.5.dp, stroke, shape) else Modifier,
            )
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = interaction,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = OneUiText.Button.copy(
                color = textColor,
                fontFamily = Inter,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium,
            ),
        )
    }
}

@Composable
fun OneUiSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onValueChange((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    onValueChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val travel = (maxWidth - 18.dp).coerceAtLeast(0.dp)
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(OneUi.TrackOff))
        Box(Modifier.fillMaxWidth(value).height(4.dp).clip(CircleShape).background(OneUi.Accent))
        Box(
            Modifier
                .offset(x = travel * value)
                .size(18.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
fun ThinDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(0.5.dp).background(OneUi.Divider))
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(CircleShape).background(color))
}

@Composable
fun StatusPill(
    text: String,
    color: Color = OneUi.Accent,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(OneUi.Card)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(color)
        Spacer(Modifier.width(7.dp))
        BasicText(text = text, style = OneUiText.Label.copy(color = OneUi.TextPrimary))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text = text.uppercase(),
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp),
        style = OneUiText.Label.copy(fontSize = 11.sp, letterSpacing = 0.8.sp),
    )
}
