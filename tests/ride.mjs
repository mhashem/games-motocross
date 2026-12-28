// Rides the tracks and fails if one cannot be finished.
//   node tests/ride.mjs levels   [--shard 1/5] [--bikes 0,1,2,3,4,5,6,7] [--seeds 2] [--only 1-10] [--json file]
//   node tests/ride.mjs mountain | endless | extra
//   node tests/ride.mjs trails [--only 1-12] [--seeds 5]   which bikes get up the mountain trails, and which do not (*: shown as able)
//   node tests/ride.mjs long [--seeds 1] [--first 0]      ten minutes of the endless road on every bike, looked at on every step: no bad number, no wheel out of its place, no unknown force; then drops on the belly.
//                                                         Always the same rides. --seeds 20 --first 1 rides others, to search
//   node tests/ride.mjs bench [--write]   every bike on the test bench; must agree with native/tests/data/bench.txt, which the Java bench is compared with
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { serve, launch, open } from './lib.mjs';
const [mode = 'levels', ...rest] = process.argv.slice(2), arg = (k, d) => { const i = rest.indexOf('--' + k); return i < 0 ? d : rest[i + 1]; };
const [sh, of] = arg('shard', '1/1').split('/').map(Number), seeds = +arg('seeds', 2), bikes = arg('bikes', '0,1,2,3,4,5,6,7').split(',').map(Number), [from, to] = arg('only', '1-100').split('-').map(Number);
if (!['levels', 'mountain', 'endless', 'extra', 'bench', 'trails', 'long'].includes(mode)) { console.error('unknown mode: ' + mode); process.exit(2); }
const site = await serve(), browser = await launch('chromium'), { page, errors } = await open(browser, site.url, { bot: true, still: mode === 'long', viewport: { width: 500, height: 300 } });
page.setDefaultTimeout(0);
let bad = 0; const out = {}, fail = s => { bad++; console.log('FAIL  ' + s); if (process.env.GITHUB_ACTIONS) console.log('::error::' + s); };

