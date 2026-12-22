package com.meu.assistente

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Servidor opcional na própria rede (Ollama). Endereços da internet são recusados. */
object RedeLocal {
    fun enderecoDaRede(url: String): Boolean {
        val host = runCatching { URL(url).host }.getOrNull() ?: return false
        return host == "localhost" || host.endsWith(".local") ||
            Regex("(10|127)(\\.\\d{1,3}){3}|192\\.168(\\.\\d{1,3}){2}|172\\.(1[6-9]|2\\d|3[01])(\\.\\d{1,3}){2}").matches(host)
    }

    fun perguntar(url: String, modelo: String, pedido: String): String? = runCatching {
        val con = URL(url.trimEnd('/') + "/api/generate").openConnection() as HttpURLConnection
        con.connectTimeout = 4000
        con.readTimeout = 120000
        con.instanceFollowRedirects = false
        con.requestMethod = "POST"
        con.doOutput = true
        con.setRequestProperty("Content-Type", "application/json")
        val corpo = JSONObject().put("model", modelo).put("stream", false)
            .put("system", "Responda em português, direto e técnico. Código sempre em bloco ```.")
            .put("prompt", pedido)
        con.outputStream.use { it.write(corpo.toString().toByteArray()) }
        JSONObject(con.inputStream.bufferedReader().use { it.readText() }).getString("response").trim()
    }.getOrNull()
}
