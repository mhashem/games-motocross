// Writes native/tests/data/poses.txt: the joints of the drawn rider on every bike in many places, from web/rider.js, for Rider.java to be compared with (`Check tracks`).
//   node tools/poses.mjs
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
const at = f => new URL('../' + f, import.meta.url), JOINTS = ['hip', 'sh', 'head', 'el', 'hand', 'kn', 'ank', 'sh2', 'hip2', 'el2', 'hand2', 'kn2', 'ank2'];
globalThis.window = globalThis; for (const f of ['rider', 'bikeart', 'quadart']) (0, eval)(readFileSync(at(`web/${f}.js`), 'utf8'));
export const posesOf = () => { const R = window.RIDER, P = [...readFileSync(at('web/bikes.js'), 'utf8').matchAll(/id: '(\w+)', pose: (\{[^}]*\})/g)].map(m => (0, eval)('(' + m[2] + ')')).concat(window.BIKEART.BIKES.map(b => b.pose), window.QUADART.BIKE.pose), out = [], n = v => v.toFixed(3).replace(/^-(0\.000)$/, '$1');
  P.forEach((p, k) => { for (const dx of [-14, -7, 0, 6, 13]) for (const dy of [-10, -4, 0, 5, 10]) { const J = R.ride(p, dx, dy, .1); out.push([k, dx, dy, ...JOINTS.flatMap(j => J[j].map(n)), n(J.turn), n(J.ft)].join(' ')); } }); return out.join('\n') + '\n'; };
if (process.argv[1] === fileURLToPath(import.meta.url)) { const t = posesOf(); writeFileSync(at('native/tests/data/poses.txt'), t); console.log(t.trim().split('\n').length + ' poses'); }
