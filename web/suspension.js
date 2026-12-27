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
    rest: load => { let a = -.02, b = travel; for (let i = 0; i < 50; i++) { const m = (a + b) / 2; if (spring(m) + stops(m) < load) a = m; else b = m; } return (a + b) / 2; } }; }; // where it stands still under a load

// The tyre: force per metre of squash, force per m/s, squash at which the rim is reached (mm), how stiff the rim is. depth: the largest squash in the last step. sides: the directions, away from the wheel, in which it has pushed in this step
const tyre = ([rate, damp, mm, rim]) => { const most = mm / 1000; return { most, depth: 0, sides: [],
  force: d => d <= 0 ? 0 : rate * d + (d > most ? rim * (d - most) : 0),
  energy: d => d <= 0 ? 0 : rate * d * d / 2 + (d > most ? rim * (d - most) ** 2 / 2 : 0),
  damping: (d, v, h) => Math.max(damp, (d + v * h > most ? rim : rate) * h / 2) }; }; // never less than what the step needs to stay calm on the rim

// planck.js knows only hard contacts. A body with a `tyre` gets soft ones: its contacts give way like a spring with a damper, worked out by the library's solver together with everything else,
// so the friction still is a share of the real force into the ground. Nothing else changes: without a tyre each of these does what it did.
const owner = c => c.m_fixtureA.m_body.tyre ? c.m_fixtureA.m_body : c.m_fixtureB.m_body.tyre ? c.m_fixtureB.m_body : null, first = c => !!c.m_fixtureA.m_body.tyre;
const soften = pl => { const C = pl.Contact.prototype; if (C.soft) return; C.soft = true; const init = C.initConstraint, prepare = C.initVelocityConstraint, solve = C.solveVelocityConstraint;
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
    const part = (1 - Math.min(1, given)) / Math.max(1, all), D = part * t.damping(c.squash, c.closing, h), p = c.v_points[0]; if (c.squash > t.depth) t.depth = c.squash;
    if (D < 1e-3) { c.give = c.push = 0; p.normalMass = 0; p.normalImpulse = p.tangentImpulse = 0; } else { c.give = 1 / (h * D); c.push = part * t.force(c.squash) / D; p.normalMass = 1 / (1 / p.normalMass + c.give); } };
  const all = (t, h) => { for (const c of t.list) share(c, t, h); for (const c of t.list) if (c.squash > 0) { const out = first(c) ? 1 : -1; t.sides.push([out * c.v_normal.x, out * c.v_normal.y]); } };
  C.solveVelocityConstraint = function (step) { const t = this.tyre; if (t) { if (!t.ready) { t.ready = true; all(t, step.dt); } const p = this.v_points[0]; p.velocityBias = this.push - this.give * p.normalImpulse; } solve.call(this, step); }; };
return { of, tyre, soften }; })();
