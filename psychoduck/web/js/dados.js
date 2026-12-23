/* Golpes, lutadores e arenas. Para balancear o jogo, mexa só aqui. */
(function (G) {
  // tempos em ms: ini (preparação), ativo, rec (recuperação). nivel define o que cancela em quê.
  const GOLPES = {
    jab:      { ini: 60,  ativo: 80,  rec: 120, dano: 5,  alcance: 105, altura: 'alto',  empurra: 110, atordoa: 440, nivel: 1, pose: 'soco' },
    pesado:   { ini: 170, ativo: 100, rec: 250, dano: 13, alcance: 135, altura: 'medio', empurra: 330, atordoa: 440, nivel: 2, pose: 'soco', avanco: 260 },
    lancador: { ini: 130, ativo: 100, rec: 250, dano: 9,  alcance: 115, altura: 'medio', empurra: 60,  atordoa: 700, nivel: 2, pose: 'gancho', lanca: 760 },
    rasteira: { ini: 100, ativo: 100, rec: 220, dano: 8,  alcance: 130, altura: 'baixo', empurra: 120, atordoa: 420, nivel: 2, pose: 'rasteira', derruba: true },
    aereo:    { ini: 50,  ativo: 160, rec: 90,  dano: 8,  alcance: 120, altura: 'alto',  empurra: 140, atordoa: 420, nivel: 1, pose: 'chute', sustenta: 330 },
    investida:{ ini: 110, ativo: 200, rec: 230, dano: 12, alcance: 100, altura: 'medio', empurra: 260, atordoa: 420, nivel: 3, pose: 'soco', avanco: 700 },
    projetil: { ini: 230, ativo: 60,  rec: 300, dano: 11, alcance: 0,   altura: 'medio', empurra: 200, atordoa: 380, nivel: 3, pose: 'lanca', tiro: 560 },
    gancho:   { ini: 70,  ativo: 200, rec: 330, dano: 15, alcance: 110, altura: 'alto',  empurra: 140, atordoa: 700, nivel: 3, pose: 'gancho', lanca: 700, pulo: 600, invencivel: 150 },
    contra:   { ini: 40,  ativo: 380, rec: 260, dano: 14, alcance: 0,   altura: 'medio', empurra: 260, atordoa: 600, nivel: 3, pose: 'guarda', contra: true },
    supremo:  { ini: 350, ativo: 420, rec: 350, dano: 34, alcance: 330, altura: 'medio', empurra: 420, atordoa: 900, nivel: 4, pose: 'supremo', avanco: 520, custo: 100, invencivel: 500 },
  };

  const LUTADORES = {
    psycho: { nome: 'PSYCHO DUCK', estilo: 'imprevisível', vida: 100, vel: 1.08, forca: 1, corpo: '#2a1650', detalhe: '#a855f7', brilho: '#39ff14', tipo: 'pato',
      especiais: { projetil: 'Onda Espiral', gancho: 'Bico Ascendente', contra: 'Riso Fantasma', supremo: 'SURTO PSYCHO', final: 'HIPNOSE FINAL' } },
    bloco:  { nome: 'BLOCO-9', estilo: 'peso pesado', vida: 130, vel: 0.82, forca: 1.22, corpo: '#4a4f5c', detalhe: '#ff5a1f', brilho: '#ffd21f', tipo: 'tanque',
      especiais: { projetil: 'Punho Foguete', gancho: 'Elevador', contra: 'Muralha', supremo: 'DEMOLIÇÃO', final: 'PRENSA TOTAL' } },
    lamina: { nome: 'GATA NEON', estilo: 'lâminas rápidas', vida: 88, vel: 1.28, forca: 0.88, corpo: '#8a1238', detalhe: '#ff2d6f', brilho: '#22e6ff', tipo: 'gata',
      especiais: { projetil: 'Garra Voadora', gancho: 'Lua Cortante', contra: 'Sete Vidas', supremo: 'MIL CORTES', final: 'APAGÃO NEON' } },
    tubo:   { nome: 'TUBO TV', estilo: 'zona e projéteis', vida: 95, vel: 0.95, forca: 0.95, corpo: '#14505a', detalhe: '#22e6ff', brilho: '#ffd21f', tipo: 'tv', tiroExtra: 1.35,
      especiais: { projetil: 'Sinal Pirata', gancho: 'Antena', contra: 'Estática', supremo: 'FORA DO AR', final: 'TELA AZUL' } },
  };

  const ARENAS = [
    { nome: 'Beco Neon',            ceu: ['#12052b', '#3b0a52'], luz: '#a855f7', luz2: '#39ff14', chao: '#0d0a18', chuva: true },
    { nome: 'Docas Industriais',    ceu: ['#04131f', '#5a1f12'], luz: '#ff6a1f', luz2: '#22e6ff', chao: '#120e0d', chuva: true },
    { nome: 'Telhado Psicodélico',  ceu: ['#1a0030', '#b0106a'], luz: '#ff2dd4', luz2: '#ffd21f', chao: '#160620', chuva: false },
  ];

  const DIFICULDADE = {
    facil:   { nome: 'Fácil',   reacao: 520, defesa: 0.12, agressao: 0.35, especial: 0.08, dano: 0.7 },
    normal:  { nome: 'Normal',  reacao: 330, defesa: 0.35, agressao: 0.55, especial: 0.18, dano: 1 },
    dificil: { nome: 'Difícil', reacao: 200, defesa: 0.6,  agressao: 0.75, especial: 0.3,  dano: 1.1 },
  };

  // Cartas: uma é sorteada por luta e vale para os dois lados.
  const CARTAS = [
    { nome: 'PUNHO PESADO',  texto: 'todo dano +25%',           cor: '#ff3b5c', dano: 1.25 },
    { nome: 'CABEÇA QUENTE', texto: 'a barra enche em dobro',   cor: '#ffd21f', barra: 2 },
    { nome: 'LUA BAIXA',     texto: 'pulos e juggles flutuam',  cor: '#22e6ff', gravidade: 0.72 },
    { nome: 'TURBO',         texto: 'dashes mais rápidos',      cor: '#39ff14', dash: 1.35 },
  ];

  const api = { GOLPES, LUTADORES, ARENAS, DIFICULDADE, CARTAS };
  if (typeof module !== 'undefined') module.exports = api; else G.Dados = api;
})(this);
