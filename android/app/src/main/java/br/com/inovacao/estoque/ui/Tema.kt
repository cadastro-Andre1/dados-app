package br.com.inovacao.estoque.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Cores {
    val Fundo = Color(0xFF0D1117)
    val Cartao = Color(0xFF161B22)
    val CartaoClaro = Color(0xFF1F2630)
    val Borda = Color(0xFF2A3240)
    val Texto = Color(0xFFE6EDF3)
    val Fraco = Color(0xFF8B98A8)
    val Primaria = Color(0xFF2F81F7)
    val Ok = Color(0xFF3FB950)
    val Alerta = Color(0xFFD29922)
    val Erro = Color(0xFFF85149)
}

private val esquema = darkColorScheme(
    primary = Cores.Primaria,
    onPrimary = Color.White,
    background = Cores.Fundo,
    onBackground = Cores.Texto,
    surface = Cores.Cartao,
    onSurface = Cores.Texto,
    surfaceVariant = Cores.CartaoClaro,
    onSurfaceVariant = Cores.Fraco,
    outline = Cores.Borda,
    error = Cores.Erro,
)

@Composable
fun TemaEstoque(conteudo: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = conteudo)
}
