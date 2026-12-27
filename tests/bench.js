// The test bench in the browser: every bike on the same made-up roads, one thing measured at a time. The same bench for Java, step by step, is native/tests/src/mudbeast/Bench.java; what each number means is there.
window.benchBike = k => {
  const G = window.G, E = G.E, D = 1 / 120; let t = 0, s;
  const step = keys => { G.press({ gas: false, brake: false, back: false, fwd: false, ...keys }); G.tick(D); s = E.state(); };
  const at = () => E.exact(), clean = () => G.state().falls === 0, ok = limit => clean() && t < limit;
  const road = p => { let q = 12345; Math.random = () => (q = (q * 16807) % 2147483647) / 2147483647; G.start({ n: 'bench', p, w: 5, help: .5, t: 0 }, k); for (let i = 0; i < 90; i++) step({}); t = 0; };
  const go = (gas, brake, lean) => { const e = at(), x = Math.atan2(Math.sin(e.a - e.s), Math.cos(e.a - e.s)) + e.w * .16; step({ gas, brake, fwd: lean && x > .28, back: lean && x < -.28 }); t += D; };
  const roll = (v, x) => { while (at().x < x && ok(60)) go(at().v < v, false, true); t = 0; };
  const climbs = ground => { let best = 0; for (let a = 8, miss = 0; a <= 60 && miss < 2; a++) { road(`flat 30|slope ${a} 50 ${ground}|flat 30`); roll(3, 70 * 14); const end = 119 * 14; while (at().x < end && ok(14)) go(true, false, true); if (at().x >= end) { best = a; miss = 0; } else miss++; } return best; };
  const cross = (p, v, x0, x1) => { road(p); roll(v, x0); while (at().x < x1 && ok(40)) go(true, false, true); return !clean() || t >= 40 ? -1 : t; };
  const r = {};
  road('slope 0 700'); while (at().v < 6 && ok(20)) go(true, false, true); r.start = t; while (at().x < 6200 && ok(60)) go(true, false, true); r.straight = t; r.top = at().v;
  road('slope 0 700'); while (at().v < 10 && ok(40)) go(true, false, true); const x0 = at().x; while (at().v > .3 && ok(60)) go(false, true, true); r.brake = (at().x - x0) / 50;
  road('slope 0 700'); r.corner = 0; for (let i = 0; i < 4; i++) { while (at().v < 9.5 && ok(40)) go(true, false, true); while (at().v > 3.5 && ok(40)) go(false, true, true); const from = t; while (at().v < 9 && ok(40)) go(true, false, true); r.corner += (t - from) / 4; }
  for (const g of ['hard', 'rock', 'mud', 'sand']) r[g] = climbs(g);
  r.hill = cross('flat 30|slope 24 150|flat 30', 3, 980, 2980); r.bog = cross('flat 30|slope 0 200 mud|flat 30', 5, 980, 2980); r.dune = cross('flat 30|slope 0 200 sand|flat 30', 5, 980, 2980); r.stones = cross('flat 30|rocks 60|flat 30', 5, 980, 1780);
  road('flat 60|drop 230|drop 230|flat 60'); roll(9, 1430); t = 0; const a0 = at().a; let n = 0; while (at().a - a0 < 1.2 && n++ < 400) { step({ back: s.air > .05 }); if (s.air > .05) t += D; } r.turn = n < 400 ? t : -1;
  road('flat 30|slope 20 80|flat 30'); roll(3, 1100); let up = 0; while (t < 1.6 && clean()) { go(true, false, false); const e = at(); up = Math.max(up, Math.atan2(Math.sin(e.a - e.s), Math.cos(e.a - e.s))); } r.lift = up * 180 / Math.PI;
  return r;
};
