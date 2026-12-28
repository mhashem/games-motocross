// Checks on the level data alone, with no browser: fast enough to run on every save.
import { setFlagsFromString } from 'node:v8';
import { runInNewContext } from 'node:vm';
import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
globalThis.window = globalThis;
const load = f => (0, eval)(readFileSync(new URL('../web/' + f, import.meta.url), 'utf8'));
load('levels.js'); load('rider.js'); load('bikeart.js'); load('quadart.js');
const tele = await import('../tools/telemetry.mjs'), { posesOf } = await import('../tools/poses.mjs');
const { LEVELS, TRAILS, WORLDS, TOUR, GATES, PIECES, MOUNTAIN } = window;
const parse = p => p.split('|').map(q => { const [k, ...v] = q.trim().split(' '); return { k, v: v.map(n => isNaN(n) ? n : +n) }; });
// piece: smallest and largest allowed numbers, from what the bikes can do
const LIMITS = { flat: [[1, 60]], hill: [[20, 110], [22, 60]], to: [[-220, 260], [20, 60]], drop: [[40, 230]], step: [[8, 30]], logs: [[1, 8], [6, 20]], mud: [[20, 90], [0, 4]], water: [[24, 70], [20, 70]], rocks: [[16, 70]], whoops: [[1, 9], [4, 18]], jump: [[30, 110]], ramp: [], gap: [[30, 60], [100, 285]], bridge: [], crumble: [[180, 550]], seesaw: [], lift: [[300, 500]], stones: [[2, 9], [20, 46]], loose: [null, [1, 6]], cp: [], coins: [[1, 12]], ice: [[20, 70], [-150, 120]], sand: [[20, 80], [3, 20]], boost: [], leap: [[240, 400]], spring: [[60, 240]], fan: [[200, 580], [0, 1]], wind: [[20, 80], [2, 15]], tunnel: [[30, 90]], hammer: [[1, 3]], drum: [[1, 8]], elevator: [[80, 300]] };
const MOON = { gap: [[30, 62], [100, 440]], leap: [[240, 600]], spring: [[60, 310]] };

test('there are 100 levels, ten in each of ten worlds', () => {
  assert.equal(LEVELS.length, 100); assert.equal(TOUR.length, 10); assert.equal(GATES.length, 10); assert.equal(new Set(TOUR).size, 10); assert.equal(WORLDS.filter(w => !w.peak).length, 10); assert.ok(WORLDS.slice(0, 10).every(w => !w.peak), 'codes of drawn tracks hold one digit for the world, so the first ten stay');
  LEVELS.forEach((l, i) => assert.equal(l.w, TOUR[Math.floor(i / 10)], `level ${i + 1} is in the wrong world`));
});

test('every level has a name of its own, a target time, and known pieces within limits', () => {
  assert.equal(new Set(LEVELS.map(l => l.n)).size, 100);
  LEVELS.forEach((l, i) => { const at = `level ${i + 1} (${l.n})`; assert.ok(l.n.length <= 18, at + ': name too long'); assert.ok(l.t > 5 && l.t < 260, at + ': target time'); assert.ok(l.p.includes('|cp|'), at + ': no checkpoint');
    for (const { k, v } of parse(l.p)) { const lim = (WORLDS[l.w].grav && MOON[k]) || LIMITS[k]; assert.ok(lim, `${at}: unknown piece "${k}"`); lim.forEach((r, n) => { if (!r || v[n] === undefined && k === 'fan') return; assert.ok(v[n] >= r[0] && v[n] <= r[1], `${at}: ${k} ${v.join(' ')} is outside ${r}`); }); } });
});

// mountains: what the pieces may be asked for
const HIGH = { ...LIMITS, rise: [[-42, 50], [20, 160], null, null, [1, 5]], slope: [[25, 45], [60, 230]], ledges: [[2, 6], [8, 30], [0, 20]], chasm: [[100, 270], [20, 50], [-60, 40]], crack: [[200, 480], [0, 100]], gate: [[126, 150]], rope: [] }, GROUND = ['hard', 'grass', 'rock', 'scree', 'mud', 'sand', 'snow'];
test('twelve mountain trails: names, pieces, coins and bikes make sense', () => {
  assert.equal(TRAILS.length, 12); assert.equal(new Set([...TRAILS, ...LEVELS].map(l => l.n)).size, 112); assert.ok(TRAILS.slice(0, 3).every(l => l.can === '012345678'), 'the first three are for every bike'); assert.ok(TRAILS.every(l => l.can.length >= 2 && [...l.can].every((k, i) => k < 9 && (!i || k > l.can[i - 1])))); for (let b = 0; b < 9; b++) assert.ok(TRAILS.filter(l => l.can.includes(b)).length >= 4, `bike ${b} has too few trails`);
  TRAILS.forEach((l, i) => { const at = `trail ${i + 1} (${l.n})`; assert.ok(WORLDS[l.w].peak, at + ': not a mountain world'); assert.ok(l.up[0] >= 0 && l.up[1] <= 1 && l.up[1] > l.up[0] + .2, at + ': place on the mountain'); if (i) assert.ok(l.help <= TRAILS[i - 1].help && l.c >= TRAILS[i - 1].c, at + ': easier than the one before');
    for (const { k, v } of parse(l.p)) { const lim = HIGH[k]; assert.ok(lim, `${at}: unknown piece "${k}"`); lim.forEach((r, n) => { if (r && v[n] !== undefined) assert.ok(v[n] >= r[0] && v[n] <= r[1], `${at}: ${k} ${v.join(' ')} is outside ${r}`); }); const g = k === 'ledges' ? v[3] : k === 'rise' || k === 'slope' ? v[2] : undefined; assert.ok(g === undefined || GROUND.includes(g), `${at}: ground ${g}`); } });
});

