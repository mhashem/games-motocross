package mudbeast;

import java.util.ArrayList;
import org.jbox2d.callbacks.ContactImpulse;
import org.jbox2d.callbacks.ContactListener;
import org.jbox2d.collision.Manifold;
import org.jbox2d.collision.shapes.ChainShape;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.EdgeShape;
import org.jbox2d.collision.shapes.MassData;
import org.jbox2d.collision.shapes.PolygonShape;
import org.jbox2d.collision.shapes.Shape;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.BodyDef;
import org.jbox2d.dynamics.BodyType;
import org.jbox2d.dynamics.Fixture;
import org.jbox2d.dynamics.FixtureDef;
import org.jbox2d.dynamics.World;
import org.jbox2d.dynamics.contacts.Contact;
import org.jbox2d.dynamics.contacts.ContactEdge;
import org.jbox2d.dynamics.contacts.Grip;
import org.jbox2d.dynamics.contacts.Tyre;
import org.jbox2d.dynamics.joints.RevoluteJointDef;
import org.jbox2d.dynamics.joints.WheelJoint;
import org.jbox2d.dynamics.joints.WheelJointDef;

/** The ride itself: bike, road and everything that moves. Knows nothing about screens, saving or drawing. Pixels, y up. */
public final class Engine {
  /** What the engine asks of the game around it. */
  public interface Api {
    Bikes.Bike bike(); String more(double metres); double night();
    void star(int value); void finish(); /** soft: a rescue, which costs no helmet. */ void fall(boolean soft);
    void say(String s); void crash(); void boost(boolean up);
  }
  public static final class Keys { public boolean gas, brake, back, fwd; public void clear() { gas = brake = back = fwd = false; } }
  static final class Bit { char k; double x, y, vx, vy, r, t, m; }
  static final class Drop { boolean mud; double x, y, r, t, s; }
  static final class Flyer { double x, y, vx, vy, a, w, t; }
  static final class Loose { Body b; Ob o; Loose(Body b, Ob o) { this.b = b; this.o = o; } }

  public final Api api; public final Keys key = new Keys(); public Level lvl; public Track tr; public mudbeast.World W;
  private World world; private Body gnd; private int laid; private ArrayList<Object[]> earth = new ArrayList<Object[]>(); ArrayList<Loose> bodies = new ArrayList<Loose>();
  public Body c, a, b; WheelJoint ja, jb; Bikes.Bike bk; double L, r, vmax;
  double T, acc, clock, camX, camY, camZ = 1, spin, dirt, shake, lastVy, rough, stand, chX = -1e9, chW, sqA, sqB; public double air, dead; int sk;
  public int cpI; private double stuck, farX, wetT, lastV, down; private boolean done, told, hit;
  ArrayList<Bit> parts = new ArrayList<Bit>(); ArrayList<Drop> drops = new ArrayList<Drop>(); ArrayList<double[]> ruts = new ArrayList<double[]>(); Flyer flyer;
  /** Random numbers for tests; the look and the fun parts are free to vary. */
  public java.util.Random rnd = new java.util.Random();

  public Engine(Api api) { this.api = api; }
  static float M(double v) { return (float) (v / U.PPM); }
  static Vec2 V(double x, double y) { return new Vec2(M(x), M(y)); }
  static Vec2 VM(double x, double y) { return new Vec2((float) x, (float) y); }
  private double rand() { return rnd.nextDouble(); }
  double hAt(double x) { return tr.hAt(x); }
  /** How high on the mountain: 0 the valley, 1 the highest summit. */
  double alt(double y) { return U.mix(lvl.lo, lvl.trail > 0 ? lvl.hi : 1, U.clamp(y / Math.max(1, tr.top), 0, 1)); }
  static double px(Body b) { return b.getPosition().x * U.PPM; }
  static double py(Body b) { return b.getPosition().y * U.PPM; }

  // ---- setting up
  public void build(Level l) {
    lvl = l; W = Data.WORLDS[l.w]; tr = new Track(l, l.endless ? api.more(0) : null);
    world = new World(VM(0, -W.grav)); world.setContactListener(new Touch()); bodies.clear(); earth.clear(); gnd = world.createBody(new BodyDef()); laid = 0; T = clock = 0; EdgeShape wall = new EdgeShape(); wall.set(V(30, hAt(30) - 50), V(30, hAt(30) + 900)); fix(gnd, wall, 0, 0, null).setFriction(0);
    lay(0, 0); parts.clear(); drops.clear(); ruts.clear(); dirt = 0; cpI = 0; dead = air = spin = stuck = down = farX = 0; flyer = null; done = hit = told = false; c = null; in4 = want4 ? 1 : 0; power(); chX = -1e9; chase(); spawn(tr.cps.get(0)); snapCam();
  }
  private void power() { motor = new Motor(api.bike().sound, api.bike().ph.gears); ears = new Ears(api.bike().ph.ears); }
  /** Another bike, at the last flag. */
  public void swap() { power(); back(); }
  private void snapCam() { camX = px(c); camY = py(c); }
  private static Fixture fix(Body b, Shape s, double density, double friction, String tag) { FixtureDef f = new FixtureDef(); f.shape = s; f.density = (float) density; f.friction = (float) friction; f.userData = tag; return b.createFixture(f); }
  private static PolygonShape box(double w, double h) { PolygonShape p = new PolygonShape(); p.setAsBox(M(w), M(h)); return p; }
  private static CircleShape ball(double x, double y, double r) { CircleShape p = new CircleShape(); p.m_p.set(M(x), M(y)); p.m_radius = M(r); return p; }
  private static PolygonShape poly(double... v) { Vec2[] q = new Vec2[v.length / 2]; for (int i = 0; i < q.length; i++) q[i] = V(v[i * 2], v[i * 2 + 1]); PolygonShape p = new PolygonShape(); p.set(q, q.length); return p; }
  private Body body(BodyType t, double x, double y, double ang, double angDamp, double linDamp) { BodyDef d = new BodyDef(); d.type = t; d.position = V(x, y); d.angle = (float) ang; d.angularDamping = (float) angDamp; d.linearDamping = (float) linDamp; return world.createBody(d); }
  private void hinge(Body a, Body b, double x, double y, double limit) { RevoluteJointDef j = new RevoluteJointDef(); j.initialize(a, b, V(x, y)); if (limit > 0) { j.enableLimit = true; j.lowerAngle = (float) -limit; j.upperAngle = (float) limit; } world.createJoint(j); }

