// The rider as a weight that moves, measured on recorded rides of either game (docs/RIDER.md has the table).
//   node tests/rider.mjs [--game web|java] [--raw folder] [--rides folder] [--print]
// --raw, --rides: Java was already run on telemetry/scenarios.txt and on tests/rider.txt, its files are here. --print: only the measured numbers.
// Every limit has its reason next to it. "v1" is the physics before issue #22, ridden once with the same buttons. x: the bike.
import * as T from '../tools/telemetry.mjs';
const rest = process.argv.slice(2), arg = (k, d) => { const i = rest.indexOf('--' + k); return i < 0 ? d : rest[i + 1]; }, game = arg('game', 'web');
let bad = 0; const fail = s => { bad++; console.log((process.env.GITHUB_ACTIONS ? '::error::' : 'FAIL  ') + s); };
const base = await T.ride(T.at('telemetry/scenarios.txt'), [game], arg('raw')), own = await T.ride(T.at('tests/rider.txt'), [game], arg('rides'));
const bikes = window.PHYS.BIKES.filter(b => !b.four) /* the eight motorcycles; the quad has tests/quad.mjs */, G = 13.5, DEG = 180 / Math.PI, max = a => a.reduce((m, v) => Math.max(m, v), -Infinity), mean = a => a.reduce((s, v) => s + v, 0) / a.length, first = (a, f) => { const i = a.findIndex(f); return i < 0 ? 9 : i / 120; };
const ride = (id, x) => { const r = own.find(r => r.scenario === id && r.bike === x.id) || base.find(r => r.scenario === id && r.bike === x.id), n = T.names(r), col = {}; return { n: r.rows, end: r.end, wheel: r.r / 50, all: k => col[k] ||= Float64Array.from({ length: r.rows }, (_, i) => r.data[i * n.length + n.indexOf(k)]) }; };
const flying = r => { const a = r.all('rear_touch'), b = r.all('front_touch'), i = a.findIndex((v, i) => v || b[i]); return i < 0 ? r.n : i; };
// how much faster (+) or slower the bike itself turns at the end of the flight than when the button went down
const turned = (id, x, from = 12) => { const r = ride(id, x), t = r.all('turn'); return t[flying(r) - 2] - t[from - 1]; };
// The simple formula: mass x acceleration x height / wheelbase moves from one wheel to the other; on a slope gravity pulls back as well. Load of the front wheel as a share of the whole, by the formula and as recorded, over the steps a to b
const shift = (id, x, a, b) => { const r = ride(id, x), m = k => mean(r.all(k).slice(a, b)), dx = m('front_x') - m('rear_x'), dy = m('front_y') - m('rear_y'), L = Math.hypot(dx, dy), c = dx / L, s = dy / L, v = r.all('vx'), w = r.all('vy'), t = (b - 1 - a) / 120;
  const ax = (v[b - 1] - v[a]) / t, ay = (w[b - 1] - w[a]) / t, acc = ax * c + ay * s + G * s, press = G * c + ay * c - ax * s, rx = m('mass_x') - m('rear_x'), ry = m('mass_y') - m('rear_y'), along = rx * c + ry * s, high = -rx * s + ry * c + r.wheel; return { sum: (along * press - high * acc) / L / press, real: m('front_load') / (m('front_load') + m('rear_load')), still: along / L }; };
// a stretch in which both wheels stay down and the speed changes evenly
const PULL = [120, 240], SLOW = [90, 150], HILL = [280, 340];
const range = f => { let last = 0; for (let a = 12; a < 60; a += 4) { if (!f(a)) break; last = a; } return last; };
const climbs = (how, x) => range(a => ride(how + a, x).all('x').at(-1) * 50 > 80 * 14 + 49 * 14);
// Balance on the rear wheel: everything's weight stands over the axle. By the place of the centre of mass, seen from the rear axle with the wheels hanging; and by letting go at each angle: the last one from which it still falls forward
const point = x => { const r = ride('poise60', x), k = n => r.all(n)[0], a = k('angle'), dx = k('mass_x') - k('rear_x'), dy = k('mass_y') - k('rear_y'); return 90 - Math.atan2(dy * Math.cos(a) - dx * Math.sin(a), dx * Math.cos(a) + dy * Math.sin(a)) * DEG; };
const poise = x => { for (let a = 50; a < 82; a += 2) if (ride('poise' + a, x).all('turn').at(-1) > 0) return a - 1; return 82; };

