package mudbeast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import org.jbox2d.dynamics.Body;

/** Paints the ride. Reads the engine and never changes it. World units are pixels with y up, so heights are drawn negated. */
public final class View {
  private static final double TAU = U.TAU, PPM = U.PPM; private static final int CW = 420;
  private final G top; private final Bikes bikes; private final Engine e; private World W; private Track tr; private double T; private Art art; private int artW = -1;
  /** The bike to draw, the ghost to show, and where the best-distance flag stands. */
  public int bike, ghostBike; public double[] ghost; public double mark = -1e9; public boolean hideBike;
  public View(G g, Bikes bikes, Engine e) { top = g; this.bikes = bikes; this.e = e; }

  // ================= pictures made once per world
  private static final class Art { G.Img[] trees = new G.Img[5], bushes = new G.Img[3]; G.Img dirt, trail, mud, rock, ice, sand, wave, waveD, far, near, f1, f2, dust, mist; /** Mountains only. */ G.Img alps, crag, sea, cliff, scree, grass, snow; final G.Img[] rocks = new G.Img[3];
    void free() { for (G.Img[] a : new G.Img[][] {trees, bushes, rocks, {dirt, trail, mud, rock, ice, sand, wave, waveD, far, near, f1, f2, dust, mist, alps, crag, sea, cliff, scree, grass, snow}}) for (G.Img i : a) if (i != null) i.free(); } }
  /** The road or the world changed: forget the painted ground. The pictures of a new world are made by ready(), or at the latest by draw(). */
  public void reset() { while (part > 0) make(); if (half != null) { half.img.free(); half = null; } for (Chunk c : chunks.values()) c.img.free(); chunks.clear(); W = Data.WORLDS[e.lvl.w]; tr = e.tr; if (artW == e.lvl.w) return; if (art != null) art.free(); artW = e.lvl.w; art = new Art(); step = 0; sums = new ArrayList<FutureTask<int[]>>(); }

