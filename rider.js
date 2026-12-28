// The rider: a figure of jointed parts, each drawn once into a small picture, and the poses that move them.
// PARTS is the drawing. tools/export-data.mjs copies it to RiderArt.java; the poses live twice, here and in Rider.java.
// Part units are 1/5 of a game unit. Limbs hang down from their first joint at (0, 0); the rider faces right.
window.RIDER = (() => {
// f|path|paint  l|path|paint|width  c|path (cut out, until e)  e  p|path|paint|light edge|dark edge (a raised plate)
// paint: one colour, or a gradient "x0 y0 x1 y1 colour colour ..". A colour is #hex, rgba() or a letter of the suit,
// M main, D dark, A accent, S shell, T trousers, B boots, G goggle lens, with +30 for 30% lighter or -30 for darker.
const PARTS = {
  head: { box: [-54, -66, 142, 118], ops: [
    // shell and chin bar in one shape, then the graphics inside it
    'f|M-45 -5C-47 -35 -25 -52 3 -52C24 -52 38 -42 43 -26L46 -8L58 9C62 18 60 29 51 35L25 43C8 47 -10 44 -20 37C-34 30 -44 15 -45 -5Z|0 -52 0 45 S+40 S S-12 S-42',
    'c|M-45 -5C-47 -35 -25 -52 3 -52C24 -52 38 -42 43 -26L46 -8L58 9C62 18 60 29 51 35L25 43C8 47 -10 44 -20 37C-34 30 -44 15 -45 -5Z',
    'f|M50 -20C36 -40 14 -44 -8 -40C-26 -36 -38 -26 -48 -8L-52 -60H50Z|-40 -50 40 -30 M M+25 M',
    'f|M-48 -8C-38 -26 -26 -36 -8 -40C4 -42 16 -42 26 -38C6 -38 -10 -32 -22 -22C-32 -14 -38 -4 -44 8Z|A',
    'f|M-50 10L-26 8C-14 10 -8 18 2 20L38 22L62 18L56 44L-20 50Z|0 10 0 44 M+10 M D',
    'f|M-30 20C-18 18 -10 26 2 28L34 30L30 36L2 36C-12 36 -20 30 -30 20Z|A',
    'l|M-30 -33C-16 -45 4 -48 20 -43|rgba(255,255,255,.55)|5', 'l|M-43 8C-36 26 -20 38 4 42L26 40L50 33|rgba(0,0,0,.35)|7', 'e',
    'f|M-26 -34L-10 -41L-12 -35L-24 -29Z|#14161c', 'f|M-36 12L-26 14L-22 22L-31 20Z|#14161c',
    // eye port, goggles, strap
    'f|M44 -24L16 -28C6 -26 1 -16 3 -3C5 8 12 14 22 14L57 11L47 -6Z|#0d0f14',
    'l|M10 -10L-43 -9|#14161c|15', 'l|M8 -10L-43 -9|A|10.5', 'l|M8 -13.5L-42 -12.5|rgba(255,255,255,.45)|2', 'f|M-28 -17H-20V-2H-28Z|#20242c',
    'p|M14 -25L43 -23C50 -14 51 0 47 8L24 10C11 7 7 -6 9 -16C10 -21 11 -24 14 -25Z|0 -25 0 10 #4b515e #20242c|rgba(255,255,255,.5)|rgba(0,0,0,.5)',
    'f|M20 -19L41 -18C46 -11 46 -2 43 4L27 5C17 3 14 -4 15 -11C16 -15 17 -18 20 -19Z|14 -18 46 4 G+45 G G-45', 'f|M22 -16L31 -15.5L24 2C18 0 16 -5 17 -10Z|rgba(255,255,255,.6)', 'f|M35 -15L38 -15L31 3L28 3Z|rgba(255,255,255,.4)',
    // chin bar vents
    'f|M40 17L55 14L55 19L41 22Z|#14161c', 'f|M39 26L55 22L52 28L39 31Z|#14161c', 'l|M12 12L36 14L57 10|rgba(255,255,255,.65)|2.4',
    // peak: dark underside, bright top
    'f|M22 -34L44 -42C56 -47 70 -48 84 -45L82 -50L20 -52Z|D-45', 'p|M-8 -48C4 -58 22 -63 42 -62C58 -61 74 -56 85 -49L84 -45C66 -51 50 -48 36 -40L26 -35C16 -42 4 -46 -8 -48Z|0 -62 0 -36 M+35 M M-20|rgba(255,255,255,.7)|rgba(0,0,0,.4)', 'l|M14 -53C32 -57 52 -56 68 -52|A|4', 'f|M4 -53L12 -50L10 -44L2 -47Z|#20242c'] },
  body: { box: [-54, -156, 108, 200], ops: [
    // jersey, trousers' waist, then chest and back plates
    'f|M-27 8C-34 -14 -28 -42 -33 -74C-38 -106 -32 -134 -14 -144L12 -147C28 -138 37 -114 37 -90C37 -62 29 -40 30 -14L28 10Z|-36 0 38 0 M-10 M+22 M D',
    'l|M-20 -40C-8 -30 8 -30 24 -38M-22 -26C-8 -18 10 -18 25 -26|rgba(0,0,0,.28)|3', 'f|M-10 -128L8 -128L6 -60L16 -22L2 -20L-8 -58Z|A',
    'p|M-30 -16C-10 -8 12 -9 31 -16L34 10C30 32 4 40 -16 36C-36 32 -46 10 -30 -16Z|-40 0 32 0 T-10 T+14 T T-30|rgba(255,255,255,.35)|rgba(0,0,0,.4)', 'l|M-29 -11C-10 -5 12 -6 30 -12|#14161c|6',
    'l|M-34 -70L36 -66|#20242c|9', 'f|M-6 -74H8V-61H-6Z|#8b93a2',
    'p|M10 -146C32 -138 45 -118 45 -92C45 -72 39 -56 33 -44L14 -50C18 -78 16 -104 4 -124Z|6 -146 46 -60 S+30 S S-22|rgba(255,255,255,.85)|rgba(0,0,0,.4)',
    'f|M20 -116L39 -110L41 -102L20 -108Z|#20242c', 'f|M20 -98L42 -92L42 -84L20 -90Z|#20242c', 'f|M19 -80L41 -74L39 -66L18 -72Z|M',
    'p|M-10 -147C-34 -140 -47 -112 -44 -78L-37 -42L-18 -48C-22 -82 -20 -108 -4 -128Z|-46 0 -6 0 S-28 S S+20|rgba(255,255,255,.8)|rgba(0,0,0,.4)', 'l|M-38 -112L-20 -106M-40 -92L-22 -88M-39 -72L-21 -70|#20242c|4',
    'l|M-14 -141C-4 -148 6 -148 16 -141|#20242c|12', 'l|M-12 -143C-4 -148 4 -149 12 -145|#4b515e|4'] },
  arm: { box: [-32, -32, 64, 134], far: 1, ops: [
    'f|M-23 -4C-23 -26 22 -26 23 -2C25 24 20 48 20 70C8 78 -10 78 -20 70C-20 48 -25 24 -23 -4Z|-24 0 24 0 M+15 M M-8 D',
    'l|M-18 63C-8 70 8 70 18 63|A|7', 'l|M-8 34C-4 46 -2 50 6 56|rgba(0,0,0,.25)|3',
    'p|M-27 4C-29 -30 26 -31 27 4C25 24 14 34 0 36C-14 34 -25 24 -27 4Z|-26 -24 26 30 S+40 S S-28|rgba(255,255,255,.9)|rgba(0,0,0,.4)', 'l|M-15 6C-8 16 8 16 15 6|#20242c|4', 'l|M-13 -8C-6 0 6 0 13 -8|M|5'] },
  fore: { box: [-28, -26, 56, 138], far: 1, ops: [
    'f|M-15 -6C-13 -20 13 -20 15 -6L13 40L10 72H-10L-13 40Z|-15 0 15 0 #4b515e #20242c #0d0f13',
    'p|M-19 2C-20 -23 18 -23 19 2C19 14 14 22 10 26H-10C-15 22 -19 14 -19 2Z|0 -20 0 24 S+30 S S-30|rgba(255,255,255,.85)|rgba(0,0,0,.4)', 'l|M-8 2C-3 8 3 8 8 2|#20242c|3.5',
    'p|M-13 28H14L10 60H-9Z|-13 0 13 0 S-10 S S-30|rgba(255,255,255,.6)|rgba(0,0,0,.4)', 'l|M-13 37L13 37|M|6',
    'f|M-12 60H12C21 68 24 82 19 96C12 106 -8 107 -16 98C-21 84 -19 70 -12 60Z|-18 60 18 104 M+20 M D', 'l|M-11 63H11|#14161c|7',
    'l|M-14 80L5 77M-15 88L5 86M-12 96L5 95|rgba(0,0,0,.45)|3', 'l|M9 74C14 80 15 88 12 95|A|6'] },
  thigh: { box: [-38, -36, 76, 178], far: 1, ops: [
    'f|M-31 -4C-32 -34 30 -34 34 -2C36 32 29 70 26 98L25 122C15 136 -14 136 -23 122L-25 96C-29 64 -33 30 -31 -4Z|-32 0 34 0 T-25 T T+18 T-10',
    'c|M-31 -4C-32 -34 30 -34 34 -2C36 32 29 70 26 98L25 122C15 136 -14 136 -23 122L-25 96C-29 64 -33 30 -31 -4Z',
    'f|M-12 -40L22 -40L30 30L20 96L2 74L-6 20Z|0 -30 0 90 M+15 M D', 'f|M-20 -40L-12 -40L-5 20L4 76L20 98L14 108L-6 82L-14 24Z|A', 'l|M24 4L10 16M26 78L8 88M-28 60L-8 70|rgba(0,0,0,.28)|3.5', 'e'] },
  shin: { box: [-36, -34, 74, 172], far: 1, ops: [
    'f|M-24 -4C-24 -30 24 -30 27 -4C29 14 25 26 22 40L-21 40C-22 24 -25 14 -24 -4Z|-24 0 26 0 T-25 T T+10',
    // boot shaft with a shin plate and three buckles
    'f|M-25 32C-10 26 12 26 27 30C30 54 25 84 22 106L23 128C14 134 -12 134 -20 128L-20 106C-26 82 -31 58 -25 32Z|-28 0 28 0 B-30 B B+30 B-12', 'f|M9 28L27 30C30 54 25 84 22 108L11 106C16 80 15 54 9 28Z|M', 'l|M-24 35C-10 29 12 29 26 33|#20242c|8',
    'l|M-26 54L14 52M-24 76L15 74M-20 98L14 96|#20242c|7', 'f|M2 47H13V58H2ZM3 69H14V80H3ZM3 91H14V102H3Z|A', 'l|M4 50H11M5 72H12M5 94H12|rgba(255,255,255,.6)|2',
    // knee guard
    'p|M-6 -26C14 -32 33 -18 34 2C34 18 29 30 24 42L4 38C10 18 8 -8 -6 -26Z|0 -26 30 40 S+30 S S-25|rgba(255,255,255,.85)|rgba(0,0,0,.4)', 'l|M12 -10C18 -2 20 6 19 14|#20242c|5', 'l|M-22 6L10 8|#20242c|6'] },
  foot: { box: [-32, -24, 104, 64], far: 1, ops: [
    'f|M-27 20L64 18L63 28C44 31 34 29 25 30L18 36H-26Z|#17181d', 'f|M-21 -8C-14 -18 10 -20 22 -12C28 -6 38 0 52 4C64 8 67 14 66 22L-26 25C-30 12 -25 -2 -20 -18Z|0 -20 0 24 B+30 B B-30',
    'f|M40 0L52 4C64 8 67 14 66 22L46 23C47 14 45 6 40 0Z|M', 'l|M-23 12L24 -1|#20242c|8', 'f|M8 -4L20 -8L24 2L12 6Z|A', 'l|M-24 22L64 20|rgba(0,0,0,.45)|3'] } };
const ORDER = 'MDASTBG', K = .2, UP = 17, LOW = 17, THIGH = 23.6, SHIN = 23.8, BACK = 26;

// ---- making the pictures. draw() also draws the bikes of bikeart.js: there a paint may be round ("r x y radius colour ..") and a line may be shifted
const hue = (s, suit, order = ORDER) => { const m = /^([A-Z])([+-]\d+)?$/.exec(s); if (!m) return s; const n = parseInt(suit[order.indexOf(m[1])].slice(1), 16), t = (m[2] || 0) / 100; return 'rgb(' + [n >> 16, n >> 8 & 255, n & 255].map(v => Math.round(t < 0 ? v * (1 + t) : v + (255 - v) * t)).join() + ')'; };
const draw = (g, ops, suit, order) => { g.lineCap = g.lineJoin = 'round';
  const ink = s => { const q = s.split(' '); if (q.length < 6) return hue(s, suit, order); const [a, b, c, d] = q.map(Number), r = q[0] === 'r' ? g.createRadialGradient(b, c, 0, b, c, d) : g.createLinearGradient(a, b, c, d); q.slice(4).forEach((k, i, v) => r.addColorStop(i / (v.length - 1), hue(k, suit, order))); return r; };
  const fill = (d, p) => { g.fillStyle = ink(p); g.fill(new Path2D(d)); }, line = (d, p, w) => { g.strokeStyle = ink(p); g.lineWidth = w; g.stroke(new Path2D(d)); };
  for (const o of ops) { const [k, d, p, a, b, c] = o.split('|'); if (k === 'f') fill(d, p); else if (k === 'l') { if (b) g.translate(+b, +c); line(d, p, +a); if (b) g.translate(-b, -c); } else if (k === 'e') g.restore(); else { if (k === 'p') fill(d, p); g.save(); g.clip(new Path2D(d)); if (k === 'p') { g.translate(0, -1.6); line(d, b, 4); g.translate(0, 3); line(d, a, 2.4); g.restore(); } } } };
const bake = suit => { const out = {}; for (const id in PARTS) for (const far of PARTS[id].far ? ['', 'Far'] : ['']) { const { box: [x, y, w, h], ops } = PARTS[id], c = document.createElement('canvas'), g = c.getContext('2d'); c.width = w; c.height = h; g.translate(-x, -y); draw(g, ops, suit);
    if (far) { g.globalCompositeOperation = 'source-atop'; g.fillStyle = 'rgba(8,10,16,.5)'; g.fillRect(x, y, w, h); } out[id + far] = c; } return out; };

// ---- poses, in game units: J holds the joints. P is the bike's { hip, foot, hand }: seated hip, peg, grip
const clamp = (v, a, b) => Math.max(a, Math.min(b, v)), mix = (a, b, t) => a + (b - a) * t;
// the joint between a and b. A bent limb also turns towards us, so it looks shorter instead of folding flat
const bend = (a, b, l1, l2, side) => { const dx = b[0] - a[0], dy = b[1] - a[1], d = Math.max(1, Math.hypot(dx, dy)), k = clamp(d / (.86 * (l1 + l2)), .62, 1), p = l1 * k, q = l2 * k, x = clamp((d * d + p * p - q * q) / (2 * d), -p, p), h = Math.sqrt(Math.max(0, p * p - x * x)) * side; return [a[0] + (dx * x - dy * h) / d, a[1] + (dy * x + dx * h) / d]; };
// Where the weight of the part of him that moves lies: chest, head, arms, thighs, by their usual shares of a body
const mass = J => { let x = 0, y = 0; const add = (m, a, b) => { x += m * (a[0] + b[0]) / 2; y += m * (a[1] + b[1]) / 2; }; add(.52, J.hip, J.sh); add(.12, J.head, J.head); add(.05, J.sh, J.el); add(.04, J.el, J.hand); add(.05, J.sh2, J.el2); add(.04, J.el2, J.hand2); add(.09, J.hip, J.kn); add(.09, J.hip2, J.kn2); return [x, y]; };
const reach = (a, b, l) => { const x = b[0] - a[0], y = b[1] - a[1], d = Math.hypot(x, y), k = Math.max(0, d - l * .97) / d; a[0] += x * k; a[1] += y * k; };
// keeps a at least l behind b where they are about level: an arm folds only so far
const apart = (a, b, l) => { const y = a[1] - b[1]; if (Math.abs(y) < l) a[0] = Math.min(a[0], b[0] - Math.sqrt(l * l - y * y)); };
// hx, hy: the hip from its seated place. dx, dy: as in ride(), for the bend of the back: he bends it to go back, forward, down or up
const pose = (P, hx, hy, dx, dy, look) => { const l = clamp(dx / 14, -1.1, 1.1), f = .03 - l * .05, c = Math.cos(f), s = Math.sin(f), ank = [P.foot[0] - 3 * c + 6 * s, P.foot[1] - 3 * s - 6 * c];
  const hip = [P.hip[0] + hx, P.hip[1] - hy]; reach(hip, ank, THIGH + SHIN);
  const t = .42 + Math.max(l * .3, -l * .22) + Math.max(dy * .03, -dy * .035), sh = [hip[0] + Math.sin(t) * BACK, hip[1] - Math.cos(t) * BACK];
  reach(sh, P.hand, UP + LOW); apart(sh, P.hand, 9);
  const n = t * .5 + .08, hand = [...P.hand], sh2 = [sh[0] + 4, sh[1]], hip2 = [hip[0] + 2, hip[1]], hand2 = [hand[0] + 4.5, hand[1] - 1], ank2 = [ank[0] + 4, ank[1]];
  return { hip, sh, head: [sh[0] + Math.sin(n) * 12 + 1, sh[1] - Math.cos(n) * 12], turn: t * .15 + l * .1 - .06 + look, el: bend(sh, hand, UP, LOW, 1), hand, kn: bend(hip, ank, THIGH, SHIN, -1), ank, ft: f, sh2, hip2, el2: bend(sh2, hand2, UP, LOW, 1), hand2, kn2: bend(hip2, ank2, THIGH, SHIN, -1), ank2, ft2: f }; };
// dx, dy: how far the weight of the simulated rider is from its seat, along and up the bike; look: turn of the head. The hip is put where the drawn weight has moved as far, as nearly as arms and legs allow
const ride = (P, dx = 0, dy = 0, look = 0) => { const at = P.rest || (P.rest = mass(pose(P, 0, 0, 0, 0, 0))); let x = dx, y = dy, J; for (let i = 0; ; i++) { J = pose(P, x, y, dx, dy, look); if (i === 3 || !dx && !dy) return J; const m = mass(J); x = clamp(x + (dx - m[0] + at[0]) * 1.1, -20, 20); y = clamp(y + (dy + m[1] - at[1]) * 1.1, -20, 20); } };
// thrown off: arms and legs swing loose around the chest. t: seconds since the fall began
const FLY = [-6, -56];
const loose = (P, t) => { const J = ride(P), p = t * 7, go = (a, l, r) => [a[0] + Math.sin(r) * l, a[1] + Math.cos(r) * l], w = (a, b, q) => a + b * Math.sin(p + q), back = w(.1, .25, 0), F = {};
  F.hip = [FLY[0] - Math.sin(back) * 12, FLY[1] + Math.cos(back) * 12]; F.sh = go(F.hip, BACK, Math.PI - back); F.head = go(F.sh, 12, Math.PI - back - w(.1, .3, 1)); F.turn = back + w(-.1, .35, 1);
  F.sh2 = [F.sh[0] + 3, F.sh[1]]; F.hip2 = [F.hip[0] + 2, F.hip[1]]; F.el = go(F.sh, UP, w(1.9, .5, 0)); F.hand = go(F.el, LOW, w(2.5, .7, 1.2)); F.el2 = go(F.sh2, UP, w(-1.3, .5, 2)); F.hand2 = go(F.el2, LOW, w(-.7, .7, 3));
  F.kn = go(F.hip, THIGH, w(1.05, .35, 2)); F.ank = go(F.kn, SHIN, w(-.1, .4, 3)); F.kn2 = go(F.hip2, THIGH, w(.1, .4, 0)); F.ank2 = go(F.kn2, SHIN, w(-.95, .4, 1)); F.ft = w(-.2, .3, 3); F.ft2 = w(.8, .3, 1);
  const k = clamp(t / .22, 0, 1), e = k * k * (3 - 2 * k); for (const i in F) F[i] = i === 'turn' || i[0] === 'f' ? mix(J[i], F[i], e) : [mix(J[i][0], F[i][0], e), mix(J[i][1], F[i][1], e)]; return F; };

// ---- drawing
const pin = (g, c, id, x, y, a, sy = 1) => { const [bx, by, w, h] = PARTS[id].box; g.save(); g.translate(x, y); g.rotate(a); g.scale(K, K * sy); g.drawImage(c, bx, by, w, h); g.restore(); };
const limb = (g, c, id, a, b, l) => { const dx = b[0] - a[0], dy = b[1] - a[1]; pin(g, c, id, a[0], a[1], Math.atan2(-dx, dy), Math.hypot(dx, dy) / l); };
// the far arm and leg go behind the bike, the rest in front of it
const behind = (g, C, J) => { limb(g, C.thighFar, 'thigh', J.hip2, J.kn2, THIGH); limb(g, C.shinFar, 'shin', J.kn2, J.ank2, SHIN); pin(g, C.footFar, 'foot', J.ank2[0], J.ank2[1], J.ft2); limb(g, C.foreFar, 'fore', J.el2, J.hand2, LOW); limb(g, C.armFar, 'arm', J.sh2, J.el2, UP); };
const front = (g, C, J) => { g.lineCap = 'round'; g.strokeStyle = '#1b1d23'; g.lineWidth = 9; g.beginPath(); g.moveTo(J.sh[0], J.sh[1]); g.lineTo(J.head[0] - 1, J.head[1] + 3); g.stroke();
  limb(g, C.body, 'body', J.hip, [2 * J.hip[0] - J.sh[0], 2 * J.hip[1] - J.sh[1]], BACK); limb(g, C.thigh, 'thigh', J.hip, J.kn, THIGH); limb(g, C.shin, 'shin', J.kn, J.ank, SHIN); pin(g, C.foot, 'foot', J.ank[0], J.ank[1], J.ft);
  pin(g, C.head, 'head', J.head[0], J.head[1], J.turn); limb(g, C.fore, 'fore', J.el, J.hand, LOW); limb(g, C.arm, 'arm', J.sh, J.el, UP); };
return { PARTS, ORDER, FLY, LIMBS: [UP, LOW, THIGH, SHIN], draw, bake, mass, ride, loose, behind, front }; })();
