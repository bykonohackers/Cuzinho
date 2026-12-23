package com.meu.assistente

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun TelaPainel(folga: PaddingValues, pedir: (String) -> Unit) {
    val c = LocalContext.current
    var e by remember { mutableStateOf(Sistema.estado(c)) }
    LaunchedEffect(Unit) { while (true) { delay(2000); e = Sistema.estado(c) } }

    // O destaque muda conforme o estado do aparelho (regras simples).
    val (manchete, frase, acao) = when {
        e.disco > 0.85f -> Triple("DISCO\nQUASE CHEIO", "analisar arquivos", "VER ARQUIVOS")
        e.temperatura > 42f -> Triple("CELULAR\nQUENTE", "status do sistema", "VER STATUS")
        else -> Triple("TUDO SOB\nCONTROLE", "apagar duplicados", "CAÇAR CÓPIAS")
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(folga), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Card grande estilo Sprouts.
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Cor.Acido).halo(Cor.Violeta, 1f, 0.6f, 0.65f, 0.9f)) {
            Mascote(120.dp, Modifier.align(Alignment.BottomEnd).padding(bottom = 36.dp))
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Pill(if (PsychoService.ativo != null) "psycho ativo" else "psycho desligado", fundo = Color.Black.copy(0.82f),
                    ponto = if (PsychoService.ativo != null) Cor.Neon else Cor.Alerta)
                Spacer(Modifier.height(14.dp))
                Text(manchete, style = titulo(46, Color(0xFF10210A)))
                Spacer(Modifier.height(92.dp))
                BotaoVibrante(acao, Modifier.fillMaxWidth(), pincel = Brush.linearGradient(listOf(Cor.Fundo, Cor.Camada)),
                    cor = Color.White) { pedir(frase) }
            }
        }

        Bloco(Modifier.fillMaxWidth(), brilho = Cor.Violeta, interno = 14.dp) {
            Text("SINAIS VITAIS", style = titulo(22))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Anel("RAM", e.ram, "${(e.ram * 100).toInt()}%", e.ramTexto, Cor.Lilas, Modifier.weight(1f))
                Anel("Disco", e.disco, "${(e.disco * 100).toInt()}%", e.discoTexto, Cor.Neon, Modifier.weight(1f))
                Anel("Bateria", e.bateria / 100f, "${e.bateria}%", "${e.temperatura} °C\n${e.saude}", Cor.Lima, Modifier.weight(1f))
            }
        }

        Grupo("LIMPEZA", "libera espaço", Cor.Violeta)
        Acao("Limpar cache", "o Android confirma", "cache", listOf(Color(0xFF5B21B6), Cor.Violeta)) { pedir("limpar o cache do sistema") }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Acao("Apagar duplicados", "mantém um original", "cópias", listOf(Color(0xFF86198F), Color(0xFFD946EF)), Modifier.weight(1f)) { pedir("apagar duplicados") }
            Acao("Apagar temporários", "pede confirmação", "tmp", listOf(Color(0xFF9F1239), Color(0xFFF43F5E)), Modifier.weight(1f)) { pedir("apagar temporários") }
        }

        Grupo("ARQUIVOS", "organiza", Cor.Lima)
        Acao("Analisar arquivos", "duplicados, grandes e antigos", "raio-x", listOf(Color(0xFF14532D), Color(0xFF16A34A))) { pedir("analisar arquivos") }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Acao("Fotos: Download → Pictures", "não sobrescreve", "mover", listOf(Color(0xFF1E3A8A), Color(0xFF6366F1)), Modifier.weight(1f)) { pedir("mover fotos da pasta downloads para imagens") }
            Acao("Compactar Downloads", "originais ficam", "zip", listOf(Color(0xFF3F6212), Cor.Lima), Modifier.weight(1f)) { pedir("compactar downloads") }
        }
    }
}

@Composable
private fun Grupo(nome: String, etiqueta: String, cor: Color) = Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(nome, style = titulo(22))
    Spacer(Modifier.width(10.dp))
    Pill(etiqueta, ponto = cor)
}

/** Faixa em gradiente (estilo Letterboxd) com badge, título e contexto. */
@Composable
private fun Acao(nome: String, detalhe: String, selo: String, cores: List<Color>, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
    Column(
        modifier.fillMaxWidth().heightIn(min = 112.dp).clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(cores)).halo(Color.White, 1f, 0f, 0.6f, 0.18f)
            .clickable(onClick = aoTocar).padding(16.dp),
    ) {
        Pill(selo, fundo = Color.Black.copy(0.32f))
        Spacer(Modifier.height(10.dp))
        Text(nome.uppercase(), style = titulo(19, Color.White))
        Text(detalhe, color = Color.White.copy(0.85f), fontSize = 12.sp)
    }
}

/** Anel de métrica com trilha, brilho e animação suave do valor. */
@Composable
private fun Anel(nome: String, valor: Float, centro: String, detalhe: String, cor: Color, modifier: Modifier) {
    val animado by animateFloatAsState(valor.coerceIn(0f, 1f), tween(900), label = "anel")
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(Cor.Camada).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(78.dp).halo(cor, raio = 0.55f, forca = 0.22f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                drawArc(Color.White.copy(0.08f), 0f, 360f, false, style = Stroke(8.dp.toPx()))
                drawArc(cor, -90f, 360f * animado, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(centro, style = titulo(19))
        }
        Spacer(Modifier.height(8.dp))
        Pill(nome, fundo = cor.copy(0.18f), cor = cor)
        Spacer(Modifier.height(6.dp))
        Text(detalhe, fontSize = 11.sp, color = Cor.Suave, textAlign = TextAlign.Center, lineHeight = 14.sp)
    }
}
