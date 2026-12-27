// The app: screens, landscape layout, touch and keys, saving, the garage, sound, and the main loop.
// Game rules live in src/core, drawing in src/render, numbers in src/data.
{
const D = window.DUNES, pl = window.planck;
const $ = id => document.getElementById(id);
const app = $('app');

/* ---------- saving ---------- */
const KEY = 'dunebash';
const START_COINS = 2000; // for now: a new player can try the garage straight away
const fresh = () => ({ v: 1, c: START_COINS, g2k: 1, car: 'shas', own: { shas: 1 }, up: {}, lv: {}, en: {}, far: {}, snd: 1 });
let S = fresh();
const load = (data) => {
  let raw = null;
  try { raw = JSON.parse(localStorage.getItem(KEY)); } catch (e) {}
  raw = raw || (data && data.save) || null;
  if (raw && raw.v === 1) {
    S = Object.assign(fresh(), raw);
    if (!raw.g2k) { S.c = Math.max(S.c, START_COINS); S.g2k = 1; } // saves from the first draft get the new start too
    S.far = S.far || {};
  }
};
const save = () => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch (e) {} };
const lvOf = id => S.up[id] || (S.up[id] = { turbo: 0, susp: 0, arms: 0, wheels: 0 });
const curCar = () => D.carById(S.car);

/* ---------- landscape: if the screen is held upright, turn the whole game sideways ---------- */
let VW = 0, VH = 0;
const layout = () => {
  const w = innerWidth, h = innerHeight, rot = h > w;
  VW = rot ? h : w; VH = rot ? w : h;
  app.style.width = VW + 'px'; app.style.height = VH + 'px';
  app.style.transform = rot ? `rotate(90deg) translate(0,-${w}px)` : 'none';
  if (game) game.scene.resize(VW, VH, Math.min(2, devicePixelRatio || 1) * game.res);
  if (cur === 'home') drawHome();
  if (cur === 'garage') drawGarage();
};
addEventListener('resize', layout);
addEventListener('orientationchange', () => setTimeout(layout, 200));

/* ---------- screens ---------- */
let cur = 'home';
const show = id => {
  cur = id;
  for (const s of document.querySelectorAll('.screen')) s.classList.toggle('on', s.id === id);
  for (const e of document.querySelectorAll('[data-coins]')) e.textContent = S.c;
  if (id === 'home') drawHome();
  if (id === 'maps') drawMaps();
  if (id === 'garage') drawGarage();
};
for (const b of document.querySelectorAll('[data-back]')) b.onclick = () => show('home');
$('goMaps').onclick = () => show('maps');
$('goGarage').onclick = () => show('garage');
$('full').onclick = async () => {
  try { await document.documentElement.requestFullscreen(); } catch (e) {}
  try { await screen.orientation.lock('landscape'); } catch (e) {}
  layout();
};

const drawHome = () => {
  const car = curCar(), lv = lvOf(car.id);
  D.drawShowroom($('homeCv'), car, D.computeStats(car, lv), lv, D.MAPS[0]);
  $('homeCv').style.transform = 'translateX(-22%)';
  $('homeCar').textContent = car.name;
};

/* ---------- maps ---------- */
const best = (id, night) => S.lv[id + (night ? '-n' : '-d')];
const starTxt = r => { const m = r ? r.m : 0; return [1, 2, 4].map(b => m & b ? '<b>★</b>' : '★').join(''); };
const drawMaps = () => {
  $('mapList').innerHTML = D.MAPS.map(m => {
    const d = best(m.id, 0), n = best(m.id, 1), e = S.en[m.id];
    return `<article class="map">
      <div class="art" style="background:linear-gradient(${m.sky.day[0]},${m.sky.day[2]} 55%,${m.sand.top} 56%,${m.sand.deep})"><span>${m.place}</span></div>
      <div class="body"><h3>${m.name}</h3>
        <div class="meta"><span>صعوبة ${'●'.repeat(m.stars)}${'○'.repeat(Math.max(0, 5 - m.stars))}</span><span class="stars">${starTxt(d)} ${starTxt(n)}</span></div>
        <div class="go">
          <button data-map="${m.id}" data-n="0">نهار<small>${d && d.t ? d.t.toFixed(1) + ' ث' : '&nbsp;'}</small></button>
          <button class="night" data-map="${m.id}" data-n="1">ليل<small>${n && n.t ? n.t.toFixed(1) + ' ث' : '&nbsp;'}</small></button>
          <button class="free" data-map="${m.id}" data-free="1">تطعيس حر<small>${e ? e + ' م' : '&nbsp;'}</small></button>
        </div></div></article>`;
  }).join('');
  for (const b of $('mapList').querySelectorAll('button')) b.onclick = () => start(b.dataset.map, b.dataset.free ? 'endless' : 'level', b.dataset.n === '1');
};

