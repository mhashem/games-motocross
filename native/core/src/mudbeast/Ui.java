package mudbeast;

/** Buttons, icons and touches for the menus. Each frame draws its buttons and asks at once whether they were tapped. */
final class Ui {
  static final int INK = U.c("#2a1a10"), SAND = U.c("#fff6e6"), LIP = U.c("#d9bf95"), DUNE = U.c("#f0dfc2"), FIRE = U.c("#ff7a1a"), RUST = U.c("#c2540a"), SOFT = U.c("#6b4a2c"), WHITE = -1;
  G g; double mx, my, sx, sy, dx, dy; boolean held, moved, tapped; /** Nothing below an open card reacts. */ boolean blocked;
  /** For tests: the lower edge of the lowest thing on the screen that can be tapped, and the smallest words on a button, both of the last frame. */ double foot, tiny; private double low, least = 99;

  void down(double x, double y) { held = true; moved = false; mx = sx = x; my = sy = y; dx = dy = 0; }
  void drag(double x, double y) { if (!held) return; dx += x - mx; dy += y - my; mx = x; my = y; if (Math.hypot(x - sx, y - sy) > 12) moved = true; }
  void up() { if (held && !moved) tapped = true; held = false; }
  void endFrame() { foot = low; tiny = least; low = 0; least = 99; tapped = false; dx = dy = 0; }
  private static boolean in(double px, double py, double x, double y, double w, double h) { return px >= x && px <= x + w && py >= y && py <= y + h; }
  boolean pressed(double x, double y, double w, double h) { return !blocked && held && !moved && in(sx, sy, x, y, w, h); }
  boolean tap(double x, double y, double w, double h) { low = Math.max(low, y + h); return !blocked && tapped && in(sx, sy, x, y, w, h); }
  boolean from(double x, double y, double w, double h) { return !blocked && held && in(sx, sy, x, y, w, h); }

  /** A raised box that sinks when pressed. Returns how far it has sunk. */
  double box(double x, double y, double w, double h, double r, int face, int lip, double depth) { double d = pressed(x, y, w, h) ? depth - 1 : 0; g.ink(lip); g.round(x, y + depth, w, h, r); g.ink(face); g.round(x, y + d, w, h, r); return d; }
  void text(String s, double x, double y, double size, int font, int align, int c) { g.ink(c); g.text(s, x, y, size, font, align); }
  /** Text made smaller until it fits. */
  void fit(String s, double x, double y, double size, int font, int align, int c, double room) { double w = g.measure(s, size, font); text(s, x, y, w > room ? size * room / w : size, font, align, c); }
  boolean icon(String name, double cx, double cy, double r, int face) { double d = box(cx - r, cy - r, r * 2, r * 2, r, face, face == FIRE ? RUST : LIP, 3); draw(name, cx, cy + d, r * 1.1, INK); return tap(cx - r - 4, cy - r - 4, r * 2 + 8, r * 2 + 8); }
  boolean button(String s, String icon, double x, double y, double w, double h, boolean main) { double d = box(x, y, w, h, Math.min(22, h * .36), main ? FIRE : DUNE, main ? RUST : LIP, 5), size = Math.min(27, h * .42), tw = g.measure(s, size, G.HEAD), room = w - 28 - (icon == null ? 0 : size + 8); if (tw > room) { size *= room / tw; tw = room; } least = Math.min(least, size); double total = tw + (icon == null ? 0 : size + 8), rx = x + w / 2 + total / 2; if (icon != null) { draw(icon, rx - size / 2, y + h / 2 + d, size * 1.1, INK); rx -= size + 8; } text(s, rx, y + h / 2 + d, size, G.HEAD, 1, INK); return tap(x, y, w, h); }

