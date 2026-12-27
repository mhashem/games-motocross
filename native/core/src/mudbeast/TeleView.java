package mudbeast;

/** Draws the last seconds of a recording over the ride, for tuning: start the desktop game with --telemetry. The same as show() in web/telemetry.js. */
final class TeleView {
  private static final String[] TITLES = {"travel, in is up", "slip", "load from the ground", "push along the ground", "energy held", "balance error of the energy"}, UNITS = {"mm", "m/s", "N", "N", "J", "J"};
  private static final double[] BY = {1000, 1, 1, 1, 1, 1}, LEAST = {100, 2, 60, 60, 50, 5};
  private static final int[] HELD = {TeleFields.at("e_move"), TeleFields.at("e_turn"), TeleFields.at("e_height"), TeleFields.at("e_spring")};
  private static final int[][] FIELDS = {{TeleFields.at("rear_travel"), TeleFields.at("front_travel")}, {TeleFields.at("rear_slip"), TeleFields.at("front_slip")}, {TeleFields.at("rear_load"), TeleFields.at("front_load")}, {TeleFields.at("rear_push"), TeleFields.at("front_push")}, {-1}, {TeleFields.at("e_rest")}};
  private static final int REAR = U.c("#338ced"), FRONT = U.c("#e76624"), TEXT = U.c("#efefef"), DIM = U.c("#9c9c9c"), BACK = U.alpha(U.c("#191919"), .84), LINE = U.c("#4a4a4a");
  private static double val(double[] d, int o, int f) { if (f >= 0) return d[o + f]; double s = 0; for (int k : HELD) s += d[o + k]; return s; }
  private static double at(double[] d, int o, String f) { return d[o + TeleFields.at(f)]; }
  private static void say(G g, String s, double x, double y, int c, int align) { g.ink(c); g.text(s, x, y, 11, G.BODY, align); }

  static void draw(G g, Telemetry t, double W, double H) {
    int n = t.rows(); if (n == 0) return; double[] d = t.data; int last = t.row(n - 1); double w = Math.min(230, W * .4), h = Math.min(74, Math.max(34, (H - 262) / TITLES.length)), x0 = 10, y = 64; g.save(); g.dash(); g.round(false);
    // the bike from the side: axles, the force of the ground on each wheel, and the centre of mass of everything
    double tall = 78, cx = x0 + w * .25, cy = y + tall * .72, k = 26, ox = (at(d, last, "rear_x") + at(d, last, "front_x")) / 2, oy = (at(d, last, "rear_y") + at(d, last, "front_y")) / 2; g.ink(BACK); g.rect(x0, y, w, tall - 4);
    for (int i = 0; i < 2; i++) { String s = i == 0 ? "rear" : "front"; double x = cx + (at(d, last, s + "_x") - ox) * k, yy = cy - (at(d, last, s + "_y") - oy) * k; g.ink(i == 0 ? REAR : FRONT); g.width(2); g.begin(); g.circle(x, yy, 9); g.stroke(); g.begin(); g.move(x, yy + 9); g.line(x, yy + 9 - Math.min(40, at(d, last, s + "_load") * .4)); g.stroke(); }
    g.ink(TEXT); g.disc(cx + (at(d, last, "mass_x") - ox) * k, cy - (at(d, last, "mass_y") - oy) * k, 4); double l = x0 + w * .47; say(g, "centre of mass", l, y + 10, DIM, -1); say(g, Math.round((at(d, last, "mass_x") - at(d, last, "rear_x")) / (at(d, last, "front_x") - at(d, last, "rear_x")) * 100) + "% to the front", l, y + 24, TEXT, -1);
    say(g, "gear " + (int) at(d, last, "gear") + ", " + Math.round(at(d, last, "rpm")) + " rpm", l, y + 40, TEXT, -1); say(g, "rear on " + TeleFields.GROUNDS[(int) at(d, last, "rear_ground")], l, y + 54, REAR, -1); say(g, "front on " + TeleFields.GROUNDS[(int) at(d, last, "front_ground")], l, y + 68, FRONT, -1); y += tall;
    for (int c = 0; c < TITLES.length; c++) { double lo = 1e18, hi = -1e18; for (int i = 0; i < n; i++) for (int f : FIELDS[c]) { double v = val(d, t.row(i), f) * BY[c]; lo = Math.min(lo, v); hi = Math.max(hi, v); } if (hi - lo < LEAST[c]) { double m = (hi + lo) / 2; lo = m - LEAST[c] / 2; hi = m + LEAST[c] / 2; } double top = y + 18, z = (h - 27) / (hi - lo); g.ink(BACK); g.rect(x0, y, w, h - 4);
      if (lo < 0 && hi > 0) { g.ink(LINE); g.width(1); g.begin(); g.move(x0, top + hi * z); g.line(x0 + w, top + hi * z); g.stroke(); } StringBuilder now = new StringBuilder();
      for (int j = 0; j < FIELDS[c].length; j++) { int f = FIELDS[c][j]; g.ink(j == 0 ? REAR : FRONT); g.width(1.5); g.begin(); for (int i = 0; i < n; i += 2) g.line(x0 + (i + t.steps - n) / (double) t.steps * w, top + (hi - val(d, t.row(i), f) * BY[c]) * z); g.stroke(); now.append(j > 0 ? " / " : "").append(String.format(java.util.Locale.ROOT, LEAST[c] < 10 ? "%.1f" : "%.0f", val(d, last, f) * BY[c])); }
      say(g, TITLES[c], x0 + 5, y + 9, DIM, -1); say(g, now + " " + UNITS[c], x0 + w - 5, y + 9, TEXT, 1); y += h; }
    g.restore();
  }
  private TeleView() {}
}
