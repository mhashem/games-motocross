// Engine sounds, made from sums: no recordings. Knows nothing about loudspeakers, so tests and index.html share it.
// The same rules and numbers are in native/core/src/mudbeast/Motor.java: change both, then run `node tools/sounds.mjs`.
//
// A loop is about a second of firings at one steady engine speed (rpm). Each firing is a pressure pulse plus a burst of noise. They pass
// through an exhaust pipe (an echo) and fixed resonances (`bands`), then a soft clip. Each bike has 7 loops from idle to top rpm, on the gas and off it;
// the two nearest rpms are mixed, so the pitch follows the engine while the resonances, which belong to the metal, stay where they are.
window.SOUND = (() => {
const RATE = 44100, LAYERS = 7;
// idle, top: rpm. gears: share of the bike's top speed at which each gear reaches top rpm; none = belt drive (CVT). slip: share of top rpm while the clutch slips.
// rise: seconds to rev up freely. bands: resonances as [Hz, sharpness, strength]. pipe: [echo ms, strength]. pulse: [rise ms, fall ms]. burst: noise per firing [strength, fall ms].
// hiss: steady noise of chain, valves and air. drive: soft clip on the gas, off it. lid: highest Hz let through on the gas, off it. vol: loudness on the gas, off it.
const KINDS = {
  moto450: { idle: 1700, top: 11000, gears: [.24, .37, .52, .72, 1.04], slip: .5, rise: .13, bands: [[310, 2, .9], [620, 2.8, 1], [1150, 3, 1], [1950, 3, .6], [3100, 2.5, .25]], pipe: [1.5, .5], pulse: [.12, 1.1], burst: [.5, 3.2], hiss: .03, drive: [1.4, .6], lid: [5000, 3000], vol: [1, .5], pops: 7 },
  scrambler: { idle: 1350, top: 8200, gears: [.26, .4, .57, .78, 1.06], slip: .42, rise: .2, bands: [[240, 2.2, 1.3], [430, 2.8, 1.1], [800, 2.8, 1], [1400, 2.4, .6], [2400, 2, .25]], pipe: [2.1, .5], pulse: [.25, 2], burst: [.35, 5], hiss: .012, drive: [1.1, .55], lid: [3800, 2100], vol: [.95, .5], pops: 5 },
  scooter: { idle: 1500, top: 8500, gears: [], slip: .5, rise: .3, bands: [[260, 2, 1.2], [480, 2.4, .7], [900, 2.2, .55], [1900, 2, .28]], pipe: [2, .3], pulse: [.35, 1.9], burst: [.28, 5], hiss: .03, drive: [.7, .45], lid: [3000, 1900], vol: [.62, .36], pops: 0 },
  supermoto690: { idle: 1500, top: 9000, gears: [.21, .32, .44, .59, .78, 1.05], slip: .45, rise: .15, bands: [[260, 2.2, 1.2], [520, 3, 1.15], [950, 3, 1.15], [1600, 3, .95], [2600, 2.4, .4]], pipe: [1.9, .55], pulse: [.16, 1.5], burst: [.45, 4], hiss: .016, drive: [1.6, .7], lid: [4400, 2600], vol: [1, .52], pops: 9 },
  utility675: { idle: 1300, top: 6900, gears: [.46, .69, 1.03], slip: .42, rise: .19, bands: [[310, 2.8, 1.35], [490, 2.9, 1.25], [820, 2.9, 1.15], [1350, 2.6, .75], [2200, 2.2, .28]], pipe: [2.3, .5], pulse: [.22, 1.7], burst: [.42, 5], hiss: .012, drive: [1.25, .6], lid: [3500, 2100], vol: [.92, .5], pops: 3 } };

// xorshift: the same whole numbers in JavaScript and Java. Gives -1..1.
const noise = seed => { let s = seed | 0; return () => { s ^= s << 13; s ^= s >>> 17; s ^= s << 5; return (s >>> 0) / 2147483648 - 1; }; };
const seedOf = (k, on, x) => (k + 1) * 7919 + on * 104729 + x * 1299709 + 12345;
const step = m => Math.pow(m.top * 1.02 / m.idle, 1 / (LAYERS - 1)), rpmAt = (m, k) => m.idle * Math.pow(step(m), k);
// a four-stroke cylinder fires every second turn. A power of two, so one count of firings places every loop.
const firings = (m, k) => { const hz = rpmAt(m, k) / 120; let n = 8; while (n / hz < .6) n *= 2; return n; };

const loop = (m, k, on) => {
  const n = firings(m, k), len = Math.round(n * RATE * 120 / rpmAt(m, k)), x = new Float64Array(len), when = noise(seedOf(k, 0, 1)), r = noise(seedOf(k, on, 2)), g = on ? 0 : 1;
  const ms = t => Math.exp(-1000 / (t * RATE)), up = ms(m.pulse[0]), down = ms(m.pulse[1] * (on ? 1 : .8)), fade = ms(m.burst[1]), W = Math.min(len, Math.round(RATE * .03)), nb = m.burst[0] * (on ? 1 : .8), spread = on ? .2 : .34;
  let air = 0; const puff = () => air += (r() - air) * .3; // the hush of gas, not the hiss of a radio
  for (let i = 0; i < len; i++) x[i] = m.hiss * puff();
  for (let f = 0; f < n; f++) { const at = Math.round((f + .5 + .025 * when()) * len / n), a = 1 + spread * when(); let u = 1, d = 1, b = 1; for (let i = 0; i < W; i++) { x[(at + i) % len] += a * (d - u + nb * b * puff()); u *= up; d *= down; b *= fade; } }
  // what leaves a pipe is the change of the flow (u below), which is why an engine barks.
  // Everything runs in a circle: a run-up over the end of the loop first, so the end flows into the start
  const run = Math.min(len, 9000), y = new Float64Array(len), D = Math.round(m.pipe[0] * RATE / 1000), echo = new Float64Array(D), B = m.bands.length, c = [], z1 = new Float64Array(B), z2 = new Float64Array(B); let e = 0, dull = 0, was = 0, sum = 0;
  for (const [hz, q, v] of m.bands) { const w = 2 * Math.PI * hz / RATE, al = Math.sin(w) / (2 * q); c.push([v * al / (1 + al), -2 * Math.cos(w) / (1 + al), (1 - al) / (1 + al)]); }
  for (let j = -run; j < len; j++) { const i = j < 0 ? j + len : j; dull += (echo[e] - dull) * .16; const p = x[i] - m.pipe[1] * dull; echo[e] = p; if (++e === D) e = 0; const u = p - .93 * was; was = p; let s = u * .06; for (let b = 0; b < B; b++) { const q = c[b], o = q[0] * u + z1[b]; z1[b] = z2[b] - q[1] * o; z2[b] = -q[0] * u - q[2] * o; s += o; } if (j >= 0) { y[i] = s; sum += s * s; } }
  // soft clip, then take away what a phone cannot play and what a silencer takes, then set the loudness of what is left
  const push = m.drive[g] / Math.sqrt(sum / len), lo = 1 - Math.exp(-2 * Math.PI * 130 / RATE), hi = 1 - Math.exp(-2 * Math.PI * m.lid[g] / RATE), ear = 1 - Math.exp(-2 * Math.PI * 250 / RATE), out = new Float32Array(len); let a1 = 0, a2 = 0, h1 = 0, h2 = 0, q = 0, loud = 0, peak = 0;
  for (let j = -run; j < len; j++) { const i = j < 0 ? j + len : j; let v = y[i] * push; v /= Math.sqrt(1 + v * v); a1 += (v - a1) * lo; v -= a1; a2 += (v - a2) * lo; v -= a2; h1 += (v - h1) * hi; h2 += (h1 - h2) * hi; if (j < 0) { q += (h2 - q) * ear; continue; } q += (h2 - q) * ear; loud += (h2 - q) * (h2 - q); if (Math.abs(h2) > peak) peak = Math.abs(h2); out[i] = h2; }
  const vol = Math.min(.115 / Math.sqrt(loud / len), .92 / peak); for (let i = 0; i < len; i++) out[i] *= vol;
  return out;
};

// What the engine is doing. go() is called once a frame with the speed over the road and of the driven wheel (0..1 of the bike's top speed). The game's wheel jumps between
// standing and full spin many times a second, so the road picks the gear and a spinning wheel only lifts the rpm a little; afterwards read rpm, load (0..1) and vol.
// The physics (engine.js) runs it and takes the bike's pull from the same rpm, so what you hear is what you feel. gears: the bike's own, from physics.js.
const motor = (m, gears = m.gears) => { const top = m.top, r = noise(777), last = gears.length - 1; let wait = 0, cut = 0, limit = 0, popT = 0, had = false, drift = 0, road = 0;
  const o = { rpm: m.idle, load: 0, vol: m.vol[1] * .7, gear: 0, pop: 0, shift: false, go: (dt, v, w, gas, ground, skid) => { o.pop = 0; let left = Math.min(dt, .1); while (left > 1e-9) { const d = Math.min(left, 1 / 120); left -= d; one(d, v, w, gas, ground, skid); } } };
  const one = (d, now, wheel, gas, ground, skid) => { const free = !ground || skid; wait -= d; cut -= d; limit -= d; popT -= d; let want, tau; road += (Math.min(1.05, now) - road) * Math.min(1, d / .06); const w = road + (gas ? .12 * Math.max(0, Math.min(1.05, wheel) - road) : 0);
    if (free) { want = gas ? top * 1.25 : m.idle; tau = gas ? m.rise * 1.6 : .32; }
    else if (last < 0) { want = gas ? top * (m.slip + .34 * Math.min(1, w * 2.2) + .1 * w) : Math.max(m.idle, top * .66 * w); tau = gas ? m.rise : .3; }
    else { if (gas && wait <= 0 && o.gear < last && road > .93 * gears[o.gear]) { o.gear++; cut = .085; wait = .3; } while (o.gear > 0 && road < .42 * gears[o.gear - 1]) o.gear--;
      want = top * Math.min(1, w / gears[o.gear]); if (gas && o.gear === 0) want = Math.max(want, top * m.slip); want = Math.max(want, m.idle); tau = cut > 0 ? .035 : want > o.rpm ? .07 : .1; }
    if (o.rpm > top) { limit = .05; o.rpm = top; } if (limit > 0) { want = m.idle; tau = .55; }
    drift += (r() * .012 - drift) * d * 6; o.rpm += (want * (1 + drift) - o.rpm) * Math.min(1, d / tau); if (o.rpm < m.idle * .97) o.rpm = m.idle * .97;
    if (had && !gas && o.rpm > top * .55) popT = 1.2; had = gas; if (gas) popT = 0; if (popT > 0 && o.rpm > top * .35 && (r() + 1) / 2 < d * m.pops) { o.pop = .5 + .25 * (r() + 1); popT -= .05; }
    o.shift = cut > 0; const pull = gas && cut <= 0 && limit <= 0, v = o.rpm / top; o.load += ((pull ? 1 : 0) - o.load) * Math.min(1, d / (gas ? .012 : .04)); o.vol = (m.vol[1] + (m.vol[0] - m.vol[1]) * o.load) * (.66 + .34 * v); };
  return o; };
// where an rpm lies between the loops: 2.3 is loop 2 with 30% of loop 3
const place = (m, rpm) => Math.max(0, Math.min(LAYERS - 1, Math.log(rpm / m.idle) / Math.log(step(m))));
return { RATE, LAYERS, KINDS, rpmAt, firings, loop, motor, place, noise };
})();
