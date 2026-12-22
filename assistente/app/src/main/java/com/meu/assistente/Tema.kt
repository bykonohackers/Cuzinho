package com.meu.assistente

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.Button

/** Cores da bolha flutuante (a tela principal usa as mesmas em Compose). */
object Tema {
    val cartao = Color.parseColor("#15151A")
    val verde = Color.parseColor("#00FF88")
    val texto = Color.parseColor("#E8FFF3")
    val escuro = Color.parseColor("#0A0A0C")

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun caixa(c: Context, cor: Int, raio: Int = 14) = GradientDrawable().apply {
        setColor(cor); cornerRadius = dp(c, raio).toFloat()
    }

    fun botao(c: Context, rotulo: String, aoTocar: () -> Unit) = Button(c).apply {
        text = rotulo; isAllCaps = false; setTextColor(escuro)
        background = caixa(c, verde); stateListAnimator = null
        setOnClickListener { aoTocar() }
    }
}
