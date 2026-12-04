package app.sotaque.designsystem

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.sotaque.resources.Res
import app.sotaque.resources.figtree
import app.sotaque.resources.fraunces
import app.sotaque.resources.noto_naskh_arabic
import org.jetbrains.compose.resources.Font

/** Fraunces sempre com SOFT 100: é o serifado macio do wordmark. */
private const val FRAUNCES_SOFTNESS = 100f

@Composable
private fun displayFamily(): FontFamily {
    val weights = listOf(FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)

    return FontFamily(
        weights.map { weight ->
            Font(
                Res.font.fraunces,
                weight = weight,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight.weight),
                    FontVariation.Setting("SOFT", FRAUNCES_SOFTNESS),
                ),
            )
        },
    )
}

@Composable
private fun textFamily(): FontFamily {
    val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

    return FontFamily(weights.map { Font(Res.font.figtree, weight = it) })
}

@Composable
fun arabicFamily(): FontFamily = FontFamily(Font(Res.font.noto_naskh_arabic, weight = FontWeight.Medium))

@Composable
fun sotaqueTypography(): Typography {
    val display = displayFamily()
    val text = textFamily()

    return Typography(
        // --text-target-lg: a frase no idioma estudado (cartão de revisão), em Figtree, não em Fraunces.
        displayMedium = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 44.sp),
        displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 40.sp),
        headlineMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
        headlineSmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
        titleMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp),
        bodyLarge = TextStyle(fontFamily = text, fontSize = 17.sp, lineHeight = 26.sp),
        bodyMedium = TextStyle(fontFamily = text, fontSize = 15.sp, lineHeight = 22.sp),
        labelLarge = TextStyle(fontFamily = text, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    )
}
