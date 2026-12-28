// The sounds of the ride: tyres on the ground, skids, suspension, brakes, wind, landings. Explained in docs/SOUNDS.md. The engine is in sound.js; these come beside it.
// Two halves, and neither knows anything about loudspeakers. `loop` and `hit` make the sounds from sums: no recordings. `ears` listens to the physics and says how loud each of them is.
// The tables here are copied to EarsData.java by `node tools/export-data.mjs`. The code is there twice, Grit.java (makes) and Ears.java (listens): change both, then run `node tools/sounds.mjs`.
window.EARS = (() => {
const RATE = 22050; // samples a second: nothing here is higher than 7 kHz, so half of the engine's rate is enough
// In the order of GROUNDS in telemetry.js. For each ground two endless sounds: a tyre that rolls, and one that slides or spins and tears stones, earth or mud loose.
// hush: steady noise. bands: its colour, as resonances [Hz, sharpness, strength]. lump: how unevenly it flows, 0..1.
// grains: single stones, bubbles, crunches: [how many a second, lowest Hz, highest Hz, ms they ring, strength, 0 rings to 1 cracks, pitch at the end against the start (bubbles rise), 0 by chance to 1 evenly spaced].
// lid: highest Hz let through. vol: loudness.
const GROUNDS = ['hard', 'grass', 'snow', 'rock', 'scree', 'mud', 'sand', 'ice', 'bed', 'wood'];
const ROLL = {
  hard: { hush: 1, bands: [[400, 1.1, 1], [820, 1.2, .55]], lump: .25, grains: [50, 1000, 2000, 3, .5, .6, 1, 0], lid: 2300, vol: .28 },
  grass: { hush: 1, bands: [[1150, .9, 1], [2100, 1, .7]], lump: .6, grains: [16, 600, 1100, 7, .5, 1, 1, 0], lid: 3200, vol: .29 },
  snow: { hush: .25, bands: [[1500, 1.6, 1]], lump: .4, grains: [95, 1450, 2500, 8, 1.2, .3, .75, .4], lid: 3400, vol: .3 },
  rock: { hush: .3, bands: [[950, 2.5, 1], [2900, 3, .5]], lump: .2, grains: [28, 800, 1150, 12, 1.7, .1, 1, 0], lid: 4600, vol: .3 },
  scree: { hush: .3, bands: [[1500, 1, 1]], lump: .3, grains: [130, 1700, 4300, 5, 1.2, .3, 1, 0], lid: 5600, vol: .3 },
  mud: { hush: .5, bands: [[360, 1.4, 1], [760, 2, .5]], lump: .8, grains: [24, 330, 720, 26, 1.5, .1, 1.9, 0], lid: 1500, vol: .38 },
  sand: { hush: 1, bands: [[3400, .9, 1], [5000, 1, .8]], lump: .12, grains: [0, 1000, 1000, 1, 0, 0, 1, 0], lid: 6600, vol: .28 },
  ice: { hush: .5, bands: [[3300, 5, 1], [4700, 6, .7]], lump: .3, grains: [16, 2600, 4200, 14, .5, 0, 1, 0], lid: 5600, vol: .2 },
  bed: { hush: 1, bands: [[600, .8, 1], [2600, .8, 1]], lump: .7, grains: [55, 480, 1500, 18, .9, 0, 1.7, 0], lid: 5200, vol: .42 },
  wood: { hush: .5, bands: [[330, 5, 1.2], [560, 6, 1], [1050, 5, .5]], lump: .15, grains: [13, 420, 640, 24, 1.8, .15, .9, .85], lid: 2200, vol: .34 } };
const TEAR = {
  hard: { hush: 1, bands: [[600, 1, 1], [1300, 1.2, .6]], lump: .4, grains: [120, 1100, 2400, 5, 1.1, .4, 1, 0], lid: 3200, vol: .4 },
  grass: { hush: 1, bands: [[1500, 1.3, 1], [2300, 1.5, .4]], lump: .7, grains: [50, 900, 1500, 9, .9, .9, .8, 0], lid: 3100, vol: .34 },
  snow: { hush: .4, bands: [[1900, 1.6, 1]], lump: .5, grains: [130, 1500, 2800, 9, 1.2, .4, .75, 0], lid: 3800, vol: .34 },
  rock: { hush: .7, bands: [[1000, 3, 1], [2700, 3, 1]], lump: .3, grains: [70, 2300, 3300, 9, 1.3, .1, 1, 0], lid: 5200, vol: .37 },
  scree: { hush: .4, bands: [[1800, 1, 1]], lump: .5, grains: [260, 1500, 4600, 7, 1.4, .25, 1, 0], lid: 5800, vol: .42 },
  mud: { hush: .7, bands: [[520, 1.2, 1], [1100, 1.4, .7]], lump: .9, grains: [60, 380, 980, 20, 1.5, .35, 1.6, 0], lid: 2300, vol: .46 },
  sand: { hush: 1, bands: [[2300, .9, 1], [4300, 1, 1]], lump: .5, grains: [0, 1000, 1000, 1, 0, 0, 1, 0], lid: 6200, vol: .34 },
  ice: { hush: .8, bands: [[2700, 4, 1], [3900, 5, .8]], lump: .5, grains: [40, 2200, 4400, 16, .6, 0, 1, 0], lid: 5600, vol: .24 },
  bed: { hush: 1, bands: [[700, .8, 1], [3300, .8, 1.3]], lump: .8, grains: [90, 500, 1500, 16, .9, .1, 1.6, 0], lid: 6200, vol: .38 },
  wood: { hush: .9, bands: [[480, 5, 1], [980, 7, 1.1], [1960, 6, .5]], lump: .35, grains: [30, 420, 900, 16, 1, .3, .9, .5], lid: 3200, vol: .38 } };
// the other endless sounds: oil pressed through the dampers, pads on the brake discs, air past the helmet
const MORE = {
  spring: { hush: 1, bands: [[850, 1.4, 1], [1700, 1.6, .5]], lump: .3, grains: [0, 1000, 1000, 1, 0, 0, 1, 0], lid: 2600, vol: .26 },
  brake: { hush: 1, bands: [[1500, 3, .7], [2500, 4, 1]], lump: .2, grains: [44, 1900, 2700, 6, .5, .2, 1, 1], lid: 3600, vol: .2 },
  wind: { hush: 1, bands: [[520, .8, 1], [1150, .9, .5]], lump: .5, grains: [0, 1000, 1000, 1, 0, 0, 1, 0], lid: 2200, vol: .24 } };
// Sounds that happen once. len: seconds. thump: [Hz at the start, Hz at the end, ms, strength]. fade: ms in which the hush dies away. grains as above, most of them early: what flies up and falls down again
const LAND = {
  hard: { len: .42, thump: [340, 210, 50, .8], hush: 1, bands: [[480, 1.2, 1], [1200, 1.2, .5]], fade: 45, grains: [70, 1100, 2400, 4, .5, .5, 1, 0], lid: 3000 },
  grass: { len: .4, thump: [300, 180, 55, .7], hush: 1, bands: [[900, .9, 1], [1900, .9, .6]], fade: 60, grains: [20, 600, 1200, 8, .5, 1, .8, 0], lid: 2900 },
  snow: { len: .42, thump: [290, 190, 50, .5], hush: .8, bands: [[1400, 1.6, 1]], fade: 75, grains: [150, 1400, 2500, 9, 1, .3, .75, 0], lid: 3400 },
  rock: { len: .4, thump: [420, 300, 32, .7], hush: .9, bands: [[900, 2, 1], [2100, 2, .8]], fade: 26, grains: [60, 1100, 2900, 10, 1, .15, 1, 0], lid: 4800 },
  scree: { len: .55, thump: [330, 220, 40, .6], hush: .6, bands: [[1500, 1, 1]], fade: 35, grains: [190, 1600, 4300, 6, 1, .3, 1, 0], lid: 5600 },
  mud: { len: .5, thump: [360, 170, 75, .9], hush: .9, bands: [[420, 1.4, 1], [850, 1.8, .6]], fade: 80, grains: [70, 340, 850, 26, .9, .1, 1.9, 0], lid: 1900 },
  sand: { len: .42, thump: [280, 180, 50, .6], hush: 1, bands: [[1800, .7, .8], [3600, .8, .8]], fade: 85, grains: [0, 1000, 1000, 1, 0, 0, 1, 0], lid: 5200 },
  ice: { len: .42, thump: [460, 340, 30, .5], hush: .6, bands: [[2300, 3, 1], [3600, 4, .8]], fade: 28, grains: [60, 2300, 4600, 18, .7, 0, 1, 0], lid: 5600 },
  bed: { len: .6, thump: [320, 200, 50, .5], hush: 1, bands: [[900, .8, 1], [2300, .8, .9]], fade: 120, grains: [110, 480, 1600, 20, .8, 0, 1.7, 0], lid: 4800 },
  wood: { len: .42, thump: [430, 330, 60, .9], hush: .7, bands: [[330, 5, 1.2], [560, 6, 1], [1050, 5, .6]], fade: 50, grains: [12, 420, 900, 24, .8, .2, .9, 0], lid: 2600 } };
const ONCE = {
  stop: { len: .2, thump: [520, 380, 28, 1], hush: .6, bands: [[620, 5, 1], [1350, 6, .7]], fade: 16, grains: [0, 1000, 1000, 1, 0, 0, 1, 0], lid: 2800 },
  splash: { len: .8, thump: [260, 150, 40, .4], hush: 1, bands: [[950, .7, 1], [2500, .7, .9]], fade: 190, grains: [130, 480, 1800, 20, .7, 0, 1.7, 0], lid: 5200 } };

// How loudness follows the physics. Speeds in m/s. Loads count against the weight of the whole bike, so a heavy bike is not louder for being heavy
const RULES = {
  still: .3, fast: 6, // a rolling tyre is silent below `still`; at `fast` more it has 63% of its loudness
  press: .5, squash: 2.5, // load on one wheel, of the whole weight, at which `vol` holds, and where more load adds nothing. Loudness goes with the square root of the load
  low: .82, high: 1.24, race: 13, // the sound is played so much slower when nearly standing and so much faster at `race`
  free: 1.25, tear: 3, lock: .86, // a pulling tyre always slips a little: sliding counts from so many times the best slip; `tear` as `fast`; a dragged wheel sounds so much deeper than a spinning one
  bed: .4, // of the water's loudness when a tyre rolls there without standing in water
  dip: .35, quick: 1.8, // suspension: silent below `dip`, full at `quick`
  heat: .35, // brakes: work, of weight x top speed, at which they are at full loudness
  calm: 4, gale: 14, // wind: none below `calm`, `vol` at `gale`; grows with the square
  most: .5, mix: .75, ring: .25, // all endless sounds together never pass `most`; `mix` is what is played of them, so the engine stays on top, and `ring` what is left while a coin or another tone rings
  landing: .85, stopping: .5, splashing: .6, // loudness of what happens once
  up: .01, down: .025, // seconds to swell and to fade
  jump: .15, again: .4, long: .3, peak: 15, hear: .09, // a landing: both wheels free for `jump` s; the next one not before `again` s, or after a real jump of `long` s. Full loudness at a force of `peak` times the weight; it follows the force for `hear` s
  knock: .3, rest: .3, // end of the travel: heard when so much of the rubber is squeezed, once in `rest` s
  dry: .3, wet: .35 }; // a splash needs `dry` s out of the water; for `wet` s it and a landing in water count as one

// ---- making
const { noise } = window.SOUND, IDS = [...GROUNDS.map(g => 'roll ' + g), ...GROUNDS.map(g => 'tear ' + g), ...Object.keys(MORE)], HITS = [...GROUNDS.map(g => 'land ' + g), ...Object.keys(ONCE)];
const SPECS = [...GROUNDS.map(g => ROLL[g]), ...GROUNDS.map(g => TEAR[g]), ...Object.values(MORE)], ONES = [...GROUNDS.map(g => LAND[g]), ...Object.values(ONCE)];
const LONG = 2 * RATE, pass = hz => 1 - Math.exp(-2 * Math.PI * hz / RATE), fall = ms => Math.exp(-1000 / (ms * RATE));
// nearly a sine, from two parabolas: many times quicker, and to the last bit the same in both languages. p: turns
const wave = p => { const q = p - Math.floor(p) - .5; return q * (16 * Math.abs(q) - 8); };
// Grains, laid over x. round: past the end they go on at the start. crowd: 1 spreads them over all of it, more puts most of them at the start
const strew = (x, [, lo, hi, ring, loud, crack, glide, even], r, n, round, crowd) => { const len = x.length, down = fall(ring), W = Math.min(len, Math.round(ring * 5 * RATE / 1000));
  for (let k = 0; k < n; k++) { let p = (k + .5) / n + r() * .5 * (1 - even); p -= Math.floor(p); const at = Math.floor(Math.pow(p, crowd) * len), s = (r() + 1) / 2, hz = lo * Math.pow(hi / lo, (r() + 1) / 2);
    let e = loud * (.25 + .75 * s * s), up = 0, ph = 0, air = 0; for (let i = 0; i < W; i++) { const j = at + i; if (j >= len && !round) break; up += (1 - up) * .25; ph += hz * (1 + (glide - 1) * i / W) / RATE; air += (r() - air) * .5; x[j % len] += e * up * ((1 - crack) * wave(ph) + crack * 1.4 * air); e *= down; } } };
// the colour of the hush: through the resonances, in a circle if it has to close
const colour = (h, bands, run) => { const len = h.length, B = bands.length, c = [], z1 = new Float64Array(B), z2 = new Float64Array(B), y = new Float64Array(len); for (const [hz, q, v] of bands) { const w = 2 * Math.PI * hz / RATE, al = Math.sin(w) / (2 * q); c.push([v * al / (1 + al), -2 * Math.cos(w) / (1 + al), (1 - al) / (1 + al)]); }
  for (let j = -run; j < len; j++) { const i = j < 0 ? j + len : j, u = h[i]; let s = 0; for (let b = 0; b < B; b++) { const q = c[b], o = q[0] * u + z1[b]; z1[b] = z2[b] - q[1] * o; z2[b] = -q[0] * u - q[2] * o; s += o; } y[i] = s; } return y; };
const even = (y, to) => { let s = 0; for (const v of y) s += v * v; const k = to / Math.sqrt(s / y.length); for (let i = 0; i < y.length; i++) y[i] *= k; };
// soft clip, then nothing under 170 Hz, which a phone cannot play, and nothing over the lid. Back come the loudness (of what is over 300 Hz) and the peak
const finish = (x, lid, run, out) => { const len = x.length, lo = pass(170), hi = pass(lid), ear = pass(300); let a1 = 0, a2 = 0, h1 = 0, h2 = 0, q = 0, loud = 0, peak = 0; for (let j = -run; j < len; j++) { const i = j < 0 ? j + len : j; let v = x[i]; v /= Math.sqrt(1 + v * v); a1 += (v - a1) * lo; v -= a1; a2 += (v - a2) * lo; v -= a2; h1 += (v - h1) * hi; h2 += (h1 - h2) * hi; q += (h2 - q) * ear; if (j < 0) continue; loud += (h2 - q) * (h2 - q); peak = Math.max(peak, Math.abs(h2)); out[i] = h2; } return [Math.sqrt(loud / len), peak]; };

// An endless sound, two seconds long. k: its place in SPECS. All of them are made equally loud, 0.1 on average
const loop = k => { const s = SPECS[k], r = noise(k * 7919 + 4711), x = new Float64Array(LONG), hush = new Float64Array(LONG), slow = [2, 5, 11, 17].map(n => [n, r(), 1 / Math.sqrt(n)]); // slow waves that fit the loop a whole number of times
  for (let i = 0; i < LONG; i++) { let w = 0; for (const [n, ph, a] of slow) w += a * wave(n * i / LONG + ph); hush[i] = r() * Math.max(.05, 1 + s.lump * w); }
  const y = colour(hush, s.bands, 4000); even(y, .3 * s.hush); strew(x, s.grains, r, Math.round(s.grains[0] * LONG / RATE), true, 1); for (let i = 0; i < LONG; i++) x[i] = x[i] * .8 + y[i];
  const out = new Float32Array(LONG), [loud, peak] = finish(x, s.lid, 4000, out), vol = Math.min(.1 / loud, .9 / peak); for (let i = 0; i < LONG; i++) out[i] *= vol; return out; };
// A sound that happens once. k: its place in ONES. Its loudest tenth of a second is as loud in all of them
const hit = k => { const s = ONES[k], len = Math.round(s.len * RATE), r = noise(k * 7919 + 91813), x = new Float64Array(len), hush = new Float64Array(len), fade = fall(s.fade), [f0, f1, ms, loud] = s.thump, gone = fall(ms); let e = 1, u = 1, ph = 0;
  for (let i = 0; i < len; i++) hush[i] = r(); const y = colour(hush, s.bands, 0); even(y, .8 * s.hush); strew(x, s.grains, r, Math.round(s.grains[0] * s.len), false, 2.2);
  for (let i = 0; i < len; i++) { ph += (f1 + (f0 - f1) * u) / RATE; x[i] = 1.3 * (x[i] * .7 + y[i] * e + 1.6 * loud * u * wave(ph)); e *= fade; u *= gone; }
  const out = new Float32Array(len); finish(x, s.lid, 0, out); const W = Math.round(.1 * RATE), end = Math.round(.06 * RATE); let sum = 0, top = 0, peak = 0; for (let i = 0; i < len; i++) { const left = Math.min(1, (len - 1 - i) / end) * Math.min(1, i / 24); out[i] *= left; sum += out[i] * out[i] - (i >= W ? out[i - W] * out[i - W] : 0); top = Math.max(top, sum); peak = Math.max(peak, Math.abs(out[i])); }
  const vol = Math.min(.2 / Math.sqrt(top / W), .85 / peak); for (let i = 0; i < len; i++) out[i] *= vol; return out; };

// ---- listening
// Places in `in`, what the engine tells in every step. For the rear wheel; the front wheel's are WHEEL further on
const LOAD = 0, GOING = 1, SKID = 2, GROUND = 3, SLIP = 4, WET = 5, DIP = 6, DEEP = 7, BRAKE = 8, WHEEL = 9, SPEED = 18, WEIGHT = 19, TOP = 20;
// LOAD N. GOING: speed of the axle over the ground. SKID: how much faster the tyre's surface moves than that, + spins, - drags. GROUND: its place in GROUNDS. SLIP: the tyre's best slip there. WET: how deep it stands in water, 0..1.3.
// DIP: speed of the suspension. DEEP: how much of the rubber at its end is squeezed, 0..1. BRAKE: work of the brake, W. SPEED of the bike, its WEIGHT in N, its TOP speed
const ROLLS = 0, TEARS = 10, SPRING = 20, BRAKES = 21, WIND = 22, N = 23, BED = 8;
// Places in `hits`: how many there were (a new one is a new sound), and how loud the last one is, 0..1. The loudness of a landing goes on rising with the force for a moment
const LANDS = 0, WHERE = 1, HARD = 2, STOPS = 3, STOP = 4, SPLASHES = 5, SPLASH = 6;
// my: this bike's own numbers, `ears` in physics.js. Nothing is allocated after this: numbers go in and out in the same arrays
const ears = my => { const I = new Float64Array(21), level = new Float64Array(N), rate = new Float64Array(N).fill(1), want = new Float64Array(N), turn = new Float64Array(N), hits = new Float64Array(7), Q = RULES, t = new Float64Array(8), FREE = 0, SINCE = 1, PEAK = 2, OPEN = 3, KNOCK = 4, DRY = 5, SPLASHED = 6, OUT = 7;
  const vol = SPECS.map((s, k) => s.vol * (k < TEARS ? my.tyre : k < SPRING ? my.skid : k === SPRING ? my.spring : k === BRAKES ? my.brake : my.wind));
  const add = (k, v, r) => { const p = v * v; want[k] += p; turn[k] += p * r; };
  const reset = () => { t.fill(9); t[FREE] = t[PEAK] = t[OPEN] = 0; }; reset();
  // The bike has run into water, v 0..1. fell: into deep water, which ends the ride
  const splash = (v, fell) => { if (t[SPLASHED] < Q.wet || (hits[WHERE] === BED && t[SINCE] < Q.wet) || (!fell && t[DRY] < Q.dry)) return; t[SPLASHED] = 0; hits[SPLASHES]++; hits[SPLASH] = .45 + .55 * v; };
  const step = d => { const W = I[WEIGHT]; let loads = 0, on = -1, deep = 0, wet = 0; want.fill(0); turn.fill(0);
    for (let w = 0; w < 2 * WHEEL; w += WHEEL) { const load = I[w + LOAD], g = I[w + GROUND], go = I[w + GOING], slid = I[w + SKID], face = go + slid, far = Math.abs(go), in_ = I[w + WET];
      deep = Math.max(deep, I[w + DEEP]); wet = Math.max(wet, in_);
      if (in_ > 0) add(ROLLS + BED, vol[ROLLS + BED] * Math.min(1, in_ * 2) * (1 - Math.exp(-Math.max(0, far - Q.still) / Q.fast)), Q.low + (Q.high - Q.low) * Math.min(1, far / Q.race));
      if (load > 0) { if (on < 0 || load > loads) on = g; loads += load; const press = Math.sqrt(Math.min(load / W, Q.squash) / Q.press), roll = go * face > 0 ? Math.min(far, Math.abs(face)) : 0;
        if (g !== BED || in_ <= 0) add(ROLLS + g, vol[ROLLS + g] * (g === BED ? Q.bed : 1) * press * (1 - Math.exp(-Math.max(0, roll - Q.still) / Q.fast)), my.tone * (Q.low + (Q.high - Q.low) * Math.min(1, roll / Q.race)));
        const over = Math.max(0, Math.abs(slid) - Q.free * I[w + SLIP] * Math.max(far, Math.abs(face), 2)), k = 1 - Math.exp(-over / Q.tear); add(TEARS + g, vol[TEARS + g] * press * k, my.tone * (slid < 0 ? Q.lock : 1) * (Q.low + (Q.high - Q.low) * k)); }
      add(SPRING, vol[SPRING] * Math.min(1, Math.max(0, Math.abs(I[w + DIP]) - Q.dip) / Q.quick), 1);
      if (I[w + BRAKE] > 0) add(BRAKES, vol[BRAKES] * Math.min(1, Math.sqrt(I[w + BRAKE] / (W * I[TOP] * Q.heat))), Q.low + (Q.high - Q.low) * Math.min(1, far / Q.race)); }
    const blow = Math.max(0, I[SPEED] - Q.calm) / (Q.gale - Q.calm); if (blow > 0) add(WIND, vol[WIND] * Math.min(1.3, blow * blow), Q.low + (Q.high - Q.low) * Math.min(1.2, blow));
    let all = 0; for (let k = 0; k < N; k++) { const p = want[k]; if (p > 0) rate[k] = turn[k] / p; const v = Math.sqrt(p); level[k] += (v - level[k]) * Math.min(1, d / (v > level[k] ? Q.up : Q.down)); if (v === 0 && level[k] < .002) level[k] = 0; all += level[k] * level[k]; }
    if (all > Q.most * Q.most) { const cut = Q.most / Math.sqrt(all); for (let k = 0; k < N; k++) level[k] *= cut; }
    // events
    t[SINCE] += d; t[KNOCK] += d; t[SPLASHED] += d; t[DRY] = wet > 0 ? 0 : t[DRY] + d; t[OPEN] -= d;
    if (loads > 0) { if (t[FREE] >= Q.jump && (t[SINCE] >= Q.again || t[FREE] >= Q.long) && !(on === BED && t[SPLASHED] < Q.wet)) { hits[LANDS]++; hits[WHERE] = on; hits[HARD] = 0; t[SINCE] = 0; t[PEAK] = 0; t[OPEN] = Q.hear; }
      t[FREE] = 0; if (t[OPEN] > 0) { t[PEAK] = Math.max(t[PEAK], loads / W); hits[HARD] = Math.min(1, t[PEAK] / Q.peak) * my.land; } } else t[FREE] += d;
    if (deep >= Q.knock && t[OUT] > 0 && t[KNOCK] >= Q.rest) { hits[STOPS]++; hits[STOP] = 0; t[KNOCK] = 0; t[OUT] = 0; } if (deep < .05) t[OUT] = 1; if (t[KNOCK] < Q.hear) hits[STOP] = Math.max(hits[STOP], deep * my.stop); };
  return { in: I, level, rate, hits, step, splash, reset }; };
return { RATE, GROUNDS, SPECS, ONES, IDS, HITS, RULES, N, loop, hit, ears }; })();
