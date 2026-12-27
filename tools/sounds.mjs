// Writes native/tests/data/sounds.txt from web/sound.js: samples of every engine loop, and what each engine does on a scripted ride, for the Java engine to compare with.
//   node tools/sounds.mjs [--check]
import { readFileSync, writeFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';
const file = new URL('../native/tests/data/sounds.txt', import.meta.url);
globalThis.window = globalThis; (0, eval)(readFileSync(new URL('../web/sound.js', import.meta.url), 'utf8')); const S = window.SOUND;
// the script is also in native/tests/src/mudbeast/Sound.java
const LONG = 9.3, gas = t => t >= 1.3 && t < 5 || t >= 6.2 && t < 7.6, ground = t => t < 6.6 || t >= 7.9;
const wheel = t => t < 1.3 ? 0 : t < 5 ? .98 * (1 - (1 - (t - 1.3) / 3.7) ** 2) : t < 6.2 ? .98 - (t - 5) * .45 : t < 6.6 ? .44 + (t - 6.2) * .3 : t < 7.6 ? 1 : t < 7.9 ? .8 : Math.max(0, .4 - (t - 7.9));
const road = t => t >= 6.6 && t < 7.9 ? .56 - (t - 6.6) * .12 : wheel(t);
const n6 = v => +v.toFixed(6);
export const lines = () => Object.entries(S.KINDS).flatMap(([n, m]) => { const out = []; for (let k = 0; k < S.LAYERS; k++) for (const on of [1, 0]) { const l = S.loop(m, k, on); out.push(['loop', n, k, on, l.length, ...Array.from({ length: 40 }, (_, i) => n6(l[i * 7919 % l.length]))].join(' ')); }
  const o = S.motor(m), r = ['ride', n]; for (let i = 0; i < LONG * 60; i++) { const t = i / 60; o.go(1 / 60, road(t), wheel(t), gas(t), ground(t), false); if (i % 6 === 0) r.push(n6(o.rpm / 10000), n6(o.load), n6(o.vol), o.gear); } return [...out, r.join(' ')]; });
/** The first line that is out of date, or ''. Numbers may differ in the last place between versions of JavaScript. */
export const stale = () => { const now = lines(), old = readFileSync(file, 'utf8').trim().split('\n'); if (now.length !== old.length) return 'number of lines'; for (let i = 0; i < now.length; i++) { const a = now[i].split(' '), b = old[i].split(' '); if (a.length !== b.length || a.some((v, j) => v !== b[j] && !(Math.abs(v - b[j]) < 3e-6))) return now[i].slice(0, 40); } return ''; };
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) { if (process.argv.includes('--check')) { const s = stale(); console.log(s ? 'out of date: ' + s : 'up to date'); process.exit(s ? 1 : 0); } const l = lines(); writeFileSync(file, l.join('\n') + '\n'); console.log(l.length + ' lines'); }
