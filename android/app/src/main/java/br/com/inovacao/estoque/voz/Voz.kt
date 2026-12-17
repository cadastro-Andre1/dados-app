package br.com.inovacao.estoque.voz

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

/** Uma voz em português disponível no celular. */
data class OpcaoVoz(val nome: String, val rotulo: String)

/**
 * Reconhecimento de voz e leitura das respostas.
 *
 * - Leitura (TTS): motor de voz do próprio Android, processado no aparelho.
 * - Reconhecimento: usa o reconhecedor NO APARELHO quando o Android oferece (Android 13+ com pacote
 *   offline). Caso contrário usa o reconhecedor padrão pedindo modo offline (EXTRA_PREFER_OFFLINE);
 *   nesse caso, se o pacote offline de português não estiver baixado, o Google pode processar o áudio.
 */
class Voz(
    private val contexto: Context,
    private val aoReconhecer: (String) -> Unit,
    private val aoMudarEstado: (Boolean) -> Unit,
    private val aoErro: (String) -> Unit,
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(contexto, this)
    private var ttsPronto = false

    /** Nome da voz escolhida pelo usuário (vazio = o app escolhe a melhor). */
    var vozPreferida: String = ""
    /** 1.0 = normal. */
    var velocidade: Float = 1.0f
    /** Chamado quando o motor de voz fica pronto (para a tela de ajustes listar as vozes). */
    var aoFicarPronto: (() -> Unit)? = null
    private var reconhecedor: SpeechRecognizer? = null

    val reconhecimentoDisponivel: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(contexto)

    val garanteNoAparelho: Boolean
        get() = Build.VERSION.SDK_INT >= 33 && SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts?.setLanguage(Locale("pt", "BR"))
            ttsPronto = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
            aplicarAjustes()
            aoFicarPronto?.invoke()
        }
    }

    private fun vozesPt(): List<Voice> {
        val todas = try { tts?.voices } catch (e: Exception) { null } ?: return emptyList()
        return todas.filter { v ->
            v.locale.language == "pt" && (v.locale.country == "BR" || v.locale.country.isEmpty()) &&
                v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
        }.sortedWith(
            // vozes do próprio aparelho primeiro (não mandam texto para a internet), depois a de melhor qualidade
            compareBy<Voice> { it.isNetworkConnectionRequired }
                .thenByDescending { it.quality }
                .thenBy { it.latency }
                .thenBy { it.name }
        )
    }

    private fun qualidade(q: Int): String = when {
        q >= Voice.QUALITY_VERY_HIGH -> "qualidade muito alta"
        q >= Voice.QUALITY_HIGH -> "qualidade alta"
        q >= Voice.QUALITY_NORMAL -> "qualidade normal"
        else -> "qualidade baixa"
    }

    /** Vozes em português para a tela de ajustes, a melhor primeiro. */
    fun opcoes(): List<OpcaoVoz> = vozesPt().mapIndexed { i, v ->
        OpcaoVoz(v.name, "Voz ${i + 1} · ${qualidade(v.quality)} · " +
            if (v.isNetworkConnectionRequired) "precisa de internet" else "no aparelho")
    }

    fun aplicarAjustes() {
        val t = tts ?: return
        val vozes = vozesPt()
        val escolhida = vozes.firstOrNull { it.name == vozPreferida } ?: vozes.firstOrNull()
        if (escolhida != null) {
            try { t.voice = escolhida } catch (e: Exception) { }
        }
        t.setSpeechRate(velocidade)
        t.setPitch(1.0f)
    }

    fun testar() {
        aplicarAjustes()
        falar("Olá! Esta é a voz que vai ler as respostas do estoque. Cartilha Caminho Suave, 50 exemplares.")
    }

    fun falar(texto: String) {
        if (ttsPronto && texto.isNotBlank()) {
            tts?.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "resposta")
        }
    }

    fun pararFala() {
        tts?.stop()
    }

    fun ouvir() {
        pararFala()
        reconhecedor?.destroy()
        val rec = if (Build.VERSION.SDK_INT >= 33 && SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto)) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(contexto)
        } else {
            SpeechRecognizer.createSpeechRecognizer(contexto)
        }
        reconhecedor = rec
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = aoMudarEstado(true)
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() = aoMudarEstado(false)
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onError(error: Int) {
                aoMudarEstado(false)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Não entendi. Tente falar de novo."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permita o uso do microfone nas configurações."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "O reconhecimento de voz precisa do pacote offline de português. Baixe em Configurações > Sistema > Idiomas > Reconhecimento de voz."
                    else -> "Falha no reconhecimento de voz (código $error)."
                }
                aoErro(msg)
            }

            override fun onResults(results: Bundle?) {
                aoMudarEstado(false)
                val textos = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val melhor = textos?.firstOrNull()?.trim().orEmpty()
                if (melhor.isNotEmpty()) aoReconhecer(melhor) else aoErro("Não entendi. Tente de novo.")
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        rec.startListening(intent)
    }

    fun pararDeOuvir() {
        reconhecedor?.stopListening()
        aoMudarEstado(false)
    }

    fun liberar() {
        reconhecedor?.destroy()
        reconhecedor = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
