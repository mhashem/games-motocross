package mudbeast;

import org.jbox2d.callbacks.ContactImpulse;
import org.jbox2d.collision.WorldManifold;
import org.jbox2d.common.Transform;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.contacts.Contact;
import org.jbox2d.dynamics.contacts.ContactEdge;
import org.jbox2d.dynamics.contacts.Tyre;
import org.jbox2d.dynamics.joints.WheelJoint;

/**
 * What the physics did, written down at every step of 1/120 s. The engine holds one only while a recording runs; in normal play there is none.
 * The same sums as recorder() in web/telemetry.js, where the fields are listed: change both. Explained in docs/TELEMETRY.md.
 */
public final class Telemetry {
  static final int HOP = 0, BALANCE = 1, LEAN = 2, AIR = 3, DRAG = 4, PARTS = 5, STOP = 6, LIMBS = 7, KINDS = 8;
  private static final int ENGINE = 0, DAMPER = 1, SLIP = 2, HIT = 3, BODY = 4, BRAKE = 5, SOFT = 6, DAMP = 7, GUIDE = 8, H = 9, PART = 13, MOVED = 14, MISS = 15, LIMB = 16, TWIST = 17, ROLL = 18;
  private static final double SLOW = .5;
  public static final int N = TeleFields.NAMES.length;
  /** One row of N numbers for each step. */ public final double[] data; public final int steps; /** Steps seen. */ public int count;
  private final boolean ring; private final Engine e;
  private final double[] sum = new double[19], work = new double[KINDS], kick = new double[KINDS], F = new double[KINDS * 9], m = new double[3], J = new double[3], v = new double[9], was = new double[9], f = new double[9], arm = new double[4], hit = new double[18], touch = new double[16], spring = new double[2], stop = new double[2], motor = new double[2];
  /** The rider: speed now and before, forces of the track on him. */ private final double[] rv = new double[2], rwas = new double[2], out = new double[KINDS * 2], given = new double[2]; private double mr;
  private final Body[] B = new Body[3]; private final Vec2 up = new Vec2(), P = new Vec2(); private final WorldManifold wm = new WorldManifold(); private final Transform X = new Transform(), Y = new Transform(); private double h, held, start, before, move, turn, high, coil, air, air0; private boolean slept; private int o;

  /** ring: starts again from the top when it is full, for the overlay; otherwise it stops. */
  Telemetry(Engine e, int steps, boolean ring) { this.e = e; this.steps = steps; this.ring = ring; data = new double[steps * N]; }
  public int rows() { return Math.min(count, steps); }
  /** Where a row begins, the oldest first. */
  public int row(int i) { return (ring ? ((count > steps ? count : 0) + i) % steps : i) * N; }

  private static double sq(double x) { return x * x; }
  private WheelJoint joint(int i) { return i == 0 ? e.ja : e.jb; }
  private double motion() { double s = 0; for (int i = 0; i < 3; i++) s += (m[i] * (sq(v[i * 3]) + sq(v[i * 3 + 1])) + J[i] * sq(v[i * 3 + 2])) / 2; return s + mr * (sq(rv[0]) + sq(rv[1])) / 2; }
  private void read() { for (int i = 0; i < 3; i++) { Vec2 u = B[i].getLinearVelocity(); v[i * 3] = u.x; v[i * 3 + 1] = u.y; v[i * 3 + 2] = B[i].getAngularVelocity(); } rv[0] = e.man.vx; rv[1] = e.man.vy; }
  private double energy() {
    move = mr * (sq(rv[0]) + sq(rv[1])) / 2; high = mr * e.W.grav * e.man.y; turn = coil = air = 0;
    for (int i = 0; i < 3; i++) { move += m[i] * (sq(v[i * 3]) + sq(v[i * 3 + 1])) / 2; turn += J[i] * sq(v[i * 3 + 2]) / 2; high += m[i] * e.W.grav * B[i].getWorldCenter().y; }
    for (int i = 0; i < 2; i++) { coil += e.leg(i).energy(e.travel(i)); air += squash(B[i + 1]); }
    return move + turn + high + coil + air;
  }

