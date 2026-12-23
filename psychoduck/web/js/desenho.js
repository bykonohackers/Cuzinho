/* Arte feita em canvas: arenas, lutadores estilo designer toy, efeitos. */
(function (G) {
  const L = 960, A = 540, ESCALA = 1.22;
  const rand = n => { const x = Math.sin(n * 91.7) * 43758.5; return x - Math.floor(x); };

  function arena(c, a, t, flash) {
    const g = c.createLinearGradient(0, 0, 0, 440);
    g.addColorStop(0, a.ceu[0]); g.addColorStop(1, a.ceu[1]);
    c.fillStyle = g; c.fillRect(-20, -20, L + 40, 480);
    // Lua / letreiro
    c.fillStyle = a.luz; c.globalAlpha = 0.25; c.beginPath(); c.arc(480, 150, 120 + Math.sin(t / 900) * 6, 0, 7); c.fill(); c.globalAlpha = 1;
    for (let camada = 0; camada < 2; camada++) {
      for (let i = 0; i < 14; i++) {
        const w = 60 + rand(i + camada * 30) * 60, h = 90 + rand(i * 3 + camada) * (camada ? 120 : 210), x = i * 76 - 30 + camada * 30;
        c.fillStyle = camada ? '#0b0714' : 'rgba(12,8,28,0.65)';
        c.fillRect(x, 440 - h, w, h);
        for (let j = 0; j < 12; j++) if (rand(i * 17 + j + camada * 7) > 0.55) {
          c.fillStyle = j % 3 ? a.luz : a.luz2; c.globalAlpha = 0.55;
          c.fillRect(x + 8 + (j % 3) * (w / 3.4), 452 - h + Math.floor(j / 3) * 26, 8, 10); c.globalAlpha = 1;
        }
      }
    }
    c.save(); c.translate(150, 190); c.rotate(-0.08); c.font = '900 30px Impact, sans-serif'; c.fillStyle = a.luz2;
    c.shadowColor = a.luz2; c.shadowBlur = 18; c.fillText('PSYCHO', 0, 0); c.fillStyle = a.luz; c.fillText('DUCK ★', 20, 34); c.restore();
    const piso = c.createLinearGradient(0, 440, 0, A);
    piso.addColorStop(0, a.chao); piso.addColorStop(1, '#000');
    c.fillStyle = piso; c.fillRect(-20, 440, L + 40, A - 420);
    for (let i = 0; i < 9; i++) { c.fillStyle = i % 2 ? a.luz : a.luz2; c.globalAlpha = 0.09; c.fillRect(i * 115 + Math.sin(t / 700 + i) * 8, 444, 46, 96); }
    c.globalAlpha = 1; c.fillStyle = a.luz; c.fillRect(-20, 440, L + 40, 2);
    if (flash > 0) { c.fillStyle = a.luz2; c.globalAlpha = flash * 0.35; c.fillRect(-20, -20, L + 40, A + 40); c.globalAlpha = 1; }
  }

  function chuva(c, t) {
    c.strokeStyle = 'rgba(180,200,255,0.28)'; c.lineWidth = 1; c.beginPath();
    for (let i = 0; i < 90; i++) {
      const x = (rand(i) * L + t * 0.12) % L, y = (rand(i + 99) * A + t * 0.9) % A;
      c.moveTo(x, y); c.lineTo(x - 4, y + 16);
    }
    c.stroke();
  }

  function osso(c, x1, y1, x2, y2, w, cor) {
    c.lineCap = 'round';
    c.strokeStyle = '#05030a'; c.lineWidth = w + 7; c.beginPath(); c.moveTo(x1, y1); c.lineTo(x2, y2); c.stroke();
    c.strokeStyle = cor; c.lineWidth = w; c.stroke();
  }
  function bola(c, x, y, rx, ry, cor) {
    c.beginPath(); c.ellipse(x, y, rx, ry, 0, 0, 7); c.fillStyle = cor; c.fill(); c.lineWidth = 4; c.strokeStyle = '#05030a'; c.stroke();
  }
  function espiral(c, x, y, r, giro, cor) {
    c.strokeStyle = cor; c.lineWidth = 2.5; c.beginPath();
    for (let i = 0; i <= 50; i++) { const a = i / 50 * 15 + giro, k = r * i / 50; i ? c.lineTo(x + Math.cos(a) * k, y + Math.sin(a) * k) : c.moveTo(x, y); }
    c.stroke();
  }

  function cabeca(c, d, t, atingido) {
    if (d.tipo === 'tv') {
      c.fillStyle = d.corpo; c.strokeStyle = '#05030a'; c.lineWidth = 5;
      c.beginPath(); c.roundRect(-38, -34, 78, 62, 14); c.fill(); c.stroke();
      c.fillStyle = '#06232a'; c.fillRect(-28, -25, 58, 44);
      c.strokeStyle = d.detalhe; c.lineWidth = 3; c.beginPath();
      for (let x = -26; x <= 26; x += 4) c.lineTo(x, atingido ? Math.random() * 30 - 18 : Math.sin(x / 7 + t / 120) * 8 - 3);
      c.stroke(); osso(c, -8, -34, -24, -58, 4, d.brilho); osso(c, 10, -34, 26, -60, 4, d.brilho);
      return;
    }
    if (d.tipo === 'tanque') {
      c.fillStyle = d.corpo; c.strokeStyle = '#05030a'; c.lineWidth = 5;
      c.beginPath(); c.roundRect(-34, -30, 72, 54, 20); c.fill(); c.stroke();
      bola(c, 36, -20, 9, 20, d.detalhe);
      c.fillStyle = atingido ? '#fff' : d.brilho; c.fillRect(4, -12, 32, 9);
      return;
    }
    if (d.tipo === 'gata') {
      for (const s of [-1, 1]) { c.fillStyle = d.corpo; c.beginPath(); c.moveTo(s * 10, -22); c.lineTo(s * 32, -56); c.lineTo(s * 36, -12); c.closePath(); c.fill(); c.lineWidth = 4; c.strokeStyle = '#05030a'; c.stroke(); }
      bola(c, 0, 0, 36, 32, d.corpo);
      bola(c, 14, -3, 10, 12, atingido ? '#fff' : d.brilho); c.fillStyle = '#05030a'; c.fillRect(13, -12, 3, 18);
      osso(c, -20, -14, 6, -18, 7, d.detalhe);
      return;
    }
    // Psycho Duck: pato violeta com moicano, olho em espiral e bico lilás.
    c.fillStyle = d.brilho; c.strokeStyle = '#05030a'; c.lineWidth = 4;
    c.beginPath(); c.moveTo(-20, -26); c.lineTo(-26, -58); c.lineTo(-6, -40); c.lineTo(2, -64); c.lineTo(10, -38); c.lineTo(28, -50); c.lineTo(18, -24); c.closePath(); c.fill(); c.stroke();
    bola(c, 0, 0, 38, 34, d.corpo);
    bola(c, 2, -8, 10, 13, '#fff'); c.fillStyle = '#05030a'; c.beginPath(); c.arc(5, -7, atingido ? 2 : 4, 0, 7); c.fill();
    bola(c, 24, -10, 15, 16, '#fff'); espiral(c, 24, -10, 13, t / 110, '#2a1650');
    c.fillStyle = d.detalhe; c.beginPath(); c.moveTo(6, 8); c.quadraticCurveTo(44, -2, 66, 12); c.quadraticCurveTo(48, 22, 14, 18); c.closePath(); c.fill(); c.stroke();
    c.fillStyle = '#c084fc'; c.beginPath(); c.moveTo(14, 20); c.quadraticCurveTo(38, atingido ? 42 : 30, 56, 21); c.quadraticCurveTo(36, 24, 14, 20); c.fill(); c.stroke();
  }

  /** Esqueleto simples animado por pose; origem nos pés, olhando para a direita. */
  function lutador(c, f, t, sombra) {
    const d = f.def, g = f.golpe, gordo = d.tipo === 'tanque' ? 1.35 : d.tipo === 'gata' ? 0.82 : 1;
    let ext = 0;
    if (g) ext = f.t < g.ini ? -0.35 * (f.t / g.ini) : f.t < g.ini + g.ativo ? 1 : Math.max(0, 1 - (f.t - g.ini - g.ativo) / g.rec);
    const resp = Math.sin(t / 260 + f.x) * 3;
    let quadril = [0, -72], peito = [4, -122 + resp], cab = [10, -168 + resp], giro = 0;
    let maoF = [42, -118 + resp], maoT = [14, -100 + resp], peF = [34, 0], peT = [-32, 0];
    const pose = g ? g.pose : null, e = f.estado;
    if (pose === 'soco') { maoF = [42 + 78 * ext, -124]; peito = [4 + 18 * ext, -120]; cab = [10 + 20 * ext, -164]; peF = [34 + 16 * ext, 0]; }
    if (pose === 'gancho') { maoF = [46 + 26 * ext, -92 - 120 * Math.max(0, ext)]; peito = [8, -122 - 8 * ext]; }
    if (pose === 'rasteira') { quadril = [-8, -38]; peito = [-18, -82]; cab = [-18, -124]; peF = [34 + 90 * ext, -6]; maoF = [18, -40]; }
    if (pose === 'chute') { peF = [42 + 62 * ext, -52 - 30 * ext]; peT = [-30, -34]; maoF = [-10, -140]; }
    if (pose === 'lanca') { maoF = [30 + 62 * ext, -112]; maoT = [30 + 52 * ext, -96]; }
    if (pose === 'supremo') { giro = f.t > g.ini ? Math.sin(f.t / 40) * 0.25 : 0; maoF = [56 + 40 * ext, -150]; maoT = [56 + 40 * ext, -80]; cab = [16, -168]; }
    if (e === 'guard' || e === 'blockstun' || pose === 'guarda') { maoF = [34, -150]; maoT = [30, -118]; peito = [-4, -118]; }
    if (e === 'dash') { peito = [f.vx * f.lado > 0 ? 24 : -20, -112]; cab = [f.vx * f.lado > 0 ? 36 : -26, -154]; }
    if (e === 'jump') { peF = [30, -28]; peT = [-28, -18]; }
    if (e === 'hitstun') { peito = [-20, -116]; cab = [-34, -156]; maoF = [-2, -90]; maoT = [-44, -96]; }
    if (e === 'launched') { giro = -0.9; }
    if (e === 'down' || e === 'ko') { giro = -Math.PI / 2; }
    if (e === 'dizzy') { const v = Math.sin(t / 180) * 16; peito = [v, -112]; cab = [v * 1.6, -154]; maoF = [v + 26, -70]; maoT = [v - 26, -70]; }
    if (e === 'win') { maoF = [46, -206]; maoT = [-44, -100]; }

    c.save();
    c.translate(f.x, f.y); c.scale(f.lado * ESCALA * (d.tipo === 'gata' ? 0.95 : 1), ESCALA);
    if (e === 'down' || e === 'ko') c.translate(70, -30);
    if (giro) { c.translate(0, -70); c.rotate(giro); c.translate(0, 70); }
    if (f.invencivel > 0 && !sombra) c.globalAlpha = 0.6;
    const escuro = d.tipo === 'tanque' ? '#2c303a' : '#160c2c';
    osso(c, quadril[0] - 8, quadril[1], peT[0], peT[1] - 8, 18 * gordo, escuro);
    osso(c, peito[0] - 12, peito[1], maoT[0], maoT[1], 15 * gordo, escuro);
    bola(c, peT[0] + 8, peT[1] - 6, 19, 9, d.detalhe);
    osso(c, quadril[0], quadril[1], peito[0], peito[1], 44 * gordo, d.corpo);
    osso(c, quadril[0] - 14, quadril[1], quadril[0] + 14, quadril[1], 12, d.brilho);
    osso(c, peito[0] - 10, peito[1] - 8, quadril[0] + 6, quadril[1] - 10, 7, d.detalhe);
    osso(c, quadril[0] + 10, quadril[1], peF[0], peF[1] - 8, 20 * gordo, d.corpo);
    bola(c, peF[0] + 9, peF[1] - 6, 21, 10, d.detalhe);
    c.save(); c.translate(cab[0], cab[1]); cabeca(c, d, t, e === 'hitstun' || e === 'launched' || e === 'ko' || e === 'dizzy'); c.restore();
    osso(c, peito[0] + 12, peito[1], maoF[0], maoF[1], 16 * gordo, d.corpo);
    bola(c, maoF[0], maoF[1], 15 * gordo, 14 * gordo, d.detalhe);
    if (d.tipo === 'gata') { osso(c, maoF[0], maoF[1], maoF[0] + 46, maoF[1] - 14, 4, d.brilho); }
    // Rastro do golpe
    if (g && ext === 1 && !sombra && g.pose !== 'guarda' && g.pose !== 'lanca') {
      const p = g.pose === 'chute' || g.pose === 'rasteira' ? peF : maoF;
      c.strokeStyle = d.brilho; c.lineWidth = 9; c.globalAlpha = 0.6; c.shadowColor = d.brilho; c.shadowBlur = 16;
      c.beginPath();
      if (g.pose === 'gancho') c.arc(p[0] - 40, p[1] + 50, 72, -1.4, 0.5); else c.arc(p[0] - 46, p[1], 58, -1, 1);
      c.stroke();
    }
    c.restore();
  }

  G.Desenho = { arena, chuva, lutador, espiral, L, A };
})(this);
