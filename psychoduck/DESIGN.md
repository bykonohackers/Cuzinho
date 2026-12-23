# PSYCHO DUCK — documento de design

Luta 2D offline, um contra um, sem nenhum botão na tela durante o combate.

## Gestos ("frente" = na direção do rival)

| Gesto | Ação | Observação |
|---|---|---|
| Toque | Soco rápido | cancela em golpes mais fortes |
| Deslize curto para a frente | Dash | |
| Deslize para trás | Recuo | invencível por um instante |
| Deslize longo para a frente | Golpe pesado | avança |
| Deslize curto para cima | Pulo | |
| Deslize longo para cima | Lançador | joga o rival no ar |
| Deslize para baixo | Rasteira | derruba |
| Qualquer ataque no ar | Golpe aéreo | até 3 por pulo |
| Segurar o dedo, ou dois dedos | Guarda | bloquear ainda tira um pouco de vida |
| Começar a guarda no instante do golpe | Parry | janela de 150 ms, enche a barra |

## Especiais

| Traçado (sem soltar) | Ação | Psycho Duck |
|---|---|---|
| Baixo, depois frente | Projétil | Onda Espiral |
| Baixo, depois cima | Antiaéreo | Bico Ascendente |
| Baixo, depois trás | Contra-ataque | Riso Fantasma |
| Dois deslizes curtos para a frente | Investida | |
| Círculo, com a barra cheia | Supremo | Surto Psycho |
| Frente, trás, frente, em "FINALIZE!" | Finalização | Hipnose Final |

A finalização aparece quando o jogador nocauteia no round decisivo com a barra cheia (4 s para executar).

## Combos
Um golpe que acerta pode ser cancelado em outro de nível maior: soco (1) → pesado, lançador ou rasteira (2) → especial (3) → supremo (4).

- Juggle: lançador → pulo (deslize curto ↑) → toques no ar.
- Cada golpe seguido causa 11% menos dano (mínimo de 35%).
- Depois de 5 golpes no ar, o rival despenca.
- Buffer de entrada de 320 ms: o gesto feito um pouco antes ainda sai.

## Lutadores
| Nome | Arquétipo | Vida | Velocidade | Força |
|---|---|---|---|---|
| Psycho Duck | imprevisível | 100 | 1,08 | 1,00 |
| Bloco-9 | peso pesado blindado | 130 | 0,82 | 1,22 |
| Gata Neon | lâminas rápidas | 88 | 1,28 | 0,88 |
| Tubo TV | zona e projéteis (mais velozes) | 95 | 0,95 | 0,95 |

Todos usam os mesmos gestos; mudam atributos, visual e nomes dos especiais.

## Modos
Arcade (torre de 4 lutas), Versus (3 dificuldades), Treino (12 lições com o traçado na tela) e Sobrevivência.

## Cartas de combate
Uma por luta, igual para os dois: Punho Pesado, Cabeça Quente, Lua Baixa ou Turbo.

## Direção de arte e game feel
- Bonecos estilo designer toy, contorno preto grosso, cabeça grande, silhuetas distintas.
- Violeta e verde-limão para o herói; vermelho e laranja para impacto; ciano e dourado para barra e parry.
- Letreiro gigante atrás dos lutadores na abertura, na linha dos cartazes de brinquedos de arte.
- Arenas noturnas: Beco Neon, Docas Industriais e Telhado Psicodélico, com reflexo no chão e chuva.
- Hitstop: 60 ms (leve), 110 ms (forte), 180 ms (supremo e parry). Tremor, faíscas, rastros e clarão.
- HUD: vida, barra Psycho, rounds, tempo e contador de hits.
- Som sintetizado e vibração; nenhum arquivo de áudio externo.

## Arquitetura (web/js)
| Arquivo | Papel |
|---|---|
| gestos.js | reconhece direção, comprimento, sequência, arco e guarda |
| dados.js | golpes, lutadores, arenas, dificuldades e cartas (balanceamento) |
| lutador.js | máquina de estados, cancel, juggle e impacto |
| ia.js | adversário |
| desenho.js | arenas e bonecos em canvas |
| audio.js | sons e vibração |
| jogo.js | loop, modos, HUD e menus |

Estados: idle, dash, jump, attack, special, guard, blockstun, hitstun, launched, down, dizzy, ko, win.

## Próximos passos
Sprites ou animações desenhadas à mão, golpes exclusivos por lutador, finalizações animadas diferentes e música própria.