  /** Gives bodies to the road from the last point laid, and to the things and bridges from these positions in their lists. */
  private void lay(int ob0, int br0) {
    int n = tr.hn - laid; Vec2[] v = new Vec2[n]; for (int i = 0; i < n; i++) v[i] = V((i + laid) * U.ST, tr.h[i + laid]); ChainShape s = new ChainShape(); s.createChain(v, n); earth.add(new Object[] {fix(gnd, s, 0, 1, "ground"), tr.hn * U.ST}); laid = tr.hn - 1;
    for (int q = ob0; q < tr.obs.size(); q++) { Ob o = tr.obs.get(q); if (o.own) { special(o); continue; } double y = hAt(o.x);
      switch (o.k) {
        case "log": o.y = y + o.r * .25; o.fx = fix(gnd, ball(o.x, o.y, o.r), 0, 1, "log"); break;
        case "rock": { o.y = y + o.r * .1; o.p = new double[8][]; double[] z = new double[16]; for (int i = 0; i < 8; i++) { double t = i / 8.0 * U.TAU, R = o.r * (.82 + U.hash(o.s + i, 61) * .3); o.p[i] = new double[] {Math.cos(t) * R * 1.35, Math.sin(t) * R}; z[i * 2] = o.x + o.p[i][0]; z[i * 2 + 1] = o.y + o.p[i][1]; } o.fx = fix(gnd, poly(z), 0, 1, "rock"); break; }
        case "ramp": o.fx = fix(gnd, poly(o.x, o.y, o.x + o.w, o.y, o.x + o.w, o.y + o.h), 0, 1.1, "wood"); break;
        case "pillar": o.fx = fix(gnd, poly(o.x - o.w / 2, o.y, o.x + o.w / 2, o.y, o.x + o.w / 2 + 8, o.y - 130, o.x - o.w / 2 - 8, o.y - 130), 0, 1, "rock"); break;
        case "plank": o.body = body(BodyType.STATIC, o.x, o.y, o.an, 0, 0); fix(o.body, box(o.w / 2 - .6, 5), 1.5, 1.1, "wood"); o.body.setUserData(o); o.t = 0; break;
        case "saw": o.body = body(BodyType.DYNAMIC, o.x, o.y, 0, 1.4, 0); fix(o.body, box(o.w / 2, 5), 1.1, 1.2, "wood"); hinge(gnd, o.body, o.x, o.y, .245); o.body.setTransform(V(o.x, o.y), .24f); break;
        case "lift": o.body = body(BodyType.KINEMATIC, o.x0, o.y, 0, 0, 0); fix(o.body, box(o.w / 2, 7), 0, 1.3, "wood"); break;
        default: { Body z = body(BodyType.DYNAMIC, o.x, y + o.y, 0, .6, .1); boolean tyre = o.k.equals("tyre"); fix(z, tyre ? ball(0, 0, 15) : box(14, 14), .28, Phys.LOOSE_SLIDES, o.k).setRestitution(tyre ? .35f : .1f); z.setUserData(o); o.dy = z; bodies.add(new Loose(z, o)); }
      } }
    for (int q = br0; q < tr.bridges.size(); q++) { Track.Bridge g = tr.bridges.get(q); int m = (int) Math.round((g.x1 - g.x0) / 30); double w = (g.x1 - g.x0) / m; Body prev = gnd; g.w = w; for (int i = 0; i < m; i++) { Body p = body(BodyType.DYNAMIC, g.x0 + w * (i + .5), g.y - 3, 0, 2.5, .4); fix(p, box(w / 2 - 1, 4), 2.6, 1.1, "wood"); hinge(prev, p, g.x0 + w * i, g.y - 3, 0); prev = p; g.pl.add(p); } hinge(prev, gnd, g.x1, g.y - 3, 0); }
  }
  static double swing(Ob o, double t) { return Math.sin((o.t + t) * o.sp + o.ph) * 1.15; }
  private void special(Ob o) {
    switch (o.k) {
      case "roof": o.fx = fix(gnd, poly(o.x0, o.y, o.x1, o.y, o.x1, o.y + 60, o.x0, o.y + 60), 0, .4, "rock"); break;
      case "hammer": o.body = body(BodyType.KINEMATIC, o.x, o.y, swing(o, 0), 0, 0); fix(o.body, ball(0, -o.l, 24), 0, .3, "hammer"); break;
      case "drum": o.body = body(BodyType.KINEMATIC, o.x, o.y, 0, 0, 0); fix(o.body, ball(0, 0, o.r), 0, 1, "drum"); o.body.setAngularVelocity((float) o.sp); break;
      case "elev": o.body = body(BodyType.KINEMATIC, o.x, o.y0, 0, 0, 0); fix(o.body, box(o.w / 2, 7), 0, 1.3, "wood"); break;
      default: }
  }
  private void spawn(double x) {
    ears.reset(); share = .5; if (c != null) { world.destroyBody(c); world.destroyBody(a); world.destroyBody(b); }
    bk = api.bike(); L = bk.L; r = bk.r; vmax = bk.ph.max / U.PPM; Phys p = bk.ph; double mc = BODY * p.mass, mw = 1.15 * p.mass * Math.PI * M(r) * M(r); all = mc + 2 * mw; double ma = p.rear.mass * all, mb = p.front.mass * all; mc = all - ma - mb; best = strongest(p.pull); double ang = Math.atan(tr.slope(x + L / 2));
    // the wheels hang free at first. `stand`: how high above the axles' line of the drawing they are when the bike stands
    hang[0] = M(p.stand) - p.rear.rest(mc * 13.5 / 2); hang[1] = M(p.stand) - p.front.rest(mc * 13.5 / 2); double y = Math.max(hAt(x), Math.max(hAt(x + L), hAt(x + L / 2))) + r + 4 - Math.min(hang[0], hang[1]) * U.PPM;
    c = body(BodyType.DYNAMIC, x + L / 2, y, ang, .5, .02); c.setBullet(true); bikeFix(c, poly(-L * .38, 9 + p.belly, L * .22, 6 + p.belly, L * .4, 40, -L * .5, 34), 1.6, p.scrape, "body"); bikeFix(c, ball(p.headX, p.headY, 11), .001, .4, "head");
    // what a lighter wheel does not weigh sits in the frame above it, so the bike turns as heavily as before
    // `com` and SPIN are those of the bike with its rider in his seat. What he weighs is taken out of it: the frame has the rest, so everything together stands and turns as heavily as before
    Weight w = p.rider; mr = w.mass * all; double mf = mc - mr; MassData m = new MassData(); m.mass = (float) mf; m.center.set((float) (-mr * w.atX / mf), (float) ((mc * M(p.com) - mr * w.atY) / mf)); m.I = (float) (SPIN * p.mass + (2 * mw - ma - mb) * M(L / 2) * M(L / 2) + mc * M(p.com) * M(p.com) - mr * (w.atX * w.atX + w.atY * w.atY)); c.setMassData(m); turns = SPIN * p.mass; seat();
    roll = M(r) - all * 13.5 / 2 / p.tyre[0] / 2; a = wheel(-L / 2, 0, ma, p.wheel[1] / 1000); ja = joint(a); b = wheel(L / 2, 1, mb, p.wheel[0] / 1000); jb = joint(b);
  }
  /** The rider: his mass, where he is, and the forces of the track on him in this step. */ public final Weight.Now man = new Weight.Now(); double mr, manX, manY; private double turns, /** Turning that the help for leaning has given in this jump, Nms. */ lent;
  /** Puts the rider in his seat, moving with the bike. */
  public void seat() { Weight w = bk.ph.rider; Vec2 p = c.getWorldPoint(VM(w.atX, w.atY)), v = c.getLinearVelocityFromWorldPoint(p); man.x = p.x; man.y = p.y; man.vx = v.x; man.vy = v.y; man.gx = man.gy = man.gvx = man.gvy = man.dx = man.dy = man.fx = man.fy = 0; }
  private static void bikeFix(Body q, Shape s, double density, double friction, String tag) { Fixture f = fix(q, s, density, friction, tag); f.setRestitution(.05f); f.getFilterData().groupIndex = -1; f.refilter(); }
  /** Where each wheel hangs when its suspension is all the way out, above the middle of the bike, m. */ final double[] hang = new double[2];
  private Body wheel(double X, int n, double mass, double spin) {
    Vec2 p = c.getWorldPoint(VM(M(X), hang[n])); Body w = body(BodyType.DYNAMIC, p.x * U.PPM, p.y * U.PPM, 0, .15, 0); w.setBullet(true); bikeFix(w, ball(0, 0, r), 1, 1.2, "wheel");
    MassData m = new MassData(); m.mass = (float) mass; m.I = (float) spin; w.setMassData(m); double[] t = bk.ph.tyre; w.m_tyre = new Tyre(t[0], t[1], t[2] / 1000, t[3]); return w; }
  private WheelJoint joint(Body w) { WheelJointDef j = new WheelJointDef(); j.initialize(c, w, w.getPosition(), VM(0, 1)); j.enableMotor = true; j.frequencyHz = 1; j.dampingRatio = 1; return (WheelJoint) world.createJoint(j); }
  /** Radius a wheel rolls on, m: a loaded tyre is a little flat, and the ground pushes halfway into the flat. */ private double roll;
  Leg leg(int n) { return n == 0 ? bk.ph.rear : bk.ph.front; }
  /** Of each leg in this step: force of the spring, of the rubber stops, and the damping of both, for the recorder; then the speed of the travel and how much of the rubber is squeezed, for the sounds. */ final double[][] now = new double[2][6]; /** How deep each wheel stands in water in this step, 0..1.3. */ private final double[] wetNow = new double[2];
  /** How far the suspension is pushed in, m; 0: rear, 1: front. */
  public double travel(int n) { return c.getLocalPoint((n == 0 ? a : b).getPosition()).y - hang[n]; }
  /** How far the shock is pushed in from where the bikes are drawn (wheels level with the middle of the frame), px, for the picture. */
  double shaft() { return (bk.ph.rear.shaft(travel(0)) + hang[0] / bk.ph.rear.lever) * U.PPM; }
  /**
   * The suspension's force for the coming step. The library's joint can hold any spring and damper: force = -(k C + d speed), worked out together with the ground and
   * the other wheel. So C (where the joint thinks its spring is slack), k and d are set anew each step to give exactly the force of our leg at this travel, and its damper.
   */
  private void suspend(int n, double h) {
    Body w = n == 0 ? a : b; WheelJoint j = n == 0 ? ja : jb; Leg l = leg(n); double y = c.getLocalPoint(w.getPosition()).y, x = y - hang[n]; Vec2 vw = w.getLinearVelocity(), vc = c.getLinearVelocityFromWorldPoint(w.getPosition()), up = c.getWorldVector(VM(0, 1)), p = w.getPosition(), z = c.getWorldCenter();
    double v = (vw.x - vc.x) * up.x + (vw.y - vc.y) * up.y, spring = l.spring(x), stops = l.stops(x), damper = l.damper(x, v), rubber = l.rubber(x, h), damp = damper + rubber, k = damp / (2 * h), s = (p.x - z.x) * up.y - (p.y - z.y) * up.x, feels = c.m_invMass + w.m_invMass + c.m_invI * s * s, rate = Math.sqrt(k * feels);
    j.getLocalAnchorA().y = (float) (y - (spring + stops) / k); j.setSpringFrequencyHz((float) (rate / U.TAU)); j.setSpringDampingRatio((float) (damp / 2 * feels / (2 * rate)));
    double[] q = now[n]; q[0] = spring; q[1] = stops; q[2] = damper; q[3] = rubber; q[4] = v; q[5] = l.press(x);
  }

