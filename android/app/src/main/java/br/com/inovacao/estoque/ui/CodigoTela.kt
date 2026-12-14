package br.com.inovacao.estoque.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.inovacao.estoque.ChatViewModel

@Composable
fun CodigoTela(vm: ChatViewModel) {
    var codigo by rememberSaveable { mutableStateOf("") }

    Box(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(46.dp).background(Cores.Primaria, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Inventory2, contentDescription = null, tint = Cores.Texto) }
                Spacer(Modifier.size(12.dp))
                Column {
                    Text("Estoque", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Cores.Texto)
                    Text("Assistente de consulta", color = Cores.Fraco, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Digite o código de acesso que o administrador passou. Você só faz isso uma vez.",
                color = Cores.Fraco, fontSize = 14.sp)
            if (vm.precisaRepositorio) {
                OutlinedTextField(
                    value = vm.repositorio,
                    onValueChange = { vm.repositorio = it.trim() },
                    label = { Text("Repositório (dono/nome)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = codigo,
                onValueChange = { if (it.length <= 40) codigo = it.uppercase() },
                label = { Text("Código de acesso") },
                placeholder = { Text("XXXX-XXXX-XXXX-XXXX-XXXX") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vm.nome,
                onValueChange = { if (it.length <= 40) vm.nome = it },
                label = { Text("Seu nome (opcional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            vm.erroCodigo?.let { Text(it, color = Cores.Erro, fontSize = 14.sp) }
            Button(
                onClick = { vm.salvarCodigo(codigo) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Entrar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = Cores.Fraco, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(6.dp))
                Text("O estoque chega criptografado e só abre com este código.", color = Cores.Fraco, fontSize = 12.sp)
            }
        }
    }
}
