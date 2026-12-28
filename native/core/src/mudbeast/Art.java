package mudbeast;

/** Draws the steps written in web/rider.js and web/bikeart.js: "f|path|paint", "l|path|paint|width", "p" (a raised plate), "c" .. "e" (a cut-out). The same as draw() in web/rider.js. */
final class Art {
  private static int tone(int v, double t) { return (int) Math.floor((t < 0 ? v * (1 + t) : v + (255 - v) * t) + .5); }
  /** A colour: css, or a letter of the palette with +30 for 30% lighter. */
  private static int hue(String s, int[] pal, String order) { int k = order.indexOf(s.charAt(0)); if (k < 0) return U.c(s); int c = pal[k]; if (s.length() == 1) return c; double t = Integer.parseInt(s.substring(s.charAt(1) == '+' ? 2 : 1)) / 100.0; return 0xff000000 | tone(c >> 16 & 255, t) << 16 | tone(c >> 8 & 255, t) << 8 | tone(c & 255, t); }
  private static double d(String s) { return Double.parseDouble(s); }
  private static void ink(G g, String s, int[] pal, String order) { String[] q = s.split(" "); if (q.length < 6) { g.ink(hue(s, pal, order)); return; } int[] c = new int[q.length - 4]; for (int i = 0; i < c.length; i++) c[i] = hue(q[i + 4], pal, order); if (q[0].equals("r")) g.radial(d(q[1]), d(q[2]), d(q[3]), c, G.even(c.length)); else g.linear(d(q[0]), d(q[1]), d(q[2]), d(q[3]), c); }
  /** Reads the outlines, so draw() finds them read. On any thread. */
  static void read(String[] ops) { for (String op : ops) { int a = op.indexOf('|') + 1, b = op.indexOf('|', a); if (a > 0) G.parse(op.substring(a, b < 0 ? op.length() : b)); } }
  static void draw(G g, String[] ops, int[] pal, String order) {
    g.round(true);
    for (String op : ops) { String[] o = op.split("\\|"); char k = o[0].charAt(0);
      if (k == 'f' || k == 'p') { ink(g, o[2], pal, order); g.svg(o[1]); g.fill(); }
      if (k == 'l') { boolean moved = o.length > 4; if (moved) { g.save(); g.translate(d(o[4]), d(o[5])); } line(g, o[1], o[2], d(o[3]), pal, order); if (moved) g.restore(); }
      if (k == 'e') g.restore(); if (k == 'c' || k == 'p') { g.save(); g.svg(o[1]); g.clip(); }
      if (k == 'p') { g.translate(0, -1.6); line(g, o[1], o[4], 4, pal, order); g.translate(0, 3); line(g, o[1], o[3], 2.4, pal, order); g.restore(); } }
  }
  private static void line(G g, String path, String paint, double w, int[] pal, String order) { ink(g, paint, pal, order); g.width(w); g.svg(path); g.stroke(); }
  private Art() {}
}
