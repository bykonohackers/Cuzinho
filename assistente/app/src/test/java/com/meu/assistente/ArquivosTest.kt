package com.meu.assistente

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArquivosTest {
    private fun pasta() = Files.createTempDirectory("t").toFile()
    private fun criar(f: File, t: String) = f.apply { parentFile!!.mkdirs(); writeText(t) }

    @Test fun duplicadosPreservamUmOriginal() {
        val r = pasta()
        val a = criar(File(r, "a.jpg"), "igual").apply { setLastModified(1000) }
        val b = criar(File(r, "b.jpg"), "igual")
        criar(File(r, "c.jpg"), "outro")
        assertEquals(listOf(b), Arquivos.duplicados(Arquivos.listar(r).toList()))
        assertTrue(a.exists())
    }

    @Test fun moverNaoSobrescreve() {
        val r = pasta()
        criar(File(r, "Download/x.jpg"), "novo")
        criar(File(r, "Pictures/x.jpg"), "antigo")
        assertEquals(1, Arquivos.moverImagens(File(r, "Download"), File(r, "Pictures")).size)
        assertEquals("antigo", File(r, "Pictures/x.jpg").readText())
        assertEquals("novo", File(r, "Pictures/x (1).jpg").readText())
    }

    @Test fun temporariosRespeitamTamanhoETipo() {
        val r = pasta()
        criar(File(r, "grande.tmp"), "1234567890")
        criar(File(r, "pequeno.tmp"), "1")
        criar(File(r, "foto.jpg"), "1234567890")
        assertEquals(listOf("grande.tmp"), Arquivos.temporarios(r, 5).map { it.name })
    }

    @Test fun comandosNovos() {
        assertEquals(Acao.LIMPAR_CACHE, interpretar("Limpe o cache do sistema")!!.acao)
        assertEquals("100", interpretar("Apague arquivos temporários maiores que 100MB")!!.alvo)
        assertEquals(Acao.MOVER_FOTOS, interpretar("Mova as fotos da pasta Downloads para Imagens")!!.acao)
        assertEquals(Acao.ATALHO, interpretar("Renomeie o aplicativo Instagram para Fotos")!!.acao)
        assertEquals(2, separar("Abra o WhatsApp e tire um print").size)
        assertEquals(Acao.LIMPAR, interpretar("limpar dados do Chrome")!!.acao)
    }
}
