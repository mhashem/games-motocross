// The ninth machine as data: a big 4x4 quad, in black only. This file is the source for both games: tools/export-data.mjs copies it to QuadArt.java.
// Our own bodywork; only the sizes follow the real class (docs/BIKES.md): wheelbase 1285 mm, 2197 mm long, seat 884 mm high, tyres 660 mm, 241 mm of clearance.
// Units: one is 3.7 mm, five are one of the game's. Origin midway between the axles where they hang free, y down; standing, the axles are at y -15 and the ground at 74.
// Four blacks keep it readable in the dark: gloss bodywork with a sky edge, matt plastic, satin steel racks, dark machined metal.
window.QUADART = (() => {
const { n1, f, l, pan, cut, tube, circ, disc, ring, ball, bolts } = window.BIKEART.PEN, TAU = Math.PI * 2, C = Math.cos, S = Math.sin, HALF = 173.75;
const at = (r, a, x = 0, y = 0) => `${n1(x + C(a) * r)} ${n1(y + S(a) * r)}`;
const GLOSS = '#6b7380 #2b2f38 #14161b #0b0c0f', MATT = ['#3a3e47', '#22252b', '#121317'], SATIN = ['#0c0d10', '#4b515c', '#a4abb8'], METAL = ['#101114', '#3c414b', '#7d8593'];
const EDGE = 'rgba(214,226,244,.62)', SHADE = 'rgba(0,0,0,.5)', gloss = (d, y0, y1, x0 = 0, x1 = 0) => pan(d, `${x0} ${y0} ${x1} ${y1} ${GLOSS}`, EDGE, SHADE), matt = (d, y0, y1) => pan(d, `0 ${y0} 0 ${y1} ${MATT.join(' ')}`, 'rgba(255,255,255,.2)', 'rgba(0,0,0,.45)');

// ---- wheels: 26 inch balloon tyres on 12 inch rims. R: tip of the lugs, T: the tyre under them, q: edge of the rim
const R = 89.2, T = 77, q = 45, LUGS = 18;
const tyre = () => { const o = [], w = TAU / LUGS; let far = '', near = '', side = '', small = '', lit = '', cut2 = '';
  for (let i = 0; i < LUGS; i++) { const a = i * w, b = a + w * .5;
    far += `M${at(T - 3, b - w * .24)}L${at(R - 1.6, b - w * .17)}L${at(R - 1.6, b + w * .17)}L${at(T - 3, b + w * .24)}Z`; // the row of lugs on the other half of the tread, seen in the gaps
    near += `M${at(T - 4, a - w * .31)}L${at(R, a - w * .23)}L${at(R, a + w * .23)}L${at(T - 4, a + w * .31)}Z`;
    side += `M${at(T + 3, a - w * .28)}L${at(T + 3, a + w * .28)}L${at(T - 11, a + w * .21)}L${at(T - 15, a + w * .02)}L${at(T - 11, a - w * .21)}Z`; // each lug runs down the shoulder
    small += `M${at(T, b - w * .15)}L${at(T, b + w * .15)}L${at(T - 7, b + w * .1)}L${at(T - 7, b - w * .1)}Z`;
    lit += `M${at(R - 1, a - w * .22)}L${at(R - 1, a + w * .22)}M${at(T, a - w * .26)}L${at(T - 11, a - w * .2)}`; cut2 += `M${at(R - 2, a)}L${at(T - 6, a)}`; }
  o.push(...f(far, '#0a0b0d'), ...f(circ(0, 0, T) + circ(0, 0, q - 3, 1), `r 0 0 ${T} #0f1013 #0f1013 #0f1013 #16181c #2c2f36 #24262c #17181c`), ...f(near, '#2a2c33'), ...f(small, '#24262c'), ...f(side, '#3a3d46'), ...l(cut2, 'rgba(0,0,0,.45)', 1.6), ...l(lit, 'rgba(222,232,246,.34)', 1.5));
  o.push(...ring(0, 0, 61.5, 'rgba(0,0,0,.5)', 2.4), ...ring(0, 0, 59.6, 'rgba(222,232,246,.17)', 1.3), ...ring(0, 0, 53, 'rgba(0,0,0,.35)', 1.6), ...ring(0, 0, 51.4, 'rgba(222,232,246,.1)', 1.1)); return o; };
const rim = () => { const o = [], n = 6; let spokes = '', edge = '', nut = [];
  // six forked spokes, open between them: the disc turns behind
  for (let i = 0; i < n; i++) { const a = i / n * TAU, w = TAU / n; for (const s of [-1, 1]) { spokes += `M${at(9, a + s * .1)}L${at(35, a + s * w * .13)}L${at(36.5, a + s * w * .36)}L${at(12, a + s * w * .33)}Z`; edge += `M${at(13, a + s * w * .33)}L${at(35.5, a + s * w * .35)}`; } nut.push([C(a + w / 2) * 14, S(a + w / 2) * 14]); }
  o.push(...f(spokes, `r 0 0 38 #6d7583 #3c414b #2a2e36 #1b1d23`), ...l(edge, 'rgba(226,234,246,.75)', 1.3));
  // the ring that clamps the tyre, with its bolts, machined on the outside
  o.push(...f(circ(0, 0, q + 1) + circ(0, 0, 34.5, 1), 'r 0 0 46 #14161a #14161a #14161a #1d2026 #4d5462 #2b2f37'), ...ring(0, 0, q - .4, '#aeb6c4', 1.5), ...ring(0, 0, 35.2, '#8b93a2', 1.2), ...ring(0, 0, 38, 'rgba(0,0,0,.45)', 1));
  o.push(...bolts(2, ...Array.from({ length: 16 }, (_, i) => [C(i / 16 * TAU + .1) * 41, S(i / 16 * TAU + .1) * 41])));
  o.push(...ball(0, 0, 11.5, '#7d8593', '#2b2f37', '#0e0f12'), ...ring(0, 0, 11, 'rgba(226,234,246,.5)', .9), ...bolts(2.2, ...nut), ...disc(0, 0, 4.8, '#0b0c0f'), ...ring(0, 0, 4.8, '#8b93a2', .9)); return o; };
const brake = () => { const h = []; for (let i = 0; i < 18; i++) h.push(circ(C(i / 18 * TAU) * (i % 2 ? 18 : 21.5), S(i / 18 * TAU) * (i % 2 ? 18 : 21.5), 1)); return [...f(circ(0, 0, 25) + circ(0, 0, 14, 1), 'r 0 0 25 #6b7280 #6b7280 #aab2c0 #d3d8e1'), ...f(h.join(''), '#1b1d23'), ...ring(0, 0, 25, 'rgba(0,0,0,.6)', 1)]; };
const well = () => disc(0, 0, 43, 'r 0 0 43 #1d1f25 #15161a #08090b'), caliper = () => [...f('M-30 -14C-34 -2 -33 10 -27 18L-15 13C-19 5 -19 -4 -16 -11Z', '-34 0 -14 0 #23262e #565d6a #2b2f37'), ...bolts(1.6, [-25, -7], [-24, 9])];
const wheel = [...tyre(), ...rim()], far = [...well(), ...brake(), ...wheel, ...f(circ(0, 0, R), 'rgba(7,8,12,.56)')];

// ---- what sits behind the near wheels: frame, engine, gearbox, the dark inside of the mudguards, exhaust, hitch
const back = [
  ...f('M62 -128C96 -160 150 -168 206 -158L262 -132L250 -96C210 -146 128 -146 96 -84L84 -44H50Z', '0 -160 0 -40 #17191e #0b0c0e #060709'), ...f('M-62 -128C-96 -160 -160 -166 -214 -156L-292 -132L-268 -100C-216 -148 -128 -146 -96 -84L-84 -44H-50Z', '0 -160 0 -40 #17191e #0b0c0e #060709'),
  ...f('M-104 -150H112V-20L84 2H-92L-116 -24Z', '0 -150 0 0 #0b0c0e #121317 #0a0b0d'),
  ...tube('M-176 -84L-118 -62L-104 -8L96 -8L122 -60L186 -86M122 -60L236 -48M-118 -62L-250 -50', 9, ...SATIN),
  // engine: crankcase, finned barrel, head, belt-free automatic gearbox with its round cover
  ...f('M-88 -6V-70L-64 -86H30L58 -62V-6L40 6H-70Z', '0 -86 0 6 #5b6271 #30343d #16181c'), ...l('M-86 -68L-62 -83H28', 'rgba(226,234,246,.45)', 1.8),
  ...f('M-10 -84L-2 -138H50L56 -84Z', '-10 0 56 0 #565d6a #2b2f37 #16181c'), ...l('M-9 -92H56M-8 -100H55M-6 -108H54M-5 -116H53M-4 -124H52', 'rgba(5,6,8,.8)', 3.4), ...l('M-9 -94.5H56M-7 -102.5H55M-6 -110.5H54M-5 -118.5H53', 'rgba(226,234,246,.24)', 1),
  ...disc(-42, -42, 31, 'rgba(0,0,0,.5)'), ...ball(-42, -44, 29, '#8b93a2', '#3c414b', '#16181c'), ...ring(-42, -44, 20, 'rgba(0,0,0,.4)', 1.6), ...ring(-42, -44, 24.5, 'rgba(226,234,246,.28)', 1), ...bolts(2.2, ...[0, 1, 2, 3, 4, 5].map(i => [-42 + C(i * TAU / 6) * 26, -44 + S(i * TAU / 6) * 26])),
  ...ball(24, -38, 17, '#7d8593', '#30343d', '#121317'), ...bolts(1.8, [12, -48], [36, -48], [36, -27], [12, -27]),
  // skid plate
  ...pan('M-122 -18H132L98 11C94 14 88 15 82 15H-88C-94 15 -98 14 -102 11Z', '0 -18 0 15 #0e0f12 #22252b #434954', 'rgba(255,255,255,.5)', SHADE),
  // exhaust, along under the tail
  ...tube('M44 -112C84 -122 90 -84 58 -76L-60 -96L-150 -104', 8, '#0c0d10', '#34363c', '#8a8f98'), ...pan('M-150 -120L-262 -120C-276 -120 -280 -112 -280 -104C-280 -96 -276 -88 -262 -88L-150 -90C-158 -98 -158 -112 -150 -120Z', '0 -120 0 -88 #7d8593 #3c414b #1b1d23 #0e0f12', EDGE, SHADE), ...l('M-172 -119V-91M-256 -119V-89', 'rgba(0,0,0,.4)', 2), ...disc(-279, -104, 7, '#4b515c'), ...disc(-280, -104, 4.6, '#030304'),
  // bumper, winch with its hook
  ...f('M232 -76H276V-46H236Z', '0 -76 0 -46 #4b515c #23262e #0e0f12'), ...ball(254, -61, 12, '#8b93a2', '#3c414b', '#16181c'), ...l('M247 -67L261 -55M247 -61L261 -49M250 -72L263 -61', 'rgba(210,218,230,.5)', 1.6),
  ...tube('M196 -34L262 -30C280 -30 288 -40 290 -56L294 -116C294 -126 288 -130 280 -132', 10, ...SATIN), ...tube('M240 -80H291', 7, ...SATIN), ...l('M280 -61H298C304 -61 304 -52 298 -52', '#b9c0cc', 3.4),
  ...tube('M-250 -50L-286 -50', 9, ...SATIN), ...ball(-292, -56, 6, '#dfe4ec', '#7d8593', '#30343d')];

// ---- bodywork, racks, seat, bars, lamps
const lamp = 'M236 -146L272 -138L284 -122L270 -116L240 -122Z', body = [
  // steering column, bars, instruments, hand guards
  ...tube('M108 -176L82 -226', 11, ...SATIN), ...tube('M90 -224C84 -236 74 -238 62 -236L44 -232', 7, ...SATIN), ...l('M70 -237L40 -231', '#0b0c0f', 13), ...l('M68 -240L42 -234.5', '#4b515c', 3), ...l('M60 -240L78 -252L92 -244', '#0b0c0f', 4),
  ...pan('M78 -238L92 -256L114 -252L122 -232L104 -220Z', '78 -256 120 -224 #4b515c #1b1d23 #0b0c0f', EDGE, SHADE), ...f('M84 -240L95 -252L101 -250L91 -236Z', '#9fe8ff'), ...pan('M58 -248C76 -262 92 -254 96 -236L88 -224C86 -240 74 -246 60 -240Z', '0 -258 0 -224 ' + MATT.join(' '), 'rgba(214,226,244,.45)', SHADE),
  // cover in front of the seat, in gloss
  ...gloss('M2 -168C20 -196 60 -208 104 -204L136 -186L148 -158L120 -136L30 -132L-8 -146Z', -208, -132), ...cut('M2 -168C20 -196 60 -208 104 -204L136 -186L148 -158L120 -136L30 -132L-8 -146Z', f('M14 -178C36 -198 74 -204 108 -199L128 -188C92 -194 46 -188 18 -168Z', 'rgba(222,232,248,.4)'), f('M-10 -146L40 -156L122 -152L118 -130H-10Z', 'rgba(0,0,0,.4)')), ...pan('M50 -203L53 -211H75L79 -204Z', '0 -211 0 -203 #6b7280 #23262e', EDGE, SHADE),
  // side panel under the seat
  ...gloss('M-108 -152L10 -147L58 -134L62 -116L34 -98L-28 -88L-74 -84L-104 -104Z', -152, -84), ...cut('M-108 -152L10 -147L58 -134L62 -116L34 -98L-28 -88L-74 -84L-104 -104Z', f('M-110 -146L8 -142L62 -128L66 -122L4 -132L-108 -134Z', 'rgba(222,232,248,.4)')), ...matt('M-84 -120L-10 -122L30 -114L12 -104L-34 -97L-72 -96Z', -122, -96), ...l('M-68 -115L-60 -101M-50 -116L-42 -102M-32 -117L-24 -104M-14 -117L-6 -106', 'rgba(5,6,8,.9)', 4),
  // foot well: a deep board between the mudguards
  ...matt('M-96 -58L-78 -22H72L98 -66L112 -58L92 -10L74 -2H-78L-94 -10L-110 -52Z', -66, 0), ...l('M-72 -19H66', 'rgba(222,232,246,.35)', 2), ...l('M-60 -10H-46M-34 -10H-20M-8 -10H6M18 -10H32M44 -10H58', 'rgba(0,0,0,.6)', 5),
  // mudguards: gloss on top, a matt flare along the edge
  ...gloss('M84 -62C92 -118 120 -158 166 -166L232 -164L278 -144L290 -118L262 -112C246 -136 214 -148 178 -146C138 -144 116 -108 106 -56Z', -168, -56), ...cut('M84 -62C92 -118 120 -158 166 -166L232 -164L278 -144L290 -118L262 -112C246 -136 214 -148 178 -146C138 -144 116 -108 106 -56Z', f('M104 -112C116 -144 140 -160 168 -162L228 -160L262 -146C224 -154 178 -158 150 -146C130 -138 116 -124 104 -100Z', 'rgba(222,232,248,.42)')), ...l('M98 -58C108 -112 134 -149 178 -151C216 -153 248 -140 264 -116', '#050608', 9), ...l('M97 -60C107 -114 133 -152 178 -154C216 -156 250 -143 266 -119', 'rgba(214,226,244,.3)', 1.6),
  ...gloss('M-84 -62C-92 -112 -110 -152 -160 -164L-252 -166L-304 -150L-308 -124L-268 -114C-250 -138 -216 -150 -182 -148C-138 -146 -114 -106 -106 -54Z', -168, -56), ...cut('M-84 -62C-92 -112 -110 -152 -160 -164L-252 -166L-304 -150L-308 -124L-268 -114C-250 -138 -216 -150 -182 -148C-138 -146 -114 -106 -106 -54Z', f('M-104 -108C-116 -142 -138 -158 -164 -160L-250 -162L-296 -148C-246 -156 -186 -160 -150 -146C-128 -136 -114 -120 -104 -96Z', 'rgba(222,232,248,.36)')), ...l('M-98 -58C-108 -110 -134 -151 -182 -153C-220 -154 -254 -142 -272 -118', '#050608', 9), ...l('M-97 -60C-107 -112 -133 -154 -182 -156C-220 -157 -256 -145 -274 -121', 'rgba(214,226,244,.28)', 1.6),
  // nose with grille and lamps
  ...matt('M214 -160L262 -152L292 -124L286 -94L254 -84L236 -112Z', -160, -84), ...l('M252 -106L282 -108M250 -98L280 -99M254 -90L272 -91', '#050608', 3.4), ...f(lamp, '236 0 284 0 #7d8593 #dfeaf6 #ffffff'), ...l('M242 -142L270 -135L279 -124', '#ffffff', 3), ...l('M240 -124L268 -118', 'rgba(20,24,32,.6)', 2), ...l('M236 -147L272 -139L285 -122', '#0b0c0f', 2.4),
  // tail: lamp and reflector
  ...f('M-306 -146L-292 -150L-290 -128L-305 -126Z', '0 -150 0 -126 #ff8a7a #e0202a #7d0b10'), ...l('M-302 -143L-294 -145', 'rgba(255,255,255,.7)', 2),
  // seat, wide and deep, for one
  ...pan('M-200 -168C-206 -186 -188 -196 -164 -194C-120 -190 -84 -180 -44 -178C-20 -177 0 -182 14 -180L20 -166L-4 -148L-110 -146L-186 -152Z', '0 -196 0 -146 #565b66 #2e3138 #1b1d22 #101114', 'rgba(222,230,244,.42)', SHADE), ...l('M-192 -168C-140 -166 -60 -156 8 -164', 'rgba(0,0,0,.5)', 2.4), ...l('M-190 -166C-140 -164 -60 -154 8 -162', 'rgba(222,230,244,.2)', 1.2), ...l('M-150 -188L-144 -170M-120 -184L-114 -166M-90 -180L-84 -163M-60 -177L-55 -161M-30 -177L-26 -161', 'rgba(0,0,0,.32)', 2.4),
  // racks of satin tube
  ...tube('M150 -164L156 -188M236 -162L242 -188M282 -140L288 -186', 6, ...SATIN), ...tube('M134 -190H278C290 -190 294 -186 294 -178', 8, ...SATIN), ...tube('M158 -199H270', 6, ...SATIN), ...l('M168 -199V-190M200 -199V-190M232 -199V-190M262 -199V-190', '#4b515c', 4),
  ...tube('M-178 -160L-184 -188M-246 -164L-250 -188M-298 -150L-302 -188', 6, ...SATIN), ...tube('M-168 -190H-298C-308 -190 -312 -186 -312 -178', 8, ...SATIN), ...tube('M-190 -199H-292', 6, ...SATIN), ...l('M-200 -199V-190M-230 -199V-190M-260 -199V-190M-286 -199V-190', '#4b515c', 4)];
// lit while all four wheels are driven: a green line along the front mudguard and a lamp by the bars
const lit = [...l('M108 -92C122 -132 146 -153 178 -155C208 -157 232 -150 248 -138', 'rgba(53,208,127,.35)', 11), ...l('M108 -92C122 -132 146 -153 178 -155C208 -157 232 -150 248 -138', '#35d07f', 4), ...l('M112 -98C126 -134 150 -151 178 -153', '#d4ffe6', 1.4), ...disc(107, -236, 7, 'rgba(53,208,127,.4)'), ...disc(107, -236, 3.6, '#6dffb0')];

const BOX = { body: [-320, -268, 632, 280], back: [-304, -176, 616, 200], wheel: [-92, -92, 184, 184], far: [-92, -92, 184, 184], disc: [-28, -28, 56, 56], hub: [-46, -46, 92, 92], lit: [96, -250, 164, 170] };
const BIKE = { id: 'quad', n: 'فهد', L: 69.5, r: 17.85, sound: 'utility675', pose: { hip: [-13, -31.5], foot: [5, -3.4], hand: [11.4, -46.6] }, pal: ['#08090c', '#23262e', '#8b93a2'], suit: ['#3a3e48', '#14161b', '#e0202a', '#dfe4ec', '#1b1d23', '#30343e', '#ff8a2a'],
  parts: { body, back, wheel, far, disc: brake(), hub: [...well(), ...caliper()], lit } };
return { ORDER: 'DML', BOX, BIKE }; })();
