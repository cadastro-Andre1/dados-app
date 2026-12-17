package br.com.inovacao.estoque.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.inovacao.estoque.ChatViewModel
import br.com.inovacao.estoque.Mensagem
import br.com.inovacao.estoque.Situacao
import br.com.inovacao.estoque.dados.Livro

@Composable
fun ChatTela(vm: ChatViewModel, pedirMicrofone: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    val lista = rememberLazyListState()

    LaunchedEffect(vm.mensagens.size) {
        if (vm.mensagens.isNotEmpty()) lista.animateScrollToItem(vm.mensagens.size - 1)
    }

    if (vm.mostrarAjustes) AjustesDialogo(vm)

    Column(Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().imePadding()) {
        Cabecalho(vm)
        BarraEstoque(vm)

        LazyColumn(
            state = lista,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(vm.mensagens, key = { it.id }) { m -> Bolha(m) }
        }

        vm.aviso?.let { a ->
            Row(
                Modifier.fillMaxWidth().background(Cores.AmareloFundo).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(a, color = Cores.Azul900, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.aviso = null }) { Text("OK") }
            }
        }

        val pode = vm.estoque != null
        Row(
            Modifier.fillMaxWidth().background(Cores.Cartao).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = texto,
                onValueChange = { if (it.length <= 200) texto = it },
                placeholder = { Text(if (vm.ouvindo) "Ouvindo..." else "ISBN, título ou editora...") },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cores.Azul600, unfocusedBorderColor = Cores.Cinza300,
                    focusedContainerColor = Cores.Branco, unfocusedContainerColor = Cores.Azul050,
                    cursorColor = Cores.Azul600,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (pode) { vm.enviar(texto); texto = "" } }),
            )
            Spacer(Modifier.size(8.dp))
            BotaoMicrofone(vm.ouvindo, enabled = pode || vm.ouvindo) { pedirMicrofone() }
            Spacer(Modifier.size(6.dp))
            Box(
                Modifier.size(48.dp)
                    .background(if (pode && texto.isNotBlank()) Cores.Azul600 else Cores.Cinza300, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = { vm.enviar(texto); texto = "" }, enabled = pode && texto.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = Cores.Branco)
                }
            }
        }
    }
}

@Composable
private fun Cabecalho(vm: ChatViewModel) {
    Row(
        Modifier.fillMaxWidth().background(Cores.GradienteTopo)
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            LogoInovacao(largura = 150.dp, branco = true)
            Text(
                if (vm.nome.isNotBlank()) "CONSULTA DE ESTOQUE · ${vm.nome.uppercase()}" else "CONSULTA DE ESTOQUE",
                color = Cores.Dourado, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                maxLines = 1, modifier = Modifier.padding(top = 3.dp),
            )
        }
        IconButton(onClick = { vm.atualizarAgora() }, enabled = !vm.carregando) {
            Icon(Icons.Filled.Refresh, contentDescription = "Atualizar estoque", tint = Cores.Branco)
        }
        IconButton(onClick = { vm.alternarAudio() }) {
            Icon(
                if (vm.audioLigado) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (vm.audioLigado) "Desligar leitura" else "Ligar leitura",
                tint = if (vm.audioLigado) Cores.Branco else Cores.Branco.copy(alpha = 0.5f),
            )
        }
        IconButton(onClick = { vm.abrirHistorico() }) {
            Icon(Icons.Filled.History, contentDescription = "Histórico", tint = Cores.Branco)
        }
        IconButton(onClick = { vm.abrirAjustes() }) {
            Icon(Icons.Filled.Settings, contentDescription = "Ajustes", tint = Cores.Branco)
        }
    }
}

