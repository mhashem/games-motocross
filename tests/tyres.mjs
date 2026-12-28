// Tyres that slip, measured on recorded rides of either game (docs/TYRES.md has the table). The tyre alone, against its curve: tests/data.test.mjs and `Check tyre`.
//   node tests/tyres.mjs [--game web|java] [--raw folder] [--rides folder] [--print]
// --raw, --rides: Java was already run on telemetry/scenarios.txt and on tests/tyres.txt, its files are here. --print: only the measured numbers.
// Every limit has its reason next to it. "v2" is the physics before issue #23, ridden once with the same buttons. x: the bike.
import * as T from '../tools/telemetry.mjs';
const rest = process.argv.slice(2), arg = (k, d) => { const i = rest.indexOf('--' + k); return i < 0 ? d : rest[i + 1]; }, game = arg('game', 'web');
let bad = 0; const fail = s => { bad++; console.log((process.env.GITHUB_ACTIONS ? '::error::' : 'FAIL  ') + s); };
const base = await T.ride(T.at('telemetry/scenarios.txt'), [game], arg('raw')), own = await T.ride(T.at('tests/tyres.txt'), [game], arg('rides'));
const bikes = window.PHYS.BIKES.filter(b => !b.four) /* the eight motorcycles; the quad has tests/quad.mjs */, GROUNDS = ['hard', 'grass', 'snow', 'rock', 'scree', 'mud', 'sand', 'ice'], max = a => a.reduce((m, v) => Math.max(m, v), -Infinity), mean = a => a.reduce((s, v) => s + v, 0) / a.length;
const ride = (id, x) => { const r = own.find(r => r.scenario === id && r.bike === x.id) || base.find(r => r.scenario === id && r.bike === x.id), n = T.names(r), col = {}; return { id, n: r.rows, end: r.end, all: k => col[k] ||= Float64Array.from({ length: r.rows }, (_, i) => r.data[i * n.length + n.indexOf(k)]) }; };
const everywhere = (f, how = Math.max) => x => how(...GROUNDS.map(g => f(g, x)));
// steps of a full brake until the bike is as slow as 0.9 m/s; there the button starts to mean "back"
const braking = (g, x) => { const v = ride('stop-' + g, x).all('vx'), i = v.findIndex((s, i) => i > 30 && s < .9); return [30, i < 0 ? v.length : i]; };
// share of the engine's work that is lost in slip
const far = (g, x, s) => { const a = ride('go-' + g, x).all('x'); return a[59 + s * 120] - a[59]; };
const lost = (g, x) => { const r = ride('go-' + g, x); return r.all('l_slip').at(-1) / r.all('w_engine').at(-1) * 100; };
// what is left of the tyre's hold: friction allowed now / the most it was in this ride
const left = r => { const g = r.all('rear_grip'), z = r.all('rear_ground'), at = z.at(-1), m = max(g.filter((v, i) => z[i] === at)); return Array.from(g, (v, i) => z[i] === at && v > 0 ? v / m : 0); };