test('no two levels are alike', () => {
  // a level as the set of its neighbouring pairs of pieces, ignoring filler
  const sig = l => { const k = parse(l.p).map(q => q.k).filter(k => !['flat', 'cp', 'coins'].includes(k)); return new Set(k.slice(1).map((b, i) => k[i] + '>' + b)); }, S = LEVELS.map(sig); let worst = [0];
  for (let i = 0; i < 100; i++) for (let j = 0; j < i; j++) { const both = [...S[i]].filter(x => S[j].has(x)).length, r = both / (S[i].size + S[j].size - both); if (r > worst[0]) worst = [r, j + 1, i + 1]; }
  assert.ok(worst[0] < .45, `levels ${worst[1]} and ${worst[2]} share ${Math.round(worst[0] * 100)}% of their layout`);
});

test('it keeps getting harder: less help every level, and something new in every world', () => {
  for (let i = 1; i < 100; i++) assert.ok(LEVELS[i].help <= LEVELS[i - 1].help, `level ${i + 1} helps more than the one before`);
  assert.ok(LEVELS[0].help === 1 && LEVELS[99].help <= .15);
  const met = new Set(); TOUR.forEach((_, k) => { const now = new Set(LEVELS.slice(k * 10, k * 10 + 10).flatMap(l => [...parse(l.p).map(q => q.k), l.chase && 'chase', l.night && 'night', l.rain && 'rain', WORLDS[l.w].lava && 'lava', WORLDS[l.w].grav && 'gravity'].filter(Boolean))); assert.ok([...now].some(x => !met.has(x)), `world ${k + 1} brings nothing new`); now.forEach(x => met.add(x)); });
  TOUR.forEach((_, k) => assert.ok(LEVELS[k * 10 + 9].boss, `world ${k + 1} has no final level`));
});

test('star gates can always be passed', () => {
  GATES.forEach((n, k) => { assert.ok(k === 0 || n > GATES[k - 1]); assert.ok(n <= k * 10 * 1.7, `world ${k + 1} asks for ${n} stars, too many for ${k * 10} levels`); });
});

test('pieces that end in a pile are not followed by one that needs a clean run-up', () => {
  LEVELS.forEach((l, i) => { const P = parse(l.p).filter(q => q.k !== 'flat' && q.k !== 'cp'); P.forEach((q, n) => assert.ok(!(q.k === 'loose' && P[n + 1] && ['spring', 'hammer', 'fan'].includes(P[n + 1].k)), `level ${i + 1}: loose things before ${P[n + 1] && P[n + 1].k}`)); });
});

test('the mountain is the one players already know', () => {
  // saved progress points into these tracks: if this changes on purpose, plan for players who are half way up
  let x = 7; for (let p = 0; p < MOUNTAIN.parts; p++) for (const c of MOUNTAIN.level(p).p) x = (x * 31 + c.charCodeAt(0)) >>> 0;
  assert.equal(x, 1326738715);
});

test('the endless road uses only known pieces at every difficulty', () => {
  let q = 5; const R = () => (q = (q * 16807) % 2147483647) / 2147483647, last = [];
  for (let n = 0; n < 4000; n++) for (const { k } of parse(PIECES(n / 4000 * 1.35, R, last, 1))) assert.ok(LIMITS[k], k);
});

