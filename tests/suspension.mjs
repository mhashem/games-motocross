// The suspension, measured on recorded rides of either game and held against the first baseline, v0: the same buttons on the same roads with the physics before issue #21.
//   node tests/suspension.mjs [--game web|java] [--raw folder] [--steps folder] [--print]
// --raw, --steps: Java was already run on telemetry/scenarios.txt and on tests/suspension.txt, its files are here. --print: only the measured numbers.
// Every limit has its reason next to it: what v0 did, what is physically right, and what was measured when it was written (docs/SUSPENSION.md has the table). x: the bike.
import * as T from '../tools/telemetry.mjs';
const rest = process.argv.slice(2), arg = (k, d) => { const i = rest.indexOf('--' + k); return i < 0 ? d : rest[i + 1]; }, game = arg('game', 'web');
let bad = 0; const fail = s => { bad++; console.log((process.env.GITHUB_ACTIONS ? '::error::' : 'FAIL  ') + s); };
const now = await T.ride(T.at('telemetry/scenarios.txt'), [game], arg('raw')), steps = await T.ride(T.at('tests/suspension.txt'), [game], arg('steps')), v0 = await T.load('v0', [game]);
const bikes = window.PHYS.BIKES.filter(b => !b.four) /* the eight motorcycles; the quad has tests/quad.mjs */, max = a => a.reduce((m, v) => Math.max(m, v), -Infinity), min = a => a.reduce((m, v) => Math.min(m, v), Infinity), mean = a => a.reduce((s, v) => s + v, 0) / a.length;
const ride = (set, id, b) => { const r = set.find(r => r.scenario === id && r.bike === b), n = T.names(r), col = {}; return { n: r.rows, end: r.end, all: k => col[k] ||= Float64Array.from({ length: r.rows }, (_, i) => r.data[i * n.length + n.indexOf(k)]) }; };
// smallest, largest, mean and last value in v0
const was = (id, b, k) => { const r = v0.find(r => r.scenario === id && r.bike === b), [lo, hi, avg, last] = r.sum[T.names(r).indexOf(k)].all; return { lo, hi, avg, last, most: Math.max(-lo, hi) }; };
const len = (p, w) => p[w] ? p[w].travel / 1000 : p.stop / 50, rubber = (p, w) => p[w] ? p[w].stop[0] / 1000 : 0, both = (r, k) => { const a = r.all('rear_' + k), b = r.all('front_' + k); return a.map((v, i) => v + b[i]); };
const landed = r => { const a = both(r, 'touch'); return a.findIndex(v => v > 0); }, calm = (v, lim) => { let i = v.length - 1; while (i > 0 && Math.abs(v[i]) < lim) i--; return i; }, off = (a, from = 0) => a.slice(from).filter(v => !v).length / 120;
// the most that a series climbs back up from any earlier low
const climbs = a => { let low = Infinity, up = 0; for (const v of a) { low = Math.min(low, v); up = Math.max(up, v - low); } return up; };

