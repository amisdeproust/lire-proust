package fr.samp.proustreader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.samp.proustreader.data.ReaderAmbiance

/** Literata embarquée (licence OFL), fournie par chaque système. */
expect val LiterataFontFamily: FontFamily

// Accents de l'application (violet et mauve), communs aux ambiances claires.
private val ProustViolet = Color(0xFF705078)
private val DeepViolet = Color(0xFF35243B)
private val Mauve = Color(0xFF9A6B91)
private val PaleMauve = Color(0xFFEADBED)
private val MauveMist = Color(0xFFF1E8F2)

/**
 * Papier, encre et nuances de chaque ambiance, repris des variables du lecteur de lireproust.fr
 * (`--reader-paper`, `--reader-ink`, `--reader-muted`, `--reader-panel`, `--reader-paper-deep` ;
 * docs/produit/reponses-site-donnees-corpus-2026-11-23.md, question H29).
 */
private data class AmbiancePalette(
    val paper: Color,
    val paperDeep: Color,
    val panel: Color,
    val ink: Color,
    val muted: Color,
)

private val IvoryPalette = AmbiancePalette(
    paper = Color(0xFFF8F5ED),
    paperDeep = Color(0xFFEEE8DA),
    panel = Color(0xFFFFFDF7),
    ink = Color(0xFF26231F),
    muted = Color(0xFF716C62),
)

private val SepiaPalette = AmbiancePalette(
    paper = Color(0xFFEEE2C8),
    paperDeep = Color(0xFFDFCFAD),
    panel = Color(0xFFF4EAD4),
    ink = Color(0xFF30271D),
    muted = Color(0xFF6C5D49),
)

private val NightPalette = AmbiancePalette(
    paper = Color(0xFF111824),
    paperDeep = Color(0xFF182233),
    panel = Color(0xFF141D2B),
    ink = Color(0xFFE8E2D7),
    muted = Color(0xFFAFA99F),
)

private fun lightScheme(palette: AmbiancePalette): ColorScheme = lightColorScheme(
    primary = ProustViolet,
    onPrimary = palette.panel,
    primaryContainer = PaleMauve,
    onPrimaryContainer = DeepViolet,
    secondary = Mauve,
    onSecondary = palette.panel,
    secondaryContainer = MauveMist,
    onSecondaryContainer = DeepViolet,
    background = palette.paper,
    onBackground = palette.ink,
    surface = palette.panel,
    onSurface = palette.ink,
    surfaceVariant = MauveMist,
    onSurfaceVariant = palette.muted,
    surfaceContainerLow = palette.paper,
    surfaceContainer = palette.paperDeep,
    surfaceContainerHigh = palette.paperDeep,
    outline = Color(0xFFB4A2B7),
    outlineVariant = Color(0xFFD9CBDC),
    inverseSurface = palette.ink,
    inverseOnSurface = palette.paper,
)

private fun nightScheme(palette: AmbiancePalette): ColorScheme = darkColorScheme(
    primary = Color(0xFFD9B8DF),
    onPrimary = DeepViolet,
    primaryContainer = Color(0xFF4A3550),
    onPrimaryContainer = Color(0xFFF1E8F2),
    secondary = Color(0xFFC9A4C2),
    onSecondary = DeepViolet,
    secondaryContainer = Color(0xFF2B2A3D),
    onSecondaryContainer = Color(0xFFEADBED),
    background = palette.paper,
    onBackground = palette.ink,
    surface = palette.panel,
    onSurface = palette.ink,
    surfaceVariant = palette.paperDeep,
    onSurfaceVariant = palette.muted,
    surfaceContainerLow = palette.panel,
    surfaceContainer = palette.paperDeep,
    surfaceContainerHigh = palette.paperDeep,
    outline = Color(0xFF6B6475),
    outlineVariant = Color(0xFF2A3446),
    inverseSurface = palette.ink,
    inverseOnSurface = palette.paper,
)

/** Schéma de couleurs d'une ambiance déjà résolue (Ivoire, Sépia ou Nuit). */
fun colorSchemeFor(ambiance: ReaderAmbiance): ColorScheme = when (ambiance) {
    ReaderAmbiance.Sepia -> lightScheme(SepiaPalette)
    ReaderAmbiance.Night -> nightScheme(NightPalette)
    ReaderAmbiance.Ivory, ReaderAmbiance.System -> lightScheme(IvoryPalette)
}

/** Couleur du papier d'une ambiance, pour les barres système. */
fun paperColorFor(ambiance: ReaderAmbiance): Color = when (ambiance) {
    ReaderAmbiance.Sepia -> SepiaPalette.paper
    ReaderAmbiance.Night -> NightPalette.paper
    ReaderAmbiance.Ivory, ReaderAmbiance.System -> IvoryPalette.paper
}

private val Shapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun ProustTheme(
    ambiance: ReaderAmbiance = ReaderAmbiance.Ivory,
    content: @Composable () -> Unit,
) {
    val resolved = ambiance.resolved(isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = colorSchemeFor(resolved),
        shapes = Shapes,
        typography = MaterialTheme.typography.copy(
            displaySmall = TextStyle(
                fontFamily = LiterataFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 34.sp,
                lineHeight = 40.sp,
            ),
            titleLarge = TextStyle(
                fontFamily = LiterataFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 22.sp,
                lineHeight = 28.sp,
            ),
            bodyLarge = TextStyle(
                fontFamily = LiterataFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 20.sp,
                lineHeight = 30.sp,
            ),
        ),
        content = content,
    )
}