  /**
   * The rider's own movement, and the push of his legs and arms: as much on the bike as on him. A bike that the library has put to sleep has a rider who sits still.
   * On the ground he goes where the button says. In the air he does what turns the bike that way: he pulls it up to him or pushes it down, and makes himself small. Nothing comes from nowhere: what the bike turns one way, he turns the other.
   */
  private void hold(double d, int lean, boolean gas) {
    moved = c.isAwake() || lean != 0; if (!moved) { man.fx = man.fy = 0; return; } Weight w = bk.ph.rider; boolean fly = air > .1 && lean != 0;
    man.aim(w, fly ? -lean * w.pull : lean < 0 ? -w.back : lean > 0 ? w.fwd : gas ? w.fwd * .25 : 0, fly ? -w.tuck : stand * w.up, d);
    Vec2 o = c.getPosition(), z = c.getWorldCenter(), u = c.getLinearVelocity(), r = c.getWorldVector(VM(1, 0)); man.hold(w, mr, o.x, o.y, r.x, r.y, z.x, z.y, u.x, u.y, c.getAngularVelocity(), c.m_invMass, c.m_invI, W.grav, d);
    c.applyForce(VM(-man.fx, -man.fy), VM(man.x, man.y));
  }
  /** After the library's step he moves on as well. */
  private void go(double d) { man.vx += (man.fx + manX) / mr * d; man.vy += ((man.fy + manY) / mr - W.grav) * d; man.x += man.vx * d; man.y += man.vy * d; }
  private boolean moved;

  /** Friction of a tyre on what it stands on: the ground's own, times what this bike's tyres make of it. */
  private double grip(Phys p, boolean wood, Track.Zone z) { if (wood) return Phys.WOOD * p.hard; switch (z == null ? W.ground : z.t) { case "mud": return Phys.MUD * p.mud; case "sand": return Phys.SAND * p.sand; case "scree": return Phys.SCREE * p.sand; case "rock": return Phys.ROCK * p.rock; case "ice": return Phys.ICE * p.snow; case "water": return Phys.BED * p.grass; case "snow": return Phys.SNOW * p.snow; case "grass": return Phys.GRASS * p.grass; default: return Phys.HARD * p.hard; } }
  /** How it lets go there, by its slip. */
  private Grip hold(Phys p, boolean wood, Track.Zone z) { return p.hold[TeleFields.ground(wood ? "wood" : z == null ? W.ground : z.t.equals("water") ? "bed" : z.t)]; }
  /** The help against spinning: the torque that is left of tq. All of it until the rear tyre slips more than is best for its hold; at 2.5 times that slip `ease` of it is taken back, but never so much that the tyre pulls less than it could; and less where sliding costs little, as on hard ground. */
  private double left(double tq, double h, Tyre t) { Grip g = t.grip; if (g == null) return tq; double u = U.clamp((t.now / g.slip - Phys.HELP_FROM) / (Phys.HELP_TO - Phys.HELP_FROM), 0, 1); return Math.min(tq, Math.max(tq * (1 - bk.ph.ease * Math.min(1, (1 - g.slide) / Phys.HELP_COST) * u), Phys.HELP_KEEP * t.could / h * roll)); }
  /** What that help took from the engine in this step, Nm, for the recorder. */ double eased;

  // ---- four driven wheels
  /** The switch: four driven wheels or two. Only a machine with `four` in Phys listens to it. */ public boolean want4; /** How far the front axle is in, 0..1. */ double in4; /** The front axle's part of the torque. */ private double share;
  /** Sets the switch with no moment in between, for tests. */ void set4(boolean on) { want4 = on; in4 = on ? 1 : 0; }
  /** The front's part of the torque tq; explained at front() in web/engine.js. way: -1 forward, 1 backward. */
  private double front(double tq, double way, double d) { double x = a.m_tyre.could, y = b.m_tyre.could; share += ((x + y > 0 ? y / (x + y) : .5) - share) * Math.min(1, d / .03); return in4 * U.clamp(tq * share + way * bk.ph.lock * (a.getAngularVelocity() - b.getAngularVelocity()), 0, tq); }

