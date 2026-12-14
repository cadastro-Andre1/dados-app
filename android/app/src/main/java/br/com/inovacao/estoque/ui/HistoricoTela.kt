package br.com.inovacao.estoque.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.inovacao.estoque.ChatViewModel
import br.com.inovacao.estoque.Tela
import br.com.inovacao.estoque.dados.ItemHistorico

@Composable
fun HistoricoTela(vm: ChatViewModel) {
    Column(Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().background(Cores.GradienteTopo).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.tela = Tela.CHAT }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Cores.Branco)
            }
            Text("Meu histórico", color = Cores.Branco, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                modifier = Modifier.weight(1f))
            if (vm.historico.isNotEmpty()) TextButton(onClick = { vm.limparHistorico() }) {
                Text("Limpar", color = Cores.Dourado, fontWeight = FontWeight.Bold)
            }
        }
        Text("Últimas 100 consultas feitas neste celular. Fica só aqui, criptografado.",
            color = Cores.Fraco, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        if (vm.historico.isEmpty()) Text("Nenhuma consulta ainda.", color = Cores.Fraco, modifier = Modifier.padding(16.dp))
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.historico) { ItemLinha(it) }
        }
    }
}

@Composable
private fun ItemLinha(h: ItemHistorico) {
    var aberto by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().background(Cores.Branco, RoundedCornerShape(10.dp))
            .border(1.dp, Cores.Cinza100, RoundedCornerShape(10.dp)).clickable { aberto = !aberto }
            .padding(12.dp),
    ) {
        Text(h.dataHora, color = Cores.Fraco, fontSize = 11.sp)
        Text(h.pergunta, color = Cores.Azul900, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(h.resposta, color = Cores.Cinza700, fontSize = 13.sp, maxLines = if (aberto) Int.MAX_VALUE else 2,
            overflow = TextOverflow.Ellipsis)
    }
}
