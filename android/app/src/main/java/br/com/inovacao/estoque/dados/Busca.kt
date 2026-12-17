package br.com.inovacao.estoque.dados

import org.json.JSONObject
import java.text.Normalizer

data class Livro(val isbn: String, val titulo: String, val editora: String, val quantidade: Int) {
    internal val tituloN = " " + Texto.norm(titulo) + " "
    internal val editoraN = " " + Texto.norm(editora) + " "
    internal val isbnChave = Texto.chaveIsbn(isbn)
}

data class Resposta(val texto: String, val fala: String, val livros: List<Livro>, val total: Int)

object Texto {
    private val naoAlfanum = Regex("[^a-z0-9]+")
    private val marcas = Regex("\\p{M}+")

    fun norm(s: String?): String {
        if (s.isNullOrEmpty()) return ""
        val semAcento = marcas.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "")
        return naoAlfanum.replace(semAcento.lowercase(), " ").trim()
    }

    fun digitosIsbn(s: String): String {
        val d = s.uppercase().filter { it.isDigit() || it == 'X' }
        return if (d.dropLast(1).contains('X')) d.replace("X", "") else d
    }

    fun chaveIsbn(s: String): String {
        val d = digitosIsbn(s)
        if (d.length == 10) {
            val base = "978" + d.substring(0, 9)
            val soma = base.mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 1 else 3 }.sum()
            return base + ((10 - soma % 10) % 10)
        }
        return d
    }
}

/** Estoque aberto na memória do celular + interpretação da pergunta por regras (sem IA). */
class Estoque(val livros: List<Livro>, val geradoEm: String) {

    companion object {
        fun deJson(json: String): Estoque {
            val o = JSONObject(json)
            val arr = o.getJSONArray("itens")
            val lista = ArrayList<Livro>(arr.length())
            for (i in 0 until arr.length()) {
                val linha = arr.getJSONArray(i)
                lista.add(Livro(linha.optString(0), linha.optString(1), linha.optString(2), linha.optInt(3)))
            }
            return Estoque(lista, o.optString("gerado_em"))
        }

        private val SAUDACOES = setOf("oi", "ola", "bom dia", "boa tarde", "boa noite", "ajuda", "menu", "opa", "e ai")
        private val FINAIS = setOf("temos", "tem", "ha", "existe", "existem", "disponivel", "disponiveis", "em", "no",
            "na", "estoque", "ai", "agora", "hoje", "ainda", "por", "favor", "estao", "esta", "sao", "aqui", "loja",
            "deposito", "unidades", "exemplares")
        private val INICIAIS = setOf("o", "a", "os", "as", "de", "do", "da", "dos", "das", "livro", "livros", "titulo",
            "titulos", "chamado", "chamada", "intitulado", "nome")
        private val VAZIAS = setOf("a", "o", "as", "os", "de", "da", "do", "das", "dos", "e", "em", "um", "uma",
            "para", "por", "com", "no", "na", "nos", "nas")
        private val GENERICOS = setOf("livro", "livros", "todos", "tudo", "todo", "estoque", "qualquer", "lista",
            "titulos", "titulo")
        private val VAZIAS_GERAL = setOf("quantos", "quantas", "quanto", "qual", "quais", "que", "o", "a", "os", "as",
            "e", "de", "do", "da", "dos", "das", "um", "uma", "voce", "vc", "me", "diga", "mostre", "mostra",
            "procure", "procura", "busque", "busca", "buscar", "pesquise", "pesquisa", "encontre", "ver", "veja",
            "tem", "temos", "ha", "existe", "exemplares", "exemplar", "unidades", "unidade", "livro", "livros",
            "titulo", "titulos", "quantidade", "estoque", "em", "no", "na", "disponivel", "disponiveis", "sobre",
            "algum", "alguma", "por", "favor", "eu", "queria", "quero", "gostaria", "saber", "consultar",
            "consulta", "isso", "pra", "para", "ai", "aqui", "sim", "nao", "autor", "autora", "escrito")

        private val RE_ISBN = Regex("(?<![0-9])(?:97[89][0-9\\- ]{10,14}[0-9]|[0-9][0-9\\- ]{8,11}[0-9Xx])(?![0-9])")
        private val RE_ASPAS = Regex("[\"“”'‘’«»]([^\"“”'‘’«»]{2,})[\"“”'‘’«»]")
        private val RE_PREFIXO = Regex("\\b(?:comec\\w*|inici\\w*)\\s+(?:com|por|pela|pelo)\\s+(?:a\\s+palavra|o\\s+termo|a\\s+letra|palavra|termo)?\\s*(.+)$")
        private val RE_EDITORA = Regex("\\b(?:da\\s+editora|pela\\s+editora|editoras|editora)\\b\\s*(.+)$")
        private val RE_AUTOR = Regex("\\b(?:do\\s+autor|da\\s+autora|autora|autor|escrit[oa]s?\\s+por)\\b\\s*(.+)$")
        private val RE_TITULO = Regex("\\b(?:livro|titulo|exemplares\\s+(?:de|do|da|dos|das)|preco\\s+de\\s+capa\\s+(?:de|do|da|dos|das))\\s+(.+)$")
        private val RE_DISPONIVEL = Regex("\\b(em estoque|disponive(?:l|is))\\b")

        const val AJUDA = "Pergunte por ISBN, título ou editora. Exemplos:\n" +
            "• 9788535914849\n• Quantos exemplares do livro Dom Casmurro?\n" +
            "• Livros da editora Rocco em estoque\n• Títulos que começam com Amor"
    }

