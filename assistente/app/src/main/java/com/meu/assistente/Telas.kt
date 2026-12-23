package com.meu.assistente

import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.concurrent.thread

private val Neon = Color(0xFF39FF14)
private val Violeta = Color(0xFFA855F7)

private fun Modifier.vidro(borda: Color) = this
    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(18.dp))
    .border(1.dp, borda.copy(alpha = 0.6f), RoundedCornerShape(18.dp))

@Composable
fun Abas(atual: String, mudar: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("inicio" to "Assistente", "painel" to "Painel", "apps" to "Apps").forEach { (id, nome) ->
            FilterChip(atual == id, { mudar(id) }, { Text(nome) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Anel(titulo: String, valor: Float, centro: String, detalhe: String, cor: Color, modifier: Modifier) {
    Column(modifier.vidro(cor).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                drawArc(Color.White.copy(alpha = 0.08f), 0f, 360f, false, style = Stroke(8.dp.toPx()))
                drawArc(cor, -90f, 360f * valor.coerceIn(0f, 1f), false, style = Stroke(8.dp.toPx()))
            }
            Text(centro, fontWeight = FontWeight.Bold, color = cor)
        }
        Text(titulo, fontSize = 13.sp)
        Text(detalhe, fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
    }
}

/** Monitor em tempo real e atalhos de limpeza e arquivos. */
@Composable
fun Painel(modifier: Modifier, pedir: (String) -> Unit) {
    val c = LocalContext.current
    var e by remember { mutableStateOf(Sistema.estado(c)) }
    LaunchedEffect(Unit) { while (true) { delay(2000); e = Sistema.estado(c) } }
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().vidro(Violeta).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.pato), "PsychoDuck", Modifier.size(56.dp))
            Spacer(Modifier.width(12.dp))
            Text(when {
                e.disco > 0.85f -> "Armazenamento quase cheio. Quer analisar os arquivos?"
                e.temperatura > 42f -> "O celular está quente. Feche jogos e tire do carregador."
                else -> "Tudo sob controle. Posso procurar arquivos duplicados para você."
            })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Anel("RAM", e.ram, "${(e.ram * 100).toInt()}%", e.ramTexto, Neon, Modifier.weight(1f))
            Anel("Disco", e.disco, "${(e.disco * 100).toInt()}%", e.discoTexto, Violeta, Modifier.weight(1f))
            Anel("Bateria", e.bateria / 100f, "${e.bateria}%", "${e.temperatura} °C, ${e.saude}", Neon, Modifier.weight(1f))
        }
        listOf(
            "🧹 Limpar cache" to "limpar o cache do sistema",
            "🔎 Analisar arquivos" to "analisar arquivos",
            "🧬 Apagar duplicados" to "apagar duplicados",
            "🗑️ Apagar temporários" to "apagar temporários",
            "🖼️ Fotos: Download → Pictures" to "mover fotos da pasta downloads para imagens",
            "🗜️ Compactar Downloads" to "compactar downloads",
        ).forEach { (rotulo, frase) ->
            OutlinedButton(onClick = { pedir(frase) }, Modifier.fillMaxWidth()) { Text(rotulo) }
        }
    }
}

/** Gerenciador de apps: backup, desinstalação em lote, atalho com outro nome e permissões. */
@Composable
fun Apps(modifier: Modifier) {
    val c = LocalContext.current
    val apps = remember { Sistema.apps(c).sortedBy { it.loadLabel(c.packageManager).toString().lowercase() } }
    val marcados = remember { mutableStateListOf<String>() }
    var busca by remember { mutableStateOf("") }
    var escolhido by remember { mutableStateOf<ResolveInfo?>(null) }
    var aviso by remember { mutableStateOf("") }
    fun nome(a: ResolveInfo) = a.loadLabel(c.packageManager).toString()

    Column(modifier.fillMaxWidth()) {
        OutlinedTextField(busca, { busca = it }, Modifier.fillMaxWidth(), placeholder = { Text("Buscar app") }, singleLine = true)
        if (aviso.isNotEmpty()) Text(aviso, color = Neon, fontSize = 13.sp)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(apps.filter { normalizar(nome(it)).contains(normalizar(busca)) }, key = { it.activityInfo.packageName }) { app ->
                val pacote = app.activityInfo.packageName
                Row(Modifier.fillMaxWidth().vidro(Violeta).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(pacote in marcados, { if (it) marcados.add(pacote) else marcados.remove(pacote) })
                    Text(nome(app), Modifier.weight(1f))
                    TextButton(onClick = { escolhido = app }) { Text("Opções") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = marcados.isNotEmpty(), modifier = Modifier.weight(1f), onClick = {
                if (!android.os.Environment.isExternalStorageManager()) aviso = "Libere o acesso a arquivos em ⚙."
                else {
                    val alvos = apps.filter { it.activityInfo.packageName in marcados }
                    aviso = "Copiando..."
                    thread { val ok = alvos.count { runCatching { Sistema.backup(c, it) }.isSuccess }; aviso = "Backup de $ok apps em Download/PsychoDuck." }
                }
            }) { Text("Backup") }
            // Cada desinstalação ainda pede a confirmação do próprio Android.
            OutlinedButton(enabled = marcados.isNotEmpty(), modifier = Modifier.weight(1f), onClick = {
                marcados.toList().forEach { c.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$it"))) }
                marcados.clear()
            }) { Text("Desinstalar (${marcados.size})") }
        }
    }

    escolhido?.let { app ->
        val pacote = app.activityInfo.packageName
        var novo by remember(pacote) { mutableStateOf(nome(app)) }
        val permissoes = remember(pacote) { runCatching { Sistema.permissoesSensiveis(c, pacote) }.getOrDefault(emptyList()) }
        AlertDialog(
            onDismissRequest = { escolhido = null },
            title = { Text(nome(app)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(novo, { novo = it }, label = { Text("Nome do atalho") }, singleLine = true)
                    TextButton(enabled = novo.isNotBlank(), onClick = {
                        aviso = if (Sistema.atalho(c, app, novo.trim())) "Confirme o atalho na tela inicial." else "Atalhos não suportados."
                        escolhido = null
                    }) { Text("Criar atalho com este nome") }
                    Text("Permissões sensíveis concedidas:", color = Neon)
                    Text(if (permissoes.isEmpty()) "nenhuma" else permissoes.joinToString("\n"), fontSize = 12.sp)
                    TextButton(onClick = {
                        c.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pacote")))
                    }) { Text("Parar, limpar dados ou ajustar (Android)") }
                }
            },
            confirmButton = { TextButton(onClick = { escolhido = null }) { Text("Fechar") } },
        )
    }
}
