package br.com.inovacao.estoque

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import br.com.inovacao.estoque.ui.ChatTela
import br.com.inovacao.estoque.ui.CodigoTela
import br.com.inovacao.estoque.ui.HistoricoTela
import br.com.inovacao.estoque.ui.TemaEstoque

class MainActivity : ComponentActivity() {

    private val vm: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Bloqueia print, gravação de tela e miniatura nos apps recentes.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)

        setContent {
            TemaEstoque {
                val permissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
                    if (ok) vm.microfone() else vm.aviso = "Sem permissão do microfone. Você pode digitar a pergunta."
                }
                val pedirMicrofone = {
                    if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        vm.microfone()
                    } else {
                        permissao.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                when (vm.tela) {
                    Tela.CODIGO -> CodigoTela(vm)
                    Tela.HISTORICO -> {
                        BackHandler { vm.tela = Tela.CHAT }
                        HistoricoTela(vm)
                    }
                    Tela.CHAT -> ChatTela(vm, pedirMicrofone)
                }
            }
        }
    }
}