// how far the rider goes down towards the bike when it lands
const sink = (id, x) => { const r = ride(id, x), i = flying(r), y = r.all('rider_dy'); return (y[i] - Math.min(...y.slice(i, i + 60))) * 1000; };

const TESTS = [
  ['weight of the rider that moves, share of everything', '%', x => { const r = ride('rest', x), W = mean(r.all('rear_load').slice(-60)) + mean(r.all('front_load').slice(-60)); return r.all('rider_mass')[0] * G / W * 100; }],
  ['at rest: out of his seat by', 'mm', x => { const r = ride('rest', x); return Math.hypot(r.all('rider_dx').at(-1), r.all('rider_dy').at(-1)) * 1000; }],
  ['leaning back on the ground: goes back by', 'mm', x => -Math.min(...ride('roll', x).all('rider_dx')) * 1000],
  ['rolling: load of the front wheel', '%', x => shift('rest', x, 400, 460).real * 100],
  ['speeding up: load of the front wheel', '%', x => shift('pull', x, ...PULL).real * 100], ['speeding up: the formula is off by', '%', x => { const s = shift('pull', x, ...PULL); return Math.abs(s.sum - s.real) * 100; }],
  ['braking: load of the front wheel', '%', x => shift('slow', x, ...SLOW).real * 100], ['braking: the formula is off by', '%', x => { const s = shift('slow', x, ...SLOW); return Math.abs(s.sum - s.real) * 100; }],
  ['climbing 18 degrees: load of the front wheel', '%', x => shift('hard', x, ...HILL).real * 100], ['climbing 18 degrees: the formula is off by', '%', x => { const s = shift('hard', x, ...HILL); return Math.abs(s.sum - s.real) * 100; }],
  ['in the air, nothing pressed: 2 rad/s become', 'rad/s', x => { const r = ride('air', x); return r.all('turn')[flying(r) - 2]; }],
  ['in the air: turning of all from nowhere, most in any ride', '%', x => Math.max(...['air', 'airgas', 'airbrake', 'airback', 'airfwd'].map(id => { const r = ride(id, x), s = r.all('spin'), h = r.all('spin_help'), n = flying(r) - 1; let most = 0; for (let i = 1; i < n; i++) most = Math.max(most, Math.abs(s[i] - h[i] - s[0] + h[0])); return most; })) / Math.max(...ride('air', x).all('spin').slice(0, 10)) * 100],
  ['in the air: the gas lifts the nose by', 'rad/s', x => turned('airgas', x)], ['in the air: the brake drops it by', 'rad/s', x => -turned('airbrake', x)],
  ['in the air: lean back 0.3 s turns the bike by', 'deg', x => { const a = ride('airback', x).all('angle'); return (a[47] - a[11]) * DEG; }], ['in the air: lean forward 0.3 s turns it by', 'deg', x => { const a = ride('airfwd', x).all('angle'); return -(a[47] - a[11]) * DEG; }],
  ['after letting go: turning left 0.5 s later', '%', x => { const t = ride('airback', x).all('turn'); return t[Math.min(107, flying(ride('airback', x)) - 2)] / max(t) * 100; }],
  ['all the help, nothing pressed: 2 rad/s are down to, after 0.5 s', 'rad/s', x => ride('beginner', x).all('turn')[60]],
  ['gas and lean back: nose up 10 degrees after', 's', x => { const a = ride('lift', x).all('angle'), z = a[11]; return first(a.slice(12), v => (v - z) * DEG > 10); }],
  ['lean back alone: nose up most', 'deg', x => { const a = ride('roll', x).all('angle'); return (max(a) - a[11]) * DEG; }],
  ['on the rear wheel at 35 degrees, lean forward: front down after', 's', x => first(ride('down', x).all('front_touch'), v => v > 0)],
  ['balance on the rear wheel, by its weight', 'deg', point], ['balance on the rear wheel, as it falls', 'deg', poise],
  ...['back', 'still', 'forward'].map(h => [`steepest climb, ${{ back: 'leaning back', still: 'hands still', forward: 'leaning forward' }[h]} all the time`, 'deg', x => climbs(h, x)]),
  ['landing from 1 m: legs give way by', 'mm', x => sink('drop1', x)], ['landing from 4 m: legs give way by', 'mm', x => sink('drop4', x)],
  ['landing from 4 m: share of the energy taken by legs and arms', '%', x => { const r = ride('drop4', x), i = flying(r), w = r.all('w_rider'), y = r.all('mass_y'), W = mean(r.all('rear_load').slice(-60)) + mean(r.all('front_load').slice(-60)); return (w[i] - w[Math.min(r.n - 1, i + 60)]) / (W * (y[0] - y.at(-1))) * 100; }],
  ['any ride: rider out of reach by', 'mm', x => Math.max(0, ...[...base, ...own].filter(r => r.bike === x.id).map(r => { if (!x.rider) return NaN; const q = ride(r.scenario, x), a = x.rider.legs, b = x.rider.arms; return Math.max(max(q.all('rider_dy')) * 1000 - a[3], -Math.min(...q.all('rider_dy')) * 1000 - a[2], max(q.all('rider_dx').map(Math.abs)) * 1000 - b[2]); }))]];