/* ---------- garage ---------- */
let pop = 0, popT = 0;
const drawGarage = () => {
  const car = curCar(), lv = lvOf(car.id), st = D.computeStats(car, lv), owned = !!S.own[car.id];
  D.drawShowroom($('garageCv'), car, st, lv, D.MAPS[1], { pop });
  $('bars').innerHTML = D.statBars(st).map(b => `<span>${b.name}</span><div class="bar"><i style="width:${Math.round(8 + b.v * 92)}%"></i></div>`).join('');
  $('carList').innerHTML = D.CARS.map(c => `<button class="carchip ${c.id === S.car ? 'sel' : ''}" data-car="${c.id}">${c.name}<small>${S.own[c.id] ? 'عندك' : c.price + ' ●'}</small></button>`).join('');
  for (const b of $('carList').querySelectorAll('button')) b.onclick = () => { S.car = b.dataset.car; save(); drawGarage(); };
  const ups = $('ups');
  if (!owned) {
    ups.innerHTML = `<div class="carbuy"><span><b>${car.name}</b><br><small>اشتريها لتطوّرها وتطعّس فيها</small></span>
      <button class="main" id="buyCar" ${S.c < car.price ? 'disabled' : ''}>${car.price} ●</button></div>`;
    $('buyCar').onclick = () => { if (S.c < car.price) return; S.c -= car.price; S.own[car.id] = 1; save(); sfx('buy'); bump(); show('garage'); };
    return;
  }
  ups.innerHTML = D.UPGRADES.map(u => {
    const l = lv[u.id], price = D.upgradePrice(car, u.id, l);
    return `<div class="up"><h3>${u.name}</h3>
      <button class="${price != null && S.c >= price ? 'buy' : ''}" data-up="${u.id}" ${price == null || S.c < price ? 'disabled' : ''}>${price == null ? 'كامل' : price + ' <i class="coin"></i>'}</button>
      <div class="pips">${Array.from({ length: D.MAX_LEVEL }, (_, i) => `<i class="${i < l ? 'on' : ''}"></i>`).join('')}</div>
      <p>${u.what}</p></div>`;
  }).join('');
  for (const b of ups.querySelectorAll('button')) b.onclick = () => {
    const id = b.dataset.up, l = lv[id], price = D.upgradePrice(car, id, l);
    if (price == null || S.c < price) return;
    S.c -= price; lv[id] = l + 1; save(); sfx('buy'); bump(); show('garage');
  };
};
const bump = () => { // the car jumps a little when it gets something new
  popT = performance.now();
  const tick = () => { const k = (performance.now() - popT) / 380; pop = k < 1 ? Math.sin(k * Math.PI) : 0; if (cur === 'garage') D.drawShowroom($('garageCv'), curCar(), D.computeStats(curCar(), lvOf(S.car)), lvOf(S.car), D.MAPS[1], { pop }); if (k < 1) requestAnimationFrame(tick); };
  requestAnimationFrame(tick);
};

