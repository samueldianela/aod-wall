package dev.samueldianela.aodwall.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.samueldianela.aodwall.R

/** Inter is bundled under the SIL Open Font License; see third_party_inter_OFL.txt. */
val Inter = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
)

object OneUiText {
    val Title = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.4).sp,
        color = OneUi.TextPrimary,
    )
    val CardTitle = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = (-0.1).sp,
        color = OneUi.TextPrimary,
    )
    val Body = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = OneUi.TextPrimary,
    )
    val Secondary = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = OneUi.TextSecondary,
    )
    val Label = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp,
        color = OneUi.TextSecondary,
    )
    val Button = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = OneUi.PillText,
    )
}
