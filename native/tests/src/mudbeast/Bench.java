package mudbeast;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;

/** A test bench: every bike on the same made-up roads, one thing measured at a time. The same bench for the browser is tests/bench.js. */
final class Bench {
  static final String[] NAMES = {"start", "corner", "straight", "top", "brake", "hard", "rock", "mud", "sand", "hill", "bog", "dune", "stones", "turn", "lift"};
  private static final double D = 1 / 120.0; private static final int NO = -1;
  private final Bot b; private final Engine e; private double t;
  private Bench(int k) { b = new Bot(Check.BIKES.all[Math.min(k, Bikes.QUAD)]); e = b.e; e.want4 = k > Bikes.QUAD; }
  /** Every vehicle, and the quad once more with four driven wheels. */ private static final int ROWS = Bikes.COUNT + 1;

  /** A road on hard ground in the desert, with half of the balance help. */
  private void road(String p) { Level l = new Level(); l.n = "bench"; l.p = p; l.w = 5; l.help = .5; b.start(l, 1); t = 0; e.key.clear(); for (int i = 0; i < 90; i++) e.step(D, true); }
  /** One step. A calm rider leans against what the bike does; hands off when lean is false. */
  private void go(boolean gas, boolean brake, boolean lean) { double x = U.wrap(e.angle() - Math.atan(e.tr.slope(e.x()))) + e.turn() * .16; e.key.gas = gas; e.key.brake = brake; e.key.fwd = lean && x > .28; e.key.back = lean && x < -.28; e.step(D, true); t += D; }
  private boolean ok(double limit) { return b.falls == 0 && t < limit; }
  /** Rolls at a steady speed to a place. */
  private void roll(double v, double x) { while (e.x() < x && ok(60)) go(e.speed() < v, false, true); t = 0; }

  private double climbs(String ground) { int best = 0; for (int a = 8, miss = 0; a <= 60 && miss < 2; a++) { road("flat 30|slope " + a + " 50 " + ground + "|flat 30"); double at = 70 * 14; roll(3, at); double end = at + 49 * 14; while (e.x() < end && ok(14)) go(true, false, true); if (e.x() >= end) { best = a; miss = 0; } else miss++; } return best; }
  private double cross(String p, double v, double x0, double x1) { road(p); roll(v, x0); while (e.x() < x1 && ok(40)) go(true, false, true); return b.falls > 0 || t >= 40 ? NO : t; }

  private double[] all() {
    double[] r = new double[NAMES.length];
    // from standing to 6 m/s; the time for 120 m; the speed reached there; then the way to a stop from 10 m/s
    road("slope 0 700"); while (e.speed() < 6 && ok(20)) go(true, false, true); r[0] = t; double x0 = 200; while (e.x() < x0 + 6000 && ok(60)) go(true, false, true); r[2] = t; r[3] = e.speed();
    road("slope 0 700"); while (e.speed() < 10 && ok(40)) go(true, false, true); x0 = e.x(); while (e.speed() > .3 && ok(60)) go(false, true, true); r[4] = (e.x() - x0) / 50;
    // out of a corner, four times: fast, brake down to 3.5 m/s, then gas until 9 m/s
    road("slope 0 700"); for (int i = 0; i < 4; i++) { while (e.speed() < 9.5 && ok(40)) go(true, false, true); while (e.speed() > 3.5 && ok(40)) go(false, true, true); double from = t; while (e.speed() < 9 && ok(40)) go(true, false, true); r[1] += (t - from) / 4; }
    r[5] = climbs("hard"); r[6] = climbs("rock"); r[7] = climbs("mud"); r[8] = climbs("sand");
    r[9] = cross("flat 30|slope 24 150|flat 30", 3, 980, 980 + 2000); r[10] = cross("flat 30|slope 0 200 mud|flat 30", 5, 980, 980 + 2000); r[11] = cross("flat 30|slope 0 200 sand|flat 30", 5, 980, 980 + 2000); r[12] = cross("flat 30|rocks 60|flat 30", 5, 980, 980 + 800);
    // in the air: how long to turn a quarter circle back
    road("flat 60|drop 230|drop 230|flat 60"); roll(9, 100 * 14 + 30); t = 0; double a0 = e.angle(); int n = 0; while (e.angle() - a0 < 1.2 && n++ < 400) { e.key.clear(); e.key.back = e.air > .05; e.step(D, true); if (e.air > .05) t += D; } r[13] = n < 400 ? t : NO;
    // full gas up a hill with the hands still: how far the front wheel comes up, degrees
    road("flat 30|slope 20 80|flat 30"); roll(3, 1100); double up = 0; while (t < 1.6 && b.falls == 0) { go(true, false, false); up = Math.max(up, U.wrap(e.angle() - Math.atan(e.tr.slope(e.x())))); } r[14] = Math.toDegrees(up);
    return r;
  }

