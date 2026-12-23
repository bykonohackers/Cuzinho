package com.meu.assistente

import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.concurrent.thread

/** Seleção e avisos ficam aqui porque a barra de ações mora na doca de vidro. */
class SelecaoApps {
    val marcados = mutableStateListOf<String>()
    var aviso by mutableStateOf("")

    fun backup(c: android.content.Context) {
        if (!Environment.isExternalStorageManager()) { aviso = "Libere o acesso a arquivos nas configurações."; return }
        val alvos = Sistema.apps(c).filter { it.activityInfo.packageName in marcados }
        aviso = "Copiando..."
        thread { val ok = alvos.count { runCatching { Sistema.backup(c, it) }.isSuccess }; aviso = "Backup de $ok apps em Download/PsychoDuck." }
    }

    /** Cada desinstalação ainda pede a confirmação do próprio Android. */
    fun desinstalar(c: android.content.Context) {
        marcados.toList().forEach { c.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$it"))) }
        marcados.clear()
    }
}

@Composable
fun TelaApps(folga: PaddingValues, selecao: SelecaoApps) {
    val c = LocalContext.current
    val apps = remember { Sistema.apps(c).sortedBy { it.loadLabel(c.packageManager).toString().lowercase() } }
    var busca by remember { mutableStateOf("") }
    var escolhido by remember { mutableStateOf<ResolveInfo?>(null) }
    fun nome(a: ResolveInfo) = a.loadLabel(c.packageManager).toString()
    val visiveis = apps.filter { normalizar(nome(it)).contains(normalizar(busca)) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = folga, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SEUS APPS", style = titulo(40))
                Spacer(Modifier.width(12.dp))
                Pill("${visiveis.size}", fundo = Cor.Violeta.copy(0.25f), ponto = Cor.Neon)
            }
            Spacer(Modifier.height(10.dp))
            TextField(busca, { busca = it }, Modifier.fillMaxWidth().clip(CircleShape), singleLine = true,
                placeholder = { Text("Buscar app") },
                colors = TextFieldDefaults.colors(focusedContainerColor = Cor.Camada, unfocusedContainerColor = Cor.Camada,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
            if (selecao.aviso.isNotEmpty()) Pill(selecao.aviso, Modifier.padding(top = 8.dp), ponto = Cor.Neon)
        }
        items(visiveis, key = { it.activityInfo.packageName }) { app ->
            val pacote = app.activityInfo.packageName
            val marcado = pacote in selecao.marcados
            val icone = remember(pacote) {
                val d = app.loadIcon(c.packageManager)
                android.graphics.Bitmap.createBitmap(128, 128, android.graphics.Bitmap.Config.ARGB_8888).also {
                    d.setBounds(0, 0, 128, 128); d.draw(android.graphics.Canvas(it))
                }.asImageBitmap()
            }
            fun alternar() { if (marcado) selecao.marcados.remove(pacote) else selecao.marcados.add(pacote) }
            val forma = RoundedCornerShape(26.dp)
            Row(
                Modifier.fillMaxWidth().clip(forma).background(if (marcado) Cor.Violeta.copy(0.22f) else Cor.Superficie)
                    .border(1.dp, if (marcado) Cor.Lilas else Color.White.copy(0.06f), forma)
                    .clickable { alternar() }.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(icone, null, Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(nome(app), fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Pill("Opções", fundo = Color.White.copy(0.10f), cor = Cor.Lilas, aoTocar = { escolhido = app })
                }
                Checkbox(marcado, { alternar() }, colors = CheckboxDefaults.colors(checkedColor = Cor.Neon, checkmarkColor = Cor.Fundo))
            }
        }
    }
    escolhido?.let { Opcoes(it, nome(it), selecao) { escolhido = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Opcoes(app: ResolveInfo, nome: String, selecao: SelecaoApps, fechar: () -> Unit) {
    val c = LocalContext.current
    val pacote = app.activityInfo.packageName
    var novo by remember(pacote) { mutableStateOf(nome) }
    val permissoes = remember(pacote) { runCatching { Sistema.permissoesSensiveis(c, pacote) }.getOrDefault(emptyList()) }
    ModalBottomSheet(onDismissRequest = fechar, containerColor = Cor.Superficie) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(nome.uppercase(), style = titulo(32))
            OutlinedTextField(novo, { novo = it }, Modifier.fillMaxWidth(), label = { Text("Nome do atalho") },
                singleLine = true, shape = CircleShape)
            BotaoVibrante("CRIAR ATALHO", Modifier.fillMaxWidth(), ativo = novo.isNotBlank()) {
                selecao.aviso = if (Sistema.atalho(c, app, novo.trim())) "Confirme o atalho na tela inicial." else "Atalhos não suportados."
                fechar()
            }
            Text("Permissões sensíveis", style = titulo(18, Cor.Lilas))
            Text(if (permissoes.isEmpty()) "nenhuma concedida" else permissoes.joinToString("  •  "), color = Cor.Suave, fontSize = 13.sp)
            Pill("Parar, limpar dados ou ajustar (Android)", aoTocar = {
                c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pacote")))
            })
        }
    }
}