/* ---------- sound (WebAudio, made in code) ---------- */
let ac = null, eng = null;
const audio = () => {
  if (ac || !S.snd) return;
  try {
    ac = new (window.AudioContext || window.webkitAudioContext)();
    const o1 = ac.createOscillator(), o2 = ac.createOscillator(), wh = ac.createOscillator(), f = ac.createBiquadFilter(), gn = ac.createGain(), wg = ac.createGain();
    o1.type = 'sawtooth'; o2.type = 'square'; wh.type = 'sine'; f.type = 'lowpass'; f.frequency.value = 600; gn.gain.value = 0; wg.gain.value = 0;
    o1.connect(f); o2.connect(f); f.connect(gn); gn.connect(ac.destination); wh.connect(wg); wg.connect(ac.destination);
    o1.start(); o2.start(); wh.start();
    eng = { o1, o2, wh, gn, wg, f };
  } catch (e) { ac = null; }
};
const engineSound = (st, stats, on) => {
  if (!eng) return;
  const t = ac.currentTime, rpm = 38 + Math.min(1, Math.abs(st.wheels[1].spin) / stats.vmax) * 70;
  eng.o1.frequency.setTargetAtTime(rpm, t, 0.05); eng.o2.frequency.setTargetAtTime(rpm * 0.5, t, 0.05);
  eng.gn.gain.setTargetAtTime(on ? (st.gas ? 0.09 : 0.04) : 0, t, 0.08);
  eng.wg.gain.setTargetAtTime(on && st.gas && stats.boost ? 0.006 * stats.boost : 0, t, 0.15);
  eng.wh.frequency.setTargetAtTime(1500 + rpm * 15, t, 0.1);
};
const sfx = kind => {
  if (!ac || !S.snd) return;
  const t = ac.currentTime, o = ac.createOscillator(), gn = ac.createGain();
  o.connect(gn); gn.connect(ac.destination);
  const [f0, f1, d, type, vol] = { coin: [880, 1320, 0.12, 'square', 0.05], buy: [520, 1040, 0.25, 'triangle', 0.12], crash: [160, 40, 0.5, 'sawtooth', 0.15], cp: [660, 990, 0.3, 'triangle', 0.1], win: [520, 1560, 0.7, 'triangle', 0.12] }[kind] || [440, 440, 0.1, 'sine', 0.05];
  o.type = type; o.frequency.setValueAtTime(f0, t); o.frequency.exponentialRampToValueAtTime(f1, t + d);
  gn.gain.setValueAtTime(vol, t); gn.gain.exponentialRampToValueAtTime(0.001, t + d);
  o.start(t); o.stop(t + d + 0.02);
};
const sndBtn = () => { $('snd').textContent = S.snd ? '🔊' : '🔇'; };
$('snd').onclick = () => { S.snd = S.snd ? 0 : 1; save(); sndBtn(); if (!S.snd && eng) eng.gn.gain.value = 0; if (S.snd) audio(); };
addEventListener('pointerdown', audio, { once: false, capture: true });

/* ---------- input ---------- */
const keys = { gas: 0, brake: 0, back: 0, fwd: 0 };
for (const b of document.querySelectorAll('[data-k]')) {
  const k = b.dataset.k;
  const on = e => { e.preventDefault(); try { b.setPointerCapture(e.pointerId); } catch (er) {} keys[k] = 1; b.classList.add('down'); };
  const off = e => { keys[k] = 0; b.classList.remove('down'); };
  b.addEventListener('pointerdown', on); b.addEventListener('pointerup', off); b.addEventListener('pointercancel', off); b.addEventListener('lostpointercapture', off);
  b.addEventListener('contextmenu', e => e.preventDefault());
}
const KEYMAP = { ArrowRight: 'gas', KeyD: 'gas', ArrowLeft: 'brake', KeyA: 'brake', ArrowUp: 'back', KeyW: 'back', ArrowDown: 'fwd', KeyS: 'fwd' };
addEventListener('keydown', e => {
  if (KEYMAP[e.code]) { keys[KEYMAP[e.code]] = 1; e.preventDefault(); }
  if (e.code === 'Escape' && game) togglePause();
  if (e.code === 'KeyR' && game) restart();
});
addEventListener('keyup', e => { if (KEYMAP[e.code]) keys[KEYMAP[e.code]] = 0; });

/* ---------- distance records: each new distance pays a bonus the first time ---------- */
const MILES = [100, 250, 500, 750, 1000, 1500, 2000, 2500, 3000, 4000, 5000, 6000, 8000, 10000];
const mileBonus = m => Math.round(m / 2);
const checkMiles = (g, metres) => {
  const prev = S.far[g.map.id] || 0;
  if (metres <= prev) return;
  for (const m of MILES) if (m > prev && m <= metres) {
    const b = mileBonus(m); S.c += b; g.bonus += b;
    toast(`أول مرة ${m} متر!`, `+${b} بونص`, 1800); sfx('win');
  }
  S.far[g.map.id] = metres; save();
};

/* ---------- a run ---------- */
let game = null;
const toast = (txt, sub, ms = 1200) => {
  const t = $('toast'); t.innerHTML = txt + (sub ? `<small>${sub}</small>` : ''); t.classList.add('on');
  clearTimeout(toast.h); toast.h = setTimeout(() => t.classList.remove('on'), ms);
};