  // Making the pictures takes seconds on a slow phone, and Android closes a game whose drawing thread does not answer within four. So it is cut into short pieces, and between two of them the phone may pause, turn or leave the game
  /** The next piece, the next part of a picture made in several, and how many pieces there are. */ private int step, part; private static final int PLAIN = 20, HIGH = 30; private Chunk half; private int halfI;
  /** The dots of pictures that are only sums. A second thread works ahead on them while the drawing thread draws. */ private ArrayList<FutureTask<int[]>> sums = new ArrayList<FutureTask<int[]>>();
  private boolean made() { return step >= (W.peak ? HIGH : PLAIN); }
  /** Makes what draw() needs for these numbers, until System.nanoTime() reaches end; at least one piece. True when nothing is missing. */
  public boolean ready(double w, double h, double Z, double dpr, long end) {
    if (step == 0 && part == 0) { ahead(); if (end - System.nanoTime() < 5000000000L) { final ArrayList<FutureTask<int[]>> all = new ArrayList<FutureTask<int[]>>(sums); Thread t = new Thread("pictures") { @Override public void run() { for (FutureTask<int[]> f : all) f.run(); } }; t.setDaemon(true); t.start(); } }
    while (!made()) { make(); if (System.nanoTime() - end >= 0) return false; }
    double z = Z * e.camZ, q = sharp(z, dpr), x0 = e.camX - w * .34 / z - 30, x1 = e.camX + (w - w * .34) / z + 30; for (int i = (int) Math.floor(x0 / CW); i <= x1 / CW; i++) while (!chunks.containsKey(i)) { slice(i, q); if (System.nanoTime() - end >= 0) return false; }
    return true;
  }
  /** What to compute, in the order make() asks for it. */
  private void ahead() {
    final World w = W; soilAhead(w.soil[0], w.soil[1]); soilAhead(w.trail[0], w.trail[1]); soilAhead(new int[] {38, 24, 14}, new int[] {84, 56, 34}); soilAhead(new int[] {74, 70, 64}, new int[] {150, 144, 132}); soilAhead(new int[] {150, 200, 226}, new int[] {236, 250, 255}); soilAhead(new int[] {196, 146, 84}, new int[] {250, 214, 146});
    sums.add(new FutureTask<int[]>(new Callable<int[]>() { @Override public int[] call() { return ridge(w, 800, 220, 11, .7, 92, w.far[0], w.far[1], .3); } })); sums.add(new FutureTask<int[]>(new Callable<int[]>() { @Override public int[] call() { return ridge(w, 860, 220, 14, .72, 74, w.near[0], w.near[1], .18); } }));
    if (w.peak) { soilAhead(ints(U.mix3(w.soil[0], new int[] {90, 86, 82}, .5)), ints(U.mix3(w.soil[1], new int[] {190, 184, 174}, .5))); soilAhead(ints(U.mix3(w.grass[0], w.trail[0], .3)), ints(U.mix3(w.grass[1], w.trail[1], .25))); soilAhead(new int[] {206, 220, 238}, new int[] {255, 255, 255}); }
  }
  private void soilAhead(final int[] dark, final int[] light) { sums.add(new FutureTask<int[]>(new Callable<int[]>() { @Override public int[] call() { return soil(dark, light); } })); }
  /** The next of them: computed here if the other thread has not begun it, else waited for. */
  private int[] sum() { if (sums.isEmpty()) ahead(); FutureTask<int[]> f = sums.remove(0); f.run(); try { return f.get(); } catch (InterruptedException x) { throw new IllegalStateException(x); } catch (ExecutionException x) { throw new IllegalStateException(x); } }
  /** One piece. */
  private void make() {
    Art a = art; boolean more = false; int i = step;
    if (i < 5) a.trees[i] = W.tree.equals("pine") ? conifer(i + 1) : plant(W.tree, i + 1); else if (i < 8) a.bushes[i - 5] = bush(i - 4); else if (i > 26) a.rocks[i - 27] = boulder(i - 26); else switch (i) {
      case 8: a.dirt = soil(60); break; case 9: a.trail = soil(W.snow ? 6 : 34); break; case 10: a.mud = soil(10); break; case 11: a.rock = soil(90); break; case 12: a.ice = soil(0); break; case 13: a.sand = soil(0); break;
      case 14: a.wave = puff(W.wave, 1); a.waveD = puff(W.wave, .68); break; case 15: a.dust = puff(new int[] {190, 160, 124}, 1); a.mist = puff(new int[] {240, 248, 250}, 1); break;
      case 16: a.far = ridge(800, 220); break; case 17: a.near = ridge(860, 220); break;
      case 18: if (part == 0) a.f1 = top.make(1300, 250); more = forest(a.f1, a.trees, (int) Math.round(74 * W.dense), .22, .36, .5); break; case 19: if (part == 0) a.f2 = top.make(1500, 420); more = forest(a.f2, a.trees, (int) Math.round(44 * W.dense), .5, .82, .16); break;
      // mountains only
      case 20: if (part == 0) a.alps = top.make(1400, 460); more = alps(a.alps, 15, 170, 430, W.far[0], W.far[1], W.snow ? .52 : .46, .1, 321); break; case 21: if (part == 0) a.crag = top.make(1300, 351); more = alps(a.crag, 17, 110, 300, W.near[0], W.near[1], W.snow ? .4 : 0, .04, 331); break;
      case 22: a.sea = cloudSea(1000, 260); break; case 23: a.cliff = cliff(W.soil[0], W.soil[1]); break; case 24: a.scree = soil(420); break; case 25: a.grass = soil(8); break; default: a.snow = soil(0); }
    U.at("step " + i + " part " + part); if (more) part++; else { part = 0; step++; }
  }
  // ---- mountains: the same pictures as in web/engine.js
  private static int[] ints(double[] c) { return new int[] {(int) c[0], (int) c[1], (int) c[2]}; }
  private static int[] rgb(int c) { return new int[] {c >> 16 & 255, c >> 8 & 255, c & 255}; }
  private static int[] blend(int[] a, int[] b, double t) { return ints(U.mix3(a, b, t)); }
  private static void poly(G g, int[] c, java.util.List<double[]> p) { g.ink(U.rgb(c)); g.begin(); for (double[] q : p) g.line(q[0], q[1]); g.close(); g.fill(); }
  private static java.util.List<double[]> pts(double[]... p) { return new ArrayList<double[]>(java.util.Arrays.asList(p)); }
  private static void back(java.util.List<double[]> to, double[][] p, int n) { for (int i = n; i >= 0; i--) to.add(p[i]); }
  private static void along(java.util.List<double[]> to, double[][] p, int n) { for (int i = 0; i <= n; i++) to.add(p[i]); }
  private static double[] at(double[][] a, double[][] b, int n, double u) { return new double[] {U.mix(a[n][0], b[n][0], u), a[n][1]}; }
  private static double jag(int id, double k) { return U.hash(id * 37 + k, 311); }
  /** One summit: a shaded and a sunny face along a crooked ridge, snow from the top down to a ragged edge. a, b: width to the left and right. */
  private static void summit(G g, double x, double y, double H, double a, double b, int[] dark, int[] light, double snow, int id) {
    int N = 12; double[][] L = new double[N + 1][], M = new double[N + 1][], Q = new double[N + 1][];
    for (int i = 0; i <= N; i++) { double t = i / (double) N, e = Math.pow(t, .9), j = Math.min(1, i); L[i] = new double[] {x - a * e + (jag(id, i) - .5) * a * .13 * j, y + H * t}; Q[i] = new double[] {x + b * e + (jag(id, i + 20) - .5) * b * .13 * j, y + H * t}; M[i] = new double[] {x + ((i % 2 == 1 ? .07 : -.05) + (jag(id, i + 40) - .5) * .12) * b * j * Math.min(1, t * 3) + b * .16 * t, y + H * t}; }
    java.util.List<double[]> p = pts(); along(p, L, N); back(p, M, N); poly(g, dark, p); p = pts(); along(p, M, N); back(p, Q, N); poly(g, light, p);
    for (int i = 1; i < N; i++) { double f = .2 + jag(id, i + 60) * .5; int k = Math.min(N, i + 2 + (int) (jag(id, i + 70) * 3)); poly(g, blend(light, dark, .28 + jag(id, i + 80) * .3), pts(M[i], at(M, Q, k, f), M[k])); poly(g, blend(dark, light, .1 + jag(id, i + 90) * .22), pts(at(M, L, i, f), at(M, L, k, f + .25), at(M, L, k, f * .5))); }
    if (snow <= 0) return; int m = Math.max(2, (int) Math.floor(N * snow + .5)); p = pts(); along(p, L, m); edge(p, L, M, m, H, id); back(p, M, m); poly(g, blend(dark, new int[] {176, 202, 240}, .8), p); p = pts(); along(p, M, m); edge(p, M, Q, m, H, id); back(p, Q, m); poly(g, blend(light, new int[] {255, 255, 255}, .95), p);
    for (int i = 1; i < m; i += 2) poly(g, blend(light, new int[] {206, 222, 246}, .9), pts(M[i], new double[] {U.mix(M[i + 1][0], Q[i + 1][0], .55), M[i + 1][1]}, M[i + 1]));
  }
  private static void edge(java.util.List<double[]> to, double[][] A, double[][] B, int m, double H, int id) { for (int n = 1; n <= 6; n++) to.add(new double[] {U.mix(A[m][0], B[m][0], n / 7.0), A[m][1] + (n % 2 == 1 ? 1 : -.7) * H * (.05 + jag(id, n + A[m][0]) * .07)}); }
  /** A range of summits, tall ones behind; haze at the foot. Four summits at a time; true if there are more. */
  private boolean alps(G.Img c, int n, double low, double tall, int[] light, int[] dark, double snow, double haze, int id) {
    int w = c.w, h = c.h, to = Math.min(n, part * 4 + 4); G g = c.pen(); if (part == 0) g.layer(0, 0, w, h, 1, 1);
    for (int i = part * 4; i < to; i++) { double t = i / (n - 1.0), x = (i * .618 + U.hash(i, id) * .12) % 1 * w, H = U.mix(tall, low, t) * (.86 + U.hash(i, id + 1) * .24), a = H * (.62 + U.hash(i, id + 2) * .5), b = H * (.62 + U.hash(i, id + 3) * .5), f = .34 * (1 - t); for (int o = -w; o <= w; o += w) if (x + o > -b && x + o < w + a) summit(g, x + o, h - H, H, a, b, blend(dark, W.fog, f), blend(light, W.fog, f), snow * (.6 + .4 * H / tall), i + id); }
    if (to < n) return true; g.mode(G.ATOP); g.linear(0, h - tall, 0, h, new int[] {U.rgb(W.fog, haze), U.rgb(W.fog, haze + .1), U.rgb(W.fog, 1)}, new float[] {0, .45f, 1}); g.rect(0, 0, w, h); g.mode(G.OVER); g.endLayer(); c.done(); return false;
  }
  /** The top of a sea of clouds. */
  private G.Img cloudSea(int w, int h) {
    G.Img c = top.make(w, h); G g = c.pen(); int[] lit = blend(W.fog, new int[] {255, 255, 255}, .85), low = blend(W.fog, W.far[1], .16); g.linear(0, 60, 0, h, U.rgb(lit), U.rgb(W.fog)); g.rect(0, 74, w, h - 74); int[] cols = {U.rgb(lit, .95), U.rgb(blend(lit, low, .35), .8), U.rgb(low, 0)}; float[] stops = {0, .55f, 1};
    for (int i = 0; i < 130; i++) { double t = i / 130.0, x = U.hash(i, 251) * w, k = 20 + U.hash(i, 252) * 34 + t * 26, y = 62 + t * (h - 90) + U.hash(i, 253) * 20; for (int o = -w; o <= w; o += w) { if (x + o < -k * 2 || x + o > w + k * 2) continue; g.radial(x + o - k * .1, y - k * .1, k * 1.2, cols, stops); g.begin(); g.ellipse(x + o, y, k * 1.5, k * .8, 0); g.fill(); } }
    c.done(); return c;
  }
  private static double[] corner(int i, int j) { int m = 8, a = (i % m + m) % m, b = (j % m + m) % m; double k = 64; return new double[] {(i + (U.hash(a + b * 9, 261) - .5) * .9 + j % 2 * .5) * k, (j + (U.hash(a + b * 9, 262) - .5) * .9) * k}; }
  /** Broken rock for the face of the mountain: flat facets, each with its own light. */
  private G.Img cliff(int[] dark, int[] light) {
    int n = 512, m = 8; G.Img c = top.make(n, n); G g = c.pen();
    for (int j = -1; j <= m; j++) for (int i = -2; i <= m; i++) for (int h2 = 0; h2 < 2; h2++) { double[][] T = h2 == 1 ? new double[][] {corner(i, j), corner(i + 1, j), corner(i + 1, j + 1)} : new double[][] {corner(i, j), corner(i + 1, j + 1), corner(i, j + 1)}; int a = (i % m + m) % m, b = (j % m + m) % m; double l = .12 + U.hash(a + b * 9 + h2 * 90, 263) * .62 + h2 * .12; int col = U.rgb(blend(dark, light, U.clamp(l, 0, 1))); g.ink(col); g.width(1.5); for (int q = 0; q < 2; q++) { g.begin(); for (double[] p : T) g.line(p[0], p[1]); g.close(); if (q == 0) g.fill(); else g.stroke(); } g.ink(h2 == 1 ? "rgba(255,250,236,.16)" : "rgba(10,8,12,.2)"); seg(g, T[0][0], T[0][1], T[1][0], T[1][1]); }
    for (int i = 0; i < 26; i++) { double x = U.hash(i, 264) * n, y = U.hash(i, 265) * n; g.ink("rgba(12,8,10,.3)"); g.width(1 + U.hash(i, 266) * 1.6); g.begin(); g.move(x, y); for (int j = 0; j < 4; j++) { x += (U.hash(i * 5 + j, 267) - .4) * 34; y += 8 + U.hash(i * 5 + j, 268) * 26; g.line(x, y); } g.stroke(); } c.done(); return c;
  }
  private static void shape(G g, int c, double... p) { g.ink(c); g.begin(); for (int i = 0; i < p.length; i += 2) g.line(p[i], p[i + 1]); g.close(); g.fill(); }
  private G.Img boulder(int s) {
    int w = 150, h = 120; G.Img c = top.make(w, h); G g = c.pen(); Seq R = new Seq(s * 700 + 31, 8); int[] D = W.soil[0], L = W.soil[1];
    for (int n = 0; n < 3; n++) { double x = 40 + n * 34 + R.n() * 8, H = (n == 1 ? 62 : 34) + R.n() * 40, r = 24 + R.n() * 14, tx = x + (R.n() - .5) * 16, my = h - H * .6; shape(g, U.rgb(blend(D, L, .22)), x - r, h, x - r * .75, my + 6, tx - 6, h - H, x - 2, h - H * .55, x + 2, h); shape(g, U.rgb(blend(D, L, .9)), x + 2, h, x - 2, h - H * .55, tx - 6, h - H, tx + 8, h - H + 5, x + r * .8, my, x + r, h); shape(g, U.rgb(blend(D, L, .58)), x + 2, h, x + r * .3, h - H * .4, x + r * .8, my, x + r, h); }
    c.done(); return c;
  }
  /** Behind a mountain trail: the higher you are, the deeper the summits, the woods and the clouds lie under you. */
  private void heights(G g, double w, double h, double by, double u, double A) {
    double s = U.clamp(h / 560, .72, 1.15), ya = U.mix(h * .03, h * .42, A), yc = U.mix(h * .3, h * .74, A); int haze = U.rgb(W.fog);
    tile(g, art.alps, ya, 1500 * s, 495 * s, .02, w); below(g, ya + 490 * s, w, h, haze); tile(g, art.crag, yc, 1300 * s, 351 * s, .05, w); below(g, yc + 347 * s, w, h, haze);
    double wood = U.clamp((.5 - A) / .16, 0, 1); if (wood > 0) { g.alpha(wood); tile(g, art.f1, by - 130 * u + A * h * .9, 1300 * u, 250 * u, .13, w); tile(g, art.f2, by - 215 * u + A * h * 1.5, 1500 * u, 420 * u, .28, w); double y = by + 60 * u + A * h * .9; if (y < h) { g.linear(0, y, 0, y + 90, U.alpha(W.under, 0), W.under); g.rect(0, y, w, h - y); } g.alpha(1); }
    double sea = U.clamp((A - .16) / .2, 0, 1), ys = h * (.5 + (A - .45) * .46); if (sea > 0) { g.alpha(sea * .92); for (int n = 0; n < 2; n++) { double k = n == 0 ? 1.1 : 1.5, W1 = 1000 * s * k, y = ys + n * 70 * s, x = -((e.camX * (n == 0 ? .045 : .09) + T * 5) % W1); for (; x < w; x += W1) g.image(art.sea, x, y, W1 + 1, 260 * s * k); } below(g, ys + 458 * s, w, h, haze); g.alpha(1); }
  }
  private static void below(G g, double y, double w, double h, int c) { if (y < h) { g.ink(c); g.rect(0, y, w, h - y); } }
  private static int[] soil(int[] dark, int[] light) { int n = 256; int[] d = new int[n * n]; for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { double v = U.clamp(U.fb(x / 32.0, y / 32.0, 8, 4) * 1.5 - .3 + (U.hash(x + y * n, 0) - .5) * .28, 0, 1); d[y * n + x] = U.rgb(U.mix3(dark, light, v)); } return d; }
  private G.Img soil(int stones) {
    int n = 256; G.Img c = top.make(n, n); c.pixels(sum()); G g = c.pen();
    for (int i = 0; i < stones; i++) { double x = 10 + U.hash(i, 1) * 236, y = 10 + U.hash(i, 2) * 236, r = 1.5 + Math.pow(U.hash(i, 3), 3) * 8, s = 90 + U.hash(i, 4) * 70; g.ink("rgba(20,12,6,.5)"); g.begin(); g.ellipse(x + 1, y + 1.6, r * 1.15, r * .85, 0); g.fill(); g.linear(x, y - r, x, y + r, U.rgb(s + 40, s + 32, s + 20), U.rgb(s * .55, s * .5, s * .42)); g.begin(); g.ellipse(x, y, r, r * .72, U.hash(i, 5) * 3); g.fill(); }
    c.done(); return c;
  }
  private static int[] ridge(World W, int w, int h, int p, double base, double amp, int[] light, int[] dark, double f0) {
    int[] d = new int[w * h]; double[] t = new double[w + 1]; for (int x = 0; x <= w; x++) { double n = U.fb(x / (double) w * p, 3.3, p, 4), r = 1 - Math.abs(2 * n - 1); t[x] = h * base - amp * (r * .75 + n * .4); }
    for (int x = 0; x < w; x++) { double sl = t[(x + 2) % w] - t[(x - 2 + w) % w]; for (int y = Math.max(0, (int) Math.floor(t[x])); y < h; y++) { double q = (y - t[x]) / (h - t[x]), u = U.fb(x / (double) w * p * 4 + q * .8, y / (double) h * 9, p * 4, 3), l = U.clamp(.42 + sl * .07 + (u - .5) * 2.1, 0, 1), f = U.clamp(f0 + (1 - f0) * Math.pow(Math.max(0, q), 1.3), 0, 1); double[] c = U.mix3(dark, light, l); d[y * w + x] = U.rgb(U.mix(c[0], W.fog[0], f), U.mix(c[1], W.fog[1], f), U.mix(c[2], W.fog[2], f), U.clamp(y - t[x], 0, 1)); } }
    return d;
  }
  private G.Img ridge(int w, int h) { G.Img c = top.make(w, h); c.pixels(sum()); c.done(); return c; }
  /** Repeatable random numbers for one drawing. */
  private static final class Seq { int i; final int k; Seq(int i, int k) { this.i = i; this.k = k; } double n() { return U.hash(i++, k); } }
  private int leaf(double t) { return U.rgb(U.mix3(W.leaf[0], W.leaf[1], U.clamp(t, 0, 1))); }
  private static void seg(G g, double x0, double y0, double x1, double y1) { g.begin(); g.move(x0, y0); g.line(x1, y1); g.stroke(); }
  private G.Img conifer(int s) {
    int w = 190, h = 350; G.Img c = top.make(w, h); G g = c.pen(); Seq R = new Seq(s * 5000, 7); g.linear(w / 2 - 7, 0, w / 2 + 7, 0, U.c("#2a1c14"), U.c("#7a5a40")); g.begin(); g.move(w / 2 - 1, 20); g.line(w / 2 + 1, 20); g.line(w / 2 + 7, h); g.line(w / 2 - 7, h); g.fill(); g.round(true); double lay = 24 + R.n() * 10;
    for (double y = 8; y < h - 44; y += 3.4) { double t = y / (h - 44), hw = (4 + t * 82) * (.55 + .45 * (y % lay / lay)) * (.85 + R.n() * .3); for (int n = 0; n < 5 + hw / 4.5; n++) { double q = R.n() * 2 - 1, x = w / 2 + q * hw * .8, l = 7 + R.n() * 13 * (.5 + t), lit = U.clamp(.35 + q * .4 + (R.n() - .5) * .6 - y % lay / lay * .1, 0, 1); double[] k = U.mix3(W.leaf[0], W.leaf[1], lit); g.ink(U.rgb(U.mix(W.leaf[0][0], W.leaf[1][0], lit * lit), k[1], k[2])); g.width(1.2 + R.n() * 1.9); seg(g, x, y, x + Math.signum(q) * l * .9, y + l * (.35 + R.n() * .45)); } }
    c.done(); return c;
  }
  private G.Img bush(int s) {
    int w = 130, h = 84; G.Img c = top.make(w, h); G g = c.pen(); Seq R = new Seq(s * 900 + 77, 8);
    if (W.bare) for (int n = 0; n < 5; n++) { double x = 22 + n * 21 + R.n() * 8, r = 13 + R.n() * 17; g.linear(x - r, h - r * 1.6, x + r, h, U.rgb(W.leaf[1]), U.rgb(W.leaf[0])); g.begin(); for (int k = 0; k < 8; k++) { double a = Math.PI + k / 7.0 * Math.PI, m = r * (.85 + R.n() * .35); g.line(x + Math.cos(a) * m, h + Math.sin(a) * m * 1.5); } g.fill(); }
    else for (int n = 0; n < 420; n++) { double a = R.n() * Math.PI, r = Math.sqrt(R.n()), x = w / 2 + Math.cos(a) * r * 56, y = h - 4 - Math.sin(a) * r * 68, l = (1 - y / h) * .8 + x / w * .35 - .2 + (R.n() - .5) * .5; g.ink(leaf(l)); double rx = 2 + R.n() * 4, ry = 1.4 + R.n() * 1.6; g.begin(); g.ellipse(x, y, rx, ry, R.n() * 3); g.fill(); }
    c.done(); return c;
  }
  /** Ten trees at a time; true if there are more. */
  private boolean forest(G.Img c, G.Img[] trees, int n, double s0, double s1, double fog) {
    int w = c.w, h = c.h, to = Math.min(n, part * 10 + 10); G g = c.pen(); if (part == 0) { g.layer(0, 0, w, h, 1, 1); g.ink(W.under); g.begin(); g.move(0, h); for (int x = 0; x <= w; x += 8) g.line(x, h * .74 - 26 * Math.sin(x / (double) w * TAU * 2) - 12 * Math.sin(x / (double) w * TAU * 5)); g.line(w, h); g.fill(); }
    for (int i = part * 10; i < to; i++) { double x = (i + U.hash(i, 21) * .9) / n * w, s = U.mix(s0, s1, U.hash(i, 22)), y = h * .8 - 26 * Math.sin(x / w * TAU * 2) + 16 * U.hash(i, 23); G.Img t = trees[i % 5]; for (int o = -w; o <= w; o += w) g.image(t, x + o - t.w * s / 2, y - t.h * s, t.w * s, t.h * s); }
    if (to < n) return true; g.mode(G.ATOP); g.linear(0, 0, 0, h, U.rgb(W.fog, fog), U.rgb(W.fog, Math.min(1, fog + .3))); g.rect(0, 0, w, h); g.mode(G.OVER); g.endLayer(); c.done(); return false;
  }
  private G.Img puff(int[] col, double k) { G.Img c = top.make(64, 64); G g = c.pen(); for (int i = 0; i < 9; i++) { g.radial(32 + (U.hash(i, 31) - .5) * 26, 32 + (U.hash(i, 32) - .5) * 26, 18, new int[] {U.rgb(col[0] * k, col[1] * k, col[2] * k, .32), U.rgb(col[0] * k, col[1] * k, col[2] * k, 0)}, G.even(2)); g.rect(0, 0, 64, 64); } c.done(); return c; }
  /** Plants for each world, 190 x 350 with the foot at the bottom centre. */
  private G.Img plant(String kind, int s) {
    int w = 190, h = 350; G.Img cv = top.make(w, h); G g = cv.pen(); Seq R = new Seq(s * 5000 + 13, 7); g.round(true);
    if (kind.equals("palm")) {
      double b = (R.n() - .5) * 56, X = w / 2 + b, Y = 92; for (int n = 0; n < 34; n++) { double t = n / 33.0, x = w / 2 + b * t * t, y = h - (h - Y) * t; g.ink(n % 2 == 1 ? "#6d4a2b" : "#a87c4d"); g.width(15 - 6 * t); seg(g, x - 1, y, x + 1, y - 5); }
      for (int n = 0; n < 11; n++) { double a = -Math.PI * (n + .5) / 11 + (R.n() - .5) * .2, l = 72 + R.n() * 20, ex = X + Math.cos(a) * l, ey = Y + Math.sin(a) * l * .55 + 34; for (int k = 0; k <= 22; k++) { double t = k / 22.0, px = X + (ex - X) * t, py = Y + (ey - Y) * t - Math.sin(Math.PI * t) * 34; g.ink(leaf(.25 + .6 * R.n() - n % 3 * .12)); g.width(2.6); seg(g, px, py, px + Math.cos(a) * 9, py + 6 + 18 * Math.sin(Math.PI * Math.min(1, t + .15))); } } g.ink("#5b3a1e"); for (int n = 0; n < 4; n++) g.disc(X - 9 + n * 6, Y + 6 + n % 2 * 5, 6);
    } else if (kind.equals("cactus")) {
      double t = 120 + R.n() * 90; for (int k = -1; k <= 1; k += 2) { double y = t + 60 + R.n() * 60, X = w / 2 + k * (38 + R.n() * 12); g.ink(leaf(.4)); g.width(22); seg(g, w / 2, y, X, y); arm(g, X, y, y - 40 - R.n() * 45, 12); } arm(g, w / 2, h + 10, t, 20);
    } else if (kind.equals("cedar")) {
      double X = w / 2, lean = (R.n() - .5) * 18; int bark = U.c("#4a3526"); shape(g, bark, X - 11, h, X - 5 + lean, 90, X + lean, 40, X + 5 + lean, 90, X + 12, h); shape(g, U.c("rgba(200,160,120,.35)"), X + 4, h, X + 1 + lean, 90, X + 4 + lean, 90, X + 11, h);
      for (int n = 0; n < 7; n++) { double t = n / 6.0, y = 232 - 184 * t + (R.n() - .5) * 14, m = (90 - 46 * Math.pow(t, 1.6)) * (.74 + R.n() * .3), x = X + lean * t + (R.n() - .5) * 34 * (1 - t); g.ink(bark); g.width(5 - 3 * t); g.begin(); g.move(x - m * .7, y + 1); g.line(X + lean * t, y + 20 - 10 * t); g.line(x + m * .7, y + 1); g.stroke(); g.ink(leaf(0)); g.begin(); g.ellipse(x, y + 2, m, 6, 0); g.fill(); for (int k = 0; k < 64; k++) { double q = R.n() * 2 - 1, v = R.n(); g.ink(leaf(.1 + v * .62 + q * .16 + R.n() * .12)); double rx = 5 + R.n() * 7, ry = 2 + R.n() * 2.4; g.begin(); g.ellipse(x + q * m * .95, y - v * 15 * (1 - q * q) + 1, rx, ry, 0); g.fill(); } }
    } else if (kind.equals("dead")) branch(g, R, w / 2, h, -Math.PI / 2 + (R.n() - .5) * .16, 104, 17);
    else { boolean sp = kind.equals("spire"); int n = sp ? 3 : 5; for (int k = 0; k < n; k++) { double m = k - (n - 1) / 2.0, x = w / 2 + m * 24 + (R.n() - .5) * 16, H = (sp ? 90 : 70) + R.n() * 150 * (1 - Math.abs(m) / n), r = (sp ? 26 : 13) + R.n() * 9, q = m * (sp ? 3 : 15); g.ink(leaf(.3)); g.begin(); g.move(x - r, h); g.line(x - r * .8 + q * .7, h - H * .76); g.line(x + q, h - H); g.line(x + 1 + q * .6, h - H * .7); g.line(x, h); g.fill(); g.ink(leaf(.85)); g.begin(); g.move(x, h); g.line(x + 1 + q * .6, h - H * .7); g.line(x + q, h - H); g.line(x + r * .8 + q * .7, h - H * .74); g.line(x + r, h); g.fill(); if (!sp) { g.ink("rgba(255,255,255,.7)"); g.width(1.5); g.begin(); g.move(x + q, h - H); g.line(x + 1 + q * .6, h - H * .7); g.line(x, h); g.stroke(); } } }
    cv.done(); return cv;
  }
  private void arm(G g, double x, double y0, double y1, double r) { g.linear(x - r, 0, x + r, 0, new int[] {leaf(.95), leaf(.55), leaf(0)}, new float[] {0, .45f, 1}); g.width(r * 2); seg(g, x, y0, x, y1); g.ink(U.rgb(W.leaf[0], .5)); g.width(1.4); for (int k = -2; k <= 2; k++) seg(g, x + k * r * .36, y0, x + k * r * .36, y1 - r * .5); }
  private void branch(G g, Seq R, double x, double y, double a, double l, double t) { double X = x + Math.cos(a) * l, Y = y + Math.sin(a) * l; g.ink(leaf(.15 + R.n() * .5)); g.width(t); seg(g, x, y, X, Y); if (t > 1.6) for (int n = 0; n < (t > 9 ? 3 : 2); n++) { double q = a + (R.n() - .5) * 1.5; branch(g, R, X, Y, q, l * (.62 + R.n() * .2), t * .62); } }

