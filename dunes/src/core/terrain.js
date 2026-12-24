// Dune courses as a height list. Pure and deterministic: no DOM, no physics library.
// The same map, mode and seed always give the same course, which a multiplayer race needs.
(function (G) {
const D = G.DUNES = G.DUNES || {};

const DX = 0.5; // metres between height samples
const lerp = (a, b, t) => a + (b - a) * t;
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const rad = d => d * Math.PI / 180;

// Small fast seeded random generator (mulberry32).
D.rng = seed => () => {
  seed |= 0; seed = seed + 0x6D2B79F5 | 0;
  let t = Math.imul(seed ^ seed >>> 15, 1 | seed);
  t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t;
  return ((t ^ t >>> 14) >>> 0) / 4294967296;
};

// Length that gives a cosine-shaped slope of height H a steepest angle of `deg`.
const runFor = (H, deg) => Math.max(4, Math.abs(H) * Math.PI / (2 * Math.tan(rad(deg))));

// mode: 'level' (fixed length, finish flag) or 'endless' (grows as you drive, harder with distance)
D.makeCourse = (map, mode = 'level') => {
  const R = D.rng(map.seed * 7919 + (mode === 'endless' ? 101 : 0));
  const rr = (a, b) => lerp(a, b, R());
  const c = {
    dx: DX, h: [], coins: [], cps: [], dunes: [], finishX: Infinity,
    endless: mode === 'endless', map, base: 0, done: false,
  };
  const x = () => (c.h.length - 1) * DX;
  const ripple = X => 0.05 * Math.sin(X * 2.3) + 0.035 * Math.sin(X * 3.9 + 1.7);
  const push = y => c.h.push(y + ripple(c.h.length * DX));
  const flat = len => { const n = Math.round(len / DX); for (let i = 0; i < n; i++) push(c.base); };
  const curve = (from, to, len) => { // cosine curve from one height to another
    const n = Math.max(2, Math.round(len / DX));
    for (let i = 1; i <= n; i++) push(from + (to - from) * (1 - Math.cos(Math.PI * i / n)) / 2);
  };
  const coinRow = (x0, x1, lift, n, big) => {
    for (let i = 0; i < n; i++) {
      const X = lerp(x0, x1, n === 1 ? 0.5 : i / (n - 1));
      c.coins.push({ x: X, y: c.heightAt(X) + lift, v: big && i === (n >> 1) ? 5 : 1 });
    }
  };
  c.heightAt = X => {
    const i = clamp(X / DX, 0, c.h.length - 1.001), i0 = Math.floor(i), f = i - i0;
    return c.h[i0] * (1 - f) + c.h[i0 + 1] * f;
  };
  c.slopeAt = X => (c.heightAt(X + 0.5) - c.heightAt(X - 0.5));

  // One dune: firm gap, long windward climb, rounded crest, steep slip face down.
  const dune = d => {
    const gap = rr(map.gap[0], map.gap[1]) * lerp(1, 0.75, Math.min(1, d));
    const gx0 = x();
    flat(gap);
    const gapMid = (gx0 + x()) / 2;
    const H = rr(lerp(map.h[0], map.h[1], d * 0.6), lerp(map.h[0], map.h[1], Math.min(1, d + 0.25))) * (d > 1 ? 1 + (d - 1) * 0.5 : 1);
    const up = rr(lerp(map.slope[0], map.slope[1], d * 0.7), lerp(map.slope[0], map.slope[1], Math.min(1, d + 0.2))) + (d > 1 ? (d - 1) * 6 : 0);
    const steep = Math.min(48, rr(map.lee[0], map.lee[1]));
    const b0 = c.base, top = b0 + H, x0 = x();
    curve(b0, top, runFor(H, up));
    const crestX = x();
    const plateau = rr(1, 4); for (let i = 0; i < plateau / DX; i++) push(top);
    const next = b0 + rr(-0.35, 0.55) * H * 0.35;
    curve(top, next, runFor(top - next, steep));
    c.base = next;
    c.dunes.push({ x0, crestX, top, h: H, slope: up, gapMid });
    // coins up the upper windward slope, and a row in the air past the crest for the brave
    if (R() < 0.85) coinRow(lerp(x0, crestX, 0.45), crestX - 1, 1.1, 5, R() < 0.3);
    if (R() < 0.45) coinRow(crestX + 4, crestX + 4 + H * 0.5, Math.min(4, H * 0.25), 3, false);
    return gapMid;
  };

  const finale = f => {
    flat(rr(map.gap[0], map.gap[1]));
    c.cps.push(x() - 4);
    const b0 = c.base, top = b0 + f.h, x0 = x();
    // a slightly uneven giant climb: steepest near the top, like the real thing
    const n = Math.round(runFor(f.h, f.slope) / DX);
    for (let i = 1; i <= n; i++) {
      const t = i / n, s = (1 - Math.cos(Math.PI * t)) / 2;
      push(b0 + f.h * (s * 0.85 + t * t * 0.15) + Math.sin(t * 9) * 0.4 * Math.sin(Math.PI * t));
    }
    const crestX = x();
    c.dunes.push({ x0, crestX, top, h: f.h, slope: f.slope, gapMid: x0 - 4, finale: true });
    coinRow(lerp(x0, crestX, 0.5), crestX - 2, 1.1, 7, true);
    c.base = top;
    flat(10); c.finishX = x(); flat(40);
  };

  flat(36); // starting pad
  c.cps.push(6);

  if (c.endless) {
    let n = 0;
    c.ensure = toX => {
      while (x() < toX) {
        const d = Math.min(1.5, x() / 1600);
        const mid = dune(d);
        if (++n % 3 === 0) c.cps.push(mid);
      }
    };
    c.ensure(400);
  } else {
    for (let i = 0; i < map.dunes; i++) {
      const mid = dune(map.dunes > 1 ? i / (map.dunes - 1) : 0);
      if (i > 0 && i % map.cpEvery === 0) c.cps.push(mid);
    }
    if (map.finale) finale(map.finale);
    else { flat(14); c.finishX = x(); flat(40); }
    c.ensure = () => {};
  }
  c.cps.sort((a, b) => a - b);
  c.length = () => x();
  return c;
};
})(typeof window !== 'undefined' ? window : globalThis);
