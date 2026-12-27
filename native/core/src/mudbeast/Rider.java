package mudbeast;

/** The rider: jointed parts, each drawn once into a picture (RiderArt), and the poses that move them. The same as web/rider.js: change both. */
final class Rider {
  static final double FLY_X = -6, FLY_Y = -56; private static final double K = .2, UP = 17, LOW = 17, THIGH = 23.6, SHIN = 23.8, BACK = 26;

  /** Where a bike holds its rider: seated hip, peg, grip, and how far one can stand up (0..1). */
  static final class Seat { final double hx, hy, fx, fy, gx, gy, stand; Seat(double... p) { hx = p[0]; hy = p[1]; fx = p[2]; fy = p[3]; gx = p[4]; gy = p[5]; stand = p[6]; } }

  // ---- making the pictures
  static final class Look {
    private final G.Img[] near = new G.Img[RiderArt.OPS.length], far = new G.Img[RiderArt.OPS.length]; private final int[] suit;
    Look(G screen, int[] suit) { this.suit = suit; for (int i = 0; i < near.length; i++) { near[i] = make(screen, i, false); if (RiderArt.FAR[i]) far[i] = make(screen, i, true); } }
    void free() { for (int i = 0; i < near.length; i++) { near[i].free(); if (far[i] != null) far[i].free(); } }

    private static int tone(int v, double t) { return (int) Math.floor((t < 0 ? v * (1 + t) : v + (255 - v) * t) + .5); }
    private int hue(String s) { int k = "MDASTBG".indexOf(s.charAt(0)); if (k < 0) return U.c(s); int c = suit[k]; if (s.length() == 1) return c; double t = Integer.parseInt(s.substring(s.charAt(1) == '+' ? 2 : 1)) / 100.0; return 0xff000000 | tone(c >> 16 & 255, t) << 16 | tone(c >> 8 & 255, t) << 8 | tone(c & 255, t); }
    private void ink(G g, String s) { String[] q = s.split(" "); if (q.length < 6) { g.ink(hue(s)); return; } int[] c = new int[q.length - 4]; for (int i = 0; i < c.length; i++) c[i] = hue(q[i + 4]); g.linear(Double.parseDouble(q[0]), Double.parseDouble(q[1]), Double.parseDouble(q[2]), Double.parseDouble(q[3]), c); }
    private void line(G g, String d, String paint, double w) { ink(g, paint); g.width(w); g.svg(d); g.stroke(); }
    private G.Img make(G screen, int id, boolean dark) {
      int[] b = RiderArt.BOX[id]; G.Img pic = screen.make(b[2], b[3]); G g = pic.pen(); g.save(); g.translate(-b[0], -b[1]); g.round(true);
      for (String op : RiderArt.OPS[id]) { String[] o = op.split("\\|"); char k = o[0].charAt(0);
        if (k == 'f' || k == 'p') { ink(g, o[2]); g.svg(o[1]); g.fill(); } if (k == 'l') line(g, o[1], o[2], Double.parseDouble(o[3])); if (k == 'e') g.restore();
        if (k == 'c' || k == 'p') { g.save(); g.svg(o[1]); g.clip(); } if (k == 'p') { g.translate(0, -1.6); line(g, o[1], o[4], 4); g.translate(0, 3); line(g, o[1], o[3], 2.4); g.restore(); } }
      if (dark) { g.mode(G.ATOP); g.ink("rgba(8,10,16,.5)"); g.rect(b[0], b[1], b[2], b[3]); g.mode(G.OVER); }
      g.restore(); pic.done(); return pic;
    }

    // ---- drawing
    private static void pin(G g, G.Img c, int id, double x, double y, double a, double sy) { int[] b = RiderArt.BOX[id]; g.save(); g.translate(x, y); g.rotate(a); g.scale(K, K * sy); g.image(c, b[0], b[1], b[2], b[3]); g.restore(); }
    private static void limb(G g, G.Img[] c, int id, double[] a, double[] b, double l) { double dx = b[0] - a[0], dy = b[1] - a[1]; pin(g, c[id], id, a[0], a[1], Math.atan2(-dx, dy), Math.hypot(dx, dy) / l); }
    /** The far arm and leg, behind the bike. */
    void behind(G g, Joints j) { limb(g, far, RiderArt.THIGH, j.hip2, j.kn2, THIGH); limb(g, far, RiderArt.SHIN, j.kn2, j.ank2, SHIN); pin(g, far[RiderArt.FOOT], RiderArt.FOOT, j.ank2[0], j.ank2[1], j.ft2, 1); limb(g, far, RiderArt.FORE, j.el2, j.hand2, LOW); limb(g, far, RiderArt.ARM, j.sh2, j.el2, UP); }
    void front(G g, Joints j) {
      g.round(true); g.ink("#1b1d23"); g.width(9); g.begin(); g.move(j.sh[0], j.sh[1]); g.line(j.head[0] - 1, j.head[1] + 3); g.stroke(); low[0] = 2 * j.hip[0] - j.sh[0]; low[1] = 2 * j.hip[1] - j.sh[1];
      limb(g, near, RiderArt.BODY, j.hip, low, BACK); limb(g, near, RiderArt.THIGH, j.hip, j.kn, THIGH); limb(g, near, RiderArt.SHIN, j.kn, j.ank, SHIN); pin(g, near[RiderArt.FOOT], RiderArt.FOOT, j.ank[0], j.ank[1], j.ft, 1);
      pin(g, near[RiderArt.HEAD], RiderArt.HEAD, j.head[0], j.head[1], j.turn, 1); limb(g, near, RiderArt.FORE, j.el, j.hand, LOW); limb(g, near, RiderArt.ARM, j.sh, j.el, UP);
    }
    private final double[] low = new double[2];
  }

