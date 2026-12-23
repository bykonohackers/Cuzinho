package com.meu.assistente

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.util.Locale
import kotlin.concurrent.thread

/** Fica escutando "olá psycho", mostra a bolha no topo e responde em voz. */
class PsychoService : Service() {
    companion object { var ativo: PsychoService? = null }

    private val principal = Handler(Looper.getMainLooper())
    private var modelo: Model? = null
    private var escuta: SpeechService? = null
    private var ditado: SpeechRecognizer? = null
    private lateinit var voz: TextToSpeech
    private lateinit var executor: Executor
    private var pendente: (() -> Unit)? = null
    private var ouvindoPedido = false
    private var pensando = false
    private var ouvirDepois = false
    lateinit var cerebro: Cerebro
        private set

    private lateinit var bolha: Bolha

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val canal = NotificationChannel("psycho", "Psycho", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        val aviso = Notification.Builder(this, "psycho")
            .setContentTitle("PsychoDuck está ativo")
            .setContentText("Diga \"olá psycho\"")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(1, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        ativo = this
        cerebro = Cerebro(this)
        bolha = Bolha(this, { executor.executar(it) }, { atender() }, ::responder)
        executor = Executor(this, ::dizer, ::confirmar, bolha, ::conversar)
        voz = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) voz.language = Locale("pt", "BR") }
        voz.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { principal.post { depoisDeFalar() } }
            @Deprecated("") override fun onError(id: String?) { principal.post { depoisDeFalar() } }
        })
        bolha.criar()
        StorageService.unpack(this, "model-pt", "model", { m ->
            modelo = m
            registrar(if (Config(this).continua) "Pronto. Diga \"olá psycho\"." else "Pronto. Toque no microfone.")
            aguardarChamada()
        }, { registrar("Falha ao carregar o modelo de voz: ${it.message}") })
    }

    override fun onDestroy() {
        ativo = null
        principal.removeCallbacksAndMessages(null)
        pararChamada()
        ditado?.destroy()
        voz.shutdown()
        cerebro.fechar()
        bolha.destruir()
        Chat.pendente = null
        super.onDestroy()
    }

    private fun registrar(t: String) {
        Chat.mensagens.add(Msg(t.startsWith("Você: "), t.removePrefix("Você: ").removePrefix("Psycho: ")))
        bolha.mostrar(t)
    }

    private fun dizer(t: String) = dizer(t, true)

    private fun dizer(t: String, anotar: Boolean) {
        if (anotar) registrar("Psycho: $t")
        pararChamada()
        if (Config(this).voz) voz.speak(t, TextToSpeech.QUEUE_ADD, null, "fala")
        else principal.post { depoisDeFalar() }
    }

    private fun conversar(frase: String) {
        val cfg = Config(this)
        Gerador.gerar(frase, cfg.placa, cfg.python)?.let { r ->
            Chat.mensagens.add(Msg(false, r.texto, r.codigo))
            return if (r.codigo != null) dizer("Código gerado.", false) else dizer(r.texto, false)
        }
        val url = cfg.urlLocal
        if (url.isEmpty() && !cerebro.baixado())
            return dizer("Não reconheci. Exemplo: piscar led no pino 2. Para conversa livre, baixe o modelo local nas configurações.")
        if (pensando) return dizer("Ainda estou gerando a resposta anterior.")
        pensando = true
        Chat.estado = "A Gerar Código"
        bolha.mostrar("Gerando...")
        fun entregar(resposta: String) {
            principal.post {
                if (ativo != this) return@post
                pensando = false
                Chat.estado = "Standby"
                val codigo = Regex("```[^\\n]*\\n(.*?)(```|$)", RegexOption.DOT_MATCHES_ALL)
                    .findAll(resposta).joinToString("\n\n") { it.groupValues[1].trim() }
                if (codigo.isEmpty()) dizer(resposta)
                else {
                    val explicacao = resposta.replace(Regex("```.*?(```|$)", RegexOption.DOT_MATCHES_ALL), "").trim()
                    Chat.mensagens.add(Msg(false, explicacao.ifEmpty { "Código do modelo de IA. Revise antes de usar." }, codigo))
                    dizer("Código gerado. Revise antes de usar.", false)
                }
            }
        }
        if (url.isEmpty()) cerebro.perguntar(frase, ::entregar)
        else thread {
            val remota = if (RedeLocal.enderecoDaRede(url)) RedeLocal.perguntar(url, cfg.modeloLocal, frase) else null
            if (remota != null) entregar(remota)
            else principal.post {
                if (cerebro.baixado()) cerebro.perguntar(frase, ::entregar)
                else entregar("Não consegui falar com o servidor local.")
            }
        }
    }

    private fun depoisDeFalar() {
        if (voz.isSpeaking) return
        if (pendente != null || ouvirDepois) { ouvirDepois = false; ouvirPedido() } else aguardarChamada()
    }

    private fun confirmar(pergunta: String, acao: () -> Unit) {
        pendente = acao
        Chat.pendente = pergunta
        dizer("$pergunta Diga sim ou não.")
        bolha.confirmacao(true)
    }

    fun responder(sim: Boolean) {
        val acao = pendente ?: return
        pendente = null
        Chat.pendente = null
        bolha.confirmacao(false)
        ditado?.cancel()
        ouvindoPedido = false
        if (sim) { acao(); aguardarChamada() } else dizer("Cancelado.")
    }

    fun pedido(frase: String) {
        registrar("Você: $frase")
        val n = normalizar(frase).trimEnd('.', '!')
        if (pendente != null) {
            // Só um "sim" claro confirma; qualquer outra coisa cancela.
            responder(n in listOf("sim", "pode", "confirmo", "pode sim", "sim pode", "confirmar"))
        } else executor.executar(frase)
    }

    private fun aguardarChamada() {
        val m = modelo ?: return
        if (!Config(this).continua) return
        if (escuta != null || ouvindoPedido || voz.isSpeaking) return
        runCatching {
            escuta = SpeechService(Recognizer(m, 16000f), 16000f).also {
                it.startListening(object : org.vosk.android.RecognitionListener {
                    private fun ver(json: String?, campo: String) {
                        if (chamou(JSONObject(json ?: return).optString(campo)) && !ouvindoPedido && !ouvirDepois) chamado()
                    }
                    override fun onPartialResult(h: String?) = ver(h, "partial")
                    override fun onResult(h: String?) = ver(h, "text")
                    override fun onFinalResult(h: String?) {}
                    override fun onError(e: Exception?) { registrar("Erro no microfone: ${e?.message}") }
                    override fun onTimeout() {}
                })
            }
        }.onFailure { registrar("Não consegui usar o microfone.") }
    }

    private fun pararChamada() {
        escuta?.stop()
        escuta?.shutdown()
        escuta = null
    }

    /** Ouviu "olá psycho": responde e só então espera o pedido. */
    private fun chamado() {
        Chat.estado = "A Ouvir..."
        ouvirDepois = true
        dizer("Estou ouvindo", false)
    }

    fun atualizarEscuta() { pararChamada(); aguardarChamada() }

    fun atender() {
        voz.stop()
        bolha.mostrar("Ouvindo...")
        ouvirPedido()
    }

    /** O pedido em si usa o reconhecimento do Android, que entende melhor nomes de apps. */
    private fun ouvirPedido() {
        if (ouvindoPedido) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return registrar("O celular não tem reconhecimento de voz ativo.")
        pararChamada()
        ouvindoPedido = true
        Chat.estado = "A Ouvir..."
        ditado?.destroy()
        ditado = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(r: Bundle?) {
                    ouvindoPedido = false
                    Chat.estado = "Standby"
                    val frase = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (frase != null) pedido(frase)
                    if (!voz.isSpeaking && pendente == null) aguardarChamada()
                }
                override fun onError(error: Int) {
                    ouvindoPedido = false
                    Chat.estado = "Standby"
                    if (pendente != null) registrar("Toque em Sim ou Não.")
                    else { registrar("Não ouvi (código $error). Tente de novo."); aguardarChamada() }
                }
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) { Chat.volume = ((v + 2f) / 12f).coerceIn(0f, 1f) }
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(p: Bundle?) {}
                override fun onEvent(t: Int, p: Bundle?) {}
            })
            startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true))
        }
    }

}