const start = (mapId, mode, night) => {
  audio();
  const map = D.mapById(mapId), car = curCar(), lv = { ...lvOf(car.id) };
  const course = D.makeCourse(map, mode), stats = D.computeStats(car, lv);
  const sim = D.createSim({ planck: pl, course, stats });
  const scene = game && game.scene || D.createScene($('gameCv'));
  scene.reset();
  game = { map, car, lv, course, stats, sim, scene, mode, night, res: game ? game.res : 1, slow: 0, acc: 0, last: 0, paused: false, over: false, crashT: -1, banked: 0, bonus: 0, far: 0, airShown: 0 };
  show('play');
  scene.resize(VW, VH, Math.min(2, devicePixelRatio || 1) * game.res);
  $('prog').style.display = mode === 'level' ? '' : 'none';
  $('dist').style.display = mode === 'level' ? 'none' : '';
  $('prog').innerHTML = '<i></i>' + (mode === 'level' ? course.cps.slice(1).map(x => `<b style="left:${(x / course.finishX * 100).toFixed(1)}%"></b>`).join('') : '');
  $('pauseV').classList.remove('on'); $('endV').classList.remove('on');
  toast(map.name, mode === 'level' ? (night ? 'بالليل' : 'وصّل للعلم') : 'روح لأبعد ما فيك', 1600);
  requestAnimationFrame(loop);
};
const restart = () => { if (!game) return; bank(); start(game.map.id, game.mode, game.night); };
const bank = () => { // coins collected so far go to the wallet
  if (!game) return;
  const s = game.sim.state(), add = s.coins - game.banked;
  if (add > 0) { S.c += add; game.banked = s.coins; save(); }
};
const togglePause = () => { if (!game || game.over) return; game.paused = !game.paused; $('pauseV').classList.toggle('on', game.paused); if (!game.paused) { game.last = 0; requestAnimationFrame(loop); } };
$('pause').onclick = togglePause; $('resume').onclick = togglePause; $('restart').onclick = restart;
$('quit').onclick = () => { bank(); game.over = true; engineSound(game.sim.state(), game.stats, false); $('pauseV').classList.remove('on'); game = null; show('maps'); };

const finish = (kind) => {
  const g = game; g.over = true; bank();
  const s = g.sim.state(), m = g.map;
  engineSound(s, g.stats, false);
  let html = '';
  if (g.mode === 'level' && kind === 'finish') {
    const key = m.id + (g.night ? '-n' : '-d'), prev = S.lv[key] || { m: 0, t: 0 };
    const stars = 1 | (s.t <= m.time ? 2 : 0) | (s.flips === 0 ? 4 : 0);
    const first = !(prev.m & 1), reward = Math.round(m.reward * (g.night ? 1.5 : 1) * (first ? 1 : 0.3));
    S.c += reward; S.lv[key] = { m: prev.m | stars, t: prev.t ? Math.min(prev.t, s.t) : s.t }; save();
    sfx('win');
    html = `<h2>وصلت!</h2><div class="big-stars">${[1, 2, 4].map(b => stars & b ? '<b>★</b>' : '★').join('')}</div>
      <div class="facts"><span><b>${s.t.toFixed(1)}</b>ثانية (الهدف ${m.time})</span><span><b>${s.flips}</b>قلبات</span><span><b>${s.coins + reward + g.bonus}</b>عملة${first ? '' : ' (جايزة مخفّضة)'}</span>${s.airBest ? `<span><b>${s.airBest.toFixed(1)} ث</b>أطول طيران</span>` : ''}</div>
      <div class="row"><button class="main" id="eNext">الخريطة الجاية</button><button id="eGarage">الكراج</button><button id="eAgain">مرة تانية</button></div>`;
  } else {
    const metres = Math.max(0, Math.round(s.maxX - 6)), bonus = Math.floor(metres / 50), was = S.en[m.id] || 0;
    S.c += bonus; if (metres > was) S.en[m.id] = metres; save();
    html = `<h2>${kind === 'stuck' ? 'علقت بالرمل' : 'انقلبت!'}</h2>
      <div class="facts"><span><b>${metres} م</b>${metres > was ? 'أحسن مسافة!' : 'أحسن: ' + was + ' م'}</span><span><b>${s.coins + bonus + g.bonus}</b>عملة</span>${s.airBest ? `<span><b>${s.airBest.toFixed(1)} ث</b>أطول طيران</span>` : ''}</div>
      <p class="hint">طوّر التيربو والكفرات لتطلع طعوس أعلى.</p>
      <div class="row"><button class="main" id="eAgain">مرة تانية</button><button id="eGarage">الكراج</button><button id="eMaps">الخرائط</button></div>`;
  }
  $('endCard').innerHTML = html; $('endV').classList.add('on');
  const on = (id, f) => { const b = $(id); if (b) b.onclick = f; };
  on('eAgain', () => start(m.id, g.mode, g.night));
  on('eGarage', () => { game = null; $('endV').classList.remove('on'); show('garage'); });
  on('eMaps', () => { game = null; $('endV').classList.remove('on'); show('maps'); });
  on('eNext', () => { const i = D.MAPS.indexOf(m); game = null; $('endV').classList.remove('on'); if (i + 1 < D.MAPS.length) start(D.MAPS[i + 1].id, 'level', false); else show('maps'); });
};

