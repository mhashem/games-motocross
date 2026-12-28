package mudbeast;

import java.util.HashMap;

/** Small maths, noise and colour helpers. The numbers match the browser version, so tracks come out the same. */
public final class U {
  public static final double TAU = Math.PI * 2, PPM = 50, ST = 14;

  public static double clamp(double v, double a, double b) { return Math.max(a, Math.min(b, v)); }
  public static double mix(double a, double b, double t) { return a + (b - a) * t; }
  public static double ease(double t) { return t * t * (3 - 2 * t); }
  public static double wrap(double a) { return Math.atan2(Math.sin(a), Math.cos(a)); }
  public static double hash(double i, double k) { double s = StrictMath.sin(i * 127.1 + k * 311.7) * 43758.5453; return s - Math.floor(s); }
  public static float M(double px) { return (float) (px / PPM); }
  /** JavaScript's remainder keeps the sign, and so does Java's; this one is always positive. */
  public static double mod(double a, double n) { return ((a % n) + n) % n; }

  // ---- noise
  private static final int LN = 64;
  private static final float[] LAT = new float[LN * LN];
  static { for (int i = 0; i < LAT.length; i++) LAT[i] = (float) hash(i, 9); }
  private static double vn(double x, double y, int p) {
    int xi = (int) Math.floor(x), yi = (int) Math.floor(y); double fx = ease(x - xi), fy = ease(y - yi);
    int X = ((xi % p) + p) % p, X1 = (X + 1) % p, Y = ((yi % LN) + LN) % LN, Y1 = (Y + 1) % LN;
    return mix(mix(LAT[Y * LN + X], LAT[Y * LN + X1], fx), mix(LAT[Y1 * LN + X], LAT[Y1 * LN + X1], fx), fy);
  }
  public static double fb(double x, double y, int p, int o) {
    double s = 0, a = .5, n = 0;
    for (int i = 0; i < o && p <= LN; i++) { s += a * vn(x, y, p); n += a; a *= .5; x *= 2; y *= 2; p *= 2; }
    return s / n;
  }

  // ---- colours are ARGB ints
  public static int rgb(double r, double g, double b, double a) { return (int) Math.round(clamp(a, 0, 1) * 255) << 24 | (int) clamp(r, 0, 255) << 16 | (int) clamp(g, 0, 255) << 8 | (int) clamp(b, 0, 255); }
  public static int rgb(double r, double g, double b) { return rgb(r, g, b, 1); }
  public static int rgb(int[] c) { return rgb(c[0], c[1], c[2], 1); }
  public static int rgb(int[] c, double a) { return rgb(c[0], c[1], c[2], a); }
  public static int rgb(double[] c) { return rgb(c[0], c[1], c[2], 1); }
  public static double[] mix3(int[] a, int[] b, double t) { return new double[] {mix(a[0], b[0], t), mix(a[1], b[1], t), mix(a[2], b[2], t)}; }
  public static int alpha(int c, double a) { return (int) Math.round(clamp(a, 0, 1) * 255) << 24 | (c & 0xffffff); }

  private static final HashMap<String, Integer> CSS = new HashMap<String, Integer>();
  /** A colour written the web way: #rgb, #rrggbb, rgba(r,g,b,a). */
  public static synchronized int c(String s) {
    Integer k = CSS.get(s); if (k != null) return k; int v;
    if (s.charAt(0) == '#') { String h = s.substring(1); if (h.length() == 3) h = "" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2); v = 0xff000000 | Integer.parseInt(h, 16); }
    else { String[] p = s.substring(s.indexOf('(') + 1, s.length() - 1).split(","); v = rgb(Double.parseDouble(p[0].trim()), Double.parseDouble(p[1].trim()), Double.parseDouble(p[2].trim()), p.length > 3 ? Double.parseDouble(p[3].trim()) : 1); }
    CSS.put(s, v); return v;
  }
  public static int[] cs(String... s) { int[] o = new int[s.length]; for (int i = 0; i < o.length; i++) o[i] = c(s[i]); return o; }

  /** The repeatable random numbers used for the daily track and the mountain. */
  public static final class Rnd {
    long q; public Rnd(long seed) { q = seed; }
    public double next() { return (double) (q = q * 16807 % 2147483647L) / 2147483647L; }
  }
  // measuring only: says what the drawing thread just finished
  public interface Note { void at(String what); } public static volatile Note note; private static volatile Thread who;
  public static void drawing() { who = Thread.currentThread(); }
  public static void at(String what) { Note n = note; if (n != null && Thread.currentThread() == who) n.at(what); }
  private U() {}
}
