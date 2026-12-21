package app.audioguide.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.audioguide.resources.Res
import app.audioguide.resources.newsreader_italic
import app.audioguide.resources.newsreader_medium
import app.audioguide.resources.newsreader_regular
import org.jetbrains.compose.resources.Font

// « Le mur » : un mur chaud, le cartel en papier plus clair posé dessus, de l'encre pour le texte.
private val LightColors = lightColorScheme(
    primary = Color(0xFF1F1C17),
    onPrimary = Color(0xFFECE6DA),
    primaryContainer = Color(0xFFE2D9C8),
    onPrimaryContainer = Color(0xFF1F1C17),
    secondary = Color(0xFF6D655A),
    onSecondary = Color(0xFFFBF8F1),
    secondaryContainer = Color(0xFFE2D9C8),
    onSecondaryContainer = Color(0xFF1F1C17),
    background = Color(0xFFECE6DA),
    onBackground = Color(0xFF1F1C17),
    surface = Color(0xFFECE6DA),
    onSurface = Color(0xFF1F1C17),
    surfaceVariant = Color(0xFFFBF8F1),
    onSurfaceVariant = Color(0xFF6D655A),
    surfaceContainer = Color(0xFFECE6DA),
    surfaceContainerHigh = Color(0xFFFBF8F1),
    outline = Color(0xFF6D655A),
    outlineVariant = Color(0xFFCFC6B6),
    error = Color(0xFF9B2D30),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE9E4D8),
    onPrimary = Color(0xFF171614),
    primaryContainer = Color(0xFF2B2924),
    onPrimaryContainer = Color(0xFFE9E4D8),
    secondary = Color(0xFF9B9486),
    onSecondary = Color(0xFF171614),
    secondaryContainer = Color(0xFF2B2924),
    onSecondaryContainer = Color(0xFFE9E4D8),
    background = Color(0xFF171614),
    onBackground = Color(0xFFE9E4D8),
    surface = Color(0xFF171614),
    onSurface = Color(0xFFE9E4D8),
    surfaceVariant = Color(0xFF201F1C),
    onSurfaceVariant = Color(0xFF9B9486),
    surfaceContainer = Color(0xFF171614),
    surfaceContainerHigh = Color(0xFF201F1C),
    outline = Color(0xFF9B9486),
    outlineVariant = Color(0xFF36332D),
    error = Color(0xFFE07A7A),
)

/** Coins quasi droits : un cartel est une plaque, pas une carte arrondie. */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(2.dp),
    extraLarge = RoundedCornerShape(2.dp),
)

/** Chiffres et inventaire : chasse fixe, comme une étiquette de réserve. */
val InventoryStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 11.sp,
    letterSpacing = 0.5.sp,
)

@Composable
fun AudioguideTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    // Newsreader (SIL OFL 1.1, voir composeResources/font/OFL-Newsreader.txt), instances statiques de la police variable.
    val serif = FontFamily(
        Font(Res.font.newsreader_regular, FontWeight.Normal),
        Font(Res.font.newsreader_medium, FontWeight.Medium),
        Font(Res.font.newsreader_italic, FontWeight.Normal, FontStyle.Italic),
    )
    val typography = remember(serif) {
        val base = Typography()
        base.copy(
            displaySmall = base.displaySmall.copy(fontFamily = serif),
            headlineLarge = base.headlineLarge.copy(fontFamily = serif, fontSize = 32.sp, lineHeight = 36.sp, fontWeight = FontWeight.Normal),
            headlineMedium = base.headlineMedium.copy(fontFamily = serif, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Normal),
            headlineSmall = base.headlineSmall.copy(fontFamily = serif, fontWeight = FontWeight.Normal),
            titleLarge = base.titleLarge.copy(fontFamily = serif, fontWeight = FontWeight.Normal),
            // Titre d'une œuvre dans une liste : serif italique.
            titleMedium = base.titleMedium.copy(fontFamily = serif, fontStyle = FontStyle.Italic, fontSize = 18.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal),
            bodyLarge = base.bodyLarge.copy(fontFamily = serif, fontSize = 17.sp, lineHeight = 25.sp),
            labelMedium = base.labelMedium.copy(letterSpacing = 0.8.sp),
        )
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = typography,
        shapes = AppShapes,
        content = content,
    )
}
