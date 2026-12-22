package com.meu.assistente

import java.text.Normalizer

enum class Acao {
    ABRIR, APAGAR, LIMPAR, MENSAGEM, LIGAR, PESQUISAR, LER_TELA, CAPTURAR, ANALISAR_SITE,
    HORA, BATERIA, LANTERNA_ON, LANTERNA_OFF, VOLTAR, INICIO, VOLUME_MAIS, VOLUME_MENOS,
    TIMER, ALARME, MUSICA, PAUSAR, PROXIMA, DATA
}
data class Comando(val acao: Acao, val alvo: String = "", val texto: String = "")

fun normalizar(texto: String): String =
    Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("\\s+"), " ")
        .trim()

private val fixos = listOf(
    Acao.PAUSAR to "(pausa|pause|pausar|para|pare|parar|continua|continue|continuar) (a )?musica",
    Acao.PROXIMA to "(proxima|pula|pule|pular)( a| essa)?( musica| faixa)?",
    Acao.DATA to "que dia e hoje|qual (e )?a data( de hoje)?",
    Acao.LER_TELA to "(le|leia|ler) (a )?tela|(o )?que (tem|esta) na (minha )?tela|fal[ae] o que (tem|esta) na tela",
    Acao.CAPTURAR to "(captur[ae]r?|print[ae]?r?) (a )?tela|(tira|tire|tirar) (um )?(print|captura)( da tela)?",
    Acao.ANALISAR_SITE to "(analis[ae]r?) (o )?(codigo (do|desse|deste) )?(site|pagina)",
    Acao.HORA to "que horas sao|(me )?(diga|fala) as horas",
    Acao.BATERIA to "(como esta a |quanto (tem )?de )?bateria",
    Acao.LANTERNA_ON to "(liga|ligue|ligar|acende|acenda) (a )?lanterna",
    Acao.LANTERNA_OFF to "(desliga|desligue|desligar|apaga|apague|apagar) (a )?lanterna",
    Acao.VOLTAR to "volta|volte|voltar",
    Acao.INICIO to "(ir para (o |a )?|va para (o |a )?)?(tela inicial|inicio)",
    Acao.VOLUME_MAIS to "(aumenta|aumente|aumentar) (o )?(volume|som)",
    Acao.VOLUME_MENOS to "(abaixa|abaixe|abaixar|diminui|diminua|diminuir) (o )?(volume|som)",
)

private val comAlvo = listOf(
    Acao.LIMPAR to "(?:limpa|limpe|limpar) (?:os )?(?:dados|cache)(?: e cache)? (?:do|da|de) ",
    Acao.ABRIR to "(?:abre|abra|abrir) ",
    Acao.APAGAR to "(?:apaga|apague|apagar|desinstala|desinstale|desinstalar|remove|remova|remover|exclui|exclua|excluir) ",
    Acao.LIGAR to "(?:liga|ligue|ligar) (?:para|pra|pro) ",
    Acao.PESQUISAR to "(?:pesquisa|pesquise|pesquisar|procura|procure|procurar)(?: por| sobre)? ",
)

private const val MENSAGEM =
    "^(?:manda|mande|mandar|envia|envie|enviar) (?:uma )?(?:mensagem )?(?:(?:no|pelo) (?:whatsapp|whats|zap) )?" +
    "(?:para|pra|pro) (?:(?:o|a) )?(.+?) (?:dizendo|falando|escrito)(?: que)? (.+)$"

/** Só aceita frases que começam pelo verbo, para "não apague o X" nunca virar um pedido de apagar. */
fun interpretar(frase: String): Comando? {
    // "original" mantém os acentos; "texto" tem o mesmo tamanho sem eles.
    val original = Normalizer.normalize(frase.lowercase(), Normalizer.Form.NFC)
        .replace(Regex("\\s+"), " ").trim().trimEnd('.', '!', '?')
    val texto = normalizar(original)
    fun trecho(g: MatchGroup) =
        if (original.length == texto.length) original.substring(g.range) else g.value

    for ((acao, padrao) in fixos) if (Regex("^(?:$padrao)$").matches(texto)) return Comando(acao)
    Regex(MENSAGEM).find(texto)?.let {
        return Comando(Acao.MENSAGEM, trecho(it.groups[1]!!), trecho(it.groups[2]!!))
    }
    Regex("^(?:(?:coloca|coloque|cria|crie|inicia|inicie) )?(?:um )?(?:timer|temporizador) (?:de|para) (\\d+) (segundos?|minutos?|horas?)$")
        .find(texto)?.let { return Comando(Acao.TIMER, it.groupValues[1], it.groupValues[2]) }
    Regex("^(?:(?:coloca|coloque|cria|crie|define|defina) )?(?:um )?(?:alarme|despertador|me acorda|me acorde) (?:para |pra )?(?:as |a )?(\\d{1,2})(?:(?::|h| e )(\\d{1,2}|meia))?(?: horas?| h)?$")
        .find(texto)?.let {
            val minutos = it.groupValues[2].replace("meia", "30").ifEmpty { "0" }
            return Comando(Acao.ALARME, it.groupValues[1], minutos)
        }
    Regex("^(?:toca|toque|tocar) (.+)$").find(texto)?.let { return Comando(Acao.MUSICA, trecho(it.groups[1]!!)) }
    for ((acao, verbo) in comAlvo) {
        val artigo = if (acao == Acao.PESQUISAR) "" else "(?:(?:o|a) )?(?:(?:app|aplicativo|jogo) )?"
        val achado = Regex("^$verbo$artigo(.+)$").find(texto) ?: continue
        return Comando(acao, trecho(achado.groups[1]!!))
    }
    return null
}

/** O modelo de voz não conhece "psycho", então aceita o que ele costuma ouvir no lugar. */
fun chamou(frase: String): Boolean =
    Regex("\\b(ola|oi|ei) (psi\\w*|psy\\w*|sai ?c\\w*|saic\\w*|sico)\\b").containsMatchIn(normalizar(frase))

/** Nome exato vence; senão, todos os que contêm o trecho pedido. */
fun <T> procurar(alvo: String, itens: List<T>, nome: (T) -> String): List<T> {
    val busca = normalizar(alvo)
    if (busca.isEmpty()) return emptyList()
    val exatos = itens.filter { normalizar(nome(it)) == busca }
    return exatos.ifEmpty { itens.filter { normalizar(nome(it)).contains(busca) } }
}