    private enum class Campo { ISBN, TITULO, EDITORA, PREFIXO, GERAL }
    private data class Intencao(val campo: Campo, val termo: String, val soDisponiveis: Boolean = false)

    private fun limpar(termo: String): String {
        val t = termo.split(" ").filter { it.isNotBlank() }.toMutableList()
        while (t.isNotEmpty() && t.last() in FINAIS) t.removeAt(t.size - 1)
        while (t.isNotEmpty() && t.first() in INICIAIS) t.removeAt(0)
        return t.joinToString(" ")
    }

    private fun acharIsbn(texto: String): String? {
        for (m in RE_ISBN.findAll(texto)) {
            val d = Texto.digitosIsbn(m.value)
            if (d.length == 13 || (d.length == 10 && d.take(9).all { it.isDigit() })) return d
        }
        return null
    }

    private fun interpretar(pergunta: String): Pair<Intencao?, String> {
        val q = Texto.norm(pergunta)
        if (q.isEmpty() || q in SAUDACOES) return null to ""
        acharIsbn(pergunta)?.let { return Intencao(Campo.ISBN, it) to "" }
        val disp = RE_DISPONIVEL.containsMatchIn(q)
        RE_ASPAS.find(pergunta)?.let {
            if (!Regex("\\b(editora|comec\\w*)\\b").containsMatchIn(q)) return Intencao(Campo.TITULO, it.groupValues[1].trim()) to ""
        }
        RE_PREFIXO.find(q)?.let {
            val t = limpar(it.groupValues[1]); if (t.replace(" ", "").length >= 2) return Intencao(Campo.PREFIXO, t, disp) to ""
        }
        RE_AUTOR.find(q)?.let {
            val t = limpar(it.groupValues[1])
            if (t.replace(" ", "").length >= 2) {
                return Intencao(Campo.GERAL, t) to "O estoque não traz autor; procurei o nome nos títulos. "
            }
        }
        RE_EDITORA.find(q)?.let {
            val t = limpar(it.groupValues[1]); if (t.replace(" ", "").length >= 2) return Intencao(Campo.EDITORA, t, disp) to ""
        }
        RE_TITULO.find(q)?.let {
            val t = limpar(it.groupValues[1]); if (t.replace(" ", "").length >= 2) return Intencao(Campo.TITULO, t) to ""
        }
        val geral = q.split(" ").filter { it.isNotBlank() && it !in VAZIAS_GERAL }.joinToString(" ")
        if (geral.replace(" ", "").length < 2) return null to ""
        return Intencao(Campo.GERAL, geral) to ""
    }