test('the rider is drawn from known steps, and holds on in every pose', () => {
  const { PARTS, ORDER, ride } = window.RIDER, colour = c => /^(#[0-9a-f]{3,6}|rgba\([\d,.]+\))$/.test(c) || (ORDER.includes(c[0]) && /^.([+-]\d+)?$/.test(c));
  for (const id in PARTS) { let open = 0; for (const op of PARTS[id].ops) { const [k, d, paint, ...more] = op.split('|'), at = `${id}: ${op.slice(0, 40)}`; assert.equal(more.length, { f: 0, l: 1, c: 0, e: 0, p: 2 }[k], at); if (k === 'c') open++; if (k === 'e') open--; assert.ok(open === 0 || (open === 1 && k !== 'p'), at + ': one cut-out at a time'); if (k !== 'c' && k !== 'e') { const q = paint.split(' '); assert.ok(q.length === 1 || q.length > 5, at); (q.length > 1 ? q.slice(4) : q).forEach(c => assert.ok(colour(c), `${at}: ${c}`)); assert.match(d, /^M/, at); } } assert.equal(open, 0, id); }
  const far = (a, b) => Math.hypot(a[0] - b[0], a[1] - b[1]);
  for (const P of [...window.BIKEART.BIKES.map(b => b.pose), { hip: [-19, -51.5], foot: [0, -7], hand: [14, -65], stand: 1 }, { hip: [-18, -46], foot: [17, -18.5], hand: [10, -61], stand: .5 }]) for (let lean = -1.2; lean <= 1.3; lean += .3) for (const up of [0, .5, 1]) for (const bob of [-1.5, 0, 1.2]) { const J = ride(P, lean, up, bob), at = `lean ${lean.toFixed(1)}, up ${up}, bob ${bob}`;
    assert.deepEqual(J.hand, P.hand, at); assert.ok(far(J.ank, P.foot) < 7, at + ': boot off the peg'); for (const [a, b, l] of [[J.hip, J.kn, 23.6], [J.kn, J.ank, 23.8], [J.sh, J.el, 17], [J.el, J.hand, 17]]) assert.ok(far(a, b) > l * .55 && far(a, b) < l * 1.08, `${at}: a limb is ${far(a, b).toFixed(1)} instead of ${l}`); }
});

test('the new bikes have the sizes of their class, and drawing steps that both games know', () => {
  const { ORDER, BIKES, BOX } = window.BIKEART, mm = 1480 / 80, colour = c => /^(#[0-9a-f]{6}|rgba\([\d,.]+\))$/.test(c) || (ORDER.includes(c[0]) && /^.([+-]\d+)?$/.test(c)); assert.deepEqual(BIKES.map(b => b.id), ['red', 'green', 'orange', 'blue', 'moto']);
  for (const b of BIKES) { const road = b.id === 'moto', close = (v, a, z, what) => assert.ok(v >= a && v <= z, `${b.id}: ${what} is ${v.toFixed(0)}`);
    close(b.L * mm, 1475, 1490, 'wheelbase'); if (!road) assert.ok(b.rf > b.rr, 'the front wheel is the larger one'); close(b.rf * mm * 2, road ? 590 : 680, road ? 620 : 710, 'front wheel'); close(b.rr * mm * 2, road ? 610 : 655, road ? 640 : 685, 'rear wheel');
    for (const id in BOX) { let open = 0; for (const op of b.parts[id]) { const [k, d, paint, ...more] = op.split('|'), at = `${b.id} ${id}: ${op.slice(0, 50)}`; assert.ok({ f: [0], l: [1, 3], c: [0], e: [0], p: [2] }[k].includes(more.length), at); if (k === 'c') open++; if (k === 'e') open--; assert.ok(open === 0 || (open === 1 && k !== 'p'), at + ': one cut-out at a time'); if (k !== 'e') { assert.match(d, /^M[-\d. MLCZ]+$/, at); const [x, y, w, h] = BOX[id], n = d.match(/-?\d+(\.\d+)?/g).map(Number); if (!open) n.forEach((v, i) => assert.ok(i % 2 ? v > y - 4 && v < y + h + 4 : v > x - 4 && v < x + w + 4, at + ': outside its picture')); } if (k !== 'c' && k !== 'e') { const q = paint.split(' '); assert.ok(q.length === 1 || (q.length > 5 && q.length < 13), at); (q.length > 1 ? q.slice(4) : q).forEach(c => assert.ok(colour(c), `${at}: ${c}`)); } } assert.equal(open, 0, id); } }
});

test('sounds of the ride: every ground has its own colour over 300 Hz, no clicks, nothing shrill, and listening takes no memory', () => {
  load('physics.js'); load('sound.js'); load('ears.js'); const Y = window.EARS, n = 32768, colours = new Map();
  const power = l => { const re = new Float64Array(n), im = new Float64Array(n); for (let i = 0; i < n; i++) re[i] = l[i % l.length] * (.5 - .5 * Math.cos(2 * Math.PI * i / n)); for (let i = 1, j = 0; i < n; i++) { let b = n >> 1; for (; j & b; b >>= 1) j ^= b; j ^= b; if (i < j) [re[i], re[j]] = [re[j], re[i]]; }
    for (let h = 1; h < n; h *= 2) for (let k = 0; k < h; k++) { const c = Math.cos(Math.PI * k / h), s = -Math.sin(Math.PI * k / h); for (let i = k; i < n; i += 2 * h) { const x = re[i + h] * c - im[i + h] * s, y = re[i + h] * s + im[i + h] * c; re[i + h] = re[i] - x; im[i + h] = im[i] - y; re[i] += x; im[i] += y; } } return re.slice(0, n / 2).map((v, i) => v * v + im[i] * im[i]); };
  const sum = (p, a, b) => { let s = 0; for (let i = Math.round(a * n / Y.RATE); i < Math.min(p.length, Math.round(b * n / Y.RATE)); i++) s += p[i]; return s; };
  const all = [...Y.SPECS.map((_, k) => Y.loop(k)), ...Y.ONES.map((_, k) => Y.hit(k))], ids = [...Y.IDS, ...Y.HITS];
  all.forEach((l, k) => { const p = power(l), whole = sum(p, 1, 11025), loop = k < Y.N, top = l.reduce((m, v) => Math.max(m, Math.abs(v)), 0); let most = 0; for (let i = 1; i < l.length; i++) most = Math.max(most, Math.abs(l[i] - l[i - 1]));
    assert.ok(sum(p, 300, 11025) / whole > (loop ? .75 : .45), ids[k] + ': too deep for a phone'); assert.ok(sum(p, 7000, 11025) / whole < .1, ids[k] + ': shrill'); assert.ok(top <= .92, ids[k] + ': too high a peak'); assert.ok(loop ? Math.abs(l[0] - l.at(-1)) < most * .8 : Math.abs(l[0]) < .01 && Math.abs(l.at(-1)) < .001, ids[k] + ': a click at its ends');
    const o = Array.from({ length: 14 }, (_, i) => sum(p, 315 * 2 ** (i / 3 - 1 / 6), 315 * 2 ** (i / 3 + 1 / 6))), t = o.reduce((a, b) => a + b); colours.set(ids[k], o.map(v => Math.max(-30, 10 * Math.log10(v / t)))); });
  // in one band an ear notices about 1.5 dB; asked is twice that as the mean over all bands. The two most alike are 3.6 dB apart
  for (const kind of ['roll', 'tear', 'land']) for (const a of Y.GROUNDS) for (const b of Y.GROUNDS) if (a < b) { const p = colours.get(`${kind} ${a}`), q = colours.get(`${kind} ${b}`), d = Math.sqrt(p.reduce((s, v, i) => s + (v - q[i]) ** 2, 0) / 14); assert.ok(d > 3, `${kind}: ${a} and ${b} sound alike, ${d.toFixed(1)} dB`); }
  // an old bike entry has no `ears`: everything as loud as usual
  const { bars, likes, ears, ...old } = window.PHYS.BIKES[3]; assert.deepEqual(window.PHYS.fill(old).ears, { tyre: 1, skid: 1, land: 1, spring: 1, stop: 1, brake: 1, wind: 1, tone: 1 }); assert.deepEqual(window.PHYS.fill({ ...old, ears: { wind: .5 } }).ears.wind, .5);
  setFlagsFromString('--expose-gc'); const gc = runInNewContext('gc'), e = Y.ears(ears); e.in[18] = 9; e.in[19] = 56; e.in[20] = 13; e.in[0] = e.in[9] = 28; e.in[1] = e.in[10] = 9; for (let i = 0; i < 20000; i++) { e.in[0] = 20 + i % 17; e.step(1 / 120); }
  gc(); const before = process.memoryUsage().heapUsed; for (let i = 0; i < 20000; i++) { e.in[0] = 20 + i % 17; e.step(1 / 120); } const took = process.memoryUsage().heapUsed - before; assert.ok(took < 200000, `20000 steps of listening took ${took} bytes`); });

test('every bike has an engine sound, and the Java copy is compared with the current one', async () => {
  load('sound.js'); const { stale } = await import('../tools/sounds.mjs'), used = [...readFileSync(new URL('../web/bikes.js', import.meta.url), 'utf8').matchAll(/sound: '(\w+)'/g)].map(m => m[1]).concat(window.BIKEART.BIKES.map(b => b.sound), window.QUADART.BIKE.sound);
  assert.equal(used.length, 9); assert.equal(used.filter(s => s === window.QUADART.BIKE.sound).length, 1, 'the quad has a voice of its own'); for (const k of used) assert.ok(window.SOUND.KINDS[k], 'no engine called ' + k); assert.equal(stale(), '', 'run node tools/sounds.mjs');
});

test('the table of what suits the quad has a letter for every track, and a reason for every hard one', () => {
  load('fit.js'); const F = window.FIT, q = F.quad; assert.match(q.levels, /^[yhn]{100}$/); assert.match(q.mountain, /^[yhn]{8}$/); const hard = [...q.levels].flatMap((c, i) => c === 'y' ? [] : [String(i + 1)]).concat([...q.mountain].flatMap((c, i) => c === 'y' ? [] : ['m' + (i + 1)])); assert.deepEqual(Object.keys(q.why).sort(), hard.sort()); assert.equal(F.level('quad', 0), 1); assert.equal(F.level('red', 19), 1, 'the motorcycles suit everything'); assert.equal(F.level('quad', 34), .5);
});

test('every bike has a full set of riding numbers', () => {
  load('physics.js'); const B = window.PHYS.BIKES, kinds = window.SOUND ? window.SOUND.KINDS : (load('sound.js'), window.SOUND.KINDS); assert.deepEqual(B.map(b => b.id), ['trail', 'scram', 'maxi', 'red', 'green', 'orange', 'blue', 'moto', 'quad']);
  assert.deepEqual(B.slice(3, 8).map(b => b.id), window.BIKEART.BIKES.map(b => b.id)); assert.ok(kinds);
  // the quad is another kind of machine, with limits of its own from the real one: about twice as heavy as a 450 with its rider, shorter travel on harder springs, tyres that give way twice as far for their load
  const quad = B[8], ratio = (317 + 75) / 187; assert.equal(quad.id, window.QUADART.BIKE.id); assert.ok(Math.abs(quad.mass - ratio) < .05, 'mass'); assert.deepEqual([quad.front.travel, quad.rear.travel], [175, 203], '6.9 and 8.0 inches'); assert.ok(Math.abs(window.QUADART.BIKE.L - 1285 / 18.5) < .1 && Math.abs(window.QUADART.BIKE.r - 26 * 25.4 / 2 / 18.5) < .1, 'wheelbase and tyres'); assert.ok(quad.max < Math.min(...B.slice(0, 8).map(b => b.max))); assert.ok(quad.tyre[0] / quad.mass < .6 * B[3].tyre[0] && quad.tyre[2] > 80, 'soft tyres'); assert.ok(quad.steady > .9 && quad.agile < .8); assert.ok(quad.four.loss > 0 && quad.four.top > 0 && quad.four.time > .1 && quad.four.time < 1 && quad.four.lock > 0); assert.ok(quad.rider.mass < .6 * B[3].rider.mass, 'his weight counts less');
  for (const l of [quad.front, quad.rear]) { assert.ok(l.stop[0] < l.travel / 2 && l.lever[0] >= l.lever[1] && quad.tyre[0] > 6 * l.rate); const x = (load => { load = window.LEG ? window.LEG.of(l).rest(46.7) / l.travel : .3; return load; })(); assert.ok(x > .25 && x < .38, `stands at ${x} of its travel`); } assert.ok(quad.gears.length === 3 && quad.gears.at(-1) >= 1.02); for (const g in quad.grip) assert.ok(quad.grip[g] > .85 && quad.grip[g] < 1.1); assert.ok(B.slice(0, 8).every(b => !b.four && !b.head), 'only the quad has four driven wheels');
  for (const b of B.slice(0, 8)) { const within = (k, lo, hi) => [].concat(b[k]).forEach(v => assert.ok(v >= lo && v <= hi, `${b.id}: ${k} is ${v}`));
    within('max', 560, 720); within('power', 50, 120); within('pull', .2, 1); assert.equal(b.pull.length, 6); assert.ok(Math.max(...b.pull) > .98); within('mass', .9, 1.4); within('com', 12, 22); within('agile', .8, 1.2); within('steady', 0, 1); within('stand', 5, 10);
    for (const l of [b.front, b.rear]) { const at = (k, lo, hi) => [].concat(l[k]).forEach(v => assert.ok(v >= lo && v <= hi, `${b.id}: ${k} is ${v}`)); at('mass', .05, .2); at('travel', 180, 360); at('rate', 150, 400); at('pre', 0, 60); at('compress', 5, 60); at('rebound', 5, 40); at('hold', 0, 6); at('lever', 1, 4); assert.ok(l.stop[0] < l.travel / 2, b.id + ': the rubber takes half of the travel'); assert.ok(l.lever[0] >= l.lever[1], b.id + ': the shock must not get softer on the way in'); }
    assert.equal(b.tyre.length, 4); assert.ok(b.tyre[0] > 8 * b.front.rate && b.tyre[2] < 80, b.id + ': the tyre must be much stiffer than the springs');
    b.gears.forEach((g, i) => assert.ok(g > (b.gears[i - 1] || 0), b.id + ': gears must rise')); if (b.gears.length) assert.ok(b.gears.at(-1) >= 1.02, b.id + ' hits the limiter in top gear');
    for (const g of ['hard', 'grass', 'rock', 'mud', 'sand', 'snow']) assert.ok(b.grip[g] > .65 && b.grip[g] < 1.2, `${b.id}: grip on ${g}`); b.likes.forEach(v => assert.ok([1, 2, 3].includes(v))); }
  for (const w of WORLDS) assert.ok(window.PHYS.GROUND[w.ground || 'hard'], w.n);
});

test('a bike written before front and rear had numbers of their own still rides', () => {
  load('suspension.js'); const old = { id: 'old', mass: 1.06, sag: 8.6, damp: .42, stop: 11, belly: 0 }, b = window.PHYS.fill(old); assert.equal(b.stand, 8.6); assert.ok(!('sag' in b) && !('damp' in b) && !('stop' in b)); assert.deepEqual(window.PHYS.fill(b), b, 'filling twice changes nothing');
  for (const s of [b.front, b.rear, window.PHYS.fill({ id: 'bare' }).front]) { const l = window.LEG.of(s), x = l.rest(22.7 * (s === b.front || s === b.rear ? 1.06 : 1)) / l.travel; assert.ok(x > .25 && x < .38, `stands at ${x.toFixed(2)} of its travel`); for (const k in s) assert.ok([].concat(s[k]).every(isFinite), k); }
  // one number given, the rest filled in
  assert.equal(window.PHYS.fill({ ...old, rear: { travel: 280 } }).rear.travel, 280); assert.equal(window.PHYS.fill({ ...old, rear: { travel: 280 } }).rear.rate, b.rear.rate);
});
test('the rider as a weight: what he and the bike do to each other adds up to nothing', () => {
  // a frame without wheels and its rider in free fall, 2 s: he moves with all his strength, the two swing round each other, and momentum and turning of both together stay as they were
  load('weight.js'); const W = window.WEIGHT, h = 1 / 120; for (const b of window.PHYS.BIKES) for (const [gx, gy] of [[1, -1], [-1, 1], [0, 1]]) { const w = W.of(b.rider), n = W.now(), m = 1.13, M = 2.2, J = 1.2, z = [0, 0], v = [3, 2]; let a = .3, turn = 1.5; const at = () => [Math.cos(a), Math.sin(a)];
    { const [c, s] = at(); n.x = w.atX * c - w.atY * s; n.y = w.atX * s + w.atY * c; n.vx = v[0] - turn * n.y; n.vy = v[1] + turn * n.x; }
    const all = () => { const p = [M * v[0] + m * n.vx, M * v[1] + m * n.vy]; return [...p, M * (z[0] * v[1] - z[1] * v[0]) + J * turn + m * (n.x * n.vy - n.y * n.vx)]; }, was = all(); let far = 0;
    for (let i = 0; i < 240; i++) { const [c, s] = at(); W.aim(n, w, gx > 0 ? w.fwd : gx < 0 ? -w.back : 0, gy > 0 ? w.up : -w.tuck, h); W.hold(n, w, m, z[0], z[1], c, s, z[0], z[1], v[0], v[1], turn, 1 / M, 1 / J, 0, h); const rx = n.x - z[0], ry = n.y - z[1]; turn -= (rx * n.fy - ry * n.fx) / J * h; v[0] -= n.fx / M * h; v[1] -= n.fy / M * h; n.vx += n.fx / m * h; n.vy += n.fy / m * h; z[0] += v[0] * h; z[1] += v[1] * h; n.x += n.vx * h; n.y += n.vy * h; a += turn * h; far = Math.max(far, Math.abs(n.dx), Math.abs(n.dy)); }
    all().forEach((v, i) => assert.ok(Math.abs(v - was[i]) < 1e-9, `${b.id}: ${['push along', 'push up', 'turning'][i]} ${was[i]} -> ${v}`)); assert.ok(far > .05 && far < .5, `${b.id}: he moved by ${far.toFixed(2)} m`); }
});
test('a bike written before the rider had numbers of his own gets a whole rider', () => {
  const b = window.PHYS.fill({ id: 'old', mass: 1.2, front: { travel: 280 } }); for (const o of [b.rider, b.help]) for (const k in o) assert.ok([].concat(o[k]).every(isFinite), k); assert.ok(Math.abs(b.rider.mass * 1.2 - .27) < 1e-9, 'the same rider on a heavier bike'); assert.deepEqual(window.PHYS.fill(b), b);
  const c = window.PHYS.fill({ id: 'old', rider: { back: 5 }, help: { turn: 4 } }); assert.equal(c.rider.back, 5); assert.equal(c.rider.fwd, b.rider.fwd); assert.equal(c.help.turn, 4); assert.equal(c.help.back, b.help.back);
  // what is left for the frame is a real thing: its weight lies between the ground and the seat, and it takes some force to turn it
  for (const b of window.PHYS.BIKES) { const r = b.rider, sprung = 1 - b.front.mass - b.rear.mass, y = (sprung * b.com - r.mass * r.at[1]) / (sprung - r.mass); assert.ok(r.mass < .32 && y > -6 && y < 12, `${b.id}: the frame's weight is at ${y.toFixed(1)}`); assert.ok(r.fwd <= r.arms[2] / 20 && r.up <= r.legs[3] / 20, b.id + ': he cannot reach where he wants to go'); }
});
test('the drawn rider is where the simulated one is, and his limbs keep their length', () => {
  const R = window.RIDER, poses = readFileSync(new URL('../native/tests/data/poses.txt', import.meta.url), 'utf8'); assert.equal(poses, posesOf(), 'run node tools/poses.mjs');
  const src = readFileSync(new URL('../web/bikes.js', import.meta.url), 'utf8'), P = [...src.matchAll(/id: '(\w+)', pose: (\{[^}]*\})/g)].map(m => (0, eval)('(' + m[2] + ')')).concat(window.BIKEART.BIKES.map(b => b.pose), window.QUADART.BIKE.pose); let far = 0;
  window.PHYS.BIKES.forEach((b, k) => { const p = P[k], r = b.rider, seat = R.mass(R.ride(p)), limb = (a, b) => Math.hypot(a[0] - b[0], a[1] - b[1]);
    for (let dx = -r.back; dx <= r.fwd; dx += 1) for (let dy = -10; dy <= r.up; dy += 1) { const J = R.ride(p, dx, dy), m = R.mass(J), off = Math.hypot(m[0] - seat[0] - dx, m[1] - seat[1] + dy); far = Math.max(far, off); assert.ok(off < 7.5, `${b.id}: drawn ${off.toFixed(1)} px beside the simulated rider at ${dx}, ${dy}`);
      for (const [a, b2, l, n] of [['sh', 'el', 0, 'arm'], ['el', 'hand', 1, 'forearm'], ['hip', 'kn', 2, 'thigh'], ['kn', 'ank', 3, 'shin'], ['sh2', 'el2', 0, 'arm'], ['el2', 'hand2', 1, 'forearm'], ['hip2', 'kn2', 2, 'thigh'], ['kn2', 'ank2', 3, 'shin']]) { const s = limb(J[a], J[b2]) / R.LIMBS[l]; assert.ok(s > .55 && s < 1.03, `${b.id}: ${n} is ${s.toFixed(2)} of its length at ${dx}, ${dy}`); }
      assert.deepEqual(J.hand, p.hand); assert.ok(J.hip[1] < p.hip[1] + 12, `${b.id}: he sinks into the seat at ${dx}, ${dy}`); } });
});
test('the leg: force and energy belong together, and it only gets stiffer', () => {
  load('suspension.js'); for (const b of window.PHYS.BIKES) for (const s of [b.front, b.rear]) { const l = window.LEG.of(s), F = x => l.spring(x) + l.stops(x), d = 1e-5; let last = F(-.01); for (let x = -.0095; x < l.travel + .05; x += .0005) { const f = F(x); assert.ok(f > last, `${b.id}: softer at ${x}`); last = f; assert.ok(Math.abs((l.energy(x + d) - l.energy(x - d)) / 2 / d - f) < .01 + Math.abs(f) * 1e-3, `${b.id}: energy at ${x}`); assert.ok(l.damper(x, 1) > 0 && l.damper(x, -1) > 0 && l.rubber(x, 1 / 120) >= 0); } }
});
test('the tyre in its rig: grip rises to the best slip, falls beyond it, on every ground, and never passes what the ground can hold', async () => {
  const { rig, sweep, SLIPS, GROUNDS, FILE } = await import('../tools/tyres.mjs'), curve = (r, z) => Math.sign(z) * r.mu * Math.min(1, Math.abs(z) / r.grip.slip) * r.grip.left(z);
  for (const b of window.PHYS.BIKES) for (const g of GROUNDS) for (const v of [3, 12]) { const h = SLIPS.map(z => { const r = rig(b, g, z, v), off = Math.abs(r.hold - curve(r, z)) / r.mu, who = `${b.id} on ${g}, slip ${z} at ${v} m/s: ${r.hold.toFixed(3)}`;
      // off the curve because of what is left of the damping of a standing wheel, and of the step of 1/120 s. Measured: at most 3.4% at 3 m/s and 1.0% at 12; allowed is half as much again
      assert.ok(off < (v < 5 ? .05 : .015), `${who}, the curve says ${curve(r, z).toFixed(3)}`); assert.ok(r.most <= r.mu * 1.0001, `${who}: pushes ${r.most} times its load`); assert.ok(r.hold * z > 0, `${who}: pushes the wrong way`); return Math.abs(r.hold); });
    const top = h.indexOf(Math.max(...h)), good = window.PHYS.BIKES.find(x => x === b).hold[g][0]; assert.ok(Math.abs(SLIPS[top]) >= good * .55 && Math.abs(SLIPS[top]) <= good * 2.5, `${b.id} on ${g}: holds best at ${SLIPS[top]}`); assert.ok(h.at(-1) < h[top] * .97 && h[0] < h[top] * .97, `${b.id} on ${g}: spinning costs nothing`); }
  assert.deepEqual(readFileSync(FILE, 'utf8').trim().split('\n').slice(1), sweep(), 'run node tools/tyres.mjs');
});
test('the tyre in its rig: the push builds up over a short way, and a standing wheel holds still', async () => {
  const { rig } = await import('../tools/tyres.mjs');
  for (const b of window.PHYS.BIKES) for (const v of [2, 6, 12]) { const p = [], best = b.hold.hard[0], r = rig(b, 'hard', best * .8, v, 240, (push, load) => p.push(push / load)); const end = p.at(-1), n = p.findIndex(x => x > end * .63), way = n * v / 120; // metres until 63% of the force
    assert.ok(n >= 0 && way < .3 + 2 * v / 120, `${b.id} at ${v} m/s: 63% of the push after ${way.toFixed(2)} m`); if (v < 7) assert.ok(p[0] < end * .75, `${b.id} at ${v} m/s: the push is there at once`); assert.ok(r.most < end * 1.1, `${b.id}: overshoots`); }
  // let go of a wheel that was dragged along: it stops within a few centimetres and does not swing back and forth
  for (const b of window.PHYS.BIKES) { const r = rig(b, 'hard', 0, 0, 60, (push, load, w) => { assert.ok(Math.abs(push) < 1e-6 * 28 + 1e-9, b.id + ': a standing wheel pushes'); }); assert.ok(Math.abs(r.load - 28) < 1); }
});
test('a tyre entry can leave things out, and every ground has its curve', () => {
  const P = window.PHYS, old = { id: 'old', mass: 1.06, sag: 8.6, damp: .42, stop: 11 }, b = P.fill(old); assert.equal(b.tread, 'dual'); assert.ok(b.ease > 0 && b.ease < 1 && b.wheel.length === 2); assert.deepEqual(Object.keys(b.hold).sort(), Object.keys(P.GROUND).sort()); assert.deepEqual(P.fill({ ...old, tread: 'road' }).hold.mud, P.fill({ ...b, tread: 'road' }).hold.mud);
  for (const x of P.BIKES) { assert.ok(x.ease >= .5 && x.ease <= .85, x.id + ': the help against spinning takes a share of the pull, never all of it'); for (const g in x.hold) { const [slip, slide, fade, dig, build, settle, roll] = x.hold[g]; assert.ok(slip > .05 && slip < .35 && slide >= .6 && slide < 1 && fade > 0 && dig >= build && build > .05 && settle > 0 && roll > 0 && roll < .1, `${x.id} on ${g}`); }
    for (const g of ['mud', 'sand', 'scree']) assert.ok(x.hold[g][6] > 2 * x.hold.hard[6] && x.hold[g][0] > x.hold.hard[0], `${x.id}: ${g} rolls as easily as hard ground`); }
});
test('telemetry baselines are as they were recorded, and the page of fields is up to date', async () => {
  // v0 is the physics before any of the four physics issues. If this line has to change, something is wrong
  assert.deepEqual(tele.locks()[0], ['v0', '29f6778d78f1e1631d474bc0dffd1d060fadb4c0ddde6f62d12e5e61e0b261a1']); assert.deepEqual(tele.locked(), []);
  assert.ok(await (await import('../tools/telemetry-more.mjs')).doc({ check: true }), 'run node tools/telemetry.mjs doc'); assert.equal(new Set(tele.NAMES).size, tele.N, 'two fields with one name');
});
test('telemetry rides: known pieces, inputs as long as the ride, every bike', () => {
  const rides = tele.read(tele.at('telemetry/scenarios.txt')); assert.ok(rides.terrain >= 1 && rides.length >= 20);
  for (const s of rides) { assert.ok(s.rider ? (s.only ? [s.only] : tele.IDS).every(b => s.drives[b]) : s.drive, s.id + ': no inputs'); for (const d of s.rider ? Object.values(s.drives) : [s.drive]) assert.equal(d.reduce((a, w) => a + Number(w.match(/^[gbx<>-]*?(\d+)$/)[1]), 0), s.steps, s.id + ': inputs and steps differ'); assert.ok(s.trace.every(b => tele.IDS.includes(b)), s.id); }
});

test('a build runs again after a failed download, and only then', async () => {
  const { spawnSync } = await import('node:child_process'), { mkdtempSync, rmSync } = await import('node:fs'), { tmpdir } = await import('node:os'), again = new URL('../tools/again.sh', import.meta.url).pathname;
  // a stand-in for Gradle: counts how often it was called, says `words` and fails until call number `good`
  const run = (words, good) => { const dir = mkdtempSync(tmpdir() + '/again-'), r = spawnSync('bash', [again, 'bash', '-c', 'echo x >> "$0/n"; n=$(wc -l < "$0/n"); [ $n -ge "$2" ] && exit 0; echo "$1" >&2; exit 3', dir, words, String(good)], { env: { ...process.env, WAIT: '0' } }), n = readFileSync(dir + '/n', 'utf8').length / 2; rmSync(dir, { recursive: true }); return [r.status, n]; };
  const busy = "Could not GET 'https://repo.maven.apache.org/maven2/x.pom'. Received status code 429 from server: Too Many Requests";
  assert.deepEqual(run(busy, 1), [0, 1]); assert.deepEqual(run(busy, 3), [0, 3]); assert.deepEqual(run(busy, 99), [3, 5], 'it gives up, and says so'); assert.deepEqual(run('Compilation failed; see the compiler error output for details.', 2), [3, 1], 'a real fault counts at once');
});

test('the marks on the letters (shadda and the like) sit close above them in the Java game', () => {
  for (const font of ['lalezar', 'cairo-bold']) { const b = readFileSync(new URL(`../native/assets/${font}.sdf`, import.meta.url)), W = b.readInt32BE(0), n = b.readInt32BE(8), pad = b.readFloatBE(16), pixels = 24 + n * 32; let seen = 0;
    for (let i = 0; i < n; i++) { const o = 24 + i * 32, [c, x, y, w, h] = [0, 1, 2, 3, 4].map(k => b.readInt32BE(o + k * 4)); if (c < 0x64b || c > 0x652) continue; seen++; let low = h - 1; while (low > 0 && !b.subarray(pixels + (y + low) * W + x, pixels + (y + low) * W + x + w).some(v => v > 127)) low--; assert.ok(h - 1 - low <= pad, `${font}: ${h - 1 - low} empty rows under the mark ${c.toString(16)}, so it stands that far above its letter`); } assert.equal(seen, 8); } });
