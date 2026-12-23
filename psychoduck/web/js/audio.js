/* Sons sintetizados (nenhum arquivo externo) e vibração. */
(function (G) {
  let ctx = null, batida = null;
  const Som = {
    ligado: true,
    iniciar() {
      if (!ctx) { const C = G.AudioContext || G.webkitAudioContext; if (C) ctx = new C(); }
      if (ctx && ctx.state === 'suspended') ctx.resume();
    },
    tom(f, dur, tipo = 'square', vol = 0.15, fim = f * 0.4) {
      if (!ctx || !this.ligado) return;
      const o = ctx.createOscillator(), g = ctx.createGain(), t = ctx.currentTime;
      o.type = tipo; o.frequency.setValueAtTime(f, t); o.frequency.exponentialRampToValueAtTime(Math.max(20, fim), t + dur);
      g.gain.setValueAtTime(vol, t); g.gain.exponentialRampToValueAtTime(0.001, t + dur);
      o.connect(g).connect(ctx.destination); o.start(t); o.stop(t + dur);
    },
    leve() { this.tom(220, 0.08); vibrar(15); },
    forte() { this.tom(110, 0.22, 'sawtooth', 0.28, 35); vibrar(45); },
    bloqueio() { this.tom(600, 0.06, 'triangle', 0.12); vibrar(10); },
    parry() { this.tom(900, 0.25, 'sine', 0.25, 1800); vibrar([20, 40, 20]); },
    tiro() { this.tom(500, 0.3, 'sine', 0.18, 90); },
    ko() { this.tom(180, 0.9, 'sawtooth', 0.3, 30); vibrar([80, 50, 180]); },
    aviso() { this.tom(440, 0.12, 'square', 0.12, 660); },
    musica(v) {
      clearInterval(batida); batida = null;
      if (!v) return;
      const notas = [55, 55, 65, 55, 82, 55, 49, 65];
      let i = 0;
      batida = setInterval(() => { this.tom(notas[i % 8], 0.18, 'triangle', 0.09, notas[i % 8]); if (i % 2 === 0) this.tom(90, 0.07, 'sine', 0.12, 30); i++; }, 230);
    },
  };
  function vibrar(p) { if (Som.ligado && G.navigator && navigator.vibrate) navigator.vibrate(p); }
  G.Som = Som;
})(this);
