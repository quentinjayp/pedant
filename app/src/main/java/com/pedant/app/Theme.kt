package com.pedant.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/**
 * The app's soft pastel palette: a mist-blue canvas, pastel cyan as the main colour, pastel violet
 * as the second (the learner's lines, sounds and word tags), and pastel orange for the main action.
 * Text on the pastel fills is dark, since white doesn't read on them.
 */
object Pastel {
    val Bg = Color(0xFFD4E5EA)
    val White = Color(0xFFFFFFFF)
    val SurfaceLow = Color(0xFFF4FAFC)
    val SurfaceContainer = Color(0xFFE4F0F3)
    val SurfaceHigh = Color(0xFFC6DBE1)
    val Ink = Color(0xFF162B33)
    val InkSoft = Color(0xFF425A63)
    val Outline = Color(0xFF7C959E)
    val OutlineSoft = Color(0xFFB3C9D1)

    // Main colour: pastel cyan.
    val Primary = Color(0xFF7CE8F7)
    val PrimarySoft = Color(0xFFB3F2FC)
    val PrimaryDark = Color(0xFF09525E)
    val PrimaryContainer = Color(0xFFE0F9FD)
    val PrimaryInk = Color(0xFF063740)
    /** The cyan deepened, for a mark on white. */
    val Teal = Color(0xFF34BCD0)

    // Second colour: pastel violet.
    val Violet = Color(0xFFA89FF9)
    val VioletSoft = Color(0xFFC9C3FC)
    val VioletDark = Color(0xFF2A1E7A)
    val VioletContainer = Color(0xFFECE9FE)
    val VioletInk = Color(0xFF1D1359)

    // The main action: pastel orange.
    val Cta = Color(0xFFFFC266)
    val CtaPressed = Color(0xFFFFB547)
    val CtaDark = Color(0xFF7A4600)
    val CtaContainer = Color(0xFFFFF0D6)
    val CtaInk = Color(0xFF3D2200)

    // Words said right, and wrong.
    val Right = Color(0xFF2E7D32)
    val Wrong = Color(0xFFC62828)
    val RightContainer = Color(0xFFE3F3E4)
    val WrongContainer = Color(0xFFFCE4E4)

    // Pastel pink: one of the matched pairs' colours in the quiz.
    val Pink = Color(0xFFF2A7CF)
    val PinkContainer = Color(0xFFFCE6F2)
    val PinkDark = Color(0xFF7A1F52)

    // Pastel yellow: another of the matched pairs' colours.
    val Yellow = Color(0xFFF2D24B)
    val YellowContainer = Color(0xFFFFF8D6)
    val YellowDark = Color(0xFF5C4A00)
}

/** The logo's own colours, brighter than the app's: orange, violet and cyan. */
object LogoColors {
    val Orange = Color(0xFFFF9A00)
    val Violet = Color(0xFF1B00FF)
    val Cyan = Color(0xFF00E4FF)
}

/**
 * Plus Jakarta Sans, the app's typeface, bundled since the app works offline: one variable font,
 * set to each weight the app uses. Scripts it lacks (Greek, Cyrillic, Devanagari, Chinese) are drawn
 * in the phone's own font.
 */
@OptIn(ExperimentalTextApi::class)
val Jakarta = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(R.font.plus_jakarta_sans, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

/** Potta One, the logo's typeface, for the app's name: cut down to the Latin letters. */
val Potta = FontFamily(Font(R.font.potta_one))

/** Material's type scale, in [Jakarta]. */
private val JakartaTypography = Typography().run {
    fun TextStyle.jakarta() = copy(fontFamily = Jakarta)
    Typography(
        displayLarge = displayLarge.jakarta(), displayMedium = displayMedium.jakarta(), displaySmall = displaySmall.jakarta(),
        headlineLarge = headlineLarge.jakarta(), headlineMedium = headlineMedium.jakarta(), headlineSmall = headlineSmall.jakarta(),
        titleLarge = titleLarge.jakarta(), titleMedium = titleMedium.jakarta(), titleSmall = titleSmall.jakarta(),
        bodyLarge = bodyLarge.jakarta(), bodyMedium = bodyMedium.jakarta(), bodySmall = bodySmall.jakarta(),
        labelLarge = labelLarge.jakarta(), labelMedium = labelMedium.jakarta(), labelSmall = labelSmall.jakarta(),
    )
}

@Composable
fun PedantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Pastel.Primary,
            onPrimary = Pastel.PrimaryInk,
            primaryContainer = Pastel.PrimaryContainer,
            onPrimaryContainer = Pastel.PrimaryInk,
            secondary = Pastel.Violet,
            onSecondary = Pastel.VioletInk,
            secondaryContainer = Pastel.VioletContainer,
            onSecondaryContainer = Pastel.VioletDark,
            tertiary = Pastel.Cta,
            onTertiary = Pastel.CtaInk,
            tertiaryContainer = Pastel.CtaContainer,
            onTertiaryContainer = Pastel.CtaInk,
            background = Pastel.Bg,
            onBackground = Pastel.Ink,
            surface = Pastel.Bg,
            onSurface = Pastel.Ink,
            surfaceVariant = Pastel.SurfaceContainer,
            onSurfaceVariant = Pastel.InkSoft,
            surfaceContainerLowest = Pastel.White,
            surfaceContainerLow = Pastel.SurfaceLow,
            surfaceContainer = Pastel.SurfaceContainer,
            surfaceContainerHigh = Pastel.White,
            surfaceContainerHighest = Pastel.SurfaceHigh,
            outline = Pastel.Outline,
            outlineVariant = Pastel.OutlineSoft,
        ),
        typography = JakartaTypography,
        content = content,
    )
}
