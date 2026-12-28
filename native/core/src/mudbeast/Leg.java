package mudbeast;

/**
 * One end of the bike's suspension: a spring with preload, a damper for each direction, a rubber stop at each end of the travel, and the lever that drives a rear shock.
 * Lengths are metres of the wheel's own travel: 0 is hanging free, `travel` is pushed in as far as it goes. The same sums as in web/suspension.js: change both. Explained in docs/SUSPENSION.md.
 */
public final class Leg {
  /** Share of the whole bike's weight that moves with the wheel. */ public final double mass;
  public final double travel, rate, pre, compress, rebound, hold; /** The rubber at the end: length, stiffness when all of it is squeezed, damping then. */ final double stop, stopRate, stopDamp; /** The one that ends the way out. */ final double topRate, topDamp;
  /** How far the wheel moves for each millimetre of the shock, at the start; and how much further the shock moves at the end, 0: the same. */ final double lever, gain;

  public Leg(double mass, double travel, double rate, double pre, double compress, double rebound, double hold, double stop, double stopRate, double stopDamp, double topRate, double topDamp, double lever0, double lever1) {
    this.mass = mass; this.travel = travel / 1000; this.rate = rate; this.pre = pre / 1000; this.compress = compress; this.rebound = rebound; this.hold = hold; this.stop = stop / 1000; this.stopRate = stopRate; this.stopDamp = stopDamp; this.topRate = topRate; this.topDamp = topDamp; lever = lever0; gain = lever0 / lever1 - 1; }
  /** How much faster the shock moves here than at the start of the travel. */
  double ratio(double x) { return 1 + gain * Math.max(0, x) / travel; }
  /** How far the shock is pushed in, in millimetres of the wheel at the start of the travel. */
  private double shock(double x) { return x + gain * Math.max(0, x) * x / travel / 2; }
  /** How far the real shock is pushed in, m. */
  public double shaft(double x) { return shock(x) / lever; }
  /** How deep the rubber is squeezed. */
  private double deep(double x) { return Math.max(0, x - travel + stop); }
  /** How much of the rubber at the end is squeezed, 0..1, for the sound. */
  double press(double x) { return Math.min(1, deep(x) / stop); }
  double spring(double x) { return ratio(x) * rate * (pre + shock(x)); }
  double stops(double x) { double u = deep(x); return stopRate * u * u / stop / 2 + topRate * Math.min(0, x); }
  double energy(double x) { double q = pre + shock(x), u = deep(x), o = Math.min(0, x); return rate * (q * q - pre * pre) / 2 + stopRate * u * u * u / stop / 6 + topRate * o * o / 2; }
  /** Force of the damper for each m/s; v: pushed in is +. Light where the bike rides, so the wheel can follow small bumps, and 1 + hold times as strong at the end of the travel, for landings. */
  double damper(double x, double v) { double r = ratio(x), in = Math.max(0, x) / travel; return (v > 0 ? compress : rebound) * r * r * (1 + hold * in * in); }
  /** The same for the two rubbers. Never less than what a step of h seconds needs to stay calm on them. */
  double rubber(double x, double h) { double u = deep(x); return u > 0 ? Math.max(stopDamp * Math.min(1, u / stop), stopRate * u / stop * h / 2) : x < 0 ? topDamp : 0; }
  /** Where it stands still under a load. */
  public double rest(double load) { double a = -.02, b = travel; for (int i = 0; i < 50; i++) { double m = (a + b) / 2; if (spring(m) + stops(m) < load) a = m; else b = m; } return (a + b) / 2; }
}
