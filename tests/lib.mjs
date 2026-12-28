// Shared by the browser tests: a tiny file server, and the game opened with its test hook on.
import http from 'node:http';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';
import * as pw from 'playwright';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../web');
const TYPE = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.png': 'image/png' };

export const serve = () => new Promise(done => {
  const s = http.createServer(async (q, r) => {
    const name = path.basename(decodeURIComponent(new URL(q.url, 'http://x').pathname)) || 'index.html';
    try { const body = await readFile(path.join(ROOT, name)); r.writeHead(200, { 'content-type': TYPE[path.extname(name)] || 'application/octet-stream' }); r.end(body); }
    catch { r.writeHead(404); r.end(); }
  });
  s.listen(0, '127.0.0.1', () => done({ url: `http://127.0.0.1:${s.address().port}/`, close: () => s.close() }));
});

export const launch = name => pw[name].launch(process.env.CHROMIUM && name === 'chromium' ? { executablePath: process.env.CHROMIUM } : {});

// Opens the game and collects every error the page reports.
// still: the page's own loop never starts, so nothing has moved before the test begins. Otherwise the clock of the fans, and how the rider stands, depend on how long the page was open and on the ride before
export const open = async (browser, url, { save, bot, still, ...ctx } = {}) => {
  const c = await browser.newContext(ctx), page = await c.newPage(), errors = [];
  page.on('pageerror', e => errors.push(String(e.stack || e).slice(0, 400)));
  await page.route(/fonts\.g/, r => r.abort());
  await page.addInitScript(() => { window.onGame = g => { window.G = g; }; });
  if (still) await page.addInitScript(() => { const real = window.requestAnimationFrame.bind(window); window.requestAnimationFrame = f => { const l = document.getElementById('load'); return l && l.hidden ? 0 : real(f); }; });
  if (save) await page.addInitScript(s => { if (!sessionStorage.seeded) { sessionStorage.seeded = 1; localStorage.mudbeast = s; } }, JSON.stringify(save));
  if (bot) await page.addInitScript({ path: path.join(ROOT, '../tests/bot.js') });
  await page.goto(url);
  await page.waitForFunction(() => window.G && document.getElementById('load').hidden);
  return { c, page, errors };
};
