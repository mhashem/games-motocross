// The tyre alone, in a rig: one wheel on flat ground, held at a steady speed and a steady slip, and the ground's push along it is measured against its push up.
// Every bike, every ground, slips from locked to spinning on the spot; in reverse; and how the push builds up. Used by tests/data.test.mjs.
//   node tools/tyres.mjs   writes the browser's numbers to native/tests/data/tyres.txt, which `Check tyre` compares Java with
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
const at = f => fileURLToPath(new URL('../' + f, import.meta.url)); globalThis.window = globalThis;
if (!window.planck) for (const f of ['planck.min', 'physics', 'suspension']) (0, eval)(readFileSync(at(`web/${f}.js`), 'utf8'));
const pl = window.planck, V = pl.Vec2, LOAD = 28, H = 1 / 120; window.LEG.soften(pl);
export const SLIPS = [-1, -.6, -.3, -.15, -.08, -.03, .03, .08, .15, .3, .6, 1], FILE = at('native/tests/data/tyres.txt'), GROUNDS = Object.keys(window.PHYS.GROUND);
// speed: of the axle, m/s; with slip 1 the axle stands and the tyre's surface moves that fast. The wheel is made very heavy and hard to turn, and gravity small, so that only the load on it is real. each: called with push and load of every step
export const rig = (bike, ground, slip, speed = 6, steps = 240, each) => {
  const mu = window.PHYS.GROUND[ground], m = 200, r = .368, world = new pl.World({ gravity: V(0, -LOAD / m) }), floor = world.createBody(), w = world.createDynamicBody({ position: V(0, r + .01 - LOAD / bike.tyre[0]) /* the library keeps 10 mm between surfaces */, bullet: true, allowSleep: false });
  floor.createFixture(pl.Edge(V(-100, 0), V(100, 0))); w.createFixture(pl.Circle(r), { density: 1 }); w.setMassData({ mass: m, center: V(0, 0), I: 1e4 }); w.tyre = window.LEG.tyre(bike.tyre); const grip = window.LEG.grip(bike.hold[ground], window.PHYS.CALM); let push = 0, load = 0, P = 0, N = 0, most = 0;
  world.on('pre-solve', c => { c.setFriction(mu); c.grip = grip; }); world.on('post-solve', (c, i) => { push += i.tangentImpulses[0]; load += i.normalImpulses[0]; });
  const axle = Math.abs(slip) === 1 && slip > 0 ? 0 : speed, face = slip === 1 ? speed : slip > 0 ? speed / (1 - slip) : speed * (1 + slip);
  for (let i = 0; i < steps; i++) { w.setLinearVelocity(V(axle, w.getLinearVelocity().y)); w.setAngularVelocity(-face / (r - LOAD / bike.tyre[0] / 2)); window.LEG.start(w.tyre, H); push = load = 0; world.step(H, 8, 4); most = Math.max(most, load ? Math.abs(push) / load : 0); if (each) each(push / H, load / H, w); if (i >= steps - 60) { P += push; N += load; } }
  return { hold: P / N, most, load: N / 60 / H, grip, mu }; };
export const sweep = () => window.PHYS.BIKES.flatMap(b => GROUNDS.map(g => [b.id, g, ...SLIPS.map(z => rig(b, g, z).hold.toFixed(4))].join(' ')));
if (process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1]) { writeFileSync(FILE, ['bike ground ' + SLIPS.join(' '), ...sweep()].join('\n') + '\n'); console.log('written: ' + FILE); }
