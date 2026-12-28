// The sounds of the ride against the telemetry of the same ride, in either game (docs/SOUNDS.md): every sound starts with what causes it, tyres are silent in the air, a landing is one sound.
//   node tests/sounds.mjs [--game web|java] [--raw folder] [--rides folder] [--print] [--write]
// --raw, --rides: Java was already run on telemetry/scenarios.txt and on tests/sounds.txt, its files are here. --print: only the measured numbers.
// --write: writes what was heard in the browser to native/tests/data/heard.txt, which both games must agree with.
// The sounds themselves (loudness, colour, clicks) are measured in tests/data.test.mjs and by `Check sound`.
import { readFileSync, writeFileSync, existsSync } from 'node:fs';
import path from 'node:path';
import * as T from '../tools/telemetry.mjs';
for (const f of ['sound', 'ears']) (0, eval)(readFileSync(T.at('web', f + '.js'), 'utf8'));
const rest = process.argv.slice(2), arg = (k, d) => { const i = rest.indexOf('--' + k); return i < 0 ? d : rest[i + 1]; }, game = arg('game', 'web');
let bad = 0; const said = {}, fail = s => { bad++; const kind = s.split(':')[0]; said[kind] = (said[kind] || 0) + 1; if (said[kind] <= 6) console.log((process.env.GITHUB_ACTIONS ? '::error::' : 'FAIL  ') + s); };
const { GROUNDS, RULES: Q, N, IDS } = window.EARS, W = N + 7, LANDS = N, WHERE = N + 1, HARD = N + 2, STOPS = N + 3, STOP = N + 4, SPLASHES = N + 5, bikes = window.PHYS.BIKES;

// ---- the rides, each with its telemetry and with what the ears said in every step
const FILES = [['raw', T.at('telemetry/scenarios.txt')], ['rides', T.at('tests/sounds.txt')]]; let rides = [];
if (game === 'java') for (const [k, file] of FILES) { const dir = arg(k); if (!dir) throw Error('run Java first: Check telemetry ' + file + ' <folder>, and give the folder with --' + k); for (const r of await T.ride(file, ['java'], dir)) { const b = readFileSync(path.join(dir, `${r.scenario}.${r.bike}.ears`)); rides.push({ ...r, ears: new Float64Array(b.buffer.slice(b.byteOffset, b.byteOffset + b.length)) }); } }
else await T.browser(async page => { for (const [, file] of FILES) for (const s of T.read(file)) for (let k = 0; k < bikes.length; k++) {
  const r = await page.evaluate(([s, k]) => { const ears = [], b64 = a => { const u = new Uint8Array(a.buffer); let t = ''; for (let j = 0; j < u.length; j += 32768) t += String.fromCharCode.apply(null, u.subarray(j, j + 32768)); return btoa(t); }, o = teleRun(s, k, { each: () => { const e = G.E.ears(); ears.push(...e.level, ...e.hits); } }); return { ...o.meta, data: o.data, ears: b64(Float64Array.from(ears)) }; }, [s, k]), f = t => { const b = Buffer.from(t, 'base64'); return new Float64Array(b.buffer.slice(b.byteOffset, b.byteOffset + b.length)); };
  rides.push({ ...r, data: f(r.data), ears: f(r.ears), head: Math.min(r.rows, Math.round((s.agree || 1e9) * 120)) }); } });
const col = (r, k) => { const f = T.NAMES.indexOf(k); return i => r.data[i * T.N + f]; }, level = (r, i, k) => r.ears[i * W + k], news = (r, k) => { const out = []; for (let i = 0; i < r.rows; i++) if (level(r, i, k) !== (i ? level(r, i - 1, k) : 0)) out.push(i); return out; };