const TESTS = [
  ...GROUNDS.map(g => [`${g}: way in the first second of gas`, 'm', x => far(g, x, 1)]), ...GROUNDS.map(g => [`${g}: way in 2 s of gas`, 'm', x => far(g, x, 2)]), ...GROUNDS.map(g => [`${g}: 2 s of gas, engine's work lost in slip`, '%', x => lost(g, x)]),
  ...GROUNDS.map(g => [`${g}: way to a stop from 10 m/s`, 'm', x => { const [a, b] = braking(g, x), s = ride('stop-' + g, x).all('x'); return s[b - 1] - s[a]; }]),
  ...GROUNDS.map(g => [`${g}: rolling out, speed lost in 1.5 s`, 'm/s', x => { const v = ride('coast-' + g, x).all('vx'); return v[30] - v[210]; }]),
  ['any ride: push past what the load can hold', '%', x => Math.max(...[...base, ...own].filter(r => r.bike === x.id).flatMap(r => { const q = ride(r.scenario, x); return ['rear', 'front'].map(w => { const p = q.all(w + '_push'), l = q.all(w + '_load'), g = q.all(w + '_grip'), t = q.all(w + '_touch'); let m = 0; for (let i = 0; i < q.n; i++) if (l[i] > 1 && g[i] > 0 && single(q, w, i)) m = Math.max(m, (Math.abs(p[i]) / l[i] / g[i] - 1) * 100); return m; }); }))],
  ['full brake: wheel turns backwards while the bike still rolls', 'rad/s', everywhere((g, x) => { const [a, b] = braking(g, x), r = ride('stop-' + g, x); return Math.max(0, max(r.all('rear_spin').slice(a, b)), max(r.all('front_spin').slice(a, b))); })],
  ['full brake: pushes the bike forward', 'N', everywhere((g, x) => { const [a, b] = braking(g, x), r = ride('stop-' + g, x); return Math.max(0, max(r.all('rear_push').slice(a + 3, b)), max(r.all('front_push').slice(a + 3, b))); })],
  ['full brake: rear hold left when it is locked', '%', everywhere((g, x) => { const [a, b] = braking(g, x), r = ride('stop-' + g, x), h = r.all('rear_grip').slice(a, b).filter(v => v > 0); return Math.min(...h) / max(h) * 100; }, Math.min)],
  ['standing: trembling of the wheels', 'mrad/s', x => { const r = ride('rest', x); return Math.max(...['rear_spin', 'front_spin'].map(k => max(r.all(k).slice(-120).map(Math.abs)))) * 1000; }],
  ['mud climb, gas held: hold left, least in 1.5 s', '%', x => Math.min(...left(ride('lose', x)).slice(20, 180).filter(v => v > 0)) * 100], ['... rear slip, mean of the last half second', '%', x => mean(ride('lose', x).all('rear_dig').slice(120, 180)) * 100], ['... let go: slip is back under the best one after', 's', x => { const r = ride('lose', x), d = r.all('rear_dig').slice(180), i = d.findIndex(v => v < x.hold?.mud[0]); return i < 0 ? 9 : i / 120; }],
  ['... gas again: push in the next 0.25 s against that before', 'x', x => { const r = ride('lose', x), p = r.all('rear_push'), l = r.all('rear_load'), q = (a, b) => mean(p.slice(a, b)) / mean(l.slice(a, b)); return q(242, 272) / q(150, 180); }],
  ['too steep in sand: hold falls from 98 to 90% in', 's', x => { const h = left(ride('dig', x)), i = h.findIndex((v, i) => i > 5 && v > 0 && v < .98), j = h.findIndex((v, k) => k > i && v > 0 && v < .9); return i < 0 || j < 0 ? 9 : (j - i) / 120; }], ['too steep in sand: hold left at the least', '%', x => Math.min(...left(ride('dig', x)).filter(v => v > 0)) * 100],
  ['mud climb: load on the rear wheel, leaning back against forward', 'x', x => mean(ride('climb-back', x).all('rear_load').slice(40)) / mean(ride('climb-fore', x).all('rear_load').slice(40))], ['mud climb: push of the rear wheel, the same', 'x', x => mean(ride('climb-back', x).all('rear_push').slice(40)) / mean(ride('climb-fore', x).all('rear_push').slice(40))],
  ['rolling back on rock, then gas: largest slip', 'm/s', x => max(ride('hill', x).all('rear_slip').slice(242).map(Math.abs))],
  ['120 steps a second against 240: way after 2 s in mud', '%', x => { const at = (id, i) => ride(id, x).all('x')[i]; return Math.abs((at('go-mud', 299) - at('go-mud', 59)) / (at('go-mud240', 599) - at('go-mud240', 119)) - 1) * 100; }],
  ['full gas on hard ground: most the help takes', '%', x => { const r = ride('go-hard', x), e = r.all('eased'), o = r.all('offer'); return max(e.map((v, i) => v > 0 ? v / (v + o[i]) * 100 : 0)); }], ['full gas in mud: the help takes, mean', '%', x => { const r = ride('go-mud', x), e = r.all('eased').slice(60), o = r.all('offer').slice(60); return mean(e) / (mean(e) + mean(o)) * 100; }],
  ['any ride: motion from nowhere', 'J', x => Math.max(...[...base, ...own].filter(r => r.bike === x.id).map(r => max(ride(r.scenario, x).all('e_miss').map(Math.abs))))]];
// a wheel in the corner of a step pushes in two directions at once, and the recorder adds them up; the limit is then asked in data.test.mjs only. On the smooth roads of these rides that does not happen
function single(q, w, i) { return !/^(bumps|rocks|level|trail|jump|ripples|hard|mud|sand|scree|bump)$/.test(q.id); }

const got = TESTS.map(([what, unit, f]) => [what, unit, ...bikes.map(f)]); if (rest.includes('--json')) { console.log('JSON' + JSON.stringify(Object.fromEntries(got.map(([w, , ...v]) => [w, v.map(n => +n.toFixed(2))])))); process.exit(0); }
T.table([game, '', ...bikes.map(b => b.id)], got.map(([w, u, ...v]) => [w, u, ...v.map(n => T.short(+n.toFixed(2)))]));

