package mudbeast.gdx;

import com.badlogic.gdx.graphics.GL20;
import java.util.ArrayList;
import mudbeast.Arabic;
import mudbeast.G;

/** The game's drawing surface on OpenGL ES, through libGDX. Paths become triangles; anything not simple is cut out with the stencil. */
public final class GlCanvas extends G {
  private final Gl c; private Gl.Target target; private final Img owner;
  // x' = a x + c y + e, y' = b x + d y + f
  private double ma = 1, mb, mc, md = 1, me, mf; private final ArrayList<double[]> saved = new ArrayList<double[]>(); private boolean clipped; private double[] box;
  private int kind = Gl.SOLID, colour = -1, tex; private float row; private double g0, g1, g2, g3, g4, g5; // point -> place in the gradient or picture
  private double alpha = 1, width = 1; private boolean round, odd; private double[] dash = {};

  GlCanvas(Gl c, Gl.Target t, Img owner) { this.c = c; target = t; this.owner = owner; }

  // ---- pictures
  private final class Pic extends Img {
    int tex; GlCanvas pen; boolean repeat;
    Pic(int w, int h) { this.w = w; this.h = h; repeat = w == h && (w & w - 1) == 0; tex = c.texture(w, h, repeat, null); }
    @Override public void pixels(int[] argb) { c.drop(tex); tex = c.texture(w, h, repeat, argb); filled = true; } private boolean filled;
    @Override public G pen() { if (pen == null) { int up = Math.max(w, h) > 1024 ? 1 : 2; pen = new GlCanvas(c, c.take(w * up, h * up), this); pen.scale(up, up); if (filled) { pen.image(this, 0, 0, w, h); } } return pen; }
    @Override public void done() { if (pen != null) { Gl.Target from = pen.target; Gl.Target to = c.take(w, h); GlCanvas q = new GlCanvas(c, to, null); q.quad(from.tex, 0, 0, w, h, 0, 0, 1, 1); c.flush(); c.gl.glActiveTexture(GL20.GL_TEXTURE0); c.gl.glBindTexture(GL20.GL_TEXTURE_2D, tex); c.gl.glCopyTexImage2D(GL20.GL_TEXTURE_2D, 0, GL20.GL_RGBA, 0, 0, w, h, 0); c.give(to); c.give(from); pen = null; } c.smaller(tex, w, h, repeat); }
    @Override public void free() { if (pen != null) { c.give(pen.target); pen = null; } c.drop(tex); }
  }
  @Override public Img make(int w, int h) { return new Pic(Math.max(1, w), Math.max(1, h)); }

  // ---- place
  @Override public void save() { saved.add(new double[] {ma, mb, mc, md, me, mf, clipped ? 1 : 0}); }
  @Override public void restore() { double[] s = saved.remove(saved.size() - 1); if (clipped && s[6] == 0) { on(); c.flush(); c.gl.glStencilMask(255); c.gl.glClear(GL20.GL_STENCIL_BUFFER_BIT); clipped = false; test(); } ma = s[0]; mb = s[1]; mc = s[2]; md = s[3]; me = s[4]; mf = s[5]; }
  @Override public void translate(double x, double y) { me += ma * x + mc * y; mf += mb * x + md * y; }
  @Override public void rotate(double t) { double k = Math.cos(t), s = Math.sin(t), a = ma, b = mb; ma = a * k + mc * s; mb = b * k + md * s; mc = mc * k - a * s; md = md * k - b * s; }
  @Override public void scale(double x, double y) { ma *= x; mb *= x; mc *= y; md *= y; }
  private double X(double x, double y) { return ma * x + mc * y + me; } private double Y(double x, double y) { return mb * x + md * y + mf; }
  private double size() { return Math.sqrt(Math.abs(ma * md - mb * mc)); }