  // ---- the engine
  private static final double BODY = 3.2, SPIN = 1.55, AIR = 1.1, /** What the clutch lets through at the start. */ CLUTCH = 24;
  /** The engine at work: rpm and gear, for the pull and for the sound. */ public Motor motor; /** How loud all the other sounds of the ride are. */ public Ears ears; private double pops, best, all, trapped;
  /** The engine's pull at a share x of its top rpm. */
  static double pull(double[] p, double x) { double i = U.clamp(x, 0, 1) * 5; int j = Math.min(4, (int) i); return U.mix(p[j], p[j + 1], i - j); }
  private static double strongest(double[] p) { double m = 0; for (int i = 1; i <= 100; i++) m = Math.max(m, pull(p, i / 100.0) * i / 100); return m; }
  /** Force of the driven wheel on the road, from the engine's rpm and gear, at a share v of the top speed. */
  private double force(Phys p, double v) { Motor.Kind k = motor.m; double x = U.clamp(Math.max(motor.rpm / k.top, motor.gear > 0 ? 0 : k.slip), .05, 1), share = p.gears.length > 0 ? p.gears[motor.gear] : U.clamp(v / x, .3, 1.03); return Math.min(CLUTCH, (1 - .2 * dirt) * p.power * pull(p.pull, x) / (best * share * vmax)) * all * (motor.shift ? .4 : 1); }
  /** The loudest pop of the exhaust since the last call. */
  public double pop() { double p = pops; pops = 0; return p; }

  private final class Touch implements ContactListener {
    @Override public void beginContact(Contact k) { Object x = k.getFixtureA().getUserData(), y = k.getFixtureB().getUserData(); if ("head".equals(x) && hard(y) || "head".equals(y) && hard(x)) hit = true; }
    private boolean hard(Object o) { return o != null && !o.equals("tyre") && !o.equals("crate"); }
    @Override public void endContact(Contact k) {}
    @Override public void preSolve(Contact k, Manifold old) {
      Fixture x = k.getFixtureA(), y = k.getFixtureB(), w = "wheel".equals(x.getUserData()) ? x : "wheel".equals(y.getUserData()) ? y : null; if (w == null) return; Fixture o = w == x ? y : x; Track.Zone z = tr.zoneAt(px(w.getBody()));
      Object u = o.getBody().getUserData(); if (u instanceof Ob && ((Ob) u).k.equals("plank")) ((Ob) u).on = true;
      boolean loose = u instanceof Ob && ((Ob) u).dyn; k.setFriction((float) ((loose ? Phys.LOOSE_HOLDS : 1) * W.grip * (lvl.rain ? .94 : 1) * grip(bk.ph, "wood".equals(o.getUserData()), z))); k.m_grip = hold(bk.ph, "wood".equals(o.getUserData()), z); }
    @Override public void postSolve(Contact k, ContactImpulse i) { if (tele != null) tele.contact(k, i); }
  }

  // ---- telemetry
  /** The recorder; null in normal play. */ public Telemetry tele;
  /** Records every step from now on; 0 steps: stops. ring: keeps the last ones. */
  public Telemetry record(int steps, boolean ring) { return tele = steps > 0 ? new Telemetry(this, steps, ring) : null; }
  /** Name of the ground under a wheel. */
  String ground(Body q) { for (ContactEdge k = q.getContactList(); k != null; k = k.next) if (k.contact.isTouching() && ("wood".equals(k.contact.getFixtureA().getUserData()) || "wood".equals(k.contact.getFixtureB().getUserData()))) return "wood"; Track.Zone z = tr.zoneAt(px(q)); return z == null ? W.ground : z.t.equals("water") ? "bed" : z.t; }

  // ---- what the sounds of the ride go by, read from what the step has just worked out. It changes nothing, and it takes no memory
  void listen(double d, boolean braking) {
    double[] I = ears.in; for (int n = 0; n < 2; n++) { int o = n * Ears.WHEEL; Body q = n == 0 ? a : b; Tyre t = q.m_tyre; I[o + Ears.LOAD] = t.load / d; I[o + Ears.GOING] = t.going; I[o + Ears.SKID] = t.skid; I[o + Ears.GROUND] = t.load > 0 ? TeleFields.ground(ground(q)) : 0; I[o + Ears.SLIP] = t.grip == null ? 0 : t.grip.slip; I[o + Ears.WET] = wetNow[n]; I[o + Ears.DIP] = now[n][4]; I[o + Ears.DEEP] = now[n][5];
      I[o + Ears.BRAKE] = braking ? Math.abs((n == 0 ? ja : jb).getMotorTorque((float) (1 / d)) * (q.getAngularVelocity() - c.getAngularVelocity())) : 0; }
    Vec2 v = c.getLinearVelocity(); I[Ears.SPEED] = Math.sqrt(v.x * v.x + v.y * v.y); I[Ears.WEIGHT] = all * 13.5; I[Ears.TOP] = vmax; ears.step(d);
  }

  // ---- running
  private void chase() { chX = tr.cps.get(cpI) - 560; chW = 1.5; }
  private void respawn() { chase(); hit = false; flyer = null; fixPieces(); spawn(tr.cps.get(cpI)); air = spin = lent = stuck = down = trapped = 0; farX = tr.cps.get(cpI); }
  /** Back to the last flag. */
  public void back() { dead = 0; respawn(); }
  public void goCp(int i) { cpI = Math.min(i, tr.cps.size() - 1); chase(); spawn(tr.cps.get(cpI)); farX = tr.cps.get(cpI); snapCam(); }
  public void help(double v) { lvl.help = v; }
  public void jump(double x) { spawn(x); farX = x; while (cpI < tr.cps.size() - 1 && tr.cps.get(cpI + 1) < x) cpI++; snapCam(); }

  /** Planks, seesaws and crates go back to their place, so a fall never leaves the road blocked. */
  private void fixPieces() { for (Ob o : tr.obs) if (o.k.equals("plank")) { if (o.t == 0) continue; o.t = 0; o.on = false; o.body.setType(BodyType.STATIC); o.body.setTransform(V(o.x, o.y), (float) o.an); still(o.body); } else if (o.k.equals("saw") || o.dy != null) { Body q = o.body != null ? o.body : o.dy; boolean s = o.body != null; q.setTransform(V(o.x, s ? o.y : hAt(o.x) + o.y), s ? .24f : 0); still(q); q.setAwake(true); } }
  private static void still(Body q) { q.setLinearVelocity(new Vec2()); q.setAngularVelocity(0); }

