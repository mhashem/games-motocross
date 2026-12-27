package mudbeast;

/** A drawing surface that draws nothing, so the whole game can run in a test without a screen. */
final class Blank extends G {
  private static final class Pic extends Img { Pic(int w, int h) { this.w = w; this.h = h; } @Override public G pen() { return new Blank(); } @Override public void pixels(int[] argb) { if (argb.length < w * h) throw new IllegalArgumentException("too few pixels"); } }
  private int depth, layers, windows;
  /** Everything opened in a frame must be closed again. */
  void check() { if (depth != 0 || layers != 0 || windows != 0) throw new IllegalStateException("left open: " + depth + " saves, " + layers + " layers, " + windows + " windows"); }
  private static void ok(double... v) { for (double d : v) if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException("not a number in a drawing"); }
  @Override public Img make(int w, int h) { return new Pic(Math.max(1, w), Math.max(1, h)); }
  @Override public void save() { depth++; } @Override public void restore() { if (--depth < 0) throw new IllegalStateException("restore without save"); }
  @Override public void translate(double x, double y) { ok(x, y); } @Override public void rotate(double a) { ok(a); } @Override public void scale(double x, double y) { ok(x, y); }
  @Override public void begin() { } @Override public void move(double x, double y) { ok(x, y); } @Override public void line(double x, double y) { ok(x, y); }
  @Override public void quad(double a, double b, double x, double y) { ok(a, b, x, y); } @Override public void cubic(double a, double b, double c, double d, double x, double y) { ok(a, b, c, d, x, y); } @Override public void close() { }
  @Override public void ellipse(double x, double y, double rx, double ry, double rot) { ok(x, y, rx, ry, rot); } @Override public void arc(double x, double y, double r, double a0, double a1) { ok(x, y, r, a0, a1); } @Override public void evenOdd() { }
  @Override public void ink(int argb) { } @Override public void linear(double x0, double y0, double x1, double y1, int[] cols, float[] at) { ok(x0, y0, x1, y1); } @Override public void radial(double cx, double cy, double r, int[] cols, float[] at) { ok(cx, cy, r); }
  @Override public void pattern(Img i, double scale) { i.getClass(); } @Override public void alpha(double a) { ok(a); } @Override public void width(double w) { ok(w); } @Override public void round(boolean caps) { } @Override public void dash(double... d) { ok(d); }
  @Override public void fill() { } @Override public void stroke() { } @Override public void rect(double x, double y, double w, double h) { ok(x, y, w, h); } @Override public void clip() { }
  @Override public void window(double x, double y, double w, double h) { ok(x, y, w, h); windows++; } @Override public void endWindow() { windows--; } @Override public void image(Img i, double x, double y, double w, double h) { i.getClass(); ok(x, y, w, h); }
  @Override public void layer(double x, double y, double w, double h, double alpha, double res) { ok(x, y, w, h, alpha, res); layers++; } @Override public void endLayer() { layers--; } @Override public void mode(int m) { }
  @Override public void text(String s, double x, double y, double size, int font, int align) { ok(x, y, size); if (s == null) throw new NullPointerException("text"); } @Override public double measure(String s, double size, int font) { return s.length() * size * .5; }
}
