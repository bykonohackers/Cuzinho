package com.meu.assistente

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ---------- Cores: mude aqui para refinar o visual inteiro ---------- */
object Cor {
    val Fundo = Color(0xFF08080A)
    val Superficie = Color(0xFF111115)
    val Camada = Color(0xFF1A1A21)
    val Violeta = Color(0xFFA855F7)
    val Lilas = Color(0xFFC084FC)
    val Lima = Color(0xFF84CC16)
    val Neon = Color(0xFF39FF14)
    val Texto = Color(0xFFF4F2F8)
    val Suave = Color(0xFF9A97A6)
    val Alerta = Color(0xFFFFB84D)
    val Perigo = Color(0xFFFF6B7A)

    val Psicodelico = Brush.linearGradient(listOf(Color(0xFF6D28D9), Violeta, Color(0xFFE879F9)))
    val Acido = Brush.linearGradient(listOf(Lima, Neon))
}

/* ---------- Tipografia: Anton (condensada) nos destaques, sistema no resto ---------- */
val Manchete = FontFamily(Font(R.font.anton))
fun titulo(tamanho: Int, cor: Color = Cor.Texto) =
    TextStyle(fontFamily = Manchete, fontSize = tamanho.sp, lineHeight = (tamanho * 1.18f).sp, color = cor)

@Composable
fun PsychoTema(conteudo: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Cor.Lilas, onPrimary = Cor.Fundo, secondary = Cor.Neon, background = Cor.Fundo,
        surface = Cor.Superficie, surfaceContainer = Cor.Camada, surfaceContainerHigh = Cor.Camada,
        onSurface = Cor.Texto, onBackground = Cor.Texto, error = Cor.Perigo,
    ),
    shapes = Shapes(extraSmall = RoundedCornerShape(18.dp), large = RoundedCornerShape(28.dp)),
    content = conteudo,
)

/* ---------- Componentes reutilizáveis ---------- */

/** Brilho difuso desenhado atrás do conteúdo (sem sombra dura). */
fun Modifier.halo(cor: Color, x: Float = 0.5f, y: Float = 0.5f, raio: Float = 0.8f, forca: Float = 0.45f) = drawBehind {
    val centro = Offset(size.width * x, size.height * y)
    val r = size.maxDimension * raio
    drawRect(Brush.radialGradient(listOf(cor.copy(alpha = forca), Color.Transparent), centro, r))
}

/** Bloco em camada, no estilo das listas do Letterboxd. */
@Composable
fun Bloco(modifier: Modifier = Modifier, brilho: Color? = null, interno: Dp = 18.dp, conteudo: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(28.dp)
    Column(
        modifier.clip(forma).background(Cor.Superficie)
            .then(if (brilho != null) Modifier.halo(brilho, 1f, 0f, 0.9f, 0.28f) else Modifier)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(0.10f), Color.White.copy(0.02f))), forma)
            .padding(interno),
        content = conteudo,
    )
}

@Composable
fun Pill(
    texto: String, modifier: Modifier = Modifier, fundo: Color = Color.White.copy(0.08f),
    cor: Color = Cor.Texto, ponto: Color? = null, aoTocar: (() -> Unit)? = null,
) {
    Row(
        modifier.clip(CircleShape).background(fundo)
            .then(if (aoTocar != null) Modifier.clickable(onClick = aoTocar).heightIn(min = 40.dp) else Modifier)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ponto != null) {
            Box(Modifier.size(7.dp).background(ponto, CircleShape))
            Spacer(Modifier.width(7.dp))
        }
        Text(texto, color = cor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Botão pill com gradiente. */
@Composable
fun BotaoVibrante(texto: String, modifier: Modifier = Modifier, pincel: Brush = Cor.Acido,
    cor: Color = Cor.Fundo, ativo: Boolean = true, aoTocar: () -> Unit) {
    Box(
        modifier.height(52.dp).graphicsLayer { alpha = if (ativo) 1f else 0.35f }.clip(CircleShape)
            .background(pincel).clickable(enabled = ativo, onClick = aoTocar).padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = titulo(17, cor), maxLines = 1) }
}

@Composable
fun BotaoIcone(icone: Int, descricao: String, modifier: Modifier = Modifier, pincel: Brush? = null,
    tinta: Color = Cor.Texto, aoTocar: () -> Unit) {
    Box(
        modifier.size(48.dp).clip(CircleShape)
            .then(if (pincel != null) Modifier.background(pincel) else Modifier.background(Color.White.copy(0.08f)))
            .clickable(onClick = aoTocar),
        contentAlignment = Alignment.Center,
    ) { Icon(painterResource(icone), descricao, Modifier.size(22.dp), tint = tinta) }
}

/** Mascote com halo pulsante e leve flutuação, para dar profundidade. */
@Composable
fun Mascote(tamanho: Dp, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "pato")
    val sobe by t.animateFloat(-5f, 5f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "sobe")
    val brilho by t.animateFloat(0.35f, 0.75f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "brilho")
    Box(modifier.size(tamanho * 1.35f).halo(Cor.Lilas, raio = 0.5f, forca = brilho), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.pato), "PsychoDuck",
            Modifier.size(tamanho).graphicsLayer { translationY = sobe.dp.toPx(); rotationZ = -5f })
    }
}

/** Onda de escuta: a altura segue o volume do microfone. */
@Composable
fun Onda(ativa: Boolean, volume: Float, modifier: Modifier = Modifier) {
    val fase by rememberInfiniteTransition(label = "onda").animateFloat(
        0f, 6.283f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "fase")
    Canvas(modifier.height(34.dp)) {
        val n = 34
        val passo = size.width / n
        val forca = 0.4f + volume * 0.6f
        val pincel = Brush.horizontalGradient(listOf(Cor.Lilas, Cor.Neon, Cor.Lilas), 0f, size.width)
        for (i in 0 until n) {
            val forma = 1f - kotlin.math.abs(i - n / 2) / (n / 2f + 1)
            val h = if (ativa) 4.dp.toPx() + (size.height - 4.dp.toPx()) * forma * forca * (0.55f + 0.45f * kotlin.math.sin(fase + i * 0.7f))
                    else 4.dp.toPx()
            drawRoundRect(pincel, Offset(i * passo, (size.height - h) / 2), Size(passo * 0.5f, h),
                CornerRadius(passo), alpha = if (ativa) 1f else 0.3f)
        }
    }
}
