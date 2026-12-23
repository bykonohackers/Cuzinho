package com.meu.assistente

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Fundo = Color(0xFF0D0D0F)
private val Cartao = Color(0xFF121214)
private val Verde = Color(0xFF39FF14)
private val Roxo = Color(0xFFA855F7)
private val Ambar = Color(0xFFFFB300)
private val Vermelho = Color(0xFFFF4D4D)

class MainActivity : ComponentActivity() {
    private var aba by mutableStateOf("inicio")
    private var abrirAjustes by mutableStateOf(false)

    private fun lerAba(i: Intent) {
        when (val pedida = i.getStringExtra("aba")) { "ajustes" -> abrirAjustes = true; "apps" -> aba = pedida }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); lerAba(intent) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = 0xFF0D0D0F.toInt()
        window.navigationBarColor = 0xFF0D0D0F.toInt()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Verde, onPrimary = Fundo, background = Fundo,
                surface = Cartao, surfaceContainerHigh = Cartao, error = Vermelho)) {
                Surface(Modifier.fillMaxSize(), color = Fundo) { Tela() }
            }
        }
        if (PsychoService.ativo == null && temMicrofone()) ligar()
        lerAba(intent)
    }

    private fun temMicrofone() = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    private fun ligar() = startForegroundService(Intent(this, PsychoService::class.java))
    private fun pedirPermissoes() = requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO,
        Manifest.permission.READ_CONTACTS, Manifest.permission.POST_NOTIFICATIONS), 1)

    override fun onRequestPermissionsResult(code: Int, p: Array<String>, r: IntArray) {
        super.onRequestPermissionsResult(code, p, r)
        if (temMicrofone()) ligar()
    }

    private fun comServico(acao: (PsychoService) -> Unit) {
        if (!temMicrofone()) return pedirPermissoes()
        PsychoService.ativo?.let { return acao(it) }
        ligar()
        window.decorView.postDelayed({ PsychoService.ativo?.let(acao) }, 800)
    }

    /** Código de placa funciona mesmo sem microfone; o resto passa pelo serviço. */
    private fun enviar(frase: String) {
        val cfg = Config(this)
        val local = if (interpretar(frase) == null) Gerador.gerar(frase, cfg.placa, cfg.python) else null
        if (local != null) {
            Chat.mensagens.add(Msg(true, frase))
            Chat.mensagens.add(Msg(false, local.texto, local.codigo))
        } else comServico { it.pedido(frase) }
    }

    @Composable
    private fun Tela() {
        val cfg = remember { Config(this) }
        var placa by remember { mutableStateOf(cfg.placa) }
        var menu by remember { mutableStateOf(false) }
        var texto by remember { mutableStateOf("") }
        val lista = rememberLazyListState()
        LaunchedEffect(Chat.mensagens.size) {
            if (Chat.mensagens.isNotEmpty()) lista.animateScrollToItem(Chat.mensagens.size - 1)
        }

        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("PSYCHODUCK AI", color = Verde, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text(Chat.estado, color = if (Chat.estado == "Standby") Color.Gray else Ambar, fontSize = 13.sp)
                }
                Box {
                    OutlinedButton(onClick = { menu = true }) { Text(placa.nome) }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        Placa.values().forEach { p ->
                            DropdownMenuItem(text = { Text(p.nome) }, onClick = { placa = p; cfg.placa = p; menu = false })
                        }
                    }
                }
                TextButton(onClick = { abrirAjustes = true }) { Text("⚙", fontSize = 22.sp) }
            }
            Abas(aba) { aba = it }
            if (aba == "painel") Painel(Modifier.weight(1f), { frase -> aba = "inicio"; comServico { it.pedido(frase) } })
            else if (aba == "apps") Apps(Modifier.weight(1f))
            else {
            Indicador(Chat.estado != "Standby")

            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = lista, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (Chat.mensagens.isEmpty()) item {
                    Text("Diga \"olá psycho\" ou escreva:\n• piscar led no pino 2\n• limpe o cache do sistema\n• abra o WhatsApp e tire um print\n• apague arquivos temporários maiores que 100 MB\n• ler sensor dht22 no pino 4\n" +
                        "• acionar relé com botão\n• servidor web wifi no esp32\n• pwm motor no pino 5\n" +
                        "• resistor para led de 5v\n• erro ao gravar\n• abre o WhatsApp", color = Color.Gray)
                }
                items(Chat.mensagens) { Balao(it) }
            }
            Chat.pendente?.let {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { PsychoService.ativo?.responder(true) }, Modifier.weight(1f)) { Text("Sim") }
                    OutlinedButton(onClick = { PsychoService.ativo?.responder(false) }, Modifier.weight(1f)) { Text("Não") }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(texto, { texto = it }, Modifier.weight(1f), placeholder = { Text("Pedido") }, maxLines = 3)
                Spacer(Modifier.width(6.dp))
                FilledTonalButton(onClick = { comServico { it.atender() } }, contentPadding = PaddingValues(12.dp)) { Text("🎤") }
                Spacer(Modifier.width(6.dp))
                Button(onClick = { if (texto.isNotBlank()) { enviar(texto.trim()); texto = "" } },
                    contentPadding = PaddingValues(14.dp)) { Text("➤") }
            }
            }
        }
        if (abrirAjustes) Ajustes(cfg) { abrirAjustes = false }
    }

    /** Onda sonora em roxo e verde; a altura segue o volume do microfone. */
    @Composable
    private fun Indicador(ativo: Boolean) {
        val fase by rememberInfiniteTransition(label = "onda").animateFloat(
            0f, 6.283f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "fase")
        val pincel = Brush.horizontalGradient(listOf(Roxo, Verde, Roxo))
        Canvas(Modifier.fillMaxWidth().height(40.dp).padding(vertical = 4.dp)) {
            val n = 36
            val passo = size.width / n
            val forca = 0.35f + Chat.volume * 0.65f
            for (i in 0 until n) {
                val forma = 1f - kotlin.math.abs(i - n / 2) / (n / 2f + 1)
                val h = if (ativo) 4f + size.height * forma * forca * (0.6f + 0.4f * kotlin.math.sin(fase + i * 0.7f)) else 3f
                drawRect(pincel, topLeft = Offset(i * passo, (size.height - h) / 2), size = Size(passo * 0.5f, h),
                    alpha = if (ativo) 1f else 0.3f)
            }
        }
    }

    @Composable
    private fun Balao(m: Msg) {
        val forma = RoundedCornerShape(12.dp)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (m.meu) Alignment.End else Alignment.Start) {
            Column(Modifier.background(if (m.meu) Roxo.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f), forma).border(1.dp, (if (m.meu) Roxo else Verde).copy(alpha = 0.45f), forma).padding(12.dp)) {
                val alerta = m.texto.startsWith("Conflito") || "Escolha outro pino" in m.texto
                SelectionContainer { Text(m.texto, color = if (alerta) Ambar else Color(0xFFE8FFF3)) }
                m.codigo?.let { codigo ->
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().background(Fundo, forma).horizontalScroll(rememberScrollState()).padding(10.dp)) {
                        SelectionContainer { Text(codigo, color = Verde, fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                    }
                    TextButton(onClick = {
                        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("codigo", codigo))
                    }) { Text("Copiar código") }
                }
            }
        }
    }

    @Composable
    private fun Ajustes(cfg: Config, fechar: () -> Unit) {
        var voz by remember { mutableStateOf(cfg.voz) }
        var continua by remember { mutableStateOf(cfg.continua) }
        var python by remember { mutableStateOf(cfg.python) }
        var url by remember { mutableStateOf(cfg.urlLocal) }
        var modelo by remember { mutableStateOf(cfg.modeloLocal) }
        val urlValida = url.isBlank() || RedeLocal.enderecoDaRede(url.trim())
        val pacote = Uri.parse("package:$packageName")

        @Composable
        fun chave(rotulo: String, valor: Boolean, mudar: (Boolean) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
            Text(rotulo, Modifier.weight(1f))
            Switch(valor, mudar)
        }

        AlertDialog(
            onDismissRequest = fechar,
            title = { Text("Configurações") },
            confirmButton = {
                Button(enabled = urlValida, onClick = {
                    cfg.urlLocal = url; cfg.modeloLocal = modelo; fechar()
                }) { Text("Salvar") }
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    chave("Responder com voz", voz) { voz = it; cfg.voz = it }
                    chave("Escuta contínua (olá psycho)", continua) { continua = it; cfg.continua = it; PsychoService.ativo?.atualizarEscuta() }
                    chave(if (python) "Linguagem: MicroPython" else "Linguagem: C++", python) { python = it; cfg.python = it }
                    OutlinedTextField(url, { url = it }, label = { Text("Ollama na rede (opcional)") },
                        placeholder = { Text("http://192.168.0.10:11434") }, isError = !urlValida, singleLine = true)
                    if (!urlValida) Text("Só endereços da sua rede local.", color = Vermelho)
                    if (url.isNotBlank()) OutlinedTextField(modelo, { modelo = it }, label = { Text("Modelo no Ollama") }, singleLine = true)
                    Text("Modelo de IA no celular (opcional)", color = Verde, modifier = Modifier.padding(top = 12.dp))
                    Modelo.values().forEach { m ->
                        TextButton(onClick = {
                            comServico { s -> Chat.mensagens.add(Msg(false, s.cerebro.escolher(m))) }; fechar()
                        }) { Text(m.titulo) }
                    }
                    Text("Permissões", color = Verde)
                    TextButton(onClick = {
                        startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pacote))
                    }) { Text("Acesso a todos os arquivos") }
                    TextButton(onClick = { pedirPermissoes() }) { Text("Microfone e contatos") }
                    TextButton(onClick = {
                        stopService(Intent(this@MainActivity, PsychoService::class.java))
                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote))
                        fechar()
                    }) { Text("Bolha sobre outros apps") }
                    TextButton(onClick = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Acessibilidade") }
                    TextButton(onClick = { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote)) }) { Text("Detalhes do app") }
                    TextButton(onClick = { stopService(Intent(this@MainActivity, PsychoService::class.java)); Chat.estado = "Standby"; fechar() }) {
                        Text("Desligar o Psycho", color = Vermelho)
                    }
                }
            },
        )
    }
}
