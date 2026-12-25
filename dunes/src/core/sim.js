// Game simulation: the car on the dunes, with planck.js (Box2D). No DOM and no drawing,
// so it runs the same in the browser, in Node tests, and later on a server for multiplayer.
// Fixed step of 1/120 s. Input is four booleans per step. Units: metres, seconds, y up.
(function (G) {
const D = G.DUNES = G.DUNES || {};
D.STEP = 1 / 120;
D.GRAVITY = 12.5; // a little stronger than Earth: snappier cartoon jumps
// Airtime pays more the longer you fly: 0.8 s gives 2, 1.5 s gives 6, 2.5 s gives 15, 4 s gives 36.
D.AIR_MIN = 0.8;
D.airPay = t => Math.round(2.6 * t ** 1.9);

D.createSim = ({ planck: pl, course, stats: st }) => {
  const V = (x, y) => new pl.Vec2(x, y);
  const world = new pl.World({ gravity: V(0, -D.GRAVITY) });
  const map = course.map;
  const CHUNK = 160; // height samples per ground body (80 m)
  const chunks = new Map(); // index -> body
  const S = {
    t: 0, cp: 0, maxX: 0, stuckT: 0, upsideT: 0, flips: 0, coins: 0, finished: false, crashed: false, airT: 0, airBest: 0,
    events: [], taken: new Uint8Array(0), input: { gas: 0, brake: 0, back: 0, fwd: 0 },
  };

  /* ---------- ground ---------- */
  const buildChunk = k => {
    if (chunks.has(k)) return;
    const i0 = k * CHUNK, i1 = Math.min(course.h.length - 1, i0 + CHUNK);
    if (i1 - i0 < 2) return;
    const pts = []; for (let i = i0; i <= i1; i++) pts.push(V(i * course.dx, course.h[i]));
    const b = world.createBody({ type: 'static' });
    b.createFixture(pl.Chain(pts, false), { friction: map.sandGrip, userData: 'ground' });
    chunks.set(k, b);
  };
  const syncGround = x => {
    course.ensure(x + 300);
    const kMax = Math.floor((course.h.length - 2) / CHUNK), kHi = Math.min(kMax, Math.floor((x + 200) / course.dx / CHUNK));
    const keep = Math.min(x, course.cps[S.cp] ?? 0) - 120;
    const kLo = course.endless ? Math.max(0, Math.floor(keep / course.dx / CHUNK)) : 0;
    for (let k = kLo; k <= (course.endless ? kHi : kMax); k++) buildChunk(k);
    if (course.endless) for (const [k, b] of chunks) if (k < kLo) { world.destroyBody(b); chunks.delete(k); }
    if (S.taken.length < course.coins.length) { const t = new Uint8Array(course.coins.length); t.set(S.taken); S.taken = t; }
  };

  // flat sand behind the start, ending in a wall, so reversing never drops off the world
  const back = world.createBody({ type: 'static' });
  back.createFixture(pl.Chain([V(-40, course.h[0] + 30), V(-40, course.h[0]), V(0, course.h[0])], false), { friction: map.sandGrip, userData: 'ground' });

  /* ---------- car ---------- */
  const L = st.len, H = st.h, R = st.wheelR, half = st.wheelbase / 2;
  const axleY = -H / 2 - (st.lift - 0.25);
  const group = -1; // car parts never collide with each other
  const chassis = world.createBody({ type: 'dynamic', angularDamping: 0.35 });
  const hullH = H * 0.72, hullArea = L * 0.96 * hullH;
  chassis.createFixture(pl.Box(L * 0.48, hullH / 2, V(0, -H / 2 + hullH / 2), 0), {
    density: st.mass * 0.88 / hullArea, friction: 0.5, filterGroupIndex: group, userData: 'body' });
  // the roof: if it touches the sand, the car has rolled over
  chassis.createFixture(pl.Box(L * 0.26, 0.12, V(-L * 0.05, H / 2 - 0.05), 0), {
    isSensor: true, filterGroupIndex: group, userData: 'roof' });
  const wheelMass = st.mass * 0.06;
  const wheels = [-1, 1].map(side => {
    const w = world.createBody({ type: 'dynamic', angularDamping: 0.05 });
    w.createFixture(pl.Circle(R), { density: wheelMass / (Math.PI * R * R), friction: st.grip, restitution: 0.05, filterGroupIndex: group, userData: 'wheel' });
    w.side = side;
    return w;
  });
  // Spring rate from the car's weight: at rest each spring carries half the body and sinks
  // about a third of its travel. (A fixed frequency made the springs far too soft for heavy
  // cars: they sat on their bump stops, wheels pushed up into the body.)
  const bodyM = chassis.getMass(), wheelM = wheels[0].getMass();
  const springM = 1 / (1 / bodyM + 1 / wheelM);            // the mass Box2D's spring acts on
  const k = (bodyM * D.GRAVITY / 2) / (st.travel * 0.33);   // newtons per metre
  const hz = Math.sqrt(k * st.spring / springM) / (2 * Math.PI);
  const damp = st.damp * 2.2; // damping is relative to the light wheel; more keeps the body from bouncing
  const joints = wheels.map(w => world.createJoint(pl.WheelJoint({
    enableMotor: true, motorSpeed: 0, maxMotorTorque: 0, frequencyHz: hz, dampingRatio: damp,
    enableLimit: true, lowerTranslation: -st.travel, upperTranslation: st.travel,
  }, chassis, w, V(w.side * half, axleY), V(0, 1))));
  // WheelJoint anchors are given in world space at creation; place bodies first.
  const place = (x, a) => {
    const y = course.heightAt(x) + R - axleY + 0.25;
    chassis.setTransform(V(x, y), a);
    chassis.setLinearVelocity(V(0, 0)); chassis.setAngularVelocity(0);
    for (const w of wheels) {
      const p = chassis.getWorldPoint(V(w.side * half, axleY));
      w.setTransform(p, 0); w.setLinearVelocity(V(0, 0)); w.setAngularVelocity(0);
    }
  };

  let roofHits = 0;
  world.on('begin-contact', c => {
    const a = c.getFixtureA().getUserData(), b = c.getFixtureB().getUserData();
    if ((a === 'roof' && b === 'ground') || (b === 'roof' && a === 'ground')) roofHits++;
  });
  world.on('end-contact', c => {
    const a = c.getFixtureA().getUserData(), b = c.getFixtureB().getUserData();
    if ((a === 'roof' && b === 'ground') || (b === 'roof' && a === 'ground')) roofHits = Math.max(0, roofHits - 1);
  });

  const touching = body => {
    for (let ce = body.getContactList(); ce; ce = ce.next) if (ce.contact.isTouching()) return true;
    return false;
  };

  const respawn = soft => {
    const x = course.cps[S.cp] ?? 6;
    place(x, Math.atan(course.slopeAt(x)));
    S.stuckT = 0; S.upsideT = 0; S.crashed = false; roofHits = 0; S.airT = 0;
    if (!course.endless) S.maxX = x; // progress is measured again from the flag
    S.events.push({ type: 'respawn', soft });
  };

  // world → rebuild joints so their local anchors match (joints were created before placing)
  syncGround(0);
  place(course.cps[0] ?? 6, 0);
  for (const j of joints) world.destroyJoint(j);
  joints.length = 0;
  for (const w of wheels) joints.push(world.createJoint(pl.WheelJoint({
    enableMotor: true, motorSpeed: 0, maxMotorTorque: 0, frequencyHz: hz, dampingRatio: damp,
    enableLimit: true, lowerTranslation: -st.travel, upperTranslation: st.travel,
  }, chassis, w, w.getPosition(), V(0, 1))));

  const inertia = chassis.getInertia();

  /* ---------- one fixed step ---------- */
  const step = () => {
    const inp = S.input, dt = D.STEP;
    const p = chassis.getPosition(), v = chassis.getLinearVelocity(), ang = chassis.getAngle();
    const grounded = wheels.map(touching), anyGround = grounded[0] || grounded[1];
    const fwdSpeed = v.x * Math.cos(ang) + v.y * Math.sin(ang);

    // engine and brakes, on both axles (four-wheel drive)
    let ms = 0, mt = st.torque * 0.03;
    if (S.finished) { ms = 0; mt = st.torque; }
    else if (inp.gas && !inp.brake) { ms = -st.vmax / R; mt = st.torque / 2; }
    else if (inp.brake) {
      if (fwdSpeed > 1.2) { ms = 0; mt = st.torque * 0.6; }
      else { ms = st.vmax * 0.35 / R; mt = st.torque * 0.4; }
    }
    for (const j of joints) { j.setMotorSpeed(ms); j.setMaxMotorTorque(mt); }

    // leaning: strong in the air, weaker on the ground
    const tilt = (inp.back ? 1 : 0) - (inp.fwd ? 1 : 0);
    if (tilt) chassis.applyTorque(tilt * inertia * st.air * (anyGround ? 2.6 : 7.5), true);

    // soft sand drags the car; big, wide tyres float over it
    const drag = map.soft * (1 - st.flotation) * st.mass * D.GRAVITY * 0.075;
    wheels.forEach((w, i) => {
      if (!grounded[i]) return;
      const wv = w.getLinearVelocity(), sp = Math.hypot(wv.x, wv.y);
      if (sp > 0.05) w.applyForceToCenter(V(-wv.x / sp * drag * Math.min(1, sp / 3), -wv.y / sp * drag * Math.min(1, sp / 3)), true);
    });

    world.step(dt, 8, 3);
    S.t += dt;

    // progress, coins, flags, finish
    const x = chassis.getPosition().x;
    syncGround(x);
    if (x > S.maxX + 0.5) { S.maxX = x; S.stuckT = 0; } else if (!S.finished) S.stuckT += dt;
    while (S.cp + 1 < course.cps.length && x >= course.cps[S.cp + 1]) { S.cp++; S.events.push({ type: 'cp', i: S.cp }); }
    const cy = chassis.getPosition().y;
    for (let i = 0; i < course.coins.length; i++) {
      const c = course.coins[i];
      if (S.taken[i] || c.x < x - 3) continue;
      if (c.x > x + 3) break;
      if (Math.hypot(c.x - x, c.y - cy) < 1.7) { S.taken[i] = 1; S.coins += c.v; S.events.push({ type: 'coin', v: c.v, x: c.x, y: c.y }); }
    }
    if (!S.finished && x >= course.finishX) { S.finished = true; S.events.push({ type: 'finish' }); }

    // airtime: the longer all wheels stay off the sand, the more it pays, paid on a clean landing
    const flying = !touching(wheels[0]) && !touching(wheels[1]);
    if (flying && !S.crashed) S.airT += dt;
    else if (S.airT > 0) {
      const t = S.airT, upright = Math.abs(Math.atan2(Math.sin(ang), Math.cos(ang))) < 1.2;
      S.airT = 0;
      if (t >= D.AIR_MIN && upright && !S.crashed) {
        const v = D.airPay(t); S.coins += v; S.airBest = Math.max(S.airBest, t);
        S.events.push({ type: 'air', t, v });
      }
    }

    // rolled over: roof on the sand, or lying upside down
    const a = ((ang % (2 * Math.PI)) + 3 * Math.PI) % (2 * Math.PI) - Math.PI;
    S.upsideT = Math.abs(a) > 1.75 && !anyGround ? 0 : Math.abs(a) > 1.75 ? S.upsideT + dt : 0;
    if (!S.crashed && !S.finished && (roofHits > 0 || S.upsideT > 0.6)) {
      S.crashed = true; S.flips++; S.events.push({ type: 'crash' });
    }
    // fell off the course or stuck on a dune it cannot climb
    if (!S.crashed && !S.finished && S.stuckT > 7) { S.events.push({ type: 'stuck' }); }
  };

  const wheelState = () => wheels.map((w, i) => {
    const p = w.getPosition(), mount = chassis.getWorldPoint(V(w.side * half, axleY + 0.0));
    return { x: p.x, y: p.y, a: w.getAngle(), r: R, touch: touching(w), spin: -w.getAngularVelocity() * R, mx: mount.x, my: mount.y };
  });

  return {
    world, course, stats: st,
    input: S.input,
    step,
    respawn,
    // everything a renderer or a network snapshot needs, as plain data
    state: () => {
      const p = chassis.getPosition(), v = chassis.getLinearVelocity();
      return {
        t: S.t, x: p.x, y: p.y, a: chassis.getAngle(), vx: v.x, vy: v.y, speed: Math.hypot(v.x, v.y),
        wheels: wheelState(), cp: S.cp, coins: S.coins, flips: S.flips, finished: S.finished, crashed: S.crashed,
        maxX: S.maxX, progress: isFinite(course.finishX) ? Math.min(1, p.x / course.finishX) : 0,
        gas: !!S.input.gas, taken: S.taken, axleY, half, airT: S.airT, airBest: S.airBest,
      };
    },
    events: () => { const e = S.events; S.events = []; return e; },
    clearStuck: () => { S.stuckT = 0; },
    groundPieces: () => chunks.size,
    suspension: () => joints.map(j => j.getJointTranslation() / st.travel), // 0 = at rest point, 1 = fully pushed up
  };
};
})(typeof window !== 'undefined' ? window : globalThis);
