// Loads the game's plain scripts into Node, the same files the browser loads.
import fs from 'fs'; import vm from 'vm'; import path from 'path'; import { fileURLToPath } from 'url';
const here = path.dirname(fileURLToPath(import.meta.url));
export const ROOT = path.resolve(here, '..');
for (const f of ['../planck.min.js', 'src/data/cars.js', 'src/data/upgrades.js', 'src/data/maps.js', 'src/core/terrain.js', 'src/core/sim.js'])
  vm.runInThisContext(fs.readFileSync(path.join(ROOT, f), 'utf8'), { filename: f });
export const D = globalThis.DUNES, planck = globalThis.planck;

// A simple automatic driver: full gas, and lean so the car lands parallel to the sand.
export const drive = (carId, lv, mapId, { mode = 'level', seconds = 400, toX = Infinity } = {}) => {
  const car = D.carById(carId), course = D.makeCourse(D.mapById(mapId), mode);
  const sim = D.createSim({ planck, course, stats: D.computeStats(car, lv) });
  let flips = 0, stuck = 0, t = 0, crashT = -1, airPts = 0;
  const steps = Math.round(seconds / D.STEP);
  for (let i = 0; i < steps; i++) {
    const s = sim.state();
    const air = !s.wheels[0].touch && !s.wheels[1].touch;
    const target = Math.atan(course.slopeAt(s.x + 2 + s.vx * 0.3));
    const err = s.a - target;
    sim.input.gas = 1; sim.input.back = air ? err < -0.15 : err < -0.6; sim.input.fwd = air ? err > 0.15 : err > 0.6;
    sim.step(); t += D.STEP;
    for (const e of sim.events()) {
      if (e.type === 'crash') { flips++; crashT = t; }
      if (e.type === 'air') airPts += e.v;
      if (e.type === 'stuck') { stuck++; sim.respawn(true); }
    }
    if (crashT >= 0 && t - crashT > 0.8) { sim.respawn(false); crashT = -1; }
    const st = sim.state();
    if (st.finished || st.x >= toX) return { air: airPts, pieces: sim.groundPieces(), finished: st.finished, t: +t.toFixed(1), flips, stuck, x: Math.round(st.x), coins: st.coins, len: Math.round(course.length()) };
  }
  const st = sim.state();
  return { air: airPts, finished: false, t: +t.toFixed(1), flips, stuck, x: Math.round(st.maxX), coins: st.coins, len: Math.round(course.length()) };
};