  /** Endless road: add track ahead, drop what is far behind. */
  private void grow(double x) {
    int no = tr.obs.size(), nb = tr.bridges.size(), ns = tr.stars.size(); tr.extend(api.more(x / U.PPM)); lay(no, nb); for (int i = ns; i < tr.stars.size(); i++) if (U.hash(i + x, 77) < Math.min(.3, x / U.PPM / 4000)) tr.stars.get(i).v = 5;
    double lim = Math.min(x, tr.cps.get(cpI)) - 1800;
    ArrayList<Ob> ob = new ArrayList<Ob>(); for (Ob o : tr.obs) { if (o.right() > lim) { ob.add(o); continue; } if (o.fx != null) gnd.destroyFixture(o.fx); if (o.body != null) world.destroyBody(o.body); if (o.dy != null) { world.destroyBody(o.dy); for (int i = bodies.size() - 1; i >= 0; i--) if (bodies.get(i).o == o) bodies.remove(i); } } tr.obs = ob;
    ArrayList<Track.Bridge> br = new ArrayList<Track.Bridge>(); for (Track.Bridge q : tr.bridges) if (q.x1 > lim) br.add(q); else for (Body p : q.pl) world.destroyBody(p); tr.bridges = br;
    ArrayList<Track.Zone> zo = new ArrayList<Track.Zone>(); for (Track.Zone z : tr.zones) if (z.b > lim) zo.add(z); tr.zones = zo; ArrayList<Track.Pool> po = new ArrayList<Track.Pool>(); for (Track.Pool z : tr.pools) if (z.b > lim) po.add(z); tr.pools = po; ArrayList<Track.Pit> pi = new ArrayList<Track.Pit>(); for (Track.Pit z : tr.pits) if (z.b > lim) pi.add(z); tr.pits = pi;
    ArrayList<Track.Star> st = new ArrayList<Track.Star>(); for (Track.Star s : tr.stars) if (s.x > lim && !s.got) st.add(s); tr.stars = st; ArrayList<Track.Prop> pr = new ArrayList<Track.Prop>(); for (Track.Prop p : tr.props) if (p.x > lim) pr.add(p); tr.props = pr;
    for (int i = earth.size() - 1; i >= 0; i--) if ((Double) earth.get(i)[1] <= lim) { gnd.destroyFixture((Fixture) earth.get(i)[0]); earth.remove(i); }
  }

  boolean touching(Body q) { for (ContactEdge k = q.getContactList(); k != null; k = k.next) if (k.contact.isTouching() && !(k.other.getUserData() instanceof Ob && ((Ob) k.other.getUserData()).dyn)) return true; return false; }
  void add(char k, double x, double y, double vx, double vy, double r, double life) { if (parts.size() >= 380) return; Bit p = new Bit(); p.k = k; p.x = x; p.y = y; p.vx = vx; p.vy = vy; p.r = r; p.t = p.m = life; parts.add(p); }
  private void lens(boolean mud, int n) { for (int i = 0; i < n && drops.size() < 26; i++) { Drop d = new Drop(); d.mud = mud; d.x = rand(); d.y = rand() * .8; d.r = 5 + rand() * (mud ? 15 : 11); d.t = 1.6 + rand() * 1.2; d.s = rand() * 99; drops.add(d); } }
  private void die(double t, String s) { dead = t; api.say(s); api.crash(); api.fall(false); }
  private static void push(Body q, double x, double y) { q.applyForceToCenter(VM(x, y)); }

