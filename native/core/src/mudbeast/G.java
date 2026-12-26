package mudbeast;

import java.util.HashMap;

/** A drawing surface in the style of the web canvas. Each platform supplies one; the game never sees anything else. */
public abstract class G {
  /** A picture held by the platform. */
  public abstract static class Img { public int w, h; /** Draw into it. */ public abstract G pen(); public abstract void pixels(int[] argb); /** Done drawing: the platform may move it to the graphics chip. */ public void done() {} public void free() {} }

  public abstract Img make(int w, int h);

  public abstract void save();
  public abstract void restore();
  public abstract void translate(double x, double y);
  public abstract void rotate(double a);
  public abstract void scale(double x, double y);

  // ---- path
  public abstract void begin();
  public abstract void move(double x, double y);
  /** Starts the path if nothing was drawn yet, as on the web. */
  public abstract void line(double x, double y);
  public abstract void quad(double a, double b, double x, double y);
  public abstract void cubic(double a, double b, double c, double d, double x, double y);
  public abstract void close();
  public abstract void ellipse(double x, double y, double rx, double ry, double rot);
  /** Part of a circle, for strokes. */
  public abstract void arc(double x, double y, double r, double a0, double a1);
  public void circle(double x, double y, double r) { ellipse(x, y, r, r, 0); }
  public void rrect(double x, double y, double w, double h, double r) {
    r = Math.min(r, Math.min(w, h) / 2); double k = r * .4477;
    move(x + r, y); line(x + w - r, y); cubic(x + w - k, y, x + w, y + k, x + w, y + r); line(x + w, y + h - r); cubic(x + w, y + h - k, x + w - k, y + h, x + w - r, y + h);
    line(x + r, y + h); cubic(x + k, y + h, x, y + h - k, x, y + h - r); line(x, y + r); cubic(x, y + k, x + k, y, x + r, y); close();
  }
  /** Draw holes where shapes overlap, for the next fill only. */
  public abstract void evenOdd();

  // ---- ink
  public abstract void ink(int argb);
  public void ink(String css) { ink(U.c(css)); }
  public abstract void linear(double x0, double y0, double x1, double y1, int[] cols, float[] at);
  /** Colours spread from the centre (cx, cy) to radius r. */
  public abstract void radial(double cx, double cy, double r, int[] cols, float[] at);
  public abstract void pattern(Img i, double scale);
  public abstract void alpha(double a);
  public abstract void width(double w);
  public abstract void round(boolean caps);
  public abstract void dash(double... d);
  public abstract void fill();
  public abstract void stroke();
  public abstract void rect(double x, double y, double w, double h);
  public abstract void clip();
  /** Show only what falls inside this box, until endWindow(). For scrolling lists. */
  public abstract void window(double x, double y, double w, double h);
  public abstract void endWindow();
  public abstract void image(Img i, double x, double y, double w, double h);

  // ---- layers: draw aside, then put down as one picture
  /** res: sharpness of the aside picture, 1 = one dot per screen dot. */
  public abstract void layer(double x, double y, double w, double h, double alpha, double res);
  public abstract void endLayer();
  public static final int OVER = 0, ATOP = 1, OUT = 2;
  public abstract void mode(int m);

  // ---- text; size in the current units, y is the middle of the letters
  public static final int HEAD = 0, BODY = 1;
  public abstract void text(String s, double x, double y, double size, int font, int align);
  public abstract double measure(String s, double size, int font);

  // ---- conveniences
  private static final float[][] EVEN = new float[9][];
  public static synchronized float[] even(int n) { if (EVEN[n] == null) { EVEN[n] = new float[n]; for (int i = 0; i < n; i++) EVEN[n][i] = i / (float) (n - 1); } return EVEN[n]; }
  public void linear(double x0, double y0, double x1, double y1, int... cols) { linear(x0, y0, x1, y1, cols, even(cols.length)); }
  public void round(double x, double y, double w, double h, double r) { begin(); rrect(x, y, w, h, r); fill(); }
  public void disc(double x, double y, double r) { begin(); circle(x, y, r); fill(); }

  /** Runs an SVG path string ("M0 0L10 5Z") into the current path. */
  public void path(String d) { double[] p = parse(d); int i = 0; while (i < p.length) { int k = (int) p[i++]; if (k == 0) { move(p[i], p[i + 1]); i += 2; } else if (k == 1) { line(p[i], p[i + 1]); i += 2; } else if (k == 2) { quad(p[i], p[i + 1], p[i + 2], p[i + 3]); i += 4; } else if (k == 3) { cubic(p[i], p[i + 1], p[i + 2], p[i + 3], p[i + 4], p[i + 5]); i += 6; } else close(); } }
  public void svg(String d) { begin(); path(d); }