// smallest and largest allowed, and why
const N = null, LIMITS = {
  'weight of the rider that moves, share of everything': [15, 32, 'two thirds of a 75 kg rider (50 kg), against 185 to 300 kg of bike and rider; feet and shins stay with the bike'],
  'at rest: out of his seat by': [N, 1, 'nothing pushes him'],
  'leaning back on the ground: goes back by': [120, 270, 'as far as arms and legs reach in the drawing: 7 to 13 px'],
  'rolling: load of the front wheel': [44, 52, 'about half and half, as before'],
  'speeding up: load of the front wheel': [30, 45, 'less than rolling: weight moves back. Measured: 40 to 43'], 'braking: load of the front wheel': [60, 85, 'more than rolling: weight moves forward. Measured: 68 to 76'], 'climbing 18 degrees: load of the front wheel': [30, 45, 'less than rolling'],
  'speeding up: the formula is off by': [N, 3, 'both wheels are down, but the bike rocks a little with each push of the gas, which the formula does not know. Measured: 0.4 to 1.2'], 'braking: the formula is off by': [N, 3, 'the same. Measured: 0.4 to 2.0'], 'climbing 18 degrees: the formula is off by': [N, 3, 'the same. Measured: 0.1 to 1.6'],
  'in the air, nothing pressed: 2 rad/s become': [1.4, 2, 'nothing pushes, so the bike keeps turning; a little slower, because the rider stands up and is further out. v1: -0.85, the other way round'],
  'in the air: turning of all from nowhere, most in any ride': [N, 10, 'of the turning of a bike at 2 rad/s. The library shifts bodies a little to keep the wheels in their guides; nothing else may turn the bike. Measured: 1.7 to 4.9'],
  'in the air: the gas lifts the nose by': [.2, .7, 'the wheel speeds up one way, the bike turns the other. Measured: 0.28 to 0.42'], 'in the air: the brake drops it by': [.4, 1.2, 'two wheels stop from 11 m/s. v1: 0.10 to 0.24, taken away by the help. Measured: 0.5 to 0.83'],
  'in the air: lean back 0.3 s turns the bike by': [x => V1.back[x.id], N, 'not slower than v1'], 'in the air: lean forward 0.3 s turns it by': [x => V1.fwd[x.id] * .97, N, 'not slower than v1, but for 3%'],
  'after letting go: turning left 0.5 s later': [N, 35, 'the bike stops turning when the button is let go: the help takes back what it gave. Measured: 16 to 19'],
  'all the help, nothing pressed: 2 rad/s are down to, after 0.5 s': [N, .3, 'in the first levels the help still levels the bike, as in v1: -0.7'],
  'gas and lean back: nose up 10 degrees after': [N, x => V1.lift[x.id] + 2.5 / 120, 'not slower than v1, but for two steps of the physics, 17 ms. The scooter does not get there in either'],
  'lean back alone: nose up most': [x => V1.roll[x.id] * .95, N, 'no weaker than v1'],
  'on the rear wheel at 35 degrees, lean forward: front down after': [N, x => V1.down[x.id] + 2.5 / 120, 'as for lifting'],
  'balance on the rear wheel, by its weight': [68, 80, 'geometry: the weight of everything over the axle'], 'balance on the rear wheel, as it falls': [x => point(x) - 3, x => point(x) + 3, 'where the geometry says; tried in steps of 2 degrees'],
  'steepest climb, leaning back all the time': [N, x => climbs('still', x) - 4, 'weight at the rear: it tips over backwards first'], 'steepest climb, hands still all the time': [40, N, 'as in v1: 44 to 52'],
  'steepest climb, leaning forward all the time': [28, x => climbs('still', x), 'weight off the rear wheel: it slides first. A rider who balances climbs steepest: the bench, 55 to 58'],
  'landing from 1 m: legs give way by': [70, 220, 'legs take part of it and do not reach their end at 220. Measured: 111 to 144'], 'landing from 4 m: legs give way by': [200, 420, 'from standing right down. Measured: 279 to 303'],
  'landing from 4 m: share of the energy taken by legs and arms': [10, 35, 'v1: none. His own share of the weight is 20 to 28%. Measured: 17 to 22'],
  'any ride: rider out of reach by': [N, 90, 'the rubber at the end of arms and legs gives a little when the bike hits something. Measured: 27 to 54'] };