  // ---- path, kept in dots
  private double[] p = new double[4096]; private int n; private int[] start = new int[64]; private boolean[] shut = new boolean[64]; private int subs; private double lx, ly;
  @Override public void begin() { n = 0; subs = 0; }
  private void point(double x, double y) { if (n + 2 > p.length) p = java.util.Arrays.copyOf(p, n * 2); p[n++] = X(x, y); p[n++] = Y(x, y); lx = x; ly = y; }
  @Override public void move(double x, double y) { if (subs == start.length) { start = java.util.Arrays.copyOf(start, subs * 2); shut = java.util.Arrays.copyOf(shut, subs * 2); } if (subs > 0 && start[subs - 1] == n - 2) { subs--; n -= 2; } start[subs] = n; shut[subs++] = false; point(x, y); }
  @Override public void line(double x, double y) { if (subs == 0) move(x, y); else { if (shut[subs - 1]) { double a = lx, b = ly; move(a, b); } point(x, y); } }
  private int steps(double len) { return (int) Math.max(4, Math.min(40, Math.sqrt(len * size()) * 1.1)); }
  @Override public void quad(double a, double b, double x, double y) { double x0 = lx, y0 = ly; int m = steps(Math.hypot(a - x0, b - y0) + Math.hypot(x - a, y - b)); for (int i = 1; i <= m; i++) { double t = i / (double) m, u = 1 - t; point(u * u * x0 + 2 * u * t * a + t * t * x, u * u * y0 + 2 * u * t * b + t * t * y); } }
  @Override public void cubic(double a, double b, double e, double f, double x, double y) { double x0 = lx, y0 = ly; int m = steps(Math.hypot(a - x0, b - y0) + Math.hypot(e - a, f - b) + Math.hypot(x - e, y - f)); for (int i = 1; i <= m; i++) { double t = i / (double) m, u = 1 - t; point(u * u * u * x0 + 3 * u * u * t * a + 3 * u * t * t * e + t * t * t * x, u * u * u * y0 + 3 * u * u * t * b + 3 * u * t * t * f + t * t * t * y); } }
  @Override public void close() { if (subs > 0) { shut[subs - 1] = true; lx = 0; ly = 0; int s = start[subs - 1]; double q = ma * md - mb * mc, x = p[s] - me, y = p[s + 1] - mf; if (q != 0) { lx = (md * x - mc * y) / q; ly = (ma * y - mb * x) / q; } } }
  @Override public void ellipse(double x, double y, double rx, double ry, double rot) { int m = (int) Math.max(10, Math.min(72, 6 + Math.sqrt(Math.max(rx, ry) * size()) * 4.5)); double k = Math.cos(rot), s = Math.sin(rot); for (int i = 0; i < m; i++) { double t = i * 2 * Math.PI / m, a = Math.cos(t) * rx, b = Math.sin(t) * ry; if (i == 0) move(x + a * k - b * s, y + a * s + b * k); else point(x + a * k - b * s, y + a * s + b * k); } shut[subs - 1] = true; }
  @Override public void arc(double x, double y, double r, double a0, double a1) { int m = (int) Math.max(4, Math.min(72, Math.abs(a1 - a0) * (2 + Math.sqrt(r * size())))); for (int i = 0; i <= m; i++) { double t = a0 + (a1 - a0) * i / m; line(x + Math.cos(t) * r, y + Math.sin(t) * r); } }
  @Override public void evenOdd() { odd = true; }