  // ---- poses, in game units
  static final class Joints {
    private final double[][] all = new double[13][2];
    final double[] hip = all[0], sh = all[1], head = all[2], el = all[3], hand = all[4], kn = all[5], ank = all[6], sh2 = all[7], hip2 = all[8], el2 = all[9], hand2 = all[10], kn2 = all[11], ank2 = all[12]; double turn, ft, ft2;
    private static void set(double[] o, double x, double y) { o[0] = x; o[1] = y; }
    private static void go(double[] o, double[] a, double l, double r) { set(o, a[0] + Math.sin(r) * l, a[1] + Math.cos(r) * l); }

    /** Pulls a towards b until a limb of length l can hold on. */
    private static void reach(double[] a, double[] b, double l) { double x = b[0] - a[0], y = b[1] - a[1], d = Math.hypot(x, y), k = Math.max(0, d - l * .97) / d; a[0] += x * k; a[1] += y * k; }
    /** The joint between a and b. A bent limb also turns towards us, so it looks shorter instead of folding flat. */
    private static void bend(double[] o, double[] a, double[] b, double l1, double l2, int side) { double dx = b[0] - a[0], dy = b[1] - a[1], d = Math.max(1, Math.hypot(dx, dy)), k = U.clamp(d / (.86 * (l1 + l2)), .62, 1), p = l1 * k, q = l2 * k, x = U.clamp((d * d + p * p - q * q) / (2 * d), -p, p), h = Math.sqrt(Math.max(0, p * p - x * x)) * side; set(o, a[0] + (dx * x - dy * h) / d, a[1] + (dy * x + dx * h) / d); }

    /** lean -1 (back) .. 1 (forward); up 0 (sitting) .. 1 (standing); bob: the body lagging behind the bike; look: turn of the head. */
    void ride(Seat s, double lean, double up, double bob, double look) {
      double l = U.clamp(lean, -1.1, 1.1), u = U.clamp(up, 0, 1) * s.stand, b = U.clamp(bob, -.4, 1.2), f = .03 - l * .05, c = Math.cos(f), q = Math.sin(f); set(ank, s.fx - 3 * c + 6 * q, s.fy - 3 * q - 6 * c); set(hand, s.gx, s.gy);
      set(hip, s.hx + l * (l < 0 ? 9 : 5), s.hy - u * 6 - b * 2.6); reach(hip, ank, THIGH + SHIN); double t = .42 + l * (l < 0 ? .1 : .36) + u * .32 - b * .05; set(sh, hip[0] + Math.sin(t) * BACK, hip[1] - Math.cos(t) * BACK);
      reach(sh, hand, UP + LOW); double n = t * .5 + .08; set(sh2, sh[0] + 4, sh[1]); set(hip2, hip[0] + 2, hip[1]); set(hand2, hand[0] + 4.5, hand[1] - 1); set(ank2, ank[0] + 4, ank[1]);
      set(head, sh[0] + Math.sin(n) * 12 + 1, sh[1] - Math.cos(n) * 12); turn = t * .15 + l * .1 - .06 + look; ft = ft2 = f;
      bend(el, sh, hand, UP, LOW, 1); bend(kn, hip, ank, THIGH, SHIN, -1); bend(el2, sh2, hand2, UP, LOW, 1); bend(kn2, hip2, ank2, THIGH, SHIN, -1);
    }

    private Joints from;
    /** Thrown off: arms and legs swing loose around the chest. t: seconds since the fall began. */
    void loose(Seat s, double t) {
      if (from == null) from = new Joints(); Joints J = from; J.ride(s, 0, 0, 0, 0); double p = t * 7, back = .1 + .25 * Math.sin(p);
      set(hip, FLY_X - Math.sin(back) * 12, FLY_Y + Math.cos(back) * 12); go(sh, hip, BACK, Math.PI - back); go(head, sh, 12, Math.PI - back - w(.1, .3, p + 1)); turn = back + w(-.1, .35, p + 1);
      set(sh2, sh[0] + 3, sh[1]); set(hip2, hip[0] + 2, hip[1]); go(el, sh, UP, w(1.9, .5, p)); go(hand, el, LOW, w(2.5, .7, p + 1.2)); go(el2, sh2, UP, w(-1.3, .5, p + 2)); go(hand2, el2, LOW, w(-.7, .7, p + 3));
      go(kn, hip, THIGH, w(1.05, .35, p + 2)); go(ank, kn, SHIN, w(-.1, .4, p + 3)); go(kn2, hip2, THIGH, w(.1, .4, p)); go(ank2, kn2, SHIN, w(-.95, .4, p + 1)); ft = w(-.2, .3, p + 3); ft2 = w(.8, .3, p + 1);
      double e = U.ease(U.clamp(t / .22, 0, 1)); for (int i = 0; i < all.length; i++) set(all[i], U.mix(J.all[i][0], all[i][0], e), U.mix(J.all[i][1], all[i][1], e)); turn = U.mix(J.turn, turn, e); ft = U.mix(J.ft, ft, e); ft2 = U.mix(J.ft2, ft2, e);
    }
    private static double w(double a, double b, double p) { return a + b * Math.sin(p); }
  }
  private Rider() {}
}
