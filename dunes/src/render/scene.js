// Paints one frame of the world: sky, far dunes, the course, coins, flags, the car,
// sand spray and the night with headlights. Reads simulation state; never changes it.
(function (G) {
const D = G.DUNES = G.DUNES || {};
const TAU = Math.PI * 2, INK = '#2a1a10';
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const hex = (h, a = 1) => { const n = parseInt(h.slice(1), 16); return `rgba(${n >> 16},${(n >> 8) & 255},${n & 255},${a})`; };

D.createScene = (canvas) => {
  const g = canvas.getContext('2d');
  const cam = { x: 0, y: 0, s: 30, init: false };
  const parts = [];
  let shade = null, stars = null, W = 0, H = 0, dpr = 1, lastTouch = [true, true], time = 0;

  const resize = (w, h, ratio) => {
    W = w; H = h; dpr = ratio;
    canvas.width = Math.round(w * ratio); canvas.height = Math.round(h * ratio);
    canvas.style.width = w + 'px'; canvas.style.height = h + 'px';
    shade = null;
  };

  const emit = (x, y, vx, vy, life, size, col, kind = 'sand') => {
    if (parts.length > 420) parts.shift();
    parts.push({ x, y, vx, vy, life, max: life, size, col, kind });
  };

  // world → screen helpers
  const sx = x => (x - cam.x) * cam.s + W * 0.36;
  const sy = y => H * 0.58 - (y - cam.y) * cam.s;

  const sky = (map, night) => {
    const c = night ? map.sky.night : map.sky.day;
    const gr = g.createLinearGradient(0, 0, 0, H);
    gr.addColorStop(0, c[0]); gr.addColorStop(0.55, c[1]); gr.addColorStop(1, c[2]);
    g.fillStyle = gr; g.fillRect(0, 0, W, H);
    if (night) {
      if (!stars) { const R = D.rng(7); stars = Array.from({ length: 90 }, () => [R(), R() * 0.6, R()]); }
      for (const [u, v, k] of stars) { g.fillStyle = `rgba(255,255,240,${0.35 + 0.5 * Math.abs(Math.sin(time * (0.6 + k) + k * 9))})`; g.fillRect(u * W, v * H, 1.6 + k, 1.6 + k); }
      const mx = W * 0.8, my = H * 0.17, mr = H * 0.06;
      g.fillStyle = '#fff6d8'; g.beginPath(); g.arc(mx, my, mr, 0, TAU); g.fill();
      g.fillStyle = c[0]; g.beginPath(); g.arc(mx + mr * 0.45, my - mr * 0.2, mr * 0.9, 0, TAU); g.fill();
    } else {
      const sx0 = W * 0.82, sy0 = H * 0.18, r = H * 0.07;
      const sg = g.createRadialGradient(sx0, sy0, r * 0.4, sx0, sy0, r * 3.2);
      sg.addColorStop(0, 'rgba(255,250,220,.95)'); sg.addColorStop(0.3, 'rgba(255,236,170,.35)'); sg.addColorStop(1, 'rgba(255,236,170,0)');
      g.fillStyle = sg; g.fillRect(0, 0, W, H);
      g.fillStyle = '#fffbe8'; g.beginPath(); g.arc(sx0, sy0, r, 0, TAU); g.fill();
    }
  };

  const farDunes = (map, night) => {
    [[0.18, 0.62, 2.2, map.sand.far[0]], [0.4, 0.7, 3.1, map.sand.far[1]]].forEach(([par, base, amp, col], k) => {
      g.fillStyle = night ? hex(col, 1) : col;
      g.beginPath(); g.moveTo(0, H);
      for (let px = 0; px <= W + 8; px += 8) {
        const wx = (px / cam.s + cam.x * par) * 0.9;
        const y = H * base - (Math.sin(wx * 0.07 + k) * 0.6 + Math.sin(wx * 0.023 + k * 3) + Math.max(0, Math.sin(wx * 0.04 + k)) * 0.8) * amp * cam.s * 0.5 - cam.y * cam.s * par * 0.15;
        g.lineTo(px, y);
      }
      g.lineTo(W, H); g.closePath(); g.fill();
      if (night) { g.fillStyle = 'rgba(10,15,40,.35)'; g.fill(); }
    });
  };

  const ground = (course, map) => {
    const x0 = cam.x - (W * 0.36) / cam.s - 2, x1 = cam.x + (W * 0.64) / cam.s + 2;
    const i0 = Math.max(0, Math.floor(x0 / course.dx)), i1 = Math.min(course.h.length - 1, Math.ceil(x1 / course.dx));
    if (i1 <= i0) return;
    // the sand behind the start is flat, so the screen never shows a hole there
    const left = i0 === 0 ? Math.min(0, x0) : i0 * course.dx;
    const surface = () => {
      g.moveTo(sx(left), sy(course.h[i0]));
      for (let i = i0; i <= i1; i++) g.lineTo(sx(i * course.dx), sy(course.h[i]));
    };
    g.beginPath(); surface(); g.lineTo(sx(i1 * course.dx), H + 10); g.lineTo(sx(left), H + 10); g.closePath();
    const top = sy(cam.y + 4), gr = g.createLinearGradient(0, top, 0, H + cam.s * 6);
    gr.addColorStop(0, map.sand.mid); gr.addColorStop(1, map.sand.deep);
    g.fillStyle = gr; g.fill();
    // slip faces (steep downhill) sit in shadow
    g.save(); g.clip();
    // one band per steep run, following the surface, so there are no stripes
    g.fillStyle = 'rgba(70,25,10,.2)';
    for (let i = i0; i < i1; i++) {
      if ((course.h[i + 1] - course.h[i]) / course.dx >= -0.4) continue;
      let j = i; while (j < i1 && (course.h[j + 1] - course.h[j]) / course.dx < -0.25) j++;
      const a = Math.max(i0, i - 2), b = Math.min(i1, j + 6);
      g.beginPath();
      for (let k = a; k <= b; k++) g.lineTo(sx(k * course.dx), sy(course.h[k]) - 1);
      for (let k = b; k >= a; k--) g.lineTo(sx(k * course.dx), sy(course.h[k] - 7 * Math.min(1, (k - a) / 10, (b - k) / 10)));
      g.closePath(); g.fill();
      i = j;
    }
    // step risers show as darker rock edges
    g.strokeStyle = 'rgba(70,38,18,.55)'; g.lineWidth = Math.max(2, cam.s * 0.22); g.lineCap = 'round';
    for (let i = i0; i < i1; i++) {
      if ((course.h[i + 1] - course.h[i]) / course.dx <= 0.9) continue;
      g.beginPath(); g.moveTo(sx(i * course.dx), sy(course.h[i]) + cam.s * 0.15); g.lineTo(sx((i + 1) * course.dx), sy(course.h[i + 1]) + cam.s * 0.15); g.stroke();
    }
    // sunlit lip along the surface, kept inside the sand: its top edge is exactly where
    // the tyres touch, so they never look sunk into it
    g.lineJoin = 'round';
    g.beginPath(); surface();
    g.strokeStyle = map.sand.top; g.lineWidth = cam.s * 0.5; g.stroke();
    g.strokeStyle = map.sand.ripple; g.lineWidth = Math.max(3, cam.s * 0.16); g.stroke();
    g.restore();
    g.strokeStyle = hex(map.sand.deep, 0.35); g.lineWidth = Math.max(1, cam.s * 0.05);
    for (let X = Math.ceil(x0 / 2.2) * 2.2; X < x1; X += 2.2) {
      const s = course.slopeAt(X); if (s < 0.05) continue;
      const y = course.heightAt(X) - 0.7 - ((X * 13) % 1.3), px = sx(X), py = sy(y);
      g.beginPath(); g.moveTo(px - cam.s * 0.5, py + cam.s * 0.5 * s); g.quadraticCurveTo(px, py - cam.s * 0.15, px + cam.s * 0.5, py - cam.s * 0.5 * s); g.stroke();
    }
  };

  const coins = (course, taken) => {
    const x0 = cam.x - W / cam.s, x1 = cam.x + W / cam.s;
    for (let i = 0; i < course.coins.length; i++) {
      const c = course.coins[i]; if (c.x < x0) continue; if (c.x > x1) break; if (taken[i]) continue;
      const r = (c.v > 1 ? 0.6 : 0.42) * cam.s, X = sx(c.x), Y = sy(c.y + Math.sin(time * 3 + c.x) * 0.1), k = Math.abs(Math.cos(time * 2.4 + c.x * 0.7));
      g.save(); g.translate(X, Y); g.scale(Math.max(0.2, k), 1);
      g.fillStyle = c.v > 1 ? '#ffcf3a' : '#ffd84f'; g.beginPath(); g.arc(0, 0, r, 0, TAU); g.fill();
      g.strokeStyle = '#b97a0a'; g.lineWidth = r * 0.18; g.stroke();
      g.strokeStyle = 'rgba(185,122,10,.6)'; g.lineWidth = r * 0.1; g.beginPath(); g.arc(0, 0, r * 0.6, 0, TAU); g.stroke();
      if (c.v > 1) { g.fillStyle = '#b97a0a'; g.font = `700 ${r * 0.9}px Cairo,sans-serif`; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText('5', 0, r * 0.05); }
      g.fillStyle = 'rgba(255,255,255,.7)'; g.beginPath(); g.ellipse(-r * 0.3, -r * 0.35, r * 0.18, r * 0.3, -0.5, 0, TAU); g.fill();
      g.restore();
    }
  };

  const flags = (course, cp) => {
    const x0 = cam.x - W / cam.s, x1 = cam.x + W / cam.s;
    course.cps.forEach((x, i) => {
      if (i === 0 || x < x0 || x > x1) return;
      const X = sx(x), Y = sy(course.heightAt(x)), h = cam.s * 3.2;
      g.strokeStyle = INK; g.lineWidth = cam.s * 0.1; g.beginPath(); g.moveTo(X, Y); g.lineTo(X, Y - h); g.stroke();
      const wave = Math.sin(time * 5 + i) * cam.s * 0.15;
      g.fillStyle = i <= cp ? '#3cb371' : '#fff6e6';
      g.beginPath(); g.moveTo(X, Y - h); g.quadraticCurveTo(X + cam.s * 0.8, Y - h + wave, X + cam.s * 1.6, Y - h + cam.s * 0.5); g.lineTo(X, Y - h + cam.s * 1.0); g.closePath(); g.fill();
      g.strokeStyle = INK; g.lineWidth = cam.s * 0.05; g.stroke();
    });
    if (isFinite(course.finishX) && course.finishX > x0 && course.finishX < x1) {
      const X = sx(course.finishX), Y = sy(course.heightAt(course.finishX)), h = cam.s * 5, q = cam.s * 0.45;
      g.strokeStyle = INK; g.lineWidth = cam.s * 0.14; g.beginPath(); g.moveTo(X, Y); g.lineTo(X, Y - h); g.stroke();
      for (let r = 0; r < 3; r++) for (let c = 0; c < 5; c++) {
        g.fillStyle = (r + c) % 2 ? INK : '#fff6e6';
        g.fillRect(X + c * q, Y - h + r * q + Math.sin(time * 4 + c * 0.8) * q * 0.25 * (c / 4), q + 0.5, q + 0.5);
      }
    }
  };

  const particles = (dt, night) => {
    for (let i = parts.length - 1; i >= 0; i--) {
      const p = parts[i]; p.life -= dt;
      if (p.life <= 0) { parts.splice(i, 1); continue; }
      p.vy -= (p.kind === 'smoke' ? -1.2 : 9) * dt; p.vx *= 1 - dt * 1.5; p.x += p.vx * dt; p.y += p.vy * dt;
      const k = p.life / p.max, r = p.size * cam.s * (p.kind === 'smoke' ? 2 - k : 0.6 + 0.4 * k);
      g.fillStyle = p.kind === 'spark' ? `rgba(255,220,90,${k})` : hex(p.col, (p.kind === 'smoke' ? 0.35 : 0.75) * k * (night ? 0.7 : 1));
      g.beginPath(); g.arc(sx(p.x), sy(p.y), Math.max(0.5, r), 0, TAU); g.fill();
    }
  };

  const nightShade = (st, stats) => {
    const k = 3, w = Math.ceil(W / k), h = Math.ceil(H / k);
    if (!shade || shade.width !== w || shade.height !== h) { shade = document.createElement('canvas'); shade.width = w; shade.height = h; }
    const n = shade.getContext('2d');
    n.globalCompositeOperation = 'source-over'; n.clearRect(0, 0, w, h);
    n.fillStyle = 'rgba(6,10,32,.74)'; n.fillRect(0, 0, w, h);
    n.globalCompositeOperation = 'destination-out';
    const ca = Math.cos(st.a), sa = Math.sin(st.a);
    const fx = st.x + ca * stats.len * 0.5, fy = st.y + sa * stats.len * 0.5;
    const ox = sx(fx) / k, oy = sy(fy) / k, reach = cam.s * (stats.boost >= 5 ? 30 : 22) / k, spread = 0.45, dir = -st.a + 0.12;
    const gr = n.createRadialGradient(ox, oy, 0, ox, oy, reach);
    gr.addColorStop(0, 'rgba(0,0,0,1)'); gr.addColorStop(0.7, 'rgba(0,0,0,.75)'); gr.addColorStop(1, 'rgba(0,0,0,0)');
    n.fillStyle = gr;
    for (const [sp, al] of [[spread, 0.55], [spread * 0.6, 0.6]]) { // a wide soft beam and a brighter core
      n.globalAlpha = al; n.beginPath(); n.moveTo(ox, oy); n.arc(ox, oy, reach, dir - sp, dir + sp); n.closePath(); n.fill();
    }
    n.globalAlpha = 1;
    const halo = n.createRadialGradient(sx(st.x) / k, sy(st.y) / k, 0, sx(st.x) / k, sy(st.y) / k, cam.s * 4.5 / k);
    halo.addColorStop(0, 'rgba(0,0,0,.85)'); halo.addColorStop(1, 'rgba(0,0,0,0)');
    n.fillStyle = halo; n.fillRect(0, 0, w, h);
    g.drawImage(shade, 0, 0, W, H);
  };

  const draw = ({ st, course, map, night, car, stats, lv, dt }) => {
    time += dt;
    g.setTransform(dpr, 0, 0, dpr, 0, 0);
    // camera: look ahead with speed, zoom out a little when fast
    const base = H / 12.5, want = base / (1 + clamp(st.speed, 0, 40) / 70);
    const tx = st.x + clamp(st.vx * 0.35, -3, 7), ty = st.y + 1.2;
    if (!cam.init) { cam.x = tx; cam.y = ty; cam.s = want; cam.init = true; }
    const k = Math.min(1, dt * 3.5);
    cam.x += (tx - cam.x) * Math.min(1, dt * 6); cam.y += (ty - cam.y) * k; cam.s += (want - cam.s) * Math.min(1, dt * 1.2);

    sky(map, night);
    farDunes(map, night);
    flags(course, st.cp);
    ground(course, map);
    coins(course, st.taken);

    // sand thrown by spinning tyres, puffs on landing, exhaust when the turbo pulls
    st.wheels.forEach((w, i) => {
      const slip = Math.abs(w.spin - st.speed);
      if (w.touch && (st.gas || slip > 2)) {
        const n = Math.min(3, 1 + (slip + st.speed * 0.2) / 6);
        for (let j = 0; j < n; j++) emit(w.x - w.r * 0.6, w.y - w.r * 0.85, -2 - Math.random() * 4 - st.speed * 0.15, 1.5 + Math.random() * 3.5, 0.5 + Math.random() * 0.4, 0.12 + Math.random() * 0.2, map.sand.top);
      }
      if (w.touch && !lastTouch[i] && st.vy < -4) for (let j = 0; j < 14; j++) emit(w.x, w.y - w.r, (Math.random() - 0.5) * 9, Math.random() * 4, 0.7, 0.25 + Math.random() * 0.25, map.sand.ripple);
      lastTouch[i] = w.touch;
    });
    if (st.gas && stats.boost >= 2 && Math.random() < 0.5) {
      const ca = Math.cos(st.a), sa = Math.sin(st.a), ex = st.x - ca * stats.len * 0.52, ey = st.y - sa * stats.len * 0.52 - 0.35;
      emit(ex, ey, -3 - Math.random() * 2, 0.5, 0.7, 0.16, '#6b6b6b', 'smoke');
    }
    particles(dt, night);

    // the car, in metre units with y up
    g.save();
    g.translate(sx(0), sy(0)); g.scale(cam.s, -cam.s);
    D.drawCar(g, car, stats, lv, { x: st.x, y: st.y, a: st.a, wheels: st.wheels });
    g.restore();

    if (night) nightShade(st, stats);
  };

  const burst = (x, y, n, kind) => { for (let i = 0; i < n; i++) emit(x, y, (Math.random() - 0.5) * 6, Math.random() * 6, 0.5, 0.12, '#ffd84f', kind); };
  const reset = () => { cam.init = false; parts.length = 0; };

  return { resize, draw, burst, reset };
};

// A small still scene for menus: sand, sky and a car at rest.
D.drawShowroom = (canvas, car, st, lv, map, opt = {}) => {
  const g = canvas.getContext('2d'), W = canvas.clientWidth, H = canvas.clientHeight, dpr = Math.min(2, G.devicePixelRatio || 1);
  if (!W || !H) return;
  canvas.width = Math.round(W * dpr); canvas.height = Math.round(H * dpr);
  g.setTransform(dpr, 0, 0, dpr, 0, 0);
  const sk = g.createLinearGradient(0, 0, 0, H); sk.addColorStop(0, map.sky.day[0]); sk.addColorStop(1, map.sky.day[2]);
  g.fillStyle = sk; g.fillRect(0, 0, W, H);
  g.fillStyle = map.sand.far[0]; g.beginPath(); g.moveTo(0, H * 0.7);
  for (let x = 0; x <= W; x += 6) g.lineTo(x, H * 0.62 - Math.sin(x / W * 5 + 1) * H * 0.06 - Math.max(0, Math.sin(x / W * 3)) * H * 0.08);
  g.lineTo(W, H); g.lineTo(0, H); g.fill();
  const groundY = H * 0.82;
  g.fillStyle = map.sand.mid; g.fillRect(0, groundY, W, H - groundY);
  g.fillStyle = map.sand.top; g.fillRect(0, groundY - 3, W, 6);
  // scale so the biggest possible car still fits; the same scale for every car,
  // so a bigger tyre or a raised body really looks bigger
  const s = Math.min(W / 7.2, H / 3.6) * (opt.pop ? 1 + opt.pop * 0.06 : 1);
  g.fillStyle = 'rgba(60,25,10,.25)'; g.beginPath(); g.ellipse(W / 2, groundY + 2, st.len * s * 0.55, s * 0.12, 0, 0, Math.PI * 2); g.fill();
  g.save(); g.translate(W / 2, groundY); g.scale(s, -s);
  D.drawCar(g, car, st, lv, D.restPose(st, 0));
  g.restore();
};
})(typeof window !== 'undefined' ? window : globalThis);