const loop = now => {
  const g = game; if (!g || g.paused || g.over) return;
  const dt = g.last ? Math.min(0.05, (now - g.last) / 1000) : 1 / 60; g.last = now;
  const sim = g.sim;
  Object.assign(sim.input, g.crashT >= 0 ? { gas: 0, brake: 0, back: 0, fwd: 0 } : keys);
  g.acc += dt;
  while (g.acc >= D.STEP) { sim.step(); g.acc -= D.STEP; }
  for (const e of sim.events()) {
    if (e.type === 'coin') { sfx('coin'); g.scene.burst(e.x, e.y, 6, 'spark'); }
    if (e.type === 'cp') { sfx('cp'); toast('علم!', '', 800); }
    if (e.type === 'air') { sfx('coin'); toast(`طيران ${e.t.toFixed(1)} ثانية`, `+${e.v}`, 1100); }
    if (e.type === 'finish') { setTimeout(() => game === g && finish('finish'), 900); }
    if (e.type === 'crash') {
      sfx('crash');
      if (g.mode === 'endless') { setTimeout(() => game === g && finish('crash'), 900); g.crashT = 0; }
      else { toast('انقلبت!', 'رجعناك عالعلم', 1100); g.crashT = 0; }
    }
    if (e.type === 'stuck') {
      if (g.mode === 'endless') { g.crashT = 0; finish('stuck'); return; }
      sim.respawn(true); toast('الطعس عالي عليك', 'خذ قوة أكتر من بعيد، أو طوّر بالكراج', 2600);
    }
  }
  if (g.crashT >= 0) { g.crashT += dt; if (g.crashT > 1 && g.mode === 'level') { sim.respawn(false); g.crashT = -1; } }
  const st = sim.state();
  g.scene.draw({ st, course: g.course, map: g.map, night: g.night, car: g.car, stats: g.stats, lv: g.lv, dt });
  engineSound(st, g.stats, true);
  if (g.mode === 'level') $('prog').firstChild.style.width = (st.progress * 100).toFixed(1) + '%';
  else $('dist').textContent = Math.max(0, Math.round(st.x - 6)) + ' م';
  $('runCoins').textContent = st.coins + g.bonus;
  const far = Math.round(st.x - 6); if (far > g.far + 5) { g.far = far; checkMiles(g, far); }
  const air = $('air'); if (st.airT > 0.5) { air.textContent = `بالهوا ${st.airT.toFixed(1)} ث  +${D.airPay(st.airT)}`; air.classList.add('on'); } else air.classList.remove('on');
  // keep it smooth on slow phones: lower the drawing resolution if frames run long
  g.slow = g.slow * 0.95 + (dt > 0.024 ? 0.05 : 0);
  if (g.slow > 0.6 && g.res > 0.55) { g.res -= 0.15; g.slow = 0; g.scene.resize(VW, VH, Math.min(2, devicePixelRatio || 1) * g.res); }
  requestAnimationFrame(loop);
};
document.addEventListener('visibilitychange', () => { if (document.hidden && game && !game.paused && !game.over) togglePause(); });

/* ---------- boot ---------- */
const boot = data => {
  load(data); sndBtn(); layout(); show('home');
  window.claude?.hot?.snapshot?.(() => ({ save: S }));
  if (window.onDunes) window.onDunes({ D, S: () => S, start, show, keys, game: () => game, save });
};
if (!pl) document.body.innerHTML = '<p style="color:#fff;padding:20px">ما قدرت حمّل محرك الفيزياء.</p>';
else window.claude?.hot?.ready ? window.claude.hot.ready(boot) : boot(window.claude?.hot?.data ?? {});
}
