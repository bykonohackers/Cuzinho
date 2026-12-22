package com.meu.assistente

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var conversa: TextView
    private lateinit var rolagem: ScrollView

    private fun dp(v: Int) = Tema.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Tema.fundo
        window.navigationBarColor = Tema.fundo

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(Tema.fundo)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        fun add(v: android.view.View, h: Int = -2, peso: Float = 0f) =
            raiz.addView(v, LinearLayout.LayoutParams(-1, h, peso).apply { topMargin = dp(8) })

        add(TextView(this).apply { text = "PSYCHO"; textSize = 32f; setTextColor(Tema.magenta); letterSpacing = 0.2f })
        add(TextView(this).apply { text = "Diga \"olá psycho\" e faça o pedido"; setTextColor(Tema.texto) })

        add(Tema.botao(this, "Ativar o Psycho") { ativar() }, dp(52))
        add(LinearLayout(this).apply {
            fun item(r: String, a: () -> Unit) = addView(Tema.botao(context, r, a).apply { textSize = 12f },
                LinearLayout.LayoutParams(0, dp(44), 1f).apply { setMargins(dp(2), 0, dp(2), 0) })
            item("Sobrepor apps") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
            item("Acessibilidade") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            item("Desligar") { stopService(Intent(context, PsychoService::class.java)) }
        })

        conversa = TextView(this).apply {
            setTextColor(Tema.texto); textSize = 16f
            setPadding(dp(14), dp(14), dp(14), dp(14))
            text = "Exemplos:\n• abre o WhatsApp\n• apaga o Kwai\n• limpar dados do Chrome\n" +
                "• manda mensagem para Maria dizendo estou chegando\n• ler tela / capturar tela\n" +
                "• analisar site\n• liga a lanterna\n• que horas são\n" + PsychoService.historico
        }
        rolagem = ScrollView(this).apply { background = Tema.caixa(context, Tema.cartao); addView(conversa) }
        add(rolagem, 0, 1f)

        val campo = EditText(this).apply {
            hint = "Ou escreva o pedido"; isSingleLine = true
            setTextColor(Tema.texto); setHintTextColor(0xFF9C8BB5.toInt())
            background = Tema.caixa(context, Tema.cartao)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        add(campo)
        add(Tema.botao(this, "Enviar") {
            val frase = campo.text.toString()
            val servico = PsychoService.ativo
            if (servico == null) conversa.append("\nToque em \"Ativar o Psycho\" primeiro.\n")
            else if (frase.isNotBlank()) { campo.text.clear(); servico.pedido(frase) }
        }, dp(48))
        setContentView(raiz)
    }

    override fun onResume() {
        super.onResume()
        PsychoService.aoRegistrar = { conversa.append("\n$it\n"); rolagem.post { rolagem.fullScroll(ScrollView.FOCUS_DOWN) } }
    }

    override fun onPause() { PsychoService.aoRegistrar = null; super.onPause() }

    private fun ativar() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS,
                Manifest.permission.POST_NOTIFICATIONS), 1)
            return
        }
        // Reinicia para criar a bolha caso a permissão tenha sido dada agora.
        val i = Intent(this, PsychoService::class.java)
        stopService(i)
        window.decorView.postDelayed({ startForegroundService(i) }, 300)
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) ativar()
    }
}