// ---- what should be heard, worked out from the telemetry alone
const seen = { air: 0, starts: 0, late: 0, slides: 0, lateSlide: 0, brakes: 0, lateBrake: 0, lands: 0, lateLand: 0, knocks: 0, dips: 0, winds: 0, most: 0 }, bumps = {};
for (const r of rides) { const at = `${r.scenario} ${r.bike}`, ph = bikes.find(b => b.id === r.bike), load = ['rear_load', 'front_load'].map(k => col(r, k)), ground = ['rear_ground', 'front_ground'].map(k => col(r, k)), x = ['rear_x', 'front_x'].map(k => col(r, k)), slip = ['rear_slip', 'front_slip'].map(k => col(r, k)), dip = ['rear_travel_v', 'front_travel_v'].map(k => col(r, k)), press = ['rear_travel', 'front_travel'].map(k => col(r, k)), spin = ['rear_spin', 'front_spin'].map(k => col(r, k)), turn = col(r, 'turn'), torque = ['rear_brake', 'front_brake'].map(k => col(r, k)), brake = col(r, 'brake'), gas = col(r, 'gas'), vx = col(r, 'vx'), vy = col(r, 'vy');
  // weight of everything, from the bike standing still; the same number the ears are given
  const mw = 1.15 * ph.mass * Math.PI * (r.r / 50) ** 2, weight = (3.2 * ph.mass + 2 * mw) * 13.5; let free = 0, since = 999, splashed = 999, landed = -1, peak = 0; const touch = [0, 0]; let quiet = 0, clear = 99, last = 99;
  for (let i = 0; i < r.rows; i++) { const L = load.map(f => f(i)), up = L[0] + L[1] === 0, go = i ? x.map(f => (f(i) - f(i - 1)) * 120) : [0, 0]; let all = 0; for (let k = 0; k < N; k++) { const v = level(r, i, k); all += v * v; if (!(v >= 0 && v < 1)) fail(`numbers: ${at}, ${IDS[k]} is ${v} at step ${i}`); } seen.most = Math.max(seen.most, Math.sqrt(all));
    // in the air no tyre is heard. 0.12 s is what a sound at its loudest takes to fade out (`down`)
    free = up ? free + 1 : 0; if (free > 15) { seen.air++; for (let k = 0; k < 20; k++) if (level(r, i, k) !== 0 && k !== 8) { fail(`air: ${at}, ${IDS[k]} is still heard ${(free / 120).toFixed(2)} s after take-off`); break; } }
    for (const w of [0, 1]) { const g = ground[w](i); if (L[w] > 0) touch[w]++; else touch[w] = 0;
      // a rolling wheel is heard as soon as it is pressed on the ground, at most one step later
      if (L[w] > 0 && Math.abs(go[w]) > 1.5 && i > 0 && Math.abs(spin[w](i - 1)) * r.r / 50 > 1.5 && spin[w](i - 1) * go[w] < 0 && g !== 8 && touch[w] === 1) { seen.starts++; if (!(level(r, i, g) > 0) && i + 1 < r.rows && !(level(r, i + 1, g) > 0)) { seen.late++; fail(`start: ${at}, no ${GROUNDS[g]} at step ${i}, although wheel ${w} touches it`); } }
      // a sliding tyre is heard when it slides, and not when it only slips as every pulling tyre does. The solver knows the slip that the step before left. One frame is two steps, so the next step may still be the first one heard
      if (L[w] > 0 && touch[w] > 1) { const s = Math.abs(slip[w](i - 1)), v = Math.abs(go[w]), best = ph.hold[GROUNDS[g]][0], over = s - Q.free * best * Math.max(v, v + s, 2); if (over > .5) { seen.slides++; if (!(level(r, i, 10 + g) > 0) && i + 1 < r.rows && L[w] > 0 && load[w](i + 1) > 0 && !(level(r, i + 1, 10 + g) > 0)) { seen.lateSlide++; fail(`slide: ${at}, wheel ${w} slides at ${s.toFixed(1)} m/s at step ${i} and is not heard`); } } } }
    // brakes: heard while a disc turns under the pads
    const work = brake(i) && !gas(i) ? [0, 1].reduce((a, w) => a + Math.abs(torque[w](i) * (spin[w](i) - turn(i))), 0) : 0; if (work > 5 && vx(i) > 1) { seen.brakes++; if (!(level(r, i, 21) > 0)) { seen.lateBrake++; fail(`brake: ${at}, not heard at step ${i}`); } }
    last = work > 0 || (i && brake(i)) ? 0 : last + 1; if (last > 15 && level(r, i, 21) !== 0) fail(`brake: ${at}, still heard at step ${i}`);
    const v = Math.hypot(vx(i), vy(i)); if (v > Q.calm + .1) { seen.winds++; if (!(level(r, i, 22) > 0)) fail(`wind: ${at}, not heard at ${v.toFixed(1)} m/s`); }
    if (i && Math.max(...dip.map(f => Math.abs(f(i - 1)))) > Q.dip + .15) { seen.dips++; if (!(level(r, i, 20) > 0)) fail(`suspension: ${at}, not heard at step ${i}`); }
    // landings: both wheels free for a while, then the first push of the ground
    const was = i ? level(r, i - 1, LANDS) : 0, now = level(r, i, LANDS); if (level(r, i, SPLASHES) !== (i ? level(r, i - 1, SPLASHES) : 0)) splashed = 0;
    if (!up && quiet >= Q.jump * 120 - 1e-9 && (since >= Q.again * 120 - 1e-9 || quiet >= Q.long * 120 - 1e-9) && !(ground.some((f, w) => L[w] > 0 && f(i) === 8) && splashed < Q.wet * 120)) { seen.lands++; if (now !== was + 1) { seen.lateLand++; fail(`landing: ${at}, not heard at step ${i}`); } since = 0; peak = 0; landed = i; } else if (now !== was) fail(`landing: ${at}, one is heard at step ${i} that is none`);
    if (landed >= 0 && i - landed < Q.hear * 120 - 1) { peak = Math.max(peak, (L[0] + L[1]) / weight); const want = Math.min(1, peak / Q.peak) * ph.ears.land; if (Math.abs(level(r, i, HARD) - want) > .02) fail(`landing: ${at}, ${level(r, i, HARD).toFixed(2)} loud at step ${i}, the force says ${want.toFixed(2)}`); }
    quiet = up ? quiet + 1 : 0; since++; splashed++;
    // the end of the travel, from the travel itself
    const deep = i ? Math.max(...[ph.rear, ph.front].map((l, w) => (press[w](i - 1) * 1000 - l.travel + l.stop[0]) / l.stop[0])) : 0; if (level(r, i, STOPS) !== (i ? level(r, i - 1, STOPS) : 0)) { seen.knocks++; if (deep < Q.knock - .02) fail(`end of travel: ${at}, heard at step ${i} with ${(deep * 100).toFixed(0)}% of the rubber squeezed`); clear = 0; } else if (deep > Q.knock + .02 && clear > Q.rest * 120) { fail(`end of travel: ${at}, not heard at step ${i}`); clear = 0; } if (deep > .05) clear = Math.min(clear, Q.rest * 120); else clear++; }
  bumps[r.scenario] = [...(bumps[r.scenario] || []), news(r, LANDS).length]; }
