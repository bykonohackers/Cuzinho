package com.meu.assistente

/** Motor offline: placas, regras de pinos e modelos de código. Sempre gera o mesmo resultado para o mesmo pedido. */
enum class Placa(val nome: String, val led: Int, val tensao: Double, val sda: Int, val scl: Int) {
    ESP32("ESP32", 2, 3.3, 21, 22),
    UNO("Arduino Uno", 13, 5.0, 18, 19),
    RP2040("RP2040", 25, 3.3, 4, 5),
    ESP8266("ESP8266", 2, 3.3, 4, 5),
    NANO("Arduino Nano", 13, 5.0, 18, 19),
    MEGA("Arduino Mega", 13, 5.0, 20, 21),
    GENERICA("GPIO genérico", 13, 3.3, 4, 5);

    val arduinoAvr get() = this == UNO || this == NANO || this == MEGA

    val pinos: Set<Int> get() = when (this) {
        ESP32 -> ((0..5) + (12..19) + (21..23) + (25..27) + (32..36) + 39).toSet()
        ESP8266 -> ((0..5) + (12..16)).toSet()
        UNO -> (0..19).toSet()
        NANO -> (0..21).toSet()
        MEGA -> (0..69).toSet()
        RP2040 -> ((0..22) + (25..28)).toSet()
        GENERICA -> (0..69).toSet()
    }
    val analogicos: Set<Int> get() = when (this) {
        ESP32 -> setOf(0, 2, 4, 12, 13, 14, 15, 25, 26, 27, 32, 33, 34, 35, 36, 39)
        ESP8266 -> setOf(17)
        UNO -> (14..19).toSet()
        NANO -> (14..21).toSet()
        MEGA -> (54..69).toSet()
        RP2040 -> (26..28).toSet()
        GENERICA -> pinos
    }
    val pwm: Set<Int> get() = when (this) {
        ESP32 -> pinos - setOf(34, 35, 36, 39)
        ESP8266 -> pinos - 16
        UNO, NANO -> setOf(3, 5, 6, 9, 10, 11)
        MEGA -> ((2..13) + (44..46)).toSet()
        else -> pinos
    }
    val barramentos: String get() = when (this) {
        ESP32 -> "I2C: SDA 21, SCL 22\nSPI: SCK 18, MISO 19, MOSI 23, CS 5\nUART2: RX 16, TX 17\nADC1 (funciona com Wi-Fi): 32 a 39"
        ESP8266 -> "I2C: SDA 4, SCL 5\nSPI: SCK 14, MISO 12, MOSI 13, CS 15\nUART0: TX 1, RX 3\nADC: somente A0"
        UNO, NANO -> "I2C: SDA A4, SCL A5\nSPI: CS 10, MOSI 11, MISO 12, SCK 13\nUART: RX 0, TX 1\nPWM: 3, 5, 6, 9, 10, 11"
        MEGA -> "I2C: SDA 20, SCL 21\nSPI: MISO 50, MOSI 51, SCK 52, CS 53\nUART1: TX 18, RX 19\nPWM: 2 a 13 e 44 a 46"
        RP2040 -> "I2C0: SDA 4, SCL 5\nSPI0: RX 16, CS 17, SCK 18, TX 19\nUART0: TX 0, RX 1\nADC: 26, 27, 28"
        GENERICA -> "Confira o datasheet da sua placa."
    }
}

data class Resposta(val texto: String, val codigo: String? = null)

object Gerador {
    private val numeros = listOf("zero", "um", "dois", "tres", "quatro", "cinco", "seis", "sete", "oito", "nove", "dez",
        "onze", "doze", "treze", "quatorze", "quinze", "dezesseis", "dezessete", "dezoito", "dezenove", "vinte")
    private const val PINO = "(?:pino|gpio|porta|gp)(?: numero)? ?(a?\\d{1,2})"
    private const val OUTROS = "rele|botao|led|sensor|motor|servo|trig|echo"

    private fun preparar(frase: String): String {
        var t = normalizar(frase)
        numeros.forEachIndexed { i, n -> t = t.replace(Regex("\\b(pino|gpio|porta) $n\\b"), "$1 $i") }
        return t
    }

