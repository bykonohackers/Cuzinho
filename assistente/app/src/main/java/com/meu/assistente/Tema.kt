package com.meu.assistente

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.Button

/** Cores das janelas flutuantes (a tela principal usa as mesmas em Compose). */
object Tema {
    val cartao = Color.parseColor("#E6121214")
    val verde = Color.parseColor("#39FF14")
    val roxo = Color.parseColor("#A855F7")
    val texto = Color.parseColor("#F1F1F5")

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun caixa(c: Context, cor: Int = cartao, raio: Int = 18, borda: Int = roxo) = GradientDrawable().apply {
        setColor(cor); cornerRadius = dp(c, raio).toFloat(); setStroke(dp(c, 1), borda)
    }

    fun botao(c: Context, rotulo: String, borda: Int = verde, aoTocar: () -> Unit) = Button(c).apply {
        text = rotulo; isAllCaps = false; setTextColor(texto); textSize = 11f
        background = caixa(c, cartao, 26, borda); stateListAnimator = null; setPadding(0, 0, 0, 0)
        setOnClickListener { aoTocar() }
    }
}