if (rest.includes('--print')) process.exit(0);
// the same rides in v2 (commit bdaece4), measured with this file: `git worktree add ../v2 bdaece4`, copy tests/tyres.* there, `node tests/tyres.mjs --json`. Bikes in their usual order
const V2 = {
  way: { hard: [7.86, 7.95, 6.1, 8.05, 7.39, 7.95, 7.55, 8.3], grass: [7.89, 7.63, 5.89, 8.2, 7.73, 8.12, 7.81, 7.6], snow: [6.4, 5.47, 4.92, 6.63, 6.2, 6.57, 6.46, 4.85], rock: [6.59, 6.13, 4.92, 6.62, 6.3, 6.67, 6.54, 5.7], scree: [5.2, 4.16, 3.79, 5.77, 5.56, 5.75, 5.8, 3.34], mud: [3.12, 2.52, 2.33, 3.43, 3.38, 3.44, 3.48, 1.65], sand: [4.18, 3.33, 3.09, 4.67, 4.56, 4.68, 4.72, 2.65], ice: [0.94, 0.82, 0.72, 0.98, 0.97, 0.97, 0.98, 0.72] },
  lost: { hard: [30.37, 28.45, 27.48, 33.57, 36.73, 33.05, 33.47, 20.2], grass: [29.59, 32.48, 33.74, 28.71, 33.66, 29.3, 31.95, 36.48], snow: [39.91, 41.17, 43.03, 40.73, 40.88, 40.18, 39.22, 43.12], rock: [37.23, 39.75, 39.22, 38.67, 39.1, 37.89, 35.65, 41.46], scree: [37.97, 41.39, 43.63, 36.34, 36.31, 36.35, 34.44, 54.12], mud: [58.56, 66.17, 66.71, 54.52, 54.26, 54.05, 52.48, 76.66], sand: [42.03, 53.73, 54.45, 38.44, 38.8, 38.16, 37.08, 65.76], ice: [73.86, 75.45, 77.63, 74.11, 74.08, 74.08, 73.95, 76.9] },
  stop: { hard: [3.06, 2.89, 2.56, 3.18, 3, 3.15, 3.06, 2.49], grass: [3.05, 2.91, 2.61, 3.16, 2.98, 3.13, 3.04, 2.53], snow: [3.13, 3.08, 3.12, 3.25, 3.07, 3.21, 3.11, 3.31], rock: [3.09, 2.99, 3.03, 3.2, 3.02, 3.16, 3.08, 2.89], scree: [2.82, 2.99, 3.01, 2.87, 2.72, 2.86, 2.78, 3.25], mud: [2.25, 2.3, 2.42, 2.17, 2.11, 2.18, 2.17, 2.57], sand: [2.49, 2.65, 2.69, 2.54, 2.39, 2.55, 2.48, 2.75], ice: [10.8, 11.72, 11.96, 10.45, 10.47, 10.45, 10.45, 12.72] },
  roll: { hard: [1.05, 1.16, 1.36, 1.09, 1.08, 1.09, 1.09, 1.26], grass: [1.05, 1.16, 1.36, 1.09, 1.08, 1.09, 1.09, 1.26], snow: [1.05, 1.16, 1.36, 1.09, 1.08, 1.09, 1.09, 1.26], rock: [1.16, 1.24, 1.39, 1.19, 1.18, 1.19, 1.19, 1.32], scree: [1.69, 1.89, 2.09, 1.68, 1.67, 1.67, 1.68, 2.12], mud: [2.54, 2.68, 2.69, 2.56, 2.54, 2.57, 2.57, 2.74], sand: [2.33, 2.52, 2.63, 2.31, 2.29, 2.29, 2.31, 2.61], ice: [1.16, 1.24, 1.39, 1.19, 1.18, 1.19, 1.19, 1.32] } };

