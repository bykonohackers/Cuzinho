/* Adversário controlado pelo aparelho. */
(function (G) {
  class IA {
    constructor(nivel) { this.n = Dados.DIFICULDADE[nivel]; this.espera = 600; this.guardaAte = 0; }
    pensar(eu, outro, tiros, dt, agora) {
      if (this.guardaAte && agora > this.guardaAte) { eu.guarda(false, agora); this.guardaAte = 0; }
      this.espera -= dt;
      if (this.espera > 0) return;
      this.espera = this.n.reacao * (0.6 + Math.random() * 0.8);
      const d = Math.abs(outro.x - eu.x), r = Math.random();
      const ameaca = (outro.golpe && d < 170) || tiros.some(t => t.dono !== eu && Math.abs(t.x - eu.x) < 220);
      if (ameaca && r < this.n.defesa) { eu.guarda(true, agora); this.guardaAte = agora + 420; return; }
      // Continua o combo quando acerta.
      if (eu.acertou && eu.golpe && r < this.n.agressao) {
        this.espera = 90;
        eu.comando(eu.golpe.lanca ? 'pulo' : eu.golpe.chave === 'jab' ? 'pesado' : 'projetil', agora); return;
      }
      if (eu.estado === 'jump') { if (d < 150) eu.comando('aereo', agora); this.espera = 140; return; }
      if (outro.noAr && d < 160 && r < this.n.especial * 2) return eu.comando('gancho', agora);
      if (eu.medidor >= 100 && d < 300 && r < 0.6) return eu.comando('supremo', agora);
      if (r > this.n.agressao + 0.2) return;
      if (d > 320) eu.comando(Math.random() < this.n.especial + 0.15 ? 'projetil' : 'dash', agora);
      else if (d > 140) eu.comando(['dash', 'pesado', 'investida', 'dash'][Math.floor(Math.random() * 4)], agora);
      else {
        const lista = ['jab', 'jab', 'pesado', 'rasteira', 'lancador', 'recuo'];
        if (Math.random() < this.n.especial) lista.push('gancho', 'contra', 'investida');
        eu.comando(lista[Math.floor(Math.random() * lista.length)], agora);
      }
    }
  }
  G.IA = IA;
})(this);
