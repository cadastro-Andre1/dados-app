package br.com.inovacao.estoque

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.inovacao.estoque.dados.Estoque
import br.com.inovacao.estoque.dados.ItemHistorico
import br.com.inovacao.estoque.dados.Livro
import br.com.inovacao.estoque.dados.Repositorio
import br.com.inovacao.estoque.dados.Sessao
import br.com.inovacao.estoque.voz.OpcaoVoz
import br.com.inovacao.estoque.voz.Voz
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class Tela { CODIGO, CHAT, HISTORICO }

/** NENHUM = sem estoque carregado; HOJE = arquivo de hoje; ANTIGO = arquivo de outro dia (aviso). */
enum class Situacao { CARREGANDO, HOJE, ANTIGO, NENHUM }

data class Mensagem(
    val id: Long,
    val doUsuario: Boolean,
    val texto: String,
    val livros: List<Livro> = emptyList(),
    val rodape: String = "",
    val erro: Boolean = false,
)

class ChatViewModel(app: Application) : AndroidViewModel(app) {

    private val sessao = Sessao(app)
    private val repo = Repositorio(app, sessao)
    private var contador = 0L
    private var jobAtualizacao: Job? = null
    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")

    var tela by mutableStateOf(if (sessao.configurado) Tela.CHAT else Tela.CODIGO)
    var estoque by mutableStateOf<Estoque?>(null)
        private set
    var situacao by mutableStateOf(Situacao.CARREGANDO)
        private set
    var dataEstoque by mutableStateOf("")
        private set
    var carregando by mutableStateOf(false)
        private set
    var ouvindo by mutableStateOf(false)
        private set
    var audioLigado by mutableStateOf(sessao.audioLigado)
        private set
    var aviso by mutableStateOf<String?>(null)
    var erroCodigo by mutableStateOf<String?>(null)
    var nome by mutableStateOf(sessao.nome)
    var repositorio by mutableStateOf(sessao.repositorio)
    val precisaRepositorio = BuildConfig.ESTOQUE_REPOSITORIO.isBlank()
    var historico by mutableStateOf<List<ItemHistorico>>(emptyList())
        private set
    val mensagens = mutableStateListOf<Mensagem>()

    val voz = Voz(app, aoReconhecer = { enviar(it) }, aoMudarEstado = { ouvindo = it }, aoErro = { aviso = it })

    var mostrarAjustes by mutableStateOf(false)
    var vozes by mutableStateOf<List<OpcaoVoz>>(emptyList())
        private set
    var vozEscolhida by mutableStateOf(sessao.vozNome)
        private set
    var velocidade by mutableStateOf(sessao.velocidadeVoz)
        private set

    init {
        voz.vozPreferida = sessao.vozNome
        voz.velocidade = sessao.velocidadeVoz
        voz.aoFicarPronto = { vozes = voz.opcoes() }
        if (sessao.configurado) iniciar()
    }

    fun abrirAjustes() {
        vozes = voz.opcoes()
        if (vozEscolhida.isBlank()) vozEscolhida = vozes.firstOrNull()?.nome ?: ""
        mostrarAjustes = true
    }

    fun escolherVoz(nome: String) {
        vozEscolhida = nome
        sessao.vozNome = nome
        voz.vozPreferida = nome
        voz.testar()
    }

    fun mudarVelocidade(v: Float) {
        velocidade = v
        sessao.velocidadeVoz = v
        voz.velocidade = v
    }

    fun testarVoz() = voz.testar()

    private fun msg(doUsuario: Boolean, texto: String, livros: List<Livro> = emptyList(), rodape: String = "",
                    erro: Boolean = false) = Mensagem(++contador, doUsuario, texto, livros, rodape, erro)

    fun salvarCodigo(codigo: String) {
        erroCodigo = null
        if (precisaRepositorio && !Regex("^[\\w.-]+/[\\w.-]+$").matches(repositorio.trim())) {
            erroCodigo = "Informe o repositório no formato dono/nome."
            return
        }
        if (codigo.filter { it.isLetterOrDigit() }.length < 12) {
            erroCodigo = "Código incompleto. Ele tem 20 letras e números (ex.: ABCD-EFGH-JKLM-NPQR-STUV)."
            return
        }
        sessao.esquecerCodigo()
        sessao.codigo = codigo.trim()
        sessao.nome = nome.trim()
        if (precisaRepositorio) sessao.repositorio = repositorio.trim()
        repo.apagarCopiaLocal()
        tela = Tela.CHAT
        iniciar()
    }