// the same rides in v1 (commit d2d0210), measured with this file: `git worktree add ../v1 d2d0210`, copy tests/rider.* there, `node tests/rider.mjs --print`
const V1 = { back: { trail: 60.64, scram: 50.23, maxi: 43.78, red: 63.58, green: 63.82, orange: 79.41, blue: 61.4, moto: 56.8 },
  fwd: { trail: 62.91, scram: 52.62, maxi: 46.12, red: 65.79, green: 66.04, orange: 81.38, blue: 63.65, moto: 59.02 },
  lift: { trail: 0.21, scram: 0.25, maxi: 99, red: 0.21, green: 0.23, orange: 0.2, blue: 0.23, moto: 0.24 },
  roll: { trail: 4.88, scram: 3.78, maxi: 3.2, red: 4.84, green: 4.47, orange: 5.57, blue: 4.75, moto: 3.8 },
  down: { trail: 0.28, scram: 0.29, maxi: 0.29, red: 0.28, green: 0.28, orange: 0.28, blue: 0.28, moto: 0.28 } };

const got = TESTS.map(([what, unit, f]) => [what, unit, ...bikes.map(f)]);
T.table([game, '', ...bikes.map(b => b.id)], got.map(([w, u, ...v]) => [w, u, ...v.map(n => T.short(+n.toFixed(2)))]));
if (!rest.includes('--print')) {
  got.forEach(([what, unit, ...v]) => { const [lo, hi, why] = LIMITS[what], at = (l, x) => typeof l === 'function' ? l(x) : l; v.forEach((n, i) => { const x = bikes[i], a = at(lo, x), b = at(hi, x); if (!(n >= (a ?? -Infinity) && n <= (b ?? Infinity))) fail(`${x.id}, ${what}: ${T.short(n)} ${unit}, allowed is ${a === N ? '' : `at least ${T.short(a)}`}${a !== N && b !== N ? ', ' : ''}${b === N ? '' : `at most ${T.short(b)}`}. ${why}`); }); });
  // weight goes to the rear when speeding up and climbing, to the front when braking
  for (const x of bikes) { const f = (id, ...w) => shift(id, x, ...w).real, r = f('rest', 400, 460); if (!(f('pull', ...PULL) < r - .02 && f('hard', ...HILL) < r - .05 && f('slow', ...SLOW) > r + .1)) fail(`${x.id}: the weight does not move between the wheels`); }
  for (const r of own) for (let i = 0; i < r.data.length; i++) if (!isFinite(r.data[i])) { fail(`${r.scenario} ${r.bike}: ${T.NAMES[i % T.N]} is no number`); break; }
  console.log(bad ? `${bad} problems` : 'all good'); }
process.exit(bad ? 1 : 0);
