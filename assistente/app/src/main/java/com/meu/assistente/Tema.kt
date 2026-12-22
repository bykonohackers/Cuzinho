package com.meu.assistente

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.Button

object Tema {
    val fundo = Color.parseColor("#0B0612")
    val cartao = Color.parseColor("#1A1026")
    val roxo = Color.parseColor("#7B2FF7")
    val magenta = Color.parseColor("#E61E9B")
    val texto = Color.parseColor("#F4ECFF")

    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()

    fun caixa(c: Context, cor: Int, raio: Int = 20) = GradientDrawable().apply {
        setColor(cor); cornerRadius = dp(c, raio).toFloat()
    }

    fun degrade(c: Context, raio: Int = 28) =
        GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(roxo, magenta))
            .apply { cornerRadius = dp(c, raio).toFloat() }

    fun botao(c: Context, rotulo: String, aoTocar: () -> Unit) = Button(c).apply {
        text = rotulo; isAllCaps = false; setTextColor(Color.WHITE)
        background = degrade(c); stateListAnimator = null
        setOnClickListener { aoTocar() }
    }
}
