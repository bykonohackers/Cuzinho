/* Máquina de estados do lutador e regras de impacto. */
(function (G) {
  const D = typeof module !== 'undefined' ? require('./dados.js') : G.Dados;
  const CHAO = 440, GRAV = 2100, MIN = 60, MAX = 900, PARRY_MS = 150, BUFFER_MS = 320;
  // Estados: idle, dash, jump, attack, special, guard, blockstun, hitstun, launched, down, dizzy, ko, win
  const LIVRE = new Set(['idle', 'guard', 'dash']);

  class Lutador {
    constructor(id, x, lado) {
      this.id = id; this.def = D.LUTADORES[id];
      this.vidaMax = this.def.vida; this.medidor = 0; this.vitorias = 0; this.carta = {};
      this.reiniciar(x, lado);
    }
    reiniciar(x, lado) {
      Object.assign(this, { x, y: CHAO, vx: 0, vy: 0, lado, vida: this.vidaMax, estado: 'idle', t: 0, dur: 0, golpe: null,
        acertou: false, segurando: false, guardaEm: -1e9, fila: null, combo: 0, comboDano: 0, juggle: 0, invencivel: 0, aereos: 0 });
    }
    get noAr() { return this.y < CHAO - 1; }
    mudar(estado, dur = 0) { this.estado = estado; this.t = 0; this.dur = dur; if (estado !== 'attack' && estado !== 'special') this.golpe = null; }

    /** Recebe um comando; se não puder agir agora, guarda no buffer. */
    comando(acao, agora) { this.fila = { acao, ate: agora + BUFFER_MS }; this._tentar(agora); }

    guarda(v, agora) {
      this.segurando = v;
      if (v) this.guardaEm = agora;
      if (v && this.estado === 'idle') this.mudar('guard');
      if (!v && this.estado === 'guard') this.mudar('idle');
    }

    _podeAgir(acao) {
      if (LIVRE.has(this.estado)) return true;
      if (this.estado === 'jump') return acao === 'aereo' && this.aereos < 3;
      if ((this.estado === 'attack' || this.estado === 'special') && this.acertou) {
        // Cancel: só depois de acertar, e só para algo de nível maior (ou aéreo em sequência).
        if (acao === 'pulo') return !!this.golpe.lanca;
        const g = D.GOLPES[acao];
        if (!g) return false;
        if (acao === 'aereo') return this.noAr && this.aereos < 3 && this.t > this.golpe.ini + 40;
        return g.nivel > this.golpe.nivel;
      }
      return false;
    }

    _tentar(agora) {
      const f = this.fila;
      if (!f) return;
      if (agora > f.ate) { this.fila = null; return; }
      let acao = f.acao;
      if (this.noAr && ['jab', 'pesado', 'lancador', 'rasteira', 'investida'].includes(acao)) acao = 'aereo';
      if (!this._podeAgir(acao)) return;
      this.fila = null;
      if (acao === 'pulo') { this.vy = -820; this.vx = this.lado * 150; this.y = Math.min(this.y, CHAO - 2); this.aereos = 0; this.mudar('jump'); return; }
      if (acao === 'dash' || acao === 'recuo') {
        const s = acao === 'dash' ? 1 : -1;
        this.vx = s * this.lado * 720 * this.def.vel * (this.carta.dash || 1); this.mudar('dash', 190);
        if (acao === 'recuo') this.invencivel = 110;
        return;
      }
      const g = D.GOLPES[acao];
      if (!g) return;
      if (g.custo) { if (this.medidor < g.custo) return; this.medidor -= g.custo; }
      if (acao === 'aereo') { if (!this.noAr) return; this.aereos++; this.vy = Math.min(this.vy, -g.sustenta); }
      const especial = g.nivel >= 3;
      this.mudar(especial ? 'special' : 'attack', g.ini + g.ativo + g.rec);
      this.golpe = { ...g, chave: acao }; this.acertou = false; this.saiuTiro = false;
      if (g.invencivel) this.invencivel = g.invencivel;
      if (!this.noAr) this.vx = 0;
    }

    atualizar(dt, outro, agora, eventos) {
      this.t += dt; this.invencivel = Math.max(0, this.invencivel - dt);
      const s = dt / 1000, g = this.golpe;
      if (LIVRE.has(this.estado) && this.estado !== 'dash' && outro) this.lado = outro.x >= this.x ? 1 : -1;
      if (g) {
        const ativo = this.t >= g.ini && this.t < g.ini + g.ativo;
        if (ativo && g.avanco && !this.acertou && Math.abs(outro.x - this.x) > 80) this.x += this.lado * g.avanco * s;
        if (ativo && g.pulo && !this.noAr && !this.pulou) { this.vy = -g.pulo; this.y = CHAO - 2; this.pulou = true; }
        if (ativo && g.tiro && !this.saiuTiro) {
          this.saiuTiro = true;
          eventos.push({ tipo: 'tiro', dono: this, golpe: g, x: this.x + this.lado * 60, y: this.y - 110, v: this.lado * g.tiro * (this.def.tiroExtra || 1) });
        }
      } else this.pulou = false;

      if (this.noAr || this.vy < 0) {
        this.vy += GRAV * (this.carta.gravidade || 1) * s * (this.estado === 'launched' ? 0.82 + this.juggle * 0.12 : 1);
        this.y += this.vy * s;
        if (this.y >= CHAO) {
          this.y = CHAO; this.vy = 0; this.vx = 0; this.aereos = 0;
          if (this.estado === 'launched') { this.mudar('down', 620); eventos.push({ tipo: 'queda', x: this.x }); }
          else if (this.estado === 'jump' || (this.golpe && this.golpe.chave === 'aereo')) this.mudar('idle');
        }
      }
      this.x += this.vx * s;
      if (!this.noAr && this.estado !== 'dash') this.vx *= Math.pow(0.001, s);
      this.x = Math.max(MIN, Math.min(MAX, this.x));

      if (this.dur && this.t >= this.dur) {
        if (this.estado === 'down') { this.invencivel = 350; this.juggle = 0; this.mudar(this.segurando ? 'guard' : 'idle'); }
        else if (['attack', 'special', 'dash', 'hitstun', 'blockstun'].includes(this.estado)) {
          if (this.estado === 'dash') this.vx = 0;
          this.mudar(this.noAr ? 'jump' : this.segurando ? 'guard' : 'idle');
        }
      }
      if (this.estado === 'idle' && this.segurando) this.mudar('guard');
      this._tentar(agora);
    }

    /** Há um golpe ativo encostando no alvo? */
    alcanca(alvo) {
      const g = this.golpe;
      if (!g || this.acertou || !g.alcance) return false;
      if (this.t < g.ini || this.t >= g.ini + g.ativo) return false;
      const dx = (alvo.x - this.x) * this.lado;
      return dx > -30 && dx <= g.alcance && Math.abs(alvo.y - this.y) < 170;
    }
  }

  /** Aplica um golpe. Devolve 'nada', 'parry', 'contra', 'bloqueio' ou 'acerto'. */
  function impacto(atacante, alvo, g, agora, escala = 1, projetil = false) {
    if (alvo.invencivel > 0 || alvo.estado === 'ko' || alvo.estado === 'down') return 'nada';
    atacante.acertou = true;
    const lado = atacante.x <= alvo.x ? 1 : -1;
    if (alvo.golpe && alvo.golpe.contra && alvo.t >= alvo.golpe.ini && alvo.t < alvo.golpe.ini + alvo.golpe.ativo && !projetil) {
      const c = alvo.golpe; alvo.mudar('idle'); atacante.invencivel = 0;
      impacto(alvo, atacante, { ...c, contra: false }, agora, 1);
      return 'contra';
    }
    if (alvo.estado === 'guard' || alvo.estado === 'blockstun') {
      // A guarda cobre todas as alturas; bloquear ainda tira um pouco de vida.
      if (agora - alvo.guardaEm <= PARRY_MS) {
        alvo.medidor = Math.min(100, alvo.medidor + 18);
        if (!projetil) atacante.mudar('hitstun', 520);
        return 'parry';
      }
      alvo.vida = Math.max(1, alvo.vida - Math.ceil(g.dano * escala * 0.15));
      alvo.mudar('blockstun', g.atordoa * 0.55);
      alvo.vx = lado * g.empurra * 1.1;
      atacante.medidor = Math.min(100, atacante.medidor + 3);
      return 'bloqueio';
    }
    const seguindo = alvo.estado === 'hitstun' || alvo.estado === 'launched';
    atacante.combo = seguindo ? atacante.combo + 1 : 1;
    const reducao = Math.max(0.35, 1 - (atacante.combo - 1) * 0.11);
    const dano = Math.max(1, Math.round(g.dano * atacante.def.forca * reducao * escala * (atacante.carta.dano || 1)));
    atacante.comboDano = seguindo ? atacante.comboDano + dano : dano;
    alvo.vida = Math.max(0, alvo.vida - dano);
    atacante.medidor = Math.min(100, atacante.medidor + (g.custo ? 0 : dano * 1.5 * (atacante.carta.barra || 1)));
    alvo.medidor = Math.min(100, alvo.medidor + dano * 0.9);
    alvo.segurando = false; alvo.lado = -lado; alvo.fila = null;
    if (g.lanca || alvo.noAr) {
      alvo.juggle++;
      // Limite de juggle: depois de 5 golpes o alvo despenca.
      alvo.vy = alvo.juggle > 5 ? 500 : -(g.lanca || 380);
      alvo.y = Math.min(alvo.y, CHAO - 2);
      alvo.vx = lado * g.empurra * 0.5;
      alvo.mudar('launched');
    } else if (g.derruba) { alvo.vx = lado * g.empurra; alvo.mudar('down', 700); }
    else { alvo.vx = lado * g.empurra; alvo.mudar('hitstun', g.atordoa); }
    return 'acerto';
  }

  const api = { Lutador, impacto, CHAO, MIN, MAX };
  if (typeof module !== 'undefined') module.exports = api; else G.Luta = api;
})(this);