// one landing is one sound. Drops, also crooked ones where the second wheel comes down later, and the bounce of a drop from 4 m
for (const s of ['drop03', 'drop1', 'drop2', 'drop4', 'nose', 'tail', ...GROUNDS.slice(0, 8).map(g => 'land-' + g)]) for (const r of rides.filter(r => r.scenario === s)) { const n = news(r, LANDS); if (n.length !== 1) fail(`one landing: ${s} ${r.bike} is heard ${n.length} times`); const k = news(r, STOPS); if (k.length > 1) fail(`one landing: ${s} ${r.bike} hits the end of the travel ${k.length} times`); }
for (const s of ['bump', 'ripples', 'rest', 'start', 'brake']) for (const r of rides.filter(r => r.scenario === s)) { const n = news(r, LANDS).length; if (n > (s === 'ripples' ? 2 : 0)) fail(`no rattle: ${s} ${r.bike} is heard as ${n} landings`); }
for (const r of rides.filter(r => r.scenario === 'land-water')) if (news(r, LANDS).length + news(r, SPLASHES).length !== 1) fail(`one landing: into water, ${r.bike}: ${news(r, LANDS).length} landings and ${news(r, SPLASHES).length} splashes`);
// the ground that is heard is the one under the wheels
for (const g of [...GROUNDS.slice(0, 8), 'wood', 'water']) for (const r of rides.filter(r => r.scenario === 'hear-' + g)) { const sum = GROUNDS.map(() => 0); for (let i = 0; i < r.rows; i++) for (let k = 0; k < 20; k++) sum[k % 10] += level(r, i, k); const top = sum.indexOf(Math.max(...sum)), want = g === 'water' ? 8 : GROUNDS.indexOf(g); if (g === 'wood' ? !(sum[want] > 0) : top !== want) fail(`ground: ${r.scenario} ${r.bike} sounds like ${GROUNDS[top]}`); }
if (seen.most > .5 + 1e-9) fail(`loudness: all together reach ${seen.most}, allowed is 0.5: at that the engine is still 4 dB louder on full gas (Check sound)`);
for (const [k, least] of Object.entries({ air: 2000, starts: 300, slides: 5000, brakes: 2000, lands: 150, knocks: 20, dips: 3000, winds: 20000 })) if (seen[k] < least) fail(`too few cases: ${k} ${seen[k]}, expected ${least}`);
console.log(`${game}: ${rides.length} rides. In the air for longer than a sound takes to fade: ${seen.air} steps. Wheels that begin to roll: ${seen.starts}, not heard within a frame: ${seen.late}. Steps with a sliding tyre: ${seen.slides}, not heard within a frame: ${seen.lateSlide}. Braking: ${seen.brakes}, not heard: ${seen.lateBrake}. Landings: ${seen.lands}, not heard in the same step: ${seen.lateLand}. End of the travel: ${seen.knocks}. Loudest together: ${seen.most.toFixed(3)}`);
console.log('landings heard, bike by bike: ' + Object.entries(bumps).filter(([, v]) => v.some(Boolean)).map(([k, v]) => `${k} ${v.join(' ')}`).join(', '));