if (mode === 'levels') {
  // every bike must finish at least once, and most tries must succeed. The first three ride every seed; the newer five ride again only if they did not finish
  for (let i = from - 1; i < to; i++) { if (i % of !== sh - 1) continue; const runs = [];
    for (const b of bikes) for (let n = 0; n < seeds && (b < 3 || !runs.some(r => r.b === b && r.ok)); n++) runs.push({ b, ...await page.evaluate(([i, b, n]) => { const L = G.LV[i]; G.start({ ...L }, b); return ride({ seed: n * 31 + i * 7 + b + 1, chase: L.chase, cap: 420 }); }, [i, b, n]) });
    const name = await page.evaluate(i => G.LV[i].n, i), ok = runs.filter(r => r.ok), best = Math.min(...ok.map(r => r.t)); out[i] = { name, runs };
    console.log(`${String(i + 1).padStart(3)}  ${ok.length}/${runs.length} finished  falls ${runs.map(r => r.falls).join(',')}  best ${best}  ${name}`);
    for (const b of bikes) if (!ok.some(r => r.b === b)) fail(`level ${i + 1} (${name}): bike ${b} never finished, ${runs.filter(r => r.b === b).map(r => r.at).join(' / ')}`);
    if (ok.length < runs.length * .6) fail(`level ${i + 1} (${name}): only ${ok.length} of ${runs.length} rides finished`); }
} else if (mode === 'mountain') {
  for (let p = 0; p < 8; p++) { if (p % of !== sh - 1) continue; for (const b of bikes.filter(b => b < 3 || b === 3 + p % 5)) { const r = await page.evaluate(([p, b]) => { G.start(G.MT.level(p), b); return ride({ seed: p * 7 + b + 1, cap: 6000 }); }, [p, b]); console.log(`part ${p + 1}  bike ${b}  ${r.ok ? 'finished' : 'STUCK'}  ${r.t} s  ${r.falls} falls`); if (!r.ok) fail(`mountain part ${p + 1}, bike ${b}: ${r.at}`); } }
} else if (mode === 'trails') {
  // the ground decides which bikes get up a mountain trail: those shown as able finish at least 4 of 5 rides, the others none in as many honest tries (20 falls at one flag)
  const names = await page.evaluate(() => G.DEFS.map(d => d.ph.id)), all = await page.evaluate(() => TRAILS.map(l => ({ n: l.n, can: l.can })));
  for (let i = from - 1; i < Math.min(to, all.length); i++) { if (i % of !== sh - 1) continue; const row = [], can = b => all[i].can.includes(b);
    for (const b of bikes) { const runs = []; for (let n = 0; n < seeds; n++) runs.push(await page.evaluate(([i, b, n]) => { G.start({ ...TRAILS[i] }, b); return ride({ seed: n * 31 + i * 7 + b + 1, climb: true, most: 20, cap: 1200 }); }, [i, b, n])); const ok = runs.filter(r => r.ok), avg = f => ok.reduce((a, r) => a + r[f], 0) / ok.length;
      row.push(`${can(b) ? '*' : ' '}${names[b]} ${ok.length}/${seeds}${ok.length ? ` ${avg('t').toFixed(0)}s ${avg('falls').toFixed(1)}` : ''}`); if (can(b) ? ok.length < seeds * .8 : ok.length) fail(`trail ${i + 1} (${all[i].n}): ${names[b]} should ${can(b) ? '' : 'not '}get up, and finished ${ok.length} of ${seeds}; ${runs.map(r => r.at).join(' / ')}`); }
    console.log(`${String(i + 1).padStart(2)}  ${row.map(s => s.padEnd(20)).join('')} ${all[i].n}`); }
} else if (mode === 'bench') {
  await page.addScriptTag({ path: fileURLToPath(new URL('./bench.js', import.meta.url)) }); const file = new URL('../native/tests/data/bench.txt', import.meta.url), lines = []; let names;
  for (const b of bikes) { const r = await page.evaluate(b => benchBike(b), b); names = ['start', 'corner', 'straight', 'top', 'brake', 'hard', 'rock', 'mud', 'sand', 'hill', 'bog', 'dune', 'stones', 'turn', 'lift']; if (!lines.length) lines.push(['bike', ...names].join(' ')); lines.push([await page.evaluate(b => G.DEFS[b].ph.id, b), ...names.map(k => r[k].toFixed(3))].join(' ')); }
  for (const l of lines) console.log(l.split(' ').map((v, i) => v.padEnd(i ? 9 : 8)).join(''));
  if (rest.includes('--write')) writeFileSync(file, lines.join('\n') + '\n'); else { const old = readFileSync(file, 'utf8').trim().split('\n'); lines.forEach((l, i) => l.split(' ').forEach((v, j) => { const w = (old[i] || '').split(' ')[j]; if (v !== w && !(Math.abs(v - w) <= Math.max(.02, Math.abs(w) * .01))) fail(`bench ${l.split(' ')[0]}: ${names[j - 1]} is ${v}, the file says ${w}; if this is meant, run node tests/ride.mjs bench --write`); })); }
} else if (mode === 'long') {
  // the ring keeps two seconds and is read before it runs over. In place: from 10 mm further out than hanging free to 120 mm past the end. Hits at 14 m/s against an edge go past the end now and then: measured 7 to 90 mm while tuning; v0 went 197 to 312 mm past its stop on the same rides.
  // A tyre is never flat to the axle: measured up to 184 mm for a moment, and the smallest wheel has a radius of 312 mm, so the limit is 250.
  // Unknown force: twice the 0.014 J measured once, when the belly grazed the ground in the middle of a step and the recorder saw the place a moment late
  // A hammer cannot be stopped: between it and the ground a bike is crushed, and falls. So a quarter of a second after anything but the wheels was touched does not count
  // Each ride has a page of its own that has not moved yet, so it depends on nothing but its numbers, like a new Engine in Java. mark: a sum over places and speeds of every step, to the last bit
  const tenMinutes = async (b, n) => { const one = await open(browser, site.url, { bot: true, still: true, viewport: { width: 500, height: 300 } }); one.page.setDefaultTimeout(0); const r = await one.page.evaluate(([b, n]) => { const N = TELE.N, at = k => TELE.NAMES.indexOf(k), p = G.DEFS[b].ph, bits = new Float64Array(1), half = new Uint32Array(bits.buffer), felt = ['x', 'y', 'angle', 'vx', 'vy', 'turn'].map(at), place = [['rear', p.rear], ['front', p.front]], out = { bad: '', deep: 0, flat: 0, miss: 0, steps: 0, mark: 0 }; let q = b * 131 + 11 + n * 7919; Math.random = () => (q = (q * 16807) % 2147483647) / 2147483647; G.E.record(0); G.start({ n: 'long', w: (b + n) % 8, help: 1, t: 0, endless: 1, seed: b + 5 + n * 97 }, b, { k: 'end' });
      const T = G.E.record(240, true); let seen = 0, free = 0; const look = () => { const rows = Math.min(T.count - seen, 240); for (let i = 0; i < rows; i++) { const o = T.row(T.rows - rows + i), d = T.data; for (const f of felt) { bits[0] = d[o + f]; out.mark = Math.imul(Math.imul(out.mark, 31) + half[0], 31) + half[1] >>> 0; } for (let f = 0; f < N; f++) if (!isFinite(d[o + f]) && !out.bad) out.bad = `${TELE.NAMES[f]} is no number at step ${d[o]}`; free = d[o + at('body_load')] > 0 ? 0 : free + 1; if (free > 30) for (const [w, l] of place) { const x = d[o + at(w + '_travel')], y = d[o + at(w + '_tyre')]; out.deep = Math.max(out.deep, x - l.travel / 1000, -.01 - x); out.flat = Math.max(out.flat, y); } out.miss = Math.max(out.miss, Math.abs(d[o + at('e_miss')] - (out.last || 0))); out.last = d[o + at('e_miss')]; } out.steps += rows; seen = T.count; };
      for (let t = 2; t <= 600; t += 2) { ride({ seed: t + b + n * 1000, cap: t }); look(); G.setFar(0); } G.E.record(0); out.x = Math.round(G.E.state().x / 50); return out; }, [b, n]); for (const e of one.errors) fail('page error: ' + e); await one.c.close(); return r; };
  const marks = [], rides = +arg('seeds', 1), start = +arg('first', 0); for (let n = start; n < start + rides; n++) for (const b of bikes) { const r = await tenMinutes(b, n); if (n === start) marks.push(r);
    console.log(`bike ${b}${n ? ` seed ${n}` : ''}  ${r.steps} steps, ${r.x} m, past the travel by at most ${(r.deep * 1000).toFixed(0)} mm, tyre squashed by ${(r.flat * 1000).toFixed(0)} mm, ${r.miss.toFixed(4)} J, mark ${r.mark.toString(16)}`); if (r.bad) fail(`bike ${b}: ${r.bad}`); if (r.steps < 70000) fail(`bike ${b}: only ${r.steps} steps`); if (r.deep > .12) fail(`bike ${b}: a wheel was ${(r.deep * 1000).toFixed(0)} mm out of its place`); if (r.flat > .25) fail(`bike ${b}: a tyre was squashed by ${(r.flat * 1000).toFixed(0)} mm`); if (r.miss > .03) fail(`bike ${b}: ${r.miss} J of motion in one step come from a force the recorder does not know`); }
  // the same rides once more, the other way round
  let same = 0; for (const [i, b] of [...bikes.entries()].reverse()) { const again = await tenMinutes(b, start), was = marks[i]; if (again.mark === was.mark && again.steps === was.steps) same++; else fail(`bike ${b}: the same ride once more gave the mark ${again.mark.toString(16)}, not ${was.mark.toString(16)}. Something from outside the ride gets into it`); } console.log(`the first ${bikes.length} rides once more: ${same} the same to the last bit`);
  // The bike dropped on rocks, a step and logs in every position. When two points of the belly touch almost on one spot, the solver drops one of them, and the recorder must not count what that one pushed a step before (#31: up to 1.5 J here).
  // On a ten-minute ride that comes up in about one of a hundred. `spare`: how often it happened; none, and this looks at nothing
  await page.addScriptTag({ path: fileURLToPath(new URL('./telemetry.js', import.meta.url)) }); let spare = 0;
  for (const b of bikes) { const r = await page.evaluate(b => { const E = G.E, N = TELE.N, miss = TELE.NAMES.indexOf('e_miss'), out = { n: 0, worst: 0, at: '', spare: 0 }; let q = b + 1; Math.random = () => (q = (q * 16807) % 2147483647) / 2147483647;
      for (let x = 800; x < 2600; x += 97) for (let turned = -150; turned <= 180; turned += 30) { G.start({ n: 'drop', p: 'flat 30 0|rocks 30|step 20|logs 3 9|flat 30 0', w: 5, help: .5, t: 0, seed: 1 }, b); const T = E.record(120), count = T.contact; T.contact = (c, i) => { const own = [c.getFixtureA(), c.getFixtureB()].some(f => f.getBody() === T.bike.c); if (own && c.v_pointCount < c.getManifold().pointCount && c.v_points[1].normalImpulse > 0) out.spare++; count(c, i); };
        telePlace(E, E.bodies(), [x, 1, turned, 4, -6], b); G.press({}); let last = 0; for (let i = 0; i < 120; i++) { E.step(1 / 120, true); const m = T.data[i * N + miss]; if (Math.abs(m - last) > out.worst) { out.worst = Math.abs(m - last); out.at = `place ${x}, turned ${turned}, step ${i + 1}`; } last = m; } out.n++; } E.record(0); return out; }, b);
    spare += r.spare; console.log(`bike ${b}  dropped ${r.n} times, ${r.worst.toFixed(4)} J`); if (!(r.worst <= .03)) fail(`bike ${b}, dropped at ${r.at}: ${r.worst} J of motion in one step come from a force the recorder does not know`); }
  console.log(`${spare} times the solver left out a point that had pushed a step before`); if (!spare) fail('in no drop did the solver leave out a point, so the recorder was not tested on that; change the drops');
  // a bike from before front and rear had numbers of their own: the entry of the first bike as it was in the first baseline
  const r = await page.evaluate(() => { const d = G.DEFS[0], keep = d.ph, { front, rear, tyre, stand, ...n } = keep; d.ph = PHYS.fill({ ...n, sag: 8.6, damp: .42, stop: 11 }); try { return [0, 21, 45].map(i => { const L = G.LV[i]; G.start({ ...L }, 0); const r = ride({ seed: i + 1, chase: L.chase, cap: 420 }); return { i, ok: r.ok, t: r.t, falls: r.falls }; }); } finally { d.ph = keep; } });
  for (const { i, ok, t, falls } of r) { console.log(`an old entry, level ${i + 1}: ${ok ? 'finished' : 'STUCK'}, ${t} s, ${falls} falls`); if (!ok) fail(`a bike without suspension numbers does not finish level ${i + 1}`); }
} else if (mode === 'endless') {
  // two hours of riding in total: distance must keep growing and the world must not pile up
  for (const b of bikes) for (let n = 0; n < (b < 3 ? seeds : 1); n++) { const r = await page.evaluate(([b, n]) => { let q = n * 7919 + b * 131 + 11; Math.random = () => (q = (q * 16807) % 2147483647) / 2147483647; G.start({ n: 'e', w: (n * 3 + b) % 8, help: 1, t: 0, endless: 1, seed: n * 77 + b }, b, { k: 'end' }); const L = [], near = new Set(); let last = 0, still = 0; for (let T = 60; T <= 1200; T += 60) { const r = ride({ seed: n * 31 + T + b + 1, cap: T }), m = Math.round(r.x / 50); if (m - last < 5) { still++; near.add(G.E.info().all.filter(o => Math.abs((o.x ?? o.x0) - r.x) < 500).map(o => o.k).join(' ') + ' at ' + r.at + ' ' + JSON.stringify(r.hard)); } L.push(m); last = m; G.setFar(m); } return { L, still, near: [...near].join(' ; '), obs: G.E.info().obs, falls: G.state().falls }; }, [b, n]);
    console.log(`bike ${b}  ${r.L.join(' ')} m  ${r.falls} falls  ${r.obs} objects`); if (r.still) console.log('        slow near ' + r.near); if (r.still > 3) fail(`endless, bike ${b} seed ${n}: stuck for ${r.still} minutes near ${r.near}`); if (r.obs > 400) fail(`endless: ${r.obs} objects kept`); }
} else {
  // a month of daily tracks, and random drawings
  const days = [...Array(31)].map((_, i) => 20270101 + i);
  for (const d of days) { const r = await page.evaluate(d => { G.start(G.dayLevel(d), d % 8); return ride({ seed: d % 997, cap: 300 }); }, d); if (!r.ok) fail(`daily ${d}: ${r.at}`); }
  console.log(`${days.length} daily tracks`); let done = 0; const N = 40;
  for (let n = 0; n < N; n++) { const r = await page.evaluate(n => { let q = n * 7919 + 3; const R = () => (q = (q * 16807) % 2147483647) / 2147483647, h = []; let v = 24; for (let i = 0; i < 150; i++) { v = Math.max(3, Math.min(60, v + (R() - .5) * 9)); h.push(Math.round(v)); } const s = []; for (let i = 0; i < 6; i++) s.push(['mwblrc'[R() * 6 | 0], 14 + i * 21 + (R() * 6 | 0)]); const T = { w: n % 8, h, s }; if (JSON.stringify(G.trackDec(G.trackEnc(T))) !== JSON.stringify(T)) throw Error('track code changed the drawing'); G.start(G.trackLevel(T), n % 8); return ride({ seed: n + 1, cap: 300 }); }, n); done += r.ok; if (!r.ok) console.log(`drawing ${n}: ${r.at}`); }
  // a drawing can be anything, so a few impossible ones are normal: the author has to finish it before sending it
  console.log(`${done}/${N} random drawings finished`); if (done < N * .85) fail(`only ${done} of ${N} random drawings can be finished`);
}
for (const e of errors) fail('page error: ' + e);
if (arg('json')) writeFileSync(arg('json'), JSON.stringify(out));
await browser.close(); site.close(); console.log(bad ? `${bad} problems` : 'all good'); process.exit(bad ? 1 : 0);
