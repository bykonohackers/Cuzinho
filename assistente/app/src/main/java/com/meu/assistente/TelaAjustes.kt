package com.meu.assistente

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ações que dependem da Activity. */
class AcoesAjustes(
    val modelo: (Modelo) -> Unit,
    val arquivos: () -> Unit,
    val microfone: () -> Unit,
    val bolha: () -> Unit,
    val acessibilidade: () -> Unit,
    val detalhes: () -> Unit,
    val desligar: () -> Unit,
)

@Composable
fun TelaAjustes(acoes: AcoesAjustes, fechar: () -> Unit) {
    val c = LocalContext.current
    val cfg = remember { Config(c) }
    var voz by remember { mutableStateOf(cfg.voz) }
    var continua by remember { mutableStateOf(cfg.continua) }
    var python by remember { mutableStateOf(cfg.python) }
    var url by remember { mutableStateOf(cfg.urlLocal) }
    var modelo by remember { mutableStateOf(cfg.modeloLocal) }
    val escolhido = remember { c.getSharedPreferences("psycho", 0).getString("modelo", Modelo.LEVE.name) }
    val urlValida = url.isBlank() || RedeLocal.enderecoDaRede(url.trim())

    Column(Modifier.fillMaxSize().background(Cor.Fundo).halo(Cor.Violeta, 1f, 0f, 0.6f, 0.3f)
        .systemBarsPadding().imePadding().padding(horizontal = 16.dp)) {
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BotaoIcone(R.drawable.ic_voltar, "Voltar", aoTocar = fechar)
            Spacer(Modifier.width(14.dp))
            Text("CONFIGURAÇÕES", style = titulo(30))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Secao("VOZ & IA", "fala", Cor.Neon) {
                Chave("Responder com voz", "respostas faladas", voz) { voz = it; cfg.voz = it }
                Chave("Escuta contínua (olá psycho)", "microfone sempre ligado", continua) {
                    continua = it; cfg.continua = it; PsychoService.ativo?.atualizarEscuta()
                }
                Chave("Linguagem: MicroPython", if (python) "gerando MicroPython" else "gerando C++", python) { python = it; cfg.python = it }
            }
            Secao("IA LOCAL & REDE", "opcional", Cor.Lilas) {
                Text("Ollama na rede (opcional)", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), placeholder = { Text("http://192.168.0.10:11434") },
                    isError = !urlValida, singleLine = true, shape = CircleShape)
                if (!urlValida) Text("Só endereços da sua rede local.", color = Cor.Perigo, fontSize = 12.sp)
                if (url.isNotBlank()) OutlinedTextField(modelo, { modelo = it }, Modifier.fillMaxWidth(),
                    label = { Text("Modelo no Ollama") }, singleLine = true, shape = CircleShape)
                Spacer(Modifier.height(14.dp))
                Text("Modelo de IA no celular (opcional)", fontWeight = FontWeight.SemiBold)
                Modelo.values().forEach { m ->
                    Item(m.titulo, if (m == Modelo.LEVE) "conversa geral" else "melhor em código",
                        if (m.name == escolhido) "selecionado" else "usar", m.name == escolhido) { acoes.modelo(m) }
                }
            }
            Secao("PERMISSÕES", "Android", Cor.Alerta) {
                Item("Acesso a todos os arquivos", "limpeza e backup", "abrir", aoTocar = acoes.arquivos)
                Item("Microfone e contatos", "voz e mensagens", "pedir", aoTocar = acoes.microfone)
                Item("Bolha sobre outros apps", "pato flutuante", "abrir", aoTocar = acoes.bolha)
                Item("Acessibilidade", "print e leitura de tela", "abrir", aoTocar = acoes.acessibilidade)
                Item("Detalhes do app", "ajustes do Android", "abrir", aoTocar = acoes.detalhes)
            }
            Pill("Desligar o Psycho", Modifier.align(Alignment.CenterHorizontally), fundo = Cor.Perigo.copy(0.18f),
                cor = Cor.Perigo, aoTocar = acoes.desligar)
            Spacer(Modifier.height(4.dp))
        }
        BotaoVibrante("SALVAR", Modifier.fillMaxWidth().padding(vertical = 4.dp), ativo = urlValida) {
            cfg.urlLocal = url; cfg.modeloLocal = modelo; fechar()
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Secao(nome: String, selo: String, cor: Color, conteudo: @Composable ColumnScope.() -> Unit) =
    Bloco(Modifier.fillMaxWidth(), brilho = cor) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(nome, style = titulo(22), modifier = Modifier.weight(1f))
            Pill(selo, ponto = cor)
        }
        Spacer(Modifier.height(12.dp))
        conteudo()
    }

@Composable
private fun Chave(nome: String, detalhe: String, valor: Boolean, mudar: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(nome, fontWeight = FontWeight.SemiBold)
            Text(detalhe, color = Cor.Suave, fontSize = 12.sp)
        }
        Switch(valor, mudar, colors = SwitchDefaults.colors(checkedTrackColor = Cor.Neon, checkedThumbColor = Cor.Fundo))
    }

@Composable
private fun Item(nome: String, detalhe: String, selo: String, destaque: Boolean = false, aoTocar: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(24.dp))
        .background(if (destaque) Cor.Violeta.copy(0.22f) else Cor.Camada).clickable(onClick = aoTocar)
        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(nome, fontWeight = FontWeight.SemiBold)
            Text(detalhe, color = Cor.Suave, fontSize = 12.sp)
        }
        Pill(selo, fundo = if (destaque) Cor.Neon else Color.White.copy(0.10f), cor = if (destaque) Cor.Fundo else Cor.Texto)
    }