// ---- both games: the head of each ride, while the two still are the same ride
const file = T.at('native/tests/data/heard.txt'), n3 = v => +v.toFixed(4);
const lines = rides.map(r => { const mean = Array.from({ length: N }, (_, k) => { let s = 0; for (let i = 0; i < r.head; i++) s += level(r, i, k); return n3(s / r.head); }), list = (k, more) => news(r, k).filter(i => i < r.head).map(i => [i, ...more.map(m => n3(level(r, Math.min(r.head - 1, i + 11), m)))].join('/')).join(',') || '-'; return [r.scenario, r.bike, r.head, list(LANDS, [WHERE, HARD]), list(STOPS, [STOP]), list(SPLASHES, []), ...mean].join(' '); });
if (rest.includes('--write')) writeFileSync(file, lines.join('\n') + '\n');
// allowed: twice what was measured between the two games. Loudness is 0 to 0.5, that of landings 0 to 1; an event may come 2 steps (17 ms) apart, as in telemetry.mjs
const ALLOW = { mean: .011, loud: .17, step: 2 }, far = { mean: [0, ''], loud: [0, ''], step: [0, ''] }, note = (k, v, s) => { if (v > far[k][0]) far[k] = [v, s]; };
if (existsSync(file)) { const old = readFileSync(file, 'utf8').trim().split('\n'); if (old.length !== lines.length) fail(`both games: ${lines.length} rides, ${old.length} in heard.txt`); lines.forEach((l, i) => { const a = l.split(' '), b = (old[i] || '').split(' '), at = a.slice(0, 2).join(' '); if (at !== b.slice(0, 2).join(' ')) return fail(`both games: ${at} is not in heard.txt`); if (Math.abs(a[2] - b[2]) > 0) return;
  for (const c of [3, 4, 5]) { const p = a[c].split(','), q = b[c].split(','); if (p.length !== q.length || (p[0] === '-') !== (q[0] === '-')) { fail(`both games: ${at}, events ${a[c]} here, ${b[c]} in the browser`); continue; } if (p[0] !== '-') p.forEach((e, j) => { const u = e.split('/').map(Number), v = q[j].split('/').map(Number); note('step', Math.abs(u[0] - v[0]), at); if (c === 3 && u[1] !== v[1]) fail(`both games: ${at} lands on ${GROUNDS[u[1]]}, in the browser on ${GROUNDS[v[1]]}`); if (c < 5) note('loud', Math.abs(u.at(-1) - v.at(-1)), at); }); }
  for (let k = 6; k < a.length; k++) note('mean', Math.abs(a[k] - b[k]), `${at} ${IDS[k - 6]}`); });
  for (const k in ALLOW) if (far[k][0] > ALLOW[k]) fail(`both games: ${k} is ${T.short(far[k][0])} apart, allowed is ${ALLOW[k]}: ${far[k][1]}`); console.log(`${game} against heard.txt: ` + Object.entries(far).map(([k, [v, s]]) => `${k} ${T.short(v)} apart${s ? ` (${s})` : ''}`).join(', ')); }
else fail('no heard.txt: run node tests/sounds.mjs --write');
console.log(bad ? `${bad} problems: ${JSON.stringify(said)}` : 'all good'); process.exit(bad ? 1 : 0);
