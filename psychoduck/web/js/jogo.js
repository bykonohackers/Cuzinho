/* Loop de luta, modos, HUD e menus. */
(function () {
  const { Lutador, impacto, CHAO } = Luta, { GOLPES, LUTADORES, ARENAS, DIFICULDADE, CARTAS } = Dados;
  const tela = document.getElementById('jogo'), c = tela.getContext('2d'), L = 960, A = 540;
  const retrato = new Image(); retrato.src = 'pato.png';
  const MAPA = { TOQUE: 'jab', FRENTE: 'dash', FRENTE_LONGO: 'pesado', TRAS: 'recuo', CIMA: 'pulo', CIMA_LONGO: 'lancador', BAIXO: 'rasteira',
    DUPLO: 'investida', MEIALUA: 'projetil', GANCHO: 'gancho', MEIALUA_TRAS: 'contra', CIRCULO: 'supremo' };
  const NOMES = { TOQUE: 'toque', FRENTE: 'deslize curto →', FRENTE_LONGO: 'deslize longo →', TRAS: 'deslize ←', CIMA: 'deslize curto ↑',
    CIMA_LONGO: 'deslize longo ↑', BAIXO: 'deslize ↓', DUPLO: 'dois deslizes →', MEIALUA: '↓ e →', GANCHO: '↓ e ↑', MEIALUA_TRAS: '↓ e ←',
    CIRCULO: 'círculo', ZIGUEZAGUE: 'zigue-zague → ← →' };
  const LICOES = [['TOQUE', 'Soco rápido: toque na tela'], ['FRENTE_LONGO', 'Golpe pesado: deslize longo para o rival'],
    ['CIMA_LONGO', 'Lançador: deslize longo para cima'], ['CIMA', 'Pulo: deslize curto para cima'], ['BAIXO', 'Rasteira: deslize para baixo'],
    ['TRAS', 'Recuo: deslize para longe do rival'], ['DUPLO', 'Investida: dois deslizes curtos para o rival'], ['GUARDA', 'Guarda: segure o dedo parado'],
    ['MEIALUA', 'Projétil: desça e vire para o rival'], ['GANCHO', 'Antiaéreo: desça e suba sem soltar'], ['MEIALUA_TRAS', 'Contra-ataque: desça e vire para trás'],
    ['CIRCULO', 'Supremo (barra cheia): desenhe um círculo']];

  let m = null;          // partida atual
  let tempo = 0, anterior = performance.now();
  const fx = { faiscas: [], textos: [], traco: null, tremor: 0, parada: 0, flash: 0 };

  const leitor = new Gestos.Leitor(gesto, v => { if (m && m.fase === 'luta') { m.p.guarda(v, tempo); if (v) licao('GUARDA'); } },
    () => m ? (m.o.x >= m.p.x ? 1 : -1) : 1);

  function ponto(e) {
    const r = tela.getBoundingClientRect();
    return [(e.clientX - r.left) * L / r.width, (e.clientY - r.top) * A / r.height, performance.now()];
  }
  const area = document.body;
  area.addEventListener('pointerdown', e => {
    if (!document.getElementById('menu').hidden) return;
    Som.iniciar(); area.setPointerCapture(e.pointerId); leitor.baixar(e.pointerId, ...ponto(e));
  });
  area.addEventListener('pointermove', e => { leitor.mover(e.pointerId, ...ponto(e)); });
  area.addEventListener('pointerup', e => leitor.soltar(e.pointerId, ...ponto(e)));
  area.addEventListener('pointercancel', () => leitor.limpar());

  function gesto({ tipo, traco }) {
    if (!m || m.pausado) return;
    fx.traco = { p: traco, ate: tempo + (m.modo === 'treino' ? 900 : 220), nome: NOMES[tipo] };
    if (m.fase === 'finalizar') {
      if (tipo === 'ZIGUEZAGUE') finalizar();
      return;
    }
    if (m.fase !== 'luta') return;
    const acao = MAPA[tipo];
    if (!acao) return;
    if (acao === 'supremo' && m.p.medidor < 100) aviso('BARRA INCOMPLETA', '#ffd21f', 700);
    m.p.comando(acao, tempo);
    licao(tipo);
  }

  function licao(tipo) {
    if (!m || m.modo !== 'treino' || LICOES[m.licao][0] !== tipo) return;
    m.licao = (m.licao + 1) % LICOES.length; Som.aviso();
    aviso('BOA!', '#39ff14', 600);
    if (LICOES[m.licao][0] === 'CIRCULO') m.p.medidor = 100;
  }

  function aviso(texto, cor = '#fff', ms = 900, tam = 54) { fx.textos = [{ texto, cor, ate: tempo + ms, ini: tempo, tam }]; }

  function faiscas(x, y, cor, n) {
    for (let i = 0; i < n; i++) {
      const a = Math.random() * 7, v = 120 + Math.random() * 520;
      fx.faiscas.push({ x, y, vx: Math.cos(a) * v, vy: Math.sin(a) * v, cor: i % 3 ? cor : '#fff', vida: 280 });
    }
  }

  /* ---------- Partida ---------- */
  function partida(cfg) {
    const { modo, eu = 'psycho', rival = 'bloco', nivel = 'normal', arena = 0 } = cfg;
    m = { cfg, modo, nivel, arena: ARENAS[arena % ARENAS.length], p: new Lutador(eu, 260, 1), o: new Lutador(rival, 700, -1),
      carta: modo === 'treino' ? null : CARTAS[Math.floor(Math.random() * CARTAS.length)],
      ia: modo === 'treino' ? null : new IA(nivel), round: 0, tiros: [], licao: 0, pausado: false, ondas: 0 };
    document.getElementById('menu').hidden = true;
    Som.iniciar(); Som.musica(true);
    novoRound();
  }

  function novoRound() {
    m.round++; m.p.reiniciar(260, 1); m.o.reiniciar(700, -1); m.p.carta = m.o.carta = m.carta || {}; m.tiros = []; m.relogio = 60000;
    m.fase = 'intro'; m.faseAte = tempo + 1900; leitor.limpar(); m.ia && (m.ia.guardaAte = 0);
    if (m.modo === 'sobrevivencia' && m.vidaGuardada) m.p.vida = m.vidaGuardada;
    aviso(m.modo === 'treino' ? 'TREINO' : m.modo === 'sobrevivencia' ? `ONDA ${m.ondas + 1}` : `ROUND ${m.round}`, '#c084fc', 1400, 76);
  }

  function fimDoRound(vencedor) {
    const perdedor = vencedor === m.p ? m.o : m.p;
    m.tiros = []; leitor.limpar(); m.p.guarda(false, tempo); m.o.guarda(false, tempo);
    const decisivo = m.modo === 'sobrevivencia' || vencedor.vitorias + 1 >= 2;
    // Finalização: só o jogador, no golpe que decide a luta, com a barra cheia.
    if (vencedor === m.p && decisivo && m.p.medidor >= 100 && perdedor.vida <= 0) {
      m.fase = 'finalizar'; m.faseAte = tempo + 4000; perdedor.y = CHAO; perdedor.vy = 0; perdedor.vx = 0; perdedor.mudar('dizzy');
      m.p.y = CHAO; m.p.mudar('idle');
      const lado = perdedor.x >= m.p.x ? 1 : -1;
      m.p.x = L / 2 - lado * 150; perdedor.x = L / 2 + lado * 150; m.p.lado = lado; perdedor.lado = -lado;
      aviso('FINALIZE!', '#ff3b5c', 4000, 84); Som.ko();
      return;
    }
    encerrar(vencedor);
  }

  function finalizar() {
    m.p.medidor = 0; m.fase = 'finalizacao'; m.faseAte = tempo + 2600; m.p.mudar('win');
    aviso(m.p.def.especiais.final, m.p.def.brilho, 2600, 70); Som.ko(); fx.tremor = 26; fx.flash = 1;
  }

  function encerrar(vencedor) {
    const perdedor = vencedor === m.p ? m.o : m.p;
    vencedor.vitorias++; perdedor.mudar('ko'); perdedor.y = CHAO; perdedor.vy = 0; vencedor.golpe = null; vencedor.y = CHAO; vencedor.vy = 0; vencedor.mudar('win');
    m.fase = 'fim'; m.faseAte = tempo + 2400; m.vencedor = vencedor; fx.parada = 260; fx.tremor = 18;
    aviso(perdedor.vida <= 0 ? 'K.O.!' : 'TEMPO!', '#ff6a1f', 2200, 120); Som.ko();
  }

  function depoisDoRound() {
    const venci = m.vencedor === m.p;
    if (m.modo === 'sobrevivencia') {
      if (!venci) return resultado('FIM DA LINHA', `Você venceu ${m.ondas} rivais. Recorde: ${recorde(m.ondas)}`);
      m.ondas++; recorde(m.ondas); m.vidaGuardada = Math.min(m.p.vidaMax, m.p.vida + 25);
      const ids = Object.keys(LUTADORES), medidor = m.p.medidor;
      m.o = new Lutador(ids[1 + (m.ondas % (ids.length - 1))], 700, -1);
      m.ia = new IA(m.ondas > 4 ? 'dificil' : m.ondas > 1 ? 'normal' : 'facil'); m.arena = ARENAS[m.ondas % 3];
      m.p.medidor = medidor; m.p.vitorias = 0; m.round = 0; return novoRound();
    }
    if (m.vencedor.vitorias < 2) return novoRound();
    if (m.modo === 'arcade') {
      const andar = m.cfg.andar;
      if (!venci) return resultado('DERROTA', `Andar ${andar + 1} de ${TORRE.length}`, [['Tentar de novo', () => partida(m.cfg)]]);
      if (andar + 1 < TORRE.length) return resultado('VITÓRIA', `Andar ${andar + 1} vencido`, [['Próximo andar', () => arcade(andar + 1)]]);
      return resultado('CAMPEÃO DA TORRE', 'O Psycho Duck manda no pedaço.');
    }
    resultado(venci ? 'VITÓRIA' : 'DERROTA', `${m.p.def.nome} ${m.p.vitorias} x ${m.o.vitorias} ${m.o.def.nome}`, [['Revanche', () => partida(m.cfg)]]);
  }

  function recorde(v) {
    let r = v;
    try { r = Math.max(v, Number(localStorage.getItem('pd_recorde') || 0)); localStorage.setItem('pd_recorde', r); } catch (e) {}
    return r;
  }

  const TORRE = [['lamina', 'facil'], ['tubo', 'normal'], ['bloco', 'normal'], ['psycho', 'dificil']];
  const arcade = andar => partida({ modo: 'arcade', andar, rival: TORRE[andar][0], nivel: TORRE[andar][1], arena: andar });

  /* ---------- Atualização ---------- */
  function simular(dt) {
    const { p, o } = m, eventos = [];
    if (m.fase === 'intro') {
      if (tempo >= m.faseAte) { m.fase = 'luta'; aviso('LUTE!', '#39ff14', 700, 100); Som.aviso(); }
      return;
    }
    if (m.fase === 'finalizar') { if (tempo >= m.faseAte) encerrar(p); p.atualizar(dt, o, tempo, eventos); o.atualizar(dt, p, tempo, eventos); return; }
    if (m.fase === 'finalizacao') {
      o.x += Math.sin(tempo / 30) * 2; o.y = Math.max(230, o.y - dt * 0.12);
      faiscas(o.x, o.y - 100, ['#39ff14', '#a855f7', '#ffd21f', '#22e6ff'][Math.floor(Math.random() * 4)], 4);
      if (tempo >= m.faseAte) encerrar(p);
      return;
    }
    if (m.fase === 'fim') {
      p.atualizar(dt * 0.6, o, tempo, eventos); o.atualizar(dt * 0.6, p, tempo, eventos);
      if (tempo >= m.faseAte) depoisDoRound();
      return;
    }
    if (m.ia) m.ia.pensar(o, p, m.tiros, dt, tempo);
    p.atualizar(dt, o, tempo, eventos); o.atualizar(dt, p, tempo, eventos);
    // Corpos não se atravessam no chão.
    if (!p.noAr && !o.noAr && Math.abs(p.x - o.x) < 86) {
      const s = p.x <= o.x ? 1 : -1, falta = (86 - Math.abs(p.x - o.x)) / 2;
      p.x = Math.max(Luta.MIN, Math.min(Luta.MAX, p.x - s * falta)); o.x = Math.max(Luta.MIN, Math.min(Luta.MAX, o.x + s * falta));
    }
    for (const e of eventos) {
      if (e.tipo === 'tiro') { m.tiros.push(e); Som.tiro(); }
      if (e.tipo === 'queda') { fx.tremor = 7; faiscas(e.x, CHAO, '#888', 8); }
    }
    for (const [a, b] of [[p, o], [o, p]]) if (a.alcanca(b)) bater(a, b, a.golpe, false, (a.x + b.x) / 2, b.y - (a.golpe.altura === 'baixo' ? 30 : 120));
    for (const tiro of m.tiros) {
      tiro.x += tiro.v * dt / 1000;
      const alvo = tiro.dono === p ? o : p;
      if (!tiro.fim && Math.abs(tiro.x - alvo.x) < 46 && Math.abs((alvo.y - 110) - tiro.y) < 90 && alvo.invencivel <= 0 && alvo.estado !== 'down') {
        tiro.fim = true; bater(tiro.dono, alvo, tiro.golpe, true, tiro.x, tiro.y);
      }
    }
    m.tiros = m.tiros.filter(t => !t.fim && t.x > -40 && t.x < L + 40);
    if (m.modo === 'treino') {
      if (o.estado === 'idle') { o.vida = o.vidaMax; if (Math.abs(o.x - p.x) > 320) o.x += (p.x > o.x ? 1 : -1) * dt * 0.15; }
      p.vida = p.vidaMax; if (LICOES[m.licao][0] === 'CIRCULO') p.medidor = 100;
      o.vida = Math.max(1, o.vida); return;
    }
    m.relogio -= dt;
    if (o.vida <= 0) return fimDoRound(p);
    if (p.vida <= 0) return fimDoRound(o);
    if (m.relogio <= 0) return encerrar(p.vida / p.vidaMax >= o.vida / o.vidaMax ? p : o);
  }

  function bater(a, b, g, projetil, x, y) {
    const escala = a === m.o ? DIFICULDADE[m.ia ? m.nivel : 'facil'].dano : 1;
    const r = impacto(a, b, g, tempo, escala, projetil);
    if (r === 'acerto') {
      const forte = g.dano >= 9;
      fx.parada = g.custo ? 180 : forte ? 110 : 60; fx.tremor = g.custo ? 22 : forte ? 9 : 3; if (forte) fx.flash = 0.5;
      faiscas(x, y, a.def.brilho, forte ? 22 : 10); forte ? Som.forte() : Som.leve();
      if (g.custo) aviso(a.def.especiais.supremo, a.def.brilho, 900);
    } else if (r === 'bloqueio') { fx.parada = 40; faiscas(x, y, '#9fd8ff', 6); Som.bloqueio(); }
    else if (r === 'parry') { fx.parada = 180; fx.flash = 0.6; faiscas(x, y, '#ffd21f', 18); Som.parry(); aviso('PARRY!', '#ffd21f', 600); }
    else if (r === 'contra') { fx.parada = 140; faiscas(x, y, b.def.brilho, 18); Som.forte(); aviso('CONTRA!', b.def.brilho, 600); }
  }

  /* ---------- Desenho ---------- */
  function barra(x, y, w, frac, cores, espelho) {
    c.save(); c.translate(x, y); if (espelho) c.scale(-1, 1);
    c.fillStyle = 'rgba(0,0,0,.6)'; c.beginPath(); c.moveTo(0, 0); c.lineTo(w, 0); c.lineTo(w - 12, 18); c.lineTo(-12, 18); c.fill();
    const g = c.createLinearGradient(0, 0, w, 0); g.addColorStop(0, cores[0]); g.addColorStop(1, cores[1]); c.fillStyle = g;
    const v = w * Math.max(0, frac);
    if (v > 0) { c.beginPath(); c.moveTo(0, 2); c.lineTo(v, 2); c.lineTo(v - 10, 16); c.lineTo(-10, 16); c.fill(); }
    c.restore();
  }
  function texto(t, x, y, tam, cor, alinhar = 'left') {
    c.font = `900 italic ${tam}px Impact, "sans-serif-condensed", sans-serif`; c.textAlign = alinhar;
    c.lineWidth = Math.max(3, tam / 9); c.strokeStyle = '#05030a'; c.lineJoin = 'round'; c.strokeText(t, x, y); c.fillStyle = cor; c.fillText(t, x, y);
  }

  function hud() {
    const { p, o } = m;
    const cara = (f, x) => {
      if (f.id === 'psycho' && retrato.complete && retrato.width) c.drawImage(retrato, x, 14, 54, 54);
      else { c.fillStyle = f.def.corpo; c.beginPath(); c.roundRect(x, 14, 54, 54, 14); c.fill(); texto(f.def.nome[0], x + 27, 52, 32, f.def.brilho, 'center'); }
    };
    cara(p, 14); cara(o, L - 68);
    barra(82, 22, 340, p.vida / p.vidaMax, ['#a855f7', '#39ff14']); barra(L - 82, 22, 340, o.vida / o.vidaMax, ['#ff2d6f', '#ffd21f'], true);
    barra(84, 46, 200, p.medidor / 100, ['#22e6ff', p.medidor >= 100 && tempo % 300 < 150 ? '#fff' : '#c084fc']);
    barra(L - 84, 46, 200, o.medidor / 100, ['#22e6ff', '#c084fc'], true);
    texto(p.def.nome, 84, 90, 22, '#fff'); texto(o.def.nome, L - 84, 90, 22, '#fff', 'right');
    for (let i = 0; i < 2; i++) {
      for (const [f, x] of [[p, 300 + i * 22], [o, 660 - i * 22]]) { c.fillStyle = i < f.vitorias ? '#ffd21f' : 'rgba(255,255,255,.2)'; c.beginPath(); c.arc(x, 56, 7, 0, 7); c.fill(); }
    }
    if (m.modo !== 'treino') texto(String(Math.max(0, Math.ceil(m.relogio / 1000))), L / 2, 50, 40, '#fff', 'center');
    if (p.combo > 1 && (o.estado === 'hitstun' || o.estado === 'launched')) { texto(`${p.combo} HITS`, 30, 170, 48, '#39ff14'); texto(`${p.comboDano} de dano`, 32, 198, 20, '#fff'); }
    if (p.medidor >= 100 && m.fase === 'luta') texto('○ PSYCHO PRONTO', 84, 116, 18, tempo % 400 < 200 ? '#39ff14' : '#c084fc');
    if (m.fase === 'finalizar') {
      texto('deslize  →  ←  →  sem soltar', L / 2, 440, 30, '#fff', 'center');
      texto(String(Math.ceil((m.faseAte - tempo) / 1000)), L / 2, 480, 32, '#ff3b5c', 'center');
    }
    if (m.modo === 'treino') {
      c.fillStyle = 'rgba(0,0,0,.6)'; c.beginPath(); c.roundRect(180, 484, 600, 44, 22); c.fill();
      texto(`${m.licao + 1}/${LICOES.length}  ${LICOES[m.licao][1]}`, L / 2, 514, 22, '#fff', 'center');
    }
  }

  function desenhar() {
    c.save();
    if (fx.tremor > 0.3) c.translate((Math.random() - 0.5) * fx.tremor, (Math.random() - 0.5) * fx.tremor);
    const arena = m ? m.arena : ARENAS[0];
    Desenho.arena(c, arena, tempo, fx.flash);
    if (m && m.fase !== 'luta' && m.fase !== 'fim') {
      c.save(); c.font = '900 330px Impact, "sans-serif-condensed", sans-serif'; c.textAlign = 'center';
      c.fillStyle = m.fase === 'intro' ? '#ff2d4f' : '#7c1fd6'; c.globalAlpha = 0.82; c.fillText('PSYCHO', L / 2, 410); c.restore();
    }
    if (m) {
      const { p, o } = m;
      // Reflexo no chão molhado
      c.save(); c.beginPath(); c.rect(-20, 442, L + 40, 100); c.clip(); c.translate(0, 2 * CHAO); c.scale(1, -1); c.globalAlpha = 0.18;
      Desenho.lutador(c, p, tempo, true); Desenho.lutador(c, o, tempo, true); c.restore();
      for (const f of [o, p]) { c.fillStyle = 'rgba(0,0,0,.5)'; c.beginPath(); c.ellipse(f.x, CHAO + 4, 52, 9, 0, 0, 7); c.fill(); }
      Desenho.lutador(c, o, tempo); Desenho.lutador(c, p, tempo);
      for (const t of m.tiros) {
        c.save(); c.shadowColor = t.dono.def.brilho; c.shadowBlur = 24; c.fillStyle = t.dono.def.detalhe; c.beginPath(); c.arc(t.x, t.y, 24, 0, 7); c.fill();
        Desenho.espiral(c, t.x, t.y, 26, tempo / 50, t.dono.def.brilho); c.restore();
      }
      if (m.fase === 'finalizacao') for (let i = 0; i < 3; i++) Desenho.espiral(c, o.x, o.y - 100, 90 + i * 45, tempo / (90 + i * 30), ['#39ff14', '#a855f7', '#ffd21f'][i]);
    }
    for (const f of fx.faiscas) { c.strokeStyle = f.cor; c.lineWidth = 3.5; c.beginPath(); c.moveTo(f.x, f.y); c.lineTo(f.x - f.vx * 0.03, f.y - f.vy * 0.03); c.stroke(); }
    if (arena.chuva) Desenho.chuva(c, tempo);
    c.restore();
    if (!m) return;
    if (fx.traco && tempo < fx.traco.ate) {
      c.strokeStyle = m.modo === 'treino' ? '#39ff14' : 'rgba(192,132,252,.55)'; c.lineWidth = m.modo === 'treino' ? 7 : 4; c.lineCap = 'round';
      c.beginPath(); fx.traco.p.forEach((q, i) => i ? c.lineTo(q.x, q.y) : c.moveTo(q.x, q.y)); c.stroke();
      if (m.modo === 'treino') texto(fx.traco.nome, L / 2, 140, 24, '#39ff14', 'center');
    }
    hud();
    if (m.fase === 'intro' && m.carta) {
      c.save(); c.translate(L / 2, 380); c.rotate(-0.05);
      c.fillStyle = '#0d0a14'; c.strokeStyle = m.carta.cor; c.lineWidth = 6; c.beginPath(); c.roundRect(-170, -56, 340, 112, 18); c.fill(); c.stroke();
      texto(m.carta.nome, 0, 0, 38, m.carta.cor, 'center'); texto(m.carta.texto, 0, 36, 20, '#fff', 'center'); c.restore();
    }
    for (const a of fx.textos) if (tempo < a.ate) {
      const e = 1 + Math.max(0, 1 - (tempo - a.ini) / 140) * 0.7;
      c.save(); c.translate(L / 2, m.fase === 'luta' || m.fase === 'fim' ? 270 : 160); c.scale(e, e); c.rotate(-0.04); texto(a.texto, 0, 0, a.tam, a.cor, 'center'); c.restore();
    }
  }

  function quadro(agora) {
    const dt = Math.min(33, agora - anterior); anterior = agora;
    if (!m || !m.pausado) {
      leitor.atualizar(agora);
      // Hitstop: o mundo congela por alguns milissegundos no impacto.
      if (fx.parada > 0) fx.parada -= dt;
      else {
        tempo += dt; if (m) simular(dt);
        for (const f of fx.faiscas) { f.x += f.vx * dt / 1000; f.y += f.vy * dt / 1000; f.vy += dt * 1.2; f.vida -= dt; }
        fx.faiscas = fx.faiscas.filter(f => f.vida > 0);
      }
      fx.tremor *= Math.pow(0.99, dt); fx.flash = Math.max(0, fx.flash - dt / 260);
    }
    desenhar();
    requestAnimationFrame(quadro);
  }

  /* ---------- Menus (únicos lugares com botões; na luta não há nenhum) ---------- */
  const menu = document.getElementById('menu');
  function mostrar(titulo, sub, botoes) {
    menu.hidden = false; menu.innerHTML = '';
    const h = document.createElement('h1'); h.textContent = titulo; const s = document.createElement('p'); s.textContent = sub;
    const lista = document.createElement('div'); lista.className = 'opcoes';
    for (const [rotulo, acao, info] of botoes) {
      const b = document.createElement('button'); b.textContent = rotulo;
      if (info) { const i = document.createElement('small'); i.textContent = info; b.appendChild(i); }
      b.onclick = () => { Som.iniciar(); acao(); }; lista.appendChild(b);
    }
    menu.append(h, s, lista);
  }
  function principal() {
    m = null; Som.musica(false); fx.textos = []; fx.faiscas = [];
    mostrar('PSYCHO DUCK', 'Sem botões. Só os seus dedos.', [
      ['Arcade', () => arcade(0), 'torre com 4 lutas'], ['Versus', () => escolher(), 'contra o aparelho'],
      ['Treino', () => partida({ modo: 'treino', rival: 'tubo' }), 'aprenda os gestos'],
      ['Sobrevivência', () => partida({ modo: 'sobrevivencia', rival: 'lamina' }), 'a vida não enche'],
      ['Gestos', gestos, 'lista completa'], [Som.ligado ? 'Som: ligado' : 'Som: mudo', () => { Som.ligado = !Som.ligado; principal(); }],
    ]);
  }
  function escolher() {
    const lutadores = f => Object.entries(LUTADORES).map(([id, d]) => [d.nome, () => f(id), d.estilo]);
    mostrar('SEU LUTADOR', 'Versus', lutadores(eu => mostrar('O RIVAL', 'Versus', lutadores(rival =>
      mostrar('DIFICULDADE', 'Versus', Object.entries(DIFICULDADE).map(([nivel, d]) =>
        [d.nome, () => partida({ modo: 'versus', eu, rival, nivel, arena: Math.floor(Math.random() * 3) })]))))));
  }
  function gestos() {
    mostrar('GESTOS', 'Dois dedos ou dedo parado: guarda. Guarda no instante do golpe: parry. Finalização: → ← → com a barra cheia.',
      [...LICOES.map(([, t]) => { const [a, b] = t.split(': '); return [a, () => {}, b]; }), ['Voltar', principal]]);
  }
  function resultado(titulo, sub, extras = []) { m.pausado = true; Som.musica(false); mostrar(titulo, sub, [...extras, ['Menu', principal]]); }

  // Voltar do Android (ou Esc): pausa sem precisar de botão na luta.
  window.voltar = function () {
    if (!m) { if (menu.querySelector('h1').textContent === 'PSYCHO DUCK') return false; principal(); return true; }
    if (m.pausado) principal();
    else { m.pausado = true; leitor.limpar(); mostrar('PAUSA', 'Toque em continuar', [['Continuar', () => { m.pausado = false; menu.hidden = true; }], ['Menu', principal]]); }
    return true;
  };
  addEventListener('keydown', e => { if (e.key === 'Escape') window.voltar(); });
  document.addEventListener('visibilitychange', () => { if (document.hidden && m && !m.pausado) window.voltar(); if (document.hidden) Som.musica(false); });

  // Gancho para testes automáticos.
  window.PD = { partida, get m() { return m; }, gesto };
  principal();
  requestAnimationFrame(quadro);
})();
