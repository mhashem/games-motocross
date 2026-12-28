package mudbeast;

/** Original machines, drawn once into pictures. The first three are drawn here and in web/bikes.js; the other five are data, made from web/bikeart.js (BikeArt). Design units: wheelbase 400, origin midway between the hubs, y down. */
public final class Bikes {
  static final int OX = 330, OY = 400, BW = 680, BH = 470;
  public static final int TRAIL = 0, SCRAM = 1, MAXI = 2;

  public static final class Bike {
    public final String n; public final double L, r; /** How it rides. */ public final Phys ph; public final Motor.Kind sound; final double[] piv, sh0, sh1; final double coilW; final int coilC;
    /** Only for the bikes made from data: see web/bikeart.js. */ final double[] rig; final double rf, rr; final int chain; final String[][] ops; /** Places of the parts' pictures. */ final int[][] box; private G.Img[] pic;
    G.Img body, arm, leg, tyre; int[] pal; final int[] basePal, suit; final Rider.Seat seat; Rider.Look rider;
    Bike(String n, Motor.Kind sound, double L, double r, Phys ph, double[] piv, double[] sh0, double[] sh1, double coilW, String coilC, int[] pal, int[] suit, double... pose) {
      this.n = n; this.sound = sound; this.L = L; this.r = r; this.ph = ph; this.piv = piv; this.sh0 = sh0; this.sh1 = sh1; this.coilW = coilW; this.coilC = U.c(coilC); this.pal = basePal = pal; this.suit = suit; seat = new Rider.Seat(pose); rig = null; rf = rr = r; chain = 0; ops = null; box = null; }
    Bike(String n, Motor.Kind sound, double L, double r, Phys ph, double[] rig, double rf, double rr, String coilC, String chain, int[] pal, int[] suit, String[][] ops, double... pose) {
      this.n = n; this.sound = sound; this.L = L; this.r = r; this.ph = ph; this.rig = rig; this.rf = rf; this.rr = rr; this.coilC = U.c(coilC); this.chain = U.c(chain); this.pal = basePal = pal; this.suit = suit; this.ops = ops; seat = new Rider.Seat(pose); piv = sh0 = sh1 = null; coilW = 0; box = BikeArt.BOX; }
    /** The quad: see web/quadart.js. */
    Bike(String n, Motor.Kind sound, double L, double r, Phys ph, int[] pal, int[] suit, String[][] ops, double... pose) {
      this.n = n; this.sound = sound; this.L = L; this.r = r; this.ph = ph; rf = rr = r; coilC = chain = 0; this.pal = basePal = pal; this.suit = suit; this.ops = ops; seat = new Rider.Seat(pose); rig = piv = sh0 = sh1 = null; coilW = 0; box = QuadArt.BOX; }
  }
  public static final class Paint { public final String n; public final int price; public final int[] c; Paint(String n, int price, String... c) { this.n = n; this.price = price; this.c = c.length == 0 ? null : U.cs(c); } }
  public static final Paint[] PAINT = {new Paint("أصلي", 0), new Paint("ناري", 150, "#7d0f14", "#e2322b", "#ffa08c"), new Paint("بحري", 150, "#0c2f86", "#2467ea", "#9cc8ff"), new Paint("ليموني", 250, "#4f7a08", "#9bd41c", "#e6ff9a"), new Paint("بنفسجي", 350, "#3d1580", "#8a3fe0", "#dab6ff"), new Paint("ليلي", 500, "#08090c", "#2d323e", "#8f98aa"), new Paint("دهبي", 800, "#7d4d00", "#e9a913", "#fff0a6")};