    private fun placaCitada(t: String) = when {
        "esp32" in t || "esp 32" in t -> Placa.ESP32
        "esp8266" in t || "nodemcu" in t -> Placa.ESP8266
        "rp2040" in t || Regex("\\bpico\\b").containsMatchIn(t) -> Placa.RP2040
        Regex("\\bmega\\b").containsMatchIn(t) -> Placa.MEGA
        Regex("\\bnano\\b").containsMatchIn(t) -> Placa.NANO
        Regex("\\buno\\b").containsMatchIn(t) && "arduino" in t -> Placa.UNO
        else -> null
    }

    private fun numero(s: String, placa: Placa): Int {
        if (!s.startsWith("a")) return s.toInt()
        val n = s.drop(1).toInt()
        return when (placa) { Placa.UNO, Placa.NANO -> 14 + n; Placa.MEGA -> 54 + n; Placa.ESP8266 -> 17; else -> n }
    }

    private fun pinoDe(t: String, peca: String, placa: Placa): Int? =
        Regex("$peca(?:(?!$OUTROS)[a-z0-9 ]){0,24}?$PINO").find(t)?.let { numero(it.groupValues[1], placa) }

    private fun qualquerPino(t: String, placa: Placa): Int? =
        Regex(PINO).find(t)?.let { numero(it.groupValues[1], placa) }

    /** Devolve o motivo se o pino não puder ser usado. */
    private fun erro(p: Placa, pino: Int, saida: Boolean): String? = when {
        (p == Placa.ESP32 || p == Placa.ESP8266) && pino in 6..11 -> "O GPIO $pino é ligado à memória flash e trava a placa."
        pino !in p.pinos && !(p == Placa.ESP8266 && pino == 17) -> "O pino $pino não está disponível no ${p.nome}."
        p == Placa.ESP32 && saida && pino in setOf(34, 35, 36, 39) -> "O GPIO $pino do ESP32 é somente entrada."
        p == Placa.ESP8266 && saida && pino == 17 -> "A0 é somente entrada analógica."
        p == Placa.NANO && saida && pino >= 20 -> "A6 e A7 do Nano são somente entrada analógica."
        else -> null
    }

    private fun avisos(p: Placa, pino: Int): List<String> = buildList {
        if (p == Placa.ESP32 && pino in setOf(0, 2, 5, 12, 15)) add("GPIO $pino é pino de boot (strapping): o circuito ligado pode impedir a inicialização.")
        if (p == Placa.ESP8266 && pino in setOf(0, 2, 15)) add("GPIO $pino é pino de boot: mantenha o nível correto ao ligar.")
        if ((p == Placa.ESP32 || p == Placa.ESP8266) && pino in setOf(1, 3)) add("GPIO $pino é da serial de gravação.")
        if (p.arduinoAvr && pino in 0..1) add("Pino $pino é da serial USB: desconecte para gravar.")
        if (p.arduinoAvr && pino == 13) add("Pino 13 já tem o LED interno da placa.")
        if (p == Placa.RP2040 && pino == 25) add("GP25 é o LED interno do Pico. No Pico W o LED é diferente.")
        if (p == Placa.GENERICA) add("Placa genérica: confira no datasheet se o pino $pino está livre.")
    }

    fun resistor(fonte: Double, vf: Double, miliamperes: Double): String {
        if (fonte <= vf || miliamperes <= 0) return "A fonte precisa ser maior que a tensão do LED e a corrente maior que zero."
        val ohms = (fonte - vf) / (miliamperes / 1000)
        val comerciais = listOf(10, 12, 15, 18, 22, 27, 33, 39, 47, 56, 68, 82)
        val escolhido = (0..4).flatMap { e -> comerciais.map { it * Math.pow(10.0, e.toDouble()) } }.first { it >= ohms - 0.001 }
        val watts = Math.pow(miliamperes / 1000, 2.0) * escolhido
        return "R = (V - Vf) / I = ($fonte - $vf) / ${miliamperes / 1000} = %.0f ohms.\nUse %.0f ohms (valor comercial acima). Potência: %.3f W, um resistor de 1/4 W serve se ficar abaixo de 0,25 W."
            .format(java.util.Locale.US, ohms, escolhido, watts)
    }