    private fun buscar(pedido: Intencao, limite: Int): Pair<List<Livro>, Int> {
        val termoN = Texto.norm(pedido.termo)
        val filtro: (Livro) -> Boolean
        when (pedido.campo) {
            Campo.ISBN -> {
                val chave = Texto.chaveIsbn(pedido.termo)
                filtro = { l -> l.isbnChave == chave }
            }
            Campo.PREFIXO -> {
                val prefixo = " $termoN"
                filtro = { l -> l.tituloN.startsWith(prefixo) }
            }
            else -> {
                val todos = termoN.split(" ").filter { t -> t.isNotBlank() }
                val toks = todos.filter { t -> t !in VAZIAS }.ifEmpty { todos }
                val campo = pedido.campo
                filtro = { l ->
                    toks.all { t ->
                        val alvo = " $t"
                        when (campo) {
                            Campo.EDITORA -> l.editoraN.contains(alvo)
                            Campo.TITULO -> l.tituloN.contains(alvo)
                            else -> l.tituloN.contains(alvo) || l.editoraN.contains(alvo)
                        }
                    }
                }
            }
        }
        var achados = livros.filter { l -> filtro(l) && (!pedido.soDisponiveis || l.quantidade > 0) }
        if (pedido.campo == Campo.GERAL) {
            // Busca livre: se o termo bate com TÍTULOS, mostra só esses (ex.: "caminho suave" traz as cartilhas,
            // não todos os livros da editora Caminho Suave). Se não bater com nenhum título, vale a editora.
            val todos = termoN.split(" ").filter { t -> t.isNotBlank() }
            val toks = todos.filter { t -> t !in VAZIAS }.ifEmpty { todos }
            val noTitulo = achados.filter { l -> toks.all { t -> l.tituloN.contains(" $t") } }
            if (noTitulo.isNotEmpty() && noTitulo.size < achados.size) {
                ultimaBuscaFiltrouTitulo = achados.size - noTitulo.size  // quantos só batiam na editora
                achados = noTitulo
            }
        }
        achados = if (pedido.campo == Campo.ISBN || pedido.campo == Campo.EDITORA) {
            achados.sortedWith(compareByDescending<Livro> { l -> l.quantidade > 0 }.thenBy { l -> l.tituloN })
        } else {
            // o título mais próximo do que foi pedido vem primeiro (é o único lido em voz alta)
            achados.sortedWith(compareBy<Livro> { l -> proximidade(l, termoN) }
                .thenByDescending { l -> l.quantidade > 0 }.thenBy { l -> l.tituloN })
        }
        var mostrar = achados.take(limite)
        if (pedido.campo != Campo.ISBN && pedido.campo != Campo.EDITORA && mostrar.size >= 2) {
            // garante que o livro com mais estoque esteja na tela (logo depois do mais próximo)
            val topo = achados.maxByOrNull { it.quantidade }
            if (topo != null && mostrar.none { it === topo }) {
                mostrar = listOf(mostrar[0], topo) + mostrar.subList(1, mostrar.size - 1)
            }
        }
        return mostrar to achados.size
    }

    private var ultimaBuscaFiltrouTitulo = 0

    /** 0 = título igual ao pedido; 1 = título começa com o pedido; depois, quanto menos palavras sobrando, melhor. */
    private fun proximidade(l: Livro, termoN: String): Int {
        val titulo = l.tituloN.trim()
        if (titulo == termoN) return 0
        if (titulo.startsWith("$termoN ")) return 1
        val sobra = titulo.split(" ").size - termoN.split(" ").size
        return 2 + maxOf(sobra, 0)
    }

    // ---------------------------------------------------------------- busca aproximada
    // Usada quando a busca exata não acha nada: tolera erro de digitação e de reconhecimento de voz
    // ("harri poter" -> Harry Potter, "revolucao dos bixos" -> A Revolução dos Bichos).

    private class Indice(val palavras: Array<String>, val chaves: Array<String>, val livrosPorPalavra: Array<IntArray>)

    private fun construirIndice(campo: (Livro) -> String): Indice {
        val mapa = HashMap<String, MutableList<Int>>()
        livros.forEachIndexed { i, l ->
            campo(l).split(' ').filter { it.isNotBlank() }.toSet().forEach { w ->
                mapa.getOrPut(w) { ArrayList() }.add(i)
            }
        }
        val palavras = mapa.keys.toTypedArray()
        return Indice(palavras, Array(palavras.size) { chave(palavras[it]) },
            Array(palavras.size) { mapa.getValue(palavras[it]).toIntArray() })
    }

    private val indiceTitulo by lazy { construirIndice { it.tituloN } }
    private val indiceEditora by lazy { construirIndice { it.editoraN } }

    private val TROCAS = listOf("ph" to "f", "ch" to "x", "sh" to "x", "lh" to "li", "nh" to "ni", "qu" to "c",
        "k" to "c", "y" to "i", "w" to "v", "z" to "s")

