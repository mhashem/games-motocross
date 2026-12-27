// Five bikes as data: four 450 motocross machines and a supermoto. This file is the source for both games:
// tools/export-data.mjs copies the result to BikeArt.java. Our own bodywork and names; only the sizes and the way things are built follow the real classes.
// Units: wheelbase 400 = 1480 mm, so one unit is 3.7 mm. Origin midway between the axles, y down, bike facing right, half way down its suspension.
// Drawing steps are those of rider.js. Here a line may also be shifted (l|path|paint|width|dx|dy) and a paint may be round ("r x y radius colour colour ..").
// Colour letters: D dark, M main, L light, of the paint on the bike.
window.BIKEART = (() => {
const n1 = v => +v.toFixed(1), TAU = Math.PI * 2, C = Math.cos, S = Math.sin;
// ---- helpers that write steps
const f = (d, p) => ['f|' + d + '|' + p], l = (d, p, w, dx, dy) => ['l|' + d + '|' + p + '|' + n1(w) + (dx === undefined ? '' : '|' + n1(dx) + '|' + n1(dy))];
const pan = (d, p, a = 'rgba(255,255,255,.55)', b = 'rgba(0,0,0,.4)') => [['p', d, p, a, b].join('|')], cut = (d, ...o) => ['c|' + d, ...o.flat(), 'e'];
const tube = (d, w, a, b, c) => [...l(d, a, w), ...l(d, b, w * .66), ...l(d, c, w * .2, -w * .12, -w * .16)];
const circ = (x, y, r, back) => { const k = r * .5523, p = (...v) => v.map(n1).join(' '); return back ? `M${p(x + r, y)}C${p(x + r, y - k, x + k, y - r, x, y - r)}C${p(x - k, y - r, x - r, y - k, x - r, y)}C${p(x - r, y + k, x - k, y + r, x, y + r)}C${p(x + k, y + r, x + r, y + k, x + r, y)}Z` : `M${p(x + r, y)}C${p(x + r, y + k, x + k, y + r, x, y + r)}C${p(x - k, y + r, x - r, y + k, x - r, y)}C${p(x - r, y - k, x - k, y - r, x, y - r)}C${p(x + k, y - r, x + r, y - k, x + r, y)}Z`; };
const disc = (x, y, r, p) => f(circ(x, y, r), p), ring = (x, y, r, p, w) => l(circ(x, y, r), p, w), ball = (x, y, r, ...c) => disc(x, y, r, `r ${n1(x - r * .25)} ${n1(y - r * .3)} ${n1(r * 1.3)} ` + c.join(' '));
const bolts = (r, ...at) => [...f(at.map(([x, y]) => circ(x, y, r)).join(''), '#20232b'), ...f(at.map(([x, y]) => circ(x - .4, y - .5, r * .68)).join(''), '#b4bbc7')];
// turn (radians) and move a path written with capital M, L, C and Z only
const turn = (d, a, x, y) => { let k = 0, px = 0; return d.replace(/-?\d*\.?\d+/g, (v, i) => { if (k++ % 2 === 0) { px = +v; return '\u0001'; } const X = px * C(a) - v * S(a) + x, Y = px * S(a) + v * C(a) + y; return '\u0002' + n1(X) + ' ' + n1(Y); }).replace(/\u0001\s*\u0002/g, ''); };
const turned = (ops, a, x, y) => ops.map(o => { const q = o.split('|'); if (q[1]) q[1] = turn(q[1], a, x, y); if (q[2] && /^-?\d/.test(q[2])) { const c = q[2].split(' '), m = turn(`M${c.slice(0, 4).join(' ')}`, a, x, y).slice(1); q[2] = m + ' ' + c.slice(4).join(' '); } return q.join('|'); });
const EDGE = 'rgba(255,255,255,.55)', STEEL = ['#15171c', '#6b7280', '#dfe4ec'], BLACK = ['#08090c', '#23262e', '#6d7583'], PIPE = ['#33271f', '#a89a8c', '#fff4e6'];

// ---- wheels. R tyre, q edge of the rim, all from the tyre size; a knobbly tyre has blocks standing out
const wheel = ({ R, q, knobs, spokes = 32, rim, disc: dr, near, hub = 11, wide = 1, slick }) => { const o = [], at = (r, a) => `${n1(C(a) * r)} ${n1(S(a) * r)}`, T = slick ? R : R - 5.5;
  o.push(...f(circ(0, 0, T) + circ(0, 0, q - 1, 1), `r 0 0 ${T} #14151a #14151a #14151a ${slick ? '#1b1c22 #34363e #1f2026' : '#1a1b20 #33353d #202127'}`));
  if (!slick) { let a = '', b = '', c = ''; for (let i = 0; i < knobs; i++) { const t = i / knobs * TAU, w = TAU / knobs; a += `M${at(T - 2, t + w * .12)}L${at(R, t + w * .2)}L${at(R, t + w * .64)}L${at(T - 2, t + w * .74)}Z`; const s = t + (i % 2 ? w * .5 : 0); b += `M${at(T - 10 * wide, s + w * .1)}L${at(T - 1, s + w * .06)}L${at(T - 1, s + w * .66)}L${at(T - 9 * wide, s + w * .56)}Z`; c += `M${at(T - 1.2, s + w * .1)}L${at(T - 1.2, s + w * .6)}`; } o.push(...f(a, '#17181d'), ...f(b, '#3f424d'), ...l(c, 'rgba(255,255,255,.22)', 1.2)); }
  else o.push(...ring(0, 0, R - 2, 'rgba(0,0,0,.45)', 2.4), ...ring(0, 0, R - 9, 'rgba(255,255,255,.13)', 1.6), ...ring(0, 0, q + 9, 'rgba(255,255,255,.08)', 1.4));
  o.push(...ring(0, 0, q + 5, 'rgba(255,255,255,.08)', 1.2));
  const plate = () => { let d = ''; const m = 90, w = slick ? .4 : 1.5; for (let i = 0; i <= m; i++) d += (i ? 'L' : 'M') + at(dr + w * S(i / m * TAU * 10), i / m * TAU); const holes = []; for (let i = 0; i < 30; i++) holes.push(circ(C(i / 30 * TAU) * dr * (i % 2 ? .76 : .88), S(i / 30 * TAU) * dr * (i % 2 ? .76 : .88), dr * .035)); let arms = ''; for (let i = 0; i < 6; i++) arms += `M${at(hub * .7, i / 6 * TAU)}L${at(dr * .7, i / 6 * TAU + .32)}`; return [...f(d + 'Z' + circ(0, 0, dr * .64, 1), 'r 0 0 ' + n1(dr) + ' #59606d #59606d #7d8593 #aab2c0'), ...ring(0, 0, dr - .8, 'rgba(20,22,28,.6)', 1), ...f(holes.join(''), '#1b1d23'), ...l(arms, '#3f4551', 4), ...l(arms, '#8b93a2', 1.6)]; };
  if (!near) o.push(...plate());
  let a = '', b = ''; for (let i = 0; i < spokes; i++) { const t = i / spokes * TAU, u = t + (i % 4 < 2 ? 1 : -1) * .85; a += `M${at(q - 4, t)}L${at(hub * .85, u)}`; b += circ(C(t) * (q - 6), S(t) * (q - 6), 1.2); }
  o.push(...l(a, 'rgba(15,17,22,.55)', 2.2), ...l(a, '#d3d8e1', 1), ...f(b, '#b9c0cc'));
  o.push(...ring(0, 0, q - 2.5, rim[0], 6.4), ...ring(0, 0, q - 2, rim[1], 3.8), ...ring(0, 0, q - .8, rim[2], 1), ...ring(0, 0, q - 6, 'rgba(0,0,0,.5)', 1));
  if (near) o.push(...plate()); o.push(...ball(0, 0, hub, '#d5dae3', '#7b828f', '#2d313a'), ...ring(0, 0, hub * .72, 'rgba(0,0,0,.35)', 1.2), ...disc(0, 0, 4.6, '#1b1d23'), ...disc(-.6, -.6, 2.6, '#c5cbd6')); return o; };
// the wheel with teeth: r where the chain runs
const cog = (r, teeth, col, open) => { let d = ''; for (let i = 0; i < teeth; i++) { const t = i / teeth * TAU, w = TAU / teeth; for (const [k, x] of [[0, -1.8], [.3, -1.8], [.45, 2.2], [.6, 2.2], [.8, -1.8]]) d += (d ? 'L' : 'M') + `${n1(C(t + w * k) * (r + x))} ${n1(S(t + w * k) * (r + x))}`; } let h = '', arm = ''; if (open) for (let i = 0; i < 6; i++) h += circ(C(i / 6 * TAU) * r * .62, S(i / 6 * TAU) * r * .62, r * .2, 1); return [...f(d + 'Z' + h, col), ...ring(0, 0, r - 4, 'rgba(255,255,255,.4)', 1), ...(open ? [] : [...disc(r * .4, 0, r * .16, '#14161b'), ...disc(-r * .4, 0, r * .16, '#14161b')])]; };

// ---- the fork: the tube is fixed to the frame, the shiny leg slides in it. The line of the fork: 26.6 degrees
const FX = 193, SL = -.4478, SC = -.8942, at = (t, side = 0) => [FX + SL * t - SC * side, SC * t + SL * side], on = (t, side) => at(t, side).map(n1).join(' '), along = (t0, t1, w0, w1 = w0, s = 0) => `M${on(t0, s - w0)}L${on(t1, s - w1)}L${on(t1, s + w1)}L${on(t0, s + w0)}Z`, across = (t, w, ...c) => `${on(t, -w)} ${on(t, w)} ${c.join(' ')}`;
const upper = ([a, b, c], collar) => [...f(along(95, 238, 9.5, 8.4), across(150, 9.5, a, b, c, b, a)), ...f(along(150, 178, 10.4), across(150, 10.4, a, b, c, b, a)), ...f(along(93, 104, 10.8), across(98, 10.8, '#0d0e12', collar, '#0d0e12')), ...l(`M${on(106, -7)}L${on(232, -6)}`, 'rgba(0,0,0,.25)', 1.6)];
const clamps = col => [...tube(`M${on(188, 11)}L${on(188, -17)}`, 11, ...col), ...tube(`M${on(228, 10)}L${on(228, -19)}`, 10, ...col), ...bolts(2, at(188, 3), at(228, 2))];
const slider = big => [...f(`M${on(26, -20)}L${on(8, -24)}L${on(-8, -18)}L${on(-4, -8)}L${on(22, -8)}Z`, '180 -20 170 10 #7b828f #343944 #16181d'), ...l(`M${on(18, -19)}L${on(0, -19)}`, '#c9a13a', big ? 4 : 2.6), ...f(along(12, 150, 6.6), across(80, 6.6, '#6f7785', '#eef1f6', '#ffffff', '#b9c0cc', '#59606d')), ...f(along(-4, 24, 9), across(10, 9, '#343944', '#aab2c0', '#4d5462')), ...disc(200, 0, 8.4, '#20232b'), ...disc(200, 0, 5.6, '#aeb5c2'), ...disc(200, 0, 2.4, '#30343e')];
const guard = (c0, c1, c2, extra = []) => [...pan(`M${on(92, 1)}L${on(90, 12)}L${on(40, 13)}L${on(14, 10)}L${on(4, 2)}L${on(12, -7)}L${on(52, -4)}Z`, across(50, 12, c2, c1, c0)), ...extra];
// ---- the swingarm, turning about (px, py)
const arm = (px, py, { c = ['#f4f6fa', '#b4bbc7', '#6b7280'], h = 13, fin = 1, guide = '#15171c' }) => { const k = -py / (px + 200), y = x => py - (px - x) * -k; return [
  ...f('M-190 16L-150 8L-140 14L-146 32L-164 42L-178 36Z', guide), ...l('M-172 28L-152 22', 'rgba(255,255,255,.25)', 2),
  ...pan(`M-216 -7L-204 -11L-172 ${n1(y(-172) - h * .62)}L${px - 22} ${n1(py - h - 5)}L${px + 4} ${n1(py - h)}L${px + 13} ${py}L${px + 4} ${n1(py + h)}L${px - 26} ${n1(py + h + 3)}L-172 ${n1(y(-172) + h * .7)}L-200 11L-216 9Z`, `0 ${n1(py - h)} 0 12 ${c.join(' ')}`),
  ...(fin ? l(`M-168 ${n1(y(-168))}L${px - 34} ${n1(py + 1)}`, 'rgba(20,24,32,.25)', h * .55) : []), ...l(`M-168 ${n1(y(-168) - h * .4)}L${px - 26} ${n1(py - h * .75)}`, 'rgba(255,255,255,.6)', 1.6),
  // axle block, brake caliper
  ...f('M-218 -6L-186 -6L-186 6L-218 6Z', '#3b404b'), ...f('M-176 -20L-160 -30L-150 -22L-156 -8L-172 -4Z', '-176 -28 -152 -4 #8b93a2 #343944 #16181d'), ...l('M-170 -18L-158 -22', '#c9a13a', 2.4), ...bolts(6.5, [-200, 0]), ...bolts(7, [px, py]), ...bolts(2, [-212, 0], [-190, 0])]; };

// ---- engine: cases with a round cover, water pump, cylinder and head that may lean
const engine = ({ lean = .08, cover = STEEL, cases = ['#c3cad6', '#868e9c', '#3b404b'], cam = '#20232b', mark = [], fins = 0 }) => { const o = [];
  const top = [...f('M-22 4L22 4L20 -36L-19 -36Z', `-22 0 22 0 ${cases[1]} ${cases[0]} ${cases[1]} ${cases[2]}`), ...l('M-20 -8L21 -8M-20 -16L21 -16M-19 -24L20 -24', 'rgba(0,0,0,.35)', 1.8), ...f('M-24 -34L24 -34L25 -54L-23 -54Z', `0 -54 0 -34 ${cases[0]} ${cases[1]} ${cases[2]}`), ...pan('M-23 -52L25 -52L21 -66L-17 -66Z', `0 -66 0 -52 ${cam} #14161b`, 'rgba(255,255,255,.35)'), ...bolts(2, [-14, -44], [15, -44], [-10, -59], [13, -59]), ...(fins ? l([0, 1, 2, 3, 4].map(i => `M-25 ${-1 - i * 7}L26 ${-1 - i * 7}`).join(''), cases[2], 3) : [])];
  o.push(...turned(top, lean, 12, -72));
  o.push(...pan('M-54 -56L-34 -76L36 -80L52 -62L56 -30L42 -6L-32 -2L-50 -16Z', `0 -80 0 0 ${cases.join(' ')}`), ...l('M40 -72L36 -10M-40 -66L-46 -20', 'rgba(0,0,0,.25)', 2), ...f('M34 -66L49 -58L52 -44L38 -48Z', cases[2]), ...l('M38 -60L47 -55M39 -54L49 -49', cases[0], 1.8), ...l('M-30 -73L34 -76', 'rgba(255,255,255,.55)', 1.8), ...l('M-46 -20L-32 -8L40 -11', 'rgba(0,0,0,.35)', 2), ...bolts(1.8, [-48, -52], [48, -28], [40, -14], [8, -9], [-26, -9], [30, -72], [-26, -69]));
  o.push(...f('M-46 -46C-46 -72 -6 -82 10 -62L24 -50C40 -46 38 -20 22 -20L-8 -14C-34 -10 -46 -26 -46 -46Z', 'rgba(0,0,0,.35)'), ...f('M-44 -48C-44 -72 -6 -80 9 -62L24 -50C37 -44 36 -22 22 -22L-8 -16C-32 -12 -44 -28 -44 -48Z', `-40 -76 20 -14 ${cases[0]} ${cases[1]}`));
  o.push(...ball(-18, -46, 23, cover[2], cover[1], cover[0]), ...ring(-18, -46, 17.5, 'rgba(0,0,0,.28)', 1.4), ...l('M-37 -53C-34 -64 -22 -69 -11 -66', 'rgba(255,255,255,.5)', 1.8), ...bolts(1.9, ...[0, 1, 2, 3, 4, 5].map(i => [-18 + C(i * 1.047 + .4) * 20.6, -46 + S(i * 1.047 + .4) * 20.6])));
  o.push(...ball(24, -36, 9.5, cover[2], cover[1], cover[0]), ...bolts(1.6, [30, -42], [18, -29], [31, -30]), ...l('M30 -40C46 -44 48 -62 46 -84', '#14161b', 5.5), ...l('M31 -42C44 -46 46 -62 45 -82', 'rgba(255,255,255,.2)', 1.4));
  o.push(...mark); return o; };
const pipe = (d, w = 11.5) => tube(d, w, ...PIPE);
// silencer from its front end to its mouth, half widths w0 and w1
const silencer = (x0, y0, x1, y1, w0, w1, c = ['#f4f6fa', '#b9c0cc', '#5b6271'], cap = '#23262e') => { const L = Math.hypot(x1 - x0, y1 - y0), a = Math.atan2(y1 - y0, x1 - x0); return turned([...pan(`M0 ${-w0 * .5}L14 ${-w0}L${n1(L - 12)} ${-w1}L${n1(L - 12)} ${w1}L14 ${w0}L0 ${w0 * .5}Z`, `0 ${w1} 0 ${-w1} ${c.join(' ')}`), ...f(`M${n1(L - 14)} ${-w1}L${n1(L - 2)} ${-w1 * .72}L${n1(L + 2)} ${w1 * .3}L${n1(L - 14)} ${w1}Z`, cap), ...disc(L - 4, 0, w1 * .36, '#050608'), ...l(`M18 ${-w0}L18 ${w0}M${n1(L - 18)} ${-w1}L${n1(L - 18)} ${w1}`, 'rgba(0,0,0,.3)', 2)], a, x0, y0); };
// mudguard on the fork, high enough for the tyre when the fork is all the way in
const mud = (...o) => turned(o.flat(), 0, 0, -6);
const bars = (x = 0) => [...tube(`M${88 + x} -210L${84 + x} -230`, 9, ...BLACK), ...tube(`M${85 + x} -231L${74 + x} -240L${64 + x} -240`, 6.5, '#101217', '#5b6271', '#c3cad6'), ...l(`M${66 + x} -240L${42 + x} -236`, '#0d0e12', 10.5), ...l(`M${64 + x} -242L${46 + x} -239`, '#4b515e', 2.4), ...l(`M${78 + x} -237L${70 + x} -231L${50 + x} -228`, '#c9d0db', 2.4), ...f(`M${72 + x} -250L${84 + x} -250L${85 + x} -242L${73 + x} -242Z`, '#23262e')];
const peg = (x, y) => [...l(`M${x + 16} ${y - 18}L${x + 4} ${y - 2}`, '#30343e', 7), ...tube(`M${x - 11} ${y}L${x + 10} ${y}`, 6.5, '#0f1116', '#6b7280', '#dfe4ec'), ...l(`M${x - 9} ${y - 3.6}L${x - 7} ${y - 3.6}M${x - 3} ${y - 3.6}L${x - 1} ${y - 3.6}M${x + 3} ${y - 3.6}L${x + 5} ${y - 3.6}M${x + 8} ${y - 3.6}L${x + 9} ${y - 3.6}`, '#c3cad6', 2), ...l(`M${x + 18} ${y - 4}L${x + 48} ${y - 1}`, '#3b404b', 4), ...l(`M${x + 44} ${y - 2}L${x + 54} ${y - 3}`, '#aeb5c2', 4)];
// aluminium frame: one wide beam each side, from the steering head round behind the cylinder to the swingarm
const beam = (d, c = ['#ffffff', '#c9ced8', '#8b93a2']) => [...pan(d, `-60 -180 -20 -20 ${c.join(' ')}`, 'rgba(255,255,255,.9)', 'rgba(0,0,0,.35)')];
const cradle = (d, c) => tube(d, 10, ...c), radiator = d => [...f(d, '40 0 90 0 #0d0f13 #3b404b #15171c')];
const SEAT = '0 -186 0 -134 #4a4f5b #1d2027 #0b0c10', ALU = ['#4d5462', '#b9c0cc', '#ffffff'], GOLD = ['#6b4a10', '#c08d2c', '#ffe9a8'], SILVER = ['#59606d', '#c3cad6', '#ffffff'], BLK = ['#050608', '#23262e', '#6d7583'];

// ---- 1. red: beam frame, upright cylinder, one long silencer high on the right, gold fork, split shroud
const red = [
  ...tube('M-46 -128L-196 -160', 8, ...ALU), ...tube('M-62 -72L-176 -146', 7, ...ALU), ...f('M-108 -146L-40 -142L-44 -92L-66 -72L-92 -92Z', '#1b1d23'),
  ...cradle('M78 -160L62 -78L46 -8L-46 -3L-62 -24', ALU), ...radiator('M44 -148L84 -160L72 -86L42 -84Z'), ...engine({ cover: ['#08090c', '#23262e', '#7b828f'], cam: 'D', mark: l('M-30 -40L-20 -58M-23 -36L-11 -56M-15 -34L-5 -50', 'rgba(255,255,255,.2)', 3.4) }),
  ...f('M-30 -132L26 -140L20 -108L-24 -104Z', '#1b1d23'), ...l('M-14 -108L-2 -122L12 -126', '#30343e', 9),
  ...pipe('M30 -122C62 -126 68 -100 48 -92C30 -86 -10 -92 -44 -92L-92 -102'), ...silencer(-88, -101, -184, -132, 11, 15.5), ...f('M-10 -99L26 -95L24 -85L-10 -87Z', '#c3cad6'), ...l('M-4 -94L18 -91', '#3b404b', 2.6),
  ...beam('M98 -196L58 -176C20 -156 -22 -138 -48 -106C-64 -84 -76 -52 -78 -18L-62 -6L-46 -12C-48 -44 -40 -74 -22 -94C-4 -112 44 -130 92 -166Z'), ...l('M70 -170C28 -150 -18 -128 -42 -96C-54 -78 -62 -54 -64 -34', 'rgba(0,0,0,.14)', 5),
  ...peg(-72, -4), ...bolts(6, [-62, -28]),
  // tail, number plate, seat, shroud
  ...pan('M-120 -152L-184 -170L-288 -184C-262 -190 -214 -186 -170 -180L-96 -164Z', '0 -190 0 -150 L M M D'),
  ...pan('M-170 -166L-92 -152L-62 -118L-74 -84L-112 -90L-156 -118Z', '-160 -170 -70 -90 #ffffff #eef1f6 #b9c0cc'), ...f('M-108 -140L-76 -132L-82 -126L-108 -132ZM-104 -126L-80 -120L-86 -114L-104 -119Z', '#23262e'), ...bolts(2.6, [-154, -156], [-84, -94]),
  ...pan('M-190 -172C-150 -178 -112 -164 -64 -156C-20 -152 18 -166 60 -184L78 -182L66 -166L10 -146L-56 -138L-128 -152L-184 -164Z', SEAT, 'rgba(255,255,255,.3)'), ...l('M-180 -168C-136 -166 -100 -154 -56 -149C-14 -147 24 -160 58 -174', 'M', 3),
  ...disc(74, -188, 6.5, '#14161b'), ...disc(74, -190, 4.6, '#8b93a2'),
  ...pan('M-60 -144L8 -152L66 -180L92 -176L110 -158L96 -128L40 -134L-20 -118L-52 -124Z', '0 -180 20 -120 L M M D'), ...cut('M-60 -144L8 -152L66 -180L92 -176L110 -158L96 -128L40 -134L-20 -118L-52 -124Z', f('M-20 -150L-4 -152L-22 -112L-40 -112ZM8 -152L20 -158L2 -112L-12 -112ZM32 -164L40 -168L22 -112L12 -112Z', '#ffffff'), f('M60 -190L120 -176L120 -150L70 -158L44 -148Z', 'rgba(255,255,255,.18)')),
  ...pan('M44 -132L100 -126L84 -92L66 -72L54 -80L58 -106Z', '40 -130 90 -80 M M D'), ...f('M66 -118L88 -116L74 -92L68 -92Z', '#14161c'), ...bolts(2.6, [98, -152], [-44, -132], [64, -84]),
  // mudguard, fork, front plate, handlebar
  ...mud(pan('M112 -176C140 -190 180 -192 208 -178C232 -164 246 -146 260 -126C236 -142 214 -154 192 -164C168 -172 140 -172 118 -164Z', '0 -192 0 -130 L M M D'), l('M136 -180C168 -186 196 -180 220 -160', 'rgba(255,255,255,.5)', 2.4)),
  ...upper(GOLD, '#8b93a2'), ...clamps(BLACK), ...bars(), ...pan('M96 -236L108 -238L124 -206L128 -174L114 -170L106 -196Z', '96 -230 126 -170 #ffffff #eef1f6 #b9c0cc'), ...f('M108 -214L116 -212L122 -184L116 -184Z', 'M')];

// ---- 2. green: slimmer beam with a window, low long silencer, black stepped seat, bodywork in one sweep from shroud to tail
const green = [
  ...tube('M-46 -124L-190 -156', 8, ...ALU), ...tube('M-64 -66L-170 -140', 7, ...ALU), ...f('M-104 -140L-44 -132L-52 -78L-78 -66L-90 -88Z', '#1b1d23'),
  ...cradle('M80 -158L66 -80L50 -9L-44 -3L-64 -22', ALU), ...radiator('M50 -146L88 -158L76 -88L46 -86Z'), ...engine({ cover: ['#6b7280', '#aeb5c2', '#ffffff'], cam: '#3b404b', lean: .03, mark: [...pan('M-32 -46L-25 -58L-11 -58L-4 -46L-11 -34L-25 -34Z', '-32 -58 -4 -34 #eef1f6 #9aa2b1 #6b7280'), ...f('M-46 -20L-34 -8L-10 -4L10 -6L6 -12L-20 -16L-36 -24Z', '#4d5462')] }),
  ...f('M-28 -130L22 -138L18 -106L-20 -104Z', '#1b1d23'), ...l('M34 -100C46 -92 52 -112 60 -120', '#14161b', 7),
  ...pipe('M32 -118C66 -120 74 -94 54 -84C36 -78 2 -86 -30 -86L-84 -92', 11), ...silencer(-80, -91, -196, -126, 10, 17, ['#ffffff', '#c9ced8', '#6d7583'], '#8b93a2'), ...f('M-196 -136L-184 -146L-168 -140L-176 -110L-190 -108Z', 'rgba(255,255,255,.25)'),
  ...beam('M100 -190L66 -170L10 -146C-26 -132 -52 -104 -64 -70L-80 -22L-64 -4L-46 -10L-44 -50C-40 -76 -20 -100 6 -114L64 -142L96 -164Z', ['#eef1f6', '#b4bbc7', '#737b89']), ...f('M-52 -62C-46 -82 -34 -98 -16 -110L-10 -104C-28 -92 -38 -76 -44 -58Z', '#1b1d23'), ...l('M-66 -44L-50 -38', 'rgba(0,0,0,.25)', 3),
  ...peg(-70, -3), ...bolts(6, [-62, -28]),
  ...pan('M-130 -158L-196 -170L-292 -178C-268 -188 -220 -186 -176 -182L-104 -168Z', '0 -188 0 -156 L M M D'),
  ...pan('M-200 -172L-120 -160L-58 -138L10 -146L70 -178L96 -174L108 -152L92 -118L70 -86L58 -80L60 -104L38 -122L-6 -122L-46 -108L-70 -78L-96 -84L-140 -120L-176 -146Z', '0 -180 0 -80 L M M D'),
  ...cut('M-200 -172L-120 -160L-58 -138L10 -146L70 -178L96 -174L108 -152L92 -118L70 -86L58 -80L60 -104L38 -122L-6 -122L-46 -108L-70 -78L-96 -84L-140 -120L-176 -146Z', f('M-158 -154L-104 -144L-72 -122L-84 -92L-104 -96L-138 -124Z', '#14161c'), l('M34 -156L84 -126M46 -164L94 -136M58 -172L104 -146', '#14161c', 5), f('M-220 -176L-120 -164L-58 -142L10 -150L70 -182L70 -172L12 -140L-58 -132L-124 -154L-220 -166Z', 'rgba(255,255,255,.3)')),
  ...l('M-126 -130L-100 -112M-116 -136L-94 -120', 'M', 3.4), ...bolts(2.6, [-184, -164], [-78, -88], [-30, -130], [98, -150], [64, -88]),
  ...pan('M-196 -178C-172 -186 -140 -182 -112 -172C-92 -160 -72 -156 -44 -156C-8 -158 32 -172 66 -188L82 -184L64 -172L10 -150L-58 -142L-126 -162L-190 -170Z', SEAT, 'rgba(255,255,255,.3)'), ...l('M-116 -170L-108 -158M-60 -155L-58 -143M-10 -158L-4 -148', 'rgba(255,255,255,.18)', 2),
  ...disc(78, -190, 6.5, '#14161b'), ...disc(78, -192, 4.6, '#c9a13a'),
  ...mud(pan('M112 -172L132 -184C164 -194 196 -190 220 -170L262 -132L226 -150C206 -162 184 -168 160 -168L118 -162Z', '0 -192 0 -132 L M M D'), f('M150 -184L190 -180L214 -164L186 -170L152 -174Z', 'D')),
  ...upper(GOLD, '#23262e'), ...clamps(STEEL), ...bars(), ...pan('M94 -240L110 -244L126 -216L136 -176L122 -166L110 -190Z', '96 -236 130 -170 L M M D'), ...f('M108 -222L116 -220L126 -188L120 -184Z', '#ffffff')];

// ---- 3. orange: black steel tubes, silver fork, a big round header and a short fat silencer, ribbed seat
const orange = [
  ...tube('M-44 -126L-198 -164', 8, ...BLACK), ...tube('M-62 -60L-160 -140', 8, ...BLACK), ...f('M-100 -142L-50 -136L-54 -96L-84 -86Z', '#14161b'),
  ...radiator('M46 -150L86 -162L76 -92L46 -90Z'), ...engine({ cover: ['#6b7280', '#c3cad6', '#ffffff'], cases: ['#9aa2b1', '#5b6271', '#23262e'], cam: '#4b515e', lean: .02, mark: [...ball(-16, -44, 26, '#f4f6fa', '#aeb5c2', '#59606d'), ...ring(-16, -44, 21, 'rgba(0,0,0,.3)', 1.6), ...l('M-30 -52L-14 -62M-34 -42L-4 -60M-28 -34L2 -52M-18 -28L4 -41', 'rgba(20,24,32,.3)', 3), ...bolts(2, [-38, -56], [-38, -32], [-16, -20], [6, -32], [6, -56], [-16, -68])] }),
  ...f('M-28 -132L20 -140L16 -108L-20 -104Z', '#23262e'), ...l('M-22 -96L-6 -118', '#14161b', 10),
  ...tube('M92 -180L10 -138L-34 -112L-62 -30L-52 -4L46 -5L62 -74L90 -166', 11, ...BLACK), ...tube('M-34 -112L-44 -130M20 -142L56 -106', 8, ...BLACK), ...f('M-78 -40L-52 -50L-44 -8L-58 6L-76 -4Z', '-80 0 -44 0 #15171c #3b404b #15171c'), ...bolts(2.4, [-54, -40], [-52, -2], [-68, 0]),
  ...pipe('M28 -120C60 -138 88 -110 78 -78C72 -58 54 -60 56 -80C54 -104 20 -104 -10 -96L-56 -82L-88 -94', 12.5), ...silencer(-84, -95, -170, -134, 13, 20, ['#eef1f6', '#a3abb9', '#4d5462'], '#c3cad6'),
  ...peg(-70, -3), ...bolts(6, [-62, -28]),
  ...pan('M-120 -156L-196 -174L-284 -196C-258 -196 -210 -188 -168 -178L-96 -166Z', '0 -196 0 -156 #ffffff #eef1f6 #aab2c0'), ...l('M-250 -188L-190 -176', 'M', 4),
  ...pan('M-168 -170L-96 -154L-54 -138L-50 -112L-66 -76L-84 -86L-116 -124Z', '-160 -160 -60 -80 #ffffff #f4f6fa #b4bbc7'), ...f('M-146 -158L-110 -148L-92 -128L-112 -132ZM-104 -148L-78 -140L-68 -120L-84 -124Z', 'M'), ...bolts(2.6, [-68, -84], [-112, -128]),
  ...pan('M-194 -180L-176 -186C-140 -184 -106 -168 -62 -160C-22 -158 24 -170 64 -192L74 -186L56 -170L6 -148L-56 -140L-120 -156L-190 -172Z', SEAT, 'rgba(255,255,255,.3)'), ...l([-164, -144, -124, -104, -84, -64, -44, -24, -4, 16, 36].map((x, i) => `M${x} ${[-178, -174, -168, -163, -158, -155, -154, -155, -158, -163, -171][i]}L${x + 5} ${[-170, -166, -160, -153, -147, -144, -143, -145, -149, -154, -160][i]}`).join(''), 'rgba(255,255,255,.22)', 1.8),
  ...disc(78, -188, 6.5, '#14161b'), ...disc(78, -190, 4.6, '#8b93a2'),
  ...pan('M-50 -138L10 -148L68 -182L90 -178L112 -142L96 -132L58 -138L2 -126L-46 -122Z', '0 -180 10 -124 L M M D'), ...cut('M-50 -138L10 -148L68 -182L90 -178L112 -142L96 -132L58 -138L2 -126L-46 -122Z', f('M-60 -134L18 -146L8 -136L58 -148L46 -138L120 -138L120 -128L30 -126L42 -136L-10 -124L-2 -134L-60 -122Z', '#ffffff')),
  ...pan('M52 -136L104 -130L92 -98L76 -72L56 -76L62 -108Z', '50 -130 96 -80 M M D'), ...l('M72 -122L68 -84M84 -120L76 -88', 'rgba(0,0,0,.35)', 3), ...bolts(2.6, [100, -142], [62, -80], [-36, -132]),
  ...mud(pan('M112 -170L126 -184C160 -188 198 -188 222 -174L266 -136L228 -152L190 -166L150 -168L118 -160Z', '0 -188 0 -136 L M M D'), l('M140 -178L196 -178L230 -160', '#ffffff', 3)),
  ...upper(SILVER, 'M'), ...clamps(['#7a3206', 'M', 'L']), ...f(along(112, 142, 5), '#23262e'), ...bars(), ...pan('M98 -238L108 -240L126 -204L130 -176L116 -168L106 -200Z', '96 -230 126 -170 #ffffff #eef1f6 #b9c0cc'), ...f('M112 -216L118 -204L114 -202L122 -184L112 -198L116 -200Z', 'M')];

// ---- 4. blue: cylinder leaning back with the air intake in front, the pipe wraps round behind it, a stub of a silencer close to the middle
const blue = [
  ...tube('M-46 -128L-194 -160', 8, ...ALU), ...tube('M-60 -70L-150 -136', 7, ...ALU),
  ...cradle('M80 -160L70 -84L52 -9L-44 -3L-62 -22', ['#30343e', '#7b828f', '#c3cad6']), ...engine({ cover: ['#4d5462', '#9aa2b1', '#e6e9ef'], cases: ['#aab2c0', '#6b7280', '#30343e'], cam: 'M', lean: -.3, mark: [...ring(-18, -46, 12, 'rgba(0,0,0,.4)', 2.4), ...ball(-18, -46, 10, '#ffffff', '#aab2c0', '#4d5462'), ...f('M8 -70L34 -70L40 -56L20 -52Z', '#4d5462'), ...l('M14 -66L32 -66M18 -60L35 -60', '#c3cad6', 2.2)] }),
  // intake: throttle body in front of the head, running up to the air box under the tank
  ...l('M16 -118L40 -134L48 -156', '#14161b', 17), ...l('M18 -120L38 -134', '#4b515e', 5), ...l('M22 -112L30 -124', '#8b93a2', 3), ...radiator('M54 -140L92 -156L84 -92L58 -90Z'),
  ...pipe('M-22 -122C-52 -128 -56 -100 -30 -92C0 -84 30 -94 28 -80C24 -66 -30 -80 -56 -84L-82 -94', 11), ...f('M-12 -92L16 -90L15 -79L-12 -82Z', '#dfe4ec'), ...l('M-8 -87L10 -85', '#3b404b', 2.4), ...silencer(-76, -92, -146, -134, 14, 18, ['#dfe4ec', '#9aa2b1', '#434955'], '#4d5462'),
  ...beam('M100 -194L74 -176L34 -160C4 -148 -26 -124 -42 -98C-58 -78 -78 -56 -82 -26L-68 -4L-44 -8L-46 -36C-44 -56 -26 -74 -14 -92C0 -114 32 -132 60 -142L96 -166Z', ['#dfe4ec', '#a3abb9', '#6b7280']), ...l('M-36 -92L-20 -82', 'rgba(0,0,0,.3)', 2.4), ...bolts(2.6, [-30, -92], [-64, -48]),
  ...peg(-70, -3), ...bolts(6, [-62, -28]),
  ...pan('M-122 -150L-186 -168L-290 -190C-262 -194 -212 -188 -166 -178L-92 -162Z', '0 -192 0 -150 L M M D'),
  ...pan('M-182 -168L-104 -156L-66 -138L-72 -122L-112 -112L-146 -124Z', '-160 -170 -80 -110 #ffffff #eef1f6 #b4bbc7'), ...f('M-104 -154L-50 -140L-56 -100L-70 -90L-84 -106L-74 -124Z', '#1b1d23'), ...f('M-150 -128C-142 -140 -132 -148 -116 -148C-122 -140 -120 -130 -112 -122L-132 -120Z', 'M'), ...bolts(2.6, [-164, -160], [-82, -118]),
  ...pan('M-186 -174C-150 -180 -120 -168 -80 -160C-36 -154 10 -162 44 -182L56 -176L30 -156L-20 -144L-70 -144L-130 -156L-182 -166Z', SEAT, 'rgba(255,255,255,.3)'), ...l('M-176 -172C-140 -174 -110 -162 -76 -156', 'M', 4),
  // tank cover with the air slots, then the shroud with gills
  ...pan('M-56 -142L-14 -150L36 -180L70 -192L92 -184L108 -156L60 -146L0 -136L-50 -130Z', '0 -192 10 -132 L M M D'), ...l('M52 -180L74 -184M50 -173L78 -177M50 -166L82 -170', '#14161c', 3.4),
  ...pan('M20 -142L108 -156L104 -128L86 -96L64 -92L44 -120Z', '30 -150 90 -90 M M D'), ...l('M52 -130C60 -124 62 -114 60 -106M66 -134C74 -126 76 -114 73 -104M80 -138C88 -130 90 -118 87 -108', '#ffffff', 4), ...f('M44 -120L64 -92L86 -96L78 -78L62 -76L50 -96Z', '#1b1d23'), ...bolts(2.6, [98, -146], [-40, -136], [30, -138]),
  ...mud(pan('M112 -166L120 -180C152 -198 196 -192 224 -166L256 -122C240 -138 218 -150 196 -160C170 -170 142 -168 118 -158Z', '0 -194 0 -124 L M M D'), l('M190 -180L198 -168M202 -176L210 -162M214 -168L222 -154', 'rgba(255,255,255,.75)', 3)),
  ...upper(GOLD, '#dfe4ec'), ...clamps(BLACK), ...bars(), ...pan('M96 -234L112 -238L130 -200L128 -172L112 -168L108 -196Z', '96 -230 126 -170 #ffffff #eef1f6 #b9c0cc'), ...l('M112 -212C118 -204 120 -194 118 -184', 'M', 4)];

// ---- 5. supermoto: lattice of steel tubes, big single, black fork, lamp mask, tail with plate holder and indicators
const moto = [
  ...tube('M-40 -124L-206 -170', 9, ...BLACK), ...tube('M-58 -52L-176 -150', 9, ...BLACK), ...f('M-110 -150L-44 -138L-54 -70L-78 -60L-96 -92Z', '#14161b'),
  ...l('M-204 -168L-272 -166L-296 -128', '#14161b', 6), ...f('M-307 -136L-293 -140L-286 -100L-300 -96Z', '#c3cad6'), ...l('M-306 -134L-299 -98', '#4d5462', 2.4), ...l('M-250 -166L-246 -148', '#14161b', 4), ...f('M-256 -152L-238 -150L-240 -140L-254 -142Z', '#ffa31a'), ...f('M-254 -150L-244 -149L-246 -146L-253 -147Z', '#ffe0a0'),
  ...radiator('M46 -150L88 -160L80 -92L48 -90Z'), ...engine({ cover: ['#08090c', '#2c303a', '#8b93a2'], cases: ['#8b93a2', '#4d5462', '#1b1d23'], cam: '#30343e', lean: .06, fins: 1 }), ...ring(-18, -46, 13, 'M', 2.4),
  ...pipe('M30 -120C70 -126 74 -92 50 -82C28 -74 -14 -84 -46 -82L-88 -100', 13), ...silencer(-82, -98, -196, -146, 14, 19, ['#8b93a2', '#4d5462', '#1b1d23'], '#c3cad6'), ...f('M-168 -152L-122 -132L-114 -112L-124 -106L-172 -126Z', '#dfe4ec'), ...f('M-160 -142L-130 -129L-126 -118L-162 -133Z', 'M'),
  // the lattice: two long tubes and the ones between them
  ...tube('M94 -182L30 -152L-40 -122L-60 -34', 9.5, 'D', 'M', 'L'), ...tube('M88 -150L36 -108L-24 -84L-58 -34L-50 -10', 9.5, 'D', 'M', 'L'), ...tube('M58 -166L58 -126M30 -152L36 -108M30 -152L-4 -92M-40 -122L-22 -84', 7.5, 'D', 'M', 'L'),
  ...f('M-78 -44L-54 -52L-44 -12L-54 2L-74 -6Z', '-80 0 -44 0 #15171c #434955 #15171c'), ...pan('M-46 -6L-10 -10L30 -12L46 -22L58 -44L64 -36L56 -6L40 4L-40 5Z', '0 -44 0 5 #434955 #23262e #0b0c10', 'rgba(255,255,255,.3)'), ...peg(-66, -4), ...bolts(6, [-62, -28]),
  ...pan('M-150 -160L-214 -177L-268 -174C-244 -188 -204 -188 -162 -177L-110 -164Z', '0 -192 0 -160 #5b6271 #23262e #0b0c10'), ...f('M-264 -178L-244 -184L-242 -176L-260 -172Z', '#ff352b'),
  ...pan('M-176 -168L-96 -156L-40 -142L-46 -112L-80 -104L-124 -128Z', '0 -170 0 -104 #434955 #23262e #0f1014', 'rgba(255,255,255,.3)'), ...l('M-150 -156L-96 -144L-66 -128', 'M', 3.6),
  ...pan('M-206 -174C-176 -183 -140 -178 -108 -168C-76 -160 -30 -157 8 -165C30 -172 46 -184 62 -190L74 -184L54 -166L4 -146L-60 -143L-130 -155L-200 -166Z', SEAT, 'rgba(255,255,255,.3)'), ...l('M-196 -171C-150 -172 -110 -160 -66 -153C-24 -150 16 -157 52 -178', 'rgba(255,255,255,.18)', 2),
  ...disc(76, -190, 7, '#14161b'), ...disc(76, -192, 5, '#8b93a2'),
  ...pan('M-46 -146L6 -152L64 -182L94 -178L116 -142L88 -124L52 -98L28 -112L-4 -130L-42 -128Z', '0 -182 20 -100 #6d7583 #2c303a #14161b #08090c', 'rgba(255,255,255,.4)'), ...cut('M-46 -146L6 -152L64 -182L94 -178L116 -142L88 -124L52 -98L28 -112L-4 -130L-42 -128Z', f('M10 -136L112 -160L120 -146L64 -128L48 -112Z', 'M'), f('M10 -140L112 -164L112 -160L10 -136Z', '#ffffff')), ...bolts(2.6, [102, -146], [-32, -138], [50, -106]),
  ...pan('M114 -168L130 -178C160 -184 196 -178 216 -160L240 -134L206 -152L168 -162L120 -156Z', '0 -182 0 -134 L M M D'),
  ...upper(['#0b0c10', '#30343e', '#7b828f'], 'M'), ...clamps(['#5d2604', 'M', 'L']), ...bars(),
  ...pan('M94 -232L112 -240L132 -222L148 -186L138 -166L118 -168L106 -196Z', '96 -236 140 -170 #ffffff #eef1f6 #aab2c0'), ...f('M116 -214L130 -210L142 -186L134 -176L120 -182Z', '#0d0f14'), ...f('M120 -208L129 -205L138 -187L132 -181L123 -186Z', '120 -208 138 -182 #ffffff #bfe6f5 #7fb6cc'), ...f('M94 -232L112 -240L124 -228L104 -222Z', 'M'),
  ...l('M112 -176L128 -168', '#14161b', 4), ...f('M122 -174L138 -170L135 -161L121 -164Z', '#ffa31a'), ...f('M124 -172L134 -169L133 -166L124 -168Z', '#ffe0a0')];

const MX = (x = {}) => ({ front: { R: 94, q: 72, knobs: 44, spokes: 36, disc: 35, rim: ['#07080a', '#23262e', '#5b6271'], ...x }, rear: { R: 90, q: 64.5, knobs: 34, spokes: 32, disc: 29, near: 1, hub: 13, wide: 1.35, rim: ['#07080a', '#23262e', '#5b6271'], ...x } });
const BOX = { body: [-312, -256, 584, 272], arm: [-224, -56, 180, 104], leg: [110, -140, 104, 160], guard: [130, -100, 80, 110], front: [-96, -96, 192, 192], rear: [-96, -96, 192, 192], cog: [-40, -40, 80, 80], pin: [-14, -14, 28, 28] };
// ---- the machines. rig: pivot of the swingarm; shock low and high end, half width; link on the frame; chain: front sprocket, radius of the rear and the front one
const make = (id, n, body, wheels, { big, armLook, guards, gear = '#aab2c0', coil, chain, rig, ...o }) => { const [px, py] = [-62, -28]; return { id, n, L: 80, ...o, coil, chain, rf: wheels.front.R / 5, rr: wheels.rear.R / 5, rig: [px, py, -84, -34, -70, -134, 9.5, -50, -4, -42, -40, 35, 9.5, ...(rig || [])],
  parts: { body, arm: arm(px, py, armLook), leg: slider(big), guard: guards, front: wheel(wheels.front), rear: wheel(wheels.rear), cog: cog(35, 48, gear, 1), pin: cog(9.5, 13, '#8b93a2') } }; };
const mx = { L: 80, r: 18.4, sound: 'moto450', pose: { hip: [-19, -37.6], foot: [-14, -2], hand: [10.6, -47.8], stand: 1.7 } };
const BIKES = [
  make('red', 'جمر', red, MX(), { ...mx, acc: 650, max: 650, grip: .99, pal: ['#7d0b10', '#e0202a', '#ff8d86'], suit: ['#e0202a', '#7d0b10', '#14161c', '#f4f6fa', '#23262e', '#f4f6fa', '#ffb52e'], coil: '#e0202a', chain: '#d8b04a', armLook: {}, guards: guard('L', 'M', 'D') }),
  make('green', 'ديب', green, MX({ rim: ['#0b0c10', '#30343e', '#8b93a2'] }), { ...mx, acc: 630, max: 640, grip: 1, pal: ['#1c6b12', '#46c225', '#b9f58f'], suit: ['#46c225', '#1c6b12', '#f4f6fa', '#23262e', '#14161c', '#2c303a', '#ffd21f'], coil: '#46c225', chain: '#c3cad6', gear: '#8b93a2', armLook: { h: 14, c: ['#ffffff', '#c3cad6', '#7b828f'] }, guards: guard('#6d7583', '#23262e', '#08090c') }),
  make('orange', 'رعد', orange, MX({ rim: ['#050608', '#1b1d23', '#6d7583'] }), { ...mx, acc: 645, max: 645, grip: .99, pal: ['#a83c00', '#ff6a0a', '#ffc08a'], suit: ['#ff6a0a', '#a83c00', '#f4f6fa', '#f4f6fa', '#1b1d23', '#eef1f6', '#5fc0ea'], coil: '#f4f6fa', chain: '#d8b04a', gear: '#ff6a0a', armLook: { h: 12, c: ['#ffffff', '#dfe4ec', '#8b93a2'], fin: 0 }, guards: guard('#ffffff', '#eef1f6', '#aab2c0', l(`M${on(70, 6)}L${on(28, 6)}`, 'M', 4)) }),
  make('blue', 'قرش', blue, MX({ rim: ['D', 'M', 'L'] }), { ...mx, acc: 635, max: 635, grip: 1, pal: ['#0a1f7d', '#1f49dd', '#8fb4ff'], suit: ['#1f49dd', '#0a1f7d', '#4fd0ff', '#f4f6fa', '#1b1d2c', '#f4f6fa', '#ff8a2a'], coil: '#ffd21f', chain: '#aab2c0', armLook: { h: 13, c: ['#c9ced8', '#8b93a2', '#4d5462'] }, guards: guard('#ffffff', '#eef1f6', '#9aa2b1', l(`M${on(60, 4)}L${on(56, 10)}M${on(50, 4)}L${on(46, 10)}M${on(40, 3)}L${on(36, 9)}`, 'M', 2.6)) }),
  make('moto', 'شرار', moto, { front: { R: 81, q: 58.5, slick: 1, spokes: 36, disc: 43, rim: ['D', 'M', 'L'], hub: 12 }, rear: { R: 84.5, q: 58.5, slick: 1, spokes: 32, disc: 31, near: 1, hub: 13, rim: ['D', 'M', 'L'] } }, { ...mx, r: 16.5, sound: 'supermoto690', acc: 620, max: 690, grip: .96, pose: { hip: [-19.5, -38.4], foot: [-13.2, -2], hand: [10.6, -47.8], stand: 1.4 }, pal: ['#a83c00', '#ff6a0a', '#ffc08a'], suit: ['#23262e', '#0b0c10', '#ff6a0a', '#23262e', '#14161c', '#23262e', '#ff8a2a'], coil: '#f4f6fa', chain: '#aab2c0', big: 1, armLook: { h: 16, c: ['#f4f6fa', '#b9c0cc', '#6d7583'] }, guards: guard('#6d7583', '#30343e', '#0b0c10') })];
return { ORDER: 'DML', BOX, BIKES }; })();
