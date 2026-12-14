package br.com.inovacao.estoque.dados

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Baixa o estoque criptografado do GitHub e guarda uma cópia (ainda criptografada) no celular,
 * para consultar sem internet. O arquivo só é aberto com o código de acesso.
 */
class Repositorio(private val contexto: Context, private val sessao: Sessao) {

    sealed class Resultado {
        data class Ok(val estoque: Estoque, val atualizado: Boolean, val avisoRede: Boolean) : Resultado()
        object CodigoIncorreto : Resultado()
        data class Erro(val mensagem: String) : Resultado()
    }

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val cache = File(contexto.filesDir, "estoque.bin")

    private fun url(nome: String): String {
        val repo = sessao.repositorio.trim().trim('/')
        return "https://github.com/$repo/releases/download/${sessao.tag}/$nome"
    }

    private fun baixar(nome: String): ByteArray {
        val req = Request.Builder().url(url(nome)).cacheControl(CacheControl.FORCE_NETWORK).build()
        cliente.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            return r.body?.bytes() ?: throw IOException("vazio")
        }
    }

    private fun sha256(b: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    private fun chave(blob: ByteArray): ByteArray {
        val salHex = Cripto.sal(blob).joinToString("") { "%02x".format(it) }
        sessao.chaveSalva(salHex)?.let { return it }
        val k = Cripto.derivarChave(sessao.codigo, blob)
        sessao.salvarChave(salHex, k)
        return k
    }

    private fun abrir(blob: ByteArray): Estoque = Estoque.deJson(Cripto.decifrar(blob, chave(blob)))

    /** Abre a cópia local (se houver) e verifica se há versão nova no GitHub. */
    suspend fun carregar(): Resultado = withContext(Dispatchers.IO) {
        var avisoRede = false
        var novo: ByteArray? = null
        try {
            val versao = JSONObject(baixar("versao.json").toString(Charsets.UTF_8))
            val sha = versao.optString("sha256")
            if (sha.isNotEmpty() && sha != sessao.shaLocal) {
                val blob = baixar("estoque.bin")
                if (sha256(blob) == sha) novo = blob else avisoRede = true  // GitHub ainda trocando o arquivo
            }
        } catch (e: Exception) {
            avisoRede = true
        }
        try {
            if (novo != null) {
                val est = abrir(novo)  // só substitui a cópia local se abrir com o código
                cache.writeBytes(novo)
                sessao.shaLocal = sha256(novo)
                return@withContext Resultado.Ok(est, true, false)
            }
            if (cache.exists()) {
                return@withContext Resultado.Ok(abrir(cache.readBytes()), false, avisoRede)
            }
            Resultado.Erro(
                if (avisoRede) "Sem conexão para baixar o estoque. Conecte o celular à internet e toque em Atualizar."
                else "Nenhum estoque publicado ainda."
            )
        } catch (e: Cripto.CodigoIncorreto) {
            Resultado.CodigoIncorreto
        } catch (e: Exception) {
            Resultado.Erro("Não consegui abrir o arquivo de estoque (${e.javaClass.simpleName}).")
        }
    }

    fun apagarCopiaLocal() {
        cache.delete()
        sessao.shaLocal = ""
    }
}
