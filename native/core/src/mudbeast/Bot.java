package mudbeast;

import java.util.ArrayList;
import org.jbox2d.common.Vec2;

/** An imperfect automatic rider, for tests. It picks a new pace after every fall and makes mistakes on purpose. */
public final class Bot implements Engine.Api {
  public final Engine e = new Engine(this); public int falls, coins; public double time; public boolean over; public String where = ""; private final Bikes.Bike bike; private Pieces.Random road; private final ArrayList<String> last = new ArrayList<String>(); private final double skill = .93; private long q; private double back;
  public Bot(Bikes.Bike bike) { this.bike = bike; }
  @Override public Bikes.Bike bike() { return bike; }
  @Override public String more(double m) { return endless(m, road, last, e); }
  /** Four more pieces for the endless road, harder with distance. */
  public static String endless(double m, Pieces.Random R, ArrayList<String> last, Engine e) { double hard = Math.min(1.3, m / 2400); if (m > 0) e.help(Math.max(.12, 1 - m / 2400)); StringBuilder s = new StringBuilder(m > 0 ? "" : "flat 4"); for (int i = 0; i < 4; i++) { if (s.length() > 0) s.append('|'); s.append(Pieces.next(m > 0 || i > 0 ? Math.min(1.35, hard + i * .02) : 0, R, last, true)).append("|cp"); } return s.toString(); }
  @Override public double night() { return 0; } @Override public void star(int v) { coins += v; } @Override public void finish() { over = true; } @Override public void fall(boolean soft) { falls++; }
  @Override public void say(String s) {} @Override public void crash() {} @Override public void boost(boolean up) {}

  private double R() { return (double) (q = q * 16807 % 2147483647L) / 2147483647L; }
  private boolean gas, brake, forced;
  private void halt(double x, boolean go, double v) { double X = e.x(), s = e.speed(); if (X < x - 40) { double m = Math.min(v, (x - X) / 40 + 1.2); gas = s < m; brake = s > m + .8; } else { gas = go; brake = !go && s > .2; } forced = true; }
  private Ob near(String k, double a, double b) { double x = e.x(); for (Ob o : e.tr.obs) if (o.k.equals(k) && x > o.left() - a && x < o.right() + b) return o; return null; }
  /** Rides for the clock: near full speed, no stops. */ public boolean quick; /** For mountain trails: full gas on a climb, and the brake on a steep way down. */ public boolean climb; private double pv, pk, po; private int cp = -1; private Ob fan; private boolean was;

