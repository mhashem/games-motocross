// An imperfect automatic rider. It reads the track, picks a new pace after every fall, and makes mistakes on purpose.
// It balances better than most people, so it proves that a track can be finished, not how it feels.
window.ride = ({ chase = 0, seed = 1, skill = .93, cap = 400, stop = Infinity, climb = false, most = 0, four } = {}) => {
  const G = window.G, E = G.E; G.chase = chase; let q = seed * 7919 + 17; const R = () => (q = (q * 16807) % 2147483647) / 2147483647, at = {};
  let pace = null, cp = -1, falls = G.state().falls, hold = 0, fan = null, was = false;
  const bob = (o, t) => { const a = Math.sin(((o.t || 0) + t) * o.sp + o.ph) * 1.15; return [o.x + Math.sin(a) * o.l, o.y - Math.cos(a) * o.l]; };
  // a machine with a 4x4 button: four driven wheels where it climbs, where the ground is loose or rough now or soon, and when it hardly moves with the gas held; two elsewhere, for the speed. four: true or false holds it there
  const quad = !!G.DEFS[G.bike()].ph.four; let slow = 0; const want = s => { if (four !== undefined) return four; slow = s.g && s.v < 1.5 ? slow + 1 / 30 : 0; return slow > .4 || Math.max(E.height(s.x + 120) - E.height(s.x), E.height(s.x + 40) - E.height(s.x - 40)) > 22 || E.info().zones.some(z => z.t !== 'grass' && s.x > z.a - 120 && s.x < z.b + 20); };
  while (true) {
    const g = G.state(); if (!g.run || g.time >= cap || g.falls >= stop) break;
    const s = E.state(), obs = E.info().all;
    if (s.cpI !== cp || g.falls !== falls) { if (g.falls !== falls && (at[s.cpI] = (at[s.cpI] || 0) + 1) === most) break; // most: gives up after so many falls at one flag
      falls = g.falls; cp = s.cpI; pace = { v: (s.chX > -1e8 && G.chase ? 9 : 6.2) + R() * (G.chase ? 4 : 6.6), k: .5 + R() * 1.2, off: R() * .3 - .05 }; hold = !G.chase && R() < .5 ? R() * 3 : 0; }
    if (quad) E.four(want(s)); let gas = s.v < pace.v, brake = s.v > pace.v + 3, lean = 0, forced = false;
    if (hold > 0) { hold -= 1 / 30; gas = false; brake = s.v > .5; }
    // mountain trails: full gas on a climb and before a jump, the brake on a steep way down and before a low arch
    if (climb) { const up = (E.height(s.x + 62) - E.height(s.x + 38)) / 24; if (up > .2) { gas = true; brake = false; hold = 0; } else if (up < -.3) { gas = s.v < pace.v * .5; brake = s.v > pace.v * .8; } for (const p of E.info().pits) if (s.x < p.b && s.x > p.a - 420) { gas = true; brake = false; hold = 0; } for (const o of obs) if (o.rock && s.x < o.x1 && s.x > o.x0 - 330 && up < .2) { gas = s.v < 4.2; brake = s.v > 5.2; } }
    const near = (k, a, b) => obs.find(o => o.k === k && s.x > (o.a ?? o.x0 ?? o.x) - a && s.x < (o.b ?? o.x1 ?? o.x) + b);
    const halt = (x, go, v = 7) => { if (s.x < x - 40) { const m = Math.min(v, (x - s.x) / 40 + 1.2); gas = s.v < m; brake = s.v > m + .8; } else { gas = go; brake = !go && s.v > .2; } forced = true; };
    const lift = near('lift', 420, 20), elev = near('elev', 420, 90), ham = obs.filter(o => o.k === 'hammer' && o.x > s.x - 40 && o.x < s.x + 430), wind = near('fan', 420, 20);
    if (near('boost', 130, 620)) { gas = true; brake = false; }
    if (near('wind', 60, 0) || near('spring', 200, 0)) { gas = s.v < Math.max(pace.v, 8); brake = false; }
    if (lift) { const x = lift.body.getPosition().x * 50; if (s.x > lift.x1 + 8) { /* over */ } else if (Math.abs(s.x - x) < 72 && s.y > lift.y + 4) { const there = x > lift.x1 - 6; gas = there || (s.x < x - 8 && s.v < 1.2); brake = !gas && s.v > .4; forced = true; } else { const here = x < lift.x0 + 6; halt(lift.x0 - 150, here && s.v < 4.2); } }
    if (elev && s.x < elev.x + 84) { const y = elev.body.getPosition().y * 50; if (Math.abs(s.x - elev.x) < 74 && s.y > y + 4) { const there = y > elev.y1 - 5; gas = there || (s.x < elev.x - 14 && s.v < 1.2); brake = !gas && s.v > .3; forced = true; } else halt(elev.x - 152, y < elev.y0 + 5 && s.v < 4); }
    if (wind && wind.pulse && s.x < wind.a - 60) { const on = E.info().blowing(wind); if (fan !== wind) { fan = wind; was = true; wind.go = false; } if (on && !was) wind.go = true; if (!on) wind.go = false; was = on; if (wind.go) { gas = true; brake = false; forced = true; } else halt(wind.a - 230, false); }
    else if (wind && s.x < wind.a) { gas = s.v < Math.max(pace.v, 7.5); brake = false; }
    if (ham.length && !s.dead) { const clear = () => { let x = s.x, v = Math.max(0, s.v); for (let t = 0; t < 2.6; t += 1 / 30) { v = Math.min(7.5, v + 5.4 / 30); x += v * 50 / 30; for (const o of ham) { if (x > o.x + 110) continue; const b = bob(o, t); if (Math.abs(b[0] - x) < 74 && b[1] - 24 < s.y + 112) return false; } if (x > ham[ham.length - 1].x + 110 || x > s.x + 330) break; } return true; }, o = ham.find(o => o.x > s.x + 40); if (clear()) { gas = s.v < 7.5; brake = false; } else if (o) halt(Math.max(s.x, o.x - 118), false); forced = true; }
    const rel = Math.atan2(Math.sin(s.a - s.s), Math.cos(s.a - s.s)), err = rel - (s.g ? pace.off : .06) + s.w * .16;
    if (Math.abs(err) > .3 / pace.k && R() < skill) lean = err > 0 ? 1 : -1;
    if (R() > skill + .04) { if (!forced) gas = R() < .7; lean = R() < .5 ? 1 : -1; }
    G.press({ gas, brake: brake && !gas, back: lean < 0, fwd: lean > 0 });
    for (let i = 0; i < 4 && G.state().run; i++) G.tick(1 / 120);
  }
  const g = G.state(), s = E.state();
  return { ok: !g.run, t: +g.time.toFixed(1), falls: g.falls, at: g.run ? `x ${s.x}, flag ${s.cpI} of ${s.n - 1}` : '', x: s.x, hard: at };
};
