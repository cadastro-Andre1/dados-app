package br.com.inovacao.estoque.dados

import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Abre o arquivo estoque.bin gerado pelo publicador (mesmo formato de publicador/app/cripto.py):
 * "ESTQGH01" | sal(16) | iterações(4, big-endian) | nonce(12) | dados cifrados + tag(16), AES-256-GCM,
 * chave = PBKDF2-HMAC-SHA256(código normalizado, sal, iterações), AAD = 28 primeiros bytes.
 */
object Cripto {
    private val MAGICO = "ESTQGH01".toByteArray(Charsets.US_ASCII)

    class CodigoIncorreto : Exception("Código de acesso incorreto.")
    class FormatoInvalido : Exception("Arquivo de estoque inválido.")

    fun normalizarCodigo(codigo: String): String = codigo.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }

    fun sal(blob: ByteArray): ByteArray {
        checarFormato(blob)
        return blob.copyOfRange(8, 24)
    }

    private fun checarFormato(blob: ByteArray) {
        if (blob.size < 56 || !blob.copyOfRange(0, 8).contentEquals(MAGICO)) throw FormatoInvalido()
    }

    /** Derivação lenta de propósito (dificulta adivinhar o código). Faça fora da thread principal. */
    fun derivarChave(codigo: String, blob: ByteArray): ByteArray {
        checarFormato(blob)
        val sal = blob.copyOfRange(8, 24)
        val iteracoes = ByteBuffer.wrap(blob, 24, 4).int
        val spec = PBEKeySpec(normalizarCodigo(codigo).toCharArray(), sal, iteracoes, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    /** Retorna o JSON (texto) do estoque. */
    fun decifrar(blob: ByteArray, chave: ByteArray): String {
        checarFormato(blob)
        val cabecalho = blob.copyOfRange(0, 28)
        val nonce = blob.copyOfRange(28, 40)
        val cifrado = blob.copyOfRange(40, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(chave, "AES"), GCMParameterSpec(128, nonce))
        cipher.updateAAD(cabecalho)
        val compactado = try {
            cipher.doFinal(cifrado)
        } catch (e: AEADBadTagException) {
            throw CodigoIncorreto()
        }
        return GZIPInputStream(ByteArrayInputStream(compactado)).use { it.readBytes() }.toString(Charsets.UTF_8)
    }
}
