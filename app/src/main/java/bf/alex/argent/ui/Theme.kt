package bf.alex.argent.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Palette volontairement courte, et chaque couleur veut dire quelque chose :
 * ocre = action, vert = epargne, rouge = depassement. Rien de decoratif.
 * Fond clair et contraste eleve, parce que l'ecran se lit en plein soleil.
 */
object Teintes {
    val Fond = Color(0xFFF7F5F0)
    val Surface = Color(0xFFFFFFFF)
    val Encre = Color(0xFF1A1A17)
    val Attenue = Color(0xFF6B6A63)
    val Ligne = Color(0xFFE4E1D9)
    val LigneForte = Color(0xFFD5D1C7)
    val Piste = Color(0xFFECE9E1)

    val Ocre = Color(0xFFB45309)
    val OcreSombre = Color(0xFF8A3F07)
    val OcreVoile = Color(0xFFFBF1E7)

    val Vert = Color(0xFF15803D)
    val VertSombre = Color(0xFF1A5A2B)
    val VertVoile = Color(0xFFF0F7F1)
    val VertLigne = Color(0xFFA8CDB0)

    val Rouge = Color(0xFFB91C1C)
    val RougeVoile = Color(0xFFFDF2F2)
    val RougeLigne = Color(0xFFE8C9C9)

    val AmbreVoile = Color(0xFFFAEEDA)
    val AmbreLigne = Color(0xFFEBD3A8)
    val AmbreEncre = Color(0xFF6B4A08)
}

private val schema = lightColorScheme(
    primary = Teintes.Ocre,
    onPrimary = Color.White,
    secondary = Teintes.Vert,
    onSecondary = Color.White,
    error = Teintes.Rouge,
    onError = Color.White,
    background = Teintes.Fond,
    onBackground = Teintes.Encre,
    surface = Teintes.Surface,
    onSurface = Teintes.Encre,
    surfaceVariant = Teintes.Piste,
    onSurfaceVariant = Teintes.Attenue,
    outline = Teintes.LigneForte,
    outlineVariant = Teintes.Ligne
)

private val typo = Typography(
    displaySmall = TextStyle(fontSize = 44.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp
    )
)

@Composable
fun ThemeMonArgent(contenu: @Composable () -> Unit) {
    MaterialTheme(colorScheme = schema, typography = typo, content = contenu)
}