const TESTS = [
  ['rest: share of the travel used, rear', '%', x => { const r = ride(now, 'rest', x.id); return r.all('rear_travel').at(-1) / len(x, 'rear') * 100; }],
  ['rest: share of the travel used, front', '%', x => { const r = ride(now, 'rest', x.id); return r.all('front_travel').at(-1) / len(x, 'front') * 100; }],
  ['rest: trembling after 3 s', 'mm', x => { const y = ride(now, 'rest', x.id).all('y').slice(360); return (max(y) - min(y)) * 1000; }],
  ['rest: until it stands still', 's', x => { const r = ride(now, 'rest', x.id); return Math.max(calm(r.all('vy'), .01), calm(r.all('turn'), .01)) / 120; }],
  ...[['drop03', '0.3 m'], ['drop1', '1 m'], ['drop2', '2 m'], ['drop4', '4 m']].flatMap(([id, m]) => [
    [`drop ${m}: travel left (- : past the end)`, 'mm', x => { const r = ride(now, id, x.id); return Math.min(...['rear', 'front'].map(w => len(x, w) - max(r.all(w + '_travel')))) * 1000; }],
    [`drop ${m}: hardest load against v0`, 'x', x => Math.max(max(ride(now, id, x.id).all('rear_load')) / was(id, x.id, 'rear_load').hi, max(ride(now, id, x.id).all('front_load')) / was(id, x.id, 'front_load').hi)],
    [`drop ${m}: both wheels up again for`, 's', x => { const r = ride(now, id, x.id); return off(both(r, 'touch'), landed(r)); }],
    [`drop ${m}: comes back up, share of the drop`, '%', x => { const r = ride(now, id, x.id), y = r.all('mass_y'), i = landed(r), low = y.indexOf(min(y.slice(i, i + 60))); return (max(y.slice(low)) - y.at(-1)) / (y[0] - y.at(-1)) * 100; }],
    [`drop ${m}: until calm`, 's', x => { const r = ride(now, id, x.id); return (calm(r.all('vy'), .05) - landed(r)) / 120; }]]),
  ...['nose', 'tail'].flatMap(id => [
    [`${id}: whipped round, against v0`, 'x', x => { const r = ride(steps, { nose: 'nose13', tail: 'tail10' }[id], x.id); return max(r.all('turn').slice(landed(r)).map(Math.abs)) / was(id, x.id, 'turn').most; }],
    [`${id}: second wheel up again for`, 's', x => { const r = ride(now, id, x.id), o = r.all(id === 'nose' ? 'rear_touch' : 'front_touch'), i = landed(r); return off(o, i + o.slice(i).findIndex(v => v > 0)); }],
    [`${id}: ends on its wheels`, '', x => ride(now, id, x.id).end === 'steps' ? 1 : 0]]),
  ['one bump: front wheel off the ground', 's', x => off(ride(now, 'bump', x.id).all('front_touch').slice(40, 300))],
  ['one bump: height of the bike against v0', 'x', x => { const y = ride(now, 'bump', x.id).all('y'); return max(y) / was('bump', x.id, 'y').hi; }],
  ['ripples: rear wheel off the ground', '%', x => (1 - mean(ride(now, 'ripples', x.id).all('rear_touch').slice(60, 440))) * 100],
  ['ripples: front wheel off the ground', '%', x => (1 - mean(ride(now, 'ripples', x.id).all('front_touch').slice(60, 440))) * 100],
  ['ripples: bike up and down (waves: 60 mm)', 'mm', x => { const y = ride(now, 'ripples', x.id).all('y').slice(60, 440); return (max(y) - min(y)) * 1000; }],
  ['row of bumps: highest point against v0', 'x', x => max(ride(now, 'bumps', x.id).all('y')) / was('bumps', x.id, 'y').hi],
  ['row of bumps: pitching against v0', 'x', x => { const a = ride(now, 'bumps', x.id).all('angle'), w = was('bumps', x.id, 'angle'); return (max(a) - min(a)) / (w.hi - w.lo); }],
  ['smooth ground, full gas: sudden kick on a wheel that is down', 'N', x => Math.max(...['rear', 'front'].map(w => { const l = ride(now, 'start', x.id).all(w + '_load'); let most = 0; for (let i = 62; i < l.length; i++) if (l[i - 1] > 5 && l[i - 2] > 5) most = Math.max(most, l[i] - l[i - 1]); return most; }))],
  ['rocky climb: way made against v0', 'x', x => { const a = ride(steps, 'rocks22', x.id).all('x'); return (a.at(-1) - a[0]) / (was('rocks', x.id, 'x').last - was('rocks', x.id, 'x').lo); }],
  ['rocky climb: stays up', '', x => ride(steps, 'rocks22', x.id).end === 'fall' ? 0 : 1],
  // the engine is off in these rides, and what the help, the leaning and the rider's own legs and arms give is taken away
  ['no engine: energy climbs again by, most in any ride', 'J', x => Math.max(...['rest', 'bump', 'drop03', 'drop1', 'drop2', 'drop4', 'nose', 'tail'].map(id => { const r = ride(now, id, x.id), k = n => T.NAMES.includes(n) ? r.all(n) : new Float64Array(r.n), a = ['e_move', 'e_turn', 'e_height', 'e_spring', 'e_tyre'].map(k), h = ['h_balance', 'h_lean', 'h_air', 'h_hop', 'w_engine', 'w_rider'].map(k); return climbs(a[0].map((_, i) => a.reduce((s, c) => s + c[i], 0) - h.reduce((s, c) => s + c[i], 0))); }))],
  ['any ride: energy from nowhere at the end', 'J', x => Math.max(...now.filter(r => r.bike === x.id).map(r => ride(now, r.scenario, x.id).all('e_rest').at(-1)))],
  ['60, 120, 240 steps: standing height apart', 'mm', x => { const v = [60, 120, 240].map(h => ride(steps, 'rest' + h, x.id).all('y').at(-1)); return (max(v) - min(v)) * 1000; }],
  ['60, 120, 240 steps: deepest travel apart, 1 m drop', '%', x => Math.max(...['rear', 'front'].map(w => { const v = [60, 120, 240].map(h => max(ride(steps, 'drop' + h, x.id).all(w + '_travel'))); return (max(v) - min(v)) / v[1] * 100; }))],
  ['60, 120, 240 steps: way made over a bump apart', 'mm', x => { const v = [60, 120, 240].map(h => ride(steps, 'roll' + h, x.id).all('x').at(-1)); return (max(v) - min(v)) * 1000; }]];

