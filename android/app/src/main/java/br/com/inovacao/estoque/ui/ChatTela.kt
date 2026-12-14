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
import androidx.compose.material.icons.filled.Key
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
import androidx.compose.ui.draw.scale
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
                Modifier.fillMaxWidth().background(Cores.CartaoClaro).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(a, color = Cores.Alerta, fontSize = 13.sp, modifier = Modifier.weight(1f))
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { if (pode) { vm.enviar(texto); texto = "" } }),
            )
            Spacer(Modifier.size(8.dp))
            BotaoMicrofone(vm.ouvindo, enabled = pode || vm.ouvindo) { pedirMicrofone() }
            Spacer(Modifier.size(6.dp))
            Box(
                Modifier.size(48.dp)
                    .background(if (pode && texto.isNotBlank()) Cores.Primaria else Cores.CartaoClaro, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = { vm.enviar(texto); texto = "" }, enabled = pode && texto.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = Cores.Texto)
                }
            }
        }
    }
}

@Composable
private fun Cabecalho(vm: ChatViewModel) {
    Row(
        Modifier.fillMaxWidth().background(Cores.Cartao).padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Estoque", color = Cores.Texto, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            if (vm.nome.isNotBlank()) Text(vm.nome, color = Cores.Fraco, fontSize = 12.sp, maxLines = 1)
        }
        IconButton(onClick = { vm.atualizarAgora() }, enabled = !vm.carregando) {
            Icon(Icons.Filled.Refresh, contentDescription = "Atualizar estoque", tint = Cores.Texto)
        }
        IconButton(onClick = { vm.alternarAudio() }) {
            Icon(
                if (vm.audioLigado) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (vm.audioLigado) "Desligar leitura" else "Ligar leitura",
                tint = if (vm.audioLigado) Cores.Primaria else Cores.Fraco,
            )
        }
        IconButton(onClick = { vm.abrirHistorico() }) {
            Icon(Icons.Filled.History, contentDescription = "Histórico", tint = Cores.Texto)
        }
        IconButton(onClick = { vm.trocarCodigo() }) {
            Icon(Icons.Filled.Key, contentDescription = "Trocar código de acesso", tint = Cores.Fraco)
        }
    }
}

@Composable
private fun BarraEstoque(vm: ChatViewModel) {
    val (cor, txt) = when (vm.situacao) {
        Situacao.HOJE -> Cores.Ok to "Estoque de ${vm.dataEstoque}"
        Situacao.ANTIGO -> Cores.Alerta to "Atenção: estoque de ${vm.dataEstoque} (não é de hoje)"
        Situacao.CARREGANDO -> Cores.Fraco to "Baixando o estoque..."
        Situacao.NENHUM -> Cores.Erro to "Sem estoque carregado — conecte à internet e toque em atualizar"
    }
    Row(
        Modifier.fillMaxWidth().background(cor.copy(alpha = 0.12f)).padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (vm.carregando) {
            CircularProgressIndicator(Modifier.size(10.dp), strokeWidth = 1.5.dp, color = cor)
        } else {
            Box(Modifier.size(8.dp).background(cor, CircleShape))
        }
        Spacer(Modifier.size(8.dp))
        Text(txt, color = cor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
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
            .background(if (ouvindo) Cores.Erro else Cores.CartaoClaro, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(if (ouvindo) Icons.Filled.Stop else Icons.Filled.Mic,
                contentDescription = if (ouvindo) "Parar" else "Falar", tint = Cores.Texto)
        }
    }
}

@Composable
private fun Bolha(m: Mensagem) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (m.doUsuario) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(
            Modifier.widthIn(max = 340.dp)
                .background(
                    when {
                        m.doUsuario -> Cores.Primaria
                        m.erro -> Cores.Erro.copy(alpha = 0.15f)
                        else -> Cores.Cartao
                    },
                    RoundedCornerShape(16.dp, 16.dp, if (m.doUsuario) 4.dp else 16.dp, if (m.doUsuario) 16.dp else 4.dp),
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(m.texto, color = if (m.erro) Cores.Erro else Cores.Texto, fontSize = 15.sp)
            m.livros.forEach { CartaoLivro(it) }
            if (m.rodape.isNotBlank()) {
                Text(m.rodape, color = if (m.rodape.startsWith("ATENÇÃO")) Cores.Alerta else Cores.Fraco, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun CartaoLivro(l: Livro) {
    Column(
        Modifier.fillMaxWidth()
            .background(Cores.CartaoClaro, RoundedCornerShape(10.dp))
            .border(1.dp, Cores.Borda, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(l.titulo, color = Cores.Texto, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        val disp = l.quantidade > 0
        Etiqueta(if (disp) "${l.quantidade} em estoque" else "Sem estoque", if (disp) Cores.Ok else Cores.Erro)
        Text("Editora: ${l.editora.ifBlank { "não informada" }}", color = Cores.Fraco, fontSize = 12.sp)
        if (l.isbn.isNotBlank()) Text("ISBN ${l.isbn}", color = Cores.Fraco, fontSize = 11.sp)
    }
}

@Composable
private fun Etiqueta(texto: String, cor: Color) {
    Text(
        texto, color = cor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.background(cor.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}
