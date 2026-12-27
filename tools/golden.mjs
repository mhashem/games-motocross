// Writes native/tests/data/golden.txt from the browser game: road heights and things on every track, for the native tests to compare with.
import { writeFileSync } from 'node:fs';
import { serve, launch, open } from '../tests/lib.mjs';
const site = await serve(), b = await launch('chromium'), { page } = await open(b, site.url, {});
const lines = await page.evaluate(() => { const out = [], one = (id, L) => { G.start(L, 0); const E = G.E, i = E.info(), end = E.state().end; let s = 0, n = 0; for (let x = 0; x < end + 900; x += 35) { s = (s * 31 + Math.round(G.E.height(x) * 100)) % 1000000007; if (s < 0) s += 1000000007; n++; } out.push([id, Math.round(end), n, s, i.obs, i.cps.length, i.pits.length, i.zones.length].join(' ')); };
  for (let k = 0; k < 100; k++) one('level' + k, { ...G.LV[k] }); for (let k = 0; k < 8; k++) one('mountain' + k, G.MT.level(k)); for (let d = 20270101; d < 20270132; d++) one('daily' + d, G.dayLevel(d)); one('drawn', G.trackLevel(G.fresh())); TRAILS.forEach((l, k) => one('trail' + k, { ...l })); return out; });
writeFileSync(new URL('../native/tests/data/golden.txt', import.meta.url), lines.join('\n') + '\n'); console.log(lines.length + ' tracks'); await b.close(); site.close();