  /** One physics step of d seconds (1/120). */
  public void step(double d, boolean run) {
    if (bk.ph.four) in4 = U.clamp(in4 + (want4 ? d : -d) / bk.ph.time4, 0, 1); double vmax = bk.ph.four ? this.vmax * (1 - bk.ph.top4 * in4) : this.vmax;
    boolean on = run && dead <= 0, gas = on && key.gas, br = on && key.brake, skid = gas && br && Math.abs(c.getLinearVelocity().x) < 5; int lean = on ? (key.fwd ? 1 : 0) - (key.back ? 1 : 0) : 0; double help = lvl.help;
    boolean ta = touching(a), tb = touching(b), grounded = ta || tb; Vec2 v = new Vec2(c.getLinearVelocity()), dir = c.getWorldVector(VM(1, 0)); double ang = c.getAngle(), sp = v.x * dir.x + v.y * dir.y, wmax = vmax / roll;
    double x = px(c), sl = Math.atan(tr.slope(x)), rel = U.wrap(ang - sl); Track.Zone za = tr.zoneAt(px(a));
    double tq = 0, w = 0, bt = 0; Phys ph = bk.ph; double ms = ph.mass; if (on) { dirt = Math.max(0, dirt - d * .012); if (dirt > .6 && !told) { told = true; api.say("الوحل تقّلك! المي بتنضّفك"); } }
    if (tele != null) tele.begin(d);
    // caught between logs or stones with the gas held, on ground that is not a climb: after a moment the rider hops the bike out
    trapped = gas && grounded && Math.abs(v.x) < 1.2 && Math.abs(hAt(x + 70) - hAt(x - 70)) < 50 ? trapped + d : Math.max(0, trapped - d * 3); if (trapped > 1.6) { trapped = 0; all(2.6, Math.sqrt(W.grav * 1.9)); } if (tele != null) tele.mark(Telemetry.HOP);
    motor.go(d, Math.sqrt(v.x * v.x + v.y * v.y) / vmax, (bk.ph.four && in4 > 0 ? Math.abs(U.mix(a.getAngularVelocity(), b.getAngularVelocity(), share * in4)) : Math.abs(a.getAngularVelocity())) / wmax, gas, air < .1, skid && ta); pops = Math.max(pops, motor.pop);
    // the engine gives way when the front comes up too far: against the ground, and, on a climb, before the bike stands so steep that it falls over backwards
    double lim = Math.min(U.mix(1.2, .45, help) * (1 - .25 * ph.steady), Math.max(.3, ph.rider.helpLoop - Math.max(0, sl)));
    if (skid) { w = -wmax * 1.15; tq = 28 * ms * (1 - .2 * dirt); bt = 40 * ms; } else if (gas) { Grip g = a.m_tyre.grip; /* top speed is over the ground: a pulling tyre always slips a little, so the wheel may turn that much faster */ w = -wmax / (1 - (g == null ? 0 : U.clamp(a.m_tyre.slip, 0, g.slip))); tq = sp > vmax * 1.04 ? 0 : force(ph, sp / vmax) * (ph.four ? 1 - ph.loss4 * in4 : 1) * roll * (rel > lim ? Math.max(0, 1 - (rel - lim) * 4) : 1); } else if (br) { if (sp > .8) { tq = 26 * ms; bt = 16 * ms * ph.brake * U.clamp(1 - (-rel - ph.rider.helpNose) * 5, 0, 1); /* the front brake gives way before the bike goes over it */ } else { w = 9; tq = 12 * ms; } } else tq = 1.1 * ms;
    double tf = 0, wf = 0; if (ph.four && in4 > 0 && !skid && bt == 0) { tf = front(tq, w != 0 ? Math.signum(w) : -Math.signum(b.getAngularVelocity()), d); tq -= tf; Grip g = b.m_tyre.grip; wf = w < 0 ? -wmax / (1 - (g == null ? 0 : U.clamp(b.m_tyre.slip, 0, g.slip))) : w; }
    eased = 0; if (w < 0 && !skid) { double was = tq + tf; tq = left(tq, d, a.m_tyre); if (tf > 0) tf = left(tf, d, b.m_tyre); eased = was - tq - tf; }
    ja.setMotorSpeed((float) w); ja.setMaxMotorTorque((float) (done ? 14 * ms : tq)); jb.setMaxMotorTorque((float) (done ? 10 * ms : tf > 0 ? tf : bt)); jb.setMotorSpeed((float) (done ? 0 : wf)); sk = skid && ta ? 1 : 0;
    double slide = Math.abs(-a.getAngularVelocity() * roll - sp), slideB = tf > 0 ? Math.abs(-b.getAngularVelocity() * roll - sp) : 0, om = c.getAngularVelocity();
    if (grounded) {
      if (air > .32 && on) { double im = U.clamp(-lastV / 8, 0, 1.6); if (im > .45) { shake = im * .5; for (int i = 0; i < 6 * im; i++) add('d', x + (rand() - .5) * L, hAt(x) + 4, (rand() - .5) * 160, 20 + rand() * 40, 16 + rand() * 14, .8); } if (Math.abs(spin) > 5.2 && Math.abs(rel) < 1) { api.star(5); api.say("شقلبة! +5"); } }
      if (ta && tb || air > .1) spin = 0; air = lent = 0;
      if (on && ta && !tb && rel > .6) c.applyTorque((float) (ms * help * (-(rel - .6) * 30 - om * 3))); if (on && tb && !ta && rel < -.35) c.applyTorque((float) (ms * U.mix(.35, 1, help) * (-(rel + .35) * 46 - om * 4))); if (on && lean == 0) c.applyTorque((float) (-ms * ph.steady * 2.4 * om)); if (tele != null) tele.mark(Telemetry.BALANCE); if (lean != 0) c.applyTorque((float) (-lean * Math.max(0, ms * ph.agile * (lean < 0 ? ph.rider.helpBack : ph.rider.helpFwd) - mr * W.grav * Math.max(0, lean * man.dx)))); /* what his weight does not give yet */ if (tele != null) tele.mark(Telemetry.LEAN);
    } else { air += d; spin += om * d; lastV = v.y; if (on && air > .07) { Weight q = ph.rider; if (lean != 0) { double t = turns * AIR * (-lean * q.helpSpin * ph.agile - om) * q.helpTurn * ph.agile; c.applyTorque((float) t); lent += t * d; } else { c.applyTorque((float) (-lent * q.helpEase)); lent -= lent * q.helpEase * d; /* the bike settles towards the slope it flies to: gently always, strongly where the level helps */ double e = U.wrap(Math.atan(tr.slope(x + v.x * 14)) * .75 - ang), k = help * help, r = U.mix(q.helpCalm, q.helpLevel, k), to = U.mix(U.clamp(e * q.helpEven, -q.helpMost, q.helpMost), U.clamp(e * .6 * q.helpLevel, -4.8, 4.8), k); c.applyTorque((float) (turns * AIR * r * (to + (gas ? 1.7 : br ? -2.2 : 0) * help - om))); } } if (tele != null) tele.mark(Telemetry.AIR); }
    // in the air nothing outside slows the turning of the bike and its wheels: only what they and the rider do to each other
    c.setLinearDamping(grounded ? .02f : 0); c.setAngularDamping(grounded ? .5f : 0); a.setAngularDamping(grounded ? .15f : 0); b.setAngularDamping(grounded ? .15f : 0);
    wetNow[0] = wetNow[1] = 0; ground(a, ta, slide, d); ground(b, tb, slideB, d); if (tele != null) tele.mark(Telemetry.DRAG);
    if (ta && za == null && on && (skid || gas && slide > .6) && rand() < .5) { double X = px(a), Y = py(a); add('m', X - r * .7, Y - r * .6, -90 - rand() * 190, 60 + rand() * 190, 1 + rand() * 2.4, 1.1); if (rand() < .5) add('d', X - r, Y - r + 4, -50, 24, 12 + rand() * 12, 1); }
    // loose things that land in water float off and stop blocking the bike
    for (int i = 0; i < bodies.size(); i++) { Loose q = bodies.get(i); double Y = py(q.b); Track.Pool pool = tr.poolAt(px(q.b)); if (pool == null || Y > pool.l + 16) continue; if (!q.o.wet) { q.o.wet = true; q.b.getFixtureList().getFilterData().groupIndex = -1; q.b.getFixtureList().refilter(); } double m = q.b.getMass(); Vec2 u = q.b.getLinearVelocity(); push(q.b, -u.x * m * 1.6, m * (W.grav * U.clamp((pool.l + 12 - Y) / 14, 0, 2.2) - u.y * 3)); q.b.applyTorque((float) (-q.b.getAngularVelocity() * m * .12)); }
    if (run) for (int i = 0; i < tr.obs.size(); i++) { Ob o = tr.obs.get(i); if (o.k.equals("plank")) { if (o.on && o.t == 0) o.t = 1e-6; if (o.t > 0) { double was = o.t; o.t += d; if (was < .42 && o.t >= .42) { o.body.setType(BodyType.DYNAMIC); o.body.setAngularVelocity(o.i % 2 == 1 ? 1.5f : -1.5f); } } } else if (o.k.equals("lift")) { o.ph += d; double k = shuttle(o.ph, 1.4 + (o.x1 - o.x0) / 92); Vec2 q = o.body.getPosition(); o.body.setLinearVelocity(VM((U.mix(o.x0, o.x1, k) / U.PPM - q.x) / d, (o.y / U.PPM - q.y) / d)); } }
    special(d, on, x, py(c), v, sp, dir, grounded); if (tele != null) tele.mark(Telemetry.PARTS);
    suspend(0, d); suspend(1, d); hold(d, lean, gas); if (tele != null) tele.mark(Telemetry.LIMBS); if (c.isAwake()) { a.m_tyre.start(d); b.m_tyre.start(d); }
    if (tele != null) tele.go();
    world.step((float) d, 8, 4); if (moved) go(d); if (tele != null) tele.write(); listen(d, br && !gas && w == 0); manX = manY = 0;
    // the drawn tyres flatten as the real ones do; on rough ground and in the air the rider stands up
    double quick = Math.min(1, d * 60); sqA += (a.m_tyre.depth * U.PPM / r - sqA) * quick; sqB += (b.m_tyre.depth * U.PPM / r - sqB) * quick; double vy = c.getLinearVelocity().y; rough += (Math.abs(vy - lastVy) / d - rough) * d * 2.5; lastVy = vy; // how rough the ground feels, m/s²
    stand += ((air > .12 ? .8 : U.clamp((rough - 14) / 16, 0, 1)) - stand) * Math.min(1, d * 7);
    if (!run) return;
    double nx = px(c), ny = py(c); Track.Pool pool = tr.poolAt(nx); boolean fell = false; for (int i = 0; i < tr.pits.size(); i++) { Track.Pit p = tr.pits.get(i); if (nx > p.a && nx < p.b && ny < p.y - 60) fell = true; }
    if (on && (hit || fell || pool != null && pool.deep && ny < pool.l + 4)) { boolean wet = pool != null && pool.deep && !hit; dead = .62; api.say(wet ? "بلوووب! كمان مرة" : "أوبس! كمان مرة"); if (wet) ears.splash(1, true); else api.crash(); api.fall(false); Vec2 hd = c.getWorldPoint(V(-6, 56)); flyer = new Flyer(); flyer.x = hd.x * U.PPM; flyer.y = hd.y * U.PPM; flyer.vx = v.x * 32; flyer.vy = Math.max(120, v.y * 20 + 190); flyer.a = -ang; flyer.w = 5; }
    if (lvl.chase > 0 && on && !done) { if (chW > 0) chW -= d; else chX = Math.max(chX + lvl.chase * d, nx - 1000); if (nx - chX < 520) shake = Math.max(shake, .11 * (1 - (nx - chX) / 520)); if (dead <= 0 && nx - L * .5 < chX) die(.62, "لحقك! كمان مرة"); }
    // lying over or standing on its nose: count it as a fall, even if the helmet touched nothing
    down = on && air < .5 && (Math.abs(rel) > 1.15 || c.getWorldVector(VM(0, 1)).y < .2) && Math.abs(v.x) < 4 ? down + d : 0; if (down > .8) { down = 0; die(.5, "أوبس! كمان مرة"); }
    hit = false; if (dead > 0 && (dead -= d) <= 0) { dead = 0; respawn(); return; }
    if (on) {
      while (cpI < tr.cps.size() - 1 && nx > tr.cps.get(cpI + 1) + 40) cpI++; if (nx > farX + 25) { farX = nx; stuck = 0; } else if (gas) stuck += d;
      if (stuck > 7) { stuck = 0; api.say("يلا من جديد"); api.fall(true); fixPieces(); chase(); spawn(tr.cps.get(cpI)); farX = tr.cps.get(cpI); return; }
      for (int i = 0; i < tr.stars.size(); i++) { Track.Star s = tr.stars.get(i); if (!s.got && Math.hypot(s.x - nx, s.y - ny - 34) < 60) { s.got = true; api.star(s.v); } } }
    if (ta && Math.abs(sp) > 1 && za == null) { double X = px(a); double[] l = ruts.isEmpty() ? null : ruts.get(ruts.size() - 1); if (X > 0) { if (l != null && Math.abs(l[1] - X) < 30) l[1] = Math.max(l[1], X); else ruts.add(new double[] {X, X}); if (ruts.size() > 60) ruts.remove(0); } }
    if (lvl.endless && nx > tr.hn * U.ST - 3200) grow(nx);
    if (nx > tr.end && !done) { done = true; api.finish(); }
  }

