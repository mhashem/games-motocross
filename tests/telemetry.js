// Replays one scenario of telemetry/scenarios.txt in the browser, step by step. The same for Java: native/tests/src/mudbeast/Tele.java.
window.teleRun = (s, k, o = {}) => {
  const G = window.G, E = G.E, fine = (s.hz || 120) / 120, D = 1 / 120 / fine, steps = s.steps * fine, L = { n: s.id, p: s.track, w: s.world, help: s.help, t: 0, seed: s.dice };
  // one engine rides everything here: let what the last ride left behind run out first
  E.record && E.record(0); G.start({ ...L }, k); for (let i = 0; i < 90; i++) { G.press({}); E.step(D, true); }
  const keep = Math.random; let q = s.seed; Math.random = () => (q = (q * 16807) % 2147483647) / 2147483647;
  try {
    G.start({ ...L }, k); const drive = o.rider ? null : s.drives[G.DEFS[k].ph.id] || s.drive; if (E.set4) E.set4(o.rider ? s.rider.endsWith('4') : drive[0].includes('x')); const T = E.record ? E.record(steps) : null, bodies = o.bodies ? o.bodies() : E.bodies();
    if (s.start) window.telePlace(E, bodies, s.start, k);
    // the shape of the ground as one number, as in golden.txt
    let shape = 0; for (let x = 0; x < E.state().end + 900; x += 35) { shape = (shape * 31 + Math.round(E.height(x) * 100)) % 1000000007; if (shape < 0) shape += 1000000007; }
    const held = []; let n = 0, i = 0, left = 0, keys = {}, end = 'steps', word = '', run = 0, had = null;
    const press = w => { keys = { gas: w.includes('g'), brake: w.includes('b'), back: w.includes('<'), fwd: w.includes('>') }; if (E.four) E.four(w.includes('x')); };
    while (n < steps) {
      if (o.rider) { if (n % 4 === 0) { const w = o.rider(E, n) || '-'; press(w); if (w === had) run += 4; else { if (had) held.push(had + run); had = w; run = 4; } } }
      else if (!left) { const t = drive[i++]; if (!t) throw Error(s.id + ': the inputs end before the steps'); word = t.replace(/\d+$/, ''); left = t.slice(word.length) * fine; press(word); }
      left--; G.press(keys); E.step(D, true); n++; if (o.each) o.each(bodies); if (G.state().falls || E.state().dead) { end = 'fall'; break; } if (G.state().over) { end = 'finish'; break; }
    }
    if (had) held.push(had + run); if (o.rider) return held;
    const meta = { scenario: s.id, bike: G.DEFS[k].ph.id, rows: n, end, ground: shape, L: G.DEFS[k].L, r: G.DEFS[k].r }; if (!T) return { meta };
    const bytes = new Uint8Array(T.data.buffer, 0, n * T.names.length * 8); let b = ''; for (let j = 0; j < bytes.length; j += 32768) b += String.fromCharCode.apply(null, bytes.subarray(j, j + 32768)); return { meta, data: btoa(b) };
  } finally { Math.random = keep; if (E.record) E.record(0); }
};
// puts the bike somewhere, moving: place along the track (px), clearance under the wheels (m), angle (degrees), speed forward and up (m/s), turning (rad/s)
window.telePlace = (E, b, [x, up = 0, deg = 0, vx = 0, vy = 0, turn = 0], k) => { const pl = window.planck, V = (x, y) => new pl.Vec2(x, y), { L, r } = window.G.DEFS[k], a = deg * Math.PI / 180, dx = Math.cos(a) * L / 2, dy = Math.sin(a) * L / 2, y = Math.max(E.height(x - dx) + dy, E.height(x + dx) - dy) + r + up * 50;
  // the wheels keep their place in the bike: hanging free, as they were just built
  const p = [1, 2].map(i => { const q = b[0].getLocalPoint(b[i].getPosition()); return V(q.x, q.y); }), low = (p[0].y + p[1].y) / 2; b[0].setTransform(V(x / 50 + Math.sin(a) * low, y / 50 - Math.cos(a) * low), a); p.forEach((q, i) => { const w = b[0].getWorldPoint(q); b[i + 1].setTransform(V(w.x, w.y), a); }); const c = b[0].getWorldCenter(), cx = c.x, cy = c.y;
  for (const q of b) { const p = q.getWorldCenter(); q.setLinearVelocity(V(vx - turn * (p.y - cy), vy + turn * (p.x - cx))); q.setAngularVelocity(q === b[0] ? turn : -vx / (r / 50)); } if (E.seat) E.seat(); };
// the riders that made the input lines: `full` holds the gas on a climb, `ride` keeps a steady speed; both lean against what the bike does
window.teleRiders = { full4: E => window.teleRiders.full(E).replace('g', 'gx'), full: E => { const e = E.exact(), x = Math.atan2(Math.sin(e.a - e.s), Math.cos(e.a - e.s)) + e.w * .16; return 'g' + (x > .28 ? '>' : x < -.28 ? '<' : ''); }, ride: E => { const e = E.exact(), x = Math.atan2(Math.sin(e.a - e.s), Math.cos(e.a - e.s)) + e.w * .16; return (e.v < 7 || e.s > .2 ? 'g' : e.v > 9 ? 'b' : '') + (x > .28 ? '>' : x < -.28 ? '<' : ''); } };
