package com.meu.assistente

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class Msg(val meu: Boolean, val texto: String, val codigo: String? = null)

/** Histórico e estado, compartilhados entre a tela e o serviço. */
object Chat {
    val mensagens = mutableStateListOf<Msg>()
    var estado by mutableStateOf("Standby")
    var volume by mutableStateOf(0f)
    var pendente by mutableStateOf<String?>(null)
}

class Config(c: Context) {
    private val p = c.getSharedPreferences("psycho", Context.MODE_PRIVATE)
    var placa: Placa
        get() = Placa.valueOf(p.getString("placa", Placa.ESP32.name)!!)
        set(v) = p.edit().putString("placa", v.name).apply()
    var python: Boolean
        get() = p.getBoolean("python", false)
        set(v) = p.edit().putBoolean("python", v).apply()
    var voz: Boolean
        get() = p.getBoolean("voz", true)
        set(v) = p.edit().putBoolean("voz", v).apply()
    var continua: Boolean
        get() = p.getBoolean("continua", true)
        set(v) = p.edit().putBoolean("continua", v).apply()
    var urlLocal: String
        get() = p.getString("url", "")!!
        set(v) = p.edit().putString("url", v.trim()).apply()
    var modeloLocal: String
        get() = p.getString("modeloUrl", "qwen2.5-coder:1.5b")!!
        set(v) = p.edit().putString("modeloUrl", v.trim()).apply()
}
