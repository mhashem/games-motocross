// One end of the bike's suspension, and the tyre under it. The same sums as in Leg.java and, for the tyre, Tyre.java and ContactSolver.java: change both. Explained in docs/SUSPENSION.md.
window.LEG = (() => {
// Lengths are metres of the wheel's own travel: 0 is hanging free, `travel` is pushed in as far as it goes. s: front or rear of a bike in physics.js, in millimetres
const of = s => { const travel = s.travel / 1000, pre = s.pre / 1000, [len, stopRate, stopDamp] = s.stop, stop = len / 1000, [topRate, topDamp] = s.top, lever = s.lever[0], gain = s.lever[0] / s.lever[1] - 1;
  const ratio = x => 1 + gain * Math.max(0, x) / travel, // how much faster the shock moves here than at the start of the travel
    shock = x => x + gain * Math.max(0, x) * x / travel / 2, // how far the shock is pushed in, in millimetres of the wheel at the start of the travel
    deep = x => Math.max(0, x - travel + stop); // how deep the rubber at the end is squeezed
  const spring = x => ratio(x) * s.rate * (pre + shock(x)), stops = x => { const u = deep(x); return stopRate * u * u / stop / 2 + topRate * Math.min(0, x); };
  return { mass: s.mass, travel, lever, spring, stops,
    shaft: x => shock(x) / lever, // how far the real shock is pushed in
    energy: x => { const q = pre + shock(x), u = deep(x), o = Math.min(0, x); return s.rate * (q * q - pre * pre) / 2 + stopRate * u * u * u / stop / 6 + topRate * o * o / 2; },
    // force of the damper for each m/s; v: pushed in is +. Light where the bike rides, so the wheel can follow small bumps, and 1 + hold times as strong at the end of the travel, for landings
    damper: (x, v) => { const r = ratio(x), at = Math.max(0, x) / travel; return (v > 0 ? s.compress : s.rebound) * r * r * (1 + s.hold * at * at); },
    rubber: (x, h) => { const u = deep(x); return u > 0 ? Math.max(stopDamp * Math.min(1, u / stop), stopRate * u / stop * h / 2) : x < 0 ? topDamp : 0; }, // the same for the two rubbers, never less than what a step of h seconds needs to stay calm on them
    press: x => Math.min(1, deep(x) / stop), // how much of the rubber at the end is squeezed, 0..1, for the sound
    rest: load => { let a = -.02, b = travel; for (let i = 0; i < 50; i++) { const m = (a + b) / 2; if (spring(m) + stops(m) < load) a = m; else b = m; } return (a + b) / 2; } }; }; // where it stands still under a load

// The tyre: force per metre of squash, force per m/s, squash at which the rim is reached (mm), how stiff the rim is. depth: the largest squash in the last step; hard: the same against things that cannot move. sides: the directions, away from the wheel, in which it has pushed in this step
const tyre = ([rate, damp, mm, rim]) => { const most = mm / 1000; return { most, depth: 0, hard: 0, sides: [], slip: 0, now: 0, could: 0, wind: 0, rolled: 0, grip: null, fresh: false, pushed: 0, stiff: 0, soft: 0, worn: 0, h: 0, load: 0, going: 0, skid: 0,
  force: d => d <= 0 ? 0 : rate * d + (d > most ? rim * (d - most) : 0),
  energy: d => d <= 0 ? 0 : rate * d * d / 2 + (d > most ? rim * (d - most) ** 2 / 2 : 0),
  damping: (d, v, h) => Math.max(damp, (d + v * h > most ? rim : rate) * h / 2) }; }; // never less than what the step needs to stay calm on the rim

// How a tyre holds along the ground. hold: a row of `hold` in physics.js. The largest friction itself is the contact's; this tells how much of it is left at a given slip.
// Slip is how much faster (+) or slower (-) the tyre's surface moves than the ground under it, as a share of the faster of the two: 0 rolls freely, 1 spins on the spot, -1 is locked. Explained in docs/TYRES.md
const grip = ([slip, slide, fade, dig, build, settle, roll], calm) => ({ slip, slide, fade, dig, build, settle, roll, calm, left: z => { const u = (Math.abs(z) - slip) / fade; return u <= 0 ? 1 : slide + (1 - slide) / (1 + u * u); } });
const REST = .5; // m/s: at this speed half of the damping of a standing wheel is left
// Before every step of the game: what the last one left. In the air the tread springs back, and the slip is forgotten in a tenth of a second.
// slip: a little late, for digging loose and finding grip again both take some ground; now: the same with no delay. could: the most the ground could hold, Ns. wind: how far the tread is wound up against the rim, m, pulling forward is +. rolled: turning that rolling resistance gave the wheel, Nms.
// Only read, for the sounds: load: push of the ground into the wheel, Ns; going: speed of the axle over the ground, m/s; skid: how much faster the tyre's surface moves than that
const start = (t, d) => { t.depth = t.hard = 0; t.sides.length = 0; t.rolled = t.now = t.could = t.load = 0; if (t.soft > 0) { const s = (t.pushed - t.worn * t.wind * t.stiff) / t.soft; t.wind = t.worn * (t.wind + t.h * s); } else { t.wind = 0; t.slip *= Math.max(0, 1 - d * 10); } t.fresh = false; t.pushed = t.stiff = t.soft = 0; };

// planck.js knows only hard contacts. A body with a `tyre` gets soft ones: its contacts give way like a spring with a damper, worked out by the library's solver together with everything else,
// so the friction still is a share of the real force into the ground. Nothing else changes: without a tyre each of these does what it did.
const owner = c => c.m_fixtureA.m_body.tyre ? c.m_fixtureA.m_body : c.m_fixtureB.m_body.tyre ? c.m_fixtureB.m_body : null, first = c => !!c.m_fixtureA.m_body.tyre;
const soften = pl => { const C = pl.Contact.prototype; if (C.soft) return; C.soft = true; const init = C.initConstraint, prepare = C.initVelocityConstraint, warm = C.warmStartConstraint, solve = C.solveVelocityConstraint;
  // a tyre may sink in until well past its rim; only then is it pushed out like anything else
  C.initConstraint = function (step) { init.call(this, step); const w = owner(this); this.tyre = w && w.tyre; if (w) this[first(this) ? 'p_radiusA' : 'p_radiusB'] -= 1.5 * w.tyre.most; };
  C.initVelocityConstraint = function (step) { const t = this.tyre; if (!t) return prepare.call(this, step); const A = this.m_fixtureA, B = this.m_fixtureB, one = first(this), a = this.p_radiusA, b = this.p_radiusB; this.p_radiusA = A.m_shape.m_radius; this.p_radiusB = B.m_shape.m_radius; prepare.call(this, step);
    // the point is halfway between the two surfaces, so its distance from the wheel's middle tells the squash
    const p = this.v_points[0], n = this.v_normal, r = one ? p.rA : p.rB, along = r.x * n.x + r.y * n.y, va = A.m_body.c_velocity, vb = B.m_body.c_velocity; this.squash = one ? 2 * (this.p_radiusA - along) : 2 * (this.p_radiusB + along); this.p_radiusA = a; this.p_radiusB = b;
    this.closing = -((vb.v.x - vb.w * p.rB.y - va.v.x + va.w * p.rA.y) * n.x + (vb.v.y + vb.w * p.rB.x - va.v.y - va.w * p.rA.x) * n.y);
    if (t.ready || !t.list) { t.list = []; t.ready = false; } t.list.push(this); };
  // All contacts of the tyre are known now. Two that face the same way, as at the joint between two pieces of ground, are one tyre: they share its stiffness. Facing apart, as in the corner of a step, each has all of it.
  // When a wheel runs into something new in the middle of a step, the library goes back to that moment and solves the rest of the step again, with everything the wheel touches then. A hard contact does nothing
  // the second time, but a spring would push twice. So a tyre remembers which way it has pushed, and gives that push only once a step
  const share = (c, t, h) => { const out = first(c) ? 1 : -1, x = out * c.v_normal.x, y = out * c.v_normal.y; let all = 0, given = 0; for (const o of t.list) all += Math.max(0, (first(o) ? 1 : -1) * (x * o.v_normal.x + y * o.v_normal.y)); for (const s of t.sides) given += Math.max(0, x * s[0] + y * s[1]);
    const part = (1 - Math.min(1, given)) / Math.max(1, all), D = part * t.damping(c.squash, c.closing, h), p = c.v_points[0]; if (c.squash > t.depth) t.depth = c.squash; if (c.squash > t.hard && (first(c) ? c.m_fixtureB : c.m_fixtureA).m_body.m_invMass === 0) t.hard = c.squash;
    if (D < 1e-3) { c.give = c.push = 0; p.normalMass = 0; p.normalImpulse = p.tangentImpulse = 0; if (c.grip) bite(c, t, h, 0); } else { c.give = 1 / (h * D); c.push = part * t.force(c.squash) / D; p.normalMass = 1 / (1 / p.normalMass + c.give); if (c.grip) bite(c, t, h, Math.max(0, part * (t.force(c.squash) + t.damping(c.squash, c.closing, h) * c.closing))); } };
  // The tyre along the ground. The tread is a spring between rim and ground: it winds up as the wheel slips and unwinds as it rolls on, so a steady slip gives a steady force, and a standing wheel holds still.
  // More than `holds` times the real load it cannot give; then it slides. load: what will press on it in this step, to make the spring stiffer under more weight
  const bite = (c, t, h, load) => { const g = c.grip, p = c.v_points[0], tx = c.v_normal.y, ty = -c.v_normal.x, a = c.m_fixtureA.m_body.c_velocity, b = c.m_fixtureB.m_body.c_velocity, A = p.rA, B = p.rB, one = first(c);
    const turnA = -a.w * A.y * tx + a.w * A.x * ty, turnB = -b.w * B.y * tx + b.w * B.x * ty, over = (b.v.x - a.v.x) * tx + (b.v.y - a.v.y) * ty + turnB - turnA, face = one ? -turnA : turnB, fast = Math.max(Math.abs(face), Math.abs(over - face));
    t.grip = g; t.load += p.normalImpulse; if (!t.fresh) { t.fresh = true; t.h = h; t.now = -over / Math.max(fast, g.calm); t.going = over - face; t.skid = -over; t.slip = (t.slip - h * over / g.dig) / (1 + h * Math.max(fast, g.calm) / g.dig); }
    const K = c.v_friction * load / (g.slip * g.build), worn = 1 / (1 + h * fast / g.build), D = K * worn * h + K * g.settle / (1 + fast * fast / (REST * REST)); c.holds = c.v_friction * g.left(t.slip); c.rolling = 0; c.drag = g.roll * (one ? Math.hypot(A.x, A.y) : Math.hypot(B.x, B.y));
    if (h * D < 1e-6) { c.slack = c.wound = 0; p.tangentMass = 0; p.tangentImpulse = 0; c.drag = 0; return; }
    c.slack = 1 / (h * D); c.wound = K * worn * t.wind / D; p.tangentMass = 1 / (1 / p.tangentMass + c.slack); t.pushed += p.tangentImpulse; t.could += c.holds * p.normalImpulse; t.stiff += h * K; t.soft += h * D; t.worn = worn; };
  // One round of the solver for a tyre: first the load, then the push along the ground, which so never passes what this load can hold, then the rolling resistance, which only ever slows the wheel down
  const turn = (c, t) => { const p = c.v_points[0], mA = c.v_invMassA, mB = c.v_invMassB, iA = c.v_invIA, iB = c.v_invIB, nx = c.v_normal.x, ny = c.v_normal.y, ax = p.rA.x, ay = p.rA.y, bx = p.rB.x, by = p.rB.y, a = c.m_fixtureA.m_body.c_velocity, b = c.m_fixtureB.m_body.c_velocity, vA = a.v, vB = b.v; let wA = a.w, wB = b.w;
    let dx = vB.x - wB * by - vA.x + wA * ay, dy = vB.y + wB * bx - vA.y - wA * ax, was = p.normalImpulse, now = Math.max(0, was - p.normalMass * (dx * nx + dy * ny - c.push + c.give * was)), l = now - was, X = nx * l, Y = ny * l; p.normalImpulse = now; t.could += c.holds * l; t.load += l;
    vA.x -= X * mA; vA.y -= Y * mA; wA -= iA * (ax * Y - ay * X); vB.x += X * mB; vB.y += Y * mB; wB += iB * (bx * Y - by * X);
    dx = vB.x - wB * by - vA.x + wA * ay; dy = vB.y + wB * bx - vA.y - wA * ax; was = p.tangentImpulse; let most = c.holds * p.normalImpulse; now = Math.max(-most, Math.min(most, was - p.tangentMass * (dx * ny - dy * nx - c.wound + c.slack * was))); l = now - was; X = ny * l; Y = -nx * l; p.tangentImpulse = now; t.pushed += l;
    vA.x -= X * mA; vA.y -= Y * mA; wA -= iA * (ax * Y - ay * X); vB.x += X * mB; vB.y += Y * mB; wB += iB * (bx * Y - by * X);
    was = c.rolling; most = c.drag * p.normalImpulse; now = Math.max(-most, Math.min(most, was + (wA - wB) / (iA + iB))); l = now - was; c.rolling = now; wA -= iA * l; wB += iB * l; t.rolled += first(c) ? -l : l; a.w = wA; b.w = wB; };
  const all = (t, h) => { for (const c of t.list) share(c, t, h); for (const c of t.list) if (c.squash > 0) { const out = first(c) ? 1 : -1; t.sides.push([out * c.v_normal.x, out * c.v_normal.y]); } };
  // Before anything pushes in this step, so the slip is the one the last step left. In the rest of a broken step the library has no such moment, and nothing has pushed yet when the first contact is solved
  C.warmStartConstraint = function (step) { const t = this.tyre; if (t && !t.ready) { t.ready = true; all(t, step.dt); } warm.call(this, step); };
  C.solveVelocityConstraint = function (step) { const t = this.tyre; if (t) { if (!t.ready) { t.ready = true; all(t, step.dt); } if (this.grip) return turn(this, t); const p = this.v_points[0]; p.velocityBias = this.push - this.give * p.normalImpulse; } solve.call(this, step); }; };
return { of, tyre, grip, start, soften }; })();
