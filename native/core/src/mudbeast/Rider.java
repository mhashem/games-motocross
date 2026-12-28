package mudbeast;

/** The rider: jointed parts, each drawn once into a picture (RiderArt), and the poses that move them. The same as web/rider.js: change both. */
final class Rider {
  static final double FLY_X = -6, FLY_Y = -56; private static final double K = .2, UP = 17, LOW = 17, THIGH = 23.6, SHIN = 23.8, BACK = 26;

  /** Where a bike holds its rider: seated hip, peg, grip. */
  static final class Seat { final double hx, hy, fx, fy, gx, gy; /** Place of his weight when he sits. */ double[] rest; Seat(double... p) { hx = p[0]; hy = p[1]; fx = p[2]; fy = p[3]; gx = p[4]; gy = p[5]; } }

  // ---- making the pictures
  static final class Look {
    private final G.Img[] near = new G.Img[RiderArt.OPS.length], far = new G.Img[RiderArt.OPS.length]; private final int[] suit; private final G screen;
    Look(G screen, int[] suit) { this.screen = screen; this.suit = suit; }
    /** Makes the next picture; false if there was none left to make. */
    boolean piece() { for (int i = 0; i < near.length; i++) { if (near[i] == null) { near[i] = make(screen, i, false); return true; } if (RiderArt.FAR[i] && far[i] == null) { far[i] = make(screen, i, true); return true; } } return false; }
    void free() { for (int i = 0; i < near.length; i++) { if (near[i] != null) near[i].free(); if (far[i] != null) far[i].free(); } }

    private G.Img make(G screen, int id, boolean dark) {
      int[] b = RiderArt.BOX[id]; G.Img pic = screen.make(b[2], b[3]); G g = pic.pen(); g.save(); g.translate(-b[0], -b[1]); Art.draw(g, RiderArt.OPS[id], suit, "MDASTBG");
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

    /** Keeps a at least l behind b where they are about level: an arm folds only so far. */
    private static void apart(double[] a, double[] b, double l) { double y = a[1] - b[1]; if (Math.abs(y) < l) a[0] = Math.min(a[0], b[0] - Math.sqrt(l * l - y * y)); }
    private double mx, my; private void add(double m, double[] a, double[] b) { mx += m * (a[0] + b[0]) / 2; my += m * (a[1] + b[1]) / 2; }
    /** Where the weight of the part of him that moves lies: chest, head, arms, thighs, by their usual shares of a body. */
    private void mass() { mx = my = 0; add(.52, hip, sh); add(.12, head, head); add(.05, sh, el); add(.04, el, hand); add(.05, sh2, el2); add(.04, el2, hand2); add(.09, hip, kn); add(.09, hip2, kn2); }
    /** x, y: the hip from its seated place. dx, dy: as in ride(), for the bend of the back: he bends it to go back, forward, down or up. */
    private void pose(Seat s, double x, double y, double dx, double dy, double look) {
      double l = U.clamp(dx / 14, -1.1, 1.1), f = .03 - l * .05, c = Math.cos(f), q = Math.sin(f); set(ank, s.fx - 3 * c + 6 * q, s.fy - 3 * q - 6 * c); set(hand, s.gx, s.gy);
      set(hip, s.hx + x, s.hy - y); reach(hip, ank, THIGH + SHIN); double t = .42 + Math.max(l * .3, -l * .22) + Math.max(dy * .03, -dy * .035); set(sh, hip[0] + Math.sin(t) * BACK, hip[1] - Math.cos(t) * BACK);
      reach(sh, hand, UP + LOW); apart(sh, hand, 9); double n = t * .5 + .08; set(sh2, sh[0] + 4, sh[1]); set(hip2, hip[0] + 2, hip[1]); set(hand2, hand[0] + 4.5, hand[1] - 1); set(ank2, ank[0] + 4, ank[1]);
      set(head, sh[0] + Math.sin(n) * 12 + 1, sh[1] - Math.cos(n) * 12); turn = t * .15 + l * .1 - .06 + look; ft = ft2 = f;
      bend(el, sh, hand, UP, LOW, 1); bend(kn, hip, ank, THIGH, SHIN, -1); bend(el2, sh2, hand2, UP, LOW, 1); bend(kn2, hip2, ank2, THIGH, SHIN, -1);
    }
    /** dx, dy: how far the weight of the simulated rider is from its seat, along and up the bike; look: turn of the head. The hip is put where the drawn weight has moved as far, as nearly as arms and legs allow. */
    void ride(Seat s, double dx, double dy, double look) {
      if (s.rest == null) { pose(s, 0, 0, 0, 0, 0); mass(); s.rest = new double[] {mx, my}; } double x = dx, y = dy;
      for (int i = 0; ; i++) { pose(s, x, y, dx, dy, look); if (i == 3 || dx == 0 && dy == 0) return; mass(); x = U.clamp(x + (dx - mx + s.rest[0]) * 1.1, -20, 20); y = U.clamp(y + (dy + my - s.rest[1]) * 1.1, -20, 20); }
    }

    private Joints from;
    /** Thrown off: arms and legs swing loose around the chest. t: seconds since the fall began. */
    void loose(Seat s, double t) {
      if (from == null) from = new Joints(); Joints J = from; J.ride(s, 0, 0, 0); double p = t * 7, back = .1 + .25 * Math.sin(p);
      set(hip, FLY_X - Math.sin(back) * 12, FLY_Y + Math.cos(back) * 12); go(sh, hip, BACK, Math.PI - back); go(head, sh, 12, Math.PI - back - w(.1, .3, p + 1)); turn = back + w(-.1, .35, p + 1);
      set(sh2, sh[0] + 3, sh[1]); set(hip2, hip[0] + 2, hip[1]); go(el, sh, UP, w(1.9, .5, p)); go(hand, el, LOW, w(2.5, .7, p + 1.2)); go(el2, sh2, UP, w(-1.3, .5, p + 2)); go(hand2, el2, LOW, w(-.7, .7, p + 3));
      go(kn, hip, THIGH, w(1.05, .35, p + 2)); go(ank, kn, SHIN, w(-.1, .4, p + 3)); go(kn2, hip2, THIGH, w(.1, .4, p)); go(ank2, kn2, SHIN, w(-.95, .4, p + 1)); ft = w(-.2, .3, p + 3); ft2 = w(.8, .3, p + 1);
      double e = U.ease(U.clamp(t / .22, 0, 1)); for (int i = 0; i < all.length; i++) set(all[i], U.mix(J.all[i][0], all[i][0], e), U.mix(J.all[i][1], all[i][1], e)); turn = U.mix(J.turn, turn, e); ft = U.mix(J.ft, ft, e); ft2 = U.mix(J.ft2, ft2, e);
    }
    private static double w(double a, double b, double p) { return a + b * Math.sin(p); }
  }
  private Rider() {}
}