  void star(double cx, double cy, double r, boolean on, int off) { if (on) g.linear(0, cy - r, 0, cy + r, U.c("#ffd84a"), U.c("#ff9d00")); else g.ink(off); g.begin(); for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5 - Math.PI / 2, q = i % 2 == 1 ? r * .45 : r; g.line(cx + Math.cos(a) * q, cy + Math.sin(a) * q); } g.close(); g.fill(); }
  void coin(double cx, double cy, double r) { g.radial(cx - r * .3, cy - r * .4, r * 1.5, U.cs("#fff3b0", "#ffc21a", "#b87400"), new float[] {0, .55f, 1}); g.disc(cx, cy, r); }
  void helmet(double x, double y, double s, boolean on) { g.save(); g.translate(x, y); g.scale(s / 24, s / 24); g.ink(on ? FIRE : U.alpha(INK, .19)); g.svg("M3 13a9 9 0 0 1 18-1l1 5-8 3H5z"); g.fill(); g.ink(on ? U.c("#5fc0ea") : U.alpha(INK, .13)); g.svg("M13 9h8l.8 5H13z"); g.fill(); g.restore(); }

  private static final String[][] ICONS = {
    {"home", "M4 11l8-7 8 7v8a1 1 0 0 1-1 1h-4v-6h-6v6H5a1 1 0 0 1-1-1z"}, {"map", "M5 20c9 0 1-8 8-8s-1-8 6-8"}, {"garage", "M3 20V9l9-5 9 5v11M7 20v-7h10v7M7 16.5h10"}, {"pen", "M3 20c5-10 8-1 11-8M14 12l5.5-7 2 2-7 5.5z"},
    {"left", "M15 5l-7 7 7 7"}, {"right", "M9 5l7 7-7 7"}, {"x", "M6 6l12 12M18 6L6 18"}, {"infinity", "M7 8.5c-5 0-5 7 0 7 4 0 6-7 10-7 5 0 5 7 0 7-4 0-6-7-10-7z"}, {"peak", "M2 20l7-13 4 6 2-3 7 10zM7 11l2 2 2-2"}, {"day", "M7 5h10a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3zM4 10h16M8 3v4M16 3v4"}, {"code", "M8 8l-5 4 5 4M16 8l5 4-5 4M14 5l-4 14"},
    {"again", "M5 12a7 7 0 1 0 2.5-5.4M5 4v4.5h4.5"}, {"send", "M21 3L10 14M21 3l-7 18-4-7-7-4z"}, {"lock", "M7.5 11h9a2.5 2.5 0 0 1 2.5 2.5v4a2.5 2.5 0 0 1-2.5 2.5h-9a2.5 2.5 0 0 1-2.5-2.5v-4a2.5 2.5 0 0 1 2.5-2.5zM8 11V8a4 4 0 0 1 8 0v3"}, {"pause", "M8.5 5v14M15.5 5v14"}, {"sound", "M4 9.5v5h4l5 4v-13l-5 4zM16.5 9a4.5 4.5 0 0 1 0 6M19 6.5a8 8 0 0 1 0 11"}, {"mute", "M4 9.5v5h4l5 4v-13l-5 4zM17 9.5l5 5M22 9.5l-5 5"}, {"summit", "M2 21L16 7v14zM16 7V2l6 2.5-6 2.5"}, {"undo", "M9 6L4 11l5 5M4 11h10a5 5 0 0 1 0 10h-3"},
    {"rub", "M5 15l8-9 6 5-8 9H8zM9 10l6 5"}, {"line", "M3 17c4-8 7-1 10-6M14 11l5-6 2 2-6 5z"}, {"river", "M2 10q3-4 6 0t6 0 6 0M2 16q3-4 6 0t6 0 6 0"}, {"planks", "M2 9h5M9 9h5M17 13l4 3M2 9v11M22 9v11"}};
  void draw(String name, double cx, double cy, double size, int c) {
    g.save(); g.translate(cx, cy); double s = size / 24; g.scale(s, s); g.translate(-12, -12); g.ink(c); g.width(name.equals("pause") ? 3.4 : 2.4); g.round(true);
    switch (name) {
      case "high": g.svg("M1 21L9 5l5 9 2-3 7 10z"); g.fill(); break;
      case "flag": g.svg("M6 2h3v2l11 4-11 5v9H6z"); g.fill(); break;
      case "play": g.svg("M7 5.2c0-1.2 1.3-1.9 2.3-1.3l10 6.8c.9.6.9 2 0 2.600l-10 6.8c-1 .6-2.3-.1-2.3-1.3z"); g.fill(); break;
      case "brake": g.translate(24, 0); g.scale(-1, 1); // the gas arrows, turned round
      case "gas": g.svg("M2.3 5.6c0-1.3 1.4-2.1 2.5-1.3l7 5.2V5.6c0-1.3 1.4-2.1 2.5-1.3l7.500 6.2c.9.8.9 2.2 0 3l-7.5 6.2c-1.1.8-2.5 0-2.5-1.3v-3.900l-7 5.2c-1.1.8-2.5 0-2.5-1.3z"); g.fill(); break;
      case "mud": g.ink("#6b4122"); g.svg("M2 14q3-4 6 0t6 0 6 0v6H2z"); g.fill(); g.ink(c); g.svg("M8 9l-1-4M14 9l2-4"); g.stroke(); break;
      case "log": g.ink("#c98b4a"); g.disc(12, 13, 7); g.ink(c); g.begin(); g.circle(12, 13, 7); g.stroke(); g.begin(); g.circle(12, 13, 3); g.stroke(); break;
      case "rocks": g.ink("#a39a88"); g.svg("M2 19l4-8 5 1 3-5 5 4 3 8z"); g.fill(); g.ink(c); g.svg("M2 19l4-8 5 1 3-5 5 4 3 8z"); g.stroke(); break;
      case "crates": g.ink("#c98b4a"); g.svg("M3 12h8v8H3zM13 12h8v8h-8zM8 4h8v8H8z"); g.fill(); g.ink(c); g.svg("M3 12h8v8H3zM13 12h8v8h-8zM8 4h8v8H8z"); g.stroke(); break;
      default: for (String[] i : ICONS) if (i[0].equals(name)) { g.svg(i[1]); g.stroke(); if (name.equals("map")) { g.disc(5, 20, 2.4); g.disc(19, 4, 2.4); } } }
    g.round(false); g.restore();
  }
  /** A small bike, or quad, tilted back or forward, with an arrow. */
  void lean(double cx, double cy, double size, boolean back, boolean quad) { g.save(); g.translate(cx, cy); double s = size / 48; g.scale(back ? s : -s, s); g.translate(-24, -20); g.ink(INK); g.width(3.2); g.round(true); g.save(); g.translate(24, 25); g.rotate(-.42); if (!back) g.scale(-1, 1); g.translate(-24, -25); if (quad) { g.disc(12, 30, 7.4); g.disc(36, 30, 7.4); g.svg("M8 21H15M32 20H39M14 24C17 19 20 19 23 19H31L35 23M30 19L33 13H37M21 18L24 14"); g.stroke(); } else { g.begin(); g.circle(12, 29, 6); g.stroke(); g.begin(); g.circle(36, 29, 6); g.stroke(); g.svg("M12 29l8-9h11l5 9M29 20l4-6h4M20 20l4-6"); g.stroke(); } g.disc(25, 9.5, 5); g.restore(); g.svg("M9 13A17 17 0 0 0 4 23M9 13l-6.5 1M9 13l1 6.3"); g.stroke(); g.round(false); g.restore(); }
}