// smallest and largest allowed, and why. x: the bike, n: its place in the list
const N = null, LIMITS = {
  // --- each ground
  way: [(g, n) => V2.way[g][n] * (['hard', 'grass', 'snow', 'ice', 'sand', 'scree'].includes(g) ? .9 : .82), N, 'a start is not harder than in v2. The hands are still here, so the front wheel comes up; measured against v2: 0.94 to 0.98 on hard ground and grass, 0.86 to 0.93 on rock, 0.94 to 1.10 on loose ground'],
  lost: [N, (g, n) => V2.lost[g][n] * { ice: 1.02, mud: .8, sand: .85, scree: .8 }[g] || V2.lost[g][n] * .55, 'the wheel no longer spins its work away: measured 0.3 to 0.5 of v2, on loose ground 0.5 to 0.73, on ice as before'],
  stop: [N, (g, n) => V2.stop[g][n] * (['hard', 'grass'].includes(g) ? 1 : 1.2), 'not longer than in v2 where it matters. A locked rear wheel holds less, so on loose ground road tyres need up to 18% more'],
  roll: [(g, n) => V2.roll[g][n] * 1.02, (g, n) => V2.roll[g][n] * 1.6, 'every ground now holds a rolling wheel back a little; measured 1.05 to 1.27 of v2'],
  // --- the tyre
  'any ride: push past what the load can hold': [N, .1, 'the solver works out the load first and the push after it; only rounding is left. v2: up to 1.19'],
  'full brake: wheel turns backwards while the bike still rolls': [N, 1, 'a locked wheel turns with the frame, which rocks a little. v2: 0.35 to 0.61, the same'],
  'full brake: pushes the bike forward': [N, .01, 'a brake only slows down'], 'full brake: rear hold left when it is locked': [60, 80, 'what the curves leave of the hold of a sliding tyre: 67 to 88% on the best of grounds, and the least of all grounds is asked here'],
  'standing: trembling of the wheels': [N, .5, 'nothing moves. v2: 0.15 to 0.28'],
  'mud climb, gas held: hold left, least in 1.5 s': [55, 95, 'too much gas costs hold. v2: 100, spinning was free'], '... let go: slip is back under the best one after': [N, x => x.id === 'moto' ? .5 : .3, 'eased, the tyre finds its grip by itself. Measured: 0.01 to 0.27 s; the supermoto stands nearly still by then with its wheel spinning, and that has to stop first'],
  '... gas again: push in the next 0.25 s against that before': [.9, 1.5, 'after a moment off the gas the tyre pulls at least as well as before. Measured: 0.94 to 1.09'],
  'too steep in sand: hold falls from 98 to 90% in': [.03, 1, 'lost over some ground, not at once: at least 4 steps. Measured: 0.13 to 0.33 s'], 'too steep in sand: hold left at the least': [60, 92, 'it digs in: at least twice what the 4 to 5% of a normal pull cost. Measured: 76 to 85. v2: 100'],
  'mud climb: load on the rear wheel, leaning back against forward': [1.5, 5, 'the rider\'s weight and the squat of the rear press on the driven wheel, as in v2'], 'mud climb: push of the rear wheel, the same': [1.3, 5, '... and the push follows the load. Measured: 1.8 to 4.2'],
  'rolling back on rock, then gas: largest slip': [N, 7, 'the wheel takes hold and does not spin up. Measured: 3.0 to 4.6; v2: 11.7 to 14.2'],
  'full gas on hard ground: most the help takes': [5, x => x.ease * 100 + .5, 'never more than the `ease` of the bike'], 'full gas in mud: the help takes, mean': [5, x => x.ease * 100 + .5, 'the same'],
  'any ride: motion from nowhere': [N, .05, 'as in the telemetry check'] };
for (const [what, unit, ...v] of got) { const g = what.split(':')[0], kind = { 'way in the first second of gas': 'way', "2 s of gas, engine's work lost in slip": 'lost', 'way to a stop from 10 m/s': 'stop', 'rolling out, speed lost in 1.5 s': 'roll' }[what.slice(g.length + 2)], l = LIMITS[kind] || LIMITS[what]; if (!l) continue;
  v.forEach((m, n) => { const at = q => typeof q === 'function' ? kind ? q(g, n) : q(bikes[n]) : q, a = at(l[0]), b = at(l[1]); if (!(m >= (a ?? -Infinity) && m <= (b ?? Infinity))) fail(`${bikes[n].id}, ${what}: ${T.short(m)} ${unit}, allowed is ${a === N ? '' : `at least ${T.short(a)}`}${a !== N && b !== N ? ', ' : ''}${b === N ? '' : `at most ${T.short(b)}`}. ${l[2]}`); }); }
// more grip rolls further before it stops, less rolling resistance too: the grounds keep their order
for (const x of bikes) { const n = bikes.indexOf(x), of = (k, g) => got.find(r => r[0].startsWith(g + ': ' + k))[2 + n]; for (const loose of ['mud', 'sand', 'scree']) if (!(of('rolling', loose) > of('rolling', 'hard') + .5)) fail(`${x.id}: ${loose} rolls as easily as hard ground`); if (!(of('way in the', 'hard') > of('way in the', 'mud') && of('way in the', 'mud') > of('way in the', 'ice'))) fail(`${x.id}: a start on hard ground, mud and ice should get worse in this order`); }
// chance decides what flies about, not how the bike rides. Until v2 it decided when mud stuck to the bike
for (const x of bikes) { const a = ride('go-mud', x), b = ride('go-mud-dice', x); if (a.all('x').at(-1) !== b.all('x').at(-1) || a.all('mud').at(-1) !== b.all('mud').at(-1)) fail(`${x.id}: other random numbers make another ride in mud`); }
for (const r of own) for (let i = 0; i < r.data.length; i++) if (!isFinite(r.data[i])) { fail(`${r.scenario} ${r.bike}: ${T.NAMES[i % T.N]} is no number`); break; }
console.log(bad ? `${bad} problems` : 'all good'); process.exit(bad ? 1 : 0);