  // the last numbers: the rider's hip when seated, peg, grip. Suit: main, dark, accent, shell, trousers, boots, goggle lens
  private static final Bike[] join(Bike[] a, Bike[] b) { Bike[] c = java.util.Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, c, a.length, b.length); return c; }
  public static final int COUNT = 9; /** The machine with four wheels, which alone has a 4x4 button and wears only black. */ public static final int QUAD = 8;
  public final Bike[] all = join(new Bike[] {
    new Bike("سهم", Motor.MOTO450, 80, 18.8, Phys.BIKES[0], new double[] {-16, -46}, new double[] {-62, -58}, new double[] {-32, -146}, 13, "#ffd21f", U.cs("#0b6f72", "#12b3ad", "#7ff3e4"), U.cs("#12b3ad", "#0a5b5d", "#ffd21f", "#f4f6fa", "#2b3140", "#eef1f6", "#ff8a2a"), -19, -51.5, 0, -7, 14, -65),
    new Bike("غزال", Motor.SCRAMBLER, 80, 17.6, Phys.BIKES[1], new double[] {-48, -42}, new double[] {-170, -14}, new double[] {-128, -188}, 11, "#e9edf3", U.cs("#0d2f22", "#1f6a49", "#8fd9b0"), U.cs("#a0622f", "#4d2f19", "#e8c25a", "#f3ecd8", "#3a3f35", "#7a4a28", "#59b98a"), -20, -50.5, 0, -8, 10, -62),
    new Bike("ليل", Motor.SCOOTER, 86, 15.6, Phys.BIKES[2], new double[] {6, -38}, new double[] {-196, -30}, new double[] {-168, -126}, 11, "#ffd21f", U.cs("#6d3414", "#c9702d", "#ffc48c"), U.cs("#454b59", "#1b1d24", "#e07a2c", "#e9edf3", "#23262e", "#3a3f4b", "#4fb4e6"), -18, -46, 17, -18.5, 10, -61)}, join(BikeArt.bikes(), new Bike[] {QuadArt.bike(QUAD)}));
  private final G screen;

  public Bikes(G screen) { this.screen = screen; }

  // a bike's pictures are made when it is first drawn, and only the last few are kept
  private static final int KEEP = 3; private final int[] chosen = new int[COUNT]; private final java.util.ArrayList<Integer> made = new java.util.ArrayList<Integer>();
  /** Bikes whose pictures are in memory now. */
  int made() { return made.size(); }
  public void repaint(int k, int i) { if (k == QUAD) i = 0; chosen[k] = i; Bike b = all[k]; b.pal = PAINT[i].c == null ? b.basePal : PAINT[i].c; drop(k); }
  private void drop(int k) { Bike b = all[k]; if (b.rider == null) return; made.remove((Object) k); b.rider.free(); b.rider = null; G.Img[] old = b.ops != null ? b.pic : new G.Img[] {b.body, b.arm, b.leg, b.tyre}; if (old != null) for (G.Img o : old) if (o != null) o.free(); b.pic = null; b.body = b.arm = b.leg = b.tyre = null; }
  /** The bike with its pictures ready. Call it before opening a layer. */
  Bike need(int k) { Bike b = all[k]; if (!made.isEmpty() && made.get(0) == k) return b; while (!piece(k)) { } made.remove((Object) k); made.add(0, k); while (made.size() > KEEP) drop(made.get(KEEP)); return b; }
  /** Makes pictures of a bike until the slice of time is over, at least one. True when it has all. */
  boolean ready(int k, Slice time) { while (!piece(k)) if (time.over()) return false; return true; }
  /** Reads the outlines of a bike and its rider. On any thread. */
  void read(int k) { for (String[] o : RiderArt.OPS) Art.read(o); if (all[k].ops != null) for (String[] o : all[k].ops) Art.read(o); }
  /** Makes the next picture of a bike. True if it already had all. */
  private boolean piece(int k) {
    Bike b = all[k]; if (b.rider == null) { int[] c = PAINT[chosen[k]].c, s = b.suit.clone(); if (c != null) { s[0] = c[1]; s[1] = c[0]; if (k == MAXI) s[2] = c[2]; } b.rider = new Rider.Look(screen, s); }
    if (b.rider.piece()) return false;
    if (b.ops != null) { if (b.pic == null) b.pic = new G.Img[b.ops.length]; for (int i = 0; i < b.pic.length; i++) if (b.pic[i] == null) { int[] q = b.box[i]; G.Img m = screen.make((int) (q[2] * Q), (int) (q[3] * Q)); G p = m.pen(); p.save(); p.scale(Q, Q); p.translate(-q[0], -q[1]); Art.draw(p, b.ops[i], b.pal, BikeArt.ORDER); p.restore(); m.done(); b.pic[i] = m; return false; } }
    else if (b.body == null) { b.body = make(k, 0); return false; } else if (b.arm == null) { b.arm = make(k, 1); return false; } else if (b.leg == null) { b.leg = make(k, 2); return false; }
    else if (b.tyre == null) { b.tyre = k == TRAIL ? wheel(true, .74, 36, "#0b0c10", "#2c303a", "#8b93a2") : k == SCRAM ? wheel(true, .74, 32, "#7b828f", "#dfe4ec", "#ffffff") : wheel(false, .68, 34, "#15171c", "#3b404b", "#c9702d"); return false; }
    return true;
  }
  private static final double Q = 1.5;
  private G.Img make(int k, int part) {
    G.Img c = screen.make(BW, BH); g = c.pen(); g.translate(OX, OY); T = all[k].pal;
    if (part == 0) { if (k == 0) trail(); else if (k == 1) scram(); else maxi(); } else if (part == 1) { if (k == 0) arm0(); else if (k == 1) arm2(); else arm1(); } else if (k == 0) leg0(); else if (k == 1) leg2(); else leg1();
    c.done(); return c;
  }

  // ---- pen: colours are set with lin()/ink before fill()
  private G g; private int[] T;
  private Object lg(double x0, double y0, double x1, double y1, String... s) { g.linear(x0, y0, x1, y1, U.cs(s)); return null; }
  private Object lp(double x0, double y0, double x1, double y1, int... s) { g.linear(x0, y0, x1, y1, s); return null; }
  private void rg(double x, double y, double r, String... s) { g.radial(x - r * .2, y - r * .23, r * 1.22, U.cs(s), G.even(s.length)); }
  private void fill(String d, String c) { g.ink(c); g.svg(d); g.fill(); }
  private void fill(String d, int c) { g.ink(c); g.svg(d); g.fill(); }
  /** Fill with the gradient just set by lg() or lp(). */
  private void fill(String d, Object gradient) { g.svg(d); g.fill(); }
  private void line(String d, String c, double w) { line(d, U.c(c), w); }
  private void line(String d, int c, double w) { g.ink(c); g.width(w); g.round(true); g.svg(d); g.stroke(); }
  private void butt(String d, String c, double w) { g.ink(c); g.width(w); g.round(false); g.svg(d); g.stroke(); }
  private void in(String d) { g.save(); g.svg(d); g.clip(); }
  private void out() { g.restore(); }
  private void disc(double x, double y, double r, String c) { g.ink(c); g.disc(x, y, r); }
  private void ball(double x, double y, double r, double R, String... c) { rg(x, y, R, c); g.disc(x, y, r); }
  private void tube(String d, double w, String a, String b, String c) { line(d, a, w); line(d, b, w * .66); g.save(); g.translate(-w * .12, -w * .16); line(d, c, w * .2); g.restore(); }
  private void panel(String d, Object gradient) { panel(d, gradient, "rgba(255,255,255,.55)", "rgba(0,0,0,.45)"); }
  private void panel(String d, Object gradient, String edge) { panel(d, gradient, edge, "rgba(0,0,0,.45)"); }
  private void panel(String d, Object gradient, String edge, String shade) { fill(d, gradient); in(d); g.save(); g.translate(0, -2.5); line(d, shade, 5); g.restore(); g.save(); g.translate(0, 2.2); line(d, edge, 2.6); g.restore(); out(); }
  private void bolt(double x, double y, double r) { disc(x, y, r, "#20232b"); disc(x - .6, y - .8, r * .72, "#aeb5c2"); disc(x, y, r * .32, "#3b404c"); }
  private void seg(double x0, double y0, double x1, double y1, int c, double w) { g.ink(c); g.width(w); g.round(true); g.begin(); g.move(x0, y0); g.line(x1, y1); g.stroke(); }
  private void ring(double r, double w, String c) { g.ink(c); g.width(w); g.begin(); g.circle(0, 0, r); g.stroke(); }
  private static final int W = 0xffffffff;

  private void engine(double x, double y, double s, String t0, String t1, String t2) {
    g.save(); g.translate(x, y); g.scale(s, s);
    fill("M-52 -34L-46 -58L52 -62L66 -30L60 14L36 30H-34L-56 8Z", lg(0, -60, 0, 30, t1, t0)); line("M-46 -56L52 -60", "rgba(255,255,255,.28)", 2);
    g.save(); g.translate(8, -58); g.rotate(.16); fill("M-30 0H34L32 -64H-28Z", lg(-30, 0, 34, 0, t2, t1, t0));
    for (int i = 0; i < 8; i++) { g.ink("rgba(8,9,12,.75)"); g.rect(-34, -8 - i * 7.4, 72, 3.2); g.ink("rgba(255,255,255,.3)"); g.rect(-34, -4.6 - i * 7.4, 72, 1.1); }
    fill("M-34 -62H38L34 -88H-26Z", lg(0, -90, 0, -62, t2, t0)); line("M-28 -74H34", "rgba(0,0,0,.4)", 2); bolt(-20, -80, 3.4); bolt(24, -80, 3.4); g.restore();
    disc(-8, -14, 34, "rgba(0,0,0,.45)"); ball(-8, -16, 32, 34, "#f2f4f8", t2, t0); g.width(1.6); g.ink("rgba(0,0,0,.35)"); g.begin(); g.circle(-8, -16, 22); g.stroke(); g.ink("rgba(255,255,255,.5)"); g.begin(); g.arc(-8, -16, 27, 3.4, 5.4); g.stroke();
    for (int i = 0; i < 6; i++) bolt(-8 + Math.cos(i * 1.047) * 29, -16 + Math.sin(i * 1.047) * 29, 2.6);
    disc(40, -18, 17, "rgba(0,0,0,.4)"); ball(40, -19, 15.5, 17, "#e6e9ef", t1, t0); for (int i = 0; i < 4; i++) bolt(40 + Math.cos(.8 + i * 1.57) * 13, -19 + Math.sin(.8 + i * 1.57) * 13, 2); g.restore();
  }

  private G.Img wheel(boolean knob, double rim, double dr, String c0, String c1, String c2) {
    G.Img c = screen.make(230, 230); g = c.pen(); double R = 108, ri = R * rim; g.translate(115, 115);
    // the tyre is drawn with a hole, so what is behind the wheel shows between the spokes
    double o = R - (knob ? 7 : 1); rg(0, 0, R, "#4a4d57", "#22242b", "#101116"); g.begin(); g.circle(0, 0, o); g.circle(0, 0, ri - 5); g.evenOdd(); g.fill();
    if (knob) for (int i = 0; i < 40; i++) { g.save(); g.rotate(i / 40.0 * U.TAU); g.ink("#17181d"); g.begin(); g.move(R - 11, -6); g.line(R, -4.6); g.line(R, 4.6); g.line(R - 11, 6); g.fill(); g.ink("rgba(255,255,255,.1)"); g.rect(R - 9, -4, 7, 1.5); g.ink("#2b2d35"); g.rect(R - 22, i % 2 == 1 ? -5 : -2, 8, 6); g.restore(); }
    else for (int i = 0; i < 46; i++) { g.save(); g.rotate(i / 46.0 * U.TAU); g.ink("rgba(0,0,0,.5)"); g.rect(R - 8, -1, 7, 2); g.restore(); }
    ring(R * .86, 1.5, "rgba(255,255,255,.1)"); ring(R * .8, 1.5, "rgba(255,255,255,.1)");
    ring(ri, 11, c0); ring(ri + 1.5, 6, c1); ring(ri + 3, 1.6, c2); ring(ri - 5, 1.2, "rgba(0,0,0,.6)");
    if (knob) for (int i = 0; i < 32; i++) { double a = i / 32.0 * U.TAU, b = a + (i % 2 == 1 ? .62 : -.62), x0 = Math.cos(a) * (ri - 4), y0 = Math.sin(a) * (ri - 4), x1 = Math.cos(b) * 17, y1 = Math.sin(b) * 17; seg(x0, y0, x1, y1, U.c("rgba(20,22,28,.7)"), 2.4); seg(x0, y0, x1, y1, U.c("#dfe4ec"), 1.3); disc(Math.cos(a) * (ri - 7), Math.sin(a) * (ri - 7), 1.9, "#b9c0cc"); }
    else for (int i = 0; i < 6; i++) { g.save(); g.rotate(i / 6.0 * U.TAU); double q = -ri + 4; lg(-14, 0, 14, 0, c1, c0); g.begin(); g.move(-9, -14); g.line(-15, q); g.line(-3, q); g.line(0, -20); g.line(3, q); g.line(15, q); g.line(9, -14); g.close(); g.fill(); seg(-13, q + 4, -8, -18, U.c("rgba(255,255,255,.4)"), 1.4); g.restore(); }
    ring(dr * .8, dr * .32, "#8c94a2"); ring(dr * .95, 1.2, "#e8ebf0"); ring(dr * .64, 1, "#4b515d"); for (int i = 0; i < 28; i++) { double a = i / 28.0 * U.TAU, r = dr * (i % 2 == 1 ? .74 : .87); disc(Math.cos(a) * r, Math.sin(a) * r, 1.8, "#2b2f38"); }
    for (int i = 0; i < 6; i++) { double a = i / 6.0 * U.TAU; seg(Math.cos(a) * 12, Math.sin(a) * 12, Math.cos(a + .3) * dr * .66, Math.sin(a + .3) * dr * .66, U.c("#3a3f4a"), 4.5); }
    ball(0, 0, 15, 16, "#d5dae3", "#6b7280", "#2d313a"); disc(0, 0, 6, "#1b1d23"); disc(-1, -1, 3.4, "#c5cbd6"); c.done(); return c;
  }

  // ---- 1. trail bike: sharp shrouds, long flat seat, high beak, blade light
  private void trail() {
    tube("M-6 -66L-30 -128L-116 -196", 13, "#0f1116", "#343944", "#79818f"); tube("M-30 -60L-112 -190", 10, "#0f1116", "#2c313b", "#6d7583");
    tube("M118 -246L64 -196L-16 -150L-34 -58L34 -22L74 -40L112 -196", 13, "#0e1014", "#2f343f", "#747c8b");
    fill("M66 -196L104 -204L96 -104L62 -110Z", lg(62, 0, 104, 0, "#0d0f13", "#31363f", "#15171c")); for (int i = 0; i < 9; i++) seg(67, -116 - i * 9, 97, -114 - i * 9.6, U.c("rgba(180,190,205,.28)"), 1.6);
    tube("M58 -132C98 -140 112 -92 84 -58C62 -34 30 -20 2 -28", 15, "#241c18", "#8d7c70", "#f0e4d8"); engine(12, -38, .98, "#1b1e25", "#4a505d", "#a9b1bf"); tube("M4 -26C-34 -20 -52 -74 -78 -112L-104 -142", 14, "#241c18", "#77695f", "#e6d9cc");
    fill("M-96 -128L-112 -160L-262 -214L-272 -184L-262 -168Z", lg(0, -205, 0, -130, "#e3e7ee", "#8f97a6", "#3e4450")); line("M-110 -156L-258 -209", "rgba(255,255,255,.8)", 3); fill("M-262 -214L-276 -209L-280 -180L-262 -168L-256 -190Z", "#14161b"); disc(-270, -190, 7, "#050608"); line("M-150 -174L-142 -146M-160 -178L-152 -149", "#ffd21f", 4); tube("M-14 -30H16", 9, "#0f1116", "#5b6271", "#c3cad6");
    panel("M-92 -206L-150 -214C-206 -222 -246 -246 -300 -262C-262 -266 -214 -250 -150 -238L-70 -228Z", lg(0, -262, 0, -206, "#ffffff", "#cfd5df", "#8a92a1")); fill("M-300 -262L-286 -259L-282 -250L-292 -254Z", "#ff3b2f"); line("M-240 -246C-216 -236 -190 -230 -150 -226", T[1], 5);
    String side = "M-158 -216L-20 -214L22 -172L-18 -128L-92 -146Z"; panel(side, lg(-150, -216, 0, -128, "#ffffff", "#e6eaf0", "#a9b1bf")); in(side); fill("M-170 -190L-20 -170L-40 -120H-170Z", T[1]); fill("M-140 -186L-30 -170L-58 -160L-20 -146L-96 -150Z", "#101319"); fill("M-60 -216L-20 -216L30 -166L10 -160Z", "#ffd21f"); out();
    String shr = "M-24 -206L46 -238L112 -252L152 -214L128 -158L86 -112L62 -122L52 -168L6 -184Z"; panel(shr, lp(0, -250, 60, -110, W, T[2], T[1], T[0])); in(shr); fill("M-30 -206L60 -210L160 -214L120 -140L96 -168L30 -186Z", T[1]); fill("M40 -204L160 -216L104 -150L118 -182L62 -178Z", "#101319"); fill("M70 -132L96 -168L112 -164L84 -108Z", "#ffd21f"); fill("M-30 -240H160V-226L40 -214Z", "rgba(255,255,255,.34)"); out(); bolt(118, -196, 4); bolt(66, -138, 4);
    panel("M-196 -236C-130 -250 -60 -238 10 -236L70 -252L98 -262L108 -250L52 -226L-10 -214L-120 -222Z", lg(0, -262, 0, -214, "#4a4f5b", "#1d2027", "#0b0c10"), "rgba(255,255,255,.28)"); for (int i = 0; i < 13; i++) { double x = -170 + i * 17, y = -233 - Math.sin(i / 4.0) * 3; seg(x, y, x + 5, y + 11, U.c("rgba(255,255,255,.1)"), 2); } line("M-190 -232C-120 -244 -60 -232 8 -229L70 -245", T[1], 2.6); disc(84, -264, 10, "#14161b"); disc(84, -266, 7, "#8b93a1");
    tube("M112 -290L166 -108", 21, "#6b4a10", "#e0a92e", "#fff2b8");
    panel("M112 -206C168 -224 250 -210 322 -152C262 -172 214 -174 168 -170L124 -174Z", lp(0, -220, 0, -150, W, T[2], T[1])); line("M150 -196C204 -204 250 -188 292 -164", "#101319", 4);
    panel("M112 -300L156 -292L188 -246L176 -196L140 -204L118 -240Z", lg(112, -300, 180, -200, "#ffffff", "#dfe4ec", "#98a0af")); fill("M142 -270L178 -246L172 -214L146 -222Z", "#0d0f14"); line("M150 -256L172 -241M150 -240L170 -228", "#dffbff", 5); line("M150 -256L172 -241M150 -240L170 -228", "#ffffff", 2); fill("M118 -296L150 -289L144 -276L120 -280Z", T[1]);
    tube("M122 -300L104 -326L84 -330", 9, "#101217", "#4b515e", "#aab2c0"); line("M92 -329L58 -324", "#0d0e12", 15); line("M90 -331L62 -327", "#3b404b", 5); panel("M50 -334C74 -352 112 -348 126 -322L112 -316C98 -330 78 -334 58 -322Z", lp(0, -350, 0, -316, W, T[1])); line("M66 -318L96 -306", "#c9d0db", 4);
  }

  // ---- 2. big scooter: stepped seat, blade nose, short screen
  private void maxi() {
    tube("M-118 -118L30 -58L108 -92", 20, "#0c0d11", "#23262e", "#5a606d");
    fill("M-294 -192L-332 -96L-318 -90L-256 -158Z", "#15171c"); fill("M-326 -112L-306 -120L-300 -106L-318 -92Z", "#c9ced8");
    panel("M-70 -118L30 -96L104 -112L152 -150L186 -118L150 -62L96 -34L-6 -40L-74 -78Z", lg(0, -140, 0, -34, "#4b515d", "#22252d", "#0d0e12")); fill("M-34 -92L88 -92L120 -112L110 -80L70 -62L-20 -68Z", "#0b0c10"); line("M-30 -90L90 -90L120 -110", "#8b93a2", 3); for (int i = 0; i < 7; i++) seg(-18 + i * 15, -84, -10 + i * 15, -76, U.c("#4d5462"), 3); fill("M-6 -52L92 -48L140 -78L132 -58L92 -38L0 -42Z", T[1]);
    String tail = "M-316 -214L-246 -206L-130 -178L0 -164L40 -120L18 -98L-86 -112L-168 -134L-250 -150L-286 -176Z"; panel(tail, lp(0, -214, 0, -98, T[2], T[1], T[0])); in(tail); fill("M-300 -160L-170 -156L-60 -128L60 -104V-80H-300Z", "#1a1c22"); fill("M-290 -196L-170 -178L-70 -156L-30 -150L-150 -160L-260 -178Z", "rgba(255,255,255,.35)"); fill("M-120 -150L-20 -134L20 -112L-60 -118Z", "#0c0d11"); out(); fill("M-318 -214L-262 -205L-280 -190Z", "#ff2d24"); fill("M-312 -211L-280 -205L-286 -200Z", "#ff9d92");
    panel("M-286 -222C-230 -246 -170 -242 -136 -224L-120 -200C-70 -196 -30 -190 26 -172L34 -158L-20 -158L-130 -176L-250 -204Z", lg(0, -244, 0, -158, "#565c69", "#22252c", "#0b0c0f"), "rgba(255,255,255,.3)"); line("M-274 -218C-226 -234 -172 -232 -142 -216M-116 -192C-70 -188 -24 -180 22 -166", T[1], 2.4); tube("M-300 -224L-262 -240L-226 -236", 7, "#0f1014", "#7b828f", "#dfe3ea");
    String nose = "M84 -262L128 -272L196 -238L262 -184L246 -168L210 -152L190 -118L152 -120L118 -150L94 -200Z"; panel(nose, lp(90, -270, 200, -110, T[2], T[1], T[0])); in(nose); fill("M90 -200L150 -176L196 -128L140 -100L100 -140Z", "#17191f"); fill("M140 -272L262 -196L262 -184L130 -246Z", "rgba(255,255,255,.42)"); out(); fill("M176 -222L254 -184L242 -172L196 -176L170 -196Z", "#0c0e13"); line("M182 -208L240 -181", "#dff6ff", 6); line("M182 -208L240 -181", "#ffffff", 2.6); line("M194 -186L222 -176", "#ffb52e", 4);
    fill("M88 -262L58 -238L46 -206L74 -176L104 -170L94 -214Z", lg(46, 0, 104, 0, "#3b404b", "#14161b")); g.ink("rgba(150,200,220,.5)"); panel("M96 -268L74 -352C96 -362 116 -352 128 -334L182 -240L132 -262Z", null, "rgba(255,255,255,.9)", "rgba(20,30,40,.35)"); line("M92 -350C104 -350 114 -342 122 -328", "#ffffff", 3);
    tube("M86 -270L58 -290", 9, "#101217", "#4b515e", "#9aa2b1"); line("M66 -286L30 -284", "#0d0e12", 15); line("M64 -289L34 -287", "#3b404b", 5); tube("M84 -284L62 -340", 5, "#0e1014", "#3b404b", "#8b93a2"); fill("M34 -366C52 -374 78 -368 82 -352C74 -338 48 -336 34 -346Z", lg(0, -370, 0, -338, "#4d5462", "#14161b"));
  }

  // ---- 3. scrambler: round lamp, long tank, twin high pipes
  private void scram() {
    tube("M112 -238L20 -200L-190 -196M112 -226L82 -60L0 -26L-52 -50L-70 -194", 12, "#0c0d11", "#262a32", "#6d7583");
    engine(14, -36, 1.05, "#2a2d34", "#7d8593", "#dfe4ec"); fill("M-78 -100L-26 -112L-20 -62L-66 -50Z", lg(0, -112, 0, -50, "#4d5462", "#14161b")); fill("M-120 -176L-34 -186L-28 -116L-84 -104Z", lg(0, -186, 0, -104, "#ece5d2", "#b9ae92")); line("M-112 -170L-38 -178", "#ffffff", 2); disc(-70, -144, 17, "#1f6a49"); line("M-78 -138L-70 -154L-62 -138", "#f3ecd8", 4); tube("M-14 -35H16", 9, "#0f1116", "#5b6271", "#c3cad6");
    tube("M52 -122C104 -134 96 -92 44 -104L-40 -118L-110 -128", 12, "#2b2119", "#b7a48f", "#fff4e4"); tube("M-104 -128L-284 -150", 17, "#3a3f49", "#cdd3dd", "#ffffff"); disc(-286, -150, 6.5, "#08090b"); tube("M52 -105C104 -117 96 -75 44 -87L-40 -101L-110 -111", 12, "#2b2119", "#b7a48f", "#fff4e4"); tube("M-104 -111L-284 -133", 17, "#3a3f49", "#cdd3dd", "#ffffff"); disc(-286, -133, 6.5, "#08090b");
    fill("M-218 -160L-118 -148L-116 -120L-220 -132Z", lg(0, -160, 0, -120, "#3b404b", "#15171c")); for (int i = 0; i < 6; i++) seg(-208 + i * 15, -150 + i * 1.8, -208 + i * 15, -136 + i * 1.8, U.c("#7b828f"), 4);
    panel("M-286 -176C-262 -214 -214 -222 -168 -212L-172 -204C-214 -208 -250 -196 -270 -168Z", lg(0, -220, 0, -170, "#f4f6fa", "#a9b1bf", "#5b6271")); fill("M-296 -196L-274 -204L-268 -188L-290 -180Z", "#ff352b"); fill("M-292 -194L-278 -199L-276 -194L-290 -188Z", "#ffb0a8");
    panel("M-214 -216C-196 -238 -120 -238 -50 -232L10 -226L16 -204L-120 -200L-206 -202Z", lg(0, -236, 0, -200, "#d39a62", "#9a5f33", "#53301a"), "rgba(255,240,215,.6)"); for (int i = 0; i < 14; i++) seg(-196 + i * 15, -233, -196 + i * 15, -206, U.c("rgba(58,30,12,.45)"), 2.6); line("M-208 -208L12 -210", "rgba(255,226,184,.6)", 1.6);
    String tank = "M-18 -214C-12 -254 24 -276 70 -274C108 -272 132 -254 134 -236C128 -212 86 -196 34 -196C6 -196 -14 -202 -18 -214Z"; panel(tank, lp(0, -276, 0, -196, T[2], T[1], T[0]), "rgba(255,255,255,.75)"); in(tank); fill("M-30 -226C20 -240 90 -236 150 -248L150 -234C90 -222 20 -222 -30 -208Z", "#f3ecd8"); fill("M0 -262C40 -278 80 -274 110 -262C80 -266 40 -264 10 -248Z", "rgba(255,255,255,.55)"); fill("M-18 -214C0 -236 30 -238 44 -222C38 -204 10 -198 -18 -202Z", "rgba(12,14,18,.75)"); out(); disc(62, -277, 11, "#4d5462"); disc(61, -279, 8, "#e6eaf0");
    tube("M106 -276L160 -118", 20, "#2b2e36", "#c3cad6", "#ffffff"); for (int i = 0; i < 11; i++) { double t = i / 10.0, x = 128 + t * 24, y = -206 + t * 70; seg(x - 12, y, x + 13, y - 8, U.c("#0e0f13"), 8); seg(x - 10, y - 2, x + 10, y - 9, U.c("#3b404b"), 2.4); }
    disc(154, -248, 31, "#0f1014"); ball(154, -249, 28, 30, "#5b6271", "#1b1d23", "#08090b"); fill("M160 -279C188 -272 188 -226 160 -219Z", lg(160, 0, 184, 0, "#cfe9f2", "#ffffff")); line("M161 -279C189 -272 189 -226 161 -219", "#eef1f6", 5); disc(112, -290, 11, "#17191f"); disc(111, -291, 8.5, "#f4f0e2"); line("M111 -291l5 -5", "#e23b2e", 2);
    tube("M108 -284L92 -318L66 -316", 9, "#14161b", "#aab2c0", "#ffffff"); line("M74 -316L34 -308", "#3d2413", 15); line("M72 -319L38 -312", "#a06a3e", 5);
  }

  private void arm0() { fill("M-214 -12L-190 -20L-22 -62L-10 -46L-20 -28L-184 14L-214 12Z", lg(0, -60, 0, 14, "#f1f4f8", "#a3abb9", "#4d5462")); line("M-186 -16L-28 -56", "rgba(255,255,255,.9)", 2.4); fill("M-150 -16L-60 -39L-58 -30L-148 -7Z", "rgba(20,24,32,.55)"); butt("M-196 -24L-26 -66M-194 22L-22 -26", "#17191f", 5); g.dash(3, 3); butt("M-196 -24L-26 -66M-194 22L-22 -26", "#8d95a3", 2.4); g.dash(); disc(-14, -46, 15, "#15171c"); disc(-14, -46, 8, "#747c8a"); fill("M-212 -13H-186V13H-212Z", "#6d7583"); bolt(-200, 0, 9); }
  private void leg0() { tube("M160 -128L200 0", 19, "#15171c", "#4d5462", "#c3cad6"); panel("M150 -122L172 -128L216 -4L196 6Z", lg(150, 0, 210, 0, "#ffffff", "#cfd6e0", "#8f97a6")); line("M164 -110L198 -14", T[1], 5); fill("M186 -14L214 -14L218 10L190 12Z", "#30353f"); bolt(200, 0, 8); }
  private void arm1() {
    fill("M-226 -18L-206 -44L-96 -66L4 -62L34 -40L20 -10L-90 6L-190 26L-222 18Z", lg(0, -66, 0, 26, "#6f7785", "#363b46", "#14161b")); line("M-204 -40L-96 -61L2 -57", "rgba(255,255,255,.45)", 2.4); for (int i = 0; i < 9; i++) seg(-88 + i * 11, -48, -94 + i * 11, -10, U.c("rgba(0,0,0,.4)"), 4); disc(-4, -34, 21, "#15171c"); ball(-4, -35, 18, 19, "#aab2c0", "#4d5462", "#20232a"); bolt(-200, 0, 10);
    fill("M-128 -6L-140 22L-292 -8L-306 -40L-292 -56L-180 -34Z", lg(0, -56, 0, 22, "#7b828f", "#31353f", "#0f1014")); fill("M-170 -26L-282 -46L-290 -30L-176 -6Z", lg(0, -46, 0, -6, "#eef1f6", "#9ba3b1", "#555c69")); disc(-298, -32, 8, "#050608"); line("M-286 -44L-176 -24", "rgba(255,255,255,.7)", 2);
  }
  private void leg1() { tube("M140 -170L200 0", 17, "#15171c", "#5d6573", "#cfd5df"); fill("M190 -30L214 -26L216 8L190 10Z", "#2c313b"); bolt(200, 0, 9); panel("M108 -66C132 -112 214 -116 262 -58C228 -84 196 -88 168 -82L128 -58Z", lp(0, -112, 0, -58, T[2], T[1], T[0])); }
  private void arm2() { tube("M-52 -52L-200 -4L-198 10L-46 -30", 10, "#0c0d11", "#3b404b", "#8b93a2"); butt("M-198 -18L-30 -58M-196 20L-28 -22", "#17191f", 5); g.dash(3, 3); butt("M-198 -18L-30 -58M-196 20L-28 -22", "#9aa2b1", 2.4); g.dash(); bolt(-200, 0, 10); }
  private void leg2() { tube("M160 -128L200 0", 18, "#23262d", "#8b93a2", "#eef1f6"); fill("M188 -14L214 -14L216 10L188 12Z", "#30353f"); bolt(200, 0, 9); panel("M112 -96C140 -128 226 -122 268 -60C230 -90 176 -100 132 -84Z", lg(0, -122, 0, -60, "#f4f6fa", "#a9b1bf", "#5b6271")); tube("M150 -98L196 -20", 4, "#14161b", "#8b93a2", "#ffffff"); }

  /** Where the parts of a moving bike are: wheels {x, y, turn}, tyre squash, ground angle, rider. */
  public static final class Pose { public final double[] a = {0, 0, .3}, b = {0, 0, 1}; final Rider.Joints j = new Rider.Joints(); public double sa, sb, /** How far the shock is pushed in, px; -1: from the wheel's place. */ shaft = -1, ga, /** How far the rider's weight is from its seat, px, forward and up. */ dx, dy, look; public boolean noRider, /** The quad without its flag, for small pictures. */ bare, /** Its lamps of four driven wheels. */ on4; /** Its flag: see flag(). */ public double[] flag = STILL; private static final double[] STILL = {0, 1.08, .3, 1};
    public Pose at(Bike k, double turn) { a[0] = -k.L / 2; b[0] = k.L / 2; a[1] = b[1] = 0; a[2] = b[2] = turn; return this; } }
  private static void ln(G g, double x0, double y0, double x1, double y1, int c, double w) { g.ink(c); g.width(w); g.begin(); g.move(x0, y0); g.line(x1, y1); g.stroke(); }
  private static void coil(G g, double ax, double ay, double[] c, double w, int col) {
    double dx = c[0] - ax, dy = c[1] - ay, l = Math.hypot(dx, dy), nx = -dy / l * w, ny = dx / l * w; g.round(true); ln(g, ax, ay, c[0], c[1], U.c("#0f1116"), 10); ln(g, ax, ay, c[0], c[1], U.c("#aab2c0"), 6);
    for (int i = 0; i < 6; i++) { double t = .16 + i * .12, u = t + .08; for (int n = 0; n < 2; n++) ln(g, ax + dx * t - nx, ay + dy * t - ny, ax + dx * u + nx, ay + dy * u + ny, n == 0 ? U.c("#1a1c22") : col, n == 0 ? 8.5 : 5.5); }
  }
  /** The swingarm turns on its pivot, the fork legs slide, the shock shortens and the tyres flatten, all from where the physics puts the wheels. */
  public void paint(G g, int k, Pose o) {
    Bike b = need(k); double z = b.L / 400, r = b.r * 115 / 108; if (!o.noRider) { o.j.ride(b.seat, o.dx, o.dy, o.look); b.rider.behind(g, o.j); }
    if (k == QUAD) { quad(g, b, o); if (!o.noRider) b.rider.front(g, o.j); return; }
    if (b.ops != null) { ride(g, b, o); if (!o.noRider) b.rider.front(g, o.j); return; }
    for (int n = 0; n < 2; n++) { double[] p = n == 0 ? o.a : o.b; double s = n == 0 ? o.sa : o.sb; g.save(); g.translate(p[0], p[1]); g.rotate(o.ga); g.scale(1 + s * .55, 1 - s); g.rotate(p[2] - o.ga); g.image(b.tyre, -r, -r, r * 2, r * 2); g.restore(); }
    g.save(); g.scale(z, z); double[] P = b.piv; double hx = o.a[0] / z, hy = o.a[1] / z, d = Math.atan2(hy - P[1], hx - P[0]) - Math.atan2(-P[1], -200 - P[0]), ca = Math.cos(d), sa = Math.sin(d), qx = b.sh0[0] - P[0], qy = b.sh0[1] - P[1], lx = P[0] + qx * ca - qy * sa, ly = P[1] + qx * sa + qy * ca;
    if (k != 1) coil(g, lx, ly, b.sh1, b.coilW, b.coilC); g.save(); g.translate(P[0], P[1]); g.rotate(d); g.image(b.arm, -OX - P[0], -OY - P[1], BW, BH); g.restore(); if (k == 1) coil(g, lx, ly, b.sh1, b.coilW, b.coilC);
    g.image(b.leg, -OX + o.b[0] / z - 200, -OY + o.b[1] / z, BW, BH); g.image(b.body, -OX, -OY, BW, BH); g.restore(); if (!o.noRider) b.rider.front(g, o.j);
  }

  // ---- the quad: four wheels, those on the far side a little behind; arms and shocks go with the wheels; the body over them. The same as quad() and flag() in web/bikes.js: change both
  private static final double HALF = 173.75, FARX = 17, FARY = -9;
  private static final int BLACK = U.c("#0b0c0f"), DIM = U.c("#4b515c"), PALE = U.c("#a4abb8"), RUBBER = U.c("#23262e"), SHAFT = U.c("#c3cad6"), COIL = U.c("#5b6271"), AXLE = U.c("#08090b");
  private static void piece(G g, Bike b, int id) { int[] q = QuadArt.BOX[id]; g.image(b.pic[id], q[0], q[1], q[2], q[3]); }
  private static void rod(G g, double x0, double y0, double x1, double y1, double w) { ln(g, x0, y0, x1, y1, BLACK, w); ln(g, x0, y0, x1, y1, DIM, w * .62); ln(g, x0, y0 - w * .16, x1, y1 - w * .16, PALE, w * .18); }
  private static double lift(double v) { return Math.max(-14, Math.min(4, v)) / .2; }
  private static void round(G g, Bike b, boolean near, double[] p, double m, double s, double ga) {
    g.save(); g.translate(m * HALF + (near ? 0 : FARX), lift(p[1]) + (near ? 0 : FARY)); if (near) piece(g, b, QuadArt.HUB); g.rotate(ga); g.scale(1 + s * .5, 1 - s); g.rotate(p[2] - ga); if (near) piece(g, b, QuadArt.DISC); piece(g, b, near ? QuadArt.WHEEL : QuadArt.FAR); g.restore(); }
  private void quad(G g, Bike b, Pose o) {
    if (!o.bare) flag(g, o.flag); g.save(); g.scale(.2, .2); g.round(true); round(g, b, false, o.a, -1, o.sa, o.ga); round(g, b, false, o.b, 1, o.sb, o.ga); piece(g, b, QuadArt.BACK); g.round(true);
    for (int n = 0; n < 2; n++) { double m = n * 2 - 1, y = lift((n == 0 ? o.a : o.b)[1]), x = m * HALF; rod(g, m * 74, -62, x - m * 8, y - 22, 9); rod(g, m * 72, -18, x - m * 6, y + 14, 11); ln(g, m * 80, -40, x, y, AXLE, 9); ln(g, m * 98, -37 + (y + 37) * .2, m * 116, -37 + (y + 37) * .42, RUBBER, 17); ln(g, m * 100, -38 + (y + 37) * .2, m * 114, -39 + (y + 37) * .42, DIM, 4);
      double x1 = m * 118, y1 = -150, x0 = m * 146, y0 = y + 2, dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy), nx = -dy / l * 10, ny = dx / l * 10; ln(g, x0, y0, x1, y1, BLACK, 10); ln(g, x0, y0, x1, y1, SHAFT, 5); ln(g, x0 + dx * .62, y0 + dy * .62, x1, y1, RUBBER, 17);
      for (int i = 0; i < 7; i++) for (int k = 0; k < 2; k++) { double u = .12 + i * .115, v = u + .08; ln(g, x0 + dx * u - nx, y0 + dy * u - ny, x0 + dx * v + nx, y0 + dy * v + ny, k == 0 ? BLACK : COIL, k == 0 ? 8 : 5); } }
    round(g, b, true, o.a, -1, o.sa, o.ga); round(g, b, true, o.b, 1, o.sb, o.ga); piece(g, b, QuadArt.BODY); if (o.on4) piece(g, b, QuadArt.LIT); g.restore();
  }
  private static final double WHIP_X = -58.6, WHIP_Y = -37.4, TALL = 47, CLOTH = 21, HIGH = 10; private static final int SEG = 8, RED = U.c("#d8202b"), NIGHT = U.c("#121318"), EDGE = U.c("rgba(214,226,244,.4)"); private static final double[] FT = new double[SEG * 2 + 2], FB = new double[SEG * 2 + 2];
  private static void flag(G g, double[] F) {
    double s = Math.sin(F[0]), c = Math.cos(F[0]), tx = WHIP_X - s * TALL, ty = WHIP_Y - c * TALL, cy = WHIP_Y - TALL * .55; g.round(true);
    for (int i = 0; i < 2; i++) { g.ink(i == 1 ? CAP : BLACK); g.width(i == 1 ? .5 : 1.3); g.begin(); g.move(WHIP_X, WHIP_Y); g.quad(WHIP_X, cy, tx, ty); g.stroke(); }
    double l = Math.hypot(tx - WHIP_X, ty - cy), px = (WHIP_X - tx) / l, py = (cy - ty) / l, dx = -Math.cos(F[1]), dy = Math.sin(F[1]), nx = dy, ny = -dx;
    for (int i = 0; i <= SEG; i++) { double q = i / (double) SEG, w = F[2] * q * 2.6 * Math.sin(F[3] - q * 5.5), k = Math.min(1, q * 2.2), wx = px + (nx * .8 - px) * k, wy = py + (ny * .8 - py) * k, r = HIGH * q * .2; FT[i * 2] = tx + dx * CLOTH * q + nx * w + wx * r; FT[i * 2 + 1] = ty + dy * CLOTH * q + ny * w + wy * r; FB[i * 2] = FT[i * 2] + wx * HIGH * (1 - .4 * q); FB[i * 2 + 1] = FT[i * 2 + 1] + wy * HIGH * (1 - .4 * q); }
    int E = SEG * 2; double mx = (FT[E] + FB[E]) / 2 - dx * 3.6, my = (FT[E + 1] + FB[E + 1]) / 2 - dy * 3.6;
    for (int i = 0; i < SEG; i++) { g.ink((i >> 1 & 1) == 1 ? RED : NIGHT); strip(g, i, mx, my); double d = .3 * F[2] * Math.cos(F[3] - (i + .5) / SEG * 5.5); g.ink(d > 0 ? U.rgb(0, 0, 0, d) : U.rgb(255, 255, 255, -d * .7)); strip(g, i, mx, my); }
    g.ink(EDGE); g.width(.45); g.begin(); for (int i = 0; i <= SEG; i++) g.line(FT[i * 2], FT[i * 2 + 1]); g.stroke();
  }
  private static final int CAP = U.c("#8b93a2");
  private static void strip(G g, int i, double mx, double my) { int a = i * 2, b = Math.max(0, i - 1) * 2; g.begin(); g.move(FT[a], FT[a + 1]); g.line(FT[a + 2], FT[a + 3]); if (i == SEG - 1) { g.line(mx, my); g.line(FB[a + 2], FB[a + 3]); } g.line(FB[a], FB[a + 1]); if (b != a) g.line(FB[b], FB[b + 1]); g.close(); g.fill(); }

  // ---- the moving parts of the bikes made from data. The same as ride() in web/bikes.js, where the steps are explained: change both
  private static final double UP = -22, DOWN = 8, TAN = .5008;
  private static double move(double v, double z) { return Math.max(UP, Math.min(DOWN, v)) / z; }
  private static void part(G g, Bike b, int id, double x, double y) { int[] q = BikeArt.BOX[id]; g.image(b.pic[id], q[0] + x, q[1] + y, q[2], q[3]); }
  private static void spin(G g, Bike b, int id, double x, double y, double a) { g.save(); g.translate(x, y); g.rotate(a); part(g, b, id, 0, 0); g.restore(); }
  private static void tyre(G g, Bike b, int id, double x, double y, double a, double s, double ga) { g.save(); g.translate(x, y); g.rotate(ga); g.scale(1 + s * .55, 1 - s); g.rotate(a - ga); part(g, b, id, 0, 0); g.restore(); }
  private static void ride(G g, Bike b, Pose o) {
    double z = b.L / 400, px = b.rig[0], py = b.rig[1], lx = b.rig[2], ly = b.rig[3], ux = b.rig[4], uy = b.rig[5], w = b.rig[6], cx = b.rig[9], cy = b.rig[10], R1 = b.rig[11], R2 = b.rig[12];
    double ma = move(o.a[1], z), mb = move(o.b[1], z), ay = ma + (b.r - b.rr) / z, by = mb + (b.r - b.rf) / z, len = Math.hypot(200 + px, py), ax = px - Math.sqrt(len * len - (ay - py) * (ay - py)), bx = 200 + mb * TAN, turn = Math.atan2(ay - py, ax - px) - Math.atan2(-py, -200 - px);
    g.save(); g.scale(z, z); g.round(true); spin(g, b, BikeArt.COG, ax, ay, o.a[2]); spin(g, b, BikeArt.PIN, cx, cy, o.a[2] * R1 / R2);
    chain(g, ax, ay, cx, cy, R1, R2, o.a[2] * R1, b.chain);
    tyre(g, b, BikeArt.REAR, ax, ay, o.a[2], o.sa, o.ga); tyre(g, b, BikeArt.FRONT, bx, by, o.b[2], o.sb, o.ga); part(g, b, BikeArt.LEG, bx - 200, by); g.round(true);
    double k = o.shaft < 0 ? -ma * .38 : o.shaft / z, dl = Math.hypot(ux - lx, uy - ly), qx = lx + (ux - lx) / dl * k, qy = ly + (uy - ly) / dl * k, sx = (ux - qx) / dl, sy = (uy - qy) / dl, nx = -(uy - ly) / dl * w, ny = (ux - lx) / dl * w;
    ln(g, qx, qy, ux, uy, U.c("#0f1116"), 9); ln(g, qx, qy, ux, uy, U.c("#c3cad6"), 5); ln(g, qx + sx * dl * .66, qy + sy * dl * .66, ux, uy, U.c("#23262e"), 15);
    for (int i = 0; i < 6; i++) for (int n = 0; n < 2; n++) { double u = .1 + i * .1, v = u + .075; ln(g, qx + sx * dl * u - nx, qy + sy * dl * u - ny, qx + sx * dl * v + nx, qy + sy * dl * v + ny, n == 0 ? U.c("#1a1c22") : b.coilC, n == 0 ? 7.5 : 5); }
    ln(g, b.rig[7], b.rig[8], qx, qy, U.c("#15171c"), 9); ln(g, b.rig[7], b.rig[8], qx, qy, U.c("#8b93a2"), 5);
    g.save(); g.translate(px, py); g.rotate(turn); g.translate(-px, -py); part(g, b, BikeArt.ARM, 0, 0); g.restore(); part(g, b, BikeArt.BODY, 0, 0); part(g, b, BikeArt.GUARD, bx - 200, by); g.restore();
  }
  private static final double[] P = new double[2], N = new double[2];
  private static void chain(G g, double ax, double ay, double cx, double cy, double R1, double R2, double moved, int col) {
    double D = Math.hypot(cx - ax, cy - ay), th = Math.atan2(cy - ay, cx - ax), be = Math.asin((R1 - R2) / D), run = Math.sqrt(D * D - (R1 - R2) * (R1 - R2)), t1 = th + be - Math.PI / 2, t2 = th - be + Math.PI / 2, a2 = (t2 - t1) * R2, a1 = (Math.PI * 2 - t2 + t1) * R1, all = run * 2 + a1 + a2; int n = (int) Math.round(all / 11); double step = all / n;
    double[] c = {ax, ay, cx, cy, R1, R2, th, be, run, t1, t2, a2, all}; g.ink("#0d0e12"); g.width(6); g.begin(); for (int i = 0; i <= 48; i++) { on(P, c, all * i / 48); g.line(P[0], P[1]); } g.stroke();
    double s0 = moved % step; for (int i = 0; i < n; i++) { on(P, c, s0 + i * step); on(N, c, s0 + i * step + 5.5); ln(g, P[0], P[1], N[0], N[1], col, 3.2); }
  }
  /** The place on the chain a length s from where it leaves the rear sprocket on top. */
  private static void on(double[] p, double[] c, double s) {
    double all = c[12], run = c[8], t1 = c[9], t2 = c[10], a2 = c[11], up = c[6] + c[7], low = c[6] - c[7], R1 = c[4], R2 = c[5]; s = (s % all + all) % all;
    if (s < run) { p[0] = c[0] + Math.cos(t1) * R1 + Math.cos(up) * s; p[1] = c[1] + Math.sin(t1) * R1 + Math.sin(up) * s; return; } s -= run;
    if (s < a2) { double t = t1 + s / R2; p[0] = c[2] + Math.cos(t) * R2; p[1] = c[3] + Math.sin(t) * R2; return; } s -= a2;
    if (s < run) { p[0] = c[2] + Math.cos(t2) * R2 - Math.cos(low) * s; p[1] = c[3] + Math.sin(t2) * R2 - Math.sin(low) * s; return; } double t = t2 + (s - run) / R1; p[0] = c[0] + Math.cos(t) * R1; p[1] = c[1] + Math.sin(t) * R1;
  }
  private final Rider.Joints fall = new Rider.Joints();
  /** Thrown off the bike: drawn around the rider's chest, t seconds after the fall. */
  public void thrown(G g, int k, double t) { Bike b = need(k); fall.loose(b.seat, t); g.save(); g.translate(-Rider.FLY_X, -Rider.FLY_Y); b.rider.behind(g, fall); b.rider.front(g, fall); g.restore(); }
}
