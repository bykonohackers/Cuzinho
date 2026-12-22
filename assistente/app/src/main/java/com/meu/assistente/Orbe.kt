package com.meu.assistente

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View

/** Esfera pulsante: o botão de falar. */
class Orbe(context: Context) : View(context) {
    var agitado = false
    private var fase = 0f
    private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
    private val animacao = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 2400
        repeatCount = ValueAnimator.INFINITE
        interpolator = android.view.animation.LinearInterpolator()
        addUpdateListener { fase = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); animacao.start() }
    override fun onDetachedFromWindow() { animacao.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val base = minOf(width, height) / 2f
        val pulso = kotlin.math.sin(fase * if (agitado) 3 else 1)
        val halo = base * (0.9f + 0.1f * pulso)
        pincel.shader = RadialGradient(x, y, halo, intArrayOf(0xCCE61E9B.toInt(), 0x557B2FF7, 0), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(x, y, halo, pincel)
        val nucleo = base * (0.5f + (if (agitado) 0.08f else 0.03f) * pulso)
        pincel.shader = RadialGradient(x - nucleo / 3, y - nucleo / 3, nucleo * 1.6f,
            intArrayOf(0xFFFF6BC8.toInt(), Tema.magenta, Tema.roxo), null, Shader.TileMode.CLAMP)
        canvas.drawCircle(x, y, nucleo, pincel)
    }
}