  /** The browser's numbers and these may differ by so much: whole degrees for the climbs, degrees for the front wheel, otherwise a share. */
  private static double allowed(String n, double v) { switch (n) { case "hard": case "rock": case "mud": case "sand": return 1; case "lift": return 1; case "stones": case "corner": case "brake": return v * .1; default: return v * .04; } }
  private static int col(String n) { for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(n)) return i; throw new IllegalArgumentException(n); }
  private static double at(double[][] r, String id, String n) { for (int k = 0; k < r.length; k++) if (Climb.name(k).equals(id)) return r[k][col(n)]; throw new IllegalArgumentException(id); }
  private static final String ALL = "trail scram maxi red green orange blue moto", MX = "red green orange blue";
  /** Every bike of the first list has a smaller number than every bike of the second. */
  private static void less(double[][] r, String who, String n, String few, String many) { for (String a : few.split(" ")) for (String b : many.split(" ")) if (!a.equals(b) && !(at(r, a, n) < at(r, b, n))) Check.fail(who + " bench: in '" + n + "' " + a + " (" + at(r, a, n) + ") should be under " + b + " (" + at(r, b, n) + ")"); }
  /** Who is better at what. This is the character of the bikes: change it only on purpose. */
  private static void character(double[][] r, String who) {
    less(r, who, "straight", "moto", ALL); less(r, who, "straight", "red", "green orange blue trail scram maxi"); less(r, who, "top", ALL, "moto"); less(r, who, "top", "green orange blue", "red"); // supermoto fastest on hard ground, red the fastest 450
    less(r, who, "corner", "blue", MX); less(r, who, "corner", MX, "orange"); less(r, who, "corner", ALL, "maxi"); // blue pulls out of a corner, orange is mild at the bottom
    less(r, who, "brake", "moto", ALL); less(r, who, "hard", ALL, "moto"); // road tyres hold best on hard ground
    for (String g : new String[] {"mud", "sand"}) { less(r, who, g, "trail", MX); less(r, who, g, "scram", "trail"); less(r, who, g, "maxi", "scram"); less(r, who, g, "moto", "maxi"); } less(r, who, "rock", "scram maxi moto", MX + " trail"); less(r, who, "rock", "maxi", ALL); // the 450s climb best on loose ground
    less(r, who, "hill", ALL, "maxi"); less(r, who, "bog", ALL, "moto"); less(r, who, "bog", MX, "trail scram maxi moto"); less(r, who, "dune", MX, "trail scram maxi moto"); less(r, who, "stones", ALL, "maxi");
    // the quad: the slowest at the top and heavy to turn, its front wheels stay down better than on any 450; four driven wheels cost speed and climb loose ground steeper than anything else
    less(r, who, "top", "quad4", "quad"); less(r, who, "top", "quad", ALL); less(r, who, "straight", ALL, "quad"); less(r, who, "straight", "quad", "quad4"); less(r, who, "turn", ALL, "quad"); less(r, who, "lift", "quad quad4", MX); for (String g : new String[] {"mud", "sand"}) { less(r, who, g, ALL + " quad", "quad4"); less(r, who, g, "quad", MX); }
    less(r, who, "turn", "orange", ALL); less(r, who, "turn", ALL, "maxi"); less(r, who, "lift", "maxi", ALL); less(r, who, "lift", "green", MX); // orange lightest in the air, green the easiest 450 to keep down
  }

  static void all(String file) throws Exception {
    double[][] r = new double[ROWS][], web = new double[ROWS][NAMES.length]; StringBuilder h = new StringBuilder(String.format("%-8s", "bike")); for (String s : NAMES) h.append(String.format("%9s", s)); System.out.println(h);
    for (int k = 0; k < ROWS; k++) { r[k] = new Bench(k).all(); StringBuilder s = new StringBuilder(String.format("%-8s", Climb.name(k))); for (double v : r[k]) s.append(String.format(Locale.ROOT, "%9.2f", v)); System.out.println(s); }
    List<String> l = Files.readAllLines(Paths.get(file)); if (!l.get(0).equals("bike " + String.join(" ", NAMES))) Check.fail("other columns in " + file); double worst = 0; String where = "";
    for (int k = 0; k < ROWS; k++) { String[] p = l.get(k + 1).split(" "); if (!p[0].equals(Climb.name(k))) Check.fail("other bikes in " + file); for (int i = 0; i < NAMES.length; i++) { double w = web[k][i] = Double.parseDouble(p[i + 1]), off = Math.abs(w - r[k][i]), ok = allowed(NAMES[i], w) + 1e-6; if (off / ok > worst) { worst = off / ok; where = p[0] + " " + NAMES[i] + " " + w + " against " + r[k][i]; } if (off > ok) Check.fail("bench: " + p[0] + " " + NAMES[i] + " is " + r[k][i] + " here and " + w + " in the browser"); if (r[k][i] < 0 || w < 0) Check.fail("bench: " + p[0] + " cannot do " + NAMES[i]); } }
    character(r, "Java"); character(web, "browser"); System.out.printf(Locale.ROOT, "%d numbers agree with the browser; the furthest apart uses %.0f%% of what is allowed: %s%n", ROWS * NAMES.length, worst * 100, where);
  }
}
