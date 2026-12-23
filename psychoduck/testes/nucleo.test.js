const test = require('node:test');
const assert = require('node:assert');
const G = require('../web/js/gestos.js');
const { Lutador, impacto } = require('../web/js/lutador.js');
const { GOLPES } = require('../web/js/dados.js');

const linha = (...pts) => {
  const out = [];
  for (let i = 1; i < pts.length; i++) for (let k = 0; k <= 10; k++)
    out.push({ x: pts[i - 1][0] + (pts[i][0] - pts[i - 1][0]) * k / 10, y: pts[i - 1][1] + (pts[i][1] - pts[i - 1][1]) * k / 10, t: out.length * 8 });
  return out;
};

test('reconhece cada gesto', () => {
  const casos = {
    TOQUE: [[0, 0], [4, 3]], FRENTE: [[0, 0], [110, 5]], FRENTE_LONGO: [[0, 0], [360, 20]], TRAS: [[0, 0], [-150, 0]],
    CIMA: [[0, 0], [5, -120]], CIMA_LONGO: [[0, 0], [10, -320]], BAIXO: [[0, 0], [0, 150]],
    MEIALUA: [[0, 0], [0, 110], [130, 115]], MEIALUA_TRAS: [[0, 0], [0, 110], [-130, 115]], GANCHO: [[0, 0], [5, 140], [12, -20]],
    ZIGUEZAGUE: [[0, 0], [150, 5], [10, 20], [170, 30]],
  };
  for (const [nome, pts] of Object.entries(casos)) assert.strictEqual(G.classificar(linha(...pts), 1), nome);
  const circulo = Array.from({ length: 41 }, (_, i) => ({ x: Math.cos(i / 40 * 6.28) * 90, y: Math.sin(i / 40 * 6.28) * 90, t: i * 8 }));
  assert.strictEqual(G.classificar(circulo, 1), 'CIRCULO');
  assert.strictEqual(G.classificar(linha([0, 0], [-360, 0]), -1), 'FRENTE_LONGO');
});

test('guarda por dedo parado e por dois dedos', () => {
  const estados = [];
  const l = new G.Leitor(() => assert.fail('não deveria virar golpe'), v => estados.push(v), () => 1);
  l.baixar(1, 10, 10, 0); l.atualizar(300); l.soltar(1, 10, 10, 400);
  l.baixar(1, 10, 10, 500); l.baixar(2, 60, 10, 510); l.soltar(1, 10, 10, 700); l.soltar(2, 60, 10, 710);
  assert.deepStrictEqual(estados, [true, false, true, false]);
});

const rodar = (a, b, ms, agora) => { for (let t = 0; t < ms; t += 16) { a.atualizar(16, b, agora + t, []); if (a.alcanca(b)) impacto(a, b, a.golpe, agora + t); b.atualizar(16, a, agora + t, []); } };

test('combo: jab cancela em pesado', () => {
  const a = new Lutador('psycho', 400, 1), b = new Lutador('bloco', 490, -1);
  a.comando('jab', 0); rodar(a, b, 80, 0); a.comando('pesado', 80); rodar(a, b, 260, 80);
  assert.strictEqual(a.combo, 2);
});

test('guarda bloqueia; no instante certo vira parry', () => {
  const a = new Lutador('psycho', 400, 1), b = new Lutador('bloco', 490, -1);
  b.guarda(true, 0); assert.strictEqual(impacto(a, b, GOLPES.pesado, 1000), 'bloqueio');
  const d = new Lutador('bloco', 490, -1); d.guarda(true, 950);
  assert.strictEqual(impacto(a, d, GOLPES.pesado, 1000), 'parry');
  assert.strictEqual(a.estado, 'hitstun');
});

test('supremo exige barra cheia', () => {
  const a = new Lutador('psycho', 400, 1);
  a.comando('supremo', 0); assert.strictEqual(a.estado, 'idle');
  a.medidor = 100; a.comando('supremo', 10); assert.strictEqual(a.estado, 'special'); assert.strictEqual(a.medidor, 0);
});

test('juggle tem limite', () => {
  const a = new Lutador('psycho', 400, 1), b = new Lutador('bloco', 490, -1);
  for (let i = 0; i < 7; i++) impacto(a, b, GOLPES.lancador, i);
  assert.ok(b.vy > 0);
});
