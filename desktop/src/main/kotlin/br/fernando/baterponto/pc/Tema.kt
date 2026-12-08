package br.fernando.baterponto.pc

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font

/** As mesmas cores e fontes do celular (app/src/main/.../ui/theme/Tema.kt). */
object Cores {
    val Fundo = Color(0xFF0B0E12)
    val Superficie = Color(0xFF151A21)
    val SuperficieAlta = Color(0xFF1E252E)
    val Tinta = Color(0xFFEEF1F4)
    val TintaFraca = Color(0xFFB4BCC6)
    val Apagado = Color(0xFF7C8794)
    val Linha = Color(0xFF232A33)
    val LinhaForte = Color(0xFF39424D)
    val Amarelo = Color(0xFFFFD600)
    val AmareloTinta = Color(0xFF0F0A02)
    val Erro = Color(0xFFF26D8E)
}

object Fontes {
    val Sans = FontFamily(
        Font("plex_sans_regular.ttf", FontWeight.Normal),
        Font("plex_sans_medium.ttf", FontWeight.Medium),
        Font("plex_sans_semibold.ttf", FontWeight.SemiBold),
    )
    val Mono = FontFamily(Font("plex_mono_regular.ttf", FontWeight.Normal))
}

private val Esquema = darkColorScheme(
    primary = Cores.Amarelo,
    onPrimary = Cores.AmareloTinta,
    secondaryContainer = Color(0xFF3A3410),
    onSecondaryContainer = Cores.Amarelo,
    background = Cores.Fundo,
    onBackground = Cores.Tinta,
    surface = Cores.Fundo,
    onSurface = Cores.Tinta,
    surfaceVariant = Cores.SuperficieAlta,
    onSurfaceVariant = Cores.TintaFraca,
    surfaceContainerLowest = Cores.Fundo,
    surfaceContainerLow = Cores.Superficie,
    surfaceContainer = Cores.Superficie,
    surfaceContainerHigh = Cores.Superficie,
    surfaceContainerHighest = Cores.Superficie,
    outline = Cores.LinhaForte,
    outlineVariant = Cores.Linha,
    error = Cores.Erro,
)

private val Tipografia: Typography = Typography().run {
    fun TextStyle.plex() = copy(fontFamily = Fontes.Sans)
    Typography(
        displayLarge = displayLarge.plex(),
        displayMedium = displayMedium.plex(),
        displaySmall = displaySmall.plex(),
        headlineLarge = headlineLarge.plex().copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = headlineMedium.plex().copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = headlineSmall.plex().copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.plex().copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.plex().copy(fontWeight = FontWeight.Medium),
        titleSmall = titleSmall.plex().copy(fontWeight = FontWeight.Medium),
        bodyLarge = bodyLarge.plex(),
        bodyMedium = bodyMedium.plex(),
        bodySmall = bodySmall.plex(),
        labelLarge = labelLarge.plex().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.plex(),
        labelSmall = labelSmall.plex(),
    )
}

@Composable
fun TemaPc(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, typography = Tipografia, content = conteudo)
}
