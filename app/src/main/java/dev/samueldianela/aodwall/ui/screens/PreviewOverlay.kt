package dev.samueldianela.aodwall.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.samueldianela.aodwall.data.AodSettings
import dev.samueldianela.aodwall.data.FitMode
import dev.samueldianela.aodwall.ui.components.CircleIconButton
import dev.samueldianela.aodwall.ui.components.Glyph
import dev.samueldianela.aodwall.ui.components.OneUiSlider
import dev.samueldianela.aodwall.ui.theme.Inter
import dev.samueldianela.aodwall.ui.theme.OneUi
import dev.samueldianela.aodwall.ui.theme.OneUiText
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val DateFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())

@Composable
fun PreviewOverlay(
    bitmap: ImageBitmap?,
    settings: AodSettings,
    onDimChange: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false,
        ),
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val clock by produceState(initialValue = LocalTime.now()) {
            while (true) {
                value = LocalTime.now()
                delay(1_000)
            }
        }
        val battery by produceState(initialValue = readBattery(context)) {
            while (true) {
                value = readBattery(context)
                delay(5_000)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OneUi.Black)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { onDismiss() },
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(1f - settings.dim * 0.75f),
                    contentScale = when (settings.fitMode) {
                        FitMode.Cover -> ContentScale.Crop
                        FitMode.Fit -> ContentScale.Fit
                    },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 96.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(
                    text = clock.format(TimeFormat),
                    style = OneUiText.Title.copy(
                        fontFamily = Inter,
                        fontWeight = FontWeight.Bold,
                        fontSize = 76.sp,
                        letterSpacing = (-3).sp,
                        color = Color.White,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = clock.format(DateFormat).uppercase(Locale.getDefault()),
                    style = OneUiText.Label.copy(
                        color = Color.White.copy(alpha = 0.72f),
                        letterSpacing = 1.4.sp,
                    ),
                )
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BatteryBar(percent = battery)
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        text = "$battery%",
                        style = OneUiText.Label.copy(color = Color.White.copy(alpha = 0.72f)),
                    )
                }
            }

            CircleIconButton(
                glyph = Glyph.Close,
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 16.dp),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ) {}
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(text = "Dim", style = OneUiText.Secondary.copy(color = Color.White))
                    Spacer(Modifier.weight(1f))
                    BasicText(
                        text = "${(settings.dim * 100).roundToInt()}%",
                        style = OneUiText.Secondary.copy(color = Color.White.copy(alpha = 0.7f)),
                    )
                }
                OneUiSlider(value = settings.dim, onValueChange = onDimChange)
                BasicText(
                    text = "Preview only. One UI draws the real AOD clock and battery.",
                    style = OneUiText.Label.copy(color = Color.White.copy(alpha = 0.55f)),
                )
            }
        }
    }
}

@Composable
private fun BatteryBar(percent: Int, modifier: Modifier = Modifier) {
    val fraction = (percent / 100f).coerceIn(0f, 1f)
    Canvas(modifier.size(width = 26.dp, height = 12.dp)) {
        val bodyWidth = size.width * 0.86f
        val stroke = 1.dp.toPx()
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(bodyWidth - stroke, size.height - stroke),
            cornerRadius = radius,
            style = Stroke(width = stroke),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.9f),
            topLeft = Offset(stroke * 2f, stroke * 2f),
            size = Size(
                (bodyWidth - stroke * 4f) * fraction,
                size.height - stroke * 4f,
            ),
            cornerRadius = CornerRadius(size.height / 2f),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(bodyWidth + stroke, size.height * 0.32f),
            size = Size(stroke * 2.2f, size.height * 0.36f),
            cornerRadius = CornerRadius(stroke),
        )
    }
}

private fun readBattery(context: Context): Int {
    val intent: Intent = context.registerReceiver(
        null,
        IntentFilter(Intent.ACTION_BATTERY_CHANGED),
    ) ?: return 0
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return 0
    return (level * 100f / scale).roundToInt().coerceIn(0, 100)
}