    private fun diagnostico(t: String): String? {
        if (!Regex("erro|falha|nao (grava|sobe|carrega|liga|funciona|conecta|pisca)|timeout|problema|reiniciando|brownout|checklist").containsMatchIn(t)) return null
        return when {
            "brownout" in t || "reinici" in t -> "Reinício ou brownout:\n1. Use cabo USB curto e fonte de pelo menos 1 A.\n2. Não alimente motor, servo ou relé pelo pino 3V3.\n3. Una os GNDs e ponha capacitor de 100 a 470 µF perto da carga."
            "wifi" in t || "conecta" in t -> "Wi-Fi não conecta:\n1. ESP32 e ESP8266 só usam 2,4 GHz.\n2. Confira nome e senha (maiúsculas contam).\n3. Aproxime do roteador e veja o monitor serial."
            "grava" in t || "sobe" in t || "timeout" in t || "carrega" in t || "upload" in t -> "Falha ao gravar:\n1. Use um cabo USB de dados, não só de carga.\n2. Escolha a placa e a porta certas; instale o driver CH340 ou CP210x.\n3. ESP32: segure BOOT quando aparecer 'Connecting'.\n4. Pico: segure BOOTSEL ao conectar.\n5. Desconecte o que estiver nos pinos 0 e 1 (Arduino) ou de boot (ESP)."
            else -> "Checklist de ligação:\n1. GND comum entre placa, sensores e fontes.\n2. Tensão certa (3,3 V não tolera 5 V na entrada).\n3. Resistor em série com cada LED.\n4. Relé e motor com driver e alimentação próprios, com diodo de proteção.\n5. O número do pino no código é o mesmo do fio."
        }
    }

