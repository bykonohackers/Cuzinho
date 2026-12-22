package com.meu.assistente

import java.text.Normalizer

enum class Acao { ABRIR, APAGAR }
data class Comando(val acao: Acao, val alvo: String)

fun normalizar(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

private val verbos = mapOf(
    Acao.ABRIR to "abre|abra|abrir",
    Acao.APAGAR to "apaga|apague|apagar|desinstala|desinstale|desinstalar|remove|remova|remover|exclui|exclua|excluir"
)

/** Só aceita frases que começam pelo verbo, para "não apague o X" nunca virar um pedido de apagar. */
fun interpretar(frase: String): Comando? {
    val texto = normalizar(frase).trimEnd('.', '!', '?')
    for ((acao, lista) in verbos) {
        val achado = Regex("^(?:$lista) (?:(?:o|a) )?(?:(?:app|aplicativo|jogo) )?(.+)$").find(texto)
        if (achado != null) return Comando(acao, achado.groupValues[1].trim())
    }
    return null
}

/** Nome exato vence; senão, todos os que contêm o trecho pedido. */
fun <T> procurar(alvo: String, itens: List<T>, nome: (T) -> String): List<T> {
    val busca = normalizar(alvo)
    if (busca.isEmpty()) return emptyList()
    val exatos = itens.filter { normalizar(nome(it)) == busca }
    return exatos.ifEmpty { itens.filter { normalizar(nome(it)).contains(busca) } }
}