// smallest and largest allowed, and why. "v0" ranges go over the eight bikes in the browser
const N = null, LIMITS = {
  'rest: share of the travel used, rear': [25, 38, 'a bike is set up to stand at about a third of its travel, so the wheel can also drop into holes; v0 stood at 73 to 82% of the way to its stop'],
  'rest: share of the travel used, front': [25, 38, 'the same'],
  'rest: trembling after 3 s': [N, .05, 'nobody sees less than a twentieth of a millimetre; v0 moved by up to 0.25 mm. Measured: under 0.01'],
  'rest: until it stands still': [N, 1.2, 'one soft dip and no rocking; v0 took 1.8 to 2.3 s. Measured: 0.73 to 0.89'],
  'drop 0.3 m: travel left (- : past the end)': [80, N, 'a small hop must not reach the rubber, which is 75 or 80 mm long; v0 was 38 to 47 mm past its stop'],
  'drop 1 m: travel left (- : past the end)': [30, N, 'an ordinary jump may use the rubber, not all of it; v0 was 83 to 92 mm past its stop. Measured: 45 to 65'],
  'drop 2 m: travel left (- : past the end)': [10, N, 'a big jump just does not bottom out; v0 was 124 to 134 mm past its stop. Measured: 24 to 36'],
  'drop 4 m: travel left (- : past the end)': [-10, N, 'the worst landing in the game may reach the metal, not go through it; v0 was 182 to 202 mm past its stop. Measured: -2 to 9'],
  'drop 0.3 m: hardest load against v0': [N, 1, 'the softer spring and the tyre must make landings softer, not harder. Measured: 0.55 to 0.78'],
  'drop 1 m: hardest load against v0': [N, 1, 'the same. Measured: 0.86 to 0.95'],
  'drop 2 m: hardest load against v0': [N, 1, 'the same. Measured: 0.59 to 0.87'],
  'drop 4 m: hardest load against v0': [N, 1.35, 'v0 took this landing with 200 mm of travel that no bike has. With real travel the short bikes pay for it a little, the others do not. Measured: 0.84 to 1.20'],
  'drop 0.3 m: both wheels up again for': [N, .02, 'no bounce at all; two steps are left for a tyre that just lets go'],
  'drop 1 m: both wheels up again for': [N, .03, 'v0: 0.15 to 0.27 s. Measured: 0 to 0.01'],
  'drop 2 m: both wheels up again for': [N, .15, 'v0: 0.40 to 0.49 s. Measured: 0.04 to 0.09'],
  'drop 4 m: both wheels up again for': [N, .3, 'less than half of v0, 0.68 to 1.07 s. Measured: 0.11 to 0.21'],
  'drop 0.3 m: comes back up, share of the drop': [N, 7, 'part of the energy comes back, but the dampers take most; v0 17 to 23%. Measured: 3 to 4'],
  'drop 1 m: comes back up, share of the drop': [N, 4, 'v0 16 to 21%. Measured: 1.6 to 2.2'], 'drop 2 m: comes back up, share of the drop': [N, 4, 'v0 19 to 25%. Measured: 1.1 to 1.5'], 'drop 4 m: comes back up, share of the drop': [N, 5, 'v0 22 to 28%. Measured: 0.6 to 2.2'],
  'drop 0.3 m: until calm': [N, 1, 'the bike must be ready for the next jump within a second; v0 1.3 to 1.7 s. Measured: 0.62 to 0.73'],
  'drop 1 m: until calm': [N, 1, 'v0 1.7 to 1.9 s. Measured: 0.59 to 0.73'], 'drop 2 m: until calm': [N, 1, 'v0 2.1 to 2.3 s. Measured: 0.54 to 0.70'], 'drop 4 m: until calm': [N, 1.1, 'v0 2.4 to 2.7 s. Measured: 0.55 to 0.82'],
  'nose: whipped round, against v0': [N, .9, 'the end that lands first must keep the hit to itself. Measured: 0.62 to 0.83'], 'tail: whipped round, against v0': [N, .9, 'the same. Measured: 0.66 to 0.82'],
  'nose: second wheel up again for': [N, .16, 'both wheels stay down once they are down; v0 0.42 to 0.47 s. Measured: 0.02 to 0.10'], 'tail: second wheel up again for': [N, .16, 'v0 0.37 to 0.49 s. Measured: 0.02 to 0.08'],
  'nose: ends on its wheels': [1, N, 'v0 did'], 'tail: ends on its wheels': [1, N, 'v0 did'],
  'one bump: front wheel off the ground': [N, .05, 'the wheel follows the far side of the bump; v0 up to 0.09 s. Measured: 0.01 to 0.03'], 'one bump: height of the bike against v0': [N, 1, 'the legs swallow the bump instead of lifting the bike. Measured: 0.91 to 0.95'],
  'ripples: rear wheel off the ground': [N, 5, 'the ground falls away at just under 1 g, so a wheel can stay on it all the time but for a touch of the gas; v0 2 to 6%. Measured: 1.8 to 2.9'],
  'ripples: front wheel off the ground': [N, 8, 'the same, and the gas lifts the front a little; v0 5 to 7%. Measured: 2.6 to 6.3'],
  'ripples: bike up and down (waves: 60 mm)': [N, 80, 'no more than the waves and a third: v0 swung itself up to 67 to 121 mm. Measured: 63 to 74'],
  'row of bumps: highest point against v0': [N, .95, 'the bumps are 320 mm high and the bike flies over them in both; it must fly lower. Measured: 0.53 to 0.88'], 'row of bumps: pitching against v0': [N, .85, 'and rock less. Measured: 0.48 to 0.74'],
  'smooth ground, full gas: sudden kick on a wheel that is down': [N, 28, 'half the weight of the bike. The ground is made of short pieces and a tyre must not feel the joints; when it pushed twice at a joint, this was up to 91 N. Measured: 4 to 21'],
  'rocky climb: way made against v0': [.6, N, 'fixed buttons on loose rocks are chance after some seconds, so this only says that no bike gets stuck; the rider in ride.mjs proves the rest. Measured: 0.68 to 1.33'], 'rocky climb: stays up': [1, N, 'v0 did'],
  'no engine: energy climbs again by, most in any ride': [N, .5, 'nothing may be thrown up by more than it brought: a 4 m drop is about 230 J. v0 climbed by up to 1.4 J. Measured: up to 0.14'],
  'any ride: energy from nowhere at the end': [N, 1.5, 'half a per cent of the 280 J of `spin`, which since issue #22 comes down from 4 m with the nose 43 degrees up. Measured: up to 1.1 there, 0.8 elsewhere; 0.5 before, when the help had levelled the bike in the air (limit 1)'],
  '60, 120, 240 steps: standing height apart': [N, .1, 'statics do not depend on time. Measured: under 0.02'],
  '60, 120, 240 steps: deepest travel apart, 1 m drop': [N, 7, 'a wheel falls 90 mm in one step of 1/60 s, so the moment of touching alone is worth some per cent. Measured: 2.8 to 4.4'],
  '60, 120, 240 steps: way made over a bump apart': [N, 60, 'of 13 m. Measured: 2 to 30'] };