  // ---- ink
  @Override public void ink(int argb) { kind = Gl.SOLID; colour = argb; }
  /** Remembers how a dot on the screen maps to (u, v), given the map from local units. */
  private void map(double a, double b, double cc, double d, double e, double f) { double q = ma * md - mb * mc; if (q == 0) q = 1e-9; double ia = md / q, ib = -mb / q, ic = -mc / q, id = ma / q, ie = -(ia * me + ic * mf), jf = -(ib * me + id * mf); g0 = a * ia + b * ib; g1 = a * ic + b * id; g2 = a * ie + b * jf + cc; g3 = d * ia + e * ib; g4 = d * ic + e * id; g5 = d * ie + e * jf + f; }
  @Override public void linear(double x0, double y0, double x1, double y1, int[] cols, float[] at) { row = c.ramp(cols, at); kind = Gl.LINEAR; double dx = x1 - x0, dy = y1 - y0, l = Math.max(1e-9, dx * dx + dy * dy); map(dx / l, dy / l, -(x0 * dx + y0 * dy) / l, 0, 0, 0); }
  @Override public void radial(double cx, double cy, double r, int[] cols, float[] at) { row = c.ramp(cols, at); kind = Gl.RADIAL; map(1 / r, 0, -cx / r, 0, 1 / r, -cy / r); }
  @Override public void pattern(Img i, double s) { kind = Gl.IMAGE; tex = ((Pic) i).tex; map(1 / (i.w * s), 0, 0, 0, 1 / (i.h * s), 0); }
  @Override public void alpha(double a) { alpha = a; } @Override public void width(double w) { width = w; } @Override public void round(boolean r) { round = r; } @Override public void dash(double... d) { dash = d; }
  private static float pack(int argb, double alpha) { double a = (argb >>> 24) * alpha; int A = (int) (a + .5), R = (int) ((argb >> 16 & 255) * a / 255 + .5), G = (int) ((argb >> 8 & 255) * a / 255 + .5), B = (int) ((argb & 255) * a / 255 + .5); return Float.intBitsToFloat(A << 24 | B << 16 | G << 8 | R); }
  private float col; private void ready() { on(); col = pack(kind == Gl.SOLID ? colour : -1, alpha); if (kind == Gl.IMAGE) c.pic(tex); }
  private void put(double x, double y) { if (kind == Gl.SOLID) c.put(x, y, col, 0, 0, 0, 0); else c.put(x, y, col, g0 * x + g1 * y + g2, g3 * x + g4 * y + g5, kind, row); }

