package com.meu.assistente

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/** Hero + conversa. O campo de pedido fica na doca de vidro (MainActivity). */
@Composable
fun TelaAssistente(folga: PaddingValues, sugerir: (String) -> Unit) {
    val lista = rememberLazyListState()
    LaunchedEffect(Chat.mensagens.size) {
        if (Chat.mensagens.isNotEmpty()) lista.animateScrollToItem(Chat.mensagens.size)
    }
    LazyColumn(Modifier.fillMaxSize(), state = lista, contentPadding = folga, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Hero(sugerir) }
        items(Chat.mensagens) { Balao(it) }
    }
}

/** Card grande e vibrante, com tipografia editorial atrás do mascote. */
@Composable
private fun Hero(sugerir: (String) -> Unit) {
    val c = LocalContext.current
    val cfg = remember { Config(c) }
    val modelo = remember(Chat.mensagens.size) {
        val escolhido = c.getSharedPreferences("psycho", 0).getString("modelo", null)?.let { Modelo.valueOf(it) } ?: Modelo.LEVE
        if (File(c.getExternalFilesDir(null), escolhido.arquivo).exists()) "IA ${escolhido.name.lowercase()}" else "IA por regras"
    }
    val ouvindo = Chat.estado != "Standby"

    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Cor.Psicodelico).halo(Cor.Neon, 1f, 1f, 0.7f, 0.55f)) {
        Text("PSYCHO\nDUCK", style = titulo(86, Color.White.copy(0.13f)), modifier = Modifier.align(Alignment.TopCenter).padding(top = 34.dp))
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (ouvindo) Chat.estado.uppercase() else "FALA COMIGO", style = titulo(38, Color.White))
            Mascote(132.dp)
            Onda(ouvindo, Chat.volume, Modifier.fillMaxWidth().padding(horizontal = 12.dp))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val vidro = Color.Black.copy(0.35f)
                Pill("olá psycho", fundo = vidro, ponto = if (PsychoService.ativo != null && cfg.continua) Cor.Neon else Cor.Suave)
                Pill(if (cfg.voz) "voz on" else "voz off", fundo = vidro)
                Pill(modelo, fundo = vidro)
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("piscar led no pino 2", "abre o WhatsApp e tira um print", "status do sistema", "timer de 5 minutos",
            "ler sensor dht22 no pino 4", "resistor para led de 5v", "liga a lanterna").forEach { frase ->
            Pill(frase, fundo = Cor.Camada, aoTocar = { sugerir(frase) })
        }
    }
}

/** Mensagem em bloco: a sua em violeta sólido, a da IA em superfície escura. */
@Composable
private fun Balao(m: Msg) {
    val c = LocalContext.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (m.meu) Alignment.End else Alignment.Start) {
        if (m.meu) {
            Box(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(26.dp, 26.dp, 8.dp, 26.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF6D28D9), Cor.Violeta))).padding(horizontal = 18.dp, vertical = 12.dp)) {
                SelectionContainer { Text(m.texto, color = Color.White) }
            }
        } else {
            val alerta = m.texto.startsWith("Conflito") || "Escolha outro pino" in m.texto
            Bloco(Modifier.fillMaxWidth(), brilho = if (alerta) Cor.Alerta else null, interno = 16.dp) {
                Pill("psycho", fundo = Cor.Violeta.copy(0.22f), ponto = if (alerta) Cor.Alerta else Cor.Neon)
                Spacer(Modifier.height(10.dp))
                SelectionContainer { Text(m.texto, color = if (alerta) Cor.Alerta else Cor.Texto, lineHeight = 21.sp) }
                m.codigo?.let { codigo ->
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Cor.Fundo)
                        .border(1.dp, Cor.Neon.copy(0.25f), RoundedCornerShape(20.dp))
                        .horizontalScroll(rememberScrollState()).padding(14.dp)) {
                        SelectionContainer { Text(codigo, color = Cor.Neon, fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                    }
                    Spacer(Modifier.height(10.dp))
                    BotaoVibrante("COPIAR CÓDIGO") { copiar(c, codigo) }
                }
            }
        }
    }
}

private fun copiar(c: android.content.Context, texto: String) =
    c.getSystemService(android.content.ClipboardManager::class.java)
        .setPrimaryClip(android.content.ClipData.newPlainText("codigo", texto))
