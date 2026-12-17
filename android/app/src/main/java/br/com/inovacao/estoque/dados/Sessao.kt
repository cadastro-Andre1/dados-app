package br.com.inovacao.estoque.dados

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import br.com.inovacao.estoque.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

data class ItemHistorico(val dataHora: String, val pergunta: String, val resposta: String)

/**
 * Dados do app guardados no celular, criptografados com chave do Android Keystore:
 * código de acesso, chave derivada, nome, preferências e histórico das consultas deste aparelho.
 */
class Sessao(contexto: Context) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        "sessao_segura",
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
        contexto,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private fun texto(k: String, padrao: String = "") = prefs.getString(k, padrao) ?: padrao
    private fun gravar(k: String, v: String) = prefs.edit().putString(k, v).apply()

    var codigo: String
        get() = texto("codigo")
        set(v) = gravar("codigo", v)

    var nome: String
        get() = texto("nome")
        set(v) = gravar("nome", v)

    /** Repositório do GitHub (dono/nome). Vem embutido no app; o campo na tela só aparece se não vier. */
    var repositorio: String
        get() = texto("repositorio", BuildConfig.ESTOQUE_REPOSITORIO)
        set(v) = gravar("repositorio", v)

    val tag: String get() = BuildConfig.ESTOQUE_TAG

    var shaLocal: String
        get() = texto("sha_local")
        set(v) = gravar("sha_local", v)

    var vozNome: String
        get() = texto("voz_nome")
        set(v) = gravar("voz_nome", v)

    var velocidadeVoz: Float
        get() = prefs.getFloat("voz_velocidade", 1.0f)
        set(v) = prefs.edit().putFloat("voz_velocidade", v).apply()

    var audioLigado: Boolean
        get() = prefs.getBoolean("audio", true)
        set(v) = prefs.edit().putBoolean("audio", v).apply()

    val configurado: Boolean get() = codigo.isNotBlank() && repositorio.isNotBlank()

    fun chaveSalva(salHex: String): ByteArray? {
        if (texto("chave_sal") != salHex) return null
        val k = texto("chave")
        return if (k.isEmpty()) null else Base64.decode(k, Base64.NO_WRAP)
    }

    fun salvarChave(salHex: String, chave: ByteArray) {
        prefs.edit().putString("chave_sal", salHex).putString("chave", Base64.encodeToString(chave, Base64.NO_WRAP)).apply()
    }

    fun esquecerCodigo() {
        prefs.edit().remove("codigo").remove("chave").remove("chave_sal").apply()
    }

    fun historico(): List<ItemHistorico> {
        val arr = JSONArray(texto("historico", "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            ItemHistorico(o.optString("d"), o.optString("p"), o.optString("r"))
        }
    }

    fun registrar(item: ItemHistorico) {
        val lista = listOf(item) + historico().take(99)
        val arr = JSONArray()
        lista.forEach { arr.put(JSONObject().put("d", it.dataHora).put("p", it.pergunta).put("r", it.resposta)) }
        gravar("historico", arr.toString())
    }

    fun limparHistorico() = gravar("historico", "[]")
}