  // ================= the ground, in painted slices
  private static final class Chunk { G.Img img; double x, y, w, h, hi, lo; }
  private final LinkedHashMap<Integer, Chunk> chunks = new LinkedHashMap<Integer, Chunk>();
  private double hAt(double x) { return tr.hAt(x); }
  private void edge(G g, double a, double b, double off, double s) { for (double x = a; x <= b; x += s) g.line(x, -hAt(x) - off); }
  private void band(G g, double a, double b, double hi, double lo) { g.begin(); for (double x = a; x <= b; x += 6) g.line(x, -hAt(x) - hi); for (double x = b; x >= a; x -= 6) g.line(x, -hAt(x) - lo); g.close(); }
  private double clear(double x) { Track.Zone z = tr.zoneAt(x); return W.bare ? 0 : z == null ? W.peak ? .3 * U.clamp(2 - e.alt(hAt(x)) * 3, 0, 1) : 1 : z.t.equals("rock") ? .3 : z.t.equals("grass") ? 1.1 : 0; }
  /** Where there is ground between two places: in the mountains one sees right through a chasm. */
  private ArrayList<double[]> solid(double a, double b) { ArrayList<double[]> o = new ArrayList<double[]>(); if (W.peak) for (Track.Pit p : tr.pits) { if (p.b <= a || p.a >= b) continue; if (p.a + 5 > a) o.add(new double[] {a, p.a + 5}); a = p.b - 3; } if (a < b) o.add(new double[] {a, b}); return o; }
  private G.Img face(String t) { switch (t) { case "rock": return art.rock; case "ice": return art.ice; case "sand": return art.sand; case "scree": return art.scree; case "grass": return art.grass; case "snow": return art.snow; default: return art.mud; } }
  private void tuft(G g, double x, double y, int n, double s, double lit, int k) { for (int j = 0; j < n; j++) { double r = U.hash(x * 3.1 + j, k), l = (5 + U.hash(x + j, k + 1) * 15) * s, X = x + (U.hash(j, x) - .5) * 9; g.ink(U.rgb(U.mix3(W.grass[0], W.grass[1], r * lit))); g.width(.9 + U.hash(x + j, k + 2) * 1.1); g.begin(); g.move(X, y); g.quad(X + (r - .5) * 4, y - l * .6, X + (r - .5) * 13, y - l); g.stroke(); } }
  private static double sharp(double z, double dpr) { double q = Math.min(2.2, Math.max(1.1, z * dpr * .8)); return q > 1.7 ? 2 : q > 1.3 ? 1.6 : 1.1; }
  private Chunk chunk(int i, double q) { while (!chunks.containsKey(i)) slice(i, q); return chunks.get(i); }
  /** The next piece of a slice of ground. */
  private void slice(int i, double q) {
    if (half != null && halfI != i) while (half != null) slice(halfI, q);
    double x0 = i * CW - 2, x1 = x0 + CW + 4; Chunk k = half; if (k == null) { double hi = -1e9, lo = 1e9; for (double x = x0 - 20; x <= x1 + 20; x += 7) { double y = hAt(x); hi = Math.max(hi, y); lo = Math.min(lo, y); } hi += 56; lo -= 330; halfI = i; halfPart = 0;
      k = half = new Chunk(); k.x = x0; k.hi = hi; k.lo = lo; k.y = -hi; k.w = x1 - x0; k.h = hi - lo; k.img = top.make((int) Math.ceil(k.w * q), (int) Math.ceil(k.h * Math.min(q, 2040 / k.h))); G g = k.img.pen(); g.scale(k.img.w / k.w, k.img.h / k.h); g.translate(-x0, hi); g.round(false); }
    ArrayList<double[]> all = solid(x0 - 24, x1 + 24); if (halfPart < all.size() * PAINTS) { double[] s = all.get(halfPart / PAINTS); paint(k.img.pen(), s[0], s[1], k.hi, k.lo, halfPart % PAINTS); U.at("slice part " + halfPart); halfPart++; if (halfPart < all.size() * PAINTS) return; }
    half = null; k.img.done(); U.at("slice done"); chunks.put(i, k); if (chunks.size() > 14) { Map.Entry<Integer, Chunk> old = chunks.entrySet().iterator().next(); old.getValue().img.free(); chunks.remove(old.getKey()); }
  }
  private int halfPart; private static final int PAINTS = 5;
  /** The earth from a to b. Five parts, one after the other. */
  private void paint(G g, double a, double b, double hi, double lo, int part) { switch (part) {
    case 0: for (double x = Math.ceil(a / 5) * 5; x < b; x += 5) if (U.hash(x, 71) < clear(x) * .9) tuft(g, x, -hAt(x) - 10, 4, 1, .95, 72);
    band(g, a, b, 12, -7); g.pattern(art.trail, .6); g.fill(); band(g, a, b, 12, 5); g.ink("rgba(255,232,190,.16)"); g.fill();
    for (Track.Zone z : tr.zones) { double u = Math.max(a, z.a), w = Math.min(b, z.b); if (u >= w) continue; band(g, u, w, 12, -7); g.pattern(face(z.t), .6); g.fill(); } break;
    // cut face of the earth
    case 1: g.save(); g.begin(); edge(g, a, b, -6, 6); g.line(b, -lo); g.line(a, -lo); g.close(); g.clip(); g.pattern(W.peak ? art.cliff : art.dirt, 1); g.rect(a, -hi, b - a, hi - lo);
    if (!W.peak) for (int j = 0; j < 9; j++) { g.begin(); for (double x = a; x <= b; x += 10) g.line(x, -hAt(x) + 34 + j * 30 + 12 * Math.sin(x * .011 + j * 2) + 5 * Math.sin(x * .05 + j)); g.ink(j % 2 == 1 ? "rgba(28,16,8,.28)" : "rgba(224,178,124,.14)"); g.width(5 + U.hash(j, 81) * 9); g.stroke(); }
      break;
    case 2: if (!W.peak) for (double n = Math.floor(a / 26); n < b / 26; n++) { double x = n * 26 + U.hash(n, 82) * 20, y = -hAt(x) + 26 + Math.pow(U.hash(n, 83), 1.6) * 190, r = 3 + Math.pow(U.hash(n, 84), 2) * 15, s = 82 + U.hash(n, 85) * 60; g.ink("rgba(16,8,4,.45)"); g.begin(); g.ellipse(x + 1, y + 2, r * 1.32, r * .92, 0); g.fill(); g.linear(x, y - r, x, y + r, U.rgb(s + 52, s + 42, s + 28), U.rgb(s * .4, s * .35, s * .28)); g.begin(); for (int j = 0; j < 9; j++) { double t = j / 9.0 * TAU, m = r * (.82 + U.hash(n * 9 + j, 86) * .3); g.line(x + Math.cos(t) * m * 1.25, y + Math.sin(t) * m * .85); } g.close(); g.fill(); }
      break;
    case 3: g.begin(); edge(g, a, b, -6, 6); g.ink("rgba(18,9,4,.5)"); g.width(16); g.stroke();
    for (double x = Math.ceil(a / 6) * 6; x < b; x += 6) { double l = U.clamp(-tr.slope(x) * 1.4, -.5, .5), y = -hAt(x), o = Math.abs(l) * (l > 0 ? .3 : .4); int c = l > 0 ? 0xffd696 : 0; g.linear(0, y, 0, y + 80, U.alpha(c, o), U.alpha(c, 0)); g.rect(x, y + 6, 6, 80); }
      break;
    default: for (int j = 0; j < 15; j++) { if (W.peak) g.ink(U.alpha(W.deep, .08)); else g.ink("rgba(20,11,6,.17)"); g.begin(); edge(g, a, b, -(56 + j * 17), 6); g.line(b, -lo); g.line(a, -lo); g.close(); g.fill(); } g.restore();
    // snow left lying on bare ground, high up
    if (W.peak) { g.ink("#f4f9ff"); for (double x = Math.ceil(a / 7) * 7; x < b - 7; x += 7) { Track.Zone z = tr.zoneAt(x); if (z != null && !z.t.equals("rock") && !z.t.equals("scree") || e.alt(hAt(x)) + (U.hash(Math.floor(x / 90), 271) - .5) * .4 < .76) continue; double X = x + 7.6; g.begin(); g.move(x, -hAt(x) - 13); g.line(X, -hAt(X) - 13); g.line(X, drift(X)); g.line(x, drift(x)); g.close(); g.fill(); } }
    g.begin(); edge(g, a, b, -5, 6); g.ink("rgba(255,226,178,.32)"); g.width(1.6); g.stroke(); for (double x = Math.ceil(a / 7) * 7; x < b; x += 7) if (U.hash(x, 91) < clear(x) * .5) tuft(g, x, -hAt(x) + 9, 4, .62, .8, 92);
  } }

