package com.meu.assistente

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.util.concurrent.Executors

enum class Modelo(val titulo: String, val arquivo: String, val repositorio: String) {
    LEVE("Leve (586 MB)", "Qwen3-0.6B.litertlm", "Qwen3-0.6B"),
    PROGRAMADOR("Programador (1,1 GB)", "Qwen2.5-Coder-1.5B-Instruct_int4.litertlm", "Qwen2.5-Coder-1.5B-Instruct");

    val url get() = "https://huggingface.co/litert-community/$repositorio/resolve/main/$arquivo"
}

/** O modelo de IA que roda dentro do celular. */
class Cerebro(private val c: Context) {
    private val fila = Executors.newSingleThreadExecutor()
    private val preferencias = c.getSharedPreferences("psycho", Context.MODE_PRIVATE)
    private var motor: Engine? = null
    private var conversa: Conversation? = null
    private var carregado: Modelo? = null
    private var turnos = 0

    val escolhido get() = Modelo.valueOf(preferencias.getString("modelo", Modelo.LEVE.name)!!)

    private fun arquivo(m: Modelo) = File(c.getExternalFilesDir(null), m.arquivo)

    /** O download grava num ".parte" e só ganha o nome final quando termina. */
    fun baixado(m: Modelo = escolhido): Boolean {
        val gerente = c.getSystemService(DownloadManager::class.java)
        val id = preferencias.getLong("download_${m.name}", -1)
        if (id >= 0) gerente.query(DownloadManager.Query().setFilterById(id))?.use {
            if (it.moveToFirst() && it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) == DownloadManager.STATUS_SUCCESSFUL) {
                File(c.getExternalFilesDir(null), m.arquivo + ".parte").renameTo(arquivo(m))
            }
        }
        return arquivo(m).exists()
    }

    fun escolher(m: Modelo): String {
        preferencias.edit().putString("modelo", m.name).apply()
        if (baixado(m)) return "Usando o modelo ${m.titulo}."
        val gerente = c.getSystemService(DownloadManager::class.java)
        val anterior = preferencias.getLong("download_${m.name}", -1)
        if (anterior >= 0) gerente.query(DownloadManager.Query().setFilterById(anterior))?.use {
            if (it.moveToFirst() && it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) != DownloadManager.STATUS_FAILED) {
                val feito = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                return "O download continua: ${feito / 1_000_000} MB baixados."
            }
        }
        File(c.getExternalFilesDir(null), m.arquivo + ".parte").delete()
        val pedido = DownloadManager.Request(Uri.parse(m.url))
            .setTitle("Psycho: modelo ${m.titulo}")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(false)
            .setDestinationInExternalFilesDir(c, null, m.arquivo + ".parte")
        preferencias.edit().putLong("download_${m.name}", gerente.enqueue(pedido)).apply()
        return "Baixando ${m.titulo} pelo Wi-Fi. Acompanhe na notificação."
    }

    fun perguntar(frase: String, fim: (String) -> Unit) {
        val m = escolhido
        fila.execute {
            val resposta = runCatching {
                carregar(m)
                // A memória do modelo é curta: recomeça a conversa de tempos em tempos.
                if (conversa == null || turnos >= 4) novaConversa()
                turnos++
                val pedido = if (m == Modelo.LEVE) "$frase /no_think" else frase
                conversa!!.sendMessage(pedido).toString()
                    .replace(Regex("<think>.*?</think>", RegexOption.DOT_MATCHES_ALL), "").trim()
            }.getOrElse {
                conversa?.close(); conversa = null
                "Não consegui pensar numa resposta: ${it.message?.take(120)}"
            }
            fim(resposta)
        }
    }

    private fun carregar(m: Modelo) {
        if (carregado == m && motor != null) return
        liberar()
        val novo = Engine(EngineConfig(modelPath = arquivo(m).absolutePath, backend = Backend.CPU(), cacheDir = c.cacheDir.path))
        novo.initialize()
        motor = novo
        carregado = m
    }

    private fun novaConversa() {
        conversa?.close()
        conversa = motor!!.createConversation(ConversationConfig(systemInstruction = Contents.of(
            "Você é o Psycho, um assistente de voz que responde em português do Brasil, de forma curta e direta. " +
                "Quando pedirem código, entregue o código completo em um bloco com ``` e explique pouco. " +
                "Se não souber, diga que não sabe."
        )))
        turnos = 0
    }

    private fun liberar() {
        conversa?.close(); conversa = null
        motor?.close(); motor = null
        carregado = null
    }

    fun fechar() {
        fila.execute { liberar() }
        fila.shutdown()
    }
}