  /** Holds the 4x4 switch where it is instead of using it as a rider would. */ public boolean held4; private double slow;
  /** A machine with a 4x4 button: four driven wheels where it climbs, where the ground is loose or rough now or soon, and when it hardly moves; two elsewhere, for the speed. */
  private void drive(double x, double v) { if (held4) return; slow = e.onGround() && v < 1.5 ? slow + 1 / 30.0 : 0; boolean on = slow > .4 || Math.max(e.hAt(x + 120) - e.hAt(x), e.hAt(x + 40) - e.hAt(x - 40)) > 22; for (Track.Zone z : e.tr.zones) on |= !z.t.equals("grass") && x > z.a - 120 && x < z.b + 20; e.want4 = on; }
  /** Called after every step, if set: to listen or to look. */ public Runnable each;
  public void start(Level l, long seed) { q = seed * 7919 + 17; road = Pieces.seeded(seed * 77 + 11); last.clear(); e.rnd = new java.util.Random(seed); e.build(l); falls = coins = 0; time = 0; over = false; cp = -1; hard.clear(); }
  /** Falls and rescues at each flag. */ public final java.util.TreeMap<Integer, Integer> hard = new java.util.TreeMap<Integer, Integer>();
  /** Gives up after so many falls at one flag; 0: never. */ public int most;
  /** Rides until the end or the time limit. */
  public boolean ride(double cap) {
    boolean ch = e.lvl.chase > 0; int seen = -1; double hold = 0;
    while (!over && time < cap) {
      double x = e.x(), v = e.speed(), y = e.y();
      if (cp != e.cpI || seen != falls) { if (seen >= 0 && seen != falls) { int n = (hard.containsKey(e.cpI) ? hard.get(e.cpI) : 0) + 1; hard.put(e.cpI, n); if (n == most) break; } seen = falls; cp = e.cpI; pv = (ch ? 9 : 6.2) + R() * (ch ? 4 : 6.6); pk = .5 + R() * 1.2; po = R() * .3 - .05; hold = !ch && R() < .5 ? R() * 3 : 0; if (quick) { pv = 9 + R() * 5; hold = 0; } }
      if (bike.ph.four) drive(x, v); gas = v < pv; brake = v > pv + 3; forced = false; int lean = 0; if (hold > 0) { hold -= 1 / 30.0; gas = false; brake = v > .5; }
      if (climb) { double s = e.tr.slope(x + 50); if (s > .2) { gas = true; brake = false; hold = 0; } else if (s < -.3) { gas = v < pv * .5; brake = v > pv * .8; } for (Track.Pit p : e.tr.pits) if (x < p.b && x > p.a - 420) { gas = true; brake = false; hold = 0; } for (Ob o : e.tr.obs) if (o.rock && x < o.x1 && x > o.x0 - 330 && s < .2) { gas = v < 4.2; brake = v > 5.2; } }
      Ob lift = near("lift", 420, 20), elev = near("elev", 420, 90), wind = near("fan", 420, 20);
      if (near("boost", 130, 620) != null) { gas = true; brake = false; } if (near("wind", 60, 0) != null || near("spring", 200, 0) != null) { gas = v < Math.max(pv, 8); brake = false; }
      if (lift != null && x <= lift.x1 + 8) { double X = lift.body.getPosition().x * 50; if (Math.abs(x - X) < 72 && y > lift.y + 4) { gas = X > lift.x1 - 6 || x < X - 8 && v < 1.2; brake = !gas && v > .4; forced = true; } else halt(lift.x0 - 150, X < lift.x0 + 6 && v < 4.2, 7); }
      if (elev != null && x < elev.x + 84) { double Y = elev.body.getPosition().y * 50; if (Math.abs(x - elev.x) < 74 && y > Y + 4) { gas = Y > elev.y1 - 5 || x < elev.x - 14 && v < 1.2; brake = !gas && v > .3; forced = true; } else halt(elev.x - 152, Y < elev.y0 + 5 && v < 4, 7); }
      if (wind != null && wind.pulse && x < wind.a - 60) { boolean on = e.blowing(wind); if (fan != wind) { fan = wind; was = true; wind.go = false; } if (on && !was) wind.go = true; if (!on) wind.go = false; was = on; if (wind.go) { gas = true; brake = false; forced = true; } else halt(wind.a - 230, false, 7); } else if (wind != null && x < wind.a) { gas = v < Math.max(pv, 7.5); brake = false; }
      ArrayList<Ob> ham = new ArrayList<Ob>(); for (Ob o : e.tr.obs) if (o.k.equals("hammer") && o.x > x - 40 && o.x < x + 430) ham.add(o);
      if (!ham.isEmpty() && e.dead <= 0) { if (clear(ham, x, y, v)) { gas = v < 7.5; brake = false; } else for (Ob o : ham) if (o.x > x + 40) { halt(Math.max(x, o.x - 118), false, 7); break; } forced = true; }
      double rel = U.wrap(e.angle() - Math.atan(e.tr.slope(x))), err = rel - (e.onGround() ? po : .06) + e.turn() * .16; if (Math.abs(err) > .3 / pk && R() < skill) lean = err > 0 ? 1 : -1; if (R() > skill + .04) { if (!forced) gas = R() < .7; lean = R() < .5 ? 1 : -1; }
      e.key.gas = gas; e.key.brake = brake && !gas; e.key.back = lean < 0; e.key.fwd = lean > 0; for (int i = 0; i < 4 && !over; i++) { e.step(1 / 120.0, true); time += 1 / 120.0; if (each != null) each.run(); }
    }
    where = "x " + (int) e.x() + ", flag " + e.cpI + " of " + (e.tr.cps.size() - 1); return over;
  }
  private static boolean clear(ArrayList<Ob> ham, double x, double y, double v) { double X = x; v = Math.max(0, v); Ob end = ham.get(ham.size() - 1); for (double t = 0; t < 2.6; t += 1 / 30.0) { v = Math.min(7.5, v + 5.4 / 30); X += v * 50 / 30; for (Ob o : ham) { if (X > o.x + 110) continue; double a = Engine.swing(o, t); if (Math.abs(o.x + Math.sin(a) * o.l - X) < 74 && o.y - Math.cos(a) * o.l - 24 < y + 112) return false; } if (X > end.x + 110 || X > x + 330) break; } return true; }
}