    /** Forma "fonética" simplificada: bichos ~ bixos, harry ~ hari, hobbit ~ hobit. */
    private fun chave(palavra: String): String {
        var w = palavra
        for ((a, b) in TROCAS) w = w.replace(a, b)
        w = w.replace("h", "")
        val sb = StringBuilder()
        for (c in w) if (sb.isEmpty() || sb[sb.length - 1] != c) sb.append(c)
        return sb.toString()
    }

    private fun limiteErros(k: String) = when {
        k.length < 4 -> 0
        k.length <= 6 -> 1
        else -> 2
    }

    /** Distância de edição com corte: devolve limite+1 assim que passar do limite. */
    private fun distancia(a: String, b: String, limite: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > limite) return limite + 1
        var anterior = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val atual = IntArray(b.length + 1)
            atual[0] = i
            var menor = i
            for (j in 1..b.length) {
                val custo = if (a[i - 1] == b[j - 1]) 0 else 1
                atual[j] = minOf(anterior[j] + 1, atual[j - 1] + 1, anterior[j - 1] + custo)
                if (atual[j] < menor) menor = atual[j]
            }
            if (menor > limite) return limite + 1
            anterior = atual
        }
        return anterior[b.length]
    }

    private fun casar(t: String, indice: Indice, peso: Double, acumulado: HashMap<Int, Double>) {
        val k = chave(t)
        val limite = limiteErros(k)
        val melhores = HashMap<Int, Double>()
        for (n in indice.palavras.indices) {
            val w = indice.palavras[n]
            val kw = indice.chaves[n]
            val p = when {
                w.startsWith(t) -> 1.0
                k.length >= 3 && kw.startsWith(k) -> 0.95
                limite > 0 && distancia(k, kw, limite) <= limite -> 0.8
                else -> continue
            }
            for (i in indice.livrosPorPalavra[n]) {
                if ((melhores[i] ?: 0.0) < p) melhores[i] = p
            }
        }
        for ((i, p) in melhores) {
            val v = p * peso
            if ((acumulado[i] ?: 0.0) < v) acumulado[i] = v
        }
    }

    private fun aproximada(termo: String, campo: Campo, limite: Int): Pair<List<Livro>, Int> {
        val todos = Texto.norm(termo).split(" ").filter { it.isNotBlank() }
        val toks = todos.filter { it !in VAZIAS && it.length >= 2 }.ifEmpty { todos }
        if (toks.isEmpty()) return emptyList<Livro>() to 0
        val total = HashMap<Int, Double>()
        for (t in toks) {
            val acumulado = HashMap<Int, Double>()
            if (campo != Campo.EDITORA) casar(t, indiceTitulo, 1.0, acumulado)
            casar(t, indiceEditora, if (campo == Campo.EDITORA) 1.0 else 0.5, acumulado)
            for ((i, p) in acumulado) total[i] = (total[i] ?: 0.0) + p
        }
        val minimo = maxOf(0.75, 0.6 * toks.size)
        val candidatos = total.filter { it.value >= minimo }.toList()
            .sortedWith(
                compareByDescending<Pair<Int, Double>> { Math.round(it.second * 100) }
                    .thenBy { livros[it.first].tituloN.trim().split(" ").size }
                    .thenByDescending { livros[it.first].quantidade > 0 }
            )
        return candidatos.take(limite).map { livros[it.first] } to candidatos.size
    }

    // ---------------------------------------------------------------- texto para a leitura em voz alta
    private val reCodigoEditora = Regex("^\\d+\\s*-\\s*")
    private val reSimbolos = Regex("[:;/()\\[\\]–—_|]|\\s-\\s")
    private val reVirgulas = Regex("\\s*,(\\s*,)+\\s*")
    private val reEspacos = Regex("\\s+")

    /** Deixa o texto mais natural para a voz: sem símbolos, sem código de editora, sem MAIÚSCULAS soletradas. */
    private fun paraFala(texto: String): String {
        var t = reCodigoEditora.replace(texto, "")
        t = reSimbolos.replace(t, ", ")
        t = t.split(" ").joinToString(" ") { w ->
            val letras = w.filter { it.isLetter() }
            if (letras.length >= 4 && letras.all { it.isUpperCase() }) w.lowercase().replaceFirstChar { it.uppercase() } else w
        }
        t = reVirgulas.replace(t, ", ")
        return reEspacos.replace(t, " ").trim().trim(',').trim()
    }

    private fun falaLivro(l: Livro): String {
        val qtd = when {
            l.quantidade == 1 -> "1 exemplar"
            l.quantidade > 1 -> "${l.quantidade} exemplares"
            else -> "sem estoque"
        }
        val editora = if (l.editora.isBlank()) "" else ", editora ${paraFala(l.editora)}"
        return "${paraFala(l.titulo)}. $qtd$editora."
    }

    fun responder(pergunta: String, limite: Int = 20): Resposta {
        val (pedido, nota) = interpretar(pergunta)
        if (pedido == null) return Resposta(AJUDA, "Pergunte por ISBN, título ou editora.", emptyList(), 0)
        if (pedido.campo != Campo.ISBN) {
            val n = Texto.norm(pedido.termo)
            if (n.replace(" ", "").length < 2 || n.split(" ").all { t -> t in GENERICOS }) {
                val msg = "Busca muito ampla. Diga o título, a editora ou o ISBN."
                return Resposta(msg, msg, emptyList(), 0)
            }
        }
        ultimaBuscaFiltrouTitulo = 0
        val (lista, total) = buscar(pedido, limite)
        val dicaEditora = if (ultimaBuscaFiltrouTitulo > 0)
            "\n(Para ver todos os livros de uma editora, peça: editora ${pedido.termo}.)" else ""
        val alvo = when (pedido.campo) {
            Campo.ISBN -> "o ISBN ${pedido.termo}"
            Campo.TITULO -> "o título \"${pedido.termo}\""
            Campo.EDITORA -> "a editora \"${pedido.termo}\""
            Campo.PREFIXO -> "títulos começando com \"${pedido.termo}\""
            Campo.GERAL -> "\"${pedido.termo}\""
        } + if (pedido.soDisponiveis) " (só disponíveis)" else ""

        if (total == 0) {
            if (pedido.campo == Campo.TITULO || pedido.campo == Campo.GERAL || pedido.campo == Campo.EDITORA) {
                val (parecidos, qtd) = aproximada(pedido.termo, pedido.campo, minOf(limite, 10))
                if (parecidos.isNotEmpty()) {
                    val cab = nota + "Não achei exatamente $alvo. " +
                        if (qtd == 1) "O mais parecido é:" else "Os mais parecidos são:"
                    val l = parecidos[0]
                    val fala = "Não achei exatamente. O mais parecido é: ${falaLivro(l)}"
                    return Resposta(cab, fala, parecidos, parecidos.size)
                }
            }
            val t = nota + "Não encontrei $alvo no estoque atual."
            return Resposta(t, t, emptyList(), 0)
        }
        val cab: String
        val fala: String
        if (pedido.campo == Campo.ISBN && total == 1) {
            val l = lista[0]
            if (l.quantidade > 0) {
                cab = "Sim, temos o ISBN ${pedido.termo}."
                fala = "Sim. ${falaLivro(l)}"
            } else {
                cab = "O ISBN ${pedido.termo} está no arquivo, mas sem estoque."
                fala = "${paraFala(l.titulo)} está sem estoque."
            }
        } else {
            cab = nota + "Encontrei $total livro(s) para $alvo" +
                if (total > lista.size) " — mostrando os ${lista.size} primeiros. Refine a busca para ver outros." else ":"
            // Na tela aparecem todos; em voz alta, só o mais próximo do que foi pedido.
            val l = lista[0]
            // Em voz alta: o mais próximo do pedido e, se for outro livro, também o que tem mais estoque.
            val maisEstoque = lista.maxByOrNull { it.quantidade }
            fala = when {
                total == 1 -> falaLivro(l)
                maisEstoque == null || maisEstoque === l || maisEstoque.quantidade <= l.quantidade ->
                    "Encontrei $total. O mais próximo, que também tem mais estoque, é: ${falaLivro(l)} Os outros estão na tela."
                else -> "Encontrei $total. O mais próximo é: ${falaLivro(l)} O que tem mais estoque é: " +
                    "${falaLivro(maisEstoque)} Os outros estão na tela."
            }
        }
        return Resposta(cab + dicaEditora, fala, lista, total)
    }
}
