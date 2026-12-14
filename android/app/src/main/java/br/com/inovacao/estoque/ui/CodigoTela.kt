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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.draw.shadow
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
    val cores = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Cores.Azul600, unfocusedBorderColor = Cores.Cinza300,
        focusedLabelColor = Cores.Azul600, cursorColor = Cores.Azul600,
    )

    Column(
        Modifier.fillMaxSize().background(Cores.Azul050).systemBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        // abertura: gradiente azul, logo branco e rótulo dourado
        Column(
            Modifier.fillMaxWidth().background(Cores.GradienteAbertura).padding(horizontal = 28.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LogoInovacao(largura = 230.dp, branco = true)
            Spacer(Modifier.height(14.dp))
            Text("CONSULTA DE ESTOQUE", color = Cores.Dourado, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp)
        }

        Column(
            Modifier.padding(20.dp).fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(10.dp))
                .background(Cores.Branco, RoundedCornerShape(10.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Primeiro acesso", color = Cores.Azul900, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Digite o código de acesso que o administrador passou. Você só faz isso uma vez.",
                color = Cores.Cinza700, fontSize = 14.sp)
            if (vm.precisaRepositorio) {
                OutlinedTextField(
                    value = vm.repositorio,
                    onValueChange = { vm.repositorio = it.trim() },
                    label = { Text("Repositório (dono/nome)") },
                    singleLine = true, colors = cores,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = codigo,
                onValueChange = { if (it.length <= 40) codigo = it.uppercase() },
                label = { Text("Código de acesso") },
                placeholder = { Text("XXXX-XXXX-XXXX-XXXX-XXXX") },
                singleLine = true, colors = cores,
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
                singleLine = true, colors = cores,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            vm.erroCodigo?.let {
                Text(it, color = Cores.Vermelho, fontSize = 14.sp,
                    modifier = Modifier.background(Cores.VermelhoFundo, RoundedCornerShape(8.dp)).padding(10.dp))
            }
            Button(
                onClick = { vm.salvarCodigo(codigo) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cores.Azul600, contentColor = Cores.Branco),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Entrar", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = Cores.Cinza500, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(6.dp))
                Text("O estoque chega criptografado e só abre com este código.", color = Cores.Cinza500, fontSize = 12.sp)
            }
        }
    }
}
