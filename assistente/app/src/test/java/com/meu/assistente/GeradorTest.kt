package com.meu.assistente

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeradorTest {
    private fun g(f: String, p: Placa = Placa.ESP32, py: Boolean = false) = Gerador.gerar(f, p, py)!!

    @Test fun pedidosDaEspecificacao() {
        assertTrue(g("piscar led no pino 2").codigo!!.contains("const int LED = 2;"))
        assertTrue(g("ler sensor dht22 no pino 4").codigo!!.contains("DHT dht(4, DHT22);"))
        assertNotNull(g("acionar relé com botão").codigo)
        assertNotNull(g("servidor web wifi no esp32", Placa.UNO).codigo)
        assertNotNull(g("pwm motor no pino 5", Placa.UNO).codigo)
        assertTrue(g("piscar led no pino dois", Placa.RP2040, true).codigo!!.contains("Pin(2, Pin.OUT)"))
    }

    @Test fun recusaPinosPerigosos() {
        assertNull(g("piscar led no pino 6").codigo)
        assertNull(g("piscar led no pino 34").codigo)
        assertNull(g("relé no pino 5 com botão no pino 5").codigo)
        assertNull(g("pwm motor no pino 4", Placa.UNO).codigo)
    }

    @Test fun separaPinosDoReleEDoBotao() {
        val c = g("relé no pino 25 com botão no pino 33").codigo!!
        assertTrue(c.contains("RELE = 25") && c.contains("BOTAO = 33"))
    }

    @Test fun resistorEDiagnostico() {
        assertTrue(g("resistor para led de 5v 2v 10ma").texto.contains("330 ohms"))
        assertNotNull(g("erro ao gravar o esp32").texto)
    }

    @Test fun comandosDoCelular() {
        assertEquals(Acao.ABRIR, interpretar("abre o WhatsApp")!!.acao)
        assertNull(interpretar("piscar led no pino 2"))
        assertNull(interpretar("acionar relé com botão"))
        assertTrue(chamou("ola psycho"))
    }
}
