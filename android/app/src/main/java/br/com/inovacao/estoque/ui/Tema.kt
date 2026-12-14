package br.com.inovacao.estoque.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.inovacao.estoque.R

/** Identidade visual da Inovação Distribuidora de Livros (mesma paleta do dashboard de margem). */
object Cores {
    val Azul900 = Color(0xFF131E3D)
    val Azul800 = Color(0xFF1B2C56)
    val Azul700 = Color(0xFF233D76)
    val Azul600 = Color(0xFF2C4A94)   // cor principal
    val Azul500 = Color(0xFF3A5CB8)
    val Azul100 = Color(0xFFE8EDF9)
    val Azul050 = Color(0xFFF4F7FD)   // fundo da página
    val Dourado = Color(0xFFC99B3F)   // acento: usar pouco
    val Verde = Color(0xFF1F9D55)
    val VerdeFundo = Color(0xFFE6F7EC)
    val Amarelo = Color(0xFFD69E12)
    val AmareloFundo = Color(0xFFFDF3DD)
    val Vermelho = Color(0xFFD13438)
    val VermelhoFundo = Color(0xFFFDEAEA)
    val Cinza900 = Color(0xFF1C2230)
    val Cinza700 = Color(0xFF48506A)
    val Cinza500 = Color(0xFF7B8399)
    val Cinza300 = Color(0xFFD7DBE6)
    val Cinza100 = Color(0xFFEEF1F7)
    val Branco = Color.White

    // nomes usados pelas telas
    val Fundo = Azul050
    val Cartao = Branco
    val CartaoClaro = Azul100
    val Borda = Cinza300
    val Texto = Cinza900
    val Titulo = Azul900
    val Fraco = Cinza500
    val Secundario = Cinza700
    val Primaria = Azul600
    val Ok = Verde
    val Alerta = Amarelo
    val Erro = Vermelho

    val GradienteTopo = Brush.verticalGradient(listOf(Azul800, Azul900))
    val GradienteAbertura = Brush.radialGradient(listOf(Azul800, Azul900))
}

private val esquema = lightColorScheme(
    primary = Cores.Azul600,
    onPrimary = Color.White,
    primaryContainer = Cores.Azul100,
    onPrimaryContainer = Cores.Azul900,
    secondary = Cores.Dourado,
    background = Cores.Azul050,
    onBackground = Cores.Cinza900,
    surface = Color.White,
    onSurface = Cores.Cinza900,
    surfaceVariant = Cores.Azul100,
    onSurfaceVariant = Cores.Cinza700,
    outline = Cores.Cinza300,
    error = Cores.Vermelho,
)

private val fonte = FontFamily.SansSerif   // no Android, a fonte do sistema (Roboto), padrão da identidade

private val tipografia = Typography().let { t ->
    Typography(
        bodyLarge = t.bodyLarge.copy(fontFamily = fonte),
        bodyMedium = t.bodyMedium.copy(fontFamily = fonte),
        titleLarge = t.titleLarge.copy(fontFamily = fonte, color = Cores.Azul900),
        labelLarge = t.labelLarge.copy(fontFamily = fonte),
    )
}

@Composable
fun TemaEstoque(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, typography = tipografia, content = conteudo)
}

/** Logo oficial. Em fundo azul escuro use branco = true (mesmo PNG, pintado de branco). */
@Composable
fun LogoInovacao(largura: Dp, branco: Boolean = false, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_inovacao),
        contentDescription = "Inovação Distribuidora de Livros",
        contentScale = ContentScale.Fit,
        colorFilter = if (branco) ColorFilter.tint(Color.White.copy(alpha = 0.95f)) else null,
        modifier = modifier.widthIn(max = largura),
    )
}

val TextoNumeros = TextStyle(fontFeatureSettings = "tnum")
