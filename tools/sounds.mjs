// Writes native/tests/data/sounds.txt from web/sound.js and web/ears.js: samples of every engine loop and of every sound of the ride, what each engine does on a scripted ride, and what the ears hear in a scripted run of numbers, for Java to compare with.
//   node tools/sounds.mjs [--check]
import { readFileSync, writeFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';
const file = new URL('../native/tests/data/sounds.txt', import.meta.url);
globalThis.window = globalThis; for (const f of ['sound', 'ears', 'physics']) (0, eval)(readFileSync(new URL(`../web/${f}.js`, import.meta.url), 'utf8')); const S = window.SOUND, Y = window.EARS;
// the script is also in native/tests/src/mudbeast/Sound.java
const LONG = 9.3, gas = t => t >= 1.3 && t < 5 || t >= 6.2 && t < 7.6, ground = t => t < 6.6 || t >= 7.9;
const wheel = t => t < 1.3 ? 0 : t < 5 ? .98 * (1 - (1 - (t - 1.3) / 3.7) ** 2) : t < 6.2 ? .98 - (t - 5) * .45 : t < 6.6 ? .44 + (t - 6.2) * .3 : t < 7.6 ? 1 : t < 7.9 ? .8 : Math.max(0, .4 - (t - 7.9));
const road = t => t >= 6.6 && t < 7.9 ? .56 - (t - 6.6) * .12 : wheel(t);
const n6 = v => +v.toFixed(6);
// numbers as the physics could give them, but wilder: new ones every 20 steps, by chance, always the same ones. The same in Sound.java
export const scene = (e, r, i) => { const I = e.in, u = () => (r() + 1) / 2; if (i % 20 === 0) { const fly = r() < -.3; for (let w = 0; w < 18; w += 9) { I[w] = fly ? 0 : 130 * u(); I[w + 1] = 14 * r(); I[w + 2] = 8 * r() * u(); I[w + 3] = Math.min(9, Math.floor(10 * u())); I[w + 4] = .1 + .15 * u(); I[w + 5] = Math.max(0, r()); I[w + 6] = 3 * r(); I[w + 7] = Math.max(0, r()); I[w + 8] = Math.max(0, 500 * r()); } I[18] = 18 * u(); I[19] = 56; I[20] = 13; } if (i % 50 === 25) e.splash(u(), r() > .7); e.step(1 / 120); };
const heard = b => { const e = Y.ears(window.PHYS.BIKES[b].ears), r = S.noise(4242 + b), out = ['ears', b]; for (let i = 0; i < 1500; i++) { scene(e, r, i); if (i % 25 === 10) out.push(...[...e.level, ...e.rate, ...e.hits].map(n6)); } return out.join(' '); };
const at40 = l => Array.from({ length: 40 }, (_, i) => n6(l[i * 7919 % l.length]));
export const lines = () => [...engines(), ...Y.SPECS.map((_, k) => { const l = Y.loop(k); return ['noise', k, l.length, ...at40(l)].join(' '); }), ...Y.ONES.map((_, k) => { const l = Y.hit(k); return ['once', k, l.length, ...at40(l)].join(' '); }), ...[0, 2, 7, 8].map(heard)];
const engines = () => Object.entries(S.KINDS).flatMap(([n, m]) => { const out = []; for (let k = 0; k < S.LAYERS; k++) for (const on of [1, 0]) { const l = S.loop(m, k, on); out.push(['loop', n, k, on, l.length, ...Array.from({ length: 40 }, (_, i) => n6(l[i * 7919 % l.length]))].join(' ')); }
  const o = S.motor(m), r = ['ride', n]; for (let i = 0; i < LONG * 60; i++) { const t = i / 60; o.go(1 / 60, road(t), wheel(t), gas(t), ground(t), false); if (i % 6 === 0) r.push(n6(o.rpm / 10000), n6(o.load), n6(o.vol), o.gear); } return [...out, r.join(' ')]; });
/** The first line that is out of date, or ''. Numbers may differ in the last place between versions of JavaScript. */
export const stale = () => { const now = lines(), old = readFileSync(file, 'utf8').trim().split('\n'); if (now.length !== old.length) return 'number of lines'; for (let i = 0; i < now.length; i++) { const a = now[i].split(' '), b = old[i].split(' '); if (a.length !== b.length || a.some((v, j) => v !== b[j] && !(Math.abs(v - b[j]) < 3e-6))) return now[i].slice(0, 40); } return ''; };
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) { if (process.argv.includes('--check')) { const s = stale(); console.log(s ? 'out of date: ' + s : 'up to date'); process.exit(s ? 1 : 0); } const l = lines(); writeFileSync(file, l.join('\n') + '\n'); console.log(l.length + ' lines'); }
