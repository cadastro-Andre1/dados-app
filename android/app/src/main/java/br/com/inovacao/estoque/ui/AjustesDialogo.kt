package br.com.inovacao.estoque.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.inovacao.estoque.ChatViewModel

@Composable
fun AjustesDialogo(vm: ChatViewModel) {
    val contexto = LocalContext.current
    fun abrir(intent: Intent) {
        try {
            contexto.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            vm.aviso = "Não consegui abrir essa tela neste celular."
        }
    }

    AlertDialog(
        onDismissRequest = { vm.mostrarAjustes = false },
        containerColor = Cores.Branco,
        title = { Text("Ajustes", color = Cores.Azul900, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Rotulo("VOZ DA LEITURA")
                if (vm.vozes.isEmpty()) {
                    Text("Nenhuma voz em português encontrada. Instale a voz do Google pelo botão abaixo.",
                        color = Cores.Cinza700, fontSize = 13.sp)
                } else {
                    Column(Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())) {
                        vm.vozes.forEach { v ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .background(if (v.nome == vm.vozEscolhida) Cores.Azul100 else Cores.Branco,
                                        RoundedCornerShape(8.dp))
                                    .clickable { vm.escolherVoz(v.nome) }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = v.nome == vm.vozEscolhida,
                                    onClick = { vm.escolherVoz(v.nome) },
                                    colors = RadioButtonDefaults.colors(selectedColor = Cores.Azul600),
                                )
                                Text(v.rotulo, color = Cores.Cinza900, fontSize = 13.sp)
                            }
                        }
                    }
                    Text("Toque numa voz para ouvir. As vozes \"no aparelho\" não usam internet.",
                        color = Cores.Cinza500, fontSize = 12.sp)
                }

                Rotulo("VELOCIDADE: " + "%.1f".format(vm.velocidade).replace('.', ',') + "x")
                Slider(
                    value = vm.velocidade,
                    onValueChange = { vm.mudarVelocidade((it * 10).toInt() / 10f) },
                    valueRange = 0.7f..1.5f,
                    onValueChangeFinished = { vm.testarVoz() },
                    colors = SliderDefaults.colors(thumbColor = Cores.Azul600, activeTrackColor = Cores.Azul600),
                )

                Rotulo("VOZ MAIS NATURAL")
                Text("Se as vozes parecerem robóticas, instale ou atualize os \"Serviços de fala do Google\" e " +
                    "escolha-o como mecanismo de voz nas configurações do Android. Depois volte aqui e teste.",
                    color = Cores.Cinza700, fontSize = 13.sp)
                OutlinedButton(onClick = {
                    abrir(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.tts")))
                }, modifier = Modifier.fillMaxWidth()) { Text("Instalar voz do Google", color = Cores.Azul600) }
                OutlinedButton(onClick = { abrir(Intent("com.android.settings.TTS_SETTINGS")) },
                    modifier = Modifier.fillMaxWidth()) { Text("Configurações de voz do Android", color = Cores.Azul600) }

                Spacer(Modifier.size(4.dp))
                Rotulo("ACESSO")
                OutlinedButton(onClick = { vm.mostrarAjustes = false; vm.trocarCodigo() },
                    modifier = Modifier.fillMaxWidth()) { Text("Trocar código de acesso", color = Cores.Cinza700) }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.mostrarAjustes = false }) {
                Text("Fechar", color = Cores.Azul600, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun Rotulo(texto: String) {
    Text(texto, color = Cores.Cinza500, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
}
