package com.meu.assistente

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Operações de arquivo. Não usa nada do Android para poder ser testado. */
object Arquivos {
    private val temporarios = setOf("tmp", "temp", "crdownload", "part", "partial", "log")
    private val imagens = setOf("jpg", "jpeg", "png", "webp", "gif", "heic")

    data class Analise(
        val temporarios: List<File>, val grandes: List<File>, val duplicados: List<File>,
        val antigos: List<File>, val pastasVazias: List<File>,
    )

    fun listar(raiz: File): Sequence<File> = raiz.walkTopDown()
        .onEnter { it == raiz || (!it.name.startsWith(".") && !(it.parentFile == raiz && it.name == "Android")) }
        .filter { it.isFile }

    fun temporarios(raiz: File, minimo: Long): List<File> =
        listar(raiz).filter { it.extension.lowercase() in temporarios && it.length() >= minimo }.toList()

    private fun resumo(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { e -> val b = ByteArray(65536); while (true) { val n = e.read(b); if (n < 0) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    /** Devolve só as cópias: de cada grupo idêntico, o arquivo mais antigo fica de fora. */
    fun duplicados(arquivos: List<File>): List<File> =
        arquivos.filter { it.length() > 0 }.groupBy { it.length() }.values.filter { it.size > 1 }
            .flatMap { mesmoTamanho ->
                mesmoTamanho.groupBy { runCatching { resumo(it) }.getOrDefault(it.path) }.values
                    .flatMap { iguais -> iguais.sortedWith(compareBy<File> { it.lastModified() }.thenBy { it.path.length }).drop(1) }
            }

    fun analisar(raiz: File, agora: Long = System.currentTimeMillis()): Analise {
        val todos = listar(raiz).toList()
        val downloads = File(raiz, "Download")
        return Analise(
            todos.filter { it.extension.lowercase() in temporarios },
            todos.filter { it.length() >= 100L * 1024 * 1024 }.sortedByDescending { it.length() },
            duplicados(todos),
            todos.filter { it.startsWith(downloads) && agora - it.lastModified() > 90L * 86_400_000 },
            raiz.walkTopDown().onEnter { it == raiz || (!it.name.startsWith(".") && it.name != "Android") }
                .filter { it.isDirectory && it.parentFile != raiz && it != raiz && it.list()?.isEmpty() == true }.toList(),
        )
    }

    private fun livre(destino: File): File {
        var f = destino
        var n = 1
        while (f.exists()) f = File(destino.parentFile, "${destino.nameWithoutExtension} (${n++}).${destino.extension}")
        return f
    }

    /** Move as fotos sem nunca sobrescrever. Devolve os pares origem e destino. */
    fun moverImagens(de: File, para: File): List<Pair<File, File>> {
        para.mkdirs()
        return de.listFiles().orEmpty().filter { it.isFile && it.extension.lowercase() in imagens }.mapNotNull { origem ->
            val destino = livre(File(para, origem.name))
            val ok = origem.renameTo(destino) || runCatching {
                origem.copyTo(destino)
                destino.length() == origem.length() && origem.delete()
            }.getOrDefault(false)
            if (ok) origem to destino else null
        }
    }

    fun compactar(pasta: File, saida: File): Int {
        val arquivos = listar(pasta).filter { it.extension.lowercase() != "zip" }.toList()
        if (arquivos.isEmpty()) return 0
        saida.parentFile?.mkdirs()
        ZipOutputStream(livre(saida).outputStream()).use { zip ->
            for (f in arquivos) {
                zip.putNextEntry(ZipEntry(f.relativeTo(pasta).invariantSeparatorsPath))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return arquivos.size
    }

    fun tamanho(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.1f GB".format(java.util.Locale.US, bytes.toDouble() / (1L shl 30))
        else -> "%.0f MB".format(java.util.Locale.US, bytes.toDouble() / (1L shl 20))
    }
}