    fun gerar(frase: String, selecionada: Placa, preferePython: Boolean): Resposta? {
        val t = preparar(frase)
        val p = placaCitada(t) ?: selecionada
        var python = when { "micropython" in t || "python" in t -> true; "c++" in t || "arduino ide" in t -> false; else -> preferePython }
        val notas = mutableListOf<String>()
        if (python && (p.arduinoAvr || p == Placa.GENERICA)) { python = false; notas.add("${p.nome} não roda MicroPython: gerei em C++.") }

        if ("resistor" in t) {
            val valores = Regex("(\\d+(?:[.,]\\d+)?) ?(v\\b|volts?|ma\\b|miliamperes?)").findAll(t)
                .map { it.groupValues[1].replace(',', '.').toDouble() to it.groupValues[2] }.toList()
            val tensoes = valores.filter { it.second.startsWith("v") }.map { it.first }
            val corrente = valores.firstOrNull { it.second.startsWith("m") }?.first ?: 10.0
            val cor = when { "azul" in t || "branco" in t -> 3.0; "verde" in t -> 2.2; else -> 2.0 }
            return Resposta(resistor(tensoes.getOrElse(0) { p.tensao }, tensoes.getOrElse(1) { cor }, corrente))
        }
        if (Regex("pinagem|pinout|mapa de pinos|quais (sao )?os pinos").containsMatchIn(t))
            return Resposta("${p.nome} (${p.tensao} V)\n${p.barramentos}")
        diagnostico(t)?.let { return Resposta(it) }

        fun montar(titulo: String, pecas: List<Triple<String, Int, Boolean>>, ligacao: String, cpp: String, py: String?): Resposta {
            pecas.groupBy { it.second }.values.firstOrNull { it.size > 1 }?.let { g ->
                return Resposta("Conflito: ${g.joinToString(" e ") { it.first }} no mesmo pino ${g[0].second}. Escolha pinos diferentes.")
            }
            for ((nome, pino, saida) in pecas) erro(p, pino, saida)?.let { return Resposta("$nome: $it Escolha outro pino.") }
            pecas.forEach { notas.addAll(avisos(p, it.second)) }
            val usarPy = python && py != null
            if (python && py == null) notas.add("Este modelo existe apenas em C++.")
            val texto = "$titulo — ${p.nome} (${if (usarPy) "MicroPython" else "C++"})\nLigação:\n$ligacao" +
                if (notas.isEmpty()) "" else "\nAtenção:\n" + notas.distinct().joinToString("\n") { "• $it" }
            return Resposta(texto, (if (usarPy) py!! else cpp).trimIndent())
        }

        val temRele = "rele" in t
        val temBotao = "botao" in t
        if (temRele) {
            val rele = pinoDe(t, "rele", p) ?: when (p) { Placa.ESP32 -> 26; Placa.ESP8266 -> 5; Placa.RP2040 -> 15; else -> 7 }
            val botao = pinoDe(t, "botao", p) ?: when (p) { Placa.ESP32 -> 27; Placa.ESP8266 -> 4; Placa.RP2040 -> 14; else -> 2 }
            if (p == Placa.ESP32 && botao in setOf(34, 35, 36, 39)) notas.add("GPIO $botao não tem pull-up interno: coloque um resistor de 10k ao 3V3.")
            if (p == Placa.ESP8266 && botao == 16) notas.add("GPIO 16 não tem pull-up interno: use resistor externo.")
            notas.add("Rede elétrica (110/220 V) é perigosa: use módulo isolado e, se não tiver experiência, chame um eletricista.")
            return montar("Relé com botão", listOf(Triple("Relé", rele, true), Triple("Botão", botao, false)),
                "• Módulo relé IN → pino $rele, VCC → 5V, GND → GND\n• Botão entre pino $botao e GND",
                """
                const int RELE = $rele;
                const int BOTAO = $botao;
                bool ligado = false;
                int anterior = HIGH;

                void setup() {
                  pinMode(RELE, OUTPUT);
                  digitalWrite(RELE, LOW);   // módulos ativos em LOW: inverta
                  pinMode(BOTAO, INPUT_PULLUP);
                }

                void loop() {
                  int atual = digitalRead(BOTAO);
                  if (anterior == HIGH && atual == LOW) {
                    ligado = !ligado;
                    digitalWrite(RELE, ligado ? HIGH : LOW);
                  }
                  anterior = atual;
                  delay(30);                 // antirruído do botão
                }
                """,
                """
                from machine import Pin
                from time import sleep_ms

                rele = Pin($rele, Pin.OUT, value=0)   # módulos ativos em 0: inverta
                botao = Pin($botao, Pin.IN, Pin.PULL_UP)
                anterior = 1

                while True:
                    atual = botao.value()
                    if anterior == 1 and atual == 0:
                        rele.value(not rele.value())
                    anterior = atual
                    sleep_ms(30)
                """)
        }

        if (Regex("servidor|web ?server|pagina web").containsMatchIn(t)) {
            if (p.arduinoAvr || p == Placa.GENERICA) return Resposta("${p.nome} não tem Wi-Fi. Use ESP32, ESP8266 ou Pico W.")
            val pino = qualquerPino(t, p) ?: if (p == Placa.RP2040) 15 else p.led
            val inc = when (p) {
                Placa.ESP32 -> "#include <WiFi.h>\n#include <WebServer.h>\nWebServer servidor(80);"
                Placa.ESP8266 -> "#include <ESP8266WiFi.h>\n#include <ESP8266WebServer.h>\nESP8266WebServer servidor(80);"
                else -> "#include <WiFi.h>\n#include <WebServer.h>\nWebServer servidor(80);"
            }
            if (p == Placa.RP2040) notas.add("Precisa ser um Pico W.")
            val cpp = inc + """

const char* REDE = "NOME_DA_REDE";
const char* SENHA = "SENHA_DA_REDE";
const int SAIDA = $pino;

void pagina() {
  servidor.send(200, "text/html", "<a href='/ligar'>Ligar</a> | <a href='/desligar'>Desligar</a>");
}

void setup() {
  Serial.begin(115200);
  pinMode(SAIDA, OUTPUT);
  WiFi.begin(REDE, SENHA);
  while (WiFi.status() != WL_CONNECTED) delay(500);
  Serial.println(WiFi.localIP());
  servidor.on("/", pagina);
  servidor.on("/ligar", []() { digitalWrite(SAIDA, HIGH); pagina(); });
  servidor.on("/desligar", []() { digitalWrite(SAIDA, LOW); pagina(); });
  servidor.begin();
}

void loop() {
  servidor.handleClient();
}"""
            val py = """import network, socket
from machine import Pin
from time import sleep

saida = Pin($pino, Pin.OUT)
wlan = network.WLAN(network.STA_IF)
wlan.active(True)
wlan.connect("NOME_DA_REDE", "SENHA_DA_REDE")
while not wlan.isconnected():
    sleep(0.5)
print(wlan.ifconfig()[0])

s = socket.socket()
s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
s.bind(("0.0.0.0", 80))
s.listen(1)
while True:
    cliente, _ = s.accept()
    pedido = cliente.recv(1024)
    if b"GET /ligar" in pedido:
        saida.on()
    elif b"GET /desligar" in pedido:
        saida.off()
    cliente.send(b"HTTP/1.0 200 OK\r\nContent-Type: text/html\r\n\r\n")
    cliente.send(b"<a href='/ligar'>Ligar</a> | <a href='/desligar'>Desligar</a>")
    cliente.close()"""
            return montar("Servidor web Wi-Fi", listOf(Triple("Saída", pino, true)),
                "• LED com resistor de 220 a 330 ohms no pino $pino e GND\n• A página não tem senha: use só na sua rede", cpp, py)
        }

        if ("dht" in t) {
            val tipo = if ("dht11" in t || "dht 11" in t) "11" else "22"
            val pino = pinoDe(t, "dht", p) ?: qualquerPino(t, p) ?: if (p == Placa.RP2040) 15 else 4
            return montar("Sensor DHT$tipo", listOf(Triple("DHT$tipo", pino, true)),
                "• VCC → ${p.tensao}V, GND → GND, DATA → pino $pino\n• Resistor de 10k entre DATA e VCC (módulos já trazem)",
                """
                #include <DHT.h>          // biblioteca "DHT sensor library" (Adafruit)
                DHT dht($pino, DHT$tipo);

                void setup() {
                  Serial.begin(${if (p.arduinoAvr) 9600 else 115200});
                  dht.begin();
                }

                void loop() {
                  float u = dht.readHumidity();
                  float c = dht.readTemperature();
                  if (isnan(u) || isnan(c)) Serial.println("Falha na leitura");
                  else { Serial.print(c); Serial.print(" C  "); Serial.print(u); Serial.println(" %"); }
                  delay(2000);
                }
                """,
                """
                import dht
                from machine import Pin
                from time import sleep

                sensor = dht.DHT$tipo(Pin($pino))

                while True:
                    try:
                        sensor.measure()
                        print(sensor.temperature(), "C", sensor.humidity(), "%")
                    except OSError:
                        print("Falha na leitura")
                    sleep(2)
                """)
        }

        if ("servo" in t) {
            val pino = pinoDe(t, "servo", p) ?: qualquerPino(t, p) ?: when (p) { Placa.ESP32 -> 18; Placa.ESP8266 -> 14; Placa.RP2040 -> 15; else -> 9 }
            val lib = if (p == Placa.ESP32) "ESP32Servo.h" else "Servo.h"
            return montar("Servo", listOf(Triple("Servo", pino, true)),
                "• Sinal → pino $pino\n• Alimente o servo com 5V de fonte própria e una os GNDs",
                """
                #include <$lib>
                Servo servo;

                void setup() {
                  servo.attach($pino);
                }

                void loop() {
                  servo.write(0);   delay(1000);
                  servo.write(90);  delay(1000);
                  servo.write(180); delay(1000);
                }
                """,
                """
                from machine import Pin, PWM
                from time import sleep

                servo = PWM(Pin($pino))
                servo.freq(50)

                def angulo(graus):
                    ms = 0.5 + graus / 180 * 2.0
                    servo.duty_u16(int(ms / 20 * 65535))

                while True:
                    for g in (0, 90, 180):
                        angulo(g)
                        sleep(1)
                """)
        }

        if ("pwm" in t || "motor" in t) {
            val pino = pinoDe(t, "motor", p) ?: pinoDe(t, "pwm", p) ?: qualquerPino(t, p)
                ?: when (p) { Placa.ESP32 -> 25; Placa.ESP8266 -> 5; Placa.RP2040 -> 15; else -> 5 }
            if (erro(p, pino, true) == null && pino !in p.pwm)
                return Resposta("O pino $pino do ${p.nome} não tem PWM. Use: ${p.pwm.sorted().joinToString()}.")
            return montar("PWM para motor", listOf(Triple("Motor", pino, true)),
                "• Pino $pino → entrada de um driver (L298N, L9110 ou MOSFET)\n• Nunca ligue o motor direto no pino; use fonte própria, GND comum e diodo",
                """
                const int MOTOR = $pino;

                void setup() {
                  pinMode(MOTOR, OUTPUT);
                }

                void loop() {
                  for (int v = 0; v <= 255; v += 5) { analogWrite(MOTOR, v); delay(40); }
                  for (int v = 255; v >= 0; v -= 5) { analogWrite(MOTOR, v); delay(40); }
                }
                """,
                """
                from machine import Pin, PWM
                from time import sleep_ms

                motor = PWM(Pin($pino))
                motor.freq(1000)

                while True:
                    for v in list(range(0, 65536, 2048)) + list(range(65535, -1, -2048)):
                        motor.duty_u16(v)
                        sleep_ms(40)
                """)
        }

        if ("i2c" in t) return montar("Scanner I2C", listOf(Triple("SDA", p.sda, true), Triple("SCL", p.scl, true)),
            "• SDA → pino ${p.sda}, SCL → pino ${p.scl}, GND comum",
            """
            #include <Wire.h>

            void setup() {
              Serial.begin(${if (p.arduinoAvr) 9600 else 115200});
              Wire.begin();
            }

            void loop() {
              for (byte e = 1; e < 127; e++) {
                Wire.beginTransmission(e);
                if (Wire.endTransmission() == 0) { Serial.print("Achado em 0x"); Serial.println(e, HEX); }
              }
              delay(3000);
            }
            """,
            """
            from machine import Pin, SoftI2C

            i2c = SoftI2C(sda=Pin(${p.sda}), scl=Pin(${p.scl}))
            print([hex(e) for e in i2c.scan()])
            """)

        if (Regex("analogic|potenciometro|\\badc\\b|\\bldr\\b").containsMatchIn(t)) {
            val pino = qualquerPino(t, p) ?: when (p) { Placa.ESP32 -> 34; Placa.ESP8266 -> 17; Placa.RP2040 -> 26; Placa.MEGA -> 54; else -> 14 }
            if (pino !in p.analogicos) return Resposta("O pino $pino não lê sinal analógico no ${p.nome}. Use: ${p.analogicos.sorted().joinToString()}.")
            if (p == Placa.ESP32 && pino !in 32..39) notas.add("Este pino é do ADC2 e não funciona com Wi-Fi ligado.")
            val nomeCpp = if (p == Placa.ESP8266) "A0" else "$pino"
            val leitura = if (p == Placa.ESP8266) "ADC(0)" else "ADC(Pin($pino))"
            return montar("Leitura analógica", listOf(Triple("Sensor", pino, false)),
                "• Potenciômetro: extremos em ${p.tensao}V e GND, centro no pino $nomeCpp",
                """
                void setup() {
                  Serial.begin(${if (p.arduinoAvr) 9600 else 115200});
                }

                void loop() {
                  Serial.println(analogRead($nomeCpp));
                  delay(200);
                }
                """,
                """
                from machine import Pin, ADC
                from time import sleep_ms

                sensor = $leitura
                ${if (p == Placa.ESP32) "sensor.atten(ADC.ATTN_11DB)" else ""}

                while True:
                    print(sensor.read_u16())
                    sleep_ms(200)
                """)
        }

        if ("led" in t && Regex("pisc|blink|acend|codigo|programa").containsMatchIn(t) || "blink" in t) {
            val pino = pinoDe(t, "led", p) ?: qualquerPino(t, p) ?: p.led
            return montar("Piscar LED", listOf(Triple("LED", pino, true)),
                "• Pino $pino → resistor de 220 a 330 ohms → perna longa do LED\n• Perna curta → GND",
                """
                const int LED = $pino;

                void setup() {
                  pinMode(LED, OUTPUT);
                }

                void loop() {
                  digitalWrite(LED, HIGH);
                  delay(500);
                  digitalWrite(LED, LOW);
                  delay(500);
                }
                """,
                """
                from machine import Pin
                from time import sleep

                led = Pin($pino, Pin.OUT)

                while True:
                    led.value(not led.value())
                    sleep(0.5)
                """)
        }
        return null
    }
}
