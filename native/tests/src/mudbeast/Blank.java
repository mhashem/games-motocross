package mudbeast;

/** A drawing surface that draws nothing, so the whole game can run in a test without a screen. It adds up what it was asked to draw, pictures included: two drawings with the same sum are the same. */
final class Blank extends G {
  private static final class Pic extends Img { private Blank pen; private long sum; Pic(int w, int h) { this.w = w; this.h = h; }
    @Override public G pen() { if (pen == null) { pen = new Blank(); pen.sum = sum; } return pen; } @Override public void pixels(int[] argb) { if (argb.length < w * h) throw new IllegalArgumentException("too few pixels"); sum = sum * 31 + java.util.Arrays.hashCode(argb); }
    @Override public void done() { made++; if (pen != null) { pen.check(); sum = pen.sum; pen = null; } } }
  /** Pictures finished so far. */ static int made; private long sum;
  /** The sum of all that was drawn since the last call. */
  long sum() { long s = sum; sum = 0; return s; }
  private void add(int k, double... v) { ok(v); sum = sum * 31 + k; for (double d : v) sum = sum * 31 + Double.doubleToLongBits(d + 0.0); }
  private int depth, layers, windows;
  /** Everything opened in a frame must be closed again. */
  void check() { if (depth != 0 || layers != 0 || windows != 0) throw new IllegalStateException("left open: " + depth + " saves, " + layers + " layers, " + windows + " windows"); }
  private static void ok(double... v) { for (double d : v) if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException("not a number in a drawing"); }
  private void colours(int[] c, float[] at) { sum = (sum * 31 + java.util.Arrays.hashCode(c)) * 31 + java.util.Arrays.hashCode(at); }
  @Override public Img make(int w, int h) { return new Pic(Math.max(1, w), Math.max(1, h)); }
  @Override public void save() { add(20); depth++; } @Override public void restore() { add(21); if (--depth < 0) throw new IllegalStateException("restore without save"); }
  @Override public void translate(double x, double y) { add(1, x, y); } @Override public void rotate(double a) { add(2, a); } @Override public void scale(double x, double y) { add(3, x, y); }
  @Override public void begin() { add(22); } @Override public void move(double x, double y) { add(4, x, y); } @Override public void line(double x, double y) { add(5, x, y); }
  @Override public void quad(double a, double b, double x, double y) { add(6, a, b, x, y); } @Override public void cubic(double a, double b, double c, double d, double x, double y) { add(7, a, b, c, d, x, y); } @Override public void close() { add(23); }
  @Override public void ellipse(double x, double y, double rx, double ry, double rot) { add(8, x, y, rx, ry, rot); } @Override public void arc(double x, double y, double r, double a0, double a1) { add(9, x, y, r, a0, a1); } @Override public void evenOdd() { add(24); }
  @Override public void ink(int argb) { add(25, argb); } @Override public void linear(double x0, double y0, double x1, double y1, int[] cols, float[] at) { add(10, x0, y0, x1, y1); colours(cols, at); } @Override public void radial(double cx, double cy, double r, int[] cols, float[] at) { add(11, cx, cy, r); colours(cols, at); }
  @Override public void pattern(Img i, double scale) { add(33, scale); sum = sum * 31 + ((Pic) i).sum; } @Override public void alpha(double a) { add(12, a); } @Override public void width(double w) { add(13, w); } @Override public void round(boolean caps) { add(26, caps ? 1 : 0); } @Override public void dash(double... d) { add(14, d); }
  @Override public void fill() { add(27); } @Override public void stroke() { add(28); } @Override public void rect(double x, double y, double w, double h) { add(15, x, y, w, h); } @Override public void clip() { add(29); }
  @Override public void window(double x, double y, double w, double h) { add(16, x, y, w, h); windows++; } @Override public void endWindow() { add(30); windows--; } @Override public void image(Img i, double x, double y, double w, double h) { sum = sum * 31 + ((Pic) i).sum; add(17, x, y, w, h); }
  @Override public void layer(double x, double y, double w, double h, double alpha, double res) { add(18, x, y, w, h, alpha, res); layers++; } @Override public void endLayer() { add(31); layers--; } @Override public void mode(int m) { add(32, m); }
  @Override public void text(String s, double x, double y, double size, int font, int align) { add(19, x, y, size); sum = sum * 31 + s.hashCode() * 31 + font * 7 + align; } @Override public double measure(String s, double size, int font) { return s.length() * size * .5; }
}