  private static final HashMap<String, double[]> PATHS = new HashMap<String, double[]>();
  static synchronized double[] parse(String d) {
    double[] have = PATHS.get(d); if (have != null) return have;
    double[] o = new double[d.length() * 8 + 64]; int n = 0, i = 0; char k = 'M'; double x = 0, y = 0, sx = 0, sy = 0, qx = 0, qy = 0; double[] a = new double[7];
    while (true) {
      while (i < d.length() && (d.charAt(i) <= ' ' || d.charAt(i) == ',')) i++;
      if (i >= d.length()) break; char c = d.charAt(i); if (Character.isLetter(c)) { k = c; i++; if (k == 'Z' || k == 'z') { o[n++] = 4; x = sx; y = sy; continue; } }
      char K = Character.toUpperCase(k); int need = K == 'H' || K == 'V' ? 1 : K == 'Q' || K == 'S' ? 4 : K == 'C' ? 6 : K == 'A' ? 7 : 2;
      for (int j = 0; j < need; j++) {
        while (d.charAt(i) <= ' ' || d.charAt(i) == ',') i++;
        int s = i; if (d.charAt(i) == '-' || d.charAt(i) == '+') i++; boolean dot = false; if (K == 'A' && (j == 3 || j == 4)) i = s + 1; else while (i < d.length() && (Character.isDigit(d.charAt(i)) || d.charAt(i) == '.' && !dot || d.charAt(i) == 'E' || i > s && d.charAt(i) == '-' && d.charAt(i - 1) == 'E')) { if (d.charAt(i) == '.') dot = true; i++; }
        a[j] = Double.parseDouble(d.substring(s, i));
      }
      if (k != K) { if (K == 'H') a[0] += x; else if (K == 'V') a[0] += y; else if (K == 'A') { a[5] += x; a[6] += y; } else for (int j = 0; j < need; j += 2) { a[j] += x; a[j + 1] += y; } }
      if (n + 200 > o.length) o = java.util.Arrays.copyOf(o, o.length * 2);
      if (K == 'M') { o[n++] = 0; o[n++] = x = sx = a[0]; o[n++] = y = sy = a[1]; k = k == 'M' ? 'L' : 'l'; }
      else if (K == 'L') { o[n++] = 1; o[n++] = x = a[0]; o[n++] = y = a[1]; } else if (K == 'H') { o[n++] = 1; o[n++] = x = a[0]; o[n++] = y; } else if (K == 'V') { o[n++] = 1; o[n++] = x; o[n++] = y = a[0]; }
      else if (K == 'Q') { o[n++] = 2; for (int j = 0; j < 4; j++) o[n++] = a[j]; qx = a[0]; qy = a[1]; x = a[2]; y = a[3]; }
      else if (K == 'T') { qx = 2 * x - qx; qy = 2 * y - qy; o[n++] = 2; o[n++] = qx; o[n++] = qy; o[n++] = x = a[0]; o[n++] = y = a[1]; }
      else if (K == 'C') { o[n++] = 3; for (int j = 0; j < 6; j++) o[n++] = a[j]; qx = a[2]; qy = a[3]; x = a[4]; y = a[5]; }
      else if (K == 'S') { o[n++] = 3; o[n++] = 2 * x - qx; o[n++] = 2 * y - qy; for (int j = 0; j < 4; j++) o[n++] = a[j]; qx = a[0]; qy = a[1]; x = a[2]; y = a[3]; }
      else if (K == 'A') { // ends to centre, then short curves
        double r = a[0], dx = a[5] - x, dy = a[6] - y, L = Math.hypot(dx, dy); if (L < 1e-9) continue; r = Math.max(r, L / 2); double h = Math.sqrt(Math.max(0, r * r - L * L / 4)); if (a[3] == a[4]) h = -h;
        double cx = x + dx / 2 + -dy / L * h, cy = y + dy / 2 + dx / L * h, t0 = Math.atan2(y - cy, x - cx), t1 = Math.atan2(a[6] - cy, a[5] - cx), dt = t1 - t0; if (a[4] == 1 && dt < 0) dt += U.TAU; if (a[4] == 0 && dt > 0) dt -= U.TAU;
        int m = Math.max(1, (int) Math.ceil(Math.abs(dt) / 1.2)); double q = dt / m, f = 4.0 / 3 * Math.tan(q / 4);
        for (int j = 0; j < m; j++) { double u = t0 + q * j, v = u + q; o[n++] = 3; o[n++] = cx + r * (Math.cos(u) - f * Math.sin(u)); o[n++] = cy + r * (Math.sin(u) + f * Math.cos(u)); o[n++] = cx + r * (Math.cos(v) + f * Math.sin(v)); o[n++] = cy + r * (Math.sin(v) - f * Math.cos(v)); o[n++] = cx + r * Math.cos(v); o[n++] = cy + r * Math.sin(v); }
        x = a[5]; y = a[6]; }
      else throw new IllegalArgumentException("path: " + d);
    }
    o = java.util.Arrays.copyOf(o, n); PATHS.put(d, o); return o;
  }
}
