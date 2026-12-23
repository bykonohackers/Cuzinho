package com.meu.assistente

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Pato flutuante: arrasta, encosta na borda, fica translúcido e abre um menu radial. */
class Bolha(
    private val c: Context,
    private val comando: (String) -> Unit,
    private val ouvir: () -> Unit,
    private val responder: (Boolean) -> Unit,
) {
    private val gerente = c.getSystemService(WindowManager::class.java)
    private val principal = Handler(Looper.getMainLooper())
    private var pato: ImageView? = null
    private var menu: FrameLayout? = null
    private var cartao: LinearLayout? = null
    private var fala: TextView? = null
    private var botoes: LinearLayout? = null
    private val apagar = Runnable { pato?.animate()?.alpha(0.45f)?.start() }
    private val sumir = Runnable { cartao?.visibility = View.GONE }

    private fun dp(v: Int) = Tema.dp(c, v)
    private val largura get() = c.resources.displayMetrics.widthPixels
    private val altura get() = c.resources.displayMetrics.heightPixels

    private fun parametros(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.TOP or Gravity.START }

    private val posicao = parametros(dp(62), dp(62)).apply { x = 0; y = dp(160) }

    @SuppressLint("ClickableViewAccessibility")
    fun criar() {
        if (!Settings.canDrawOverlays(c)) return
        val vista = ImageView(c).apply { setImageResource(R.drawable.pato); contentDescription = "PsychoDuck" }
        var x0 = 0f; var y0 = 0f; var px = 0; var py = 0; var arrastou = false
        vista.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    principal.removeCallbacks(apagar); v.alpha = 1f
                    x0 = e.rawX; y0 = e.rawY; px = posicao.x; py = posicao.y; arrastou = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val folga = ViewConfiguration.get(c).scaledTouchSlop
                    if (abs(e.rawX - x0) > folga || abs(e.rawY - y0) > folga) { arrastou = true; fecharMenu() }
                    if (arrastou) {
                        posicao.x = px + (e.rawX - x0).toInt(); posicao.y = (py + (e.rawY - y0).toInt()).coerceIn(0, altura - dp(62))
                        gerente.updateViewLayout(v, posicao)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (arrastou) {
                        posicao.x = if (posicao.x + dp(31) < largura / 2) 0 else largura - dp(62)
                        gerente.updateViewLayout(v, posicao)
                    } else if (e.action == MotionEvent.ACTION_UP) { if (menu == null) abrirMenu() else fecharMenu() }
                    principal.postDelayed(apagar, 4000)
                }
            }
            true
        }
        pato = vista
        gerente.addView(vista, posicao)
        principal.postDelayed(apagar, 4000)

        fala = TextView(c).apply { setTextColor(Tema.texto); textSize = 14f; maxLines = 6 }
        botoes = LinearLayout(c).apply { visibility = View.GONE }
        cartao = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Tema.caixa(c)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            visibility = View.GONE
            addView(fala)
            addView(botoes, LinearLayout.LayoutParams(-1, -2))
            setOnClickListener { visibility = View.GONE }
        }
        gerente.addView(cartao, parametros(dp(320), -2).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = dp(8) })
    }

    private fun abrirMenu() {
        val itens = listOf<Pair<String, () -> Unit>>(
            "📸\nPrint" to { comando("capturar tela") },
            "🎙️\nVoz" to ouvir,
            "🧹\nLimpar" to { comando("limpar o cache do sistema") },
            "📂\nArquivos" to { comando("analisar arquivos") },
            "✏️\nAtalho" to { abrirApp("apps") },
            "⚙️\nAjustes" to { abrirApp("ajustes") },
        )
        val lado = dp(260)
        val esquerda = posicao.x < largura / 2
        val caixa = FrameLayout(c)
        itens.forEachIndexed { i, (rotulo, acao) ->
            // Meio círculo voltado para dentro da tela.
            val angulo = Math.toRadians(-90.0 + i * 36.0)
            val raio = dp(100)
            val centroX = if (esquerda) dp(31) else lado - dp(31)
            val x = centroX + (if (esquerda) 1 else -1) * (cos(angulo) * raio).toInt() - dp(27)
            val y = lado / 2 + (sin(angulo) * raio).toInt() - dp(27)
            val botao = Tema.botao(c, rotulo, if (i % 2 == 0) Tema.verde else Tema.roxo) {
                fecharMenu(); principal.postDelayed(acao, 250)
            }
            caixa.addView(botao, FrameLayout.LayoutParams(dp(54), dp(54)).apply { leftMargin = x.coerceIn(0, lado - dp(54)); topMargin = y })
        }
        menu = caixa
        gerente.addView(caixa, parametros(lado, lado).apply {
            x = if (esquerda) posicao.x else posicao.x + dp(62) - lado
            y = posicao.y + dp(31) - lado / 2
        })
        // O pato volta para cima do menu.
        pato?.let { gerente.removeView(it); gerente.addView(it, posicao) }
    }

    private fun fecharMenu() { menu?.let { gerente.removeView(it) }; menu = null }

    private fun abrirApp(aba: String) = c.startActivity(Intent(c, MainActivity::class.java)
        .putExtra("aba", aba).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))

    fun mostrar(texto: String) {
        fala?.text = texto
        botoes?.takeIf { it.visibility != View.VISIBLE }?.removeAllViews()
        cartao?.visibility = View.VISIBLE
        principal.removeCallbacks(sumir)
        if (botoes?.visibility != View.VISIBLE) principal.postDelayed(sumir, 9000)
    }

    private fun linha(vararg itens: Pair<String, () -> Unit>) {
        val alvo = botoes ?: return
        alvo.removeAllViews()
        for ((rotulo, acao) in itens) alvo.addView(Tema.botao(c, rotulo, aoTocar = acao),
            LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), dp(8), dp(3), 0) })
        alvo.visibility = View.VISIBLE
        cartao?.visibility = View.VISIBLE
        principal.removeCallbacks(sumir)
    }

    fun confirmacao(visivel: Boolean) {
        if (visivel) linha("Sim" to { responder(true) }, "Não" to { responder(false) })
        else { botoes?.visibility = View.GONE; principal.postDelayed(sumir, 3000) }
    }

    fun previa(uri: Uri) {
        mostrar("Captura salva em Imagens/Psycho.")
        fun enviarPara(acao: String) {
            val i = Intent(acao).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (acao == Intent.ACTION_SEND) i.setType("image/png").putExtra(Intent.EXTRA_STREAM, uri) else i.setDataAndType(uri, "image/png")
            val final = if (acao == Intent.ACTION_SEND) Intent.createChooser(i, "Compartilhar") else i
            c.startActivity(final.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            botoes?.visibility = View.GONE; cartao?.visibility = View.GONE
        }
        linha("Ver" to { enviarPara(Intent.ACTION_VIEW) }, "Compartilhar" to { enviarPara(Intent.ACTION_SEND) },
            "Fechar" to { botoes?.visibility = View.GONE; cartao?.visibility = View.GONE })
    }

    fun esconder(sim: Boolean) {
        if (sim) fecharMenu()
        val v = if (sim) View.INVISIBLE else View.VISIBLE
        pato?.visibility = v
        cartao?.let { it.alpha = if (sim) 0f else 1f }
    }

    fun destruir() {
        principal.removeCallbacksAndMessages(null)
        fecharMenu()
        listOfNotNull(pato, cartao).forEach { gerente.removeView(it) }
        pato = null; cartao = null
    }
}