  /** Energy of a tyre where the wheel is now. Two contacts that face the same way are one tyre and share it, as in the solver. */
  private double squash(Body w) {
    double sum = 0; int n = 0; Vec2 o = w.getWorldCenter();
    for (ContactEdge q = w.getContactList(); q != null && n < 8; q = q.next) { if (!q.contact.isTouching()) continue; q.contact.getWorldManifold(wm); boolean first = q.contact.getFixtureA().getBody() == w; double s = first ? -1 : 1, x = s * wm.normal.x, y = s * wm.normal.y; near[n * 3] = x; near[n * 3 + 1] = y; near[n * 3 + 2] = 2 * (e.r / U.PPM + (wm.points[0].x - o.x) * x + (wm.points[0].y - o.y) * y); n++; }
    for (int i = 0; i < n; i++) { double d = near[i * 3 + 2], all = 0; for (int j = 0; j < n; j++) all += Math.max(0, near[i * 3] * near[j * 3] + near[i * 3 + 1] * near[j * 3 + 1]); sum += w.m_tyre.energy((float) d) / Math.max(1, all); }
    return sum;
  }
  private final double[] near = new double[24];
  /** At the start of a step, before anything is changed. */
  void begin(double d) {
    h = d; if (B[0] != e.c) { B[0] = e.c; B[1] = e.a; B[2] = e.b; mr = e.mr; for (int i = 0; i < 3; i++) { m[i] = B[i].getMass(); J[i] = 1.0 / B[i].m_invI; } }
    read(); double now = energy(); if (count > 0) sum[MOVED] += now - held; else start = now; air0 = air; before = motion(); zero(F); zero(out); zero(given); zero(kick); zero(hit); zero(touch); zero(f);
  }
  private static void zero(double[] a) { java.util.Arrays.fill(a, 0); }
  /** After each block of the step: speeds set and forces applied since the last mark belong to this kind. */
  void mark(int k) {
    double was = before; read(); before = motion(); kick[k] += before - was;
    for (int i = 0; i < 3; i++) { Body b = B[i]; int j = k * 9 + i * 3, l = i * 3; F[j] += b.m_force.x - f[l]; F[j + 1] += b.m_force.y - f[l + 1]; F[j + 2] += b.m_torque - f[l + 2]; f[l] = b.m_force.x; f[l + 1] = b.m_force.y; f[l + 2] = b.m_torque; }
    out[k * 2] += e.manX - given[0]; out[k * 2 + 1] += e.manY - given[1]; given[0] = e.manX; given[1] = e.manY;
  }
  /** Just before the library's step. */
  void go() { System.arraycopy(v, 0, was, 0, 9); rwas[0] = rv[0]; rwas[1] = rv[1]; slept = !e.c.isAwake(); up.set(e.c.getWorldVector(new Vec2(0, 1))); Vec2 p = e.c.getWorldCenter(); for (int i = 0; i < 2; i++) { Vec2 q = B[i + 1].getPosition(); arm[i * 2] = q.x - p.x; arm[i * 2 + 1] = q.y - p.y; } }
  /** A contact has been solved. */
  void contact(Contact c, ContactImpulse z) {
    Body A = c.getFixtureA().getBody(), D = c.getFixtureB().getBody();
    for (int i = 0; i < 3; i++) { double s = B[i] == A ? -1 : B[i] == D ? 1 : 0; if (s == 0) continue; /* where the bodies were when it was solved: they have moved on since */ A.m_sweep.getTransform(X, 0); D.m_sweep.getTransform(Y, 0); wm.initialize(c.getManifold(), X, c.getFixtureA().getShape().getRadius(), Y, c.getFixtureB().getShape().getRadius()); double nx = wm.normal.x, ny = wm.normal.y; Vec2 o = B[i].m_sweep.c0; int l = i * 6;
      for (int k = 0; k < z.count; k++) { double Pn = z.normalImpulses[k], Pt = z.tangentImpulses[k], x = wm.points[k].x - o.x, y = wm.points[k].y - o.y, p = s * Pn, q = s * Pt; hit[l] += p * nx; hit[l + 1] += p * ny; hit[l + 2] += p * (x * ny - y * nx); hit[l + 3] += q * ny; hit[l + 4] -= q * nx; hit[l + 5] -= q * (x * nx + y * ny);
        if (i > 0) { int t = (i - 1) * 8; Vec2 u = (s > 0 ? A : D).getLinearVelocityFromWorldPoint(wm.points[k]); touch[t + 2] += Pn; touch[t + 3] += Pt; if (Pn >= touch[t + 5]) { touch[t + 5] = Pn; touch[t] = s * nx; touch[t + 1] = s * ny; touch[t + 4] = c.getFriction() * (c.m_grip == null ? 1 : c.m_grip.left(B[i].m_tyre.slip)); touch[t + 6] = u.x * s * ny - u.y * s * nx; touch[t + 7] = Math.sqrt(x * x + y * y); } } }
      return; }
  }
  private double mid(int i, int k) { return (was[i * 3 + k] + v[i * 3 + k]) / 2; }
  private void put(double x) { data[o++] = x; }
  /** After the library's step: work out where the energy went, and write one row. */
  void write() {
    double M0 = before, g = e.W.grav, known = 0; read(); Phys ph = e.bk.ph; WheelJoint rear = e.ja; boolean drive = rear.getMotorSpeed() != 0, pulls = e.jb.getMotorSpeed() != 0;
    for (int k = 0; k < KINDS; k++) { double w = 0; for (int i = 0; i < 9; i++) w += F[k * 9 + i] * h * (was[i] + v[i]) / 2; for (int i = 0; i < 2; i++) w += out[k * 2 + i] * h * (rwas[i] + rv[i]) / 2; if (k == LIMBS) w += h * (e.man.fx * (rwas[0] + rv[0]) + e.man.fy * (rwas[1] + rv[1])) / 2; if (k >= BALANCE && k <= AIR) sum[TWIST] += h * F[k * 9 + 2]; work[k] = w; known += w; }
    zero(spring); zero(stop); zero(motor);
    if (!slept) { known -= mr * g * h * (rwas[1] + rv[1]) / 2;
      for (int i = 0; i < 3; i++) { known -= m[i] * g * h * mid(i, 1); for (int k = 0; k < 3; k++) { double q = k == 1 ? -g : 0, M = k < 2 ? m[i] : J[i]; for (int j = 0; j < KINDS; j++) q += F[j * 9 + i * 3 + k] / M; double c = k < 2 ? B[i].m_linearDamping : B[i].m_angularDamping, lost = (was[i * 3 + k] + h * q) * (1 - 1 / (1 + h * c)) * M * mid(i, k); sum[DAMP] += lost; known -= lost; } }
      for (int i = 0; i < 2; i++) { WheelJoint j = joint(i); j.getReactionForce((float) (1 / h), P); double rx = arm[i * 2], ry = arm[i * 2 + 1], ux = up.x, uy = up.y; int w = (i + 1) * 3;
        double sx0 = was[w] - was[0] + was[2] * ry, sy0 = was[w + 1] - was[1] - was[2] * rx, sx1 = v[w] - v[0] + v[2] * ry, sy1 = v[w + 1] - v[1] - v[2] * rx, in0 = sx0 * ux + sy0 * uy, in1 = sx1 * ux + sy1 * uy, mid = (in0 + in1) / 2, side = (-(sx0 + sx1) * uy + (sy0 + sy1) * ux) / 2;
        double guide = -P.x * uy + P.y * ux; motor[i] = j.getMotorTorque((float) (1 / h)); double roll = (was[w + 2] - was[2] + v[w + 2] - v[2]) / 2, damp = e.now[i][2], soft = e.now[i][3], P0 = P.x * ux + P.y * uy;
        /* what the joint did beyond spring and stops is damping. Its own impulse tells, not the speed now: a wheel that hits something in the middle of the step is stopped after the joint was solved */ double damping = -P0 - e.now[i][0] - e.now[i][1]; stop[i] = -e.now[i][1] - damping * soft / (damp + soft); spring[i] = P0 - stop[i]; known += h * (P0 * mid + guide * side + motor[i] * roll); sum[GUIDE] -= h * guide * side; sum[DAMPER] += h * damping * mid;
        if (j.getMotorSpeed() != 0) sum[ENGINE] += h * motor[i] * roll; else sum[BRAKE] -= h * motor[i] * roll; }
      for (int i = 0; i < 3; i++) { int l = i * 6; double a = hit[l] * mid(i, 0) + hit[l + 1] * mid(i, 1) + hit[l + 2] * mid(i, 2), b = hit[l + 3] * mid(i, 0) + hit[l + 4] * mid(i, 1) + hit[l + 5] * mid(i, 2); known += a + b; if (i > 0) { double roll = B[i].m_tyre.rolled * mid(i, 2); known += roll; sum[ROLL] -= roll; sum[HIT] -= a; sum[SLIP] -= b; } else sum[BODY] -= a + b; }
    }
    for (int k = HOP; k <= AIR; k++) sum[H + k] += work[k] + kick[k]; sum[SOFT] -= work[DRAG] + kick[DRAG]; sum[PART] += work[PARTS] + kick[PARTS]; sum[LIMB] += work[LIMBS] + kick[LIMBS]; sum[MISS] += motion() - M0 - known;
    held = energy(); sum[HIT] -= air - air0; double[] s = sum; double all = held - start - s[ENGINE] + s[DAMPER] + s[SLIP] + s[HIT] + s[BODY] + s[BRAKE] + s[SOFT] + s[DAMP] + s[GUIDE] - s[H] - s[H + 1] - s[H + 2] - s[H + 3] - s[PART] - s[MOVED] - s[LIMB] + s[ROLL];
    int at = ring ? count % steps : count; count++; if (at >= steps) return; o = at * N; Body c = e.c; Vec2 p = c.getPosition(), a = c.getWorldVector(new Vec2(0, 1)), z = c.getWorldCenter(); Engine.Keys key = e.key; double mx = m[0] * z.x, my = m[0] * z.y, all4 = m[0] + m[1] + m[2] + mr;
    put(count); put(count * h); put(p.x); put(p.y); put(c.getAngle()); put(v[0]); put(v[1]); put(v[2]);
    for (int i = 0; i < 2; i++) { Body b = B[i + 1]; Vec2 q = b.getPosition(); int w = (i + 1) * 3, t = i * 8; boolean on = touch[t + 5] > 0 || touch[t + 4] > 0; double rx = q.x - z.x, ry = q.y - z.y, along = v[w] * touch[t + 1] - v[w + 1] * touch[t] - touch[t + 6], face = -v[w + 2] * (on ? touch[t + 7] : e.r / U.PPM), slip = on ? face - along : 0; mx += m[i + 1] * q.x; my += m[i + 1] * q.y;
      put(q.x); put(q.y); put(v[w + 2]); put(e.travel(i)); put((v[w] - v[0] + v[2] * ry) * a.x + (v[w + 1] - v[1] - v[2] * rx) * a.y); put(spring[i]); put(stop[i]); put(e.touching(b) ? 1 : 0); put(TeleFields.ground(e.ground(b))); put(on ? touch[t + 4] : 0); put(touch[t + 2] / h); put(touch[t + 3] / h); put(slip); put(slip / Math.max(Math.max(Math.abs(along), Math.abs(face)), SLOW)); }
    put(Math.hypot(hit[0], hit[1]) / h); put(e.mr); put(e.man.x); put(e.man.y); mx = (mx + mr * e.man.x) / all4; my = (my + mr * e.man.y) / all4; put(mx); put(my);
    put(e.motor.rpm); put(ph.gears.length > 0 ? e.motor.gear + 1 : 0); put(drive ? rear.getMaxMotorTorque() : 0); put(drive ? -motor[0] : 0); put(drive ? 0 : motor[0]); put(pulls ? 0 : motor[1]); put(key.gas ? 1 : 0); put(key.brake ? 1 : 0); put((key.fwd ? 1 : 0) - (key.back ? 1 : 0)); put(e.dirt); put(e.air); put(c.isAwake() ? 1 : 0);
    put(move); put(turn); put(high); put(coil); for (int k = 0; k <= MOVED; k++) put(s[k]); put(all); put(s[MISS]);
    put(B[1].m_tyre.depth); put(B[2].m_tyre.depth); put(e.leg(0).shaft(e.travel(0))); put(air);
    double sx = mr * rv[0], sy = mr * rv[1]; for (int i = 0; i < 3; i++) { sx += m[i] * v[i * 3]; sy += m[i] * v[i * 3 + 1]; } sx /= all4; sy /= all4; double L = mr * ((e.man.x - mx) * (rv[1] - sy) - (e.man.y - my) * (rv[0] - sx)); for (int i = 0; i < 3; i++) { Vec2 q = B[i].getWorldCenter(); L += J[i] * v[i * 3 + 2] + m[i] * ((q.x - mx) * (v[i * 3 + 1] - sy) - (q.y - my) * (v[i * 3] - sx)); }
    put(e.man.dx); put(e.man.dy); put(Math.hypot(e.man.fx, e.man.fy)); put(s[LIMB]); put(L); put(s[TWIST]);
    for (int i = 1; i < 3; i++) { Tyre q = B[i].m_tyre; put(q.slip); put(q.wind); put(slept ? 0 : q.rolled / h); } put(s[ROLL]); put(e.eased); put(ph.four ? e.in4 : 0); put(pulls ? e.jb.getMaxMotorTorque() : 0); put(pulls ? -motor[1] : 0); assert o == (at + 1) * N : "a field is missing";
  }
}