  // ---- state on the chip
  private void on() { if (last != this) { if (last != null) c.flush(); last = this; c.use(target); test(); scissor(); } else c.use(target); }
  private static GlCanvas last; static void forget() { last = null; }
  private void test() { if (clipped) { c.gl.glEnable(GL20.GL_STENCIL_TEST); c.gl.glStencilFunc(GL20.GL_EQUAL, 128, 128); c.gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_KEEP); } else c.gl.glDisable(GL20.GL_STENCIL_TEST); }
  private void scissor() { if (box == null) { c.gl.glDisable(GL20.GL_SCISSOR_TEST); return; } c.gl.glEnable(GL20.GL_SCISSOR_TEST); int y = (int) (target.screen ? target.h - box[1] - box[3] : box[1]); c.gl.glScissor((int) box[0], y, (int) box[2], (int) box[3]); }
  @Override public void window(double x, double y, double w, double h) { on(); c.flush(); double a = X(x, y), b = Y(x, y); box = new double[] {Math.max(0, a), Math.max(0, b), Math.max(0, X(x + w, y + h) - Math.max(0, a)), Math.max(0, Y(x + w, y + h) - Math.max(0, b))}; scissor(); }
  @Override public void endWindow() { on(); c.flush(); box = null; scissor(); }

  private double bx0, by0, bx1, by1; private void bounds(double grow) { bx0 = by0 = 1e12; bx1 = by1 = -1e12; for (int i = 0; i < n; i += 2) { bx0 = Math.min(bx0, p[i]); bx1 = Math.max(bx1, p[i]); by0 = Math.min(by0, p[i + 1]); by1 = Math.max(by1, p[i + 1]); } bx0 -= grow; by0 -= grow; bx1 += grow; by1 += grow; }
  private void cover() { c.room(6); put(bx0, by0); put(bx1, by0); put(bx1, by1); put(bx0, by0); put(bx1, by1); put(bx0, by1); }
  private boolean convex() { if (subs != 1) return false; int e = n; if (e < 6) return true; int sign = 0; double turn = 0, ax = p[0] - p[e - 2], ay = p[1] - p[e - 1]; for (int i = 0; i < e; i += 2) { int j = (i + 2) % e; double bx = p[j] - p[i], by = p[j + 1] - p[i + 1]; if (bx * bx + by * by < 1e-9) continue; double k = ax * by - ay * bx; if (Math.abs(k) > 1e-7) { int s = k > 0 ? 1 : -1; if (sign == 0) sign = s; else if (s != sign) return false; } turn += Math.atan2(k, ax * bx + ay * by); ax = bx; ay = by; } return Math.abs(turn) < 6.6; }
  /** Marks what the path covers in the low bits of the stencil. */
  private void mark() {
    c.flush(); GL20 gl = c.gl; gl.glEnable(GL20.GL_STENCIL_TEST); gl.glColorMask(false, false, false, false); gl.glStencilMask(127); if (clipped) gl.glStencilFunc(GL20.GL_EQUAL, 128, 128); else gl.glStencilFunc(GL20.GL_ALWAYS, 0, 255);
    if (odd) gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_INVERT); else { gl.glStencilOpSeparate(GL20.GL_FRONT, GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_INCR_WRAP); gl.glStencilOpSeparate(GL20.GL_BACK, GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_DECR_WRAP); }
    for (int s = 0; s < subs; s++) { int a = start[s], e = s + 1 < subs ? start[s + 1] : n; for (int i = a + 2; i + 2 < e; i += 2) { c.room(3); c.put(p[a], p[a + 1], 0, 0, 0, 0, 0); c.put(p[i], p[i + 1], 0, 0, 0, 0, 0); c.put(p[i + 2], p[i + 3], 0, 0, 0, 0, 0); } }
    c.flush(); gl.glColorMask(true, true, true, true); odd = false;
  }
  @Override public void fill() {
    if (n < 6) return; bounds(1); if (bx1 < 0 || by1 < 0 || bx0 > target.w || by0 > target.h) { odd = false; return; } ready();
    if (convex()) { odd = false; for (int i = 2; i + 2 < n; i += 2) { c.room(3); put(p[0], p[1]); put(p[i], p[i + 1]); put(p[i + 2], p[i + 3]); } return; }
    mark(); c.gl.glStencilFunc(GL20.GL_NOTEQUAL, 0, 127); c.gl.glStencilOp(GL20.GL_ZERO, GL20.GL_ZERO, GL20.GL_ZERO); cover(); c.flush(); c.gl.glStencilMask(255); test();
  }
  @Override public void clip() { if (clipped) throw new IllegalStateException("a cut-out inside a cut-out"); on(); bounds(1); kind = Gl.SOLID; mark(); GL20 gl = c.gl; gl.glColorMask(false, false, false, false); gl.glStencilMask(255); gl.glStencilFunc(GL20.GL_NOTEQUAL, 128, 127); gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_REPLACE); cover(); c.flush(); gl.glColorMask(true, true, true, true); clipped = true; test(); }

  // ---- lines
  private boolean sharp;
  private void tri(double a, double b, double d, double e, double f, double g) { c.room(3); put(a, b); put(d, e); put(f, g); }
  private void dot(double x, double y, double r, double a0, double a1) { int m = (int) Math.max(3, Math.min(20, Math.abs(a1 - a0) * (1 + Math.sqrt(r) * .9))); for (int i = 0; i < m; i++) { double s = a0 + (a1 - a0) * i / m, t = a0 + (a1 - a0) * (i + 1) / m; tri(x, y, x + Math.cos(s) * r, y + Math.sin(s) * r, x + Math.cos(t) * r, y + Math.sin(t) * r); } }
  private double[] q = new double[4096];
  /** One run of points as a thick line; the edges meet at gentle bends and get a round corner at sharp ones. */
  private void run(double[] s, int from, int to, boolean closed, double r) {
    int m = 0; if (q.length < to - from + 4) q = new double[(to - from) * 2]; for (int i = from; i < to; i += 2) if (m == 0 || Math.abs(s[i] - q[m - 2]) + Math.abs(s[i + 1] - q[m - 1]) > .02) { q[m++] = s[i]; q[m++] = s[i + 1]; } if (closed && m > 4 && Math.abs(q[0] - q[m - 2]) + Math.abs(q[1] - q[m - 1]) < .02) m -= 2;
    if (m < 4) { if (m == 2 && round) dot(q[0], q[1], r, 0, Math.PI * 2); return; } int k = m / 2, segs = closed ? k : k - 1; double pxl = 0, pyl = 0, pxr = 0, pyr = 0;
    double fdx = 0, fdy = 0; // direction of the first piece
    for (int i = 0; i < segs; i++) {
      int a = i * 2, b = (i + 1) % k * 2; double dx = q[b] - q[a], dy = q[b + 1] - q[a + 1], l = Math.hypot(dx, dy); dx /= l; dy /= l; double nx = -dy * r, ny = dx * r; if (i == 0) { fdx = dx; fdy = dy; }
      if (i == 0) { double x = q[a], y = q[a + 1]; if (closed) { double ex = q[0] - q[m - 2], ey = q[1] - q[m - 1], el = Math.hypot(ex, ey); double[] j = join(ex / el, ey / el, dx, dy, r); if (j != null) { pxl = x + j[0]; pyl = y + j[1]; pxr = x - j[0]; pyr = y - j[1]; } else { pxl = x + nx; pyl = y + ny; pxr = x - nx; pyr = y - ny; } } else { pxl = x + nx; pyl = y + ny; pxr = x - nx; pyr = y - ny; if (round && r > .7) dot(x, y, r, Math.atan2(ny, nx), Math.atan2(ny, nx) + Math.PI); } }
      double x = q[b], y = q[b + 1]; boolean lastOne = i == segs - 1; double ex = 0, ey = 0; if (!lastOne || closed) { int d = lastOne ? 2 : (i + 2) % k * 2; ex = q[d] - x; ey = q[d + 1] - y; double el = Math.hypot(ex, ey); ex /= el; ey /= el; }
      double[] j = lastOne && !closed ? null : join(dx, dy, ex, ey, r); double lxx, lyy, rxx, ryy; if (j != null) { lxx = x + j[0]; lyy = y + j[1]; rxx = x - j[0]; ryy = y - j[1]; } else { lxx = x + nx; lyy = y + ny; rxx = x - nx; ryy = y - ny; }
      tri(pxl, pyl, pxr, pyr, lxx, lyy); tri(pxr, pyr, rxx, ryy, lxx, lyy);
      if (lastOne && !closed) { if (round && r > .7) dot(x, y, r, Math.atan2(-ny, -nx), Math.atan2(-ny, -nx) + Math.PI); }
      else if (j == null) { sharp = true; double a0 = Math.atan2(ny, nx), t = Math.atan2(dx * ey - dy * ex, dx * ex + dy * ey); if (t > 0) a0 += Math.PI; dot(x, y, r, a0, a0 + t); pxl = x - ey * r; pyl = y + ex * r; pxr = x + ey * r; pyr = y - ex * r; } else { pxl = lxx; pyl = lyy; pxr = rxx; pyr = ryy; } }
  }
  private final double[] jt = new double[2];
  private double[] join(double dx, double dy, double ex, double ey, double r) { double k = dx * ex + dy * ey; if (k < .8) return null; double sx = -(dy + ey), sy = dx + ex, l = 1 + k; jt[0] = sx / l * r; jt[1] = sy / l * r; return jt; }
  private boolean bends() { for (int s = 0; s < subs; s++) { int e = s + 1 < subs ? start[s + 1] : n; for (int i = start[s] + 2; i + 2 < e; i += 2) { double ax = p[i] - p[i - 2], ay = p[i + 1] - p[i - 1], bx = p[i + 2] - p[i], by = p[i + 3] - p[i + 1], k = ax * bx + ay * by, l = Math.sqrt((ax * ax + ay * ay) * (bx * bx + by * by)); if (k < .8 * l) return true; } } return false; }
  @Override public void stroke() {
    if (n < 2) return; double w = width * size(), r = w / 2; bounds(r + 1); if (bx1 < 0 || by1 < 0 || bx0 > target.w || by0 > target.h) return; double keep = alpha; if (w < 1) { alpha *= Math.max(.15, w); r = .5; } ready(); alpha = keep;
    boolean thin = (kind == Gl.SOLID ? colour >>> 24 : 255) * alpha < 250 && dash.length == 0 && w > 1.5 && (round && n > 4 || bends()); // a see-through line must not darken itself where it overlaps
    if (thin) { c.flush(); GL20 gl = c.gl; gl.glEnable(GL20.GL_STENCIL_TEST); gl.glStencilMask(127); gl.glStencilFunc(GL20.GL_EQUAL, clipped ? 128 : 0, 255); gl.glStencilOp(GL20.GL_KEEP, GL20.GL_KEEP, GL20.GL_INCR); }
    for (int s = 0; s < subs; s++) { int e = s + 1 < subs ? start[s + 1] : n; if (dash.length == 0) run(p, start[s], e, shut[s], r); else dashed(start[s], e, shut[s], r); }
    if (thin) { c.flush(); GL20 gl = c.gl; gl.glColorMask(false, false, false, false); gl.glStencilFunc(GL20.GL_ALWAYS, 0, 255); gl.glStencilOp(GL20.GL_ZERO, GL20.GL_ZERO, GL20.GL_ZERO); cover(); c.flush(); gl.glColorMask(true, true, true, true); gl.glStencilMask(255); test(); }
  }
  private void dashed(int from, int to, boolean closed, double r) {
    boolean cap = round; round = false; double k = size(), left = dash[0] * k; int d = 0; ArrayList<Double> run = new ArrayList<Double>(); double x = p[from], y = p[from + 1]; run.add(x); run.add(y);
    for (int i = from + 2; i < to + (closed ? 2 : 0); i += 2) { int j = i < to ? i : from; double X = p[j], Y = p[j + 1], l = Math.hypot(X - x, Y - y); while (l > left) { x += (X - x) / l * left; y += (Y - y) / l * left; l -= left; if (d % 2 == 0) { run.add(x); run.add(y); emit(run, r); } run.clear(); run.add(x); run.add(y); d++; left = dash[d % dash.length] * k; } left -= l; x = X; y = Y; run.add(x); run.add(y); }
    if (d % 2 == 0) emit(run, r); round = cap;
  }
  private void emit(ArrayList<Double> run, double r) { double[] s = new double[run.size()]; for (int i = 0; i < s.length; i++) s[i] = run.get(i); run(s, 0, s.length, false, r); }

  // ---- boxes and pictures
  @Override public void rect(double x, double y, double w, double h) { ready(); double a = X(x, y), b = Y(x, y), d = X(x + w, y), e = Y(x + w, y), f = X(x + w, y + h), g = Y(x + w, y + h), i = X(x, y + h), j = Y(x, y + h); c.room(6); put(a, b); put(d, e); put(f, g); put(a, b); put(f, g); put(i, j); }
  private void quad(int t, double x, double y, double w, double h, double u0, double v0, double u1, double v1) {
    on(); double a = X(x, y), b = Y(x, y), d = X(x + w, y), e = Y(x + w, y), f = X(x + w, y + h), g = Y(x + w, y + h), i = X(x, y + h), j = Y(x, y + h); if (Math.max(Math.max(a, d), Math.max(f, i)) < 0 || Math.min(Math.min(a, d), Math.min(f, i)) > target.w || Math.max(Math.max(b, e), Math.max(g, j)) < 0 || Math.min(Math.min(b, e), Math.min(g, j)) > target.h) return;
    c.pic(t); c.room(6); float k = pack(-1, alpha); c.put(a, b, k, u0, v0, 1, 0); c.put(d, e, k, u1, v0, 1, 0); c.put(f, g, k, u1, v1, 1, 0); c.put(a, b, k, u0, v0, 1, 0); c.put(f, g, k, u1, v1, 1, 0); c.put(i, j, k, u0, v1, 1, 0); }
  @Override public void image(Img i, double x, double y, double w, double h) { quad(((Pic) i).tex, x, y, w, h, 0, 0, 1, 1); }

  // ---- layers
  private static final class Layer { Gl.Target t; double[] m; boolean clipped; double[] box; double x, y, w, h, alpha, uw, uh; } private final ArrayList<Layer> layers = new ArrayList<Layer>();
  @Override public void layer(double x, double y, double w, double h, double a, double res) {
    on(); c.flush(); Layer l = new Layer(); l.t = target; l.m = new double[] {ma, mb, mc, md, me, mf}; l.clipped = clipped; l.box = box; l.x = x; l.y = y; l.w = w; l.h = h; l.alpha = a; double s = Math.min(size() * res, 2048 / Math.max(w, h)); int W = (int) Math.ceil(w * s), H = (int) Math.ceil(h * s), tw = W + 63 & ~63, th = H + 63 & ~63; l.uw = w * s / tw; l.uh = h * s / th; target = c.take(tw, th); clipped = false; box = null; ma = md = s; mb = mc = 0; me = -x * s; mf = -y * s; layers.add(l); last = null; on(); }
  @Override public void endLayer() { on(); c.flush(); Layer l = layers.remove(layers.size() - 1); Gl.Target t = target; target = l.t; ma = l.m[0]; mb = l.m[1]; mc = l.m[2]; md = l.m[3]; me = l.m[4]; mf = l.m[5]; clipped = l.clipped; box = l.box; last = null; double k = alpha; alpha = l.alpha; quad(t.tex, l.x, l.y, l.w, l.h, 0, 0, l.uw, l.uh); c.flush(); alpha = k; c.give(t); }
  @Override public void mode(int m) { on(); c.flush(); if (m == OVER) c.gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA); else if (m == ATOP) c.gl.glBlendFunc(GL20.GL_DST_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA); else c.gl.glBlendFunc(GL20.GL_ZERO, GL20.GL_ONE_MINUS_SRC_ALPHA); }

  // ---- letters
  @Override public double measure(String s, double size, int font) { return length(Arabic.visual(s), c.fonts[font]) * size; }
  private static float[] page(Gl.Font f, char ch) { float[] q = f.at[ch >> 8]; return q; }
  private static double length(String s, Gl.Font f) { double w = 0; for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); if (mark(ch)) continue; float[] q = page(f, ch); if (q != null) w += q[(ch & 255) * 7 + 6]; } return w; }
  private static boolean mark(char c) { return c >= 0x64B && c <= 0x652; }
  @Override public void text(String s, double x, double y, double size, int font, int align) {
    s = Arabic.visual(s); Gl.Font f = c.fonts[font]; double w = length(s, f) * size; x -= align == 0 ? w / 2 : align > 0 ? w : 0; y += f.cap * size / 2; on(); c.pic(f.tex); float col = pack(colour, alpha); float soft = (float) Math.min(.5, .5 / Math.max(.6, size * size() / f.em * f.pad) * .75); double px = x, pw = 0, tall = y, edge = f.pad / f.em * size;
    for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); float[] q = page(f, ch); if (q == null) continue; int k = (ch & 255) * 7; double adv = q[k + 6] * size, gw = q[k + 2] / f.em * size, gh = q[k + 3] / f.em * size, gx = x + q[k + 4] * size, gy = y + q[k + 5] * size; if (mark(ch)) { gx = px + pw / 2 - gw / 2; gy = tall + edge * 2 - gh - size * .02; /* close above its letter, as a browser puts it; the font alone would leave it above the tallest */ adv = 0; } else { px = x; pw = adv; tall = gy; }
      if (gw > 0) { double u0 = q[k] / f.w, v0 = q[k + 1] / f.h, u1 = u0 + q[k + 2] / f.w, v1 = v0 + q[k + 3] / f.h; c.room(6); at(gx, gy, u0, v0, col, soft); at(gx + gw, gy, u1, v0, col, soft); at(gx + gw, gy + gh, u1, v1, col, soft); at(gx, gy, u0, v0, col, soft); at(gx + gw, gy + gh, u1, v1, col, soft); at(gx, gy + gh, u0, v1, col, soft); } x += adv; }
  }
  private void at(double x, double y, double u, double v, float col, float soft) { c.put(X(x, y), Y(x, y), col, u, v, Gl.LETTER, soft); }
}
