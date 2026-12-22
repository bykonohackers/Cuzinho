package com.meu.assistente

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var conversa: LinearLayout
    private lateinit var rolagem: ScrollView
    private lateinit var estado: TextView
    private lateinit var orbe: Orbe

    private fun dp(v: Int) = Tema.dp(this, v)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Tema.fundo
        window.navigationBarColor = Tema.fundo

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            fitsSystemWindows = true
            setBackgroundColor(Tema.fundo)
            setPadding(dp(16), dp(16), dp(16), dp(12))
        }
        raiz.addView(TextView(this).apply {
            text = "psycho"; textSize = 30f; setTextColor(Tema.texto); letterSpacing = 0.35f; gravity = Gravity.CENTER
        }, -1, -2)

        orbe = Orbe(this).apply { contentDescription = "Falar com o Psycho"; setOnClickListener { falar() } }
        raiz.addView(orbe, dp(230), dp(230))
        estado = TextView(this).apply { text = "Toque para falar"; setTextColor(Tema.magenta); textSize = 16f; gravity = Gravity.CENTER }
        raiz.addView(estado, -1, -2)

        conversa = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        rolagem = ScrollView(this).apply { addView(conversa) }
        raiz.addView(rolagem, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(12) })
        balao("Diga \"olá psycho\" ou toque na esfera.\nExperimente: \"abre o WhatsApp\", \"timer de 5 minutos\", " +
            "\"toca rock\", \"escreva um código para piscar um LED no Arduino\".")
        PsychoService.historico.lines().filter { it.isNotBlank() }.takeLast(20).forEach { balao(it) }

        fun barra(vararg itens: Pair<String, () -> Unit>) = raiz.addView(LinearLayout(this).apply {
            for ((rotulo, acao) in itens) addView(Tema.botao(context, rotulo, acao).apply {
                textSize = 12f; background = Tema.caixa(context, Tema.cartao)
            }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { setMargins(dp(3), dp(6), dp(3), 0) })
        }, -1, -2)
        barra("Modelo de IA" to ::escolherModelo, "Permissões" to ::permissoes, "Teclado" to ::escrever,
            "Desligar" to { stopService(Intent(this, PsychoService::class.java)); estado.text = "Desligado" })
        setContentView(raiz)

        if (PsychoService.ativo == null && temMicrofone()) ligar()
    }

    private fun balao(texto: String) {
        val meu = texto.startsWith("Você:")
        conversa.addView(TextView(this).apply {
            text = texto.removePrefix("Você: ").removePrefix("Psycho: ")
            setTextColor(Tema.texto); textSize = 15f; setTextIsSelectable(true)
            background = if (meu) Tema.degrade(context, 18) else Tema.caixa(context, Tema.cartao, 18)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(8); gravity = if (meu) Gravity.END else Gravity.START })
        rolagem.post { rolagem.fullScroll(View.FOCUS_DOWN) }
    }

    override fun onResume() {
        super.onResume()
        PsychoService.aoRegistrar = { balao(it) }
        PsychoService.aoMudarEstado = { estado.text = it; orbe.agitado = it != "Toque para falar" }
    }

    override fun onPause() {
        PsychoService.aoRegistrar = null
        PsychoService.aoMudarEstado = null
        super.onPause()
    }

    private fun temMicrofone() = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun ligar() = startForegroundService(Intent(this, PsychoService::class.java))

    private fun pedirPermissoes() = requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO,
        Manifest.permission.READ_CONTACTS, Manifest.permission.POST_NOTIFICATIONS), 1)

    private fun comServico(acao: (PsychoService) -> Unit) {
        if (!temMicrofone()) return pedirPermissoes()
        PsychoService.ativo?.let { return acao(it) }
        ligar()
        window.decorView.postDelayed({ PsychoService.ativo?.let(acao) }, 800)
    }

    private fun falar() = comServico { it.atender() }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        if (temMicrofone()) ligar()
    }

    private fun escolherModelo() = comServico { s ->
        val modelos = Modelo.values()
        AlertDialog.Builder(this).setTitle("Modelo de IA")
            .setItems(modelos.map { it.titulo + if (s.cerebro.baixado(it)) " ✓" else "" }.toTypedArray()) { _, i ->
                balao(s.cerebro.escolher(modelos[i]))
            }.show()
    }

    private fun permissoes() {
        val itens = arrayOf("Microfone e contatos", "Bolha sobre outros apps", "Acessibilidade (ler e capturar tela)", "Detalhes do app")
        val pacote = Uri.parse("package:$packageName")
        AlertDialog.Builder(this).setTitle("Permissões").setItems(itens) { _, i ->
            when (i) {
                0 -> pedirPermissoes()
                1 -> {
                    stopService(Intent(this, PsychoService::class.java))
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote))
                }
                2 -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                else -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote))
            }
        }.show()
    }

    private fun escrever() {
        val campo = EditText(this).apply { hint = "Seu pedido" }
        AlertDialog.Builder(this).setView(campo).setNegativeButton("Fechar", null)
            .setPositiveButton("Enviar") { _, _ ->
                val frase = campo.text.toString()
                if (frase.isNotBlank()) comServico { it.pedido(frase) }
            }.show()
    }
}
