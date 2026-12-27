// Draws a car in code: body by style, wheels, suspension arms and springs, and every
// upgrade made visible (bigger tyres, raised body, longer arms, coloured springs,
// hood scoop, snorkel, light bar). Reads only data; never touches the simulation.
(function (G) {
const D = G.DUNES = G.DUNES || {};
const INK = '#2a1a10', TAU = Math.PI * 2;
const SPRING = ['#8d949b', '#5aa0d8', '#3cb371', '#f2b632', '#ff7a1a', '#e8412c'];

// Body outlines in units of the body: u across (-0.5 rear .. 0.5 front), v up (-0.5 .. 0.5).
// hull: lower body; cab: the greenhouse; win: window area inside the cab.
const STYLES = {
  pickup: { hood: 0.06, cab: [-0.1, 0.27], roof: 0.5, rake: 0.09, bed: true },
  short:  { hood: 0.04, cab: [-0.47, 0.22], roof: 0.5, rake: 0.07, spare: true },
  suv:    { hood: 0.04, cab: [-0.49, 0.24], roof: 0.5, rake: 0.1, rack: true },
  long:   { hood: 0.04, cab: [-0.49, 0.27], roof: 0.48, rake: 0.1, rack: true },
  wide:   { hood: 0.1, cab: [-0.36, 0.2], roof: 0.42, rake: 0.04, boxy: true },
};

const rr = (g, x, y, w, h, r) => { g.beginPath(); g.roundRect ? g.roundRect(x, y, w, h, r) : g.rect(x, y, w, h); };

// pose: { x, y, a, wheels: [{x, y, a}] } in metres (y up). The caller has set a transform
// where 1 unit = 1 metre and y points up.
D.drawCar = (g, car, st, lv, pose, opt = {}) => {
  const L = st.len, H = st.h, sty = STYLES[car.style] || STYLES.suv, look = car.look;
  const half = st.wheelbase / 2, axleY = -H / 2 - (st.lift - 0.25);
  const ca = Math.cos(pose.a), sa = Math.sin(pose.a);
  const toW = (u, v) => [pose.x + u * ca - v * sa, pose.y + u * sa + v * ca];
  const lw = 0.06;
  g.lineJoin = 'round'; g.lineCap = 'round';

  /* suspension: the arms (مقصات) and coil springs, drawn behind the body */
  const springCol = SPRING[Math.min(5, lv.susp | 0)];
  pose.wheels.forEach((w, i) => {
    const side = i === 0 ? -1 : 1;
    const [px, py] = toW(side * half * 0.35, -H / 2 + 0.12);      // arm pivot under the body
    const [qx, qy] = toW(side * half * 0.35, -H / 2 + 0.34);
    g.strokeStyle = INK; g.lineWidth = 0.17;
    g.beginPath(); g.moveTo(px, py); g.lineTo(w.x, w.y); g.moveTo(qx, qy); g.lineTo(w.x, w.y); g.stroke();
    g.strokeStyle = '#4a4f55'; g.lineWidth = 0.09;
    g.beginPath(); g.moveTo(px, py); g.lineTo(w.x, w.y); g.moveTo(qx, qy); g.lineTo(w.x, w.y); g.stroke();
    // coil spring from the body to the wheel hub
    const [sx, sy] = toW(side * half * 0.92, -H / 2 + 0.2);
    const dx = w.x - sx, dy = w.y - sy, len = Math.hypot(dx, dy) || 1, nx = -dy / len, ny = dx / len, n = 7;
    g.strokeStyle = INK; g.lineWidth = 0.14; g.beginPath(); g.moveTo(sx, sy); g.lineTo(w.x, w.y); g.stroke();
    g.strokeStyle = springCol; g.lineWidth = 0.07; g.beginPath(); g.moveTo(sx, sy);
    for (let k = 1; k < n * 2; k++) { const t = k / (n * 2), o = (k % 2 ? 1 : -1) * 0.13; g.lineTo(sx + dx * t + nx * o, sy + dy * t + ny * o); }
    g.lineTo(w.x, w.y); g.stroke();
  });

  /* body */
  g.save(); g.translate(pose.x, pose.y); g.rotate(pose.a);
  const U = u => u * L, Vv = v => v * H;
  const hullTop = Vv(sty.hood), bot = Vv(-0.5) + 0.04;
  // wheel arch cut-outs are drawn as dark half discs first
  g.fillStyle = '#1b130c';
  for (const s of [-1, 1]) { g.beginPath(); g.arc(s * half, axleY + 0.02, st.wheelR * 1.12 + 0.05, 0, Math.PI); g.fill(); }
  // hull
  const nose = U(0.5), tail = U(-0.5);
  g.beginPath();
  g.moveTo(tail + 0.08, bot);
  g.lineTo(nose - 0.18, bot);
  g.quadraticCurveTo(nose + 0.02, bot, nose, bot + 0.2);
  g.lineTo(nose, hullTop - 0.1);
  g.quadraticCurveTo(nose, hullTop, nose - 0.14, hullTop);
  g.lineTo(tail + 0.06, hullTop);
  g.quadraticCurveTo(tail, hullTop, tail, hullTop - 0.08);
  g.lineTo(tail, bot + 0.08);
  g.closePath();
  g.fillStyle = look.body; g.fill(); g.strokeStyle = INK; g.lineWidth = lw; g.stroke();
  // lower shade band
  g.save(); g.clip(); g.fillStyle = 'rgba(0,0,0,.14)'; g.fillRect(tail, bot, L, (hullTop - bot) * 0.33); g.restore();
  // cab
  const c0 = U(sty.cab[0]), c1 = U(sty.cab[1]), roof = Vv(sty.roof), rake = U(sty.rake);
  g.beginPath();
  g.moveTo(c0, hullTop);
  g.lineTo(c0 + (sty.boxy ? 0.05 : 0.08), roof - 0.06);
  g.quadraticCurveTo(c0 + 0.1, roof, c0 + 0.22, roof);
  g.lineTo(c1 - rake - 0.12, roof);
  g.quadraticCurveTo(c1 - rake, roof, c1 - rake + 0.04, roof - 0.06);
  g.lineTo(c1, hullTop);
  g.closePath();
  g.fillStyle = look.body; g.fill(); g.stroke();
  // windows
  const wy0 = hullTop + 0.1, wy1 = roof - 0.1;
  const wl = c0 + 0.2, wr = c1 - 0.12, mid = (wl + wr) / 2 + 0.1;
  g.fillStyle = look.glass;
  g.beginPath(); g.moveTo(wl, wy0); g.lineTo(wl + 0.04, wy1); g.lineTo(mid - 0.06, wy1); g.lineTo(mid - 0.06, wy0); g.closePath(); g.fill();
  g.beginPath(); g.moveTo(mid + 0.06, wy0); g.lineTo(mid + 0.06, wy1); g.lineTo(wr - rake * (wy1 - wy0) / (roof - hullTop), wy1); g.lineTo(wr, wy0); g.closePath(); g.fill();
  // glint
  g.strokeStyle = 'rgba(255,255,255,.35)'; g.lineWidth = 0.06;
  g.beginPath(); g.moveTo(mid + 0.2, wy0 + 0.05); g.lineTo(mid + 0.34, wy1 - 0.05); g.stroke();
  // driver: a cartoon head with a white ghutra and black agal
  if (!opt.empty) {
    const hx = mid + 0.28, hy = wy0 + (wy1 - wy0) * 0.45, hr = Math.min(0.17, (wy1 - wy0) * 0.42);
    g.fillStyle = '#f7f5ef'; g.beginPath(); g.moveTo(hx - hr * 1.2, wy0); g.quadraticCurveTo(hx - hr * 1.5, hy + hr, hx, hy + hr * 1.15); g.quadraticCurveTo(hx + hr * 0.6, hy + hr, hx + hr * 0.5, hy); g.lineTo(hx + hr * 0.2, wy0); g.closePath(); g.fill();
    g.fillStyle = '#c98b5a'; g.beginPath(); g.arc(hx + hr * 0.3, hy - hr * 0.05, hr * 0.62, 0, TAU); g.fill();
    g.strokeStyle = '#151515'; g.lineWidth = 0.05; g.beginPath(); g.moveTo(hx - hr * 0.8, hy + hr * 0.62); g.lineTo(hx + hr * 0.55, hy + hr * 0.78); g.stroke();
  }
  // pillars and door line
  g.strokeStyle = INK; g.lineWidth = lw * 0.8;
  g.beginPath(); g.moveTo(mid, hullTop); g.lineTo(mid, roof); g.moveTo(mid, hullTop); g.lineTo(mid, bot + 0.18); g.stroke();
  // stripe along the side
  g.fillStyle = look.stripe; g.fillRect(tail + 0.1, hullTop - 0.2, L - 0.3, 0.07);
  // pickup bed rail, spare wheel, roof rack
  if (sty.bed) { g.strokeStyle = look.trim; g.lineWidth = 0.08; g.beginPath(); g.moveTo(tail + 0.12, hullTop + 0.02); g.lineTo(c0 - 0.06, hullTop + 0.02); g.stroke(); }
  if (sty.spare) { g.fillStyle = '#1c1c1c'; g.beginPath(); g.ellipse(tail - 0.06, (hullTop + bot) / 2 + 0.1, 0.1, 0.34, 0, 0, TAU); g.fill(); }
  if (sty.rack) {
    g.strokeStyle = INK; g.lineWidth = 0.05;
    g.beginPath(); g.moveTo(c0 + 0.25, roof + 0.12); g.lineTo(c1 - rake - 0.2, roof + 0.12);
    for (let k = 0; k <= 4; k++) { const x = c0 + 0.3 + k * (c1 - rake - 0.55 - c0) / 4; g.moveTo(x, roof); g.lineTo(x, roof + 0.12); }
    g.stroke();
  }
  // lights and bumpers
  g.fillStyle = '#ffe9a6'; g.beginPath(); g.ellipse(nose - 0.05, hullTop - 0.2, 0.06, 0.1, 0, 0, TAU); g.fill(); g.strokeStyle = INK; g.lineWidth = 0.03; g.stroke();
  g.fillStyle = '#e8412c'; g.fillRect(tail - 0.01, hullTop - 0.3, 0.06, 0.16);
  g.fillStyle = look.trim; rr(g, nose - 0.08, bot + 0.02, 0.22, 0.2, 0.05); g.fill(); rr(g, tail - 0.12, bot + 0.02, 0.2, 0.2, 0.05); g.fill();
  // turbo shows on the car: hood scoop from level 1, snorkel from 3, light bar at 5
  if (lv.turbo >= 1) {
    g.fillStyle = look.trim; g.beginPath(); g.moveTo(c1 + 0.12, hullTop); g.lineTo(c1 + 0.22, hullTop + 0.1); g.lineTo(c1 + 0.55, hullTop + 0.1); g.lineTo(c1 + 0.62, hullTop); g.closePath(); g.fill(); g.strokeStyle = INK; g.lineWidth = 0.04; g.stroke();
    g.fillStyle = '#1b130c'; g.fillRect(c1 + 0.48, hullTop + 0.02, 0.1, 0.05);
  }
  if (lv.turbo >= 3) {
    g.strokeStyle = INK; g.lineWidth = 0.15; g.beginPath(); g.moveTo(c1 + 0.1, hullTop - 0.15); g.lineTo(c1 - rake + 0.02, roof + 0.05); g.lineTo(c1 - rake - 0.08, roof + 0.2); g.stroke();
    g.strokeStyle = '#3a3a3a'; g.lineWidth = 0.09; g.stroke();
  }
  if (lv.turbo >= 5) {
    g.fillStyle = INK; rr(g, (c0 + c1) / 2 - 0.4, roof + 0.13, 0.8, 0.12, 0.04); g.fill();
    g.fillStyle = '#fff4c2'; for (let k = 0; k < 4; k++) { g.beginPath(); g.arc((c0 + c1) / 2 - 0.3 + k * 0.2, roof + 0.19, 0.045, 0, TAU); g.fill(); }
  }
  g.restore();

  /* wheels on top */
  pose.wheels.forEach(w => D.drawWheel(g, w.x, w.y, st.wheelR, w.a, look, lv.wheels | 0));
};

D.drawWheel = (g, x, y, r, a, look, lvl) => {
  g.save(); g.translate(x, y); g.rotate(a);
  const knobs = 12 + lvl * 2, kh = r * (0.1 + lvl * 0.012);
  g.fillStyle = '#1a1a1a';
  for (let k = 0; k < knobs; k++) {
    g.save(); g.rotate(k * TAU / knobs); g.fillRect(-r * 0.13, r - kh * 0.4, r * 0.26, kh * 1.3); g.restore();
  }
  g.beginPath(); g.arc(0, 0, r, 0, TAU); g.fillStyle = '#232323'; g.fill();
  g.strokeStyle = INK; g.lineWidth = 0.05; g.stroke();
  g.beginPath(); g.arc(0, 0, r * 0.82, 0, TAU); g.strokeStyle = '#383838'; g.lineWidth = 0.05; g.stroke();
  const rim = r * (0.52 + lvl * 0.01);
  g.beginPath(); g.arc(0, 0, rim, 0, TAU); g.fillStyle = look.rim; g.fill(); g.strokeStyle = INK; g.lineWidth = 0.04; g.stroke();
  g.fillStyle = 'rgba(0,0,0,.28)';
  for (let k = 0; k < 6; k++) { g.save(); g.rotate(k * TAU / 6); g.beginPath(); g.ellipse(0, rim * 0.62, rim * 0.16, rim * 0.24, 0, 0, TAU); g.fill(); g.restore(); }
  g.beginPath(); g.arc(0, 0, rim * 0.28, 0, TAU); g.fillStyle = '#d9d9d9'; g.fill(); g.strokeStyle = INK; g.lineWidth = 0.03; g.stroke();
  g.restore();
};

// A car standing still on level ground, for the garage and home screens.
D.restPose = (st, x = 0) => {
  const half = st.wheelbase / 2, axleY = -st.h / 2 - (st.lift - 0.25), y = st.wheelR - axleY;
  return { x, y, a: 0, wheels: [{ x: x - half, y: st.wheelR, a: 0 }, { x: x + half, y: st.wheelR, a: 0.4 }] };
};
})(typeof window !== 'undefined' ? window : globalThis);