  /** Mud: heavy and slippery, sprays. Water: drag, lift and waves. */
  private void ground(Body q, boolean t, double slide, double d) {
    double X = px(q), Y = py(q); Track.Zone z = tr.zoneAt(X); if (z == null) return; Vec2 vv = q.getLinearVelocity(); boolean rear = q == a;
    if (z.t.equals("mud")) { if (!t) return; double f = Track.fade(z, X); push(q, -vv.x * Phys.PLOUGH_MUD * bk.ph.mass * bk.ph.drag[0] * f, -vv.y * .6 * bk.ph.mass * f); double p = Math.abs(vv.x) * .5 + slide * .8; dirt = Math.min(1, dirt + p * f * .0243 * d); /* what flies is left to chance, what sticks is not */ if (rand() < p * .045 * f) { double k = rear ? -1 : rand() < .5 ? -1 : .6; for (int i = 0; i < 3; i++) { double s = rand(); add('m', X + k * r * .8, Y - r * .5, k * (60 + rand() * 60 * Math.min(6, p)) + vv.x * 22, 90 + rand() * 45 * Math.min(6, p), 1.4 + s * s * 5.5, 1.5); } if (rand() < .035 && p > 3) lens(true, 1); } }
    else if (z.t.equals("sand")) { if (!t) return; push(q, -vv.x * Phys.PLOUGH_SAND * bk.ph.mass * bk.ph.drag[1] * Track.fade(z, X), 0); if (rand() < Math.abs(vv.x) * .03 + slide * .06) add('s', X - r * .7, Y - r + 3, vv.x * 14 - 40 - rand() * 60, 40 + rand() * 60, 9 + rand() * 9, .7); }
    else if (z.t.equals("scree")) { if (!t) return; push(q, -vv.x * Phys.PLOUGH_SCREE * bk.ph.mass * bk.ph.drag[1] * Track.fade(z, X), 0); if (rand() < Math.abs(vv.x) * .02 + slide * .07) add('g', X - r * .7, Y - r + 3, -40 - rand() * 150, 60 + rand() * 170, 1.3 + rand() * 2.6, 1.1); }
    else if (z.t.equals("ice")) { if (t && slide > 1.5 && rand() < .3) add('w', X - r * .7, Y - r, -60 - rand() * 120, 60 + rand() * 90, .8 + rand(), .6); }
    else if (z.t.equals("water")) { Track.Pool pool = tr.poolAt(X); if (pool == null) return; double dep = U.clamp((pool.l - (Y - r)) / (2 * r), 0, 1.3); if (dep <= 0) return; wetNow[rear ? 0 : 1] = dep;
      push(q, -vv.x * (.32 + Math.abs(vv.x) * .11) * dep, 5 / 13.5 * W.grav * dep - vv.y * .9 * dep); int i = (int) U.clamp((X - pool.a) / 9, 1, pool.n - 2); double k = Math.abs(vv.x) + Math.abs(vv.y), j = Math.min(26, k * 2.2) * dep * d * 60; pool.v[i] -= j * .16; pool.v[Math.min(pool.n - 1, i + 2)] += j * .12; dirt = Math.max(0, dirt - .005);
      if (rand() < k * .085 * Math.min(1, dep * 2)) for (int n = 0; n < 3; n++) { double s = rand(); add('w', X + (rand() - .3) * r * 2, pool.l + 2, vv.x * (12 + rand() * 38) + (rand() - .5) * 130, 70 + rand() * 38 * Math.min(9, k), .7 + s * s * s * 2.6, 1.3); } if (rand() < k * .012) add('i', X, pool.l + 12, vv.x * 18, 30 + rand() * 50, 18 + rand() * 20, .8);
      if (!rear && k > 5 && T - wetT > .55) { wetT = T; ears.splash(Math.min(1, k / 11), false); if (k > 7) { lens(false, 7); shake = Math.max(shake, .16); for (int n = 0; n < 26; n++) { double s = rand(); add('w', X + (rand() - .5) * 40, pool.l, vv.x * 30 + (rand() - .4) * 330, 150 + rand() * 300, .8 + s * s * s * 3.4, 1.5); } for (int n = 0; n < 5; n++) add('i', X + (rand() - .5) * 70, pool.l + 16 + rand() * 26, vv.x * 20, 60 + rand() * 80, 22 + rand() * 22, .9); } } }
  }

