// Run: node --test dunes/tests/   (no browser needed: the core has no DOM)
import test from 'node:test';
import assert from 'node:assert/strict';
import { D, drive, planck } from './lib.mjs';

test('every upgrade level makes its own number better, and costs more than the last', () => {
  const car = D.CARS[0];
  const keyOf = { turbo: 'torque', susp: 'damp', arms: 'lift', wheels: 'grip' };
  for (const u of D.UPGRADES) {
    let prev = D.computeStats(car, {})[keyOf[u.id]], prevPrice = 0;
    for (let l = 1; l <= D.MAX_LEVEL; l++) {
      const v = D.computeStats(car, { [u.id]: l })[keyOf[u.id]];
      assert.ok(v > prev, `${u.id} level ${l}`); prev = v;
      const p = D.upgradePrice(car, u.id, l - 1); assert.ok(p > prevPrice); prevPrice = p;
    }
    assert.equal(D.upgradePrice(car, u.id, D.MAX_LEVEL), null);
  }
});

test('cars are data: unique ids, a free starter, no brand names', () => {
  const ids = new Set(D.CARS.map(c => c.id));
  assert.equal(ids.size, D.CARS.length);
  assert.ok(D.CARS.some(c => c.price === 0));
  const banned = /تويوتا|كروزر|هايلوكس|رنر|تاهو|همر|تاكوما|جمس|نيسان|باترول|شفر|toyota|nissan|hummer|tahoe|cruiser|hilux|tacoma|runner|gmc/i;
  for (const c of D.CARS) assert.ok(!banned.test(c.name), c.name);
});

test('courses are the same every time (needed for fair records and multiplayer)', () => {
  for (const m of D.MAPS) {
    const a = D.makeCourse(m), b = D.makeCourse(m);
    assert.deepEqual(a.h, b.h); assert.equal(a.finishX, b.finishX);
    assert.ok(isFinite(a.finishX) && a.cps.length >= 3, m.id);
  }
});

test('the base car finishes the first map', () => {
  const r = drive('shas', {}, 'riyadh', { seconds: 120 });
  assert.ok(r.finished, JSON.stringify(r));
});

test('Tal Moreeb: the base car cannot climb the final dune, turbo level 2 can', () => {
  const base = drive('shas', {}, 'moreeb', { seconds: 150 });
  assert.ok(!base.finished, 'base car should be stopped by the giant dune');
  const up = drive('shas', { turbo: 2 }, 'moreeb', { seconds: 150 });
  assert.ok(up.finished, JSON.stringify(up));
});

test('upgrades are felt: a fully built car is faster on every map', () => {
  for (const m of ['riyadh', 'bigred']) {
    const a = drive('shas', {}, m, { seconds: 150 }), b = drive('shas', { turbo: 5, susp: 5, arms: 5, wheels: 5 }, m, { seconds: 150 });
    assert.ok(b.finished && b.t < a.t, `${m}: ${a.t}s -> ${b.t}s`);
  }
});

test('endless road keeps growing and drops sand far behind', () => {
  const r = drive('cruiser', { turbo: 3, wheels: 2 }, 'riyadh', { mode: 'endless', seconds: 200, toX: 1500 });
  assert.ok(r.x >= 1500, JSON.stringify(r));
  assert.ok(r.pieces <= 10, `ground pieces kept: ${r.pieces}`);
});

test('at rest every car sits on its springs, not on its bump stops (wheels not pushed into the body)', () => {
  const course = D.makeCourse(D.mapById('riyadh'));
  for (const car of D.CARS) for (const lv of [{}, { susp: 5, arms: 5, wheels: 5 }]) {
    const sim = D.createSim({ planck, course, stats: D.computeStats(car, lv) });
    for (let i = 0; i < 360; i++) sim.step();
    for (const t of sim.suspension()) assert.ok(t > 0.15 && t < 0.6, `${car.id} ${JSON.stringify(lv)}: ${t.toFixed(2)} of travel`);
  }
});

test('stepped climbs: Tuwaiq needs bigger tyres and lift, the Big Steps need more', () => {
  assert.ok(!drive('shas', {}, 'tuwaiq', { seconds: 150 }).finished, 'stock car should stop at the last steps');
  const t = drive('shas', { wheels: 2, arms: 2 }, 'tuwaiq', { seconds: 150 });
  assert.ok(t.finished, JSON.stringify(t));
  assert.ok(!drive('shas', { turbo: 2, wheels: 2, arms: 2 }, 'daraj', { seconds: 200 }).finished, 'the big steps should need more than level 2');
  const d = drive('shas', { turbo: 3, wheels: 3, arms: 3 }, 'daraj', { seconds: 200 });
  assert.ok(d.finished, JSON.stringify(d));
});

test('airtime pays more the longer the car flies', () => {
  let prev = 0;
  for (const t of [0.8, 1, 1.5, 2, 3, 4]) { const v = D.airPay(t); assert.ok(v > prev, `${t}s`); prev = v; }
  const r = drive('shas', { turbo: 5 }, 'bigred', { seconds: 150 });
  assert.ok(r.air > 0, 'a fast car on the red dune should earn some airtime: ' + JSON.stringify(r));
});
