package br.com.inovacao.estoque.voz

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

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
    private var reconhecedor: SpeechRecognizer? = null

    val reconhecimentoDisponivel: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(contexto)

    val garanteNoAparelho: Boolean
        get() = Build.VERSION.SDK_INT >= 33 && SpeechRecognizer.isOnDeviceRecognitionAvailable(contexto)

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts?.setLanguage(Locale("pt", "BR"))
            ttsPronto = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED
        }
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