  // ---- special parts
  /** 0 at one end, 1 at the other, resting at both. */
  static double shuttle(double t, double half) { double u = t % (half * 2); return u < half ? U.ease(U.clamp((u - .9) / (half - .9), 0, 1)) : 1 - U.ease(U.clamp((u - half - .9) / (half - .9), 0, 1)); }
  public boolean blowing(Ob o) { return !o.pulse || clock % 3.9 < 2.6; }
  private void all(double x, double y) { man.vx = x; man.vy = y;  c.setLinearVelocity(VM(x, y)); a.setLinearVelocity(VM(x, y)); b.setLinearVelocity(VM(x, y)); }
  private static void nudge(Body q, double x, double y) { Vec2 v = q.getLinearVelocity(); q.setLinearVelocity(VM(v.x + x, v.y + y)); }
  private void rise(Body q, double f) { push(q, 0, q.getMass() * (f - q.getLinearVelocity().y * 2.6)); }
  private void special(double d, boolean on, double x, double y, Vec2 v, double sp, Vec2 dir, boolean grounded) {
    clock += d; for (int i = 0; i < tr.obs.size(); i++) { Ob o = tr.obs.get(i); if (!o.own) continue;
      switch (o.k) {
        case "hammer": o.t += d; o.body.setAngularVelocity((float) ((swing(o, 0) - o.body.getAngle()) / d)); break;
        case "elev": { o.t += d; double k = shuttle(o.t, 1.5 + (o.y1 - o.y0) / 95); o.body.setLinearVelocity(VM(0, ((o.y0 + (o.y1 - o.y0) * k) / U.PPM - o.body.getPosition().y) / d)); break; }
        case "boost": if (on && grounded && x > o.x - 30 && x < o.x + o.w + 30 && v.x > -1) { double dv = Math.min(46 * d, 14.6 - sp); if (dv > 0) { nudge(c, dir.x * dv, dir.y * dv); nudge(a, dir.x * dv, dir.y * dv); nudge(b, dir.x * dv, dir.y * dv); man.vx += dir.x * dv; man.vy += dir.y * dv; } if (clock - o.at >= .6) api.boost(false); o.at = clock; } break;
        case "spring": if (on && grounded && Math.abs(x - o.x - o.w / 2) < 22 && clock - o.at >= .7 && y < o.y + 60) { o.at = clock; all(4.3 * Math.sqrt(W.grav / 13.5), Math.sqrt(2 * W.grav * (o.h + 78) / U.PPM)); c.setAngularVelocity(0); api.boost(true); } break;
        case "fan": if (on && x > o.a - 10 && x < o.b + 10 && y < o.y + 250 && blowing(o)) { double f = W.grav * U.clamp(1 + (o.y + 92 - y) / 80, 0, 2.3); rise(c, f); rise(a, f); rise(b, f); manY += mr * (f - man.vy * 2.6); } break;
        case "wind": if (on && x > o.a && x < o.b) { double f = -o.f * (grounded ? 1 : 1.35) * U.clamp(Math.min(x - o.a, o.b - x) / 80, 0, 1), own = mr / (mr + c.getMass()); push(c, f * (1 - own), 0); manX += f * own; } break;
        default: } }
  }

  /** The flag of the quad, for Bikes: explained at flutter() in web/engine.js. It only looks at the ride and never touches it. */ final double[] flag = new double[8];
  private void flutter(double dt) {
    double[] q = flag; Vec2 v = c.getLinearVelocity(); double a = c.getAngle(), co = Math.cos(a), s = Math.sin(a); boolean far = Math.hypot(v.x - q[5], v.y - q[6]) > 12; double ax = far ? 0 : U.clamp((v.x - q[5]) / dt, -90, 90), ay = far ? 0 : U.clamp((v.y - q[6]) / dt, -90, 90); q[5] = v.x; q[6] = v.y; q[7] += (Math.hypot(v.x, v.y) - q[7]) * Math.min(1, dt * 6); double w = q[7], G = W.grav;
    double push = 2.1 * (ax * co + (ay + G) * s + .4 * (ay * co - ax * s) * (q[0] < 0 ? -1 : 1) + .06 * v.x * Math.abs(v.x)), d = dt / 4; for (int i = 0; i < 4; i++) { q[4] += (push - 300 * q[0] - 5.5 * q[4]) * d; q[0] = U.clamp(q[0] + q[4] * d, -.75, .75); }
    double k = 13.5 / 12 * w; q[1] += U.wrap(Math.atan2(G + v.y * k, v.x * k + G * .45) - a - q[1]) * Math.min(1, dt * 9); q[2] += (U.clamp(.25 + w / 8, 0, 1) - q[2]) * Math.min(1, dt * 5); q[3] = (q[3] + dt * (1.6 + w * 3)) % (U.TAU * 100);
  }
  private void waves(double d) { for (Track.Pool p : tr.pools) { if (Math.abs((p.a + p.b) / 2 - camX) > 1500) continue; for (int k = 0; k < 2; k++) { for (int i = 1; i < p.n - 1; i++) p.v[i] += ((p.y[i - 1] + p.y[i + 1] - 2 * p.y[i]) * 190 - p.y[i] * 22 - p.v[i] * 1.5) * d / 2; for (int i = 1; i < p.n - 1; i++) p.y[i] = U.clamp(p.y[i] + p.v[i] * d / 2, -20, 34); } } }

  /** Moves everything on by dt seconds, in fixed physics steps whatever the screen's speed. */
  public void update(double dt, boolean run) {
    T += dt; acc = Math.min(acc + dt, .08); while (acc >= 1 / 120.0) { step(1 / 120.0, run); acc -= 1 / 120.0; } waves(dt); if (bk.ph.four && dt > 0) flutter(dt); shake = Math.max(0, shake - dt * 1.6);
    int n = 0; for (int i = 0; i < parts.size(); i++) { Bit p = parts.get(i); p.t -= dt; if (p.k == 'd' || p.k == 'i' || p.k == 's') { p.vx *= 1 - 1.8 * dt; p.vy *= 1 - 1.2 * dt; p.r += 26 * dt; } else p.vy -= 640 * dt; p.x += p.vx * dt; p.y += p.vy * dt; if ((p.k == 'm' || p.k == 'w') && p.vy < 0) { Track.Pool q = tr.poolAt(p.x); if (p.y < hAt(p.x) || q != null && p.y < q.l) { if (q != null) q.v[(int) U.clamp((p.x - q.a) / 9, 1, q.n - 2)] += 3; p.t = 0; } } if (p.t > 0) parts.set(n++, p); } while (parts.size() > n) parts.remove(parts.size() - 1);
    for (int i = drops.size() - 1; i >= 0; i--) { Drop q = drops.get(i); q.t -= dt; q.y += dt * (q.mud ? .015 : .07); if (q.t <= 0) drops.remove(i); }
    if (flyer != null) { Flyer f = flyer; f.t += dt; f.vy -= 640 * dt; f.x += f.vx * dt; f.y += f.vy * dt; f.a += f.w * dt; double g = hAt(f.x) + 12; if (f.y < g) { f.y = g; f.vy *= -.3; f.vx *= .7; f.w *= .6; f.a += ((Math.floor(f.a / Math.PI) + .5) * Math.PI - f.a) * Math.min(1, dt * 9); } }
    double x = px(c), y = py(c), vx = c.getLinearVelocity().x, z = 1.12 - U.clamp(Math.abs(vx) / 14, 0, 1) * .14; if (W.peak) z -= .06 + .2 * U.clamp((x - tr.end + 700) / 700, 0, 1); camX += (x + vx * 7 - camX) * Math.min(1, dt * 7); double ahead = W.peak ? y * .5 + Math.max(hAt(x + 70), y - 160) * .3 + U.clamp(hAt(x + 330), y - 190, y + 260) * .2 : y * .55 + hAt(x + 70) * .45; camY += (ahead - camY) * Math.min(1, dt * 5); camZ += (z - camZ) * Math.min(1, dt * 1.5);
  }

  // ---- what the game around it reads
  public double x() { return px(c); } public double y() { return py(c); } public double angle() { return c.getAngle(); } public double speed() { return c.getLinearVelocity().x; } public double turn() { return c.getAngularVelocity(); } public boolean onGround() { return touching(a) || touching(b); }
  public double progress() { return Double.isInfinite(tr.end) ? 0 : x() / tr.end; } public double mud() { return dirt; }
}
