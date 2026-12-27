// Checks on the level data alone, with no browser: fast enough to run on every save.
import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
globalThis.window = globalThis;
const load = f => (0, eval)(readFileSync(new URL('../web/' + f, import.meta.url), 'utf8'));
load('levels.js');
const { LEVELS, WORLDS, TOUR, GATES, PIECES, MOUNTAIN } = window;
const parse = p => p.split('|').map(q => { const [k, ...v] = q.trim().split(' '); return { k, v: v.map(n => isNaN(n) ? n : +n) }; });
// piece: smallest and largest allowed numbers, from what the bikes can do
const LIMITS = { flat: [[1, 60]], hill: [[20, 110], [22, 60]], to: [[-220, 260], [20, 60]], drop: [[40, 230]], step: [[8, 30]], logs: [[1, 8], [6, 20]], mud: [[20, 90], [0, 4]], water: [[24, 70], [20, 70]], rocks: [[16, 70]], whoops: [[1, 9], [4, 18]], jump: [[30, 110]], ramp: [], gap: [[30, 60], [100, 285]], bridge: [], crumble: [[180, 550]], seesaw: [], lift: [[300, 500]], stones: [[2, 9], [20, 46]], loose: [null, [1, 6]], cp: [], coins: [[1, 12]], ice: [[20, 70], [-150, 120]], sand: [[20, 80], [3, 20]], boost: [], leap: [[240, 400]], spring: [[60, 240]], fan: [[200, 580], [0, 1]], wind: [[20, 80], [2, 15]], tunnel: [[30, 90]], hammer: [[1, 3]], drum: [[1, 8]], elevator: [[80, 300]] };
const MOON = { gap: [[30, 62], [100, 440]], leap: [[240, 600]], spring: [[60, 310]] };

test('there are 100 levels, ten in each of ten worlds', () => {
  assert.equal(LEVELS.length, 100); assert.equal(TOUR.length, 10); assert.equal(GATES.length, 10); assert.equal(new Set(TOUR).size, 10); assert.equal(WORLDS.length, 10);
  LEVELS.forEach((l, i) => assert.equal(l.w, TOUR[Math.floor(i / 10)], `level ${i + 1} is in the wrong world`));
});

test('every level has a name of its own, a target time, and known pieces within limits', () => {
  assert.equal(new Set(LEVELS.map(l => l.n)).size, 100);
  LEVELS.forEach((l, i) => { const at = `level ${i + 1} (${l.n})`; assert.ok(l.n.length <= 18, at + ': name too long'); assert.ok(l.t > 5 && l.t < 260, at + ': target time'); assert.ok(l.p.includes('|cp|'), at + ': no checkpoint');
    for (const { k, v } of parse(l.p)) { const lim = (WORLDS[l.w].grav && MOON[k]) || LIMITS[k]; assert.ok(lim, `${at}: unknown piece "${k}"`); lim.forEach((r, n) => { if (!r || v[n] === undefined && k === 'fan') return; assert.ok(v[n] >= r[0] && v[n] <= r[1], `${at}: ${k} ${v.join(' ')} is outside ${r}`); }); } });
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

test('every bike has an engine sound, and the Java copy is compared with the current one', async () => {
  load('sound.js'); const { stale } = await import('../tools/sounds.mjs'), used = [...readFileSync(new URL('../web/bikes.js', import.meta.url), 'utf8').matchAll(/sound: '(\w+)'/g)].map(m => m[1]);
  assert.equal(used.length, 3); for (const k of used) assert.ok(window.SOUND.KINDS[k], 'no engine called ' + k); assert.equal(stale(), '', 'run node tools/sounds.mjs');
});
