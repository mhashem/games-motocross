// Small mistakes that the bike forgives, big ones that it does not (#42; docs/RIDER.md). Measured on recorded rides of either game.
//   node tests/feel.mjs [--game web|java] [--raw folder] [--rides folder] [--print]     --raw, --rides: Java's rides of the telemetry and of tests/feel.txt, already made
// Each limit has its reason next to it. "v4": the physics before issue #42, ridden with the same buttons.
import * as T from '../tools/telemetry.mjs';
const arg = (k, d) => { const i = process.argv.indexOf('--' + k); return i < 0 ? d : process.argv[i + 1]; }, game = arg('game', 'web');
const base = await T.ride(T.at('telemetry/scenarios.txt'), [game], arg('raw')), own = await T.ride(T.at('tests/feel.txt'), [game], arg('rides')), bikes = window.PHYS.BIKES, DEG = 180 / Math.PI;
let bad = 0, n = 0; const fail = s => { bad++; console.log((process.env.GITHUB_ACTIONS ? '::error::' : 'FAIL  ') + s); };
const ride = (id, bike) => { const r = [...own, ...base].find(r => r.scenario === id && r.bike === bike), c = {}; if (!r) throw Error(`no ride ${id} ${bike}`); return { ...r, all: k => c[k] ||= Array.from({ length: r.rows }, (_, i) => r.data[i * T.N + T.NAMES.indexOf(k)]) }; }, last = a => a[a.length - 1], top = a => a.reduce((m, v) => Math.max(m, v), -Infinity);
const flying = r => { const a = r.all('rear_touch'), b = r.all('front_touch'), i = a.findIndex((v, i) => v || b[i]); return i < 0 ? r.rows - 1 : i; }, landed = (id, b) => { const r = ride(id, b); return r.all('angle')[flying(r)] * DEG; };
const weight = b => { const r = ride('rest', b); return last(r.all('rear_load')) + last(r.all('front_load')); }, hardest = (id, b) => top(ride(id, b).all('rear_load').map((v, i) => v + ride(id, b).all('front_load')[i])) / weight(b), stays = id => b => +(ride(id, b).end === 'steps');
const speed = (id, b) => last(ride(id, b).all('vx'));
const LAND = { scram: 16.6, moto: 15.6, quad: 21.4 };
// what, unit, number, least, most, why
const TESTS = [
  ['30 degrees nose up and turning, no buttons: lands', '', stays('crookup'), 1, 1, 'a small fault is forgiven, also where the level helps least'], ['30 degrees nose down and turning: lands', '', stays('crookdown'), 1, 1, 'the same'], ['the same on the Moon: lands', '', stays('crookmoon'), 1, 1, 'the same'],
  ['30 degrees nose down: touches the ground at', 'deg', b => landed('crookdown', b), -45, 10, 'it has settled towards the ground. v4: -76 to -80'],
  ['90 degrees nose down: touches the ground at', 'deg', b => landed('crookbig', b), -140, -40, 'a big fault is not taken away: the player has to turn it'],
  ['lean 0.3 s, let go: the turn is over after', 's', b => { const t = ride('letgo', b).all('turn'), i = t.findIndex((v, i) => i > 47 && Math.abs(v) < .6); return i < 0 ? 9 : (i - 47) / 120; }, 0, .36, 'short enough to aim with. v4: 0.43 to 0.61'],
  ['a whole flip, leaning all the time, takes', 's', b => { const a = ride('flip', b).all('angle'), i = a.findIndex(v => (v - a[11]) * DEG >= 360); return i < 0 ? 9 : (i - 11) / 120; }, .8, 1.52, 'leaning is as strong as before: flips stay possible'],
  ['gas from standing on 20 degrees, hands still: way in 2 s', 'm', b => { const r = ride('climb20', b), x = r.all('x'); return r.end === 'fall' ? 0 : (last(x) - x[19]) / Math.cos(20 / DEG); }, 6, null, 'it goes up. v4: all but the scooter, the green 450 and the quad fall over backwards'], ['the same on 30 degrees', 'm', b => { const r = ride('climb30', b), x = r.all('x'); return r.end === 'fall' ? 0 : (last(x) - x[19]) / Math.cos(30 / DEG); }, 3, null, 'the same'],
  ['brake held on 20 degrees down from 12 m/s: stays up', '', stays('down20'), 1, 1, 'a rider who just presses the button is not thrown over the bars. v4: the supermoto is'],
  ['... stops after', 'm', b => { const r = ride('down20', b), v = r.all('vx'), x = r.all('x'), i = v.findIndex((v, i) => i > 30 && v < .3); return i < 0 ? 99 : (x[i] - x[29]) / Math.cos(20 / DEG); }, 0, 10.5, 'and the brake stays strong. v4: 7.0 to 9.1 for those that stay up'],
  ['full gas through six crates: speed kept', '%', b => speed('crates', b) / speed('clear', b) * 100, 80, 104, 'loose things are knocked away, not pushed along'],
  ['landing from 4 m: hardest push of the ground', 'x weight', b => hardest('drop4', b), 0, b => LAND[b] ?? 99, 'scrambler, supermoto and quad: the middle between v4 and now. A smaller number needs more travel']];
const got = TESTS.map(([what, unit, f]) => [what, unit, ...bikes.map(b => f(b.id))]); T.table([game, '', ...bikes.map(b => b.id)], got.map(([w, u, ...v]) => [w, u, ...v.map(n => T.short(+n.toFixed(2)))]));
if (!process.argv.includes('--print')) got.forEach(([what, unit, ...v], t) => { const [, , , lo, hi, why] = TESTS[t]; v.forEach((x, i) => { n++; const b = bikes[i].id, most = typeof hi === 'function' ? hi(b) : hi; if (!(x >= lo && (most === null || x <= most))) fail(`${b}, ${what}: ${T.short(+x.toFixed(2))} ${unit}, allowed is ${lo} to ${most ?? 'any'}. ${why}`); }); });
for (const r of own) if (top(ride(r.scenario, r.bike).all('e_miss').map(Math.abs)) > .05) fail(`${r.scenario} ${r.bike}: a force the recorder does not know`);
console.log(bad ? `${bad} problems` : `${game}: ${n} checks, all good`); process.exitCode = bad ? 1 : 0;