const got = TESTS.map(([what, unit, f]) => [what, unit, ...bikes.map(f)]);
T.table([game, '', ...bikes.map(b => b.id)], got.map(([w, u, ...v]) => [w, u, ...v.map(n => T.short(+n.toFixed(3)))]));
if (!rest.includes('--print')) {
  for (const [what, unit, ...v] of got) { const [lo, hi, why] = LIMITS[what]; v.forEach((n, i) => { if (!(n >= (lo ?? -Infinity) && n <= (hi ?? Infinity))) fail(`${bikes[i].id}, ${what}: ${T.short(n)} ${unit}, allowed is ${lo === N ? '' : `at least ${lo}`}${lo !== N && hi !== N ? ', ' : ''}${hi === N ? '' : `at most ${hi}`}. ${why}`); }); }
  // front and rear are two things, and the bikes land each in its own way: v0 had one setting for both wheels, and its scooter landed like a motocross bike
  for (const b of bikes) if (!b.front || b.front.rate === b.rear.rate && b.front.mass === b.rear.mass) fail(`${b.id}: front and rear are the same`);
  // the load while the bike sinks in, not the highest: that is one step of 1/120 s, the first touch of the tyres, and depends on whether both wheels touch in the same step
  const hit = id => { const r = ride(now, 'drop1', id), l = both(r, 'load'); const i = landed(r); return mean(l.slice(i + 3, i + 9)) / mean(l.slice(-60)); }, used = id => max(ride(now, 'drop1', id).all('front_travel')); for (const id of ['red', 'green', 'orange', 'blue']) { if (!(hit('maxi') > hit(id) * 1.1)) fail(`the scooter lands as softly as ${id}: ${hit('maxi').toFixed(1)} and ${hit(id).toFixed(1)} times its weight, sinking in after 1 m`); if (!(used(id) > used('maxi') * 1.2)) fail(`${id} uses no more travel than the scooter`); }
  for (const r of [...now, ...steps]) for (let i = 0; i < r.data.length; i++) if (!isFinite(r.data[i])) { fail(`${r.scenario} ${r.bike}: ${T.NAMES[i % T.N]} is no number`); break; }
  console.log(bad ? `${bad} problems` : 'all good'); }
process.exit(bad ? 1 : 0);
