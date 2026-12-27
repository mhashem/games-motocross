package mudbeast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Tracks and recorded runs as short text that fits in a chat message. Codes work between the browser and native games. */
public final class Codes {
  private static final String A64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_", KINDS = "mwblrc"; public static final int NP = 150;
  /** In the first version there were 12 levels: this is where each one lives now. */
  static final int[] OLD = {0, 3, 7, 10, 14, 18, 40, 44, 48, 62, 66, 69};
  static String e(double v, int n) { long q = Math.max(0, Math.min((1L << 6 * n) - 1, Pieces.jsRound(v))); StringBuilder s = new StringBuilder(); for (int i = n - 1; i >= 0; i--) s.append(A64.charAt((int) (q >> 6 * i & 63))); return s.toString(); }
  static long d(String t) { if (t.isEmpty()) throw new IllegalArgumentException("code"); long v = 0; for (int i = 0; i < t.length(); i++) { int k = A64.indexOf(t.charAt(i)); if (k < 0) throw new IllegalArgumentException("code"); v = v * 64 + k; } return v; }

  // ---- ghosts: bike, time, then x, y, angle five times a second
  public static final class Ghost { public int bike; public double t; public final List<double[]> p = new ArrayList<double[]>();
    /** Place at time t as {x, y, angle}, or null after the end. */
    public double[] at(double t) { double f = t * 5; int i = (int) f; if (i + 1 >= p.size()) return null; double[] a = p.get(i), c = p.get(i + 1); double k = f - i; if (Math.abs(c[0] - a[0]) > 260) return a; return new double[] {U.mix(a[0], c[0], k), U.mix(a[1], c[1], k), a[2] + U.wrap(c[2] - a[2]) * k}; } }
  public static String ghost(int bike, double t, List<double[]> p) { StringBuilder s = new StringBuilder().append(bike).append(e(t * 10, 3)); for (double[] q : p) s.append(e(q[0], 3)).append(e(q[1] + 4000, 3)).append(e((U.wrap(q[2]) + Math.PI) * 600, 2)); return s.toString(); }
  public static Ghost ghost(String s) { Ghost g = new Ghost(); g.bike = s.charAt(0) - '0'; if (g.bike < 0 || g.bike >= Bikes.COUNT) throw new IllegalArgumentException("code"); g.t = d(s.substring(1, 4)) / 10.0; for (int i = 4; i + 8 <= s.length(); i += 8) g.p.add(new double[] {d(s.substring(i, i + 3)), d(s.substring(i + 3, i + 6)) - 4000, d(s.substring(i + 6, i + 8)) / 600.0 - Math.PI}); return g; }

  // ---- drawn tracks
  public static final class Drawing { public int w; public int[] h = new int[NP]; /** {kind, place} */ public List<int[]> s = new ArrayList<int[]>();
    public Drawing copy() { Drawing d = new Drawing(); d.w = w; d.h = h.clone(); for (int[] q : s) d.s.add(q.clone()); return d; } }
  public static Drawing fresh() { Drawing d = new Drawing(); for (int i = 0; i < NP; i++) d.h[i] = (int) Pieces.jsRound(24 + 7 * Math.sin(i * .16) * Math.min(1, i / 14.0) + 4 * Math.sin(i * .37) * Math.min(1, i / 20.0)); d.s.add(new int[] {'m', 46}); d.s.add(new int[] {'l', 74}); d.s.add(new int[] {'w', 104}); return d; }
  public static String encode(Drawing t) { StringBuilder s = new StringBuilder().append(t.w); for (int v : t.h) s.append(e(v, 1)); for (int[] q : t.s) s.append((char) q[0]).append(e(q[1], 2)); return s.toString(); }
  public static Drawing decode(String c) { Drawing t = new Drawing(); if (c.length() < NP + 1) throw new IllegalArgumentException("code"); t.w = c.charAt(0) - '0'; if (t.w < 0 || t.w > 9) throw new IllegalArgumentException("code"); for (int i = 0; i < NP; i++) t.h[i] = (int) d(c.substring(i + 1, i + 2)); for (int i = NP + 1; i + 3 <= c.length(); i += 3) { long p = d(c.substring(i + 1, i + 3)); if (KINDS.indexOf(c.charAt(i)) >= 0 && p < NP && t.s.size() < 16) t.s.add(new int[] {c.charAt(i), (int) p}); } return t; }
  /** Rounds the drawn line and keeps climbs possible. */
  public static double[] shape(int[] h) { double[] a = new double[h.length]; for (int i = 0; i < a.length; i++) a[i] = h[i]; for (int n = 0; n < 2; n++) { double[] o = a.clone(); for (int i = 0; i < a.length; i++) a[i] = (o[Math.max(0, i - 1)] + o[i] * 2 + o[Math.min(a.length - 1, i + 1)]) / 4; } for (int i = 1; i < a.length; i++) a[i] = Math.max(a[i - 1] - 4.6, Math.min(a[i - 1] + 3.1, a[i])); return a; }
  public static Level level(Drawing t) { Level l = new Level(); l.n = "طريق مرسوم"; l.w = t.w; l.help = .8; l.draw = shape(t.h); for (int i = 0; i < l.draw.length; i++) l.draw[i] *= 8; List<int[]> s = new ArrayList<int[]>(t.s); Collections.sort(s, new Comparator<int[]>() { @Override public int compare(int[] a, int[] b) { return a[1] - b[1]; } }); l.stampKind = new char[s.size()]; l.stampAt = new int[s.size()]; for (int i = 0; i < s.size(); i++) { l.stampKind[i] = (char) s.get(i)[0]; l.stampAt[i] = s.get(i)[1]; } return l; }
  private Codes() {}
}
