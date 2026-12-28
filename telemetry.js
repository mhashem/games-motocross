// Telemetry: what the physics did, written down at every step of 1/120 s. Off in normal play; the engine then only asks "is a recorder on?".
// This file is the source of the table of fields: tools/export-data.mjs copies it to TeleFields.java. Telemetry.java does the same sums as recorder() below: change both. Explained in docs/TELEMETRY.md.
window.TELE = (() => {
const VERSION = 5;
// name, unit, rounding in stored files, what it is and its sign, how it is obtained. Order matters: both games write in this order.
const FIELDS = [
  ['step', '', 1, 'number of the step, from 1', 'counted'],
  ['time', 's', 1e-5, 'time since the recording began', 'step / 120'],
  ['x', 'm', 1e-5, 'bike, along the track: the point halfway between the axles', 'body position'],
  ['y', 'm', 1e-5, 'the same point, height; up is +', 'body position'],
  ['angle', 'rad', 1e-5, 'how far the bike is turned; nose up is +', 'body angle'],
  ['vx', 'm/s', 1e-4, 'speed of the bike\'s centre of mass, forward is +. Since v2 without the rider', 'body velocity'],
  ['vy', 'm/s', 1e-4, 'the same, up is +', 'body velocity'],
  ['turn', 'rad/s', 1e-4, 'how fast the bike turns; nose rising is +', 'body angular velocity'],
  ...['rear', 'front'].flatMap(w => [
    [w + '_x', 'm', 1e-5, `${w} wheel, along the track`, 'body position'],
    [w + '_y', 'm', 1e-5, `${w} wheel, height`, 'body position'],
    [w + '_spin', 'rad/s', 1e-3, `how fast the ${w} wheel turns; rolling forward is -`, 'body angular velocity'],
    [w + '_travel', 'm', 1e-6, `${w} suspension: how far the wheel is pushed into the bike from where it hangs free; pushed in is +`, 'wheel\'s place in the bike\'s own axes'],
    [w + '_travel_v', 'm/s', 1e-4, 'how fast that changes; going in is +', 'velocity of the wheel against the bike, along the bike\'s own up'],
    [w + '_spring', 'N', 1e-2, 'force of the spring with its damper, on the wheel, along the bike\'s own up; pushing wheel and bike apart is -', 'the joint\'s spring impulse / step, less the stops'],
    [w + '_stop', 'N', 1e-2, 'force of the rubber stops at both ends of the travel, with their damping; same sign: the one at the end of the travel is -', 'the leg\'s own sums'],
    [w + '_touch', '', 1, '1: the wheel touches something fixed', 'the contact list, as the game asks it'],
    [w + '_ground', 'code', 1, 'ground under the wheel, a code from GROUNDS; also in the air', 'the zone, or wood under the wheel'],
    [w + '_grip', '', 1e-4, 'largest friction allowed: force along the ground / force into it; 0 without contact. Since v3 what is left of it at this slip', 'friction of the contact, times the tyre\'s curve'],
    [w + '_load', 'N', 1e-2, 'force of the ground pressing on the wheel, 0 or more', 'sum of normal impulses / step'],
    [w + '_push', 'N', 1e-2, 'force of the ground along the ground; pushing the bike forward is +', 'sum of tangent impulses / step'],
    [w + '_slip', 'm/s', 1e-4, 'speed of the tyre\'s surface over the ground: spinning faster than the ground is +, locked is -; 0 without contact', '-spin x radius - speed of the axle along the ground'],
    [w + '_ratio', '', 1e-4, 'slip / the larger of axle speed and surface speed, never less than 0.5 m/s, so it stays calm near standstill; 0 without contact', 'from the slip']]),
  ['body_load', 'N', 1e-2, 'force of the ground pressing on the belly or the helmet', 'sum of normal impulses / step'],
  ['rider_mass', 'kg', 1e-4, 'mass of the part of the rider that moves: hips, chest, arms, head. 0 before v2: he was part of the bike\'s mass', 'constant'],
  ['rider_x', 'm', 1e-5, 'where that mass is. Before v2: the centre of mass of bike and rider as one piece, without the wheels', 'the rider\'s place'],
  ['rider_y', 'm', 1e-5, 'the same, height', 'the rider\'s place'],
  ['mass_x', 'm', 1e-5, 'centre of mass of everything: bike, rider and wheels', 'weighted mean of the bodies'],
  ['mass_y', 'm', 1e-5, 'the same, height', 'weighted mean of the bodies'],
  ['rpm', 'rpm', 1e-1, 'engine speed', 'SOUND.motor'],
  ['gear', '', 1, 'gear, 1 is first; 0: belt drive', 'SOUND.motor'],
  ['offer', 'Nm', 1e-4, 'the most torque the engine lets the rear wheel have now', 'largest torque of the rear motor, while it drives'],
  ['drive', 'Nm', 1e-4, 'torque of the engine on the rear wheel, forward is +', 'motor impulse of the rear joint / step, while it drives'],
  ['rear_brake', 'Nm', 1e-4, 'torque holding the rear wheel back: brake, or the engine\'s drag with nothing pressed; against rolling forward is +', 'the same impulse, while it does not drive'],
  ['front_brake', 'Nm', 1e-4, 'torque holding the front wheel back: brake, or with four driven wheels its part of the engine\'s drag; against rolling forward is +', 'the same impulse, while it does not drive'],
  ['gas', '', 1, 'gas button, 0 or 1', 'input'], ['brake', '', 1, 'brake button, 0 or 1', 'input'],
  ['lean', '', 1, 'lean buttons: forward 1, back -1', 'input'],
  ['mud', '', 1e-4, 'mud stuck to the bike, 0 to 1; takes up to 20% of the engine\'s pull', 'game state'],
  ['air', 's', 1e-4, 'time since a wheel last touched', 'game state'],
  ['awake', '', 1, '0: the library has put the bike to sleep and moves nothing', 'body state'],
  // energy held, J
  ['e_move', 'J', 1e-3, 'energy of moving, bike, wheels and rider', 'mass x speed² / 2'],
  ['e_turn', 'J', 1e-3, 'energy of turning, bike and wheels', 'inertia x turn² / 2'],
  ['e_height', 'J', 1e-3, 'energy of height, from y = 0', 'mass x gravity x height'],
  ['e_spring', 'J', 1e-3, 'energy stored in the springs and stops of the suspension', 'the sum of their force over the travel'],
  // energy moved since the recording began, J
  ['w_engine', 'J', 1e-3, 'work of the engine since the start; + added', 'motor impulse x mean turning speed of the wheel against the bike'],
  ['l_damper', 'J', 1e-3, 'lost in the suspension\'s dampers since the start; + lost', 'damping force x travel speed'],
  ['l_slip', 'J', 1e-3, 'lost along the ground by the tyres: sliding and spinning', 'tangent impulse x mean speed at the contact'],
  ['l_hit', 'J', 1e-3, 'lost into the ground by the tyres: what a squashed tyre does not give back. In v0 the tyres were hard, and every bump was a hit', 'normal impulse x mean speed at the contact, less what the tyre holds'],
  ['l_body', 'J', 1e-3, 'lost by the belly or the helmet on the ground', 'both impulses x mean speed at the contact'],
  ['l_brake', 'J', 1e-3, 'lost in the brakes, and in the engine\'s drag with nothing pressed', 'motor impulse x mean turning speed, while it does not drive'],
  ['l_drag', 'J', 1e-3, 'lost in deep ground: mud, sand, loose stones; and in water, with its lift', 'the forces our step applies x mean speed'],
  ['l_air', 'J', 1e-3, 'lost in the library\'s own damping of moving and turning', 'change of speed by the damping x mean speed'],
  ['l_guide', 'J', 1e-3, 'lost in the sideways guide of the wheels', 'the joint\'s sideways impulse x mean speed'],
  ['h_hop', 'J', 1e-3, 'added by the hop out of a trap', 'change of energy when speeds are set'],
  ['h_balance', 'J', 1e-3, 'added by the help that rights the bike on the ground; - taken away', 'the torque our step applies x mean turning speed'],
  ['h_lean', 'J', 1e-3, 'added by the rider leaning on the ground', 'the torque our step applies x mean turning speed'],
  ['h_air', 'J', 1e-3, 'added by the control in the air, both of the rider\'s leaning and of the help', 'change of energy when the turning speed is set'],
  ['w_parts', 'J', 1e-3, 'added by parts of the track: boost, spring, fan, wind', 'forces and set speeds'],
  ['w_moved', 'J', 1e-3, 'added by the game moving the bike: back to a flag', 'jump of the energy between two steps'],
  ['e_rest', 'J', 1e-3, 'balance error: energy that came (+) or went (-) and that no line above explains. It is made by the stepping itself: whole steps instead of smooth motion, and corrections of overlap', 'energy held - all the lines above'],
  ['e_miss', 'J', 1e-3, 'the part of e_rest that is in the speeds: a force this recorder does not know. Should stay near 0', 'change of motion energy - work of every known impulse'],
  // from version 2 on
  ['rear_tyre', 'm', 1e-5, 'how far the rear tyre was squashed in this step', 'the most the solver saw'], ['front_tyre', 'm', 1e-5, 'the same, front', 'the most the solver saw'],
  ['rear_shaft', 'm', 1e-5, 'how far the rear shock itself is pushed in: less than the wheel, by the lever', 'the leg\'s own sums'],
  ['e_tyre', 'J', 1e-3, 'energy stored in the squashed tyres', 'the sum of their force over the squash'],
  // from version 3 on
  ['rider_dx', 'm', 1e-5, 'how far the rider is from his seat, along the bike; forward is +', 'the rider\'s place in the bike\'s own axes'], ['rider_dy', 'm', 1e-5, 'the same, up from the seat is +', 'the rider\'s place in the bike\'s own axes'],
  ['rider_hold', 'N', 1e-2, 'force between the rider and the bike, through his legs and arms', 'the rider\'s own sums'],
  ['w_rider', 'J', 1e-3, 'work of the rider\'s legs and arms on bike and rider since the start; + added by his muscles, - taken up, as in a landing', 'their force x mean speed, on both'],
  ['spin', 'Nms', 1e-4, 'angular momentum of everything about its common centre of mass: how much turning there is in bike, wheels and rider together; nose rising is +. In the air only `spin_help` can change it', 'sum of inertia x turn and mass x place x speed'],
  ['spin_help', 'Nms', 1e-4, 'turning given from outside by the help since the start: balance, leaning and control in the air', 'the torque our step applies x step'],
  // from version 4 on
  ...['rear', 'front'].flatMap(w => [[w + '_dig', '', 1e-4, `slip of the ${w} tyre as its hold follows it: a little late, for digging loose and finding grip again both take some ground; + spins, - is locked`, 'the tyre\'s own sums'],
    [w + '_wind', 'm', 1e-5, `how far the tread of the ${w} tyre is wound up against the rim; pulling forward is +`, 'the tyre\'s own sums'], [w + '_roll', 'Nm', 1e-4, `rolling resistance on the ${w} wheel, against rolling forward is +`, 'impulse in the solver / step']]),
  ['l_roll', 'J', 1e-3, 'lost in rolling: tyre and ground give way and do not spring back', 'that impulse x mean turning speed'],
  ['eased', 'Nm', 1e-4, 'torque that the help against spinning took from the engine in this step', 'pull asked for, less the pull allowed'],
  // from version 5 on: four driven wheels
  ['four', '', 1e-4, 'how far the front axle is coupled to the engine: 0 two driven wheels, 1 four. Always 0 on a motorcycle', 'game state'],
  ['front_offer', 'Nm', 1e-4, 'the most torque the engine lets the front wheel have now; `offer` is then the rear wheel\'s part', 'largest torque of the front motor, while it drives'],
  ['front_drive', 'Nm', 1e-4, 'torque of the engine on the front wheel, forward is +', 'motor impulse of the front joint / step, while it drives'],
];
const GROUNDS = ['hard', 'grass', 'snow', 'rock', 'scree', 'mud', 'sand', 'ice', 'bed', 'wood'];
const NAMES = FIELDS.map(f => f[0]), N = FIELDS.length, SLOW = .5;
// what happened between two marks in the engine's step
const HOP = 0, BALANCE = 1, LEAN = 2, AIR = 3, DRAG = 4, PARTS = 5, STOP = 6, LIMBS = 7, KINDS = 8;

// steps: how many to keep. A ring starts again from the top when it is full (for the overlay); otherwise it stops. eye: how the engine lets itself be looked at
const recorder = (steps, eye, ring) => {
  const data = new Float64Array(steps * N), sum = new Float64Array(19), work = new Float64Array(KINDS), kick = new Float64Array(KINDS), F = new Float64Array(KINDS * 9);
  const m = new Float64Array(3), J = new Float64Array(3), inv = new Float64Array(3), v = new Float64Array(9), was = new Float64Array(9), f = new Float64Array(9), arm = new Float64Array(4), hit = new Float64Array(18), touch = new Float64Array(16), near = new Float64Array(24);
  const ENGINE = 0, DAMPER = 1, SLIP = 2, HIT = 3, BODY = 4, BRAKE = 5, SOFT = 6, DAMP = 7, GUIDE = 8, H = 9, PART = 13, MOVED = 14, MISS = 15, LIMB = 16, TWIST = 17, ROLL = 18; // places in sum
  const rv = [0, 0], rwas = [0, 0], out = new Float64Array(KINDS * 2), given = [0, 0]; // the rider: speed now and before, forces of the track on him
  let mr = 0, n = 0, bike = null, B = null, h = 1 / 120, held = 0, start = 0, before = 0, up = null, slept = false, move = 0, turn = 0, high = 0, coil = 0, air = 0, air0 = 0; const wm = new window.planck.WorldManifold(), X = new window.planck.Transform(), Y = new window.planck.Transform();
  const motion = () => { let s = 0; for (let i = 0; i < 3; i++) s += (m[i] * (v[i * 3] ** 2 + v[i * 3 + 1] ** 2) + J[i] * v[i * 3 + 2] ** 2) / 2; return s + mr * (rv[0] ** 2 + rv[1] ** 2) / 2; };
  const read = () => { for (let i = 0; i < 3; i++) { const u = B[i].getLinearVelocity(); v[i * 3] = u.x; v[i * 3 + 1] = u.y; v[i * 3 + 2] = B[i].getAngularVelocity(); } const r = eye.rider(); rv[0] = r.vx; rv[1] = r.vy; };
  // energy of a tyre where the wheel is now. Two contacts that face the same way are one tyre and share it, as in the solver
  const squash = w => { let sum = 0, n = 0; const o = w.getWorldCenter(); for (let q = w.getContactList(); q && n < 8; q = q.next) { if (!q.contact.isTouching()) continue; const M = q.contact.getWorldManifold(wm); if (!M) continue; const s = q.contact.getFixtureA().getBody() === w ? -1 : 1, x = s * M.normal.x, y = s * M.normal.y; near[n * 3] = x; near[n * 3 + 1] = y; near[n * 3 + 2] = 2 * (bike.r / eye.PPM + (M.points[0].x - o.x) * x + (M.points[0].y - o.y) * y); n++; }
    for (let i = 0; i < n; i++) { const d = near[i * 3 + 2]; let all = 0; for (let j = 0; j < n; j++) all += Math.max(0, near[i * 3] * near[j * 3] + near[i * 3 + 1] * near[j * 3 + 1]); sum += w.tyre.energy(d) / Math.max(1, all); } return sum; };
  const energy = () => { const g = eye.gravity(); move = mr * (rv[0] ** 2 + rv[1] ** 2) / 2; high = mr * g * eye.rider().y; turn = coil = air = 0;
    for (let i = 0; i < 3; i++) { move += m[i] * (v[i * 3] ** 2 + v[i * 3 + 1] ** 2) / 2; turn += J[i] * v[i * 3 + 2] ** 2 / 2; high += m[i] * g * B[i].getWorldCenter().y; }
    for (let i = 0; i < 2; i++) { coil += bike.legs[i].energy(eye.travel(i)); air += squash(B[i + 1]); }
    return move + turn + high + coil + air; };
  const T = {
    data, steps, names: NAMES, get count() { return n; }, get bike() { return bike; }, row: i => (ring ? ((n > steps ? n : 0) + i) % steps : i) * N, get rows() { return Math.min(n, steps); },
    // at the start of a step, before anything is changed
    begin(d) { h = d; if (bike !== eye.bike()) { bike = eye.bike(); B = [bike.c, bike.a, bike.b]; mr = bike.mr; for (let i = 0; i < 3; i++) { m[i] = B[i].getMass(); inv[i] = 1 / m[i]; J[i] = 1 / B[i].m_invI; } }
      read(); const e = energy(); if (n) sum[MOVED] += e - held; else start = e; air0 = air; before = motion(); F.fill(0); out.fill(0); given[0] = given[1] = 0; kick.fill(0); hit.fill(0); touch.fill(0); f.fill(0); },
    // after each block of the step: speeds set and forces applied since the last mark belong to this kind
    mark(k) { const e = before; read(); before = motion(); kick[k] += before - e; for (let i = 0; i < 3; i++) { const b = B[i], j = k * 9 + i * 3, l = i * 3; F[j] += b.m_force.x - f[l]; F[j + 1] += b.m_force.y - f[l + 1]; F[j + 2] += b.m_torque - f[l + 2]; f[l] = b.m_force.x; f[l + 1] = b.m_force.y; f[l + 2] = b.m_torque; } for (let i = 0; i < 2; i++) { out[k * 2 + i] += bike.push[i] - given[i]; given[i] = bike.push[i]; } },
    // just before the library's step
    go() { was.set(v); rwas[0] = rv[0]; rwas[1] = rv[1]; slept = !bike.c.isAwake(); up = bike.c.getWorldVector(eye.up); const p = bike.c.getWorldCenter(); for (let i = 0; i < 2; i++) { const q = B[i + 1].getPosition(); arm[i * 2] = q.x - p.x; arm[i * 2 + 1] = q.y - p.y; } },
    // a contact has been solved. hit: impulses on each body, into and along the ground. touch: for each wheel the normal, load, push, friction, largest impulse, speed of what it stands on, distance from the axle. Forward along the ground is the same sum on whichever side the library puts the wheel
    contact(c, impulse) { const a = c.getFixtureA(), b = c.getFixtureB(), A = a.getBody(), D = b.getBody(); for (let i = 0; i < 3; i++) { const s = B[i] === A ? -1 : B[i] === D ? 1 : 0; if (!s) continue; /* where the bodies were when it was solved: they have moved on since */ A.m_sweep.getTransform(X, 0); D.m_sweep.getTransform(Y, 0); const w = c.getManifold().getWorldManifold(wm, X, a.getShape().m_radius, Y, b.getShape().m_radius); if (!w) return; const nx = w.normal.x, ny = w.normal.y, P = impulse.normalImpulses, Q = impulse.tangentImpulses, o = B[i].m_sweep.c0, l = i * 6;
      // only the points the solver used. Of two that lie almost on one spot it drops the second, and that one still holds its impulse of the step before, which pushed nothing now
      for (let k = 0; k < c.v_pointCount; k++) { const x = w.points[k].x - o.x, y = w.points[k].y - o.y, p = s * P[k], q = s * Q[k]; hit[l] += p * nx; hit[l + 1] += p * ny; hit[l + 2] += p * (x * ny - y * nx); hit[l + 3] += q * ny; hit[l + 4] -= q * nx; hit[l + 5] -= q * (x * nx + y * ny);
        if (i) { const t = (i - 1) * 8, u = (s > 0 ? A : D).getLinearVelocityFromWorldPoint(w.points[k]); touch[t + 2] += P[k]; touch[t + 3] += Q[k]; if (P[k] >= touch[t + 5]) { touch[t + 5] = P[k]; touch[t] = s * nx; touch[t + 1] = s * ny; touch[t + 4] = c.getFriction() * (c.grip ? c.grip.left(B[i].tyre.slip) : 1); touch[t + 6] = u.x * s * ny - u.y * s * nx; touch[t + 7] = Math.sqrt(x * x + y * y); } } }
      return; } },
    // after the library's step: work out where the energy went, and write one row
    write() { const M0 = before; read(); const V = (i, k) => (was[i * 3 + k] + v[i * 3 + k]) / 2, g = eye.gravity(), ph = bike.s.ph, man = eye.rider(); let known = 0;
      for (let k = 0; k < KINDS; k++) { let w = 0; for (let i = 0; i < 9; i++) w += F[k * 9 + i] * h * (was[i] + v[i]) / 2; for (let i = 0; i < 2; i++) w += out[k * 2 + i] * h * (rwas[i] + rv[i]) / 2; if (k === LIMBS) w += h * (man.fx * (rwas[0] + rv[0]) + man.fy * (rwas[1] + rv[1])) / 2; if (k >= BALANCE && k <= AIR) sum[TWIST] += h * F[k * 9 + 2]; work[k] = w; known += w; }
      const spring = [0, 0], stop = [0, 0], motor = [0, 0];
      if (!slept) { known -= mr * g * h * (rwas[1] + rv[1]) / 2;
        for (let i = 0; i < 3; i++) { known -= m[i] * g * h * V(i, 1); const b = B[i]; for (let k = 0; k < 3; k++) { let q = k === 1 ? -g : 0; for (let j = 0; j < KINDS; j++) q += F[j * 9 + i * 3 + k] / (k < 2 ? m[i] : J[i]); const c = k < 2 ? b.getLinearDamping() : b.getAngularDamping(), lost = (was[i * 3 + k] + h * q) * (1 - 1 / (1 + h * c)) * (k < 2 ? m[i] : J[i]) * V(i, k); sum[DAMP] += lost; known -= lost; } }
        for (let i = 0; i < 2; i++) { const j = i ? bike.jb : bike.ja, P = j.getReactionForce(1 / h), rx = arm[i * 2], ry = arm[i * 2 + 1], w = (i + 1) * 3, ux = up.x, uy = up.y;
          const sx0 = was[w] - was[0] + was[2] * ry, sy0 = was[w + 1] - was[1] - was[2] * rx, sx1 = v[w] - v[0] + v[2] * ry, sy1 = v[w + 1] - v[1] - v[2] * rx, in0 = sx0 * ux + sy0 * uy, in1 = sx1 * ux + sy1 * uy, mid = (in0 + in1) / 2, side = (-(sx0 + sx1) * uy + (sy0 + sy1) * ux) / 2;
          const [sprung, stops, damp, soft] = bike.now[i], P0 = P.x * ux + P.y * uy, guide = -P.x * uy + P.y * ux; motor[i] = j.getMotorTorque(1 / h); const roll = (was[w + 2] - was[2] + v[w + 2] - v[2]) / 2;
          // what the joint did beyond spring and stops is damping. Its own impulse tells, not the speed now: a wheel that hits something in the middle of the step is stopped after the joint was solved
          const damping = -P0 - sprung - stops; stop[i] = -stops - damping * soft / (damp + soft); spring[i] = P0 - stop[i];
          known += h * (P0 * mid + guide * side + motor[i] * roll); sum[GUIDE] -= h * guide * side; sum[DAMPER] += h * damping * mid;
          if (j.getMotorSpeed() !== 0) sum[ENGINE] += h * motor[i] * roll; else sum[BRAKE] -= h * motor[i] * roll; }
        for (let i = 0; i < 3; i++) { const l = i * 6, a = hit[l] * V(i, 0) + hit[l + 1] * V(i, 1) + hit[l + 2] * V(i, 2), b = hit[l + 3] * V(i, 0) + hit[l + 4] * V(i, 1) + hit[l + 5] * V(i, 2); known += a + b; if (i) { const roll = B[i].tyre.rolled * V(i, 2); known += roll; sum[ROLL] -= roll; sum[HIT] -= a; sum[SLIP] -= b; } else sum[BODY] -= a + b; } }
      for (let k = HOP; k <= AIR; k++) sum[H + k] += work[k] + kick[k]; sum[SOFT] -= work[DRAG] + kick[DRAG]; sum[PART] += work[PARTS] + kick[PARTS]; sum[LIMB] += work[LIMBS] + kick[LIMBS]; sum[MISS] += motion() - M0 - known;
      held = energy(); sum[HIT] -= air - air0; const s = sum, all = held - start - s[ENGINE] + s[DAMPER] + s[SLIP] + s[HIT] + s[BODY] + s[BRAKE] + s[SOFT] + s[DAMP] + s[GUIDE] - s[H] - s[H + 1] - s[H + 2] - s[H + 3] - s[PART] - s[MOVED] - s[LIMB] + s[ROLL];
      const at = ring ? n % steps : n; n++; if (at >= steps) return; let o = at * N; const put = q => { data[o++] = q; }, c = bike.c, p = c.getPosition(), key = eye.key(), E = eye.state(), mo = eye.motor(), drive = bike.ja.getMotorSpeed() !== 0, pulls = bike.jb.getMotorSpeed() !== 0;
      put(n); put(n * h); put(p.x); put(p.y); put(c.getAngle()); put(v[0]); put(v[1]); put(v[2]);
      const a = c.getWorldVector(eye.up), o0 = c.getWorldCenter(); let mx = m[0] * o0.x, my = m[0] * o0.y;
      for (let i = 0; i < 2; i++) { const b = B[i + 1], q = b.getPosition(), w = (i + 1) * 3, t = i * 8, on = touch[t + 5] > 0 || touch[t + 4] > 0, rx = q.x - o0.x, ry = q.y - o0.y; mx += m[i + 1] * q.x; my += m[i + 1] * q.y;
        const along = v[w] * touch[t + 1] - v[w + 1] * touch[t] - touch[t + 6], face = -v[w + 2] * (on ? touch[t + 7] : bike.r / eye.PPM), slip = on ? face - along : 0;
        put(q.x); put(q.y); put(v[w + 2]); put(eye.travel(i)); put((v[w] - v[0] + v[2] * ry) * a.x + (v[w + 1] - v[1] - v[2] * rx) * a.y); put(slept ? 0 : spring[i]); put(stop[i]); put(eye.touching(b) ? 1 : 0); put(GROUNDS.indexOf(eye.ground(b))); put(on ? touch[t + 4] : 0); put(touch[t + 2] / h); put(touch[t + 3] / h); put(slip); put(slip / Math.max(Math.abs(along), Math.abs(face), SLOW)); }
      put(Math.hypot(hit[0], hit[1]) / h); put(mr); put(man.x); put(man.y); const all4 = m[0] + m[1] + m[2] + mr; mx = (mx + mr * man.x) / all4; my = (my + mr * man.y) / all4; put(mx); put(my);
      put(mo.rpm); put(ph.gears.length ? mo.gear + 1 : 0); put(drive ? bike.ja.getMaxMotorTorque() : 0); put(drive ? -motor[0] : 0); put(drive ? 0 : motor[0]); put(pulls ? 0 : motor[1]); put(key.gas ? 1 : 0); put(key.brake ? 1 : 0); put((key.fwd ? 1 : 0) - (key.back ? 1 : 0)); put(E.dirt); put(E.air); put(c.isAwake() ? 1 : 0);
      put(move); put(turn); put(high); put(coil); for (let k = 0; k <= MOVED; k++) put(s[k]); put(all); put(s[MISS]); put(B[1].tyre.depth); put(B[2].tyre.depth); put(bike.legs[0].shaft(eye.travel(0))); put(air);
      let sx = mr * rv[0], sy = mr * rv[1]; for (let i = 0; i < 3; i++) { sx += m[i] * v[i * 3]; sy += m[i] * v[i * 3 + 1]; } sx /= all4; sy /= all4; let L = mr * ((man.x - mx) * (rv[1] - sy) - (man.y - my) * (rv[0] - sx)); for (let i = 0; i < 3; i++) { const q = B[i].getWorldCenter(); L += J[i] * v[i * 3 + 2] + m[i] * ((q.x - mx) * (v[i * 3 + 1] - sy) - (q.y - my) * (v[i * 3] - sx)); }
      put(man.dx); put(man.dy); put(Math.hypot(man.fx, man.fy)); put(s[LIMB]); put(L); put(s[TWIST]);
      for (let i = 1; i < 3; i++) { const t = B[i].tyre; put(t.slip); put(t.wind); put(slept ? 0 : t.rolled / h); } put(s[ROLL]); put(bike.eased); put(eye.four()); put(pulls ? bike.jb.getMaxMotorTorque() : 0); put(pulls ? -motor[1] : 0); } };
  return T; };

/* ---------- the overlay for tuning: open the game with #telemetry at the end of the address. The same in TeleView.java ---------- */
// title, unit, factor, smallest height of the scale, fields (rear blue, front orange)
const CHARTS = [['travel, in is up', 'mm', 1000, 100, 'rear_travel', 'front_travel'], ['slip', 'm/s', 1, 2, 'rear_slip', 'front_slip'], ['load from the ground', 'N', 1, 60, 'rear_load', 'front_load'], ['push along the ground', 'N', 1, 60, 'rear_push', 'front_push'], ['energy held', 'J', 1, 50, 'held'], ['balance error of the energy', 'J', 1, 5, 'e_rest']], INK = ['#338ced', '#e76624'];
const show = (g, W, H, t) => { const n = t.rows, d = t.data, w = Math.min(230, W * .4), h = Math.min(74, Math.max(34, (H - 262) / CHARTS.length)), x0 = 10, last = n ? t.row(n - 1) : 0, at = k => NAMES.indexOf(k), val = (o, k) => k === 'held' ? d[o + at('e_move')] + d[o + at('e_turn')] + d[o + at('e_height')] + d[o + at('e_spring')] : d[o + at(k)]; if (!n) return;
  g.save(); g.setTransform(g.canvas.width / W, 0, 0, g.canvas.height / H, 0, 0); g.globalAlpha = 1; g.font = '11px sans-serif'; g.textBaseline = 'middle'; g.textAlign = 'left'; g.direction = 'ltr'; g.lineJoin = 'round'; let y = 64; const box = tall => { g.fillStyle = 'rgba(25,25,25,.84)'; g.fillRect(x0, y, w, tall - 4); }, say = (s, x, yy, c = '#efefef') => { g.fillStyle = c; g.fillText(s, x, yy); };
  // the bike from the side: axles, the force of the ground on each wheel, and the centre of mass of everything
  { const tall = 78, cx = x0 + w * .25, cy = y + tall * .72, k = 26, ox = (d[last + at('rear_x')] + d[last + at('front_x')]) / 2, oy = (d[last + at('rear_y')] + d[last + at('front_y')]) / 2, X = v => cx + (v - ox) * k, Y = v => cy - (v - oy) * k; box(tall); g.lineWidth = 2; ['rear', 'front'].forEach((r, i) => { const x = X(d[last + at(r + '_x')]), yy = Y(d[last + at(r + '_y')]); g.strokeStyle = INK[i]; g.beginPath(); g.arc(x, yy, 9, 0, 7); g.moveTo(x, yy + 9); g.lineTo(x, yy + 9 - Math.min(40, d[last + at(r + '_load')] * .4)); g.stroke(); }); g.fillStyle = '#efefef'; g.beginPath(); g.arc(X(d[last + at('mass_x')]), Y(d[last + at('mass_y')]), 4, 0, 7); g.fill();
    const l = x0 + w * .47; say('centre of mass', l, y + 10, '#9c9c9c'); say(((d[last + at('mass_x')] - d[last + at('rear_x')]) / (d[last + at('front_x')] - d[last + at('rear_x')]) * 100).toFixed(0) + '% to the front', l, y + 24); say('gear ' + d[last + at('gear')] + ', ' + d[last + at('rpm')].toFixed(0) + ' rpm', l, y + 40); say('rear on ' + GROUNDS[d[last + at('rear_ground')]], l, y + 54, INK[0]); say('front on ' + GROUNDS[d[last + at('front_ground')]], l, y + 68, INK[1]); y += tall; }
  for (const [title, unit, by, least, ...keys] of CHARTS) { box(h); let lo = Infinity, hi = -Infinity; for (let i = 0; i < n; i++) for (const k of keys) { const v = val(t.row(i), k) * by; if (v < lo) lo = v; if (v > hi) hi = v; } if (hi - lo < least) { const m = (hi + lo) / 2; lo = m - least / 2; hi = m + least / 2; } const top = y + 18, tall = h - 27, Y = v => top + (hi - v) / (hi - lo) * tall;
    if (lo < 0 && hi > 0) { g.strokeStyle = '#4a4a4a'; g.lineWidth = 1; g.beginPath(); g.moveTo(x0, Y(0)); g.lineTo(x0 + w, Y(0)); g.stroke(); } keys.forEach((k, j) => { g.strokeStyle = INK[j]; g.lineWidth = 1.5; g.beginPath(); for (let i = 0; i < n; i++) g.lineTo(x0 + (i + t.steps - n) / t.steps * w, Y(val(t.row(i), k) * by)); g.stroke(); });
    say(title, x0 + 5, y + 9, '#9c9c9c'); g.textAlign = 'right'; say(keys.map(k => (val(last, k) * by).toFixed(least < 10 ? 1 : 0)).join(' / ') + ' ' + unit, x0 + w - 5, y + 9); g.textAlign = 'left'; y += h; }
  g.restore(); };
return { VERSION, FIELDS, GROUNDS, NAMES, N, HOP, BALANCE, LEAN, AIR, DRAG, PARTS, STOP, LIMBS, recorder, show };
})();