  private double drift(double x) { return -hAt(x) - 3 + 3 * Math.sin(x * .05) + 3 * Math.sin(x * .131); }

  // ================= one frame
  private void tile(G g, G.Img c, double y, double w, double h, double par, double wide) { double x = -((e.camX * par) % w); if (x > 0) x -= w; for (; x < wide; x += w) g.image(c, x, y, w + 1, h); }
  private void wood(G g, double r, double x, double y) { g.radial(x - r * .1, y - r * .1, r * 1.05, U.cs("#e2b77c", "#b98548", "#6d4526", "#35210f"), new float[] {0, .75f, .86f, 1}); g.disc(x, y, r); g.ink("rgba(92,54,24,.55)"); g.width(.8); for (int i = 1; i < 5; i++) { g.begin(); g.ellipse(x + i * .3, y, r * .17 * i, r * .16 * i, i); g.stroke(); } }
  private static final G.Img[] COIN = new G.Img[2]; private static final String STAR; static { StringBuilder s = new StringBuilder(); for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5 - Math.PI / 2, r = i % 2 == 1 ? 9 : 20; s.append(i == 0 ? "M" : "L").append(40 + Math.cos(a) * r).append(' ').append(41 + Math.sin(a) * r); } STAR = s.append("Z").toString(); }
  /** A coin: 0 gold, 1 the pink one worth five. */
  public G.Img coin(int k) { if (COIN[k] != null) return COIN[k]; G.Img c = COIN[k] = top.make(80, 80); G g = c.pen(); int[] p = k == 1 ? U.cs("#ffd0de", "#ff4f7e", "#b01d4b") : U.cs("#fff6bd", "#ffc928", "#cf8500"); g.radial(31, 28, 50, p, G.even(3)); g.disc(40, 40, 39); g.ink(p[2]); g.width(3); g.begin(); g.circle(40, 40, 30); g.stroke(); g.ink(p[0]); g.svg(STAR); g.fill(); g.ink(p[2]); g.width(2); g.svg(STAR); g.stroke(); c.done(); return c; }
  /** Forget pictures held by a graphics chip that is gone. */
  public static void lost() { COIN[0] = COIN[1] = null; }
  private double surf(Track.Pool p, double x) { double i = U.clamp((x - p.a) / 9, 0, p.n - 1.001); int j = (int) i; return p.l + U.mix(p.y[j], p.y[j + 1], i - j) + 1.1 * Math.sin(x * .09 + T * 3) + .7 * Math.sin(x * .21 - T * 4.4); }
  private static final double[][] SPLAT = new double[90][]; static { for (int i = 0; i < 90; i++) SPLAT[i] = new double[] {U.hash(i, 101) * 150 - 78, 14 - 88 * Math.pow(U.hash(i, 102), 1.6), 1 + Math.pow(U.hash(i, 103), 3) * 6.5, U.hash(i, 104)}; }
  private final Bikes.Pose pose = new Bikes.Pose(), shade = new Bikes.Pose();
  private void wheel(Body w, double[] o) { org.jbox2d.common.Vec2 p = e.c.getLocalPoint(w.getPosition()); o[0] = p.x * PPM; o[1] = U.clamp(-p.y * PPM, -22, 13); o[2] = -(w.getAngle() - e.c.getAngle()); }
  private void drawBike(G g) {
    bikes.need(bike); double x = Engine.px(e.c), y = Engine.py(e.c), ang = e.c.getAngle(); wheel(e.a, pose.a); wheel(e.b, pose.b); pose.noRider = e.flyer != null; pose.dx = e.man.dx * U.PPM; pose.dy = e.man.dy * U.PPM; pose.look = U.clamp(ang * .4, -.35, .35); pose.sa = U.clamp(e.sqA, 0, .2); pose.sb = U.clamp(e.sqB, 0, .2); pose.shaft = e.shaft(); pose.ga = ang - Math.atan(tr.slope(x));
    g.save(); g.translate(x, -y); g.rotate(-ang); if (e.sk == 1) g.translate(0, Math.sin(T * 60) * .7); boolean dirty = e.dirt > .02; if (dirty) g.layer(-130, -166, 260, 260, 1, 2); bikes.paint(g, bike, pose);
    if (dirty) { g.mode(G.ATOP); for (int i = 0; i < SPLAT.length * e.dirt; i++) { double[] s = SPLAT[i]; g.ink(s[3] < .5 ? "rgba(74,48,28,.88)" : "rgba(104,72,44,.8)"); g.begin(); g.ellipse(s[0], s[1], s[2] * 1.3, s[2], s[3] * 6); g.fill(); } g.linear(0, 24, 0, -34, U.rgb(70, 45, 26, e.dirt * .62), U.rgb(70, 45, 26, 0)); g.rect(-130, -130, 260, 230); g.mode(G.OVER); g.endLayer(); } g.restore();
  }

  /** Zoom: screen units per world pixel before the camera's own zoom. dpr: dots per screen unit. */
  public void draw(G g, double w, double h, double Z, double dpr) {
    while (!made()) make(); T = e.T; double z = Z * e.camZ, X0 = w * .34, Y0 = h * (w < h ? .55 : .6), sx = e.shake > 0 ? Math.sin(T * 71) * e.shake * 14 : 0, sy = e.shake > 0 ? Math.cos(T * 83) * e.shake * 12 : 0, cx = e.camX, cy = e.camY;
    double up = W.peak ? e.alt(cy) : 0; int[] sky = W.sky; if (W.peak) { sky = new int[3]; for (int i = 0; i < 3; i++) sky[i] = U.rgb(blend(rgb(W.sky[i]), rgb(W.high[i]), up)); }
    g.linear(0, 0, 0, h * .7, sky, new float[] {0, .55f, 1}); g.rect(0, 0, w, h); if (W.stars) stars(g, w, h);
    double SX = w * .8, SY = h * .2; if (W.sun > 0) { g.alpha(W.sun); g.radial(SX, SY, Math.max(w, h) * .5, U.cs("rgba(255,252,232,1)", "rgba(255,244,206,.85)", "rgba(255,236,190,.3)", "rgba(255,236,190,0)"), new float[] {0, .07f, .3f, 1}); g.rect(0, 0, w, h); g.alpha(1); }
    if (W.clouds > 0) { g.alpha(.55 * W.clouds); for (int i = 0; i < 9; i++) { double k = 190 + U.hash(i, 111) * 190, x = U.mod(i * 271 - cx * .015 - T * 3, w + 500) - 320, y = U.hash(i, 112) * .2; g.image(art.mist, x, h * (.03 + y), k, k * .3); g.image(art.mist, x + k * .3, h * (.02 + y), k * .8, k * .26); } g.alpha(1); }
    double by = Y0 + U.clamp(cy * .05, -18, 18), u = Math.max(.72, Z); if (W.peak) heights(g, w, h, by, u, up); else { tile(g, art.far, by - 345 * u, 1500 * u, 415 * u, .03, w); tile(g, art.near, by - 285 * u, 1400 * u, 360 * u, .07, w); tile(g, art.f1, by - 170 * u + cy * .02, 1300 * u, 250 * u, .16, w); tile(g, art.f2, by - 285 * u + cy * .05, 1500 * u, 420 * u, .34, w); } if (W.sun > 0) rays(g, w, h, SX, SY);
    if (!W.peak) { g.linear(0, by - 20, 0, h, new int[] {U.alpha(W.under, 0), W.under, W.under}, new float[] {0, .35f, 1}); g.rect(0, by - 20, w, h - by + 20); }
    g.save(); g.translate(X0 + sx, Y0 + sy); g.scale(z, z); g.translate(-cx, cy); double x0 = cx - X0 / z - 30, x1 = cx + (w - X0) / z + 30, upY = -cy - Y0 / z, viewH = h / z;
    world(g, x0, x1, z, dpr); weather(g, x0, x1, upY, viewH); g.restore();
    double night = Math.max(e.api.night(), e.lvl.night); if (night > .02) night(g, w, h, night, X0 + sx + (Engine.px(e.c) - cx) * z, Y0 + sy - (Engine.py(e.c) - cy) * z, -e.c.getAngle(), z);
    // riding through the clouds
    if (W.peak) { double m = Math.exp(-Math.pow((up - .37) / .07, 2)); if (m > .02) { g.ink(U.rgb(W.fog, .22 * m)); g.rect(0, 0, w, h); g.alpha(m * .5); for (int i = 0; i < 7; i++) { double k = w * (.7 + U.hash(i, 301) * .6), x = U.mod(i * 397 - cx * .5 - T * 30, w + k) - k; g.image(art.mist, x, h * (.1 + U.hash(i, 302) * .6), k, k * .34); } g.alpha(1); } }
    // grass close to the lens, a soft dark rim, mud and drops on the glass
    g.alpha(.95); for (int i = (int) Math.floor(cx * 1.25 / 210) - 3; i < (cx * 1.25 + w / z) / 210 + 2; i++) { if (U.hash(i, 161) < .45) continue; double x = X0 + (i * 210 + U.hash(i, 162) * 120 - cx * 1.25) * z, s = (.9 + U.hash(i, 163) * .5) * z; if (x < -90 || x > w + 90) continue; G.Img c = (up > .5 ? art.rocks : art.bushes)[i % 3 < 0 ? 0 : i % 3]; g.image(c, x - c.w * s / 2, h + 14 - c.h * s * .7, c.w * s, c.h * s); } g.alpha(1);
    double R = Math.hypot(w, h) * .62, r0 = Math.min(w, h) * .35; g.radial(w / 2, h * .48, R, new int[] {U.rgb(24, 16, 8, 0), U.rgb(24, 16, 8, 0), U.rgb(24, 16, 8, .2)}, new float[] {0, (float) (r0 / R), 1}); g.rect(0, 0, w, h);
    for (Engine.Drop d : e.drops) { double x = d.x * w, y = d.y * h, a = Math.min(1, d.t); g.begin(); if (d.mud) { g.ink(U.rgb(62, 40, 22, .8 * a)); for (int i = 0; i < 11; i++) { double t = i / 11.0 * TAU, r = d.r * (.7 + U.hash(d.s + i, 181) * .5); g.line(x + Math.cos(t) * r, y + Math.sin(t) * r); } g.close(); } else { g.radial(x - d.r * .15, y - d.r * .18, d.r * 1.15, new int[] {U.rgb(255, 255, 255, .7 * a), U.rgb(214, 232, 236, .16 * a), U.rgb(80, 110, 116, .34 * a), U.rgb(80, 110, 116, 0)}, new float[] {0, .45f, .9f, 1}); g.ellipse(x, y, d.r * .85, d.r * 1.05, 0); } g.fill(); }
  }
  private void stars(G g, double w, double h) {
    for (int i = 0; i < 90; i++) { double s = 1 + U.hash(i, 233) * 1.6; g.ink(U.rgb(255, 255, 255, .3 + .7 * Math.abs(Math.sin(T * .6 + i)))); g.rect(U.mod(U.hash(i, 231) * w * 1.4 - e.camX * .01, w), U.hash(i, 232) * h * .5, s, s); }
    double R = Math.min(w, h) * .1, X = w * .76, Y = h * .2; g.radial(X - R * .25, Y - R * .25, R * 1.3, U.cs("#bff0ff", "#3f93dd", "#10305f"), G.even(3)); g.disc(X, Y, R); g.save(); g.begin(); g.circle(X, Y, R); g.clip(); g.ink("rgba(94,190,110,.85)"); double[][] land = {{-.35, -.3, .4, .26}, {.3, .15, .3, .42}, {-.3, .55, .34, .2}}; for (double[] q : land) { g.begin(); g.ellipse(X + q[0] * R, Y + q[1] * R, q[2] * R, q[3] * R, .5); g.fill(); } g.restore();
  }
  private void rays(G g, double w, double h, double SX, double SY) { double R = Math.hypot(w, h); for (int i = 0; i < 6; i++) { double a = 1.8 + i * .2, k = .03 + U.hash(i, 171) * .05; g.radial(SX, SY, R * .7, new int[] {U.rgb(255, 240, 200, .3 * W.sun), U.rgb(255, 240, 200, 0)}, G.even(2)); g.begin(); g.move(SX, SY); g.line(SX + Math.cos(a - k) * R, SY + Math.sin(a - k) * R); g.line(SX + Math.cos(a + k) * R, SY + Math.sin(a + k) * R); g.close(); g.fill(); } }
  /** A dark sheet over the picture with the headlight cut out of it. */
  private void night(G g, double w, double h, double v, double x, double y, double a, double z) {
    g.layer(0, 0, w, h, 1, .34); g.ink(U.rgb(10, 14, 48, .76 * v)); g.rect(0, 0, w, h); g.mode(G.OUT); g.radial(x, y - 20 * z, 120 * z, new int[] {U.rgb(0, 0, 0, .75), 0}, G.even(2)); g.rect(0, 0, w, h); g.save(); g.translate(x, y); g.rotate(a); double R = 560 * z; g.radial(30 * z, -34 * z, R, new int[] {U.rgb(0, 0, 0, .95), U.rgb(0, 0, 0, .6), 0}, G.even(3)); g.begin(); g.move(34 * z, -38 * z); g.line(34 * z + R, -34 * z - R * .24); g.line(34 * z + R, -34 * z + R * .3); g.close(); g.fill(); g.restore(); g.mode(G.OVER); g.endLayer();
  }

  private void world(G g, double x0, double x1, double z, double dpr) {
    double up = W.peak ? e.alt(e.camY) : 0; g.round(false); if (W.peak) g.ink(U.rgb(blend(rgb(W.under), rgb(W.deep), U.clamp(up * 1.6, 0, 1)), .7)); else g.ink(U.alpha(W.under, .6));
    if (W.peak) { for (double[] s : solid(x0, x1)) { g.begin(); g.move(s[0], e.camY + 2000); for (double x = s[0]; x < s[1]; x += 12) g.line(x, -hAt(x) - 34 - 10 * Math.sin(x * .02)); g.line(s[1], -hAt(s[1]) - 34); g.line(s[1], e.camY + 2000); g.close(); g.fill(); } } else { g.begin(); for (double x = x0; x <= x1; x += 24) g.line(x, -hAt(x) - 34 - 10 * Math.sin(x * .02)); g.line(x1, e.camY + 2000); g.line(x0, e.camY + 2000); g.close(); g.fill(); }
    for (Track.Prop p : tr.props) { if (p.x < x0 - 130 || p.x > x1 + 130) continue; double al = W.peak ? e.alt(hAt(p.x)) + (U.hash(p.x, 281) - .5) * .16 : 0; if (W.peak && U.hash(p.x, 282) < .35) continue; boolean stone = al > .56 || W.peak && U.hash(p.x, 283) < .25; G.Img c = stone ? art.rocks[p.i % 3] : p.tree ? art.trees[p.i] : art.bushes[p.i]; double m = p.s * (W.peak && p.tree && !stone ? .74 - al * .5 : 1), w = c.w * m, k = c.h * m; g.image(c, p.x - w / 2, -hAt(p.x) - 2 - k, w, k); }
    for (Track.Pool p : tr.pools) { if (p.b <= x0 || p.a >= x1) continue; g.linear(0, -p.l - 14, 0, -p.l + 60, W.lava ? U.cs("#ffe27a", "#ff8a1f", "#a3220a") : U.cs("#cfe0dd", "#7fa3a0", "#3f5a52"), new float[] {0, .35f, 1}); g.begin(); for (double x = p.a; x <= p.b; x += 9) g.line(x, -surf(p, x) - 9); for (double x = p.b; x >= p.a; x -= 14) g.line(x, -Math.min(hAt(x) - 4, p.l)); g.close(); g.fill(); }
    double q = sharp(z, dpr); for (int i = (int) Math.floor(x0 / CW); i <= x1 / CW; i++) { Chunk k = chunk(i, q); g.image(k.img, k.x, k.y, k.w, k.h); if (W.peak) for (double[] s : solid(k.x, k.x + k.w)) { g.pattern(art.cliff, 1); g.rect(s[0], k.y + k.h - 2, s[1] - s[0], 1600); g.ink(U.alpha(W.deep, .71)); g.rect(s[0], k.y + k.h - 2, s[1] - s[0], 1600); } else { g.ink("#170c07"); g.rect(k.x, k.y + k.h - 2, k.w, 1600); } }
    double low = 1e9; for (double x = x0; x < x1; x += 60) low = Math.min(low, hAt(x)); if (!W.peak) { g.ink("#150c07"); g.rect(x0, -low + 325, x1 - x0, 1400); }
    for (double[] r : e.ruts) if (r[1] > x0 && r[0] < x1) { g.begin(); edge(g, Math.max(r[0], x0), Math.min(r[1], x1), 1, 6); g.ink("rgba(56,34,18,.5)"); g.width(4); g.stroke(); }
    behind(g, x0, x1); fixed(g, x0, x1); moving(g, x0, x1); posts(g, x0, x1);
    if (mark > x0 && mark < x1) { double x = mark, y = -hAt(x); g.ink("#2a1a10"); g.rect(x - 2, y - 150, 4, 152); g.ink("#ff7a1a"); g.begin(); g.move(x + 2, y - 150); g.line(x + 62, y - 136 + Math.sin(T * 5) * 4); g.line(x + 2, y - 114); g.close(); g.fill(); g.image(coin(0), x + 10, y - 143, 20, 20); }
    if (e.lvl.trail > 0 && tr.end + 320 > x0 && tr.end + 200 < x1) cairn(g);
    if (tr.end < x1 + 200) { double y = -hAt(tr.end); for (int n = 0; n < 2; n++) { double x = tr.end + n * 150; g.ink("#33363f"); g.rect(x - 4, y - 176, 8, 180); g.ink("#8b92a3"); g.rect(x + 1, y - 176, 2, 180); } for (int i = 0; i < 15; i++) for (int j = 0; j < 3; j++) { g.ink((i + j) % 2 == 1 ? "#f4f4f0" : "#1c1e26"); g.rect(tr.end + i * 10, y - 178 + j * 11, 10, 11); } }
    for (Track.Star s : tr.stars) if (!s.got && s.x > x0 && s.x < x1) { int k = s.v == 5 ? 1 : 0; double r = k == 1 ? 19 : 15, Y = -s.y + Math.sin(T * 3 + s.x) * 3, w = Math.cos(T * 2.6 + s.x * .012), a = Math.max(.12, Math.abs(w)); g.ink(k == 1 ? "#7a1f3d" : "#9a5c00"); g.begin(); g.ellipse(s.x + 2.4 * Math.signum(w), Y, r * a, r, 0); g.fill(); g.image(coin(k), s.x - r * a, Y - r, r * 2 * a, r * 2); }
    if (!hideBike) { double x = Engine.px(e.c), y = hAt(x), f = U.clamp(1 - (Engine.py(e.c) - y - 20) / 190, 0, 1); g.ink(U.rgb(16, 9, 4, .42 * f)); g.save(); g.translate(x, -y + 1); g.rotate(-Math.atan(tr.slope(x))); g.begin(); g.ellipse(-4, 0, e.L * .85, 6, 0); g.fill(); g.restore(); }
    for (Engine.Bit p : e.parts) if (p.k == 'd' || p.k == 'i' || p.k == 's') { g.alpha(Math.min(1, p.t / p.m * 1.2) * (p.k == 'i' ? .75 : .85)); g.image(p.k == 's' ? art.wave : p.k == 'd' ? art.dust : art.mist, p.x - p.r, -p.y - p.r, p.r * 2, p.r * 2); } g.alpha(1);
    if (ghost != null && !hideBike && ghost[0] > x0 - 100 && ghost[0] < x1 + 100) { Bikes.Bike b = bikes.need(ghostBike); g.save(); g.translate(ghost[0], -ghost[1]); g.rotate(-ghost[2]); g.layer(-130, -166, 260, 260, .5, 1.5); bikes.paint(g, ghostBike, shade.at(b, -ghost[0] / b.r)); g.mode(G.ATOP); g.ink("rgba(214,240,255,.55)"); g.rect(-130, -166, 260, 260); g.mode(G.OVER); g.endLayer(); g.restore(); }
    if (!hideBike) drawBike(g); if (e.flyer != null) { g.save(); g.translate(e.flyer.x, -e.flyer.y); g.rotate(e.flyer.a); bikes.thrown(g, bike, e.flyer.t); g.restore(); } g.round(false);
    liquid(g, x0, x1); front(g, x0, x1); if (e.lvl.chase > 0 && !hideBike) chaser(g, x0, x1);
    g.round(true); for (Engine.Bit p : e.parts) { if (p.k == 'm' || p.k == 'g') { g.ink(p.k == 'g' ? p.r > 2.6 ? "#8d877c" : "#b9b2a4" : p.r > 3 ? "#4a301c" : "#5f4128"); g.begin(); g.ellipse(p.x, -p.y, p.r * 1.25, p.r * .85, Math.atan2(-p.vy, p.vx)); g.fill(); } else if (p.k == 'w') { double k = p.r > 2 ? .008 : .02; g.ink(U.rgb(226, 242, 246, .22 + .5 * p.t / p.m)); g.width(p.r); seg(g, p.x, -p.y, p.x - p.vx * k, -p.y + p.vy * k); } }
  }

  /** The flag on a heap of stones, on the summit. */
  private void cairn(G g) {
    double X = tr.end + 226, Y = -hAt(X) + 4; g.ink("#2a1a10"); g.rect(X - 2, Y - 190, 5, 170); g.ink("#ff7a1a"); g.begin(); g.move(X + 3, Y - 190); for (int i = 0; i <= 10; i++) g.line(X + 3 + i * 9, Y - 188 + Math.sin(T * 6 - i * .7) * i * .7); for (int i = 10; i >= 0; i--) g.line(X + 3 + i * 9, Y - 134 + Math.sin(T * 6 - i * .7) * i * .7); g.close(); g.fill(); shape(g, U.c("#fff6e6"), X + 22, Y - 146, X + 42, Y - 178, X + 51, Y - 164, X + 57, Y - 172, X + 72, Y - 146);
    for (int j = 0; j < 5; j++) for (int i = 0; i < 5 - j; i++) { double s = 120 + U.hash(i + j * 7, 291) * 80; for (int n = 0; n < 2; n++) { g.begin(); g.ellipse(X + (i - (4 - j) / 2.0) * 25 + U.hash(i, j + 292) * 5, Y - 7 - j * 14, 15, 9, U.hash(j, i + 293) * .5 - .25); if (n == 0) { g.ink(U.rgb(s, s * .96, s * .88)); g.fill(); } else { g.ink("rgba(30,24,20,.5)"); g.width(1.2); g.stroke(); } } }
  }
  private void fixed(G g, double x0, double x1) {
    for (Ob o : tr.obs) { if (o.own || o.dyn || o.body != null || o.x < x0 - 200 || o.x > x1 + 60) continue; double X = o.x, Y = -o.y, r = o.r, w = o.w;
      if (o.k.equals("log")) { g.ink("rgba(20,10,4,.4)"); g.begin(); g.ellipse(X, -hAt(X) + 1, r * 1.7, 4.5, 0); g.fill(); g.ink("#3c2614"); g.disc(X + 3, Y - 5, r); wood(g, r, X, Y); }
      else if (o.k.equals("rock")) { double[][] p = o.p; g.ink("rgba(20,14,8,.42)"); g.begin(); g.ellipse(X, -hAt(X) + 2, r * 1.8, 5, 0); g.fill(); g.linear(X - r, Y + r, X + r, Y - r, U.cs("#3d3a35", "#847d70", "#cfc6b2"), new float[] {0, .55f, 1}); g.begin(); for (double[] q : p) g.line(X + q[0], Y - q[1]); g.close(); g.fill(); g.ink("rgba(30,26,20,.5)"); g.width(1); g.begin(); for (double[] q : p) g.line(X + q[0], Y - q[1]); g.close(); g.stroke(); g.begin(); g.move(X + p[2][0] * .7, Y - p[2][1] * .9); g.line(X + 1, Y); g.line(X + p[5][0] * .5, Y - p[5][1] * .4); g.stroke(); g.ink("rgba(96,122,52,.6)"); g.begin(); g.ellipse(X - r * .4, Y - r * .72, r * .5, r * .15, .1); g.fill(); }
      else if (o.k.equals("pillar")) { g.linear(X - w / 2, 0, X + w / 2, 0, U.cs("#4a463f", "#8d8576", "#c4baa4"), new float[] {0, .6f, 1}); g.begin(); g.move(X - w / 2, Y); g.line(X + w / 2, Y); g.line(X + w / 2 + 3, Y + 34); g.line(X + w / 2 + 8, Y + 130); g.line(X - w / 2 - 8, Y + 130); g.line(X - w / 2 - 4, Y + 40); g.close(); g.fill(); g.ink("rgba(28,24,18,.45)"); g.width(1.4); for (int i = 1; i < 5; i++) seg(g, X - w / 2 - 2, Y + i * 24 + U.hash(o.s, i) * 8, X + w / 2 + 2, Y + i * 24 + U.hash(o.s, i + 5) * 8); g.ink(W.bare || W.snow ? U.rgb(W.trail[1]) : U.rgb(112, 138, 60, .95)); g.begin(); g.ellipse(X, Y - 2, w / 2 + 2, 5.5, 0); g.fill(); }
      else if (o.k.equals("ramp")) { double t = o.h; g.ink("#4c321c"); g.width(6); double[] f = {.45, .72, .97}; for (double q : f) seg(g, X + w * q, Y + 12, X + w * q, Y - t * q); g.width(3.5); g.ink("#6a4828"); seg(g, X + w * .45, Y, X + w * .97, Y - t * .8); seg(g, X + w * .72, Y - t * .7, X + w * .97, Y); for (int i = 0; i < 13; i++) { double a = i / 13.0, b = (i + .9) / 13, s = 120 + U.hash(i, 121) * 50; g.ink(U.rgb(s, s * .72, s * .44)); g.begin(); g.move(X + w * a, Y - t * a - 9); g.line(X + w * b, Y - t * b - 9); g.line(X + w * b, Y - t * b + 3); g.line(X + w * a, Y - t * a + 3); g.close(); g.fill(); } g.ink("rgba(255,226,170,.5)"); g.width(1.2); seg(g, X, Y - 9, X + w, Y - t - 9); } }
    for (Track.Pit p : tr.pits) for (int n = 0; n < 2; n++) { double x = n == 0 ? p.a - 12 : p.b + 12; if (x <= x0 || x >= x1) continue; double y = -hAt(x) - 4; g.ink("#5a3b20"); g.rect(x - 2, y - 30, 4, 34); g.ink("#e23b2e"); g.rect(x - 7, y - 40, 14, 14); g.ink("#ffffff"); g.rect(x - 1.2, y - 38, 2.4, 6.5); g.rect(x - 1.2, y - 30, 2.4, 2.4); }
  }
  private void plank(G g, double x, double w, double s) { g.ink(U.rgb(s * .55, s * .38, s * .22)); g.rect(x, -1, w, 7); g.ink(U.rgb(s, s * .74, s * .46)); g.rect(x, -6, w, 6); }
  private void moving(G g, double x0, double x1) {
    for (Ob o : tr.obs) { if (o.body == null || o.own) continue; double X = Engine.px(o.body), Y = Engine.py(o.body), w = o.w; if (X < x0 - 260 || X > x1 + 260 || Y < e.camY - 900) continue;
      if (o.k.equals("saw")) { g.ink("#4b311b"); g.begin(); g.move(X, -Y); g.line(X + 24, -hAt(X) + 2); g.line(X - 24, -hAt(X) + 2); g.close(); g.fill(); } g.save(); g.translate(X + (o.k.equals("plank") && o.t > 0 && o.t < .42 ? Math.sin(T * 70) * 1.4 : 0), -Y); g.rotate(-o.body.getAngle());
      if (o.k.equals("lift")) { g.ink("#23262d"); g.rect(-w / 2, -2, w, 11); g.ink("#ffd21f"); for (int i = 0; i < w / 20 - 1; i++) { double q = -w / 2 + i * 20; g.begin(); g.move(q, 9); g.line(q + 10, 9); g.line(q + 16, -2); g.line(q + 6, -2); g.close(); g.fill(); } g.ink("#8b93a2"); g.rect(-w / 2, -7, w, 5); } else { int n = Math.max(1, (int) Math.round(w / 34)); for (int i = 0; i < n; i++) plank(g, -w / 2 + i * w / n + .5, w / n - 1, 116 + U.hash(i + o.i, 131) * 56); if (o.k.equals("saw")) { g.ink("#23262d"); g.disc(0, 0, 5); } } g.restore();
      if (o.k.equals("lift")) { g.ink("rgba(30,30,36,.8)"); g.width(2); seg(g, o.x0 - 82, -o.y + 14, o.x1 + 82, -o.y + 14); } }
    for (Engine.Loose l : e.bodies) { double X = Engine.px(l.b), Y = Engine.py(l.b); if (X < x0 || X > x1) continue; g.save(); g.translate(X, -Y); g.rotate(-l.b.getAngle()); if (l.o.k.equals("tyre")) { g.ink("#22252c"); g.width(8.5); g.begin(); g.circle(0, 0, 10.7); g.stroke(); g.ink("#4b4f5a"); g.width(2); g.begin(); g.circle(0, 0, 11.5); g.stroke(); g.ink("#0d0e11"); g.dash(3, 3); g.begin(); g.circle(0, 0, 14.4); g.stroke(); g.dash(); } else { g.ink("#a87842"); g.rect(-14, -14, 28, 28); g.ink("rgba(60,34,14,.5)"); g.rect(-14, -5, 28, 1.4); g.rect(-14, 4, 28, 1.4); g.ink("#6d4722"); g.rect(-14, -14, 28, 4); g.rect(-14, 10, 28, 4); g.rect(-14, -14, 4, 28); g.rect(10, -14, 4, 28); g.width(4); seg(g, -11, 11, 11, -11); } g.restore(); }
  }
  private void posts(G g, double x0, double x1) {
    for (int i = 0; i < tr.cps.size(); i++) { double c = tr.cps.get(i), x = c + 40; if (c <= 300 || x <= x0 || c >= x1) continue; double y = -hAt(x); g.ink("#30343e"); g.rect(x - 1.5, y - 74, 3, 76); g.ink(i <= e.cpI ? "#19b36b" : "#f4f4f0"); g.begin(); g.move(x + 1.5, y - 74); g.quad(x + 16, y - 80 + Math.sin(T * 5 + x) * 3, x + 32, y - 68); g.line(x + 1.5, y - 54); g.close(); g.fill(); }
    for (Track.Bridge b : tr.bridges) { if (b.x1 < x0 || b.x0 > x1) continue; for (int n = 0; n < 2; n++) { double x = n == 0 ? b.x0 + 4 : b.x1 - 4; g.ink("#4b311b"); g.rect(x - 5, -b.y - 54, 10, 66); g.ink("#7d5833"); g.rect(x + 1, -b.y - 54, 3, 66); } int N = b.pl.size(); g.ink("#8a6b45"); g.width(2.4); g.begin(); g.move(b.x0 + 4, -b.y - 50); for (int i = 0; i < N; i++) g.line(Engine.px(b.pl.get(i)), rope(b, i, N)); g.line(b.x1 - 4, -b.y - 50); g.stroke(); g.width(1.3); for (int i = 0; i < N; i += 2) { double x = Engine.px(b.pl.get(i)); seg(g, x, -Engine.py(b.pl.get(i)), x, rope(b, i, N)); }
      for (int i = 0; i < N; i++) { double s = 112 + U.hash(i, 131) * 58; Body p = b.pl.get(i); g.save(); g.translate(Engine.px(p), -Engine.py(p)); g.rotate(-p.getAngle()); g.ink(U.rgb(s * .55, s * .38, s * .22)); g.rect(-b.w / 2 + .6, -3, b.w - 1.2, 9); g.ink(U.rgb(s, s * .74, s * .46)); g.rect(-b.w / 2 + .6, -8, b.w - 1.2, 7); g.restore(); } }
  }
  private static double rope(Track.Bridge b, int i, int n) { return -Engine.py(b.pl.get(i)) - 48 + 18 * Math.sin(Math.PI * i / (n - 1.0)); }

  /** Mud and water in front of the wheels. */
  private double mudTop(Track.Zone o, double x) { return hAt(x) - 5 + Track.fade(o, x) * (17 + 2.4 * Math.sin(x * .13) + 1.8 * Math.sin(x * .31)); }
  private void liquid(G g, double x0, double x1) {
    for (Track.Zone o : tr.zones) { if (!o.t.equals("mud") || o.b < x0 || o.a > x1) continue; double a = Math.max(o.a, x0), b = Math.min(o.b, x1);
      for (int n = 0; n < 2; n++) { g.begin(); for (double x = a; x <= b; x += 5) g.line(x, -mudTop(o, x)); for (double x = b; x >= a; x -= 6) g.line(x, -hAt(x) + 9); g.close(); if (n == 0) g.pattern(art.mud, .6); else g.ink("rgba(26,15,8,.34)"); g.fill(); }
      g.begin(); for (double x = a; x <= b; x += 5) g.line(x, -mudTop(o, x) + 1); g.ink("rgba(214,196,164,.5)"); g.width(2); g.stroke(); g.width(1.7); for (double x = Math.ceil(a / 22) * 22; x < b - 14; x += 22) { if (U.hash(x, 141) < .3 || Track.fade(o, x) < .5) continue; g.ink(U.rgb(236, 224, 200, .2 + U.hash(x, 142) * .4)); g.begin(); for (int k = 0; k <= 12; k += 4) g.line(x + k, -mudTop(o, x + k) + 2.2 + U.hash(x, 143) * 5); g.stroke(); } }
    for (Track.Pool p : tr.pools) { if (p.b <= x0 || p.a >= x1) continue; double a = Math.max(p.a, x0), b = Math.min(p.b, x1); g.linear(0, -p.l - 8, 0, -p.l + (p.deep ? 60 : 56), W.lava ? U.cs("rgba(255,214,92,.95)", "rgba(255,112,20,.95)", "rgba(140,24,8,.98)") : U.cs("rgba(196,220,216,.62)", "rgba(96,136,128,.62)", "rgba(44,62,48,.9)"), new float[] {0, .2f, 1});
      g.begin(); for (double x = a; x <= b; x += 5) g.line(x, -surf(p, x)); for (double x = b; x >= a; x -= 7) g.line(x, -Math.min(hAt(x) - 5, p.l)); g.close(); g.fill();
      g.ink("rgba(255,255,255,.75)"); g.width(1.5); g.begin(); boolean pen = false; for (double x = a; x <= b; x += 5) { boolean wet = hAt(x) < p.l + 2; if (wet && pen) g.line(x, -surf(p, x)); else if (wet) g.move(x, -surf(p, x)); pen = wet; } g.stroke();
      g.ink("rgba(255,250,226,.4)"); g.width(1.1); for (double x = Math.ceil(a / 26) * 26; x < b - 20; x += 26) { double y = 6 + U.hash(x, 151) * 20; if (hAt(x) > p.l - y - 6) continue; double k = 10 * Math.sin(T * 1.6 + x); seg(g, x + k, -p.l + y, x + k + 9 + U.hash(x, 152) * 12, -p.l + y); } }
  }
  private void chaser(G g, double x0, double x1) {
    double X = e.chX; if (X - 190 > x0) { g.ink(U.rgb(W.wave[0] * .8, W.wave[1] * .8, W.wave[2] * .8, .8)); g.rect(x0, -e.camY - 1200, X - 190 - x0, 2400); }
    for (int i = 0; i < 120; i++) { double u = 1 - i / 120.0, v = U.hash(i, 242), t = 330 + 60 * Math.sin(i * 1.7), x = X - 62 - u * 250 + v * v * 78 + Math.sin(T * 4 + i) * 9, r = 34 + U.hash(i, 243) * 46; if (x + r < x0 || x - r > x1) continue; g.alpha(.55 + .45 * u); g.image(i % 3 != 0 ? art.wave : art.waveD, x - r, -hAt(x) + 34 - v * t - r + Math.cos(T * 5 + i * 2) * 8, r * 2, r * 2); } g.alpha(1);
  }
  private void weather(G g, double x0, double x1, double up, double H) {
    double w = x1 - x0;
    if (W.rain || e.lvl.rain) { g.ink("rgba(214,232,240,.42)"); g.width(1.5); g.round(false); for (int i = 0; i < 80; i++) { double X = x0 + U.mod(i * 137.3 - T * 210 - x0, w), Y = up + (i * 91.7 + T * (820 + i % 5 * 60)) % H; seg(g, X, Y, X - 6, Y + 24); } }
    if (W.lava) for (int i = 0; i < 44; i++) { double X = x0 + U.mod(i * 137 + Math.sin(T + i) * 30 - x0, w), Y = up + H - (i * 73 + T * (46 + i % 5 * 16)) % H; g.ink(i % 3 != 0 ? "rgba(255,150,40,.85)" : "rgba(255,226,120,.95)"); g.disc(X, Y, 1.1 + i % 3 * .7); }
    if (W.snow) { g.ink("rgba(255,255,255,.85)"); for (int i = 0; i < 70; i++) g.disc(x0 + U.mod(i * 137 - T * 40 + Math.sin(T + i) * 26 - x0, w), up + (i * 73 + T * (60 + i % 5 * 18)) % H, 1 + i % 3 * .7); }
  }

  // ================= special parts
  private void behind(G g, double x0, double x1) {
    for (Ob o : tr.obs) { if (!o.own || o.right() < x0 - 340 || o.left() > x1 + 340) continue; double X = o.x, w = o.w;
      switch (o.k) {
        case "boost": g.round(true); for (int n = 0; n < 2; n++) { g.ink(n == 0 ? "#2a1a10" : "#ffd21f"); g.width(n == 0 ? 15 : 9); g.begin(); edge(g, X, X + w, 1, 7); g.stroke(); } int on = (int) Math.floor(T * 9) % 4; g.width(5); for (int i = 0; i < 4; i++) { double x = X + 12 + i * 24, y = -hAt(x) - 21; g.ink(i == on ? "#ffffff" : "#ff7a1a"); g.begin(); g.move(x - 6, y - 9); g.line(x + 4, y); g.line(x - 6, y + 9); g.stroke(); } g.round(false); break;
        case "spring": { double t = e.clock - o.at, up = t < .5 ? 16 * Math.exp(-t * 7) * Math.cos(t * 34) : 0, y = -o.y - 5 - up; g.ink("#4b5160"); g.width(4); for (int i = 0; i < 3; i++) { g.begin(); for (int j = 0; j < 5; j++) g.line(X + 14 + i * 28 + (j % 2 == 1 ? 7 : -7), -o.y + 9 - (14 + up) * j / 4); g.stroke(); } g.ink("#2a1a10"); g.round(X - 4, y - 5, w + 8, 11, 5); g.ink("#ff4f7e"); g.round(X - 1, y - 4, w + 2, 6, 3); g.width(4); for (int i = 0; i < 2; i++) { double Y = y - 22 - i * 13 - T * 26 % 13; g.ink(U.rgb(255, 255, 255, i == 1 ? .4 : .8)); g.begin(); g.move(X + w / 2 - 11, Y + 8); g.line(X + w / 2, Y); g.line(X + w / 2 + 11, Y + 8); g.stroke(); } break; }
        case "fan": { boolean b = e.blowing(o); double y = -o.y + 205; for (double x = o.a + 50; x < o.b - 10; x += 92) { g.ink("#23262d"); g.rect(x - 36, y, 72, 26); g.ink("#ffd21f"); g.rect(x - 36, y, 72, 4); g.ink("#9aa2b1"); g.begin(); g.ellipse(x, y - 5, 30 * Math.abs(Math.cos(T * (b ? 22 : 2) + x)) + 3, 4, 0); g.fill(); } if (b) { g.width(2.6); g.round(true); for (int i = 0; i < (o.b - o.a) / 26; i++) { double x = o.a + 18 + i * 26, q = (T * (1.1 + U.hash(i, 201) * .7) + U.hash(i, 202)) % 1; g.ink(U.rgb(255, 255, 255, .55 * .8 * Math.sin(q * Math.PI))); seg(g, x, y - q * 330, x + Math.sin(q * 9 + i) * 3, y - q * 330 - 34); } g.round(false); } break; }
        case "drum": g.save(); g.translate(X, -o.y); g.rotate(-o.body.getAngle()); g.radial(-5, -6, o.r * 1.15, U.cs("#d9a566", "#8d5c30", "#3a2413"), new float[] {0, .8f, 1}); g.disc(0, 0, o.r); g.ink("#ffd21f"); g.width(5); for (int i = 0; i < 6; i++) { g.begin(); g.arc(0, 0, o.r - 4, i * TAU / 6, i * TAU / 6 + .5); g.stroke(); } g.ink("#23262d"); g.disc(0, 0, 6); g.restore(); break;
        case "elev": { double x = Engine.px(o.body), y = -Engine.py(o.body); g.ink("#3b404b"); for (int k = -1; k <= 1; k += 2) g.rect(x + k * (w / 2 + 3) - 2, -o.y1 - 30, 4, o.y1 - o.y0 + 230); g.ink("rgba(30,30,36,.8)"); g.width(3); seg(g, x, y + 8, x, -o.y0 + 220); g.ink("#23262d"); g.rect(x - w / 2, y - 2, w, 11); g.ink("#5ce0c0"); for (int i = 0; i < w / 20 - 1; i++) { double q = x - w / 2 + 4 + i * 20; g.begin(); g.move(q, y + 7); g.line(q + 6, y); g.line(q + 12, y + 7); g.close(); g.fill(); } g.ink("#8b93a2"); g.rect(x - w / 2, y - 7, w, 5); break; }
        default: } }
  }
  private void front(G g, double x0, double x1) {
    for (Ob o : tr.obs) { if (!o.own || o.right() < x0 - 340 || o.left() > x1 + 340) continue;
      switch (o.k) {
        case "hammer": { double a = o.body.getAngle(), X = o.x + Math.sin(a) * o.l, Y = -o.y + Math.cos(a) * o.l; g.ink("#4b311b"); g.rect(o.x - 74, -o.y - 12, 148, 13); g.ink("#7d5833"); g.rect(o.x - 74, -o.y - 12, 148, 4); g.ink(U.alpha(U.c("#4b311b"), .55)); g.width(9); for (int k = -1; k <= 1; k += 2) seg(g, o.x + k * 62, -o.y, o.x + k * 74, -hAt(o.x + k * 74) + 4); g.ink("#23262d"); g.width(4); g.dash(7, 4); seg(g, o.x, -o.y, X, Y); g.dash(); g.save(); g.translate(X, Y); g.rotate(-a); g.ink("#1a1c22"); for (int i = 0; i < 10; i++) { g.rotate(TAU / 10); g.begin(); g.move(-6, -22); g.line(0, -32); g.line(6, -22); g.close(); g.fill(); } g.radial(-5, -6, 29, U.cs("#aeb6c4", "#4b5160", "#1a1c22"), new float[] {0, .6f, 1}); g.disc(0, 0, 24); g.restore(); break; }
        case "roof": if (o.rock) { arch(g, o); break; } { double y = -o.y, w = o.x1 - o.x0; g.linear(0, y - 74, 0, y, U.rgb(W.soil[1]), U.rgb(W.soil[0])); g.begin(); g.move(o.x0, y); for (double x = o.x0; x <= o.x1; x += 26) g.line(x, y - 62 - U.hash(x, 211) * 26); g.line(o.x1, y); g.close(); g.fill(); g.ink("rgba(20,11,6,.5)"); g.rect(o.x0, y - 7, w, 7); for (double x = o.x0 + 8; x < o.x1; x += 128) { double k = -y - hAt(x) + 3; g.ink("#4b311b"); g.rect(x - 5, y, 10, k); g.ink("#7d5833"); g.rect(x + 1, y, 3, k); } g.ink("#5a3b20"); g.rect(o.x0 - 4, y - 5, w + 8, 9); g.ink("#9a6b3b"); g.rect(o.x0 - 4, y - 5, w + 8, 3); break; }
        case "wind": g.width(2.2); g.round(true); for (int i = 0; i < 16; i++) { double L = o.b - o.a, x = o.a + L - (T * (330 + U.hash(i, 221) * 260) + U.hash(i, 222) * L) % L, y = -hAt(x) - 26 - U.hash(i, 223) * 190, l = 50 + U.hash(i, 224) * 60; g.ink(U.rgb(255, 255, 255, .6 * U.clamp(Math.min(x - o.a, o.b - x) / 90, 0, 1))); g.begin(); g.move(x, y); g.quad(x + l * .5, y - 7 * Math.sin(T * 3 + i), x + l, y); g.stroke(); } g.round(false); break;
        default: } }
  }

  private int tone(double t) { return U.rgb(U.mix3(W.soil[0], W.soil[1], t)); }
  /** A low arch of rock over the road. */
  private void arch(G g, Ob o) {
    double y = -o.y, X = (o.x0 + o.x1) / 2, w = (o.x1 - o.x0) / 2; g.alpha(.8); for (int k = -1; k <= 1; k += 2) { double ex = X + k * (w + 26), yy = -hAt(ex) + 6; shape(g, tone(k < 0 ? .3 : .75), X + k * (w - 16), y, X + k * (w + 4), y + 34, X + k * (w + 9), yy, X + k * (w + 60), yy + 4, X + k * (w + 44), y + 10, X + k * (w + 20), y - 52); } g.alpha(1);
    g.linear(0, y - 90, 0, y, tone(1), tone(.25)); g.begin(); double[] p = {X - w - 24, y + 4, X - w - 34, y - 34, X - w * .5, y - 74, X + 8, y - 92, X + w * .6, y - 70, X + w + 36, y - 40, X + w + 22, y + 4, X + w * .4, y, X - w * .4, y}; for (int i = 0; i < p.length; i += 2) g.line(p[i], p[i + 1]); g.close(); g.fill();
    shape(g, U.c("rgba(12,8,10,.32)"), X - w - 24, y + 4, X - w * .5, y - 26, X + 14, y - 14, X + w * .7, y - 30, X + w + 22, y + 4, X + w * .4, y, X - w * .4, y); g.ink("rgba(255,250,236,.4)"); g.width(2); g.begin(); for (int i = 2; i < 10; i += 2) g.line(p[i], p[i + 1]); g.stroke();
  }

  /** A still of this moment, framed on the bike, w x h screen units at k dots each. */
  public G.Img photo(int w, int h, double k) {
    G.Img c = top.make((int) (w * k), (int) (h * k)); G g = c.pen(); g.scale(k, k); double ox = e.camX, oy = e.camY, oz = e.camZ, os = e.shake, Z = h / 330.0; e.shake = 0; e.camX = Engine.px(e.c) - w * .14 / Z; e.camY = Engine.py(e.c) - 6; e.camZ = 1; try { draw(g, w, h, Z, k); } finally { e.camX = ox; e.camY = oy; e.camZ = oz; e.shake = os; } c.done(); return c;
  }
}
