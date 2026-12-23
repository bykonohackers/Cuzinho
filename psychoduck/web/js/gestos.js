/* Reconhecedor de gestos. Não depende do DOM, para poder ser testado. */
(function (G) {
  const CFG = { toque: 18, longo: 250, segurar: 230, duploMs: 330, passo: 14 };

  // Transforma o traço em direções F (frente), B (trás), U, D, juntando repetições.
  function direcoes(p, lado) {
    const out = [];
    let ax = p[0].x, ay = p[0].y;
    for (const q of p) {
      const dx = (q.x - ax) * lado, dy = q.y - ay, d = Math.hypot(dx, dy);
      if (d < CFG.passo) continue;
      const dir = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 'F' : 'B') : (dy > 0 ? 'D' : 'U');
      const u = out[out.length - 1];
      if (u && u.dir === dir) u.len += d; else out.push({ dir, len: d });
      ax = q.x; ay = q.y;
    }
    const total = out.reduce((s, o) => s + o.len, 0);
    const limpos = [];
    for (const o of out) {
      if (o.len < total * 0.14 && out.length > 1) continue;
      const u = limpos[limpos.length - 1];
      if (u && u.dir === o.dir) u.len += o.len; else limpos.push({ ...o });
    }
    return limpos.map(o => o.dir).join('');
  }

  // Soma das mudanças de ângulo: perto de 2π quando o dedo desenha um círculo.
  function giro(p) {
    const pts = [p[0]];
    for (const q of p) { const u = pts[pts.length - 1]; if (Math.hypot(q.x - u.x, q.y - u.y) >= CFG.passo) pts.push(q); }
    let soma = 0, ant = null;
    for (let i = 1; i < pts.length; i++) {
      const a = Math.atan2(pts[i].y - pts[i - 1].y, pts[i].x - pts[i - 1].x);
      if (ant !== null) soma += Math.atan2(Math.sin(a - ant), Math.cos(a - ant));
      ant = a;
    }
    return Math.abs(soma);
  }

  /** p: [{x,y,t}], lado: +1 se o oponente está à direita. */
  function classificar(p, lado) {
    const a = p[0], b = p[p.length - 1];
    let comprimento = 0, maior = 0;
    for (let i = 1; i < p.length; i++) comprimento += Math.hypot(p[i].x - p[i - 1].x, p[i].y - p[i - 1].y);
    for (const q of p) maior = Math.max(maior, Math.hypot(q.x - a.x, q.y - a.y));
    if (maior < CFG.toque) return 'TOQUE';
    const fecha = Math.hypot(b.x - a.x, b.y - a.y);
    if (giro(p) > 4.4 && fecha < comprimento * 0.4 && comprimento > 160) return 'CIRCULO';
    const d = direcoes(p, lado);
    if (d === 'FBF') return 'ZIGUEZAGUE';
    if (d === 'DF' || d === 'DFU') return 'MEIALUA';
    if (d === 'DB' || d === 'DBU') return 'MEIALUA_TRAS';
    if (d === 'DU') return 'GANCHO';
    const dx = (b.x - a.x) * lado, dy = b.y - a.y;
    const longo = maior >= CFG.longo;
    if (Math.abs(dx) >= Math.abs(dy)) return dx > 0 ? (longo ? 'FRENTE_LONGO' : 'FRENTE') : 'TRAS';
    return dy < 0 ? (longo ? 'CIMA_LONGO' : 'CIMA') : 'BAIXO';
  }

  /** Acompanha os dedos. saida({tipo, traco}) e guarda(true|false). */
  class Leitor {
    constructor(saida, guarda, lado) {
      this.saida = saida; this.guarda = guarda; this.lado = lado;
      this.dedos = new Map(); this.defendendo = false; this.ultimaFrente = -1e9;
    }
    baixar(id, x, y, t) {
      this.dedos.set(id, { p: [{ x, y, t }], usado: false });
      if (this.dedos.size >= 2) { for (const d of this.dedos.values()) d.usado = true; this._guardar(true); }
    }
    mover(id, x, y, t) { const d = this.dedos.get(id); if (d) d.p.push({ x, y, t }); }
    soltar(id, x, y, t) {
      const d = this.dedos.get(id);
      if (!d) return;
      this.dedos.delete(id);
      d.p.push({ x, y, t });
      if (this.defendendo) { if (this.dedos.size === 0) this._guardar(false); if (d.usado) return; }
      if (d.usado) return;
      let tipo = classificar(d.p, this.lado());
      // Dois deslizes curtos para a frente em sequência viram a investida.
      if (tipo === 'FRENTE') {
        if (t - this.ultimaFrente < CFG.duploMs) { tipo = 'DUPLO'; this.ultimaFrente = -1e9; } else this.ultimaFrente = t;
      }
      this.saida({ tipo, traco: d.p });
    }
    /** Chamar a cada quadro: dedo parado por um tempo vira guarda. */
    atualizar(t) {
      if (this.defendendo || this.dedos.size !== 1) return;
      const d = this.dedos.values().next().value, a = d.p[0];
      if (t - a.t >= CFG.segurar && d.p.every(q => Math.hypot(q.x - a.x, q.y - a.y) < CFG.toque)) { d.usado = true; this._guardar(true); }
    }
    limpar() { this.dedos.clear(); this._guardar(false); }
    _guardar(v) { if (v !== this.defendendo) { this.defendendo = v; this.guarda(v); } }
  }

  const api = { CFG, classificar, direcoes, giro, Leitor };
  if (typeof module !== 'undefined') module.exports = api; else G.Gestos = api;
})(this);
