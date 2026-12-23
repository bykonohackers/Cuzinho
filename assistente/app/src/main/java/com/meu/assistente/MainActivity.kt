package com.meu.assistente

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

class MainActivity : ComponentActivity() {
    private var aba by mutableStateOf("inicio")
    private var ajustes by mutableStateOf(false)

    private fun lerAba(i: Intent) {
        when (val pedida = i.getStringExtra("aba")) { "ajustes" -> ajustes = true; "apps" -> aba = pedida }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); lerAba(intent) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val barra = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(barra, barra)
        setContent { PsychoTema { Surface(Modifier.fillMaxSize(), color = Cor.Fundo) { App() } } }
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
    private fun App() {
        val haze = remember { HazeState() }
        val selecao = remember { SelecaoApps() }
        var texto by remember { mutableStateOf("") }
        var doca by remember { mutableStateOf(0) }
        val folga = PaddingValues(16.dp, 8.dp, 16.dp, with(LocalDensity.current) { doca.toDp() } + 12.dp)

        Box(Modifier.fillMaxSize()) {
            // Tudo o que está aqui passa por trás da doca e aparece desfocado.
            Column(Modifier.fillMaxSize().hazeSource(haze).background(Cor.Fundo)
                .halo(Cor.Violeta, 0f, 0f, 0.55f, 0.28f).halo(Cor.Lima, 1f, 0.75f, 0.5f, 0.10f)
                .statusBarsPadding()) {
                Topo()
                when (aba) {
                    "painel" -> TelaPainel(folga) { frase -> aba = "inicio"; comServico { it.pedido(frase) } }
                    "apps" -> TelaApps(folga, selecao)
                    else -> TelaAssistente(folga) { enviar(it) }
                }
            }

            // Doca de vidro fosco: ações da aba + navegação.
            val forma = RoundedCornerShape(32.dp)
            Column(
                Modifier.align(Alignment.BottomCenter).onSizeChanged { doca = it.height }
                    .navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 8.dp)
                    .clip(forma)
                    .hazeEffect(haze, HazeStyle(backgroundColor = Cor.Fundo, tint = HazeTint(Cor.Superficie.copy(0.68f)), blurRadius = 28.dp))
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(0.22f), Color.White.copy(0.04f))), forma)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (aba == "inicio") {
                    Chat.pendente?.let {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotaoVibrante("SIM", Modifier.weight(1f)) { PsychoService.ativo?.responder(true) }
                            BotaoVibrante("NÃO", Modifier.weight(1f), Cor.Psicodelico, Color.White) { PsychoService.ativo?.responder(false) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(texto, { texto = it }, Modifier.weight(1f).clip(RoundedCornerShape(24.dp)), maxLines = 3,
                            placeholder = { Text("Pedido") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(0.08f), unfocusedContainerColor = Color.White.copy(0.08f),
                                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
                        BotaoIcone(R.drawable.ic_mic, "Falar", tinta = if (Chat.estado == "Standby") Cor.Lilas else Cor.Neon) {
                            comServico { it.atender() }
                        }
                        BotaoIcone(R.drawable.ic_enviar, "Enviar", pincel = Cor.Acido, tinta = Cor.Fundo) {
                            if (texto.isNotBlank()) { enviar(texto.trim()); texto = "" }
                        }
                    }
                }
                if (aba == "apps") {
                    val c = LocalContext.current
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotaoVibrante("BACKUP", Modifier.weight(1f), Cor.Psicodelico, Color.White, selecao.marcados.isNotEmpty()) { selecao.backup(c) }
                        BotaoVibrante("DESINSTALAR (${selecao.marcados.size})", Modifier.weight(1.4f), ativo = selecao.marcados.isNotEmpty()) { selecao.desinstalar(c) }
                    }
                }
                // A navegação some com o teclado aberto para sobrar espaço.
                if (!tecladoAberto()) Navegacao()
            }

            if (ajustes) {
                BackHandler { ajustes = false }
                Surface(Modifier.fillMaxSize(), color = Cor.Fundo) { TelaAjustes(acoesAjustes()) { ajustes = false } }
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun tecladoAberto() = WindowInsets.isImeVisible

    @Composable
    private fun Topo() {
        val cfg = remember { Config(this) }
        var placa by remember { mutableStateOf(cfg.placa) }
        var menu by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PSYCHODUCK AI", style = titulo(26), maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Pill(Chat.estado, ponto = if (Chat.estado == "Standby") Cor.Lilas else Cor.Neon)
            }
            Box {
                Pill(placa.nome, fundo = Cor.Neon.copy(0.16f), cor = Cor.Neon, aoTocar = { menu = true })
                DropdownMenu(menu, onDismissRequest = { menu = false }, shape = RoundedCornerShape(24.dp)) {
                    Placa.values().forEach { p ->
                        DropdownMenuItem(text = { Text(p.nome) }, onClick = { placa = p; cfg.placa = p; menu = false })
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            BotaoIcone(R.drawable.ic_ajustes, "Configurações") { ajustes = true }
        }
    }

    @Composable
    private fun Navegacao() {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(Triple("inicio", "Assistente", R.drawable.ic_chat), Triple("painel", "Painel", R.drawable.ic_painel),
                Triple("apps", "Apps", R.drawable.ic_apps)).forEach { (id, nome, icone) ->
                val atual = aba == id
                Row(
                    Modifier.weight(if (atual) 1.4f else 1f).height(48.dp).clip(CircleShape)
                        .background(if (atual) Cor.Psicodelico else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                        .clickable { aba = id },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(icone), null, Modifier.size(20.dp), tint = if (atual) Color.White else Cor.Suave)
                    Spacer(Modifier.width(6.dp))
                    Text(nome, color = if (atual) Color.White else Cor.Suave, fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }

    private fun acoesAjustes(): AcoesAjustes {
        val pacote = Uri.parse("package:$packageName")
        val desligarServico = { stopService(Intent(this, PsychoService::class.java)); Chat.estado = "Standby" }
        return AcoesAjustes(
            modelo = { m -> comServico { s -> Chat.mensagens.add(Msg(false, s.cerebro.escolher(m))) }; ajustes = false; aba = "inicio" },
            arquivos = { startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pacote)) },
            microfone = { pedirPermissoes() },
            bolha = {
                desligarServico()
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote))
                ajustes = false
            },
            acessibilidade = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            detalhes = { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote)) },
            desligar = { desligarServico(); ajustes = false },
        )
    }
}