@Composable
private fun BarraEstoque(vm: ChatViewModel) {
    val (cor, txt) = when (vm.situacao) {
        Situacao.HOJE -> Cores.Verde to "Estoque de ${vm.dataEstoque}"
        Situacao.ANTIGO -> Cores.Amarelo to "Atenção: estoque de ${vm.dataEstoque} (não é de hoje)"
        Situacao.CARREGANDO -> Cores.Cinza500 to "Baixando o estoque..."
        Situacao.NENHUM -> Cores.Vermelho to "Sem estoque carregado — conecte à internet e toque em atualizar"
    }
    val fundo = when (vm.situacao) {
        Situacao.HOJE -> Cores.VerdeFundo
        Situacao.ANTIGO -> Cores.AmareloFundo
        Situacao.CARREGANDO -> Cores.Cinza100
        Situacao.NENHUM -> Cores.VermelhoFundo
    }
    Row(
        Modifier.fillMaxWidth().background(fundo).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (vm.carregando) {
            CircularProgressIndicator(Modifier.size(10.dp), strokeWidth = 1.5.dp, color = cor)
        } else {
            Box(Modifier.size(8.dp).background(cor, CircleShape))
        }
        Spacer(Modifier.size(8.dp))
        Text(txt, color = cor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BotaoMicrofone(ouvindo: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val anim = rememberInfiniteTransition(label = "mic")
    val escala by anim.animateFloat(
        initialValue = 1f, targetValue = if (ouvindo) 1.15f else 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "escala",
    )
    Box(
        Modifier.size(48.dp).scale(if (ouvindo) escala else 1f)
            .background(if (ouvindo) Cores.Vermelho else Cores.Azul100, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(if (ouvindo) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = if (ouvindo) "Parar" else "Falar", tint = if (ouvindo) Cores.Branco else Cores.Azul600)
        }
    }
}

@Composable
private fun Bolha(m: Mensagem) {
    val forma = RoundedCornerShape(16.dp, 16.dp, if (m.doUsuario) 4.dp else 16.dp, if (m.doUsuario) 16.dp else 4.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = if (m.doUsuario) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.widthIn(max = 340.dp)
                .shadow(if (m.doUsuario) 0.dp else 1.dp, forma)
                .background(
                    when {
                        m.doUsuario -> Cores.Azul600
                        m.erro -> Cores.VermelhoFundo
                        else -> Cores.Branco
                    },
                    forma,
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                m.texto,
                color = when {
                    m.doUsuario -> Cores.Branco
                    m.erro -> Cores.Vermelho
                    else -> Cores.Cinza900
                },
                fontSize = 15.sp,
            )
            m.livros.forEach { CartaoLivro(it) }
            if (m.rodape.isNotBlank()) {
                Text(m.rodape, color = if (m.rodape.startsWith("ATENÇÃO")) Cores.Amarelo else Cores.Cinza500,
                    fontSize = 11.sp)
            }
        }
    }
}

/** Cartão no padrão KPI da Inovação: fundo branco, faixa esquerda azul, quantidade em destaque. */
@Composable
private fun CartaoLivro(l: Livro) {
    val disp = l.quantidade > 0
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(10.dp))
            .background(Cores.Azul050)
            .border(1.dp, Cores.Cinza100, RoundedCornerShape(10.dp)),
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(Cores.Azul600))
        Column(Modifier.weight(1f).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(l.titulo, color = Cores.Azul900, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("EDITORA", color = Cores.Cinza500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            Text(l.editora.ifBlank { "não informada" }, color = Cores.Cinza700, fontSize = 13.sp)
            if (l.isbn.isNotBlank()) {
                Text("ISBN ${l.isbn}", color = Cores.Cinza500, fontSize = 11.sp, style = TextoNumeros)
            }
        }
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("EM ESTOQUE", color = Cores.Cinza500, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            Text(
                if (disp) "%,d".format(l.quantidade).replace(',', '.') else "0",
                color = if (disp) Cores.Azul900 else Cores.Vermelho,
                fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, style = TextoNumeros,
            )
            Etiqueta(if (disp) "Disponível" else "Sem estoque", if (disp) Cores.Verde else Cores.Vermelho,
                if (disp) Cores.VerdeFundo else Cores.VermelhoFundo)
        }
    }
}

@Composable
private fun Etiqueta(texto: String, cor: Color, fundo: Color) {
    Row(
        Modifier.background(fundo, RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).background(cor, CircleShape))
        Spacer(Modifier.size(5.dp))
        Text(texto, color = cor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
