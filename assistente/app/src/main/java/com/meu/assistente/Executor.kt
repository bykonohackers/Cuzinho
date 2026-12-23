package com.meu.assistente

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.SearchManager
import android.media.MediaScannerConnection
import android.os.Environment
import android.os.storage.StorageManager
import java.io.File
import android.provider.AlarmClock
import android.provider.MediaStore
import android.view.KeyEvent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Settings
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

/** Faz o que foi pedido. "confirmar" só executa a ação depois de um "sim". */
class Executor(
    private val c: Context,
    private val dizer: (String) -> Unit,
    private val confirmar: (String, () -> Unit) -> Unit,
    private val bolha: Bolha,
    private val perguntarIA: (String) -> Unit,
) {
    private val principal = Handler(Looper.getMainLooper())

    fun executar(frase: String) {
        separar(frase).forEachIndexed { i, parte ->
            principal.postDelayed({
                val cmd = interpretar(parte)
                if (cmd == null) perguntarIA(parte)
                else runCatching { fazer(cmd) }.onFailure { dizer("Não consegui fazer isso.") }
            }, i * 2500L)
        }
    }

    private fun abrirTela(i: Intent) = c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    private fun tela(): TelaService? = TelaService.ativo.also {
        if (it == null) dizer("Ative a acessibilidade do Psycho no aplicativo.")
    }

    private fun nome(a: ResolveInfo) = a.loadLabel(c.packageManager).toString()

    private fun comApp(alvo: String, acao: (ResolveInfo) -> Unit) {
        val apps = c.packageManager
            .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .distinctBy { it.activityInfo.packageName }
        val achados = procurar(alvo, apps, ::nome)
        when (achados.size) {
            0 -> dizer("Não achei o aplicativo $alvo.")
            1 -> acao(achados[0])
            else -> dizer("Achei vários: ${achados.joinToString { nome(it) }}. Diga o nome completo.")
        }
    }

    private fun comContato(alvo: String, acao: (String, String) -> Unit) {
        if (c.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED)
            return dizer("Preciso da permissão de contatos.")
        val contatos = mutableListOf<Pair<String, String>>()
        c.contentResolver.query(Phone.CONTENT_URI, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use {
            while (it.moveToNext()) {
                val bruto = it.getString(1) ?: continue
                var numero = bruto.filter(Char::isDigit).trimStart('0')
                if (!bruto.trim().startsWith("+") && numero.length in 10..11) numero = "55$numero"
                contatos.add((it.getString(0) ?: continue) to numero)
            }
        }
        val achados = procurar(alvo, contatos.distinctBy { it.second }) { it.first }
        when {
            achados.isEmpty() -> dizer("Não achei o contato $alvo.")
            achados.size > 1 -> dizer("Há mais de um número: ${achados.joinToString { "${it.first}, final ${it.second.takeLast(4)}" }}. Diga o nome completo.")
            else -> acao(achados[0].first, achados[0].second)
        }
    }

    private fun fazer(cmd: Comando) {
        when (cmd.acao) {
            Acao.LIMPAR_CACHE -> if (temArquivos()) {
                dizer("O Android vai pedir sua confirmação para limpar o cache dos apps.")
                runCatching { abrirTela(Intent(StorageManager.ACTION_CLEAR_APP_CACHE)) }
                    .onFailure { abrirTela(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
            }
            Acao.RAM -> dizer("O Android atual não deixa um app fechar os outros. A memória está com ${Sistema.estado(c).ramTexto}.")
            Acao.STATUS -> Sistema.estado(c).let {
                dizer("Memória: ${it.ramTexto}. Armazenamento: ${it.discoTexto}. Bateria ${it.bateria} por cento, ${it.temperatura} graus, saúde ${it.saude}.")
            }
            Acao.MOVER_FOTOS -> if (temArquivos()) confirmar("Mover as fotos de Download para Pictures?") {
                emSegundoPlano {
                    val feitos = Arquivos.moverImagens(pasta(Environment.DIRECTORY_DOWNLOADS), pasta(Environment.DIRECTORY_PICTURES))
                    atualizarGaleria(feitos.flatMap { listOf(it.first, it.second) })
                    "Movi ${feitos.size} fotos."
                }
            }
            Acao.APAGAR_TEMP -> if (temArquivos()) comLista("Procurando temporários.") {
                Arquivos.temporarios(raiz, cmd.alvo.toLong() * 1024 * 1024)
            }
            Acao.DUPLICADOS -> if (temArquivos()) comLista("Procurando duplicados.") { Arquivos.duplicados(Arquivos.listar(raiz).toList()) }
            Acao.ANALISAR_ARQUIVOS -> if (temArquivos()) {
                dizer("Analisando os arquivos.")
                emSegundoPlano {
                    val a = Arquivos.analisar(raiz)
                    fun resumo(l: List<File>) = "${l.size} (${Arquivos.tamanho(l.sumOf { it.length() })})"
                    "Duplicados: ${resumo(a.duplicados)}. Temporários: ${resumo(a.temporarios)}. " +
                        "Mídia e arquivos acima de 100 MB: ${resumo(a.grandes)}. Downloads com mais de 90 dias: ${resumo(a.antigos)}. " +
                        "Pastas vazias: ${a.pastasVazias.size}." +
                        if (a.duplicados.isNotEmpty()) " Para apagar as cópias, diga: apagar duplicados." else ""
                }
            }
            Acao.COMPACTAR -> if (temArquivos()) emSegundoPlano {
                val n = Arquivos.compactar(pasta(Environment.DIRECTORY_DOWNLOADS), File(pasta(Environment.DIRECTORY_DOCUMENTS), "downloads.zip"))
                if (n == 0) "Não há o que compactar." else "Compactei $n arquivos em Documentos. Os originais continuam lá."
            }
            Acao.BACKUP -> if (temArquivos()) comApp(cmd.alvo) { app ->
                emSegundoPlano {
                    val n = Sistema.backup(c, app)
                    "Backup de ${nome(app)} salvo em Download, pasta PsychoDuck ($n arquivo)."
                }
            }
            Acao.ATALHO -> comApp(cmd.alvo) {
                val novo = cmd.texto.replaceFirstChar(Char::uppercase)
                dizer(if (Sistema.atalho(c, it, novo)) "Confirme o atalho $novo na tela inicial. O app original mantém o nome."
                    else "Sua tela inicial não aceita atalhos.")
            }
            Acao.TIMER -> {
                val fator = when { cmd.texto.startsWith("hora") -> 3600; cmd.texto.startsWith("minuto") -> 60; else -> 1 }
                abrirTela(Intent(AlarmClock.ACTION_SET_TIMER)
                    .putExtra(AlarmClock.EXTRA_LENGTH, cmd.alvo.toInt() * fator)
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true))
                dizer("Temporizador de ${cmd.alvo} ${cmd.texto}.")
            }
            Acao.ALARME -> {
                abrirTela(Intent(AlarmClock.ACTION_SET_ALARM)
                    .putExtra(AlarmClock.EXTRA_HOUR, cmd.alvo.toInt())
                    .putExtra(AlarmClock.EXTRA_MINUTES, cmd.texto.toInt())
                    .putExtra(AlarmClock.EXTRA_SKIP_UI, true))
                dizer("Pedi o alarme para ${cmd.alvo} e ${cmd.texto}.")
            }
            Acao.MUSICA -> abrirTela(Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).putExtra(SearchManager.QUERY, cmd.alvo))
            Acao.PAUSAR, Acao.PROXIMA -> {
                val tecla = if (cmd.acao == Acao.PAUSAR) KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE else KeyEvent.KEYCODE_MEDIA_NEXT
                val audio = c.getSystemService(AudioManager::class.java)
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, tecla))
                audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, tecla))
            }
            Acao.DATA -> dizer("Hoje é " + SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", Locale("pt", "BR")).format(Date()))
            Acao.ABRIR -> comApp(cmd.alvo) {
                dizer("Abrindo ${nome(it)}.")
                abrirTela(c.packageManager.getLaunchIntentForPackage(it.activityInfo.packageName)!!)
            }
            Acao.APAGAR -> comApp(cmd.alvo) {
                if (it.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0)
                    dizer("${nome(it)} veio com o celular e não dá para apagar.")
                else confirmar("Apagar ${nome(it)}?") {
                    abrirTela(Intent(Intent.ACTION_DELETE, Uri.parse("package:${it.activityInfo.packageName}")))
                }
            }
            Acao.LIMPAR -> comApp(cmd.alvo) {
                dizer("Abri os detalhes de ${nome(it)}. Toque em limpar dados.")
                abrirTela(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${it.activityInfo.packageName}")))
            }
            Acao.MENSAGEM -> comContato(cmd.alvo) { quem, numero ->
                confirmar("Enviar para $quem, final ${numero.takeLast(4)}: ${cmd.texto}?") { enviar(numero, cmd.texto) }
            }
            Acao.LIGAR -> comContato(cmd.alvo) { quem, numero ->
                dizer("Toque em ligar para chamar $quem.")
                abrirTela(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+$numero")))
            }
            Acao.PESQUISAR -> abrirTela(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(cmd.alvo))))
            Acao.LER_TELA -> tela()?.let { dizer(it.textoDaTela().ifEmpty { "Não achei texto na tela." }) }
            Acao.CAPTURAR -> tela()?.let { t ->
                bolha.esconder(true)
                principal.postDelayed({
                    t.capturar { uri ->
                        bolha.esconder(false)
                        if (uri == null) dizer("Não consegui capturar a tela.") else bolha.previa(uri)
                    }
                }, 500)
            }
            Acao.ANALISAR_SITE -> tela()?.let { t ->
                val endereco = t.enderecoDoSite()
                if (endereco == null || !endereco.contains('.') || endereco.contains(' '))
                    dizer("Abra o site no navegador, deixe o endereço visível e peça de novo.")
                else analisar(endereco)
            }
            Acao.HORA -> dizer("São " + SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date()))
            Acao.BATERIA -> {
                val i = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))!!
                val pct = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                dizer("A bateria está em $pct por cento.")
            }
            Acao.LANTERNA_ON, Acao.LANTERNA_OFF -> {
                val camera = c.getSystemService(CameraManager::class.java)
                val id = camera.cameraIdList.first {
                    camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
                camera.setTorchMode(id, cmd.acao == Acao.LANTERNA_ON)
                dizer("Pronto.")
            }
            Acao.VOLTAR -> tela()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK).let {}
            Acao.INICIO -> tela()?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME).let {}
            Acao.VOLUME_MAIS, Acao.VOLUME_MENOS -> c.getSystemService(AudioManager::class.java).adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                if (cmd.acao == Acao.VOLUME_MAIS) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI,
            )
        }
    }

    private val raiz: File get() = Environment.getExternalStorageDirectory()
    private fun pasta(tipo: String) = Environment.getExternalStoragePublicDirectory(tipo)

    private fun temArquivos(): Boolean {
        if (Environment.isExternalStorageManager()) return true
        dizer("Libere o acesso a todos os arquivos para o PsychoDuck e peça de novo.")
        abrirTela(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${c.packageName}")))
        return false
    }

    private fun emSegundoPlano(tarefa: () -> String) = thread {
        val texto = runCatching(tarefa).getOrDefault("Não consegui concluir a operação.")
        principal.post { dizer(texto) }
    }

    private fun atualizarGaleria(arquivos: List<File>) =
        MediaScannerConnection.scanFile(c, arquivos.map { it.path }.toTypedArray(), null, null)

    /** Mostra o que achou e só apaga depois do "sim". */
    private fun comLista(aviso: String, buscar: () -> List<File>) {
        dizer(aviso)
        thread {
            val lista = runCatching(buscar).getOrDefault(emptyList())
            principal.post {
                if (lista.isEmpty()) return@post dizer("Não encontrei nenhum.")
                val total = Arquivos.tamanho(lista.sumOf { it.length() })
                val exemplos = lista.take(4).joinToString { it.name }
                confirmar("Apagar para sempre ${lista.size} arquivos, $total? Exemplos: $exemplos.") {
                    emSegundoPlano {
                        val apagados = lista.count { it.delete() }
                        atualizarGaleria(lista)
                        "Apaguei $apagados arquivos."
                    }
                }
            }
        }
    }

    private fun enviar(numero: String, texto: String) {
        val pacote = listOf("com.whatsapp", "com.whatsapp.w4b")
            .firstOrNull { c.packageManager.getLaunchIntentForPackage(it) != null }
            ?: return dizer("O WhatsApp não está instalado.")
        abrirTela(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$numero?text=${Uri.encode(texto)}")).setPackage(pacote))
        fun tentar(vezes: Int) {
            principal.postDelayed({
                when {
                    TelaService.ativo?.tocarEnviarWhatsApp() == true -> dizer("Mensagem enviada.")
                    vezes > 0 -> tentar(vezes - 1)
                    else -> dizer("A mensagem está escrita. Toque em enviar.")
                }
            }, 800)
        }
        tentar(8)
    }

    /** Baixa o HTML público do endereço aberto e resume o que há no código. */
    private fun analisar(endereco: String) {
        val url = if (endereco.startsWith("http")) endereco else "https://$endereco"
        dizer("Analisando o site.")
        thread {
            val resumo = runCatching {
                val con = URL(url).openConnection() as HttpURLConnection
                con.connectTimeout = 10000
                con.readTimeout = 10000
                val html = con.inputStream.bufferedReader().use { r ->
                    val buf = CharArray(500_000)
                    var n = 0
                    while (n < buf.size) { val l = r.read(buf, n, buf.size - n); if (l < 0) break; n += l }
                    String(buf, 0, n)
                }
                fun contar(p: String) = Regex(p, RegexOption.IGNORE_CASE).findAll(html).count()
                val titulo = Regex("<title[^>]*>([^<]*)", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)?.trim().orEmpty()
                val redireciona = Regex("http-equiv=[\"']?refresh", RegexOption.IGNORE_CASE).containsMatchIn(html)
                "Título: ${titulo.ifEmpty { "sem título" }}. " +
                    "${if (con.url.protocol == "https") "Conexão segura" else "Conexão sem proteção"}. " +
                    "Endereço final: ${con.url.host}. " +
                    "${contar("<script")} scripts, ${contar("<a\\s")} links, ${contar("<form")} formulários, " +
                    "${contar("type=[\"']?password")} campos de senha, ${contar("<iframe")} quadros embutidos." +
                    if (redireciona) " Atenção: a página redireciona sozinha." else ""
            }.getOrDefault("Não consegui ler o código desse site.")
            principal.post { dizer(resumo) }
        }
    }
}