    private fun iniciar() {
        mensagens.clear()
        mensagens.add(msg(false, "Olá${if (nome.isNotBlank()) ", $nome" else ""}! Pergunte por ISBN, título ou editora. " +
            "Toque no microfone para falar."))
        jobAtualizacao?.cancel()
        jobAtualizacao = viewModelScope.launch {
            while (isActive) {
                atualizar()
                delay(30 * 60 * 1000L)
            }
        }
    }

    fun atualizarAgora() {
        viewModelScope.launch { atualizar(manual = true) }
    }

    private suspend fun atualizar(manual: Boolean = false) {
        if (carregando) return
        carregando = true
        if (estoque == null) situacao = Situacao.CARREGANDO
        when (val r = repo.carregar()) {
            is Repositorio.Resultado.Ok -> {
                estoque = r.estoque
                marcarData(r.estoque.geradoEm)
                if (r.atualizado && mensagens.size > 1) aviso = "Estoque atualizado: $dataEstoque."
                else if (r.avisoRede && manual) aviso = "Sem internet agora. Usando o estoque de $dataEstoque."
                else if (manual) aviso = "Você já está com o estoque mais recente ($dataEstoque)."
            }
            is Repositorio.Resultado.CodigoIncorreto -> {
                sessao.esquecerCodigo()
                erroCodigo = "Código de acesso incorreto ou alterado pelo administrador. Digite o código atual."
                jobAtualizacao?.cancel()
                tela = Tela.CODIGO
            }
            is Repositorio.Resultado.Erro -> {
                if (estoque == null) situacao = Situacao.NENHUM
                aviso = r.mensagem
            }
        }
        carregando = false
    }

    private fun marcarData(gerado: String) {
        try {
            val d = LocalDateTime.parse(gerado)
            dataEstoque = d.format(formatoData)
            situacao = if (d.toLocalDate() == LocalDate.now()) Situacao.HOJE else Situacao.ANTIGO
        } catch (e: Exception) {
            dataEstoque = gerado
            situacao = Situacao.ANTIGO
        }
    }

    fun enviar(textoBruto: String) {
        val texto = textoBruto.trim()
        if (texto.isEmpty()) return
        mensagens.add(msg(true, texto))
        val est = estoque
        if (est == null) {
            mensagens.add(msg(false, "O estoque ainda não foi carregado. Toque em Atualizar com internet.", erro = true))
            return
        }
        viewModelScope.launch {
            val r = withContext(Dispatchers.Default) { est.responder(texto) }
            val rodape = if (situacao == Situacao.ANTIGO) "ATENÇÃO: estoque de $dataEstoque (não é de hoje)"
            else "Estoque de $dataEstoque"
            mensagens.add(msg(false, r.texto, r.livros, rodape))
            sessao.registrar(ItemHistorico(LocalDateTime.now().format(formatoData), texto,
                r.texto + if (r.livros.isNotEmpty()) " " + r.livros.joinToString("; ") { "${it.titulo}: ${it.quantidade}" } else ""))
            if (audioLigado) {
                voz.falar(if (situacao == Situacao.ANTIGO) r.fala + " Atenção: o estoque não é de hoje." else r.fala)
            }
        }
    }

    fun alternarAudio() {
        audioLigado = !audioLigado
        sessao.audioLigado = audioLigado
        if (!audioLigado) voz.pararFala()
    }

    fun microfone() {
        if (ouvindo) {
            voz.pararDeOuvir()
            return
        }
        if (!voz.reconhecimentoDisponivel) {
            aviso = "Este celular não tem reconhecimento de voz disponível. Digite a pergunta."
            return
        }
        voz.ouvir()
    }

    fun abrirHistorico() {
        historico = sessao.historico()
        tela = Tela.HISTORICO
    }

    fun limparHistorico() {
        sessao.limparHistorico()
        historico = emptyList()
    }

    fun trocarCodigo() {
        jobAtualizacao?.cancel()
        voz.pararFala()
        erroCodigo = null
        tela = Tela.CODIGO
    }

    override fun onCleared() {
        voz.liberar()
        super.onCleared()
    }
}
