package mudbeast;

import java.util.Map;
import java.util.TreeMap;

/** The player's progress, kept as lines of "name=value". Unknown names are kept, so an older game does not lose what a newer one saved. */
public final class Save {
  private final TreeMap<String, String> v = new TreeMap<String, String>();
  public Save(String text) { if (text == null) return; for (String l : text.split("\n")) { int i = l.indexOf('='); if (i > 0) v.put(l.substring(0, i), l.substring(i + 1)); } }
  @Override public String toString() { StringBuilder s = new StringBuilder(); for (Map.Entry<String, String> e : v.entrySet()) s.append(e.getKey()).append('=').append(e.getValue()).append('\n'); return s.toString(); }
  public String str(String k) { String s = v.get(k); return s == null ? "" : s; }
  public double num(String k) { try { return Double.parseDouble(str(k)); } catch (NumberFormatException e) { return 0; } }
  public int get(String k) { return (int) num(k); }
  public void set(String k, String s) { if (s == null || s.isEmpty()) v.remove(k); else v.put(k, s); }
  public void set(String k, double d) { set(k, d == Math.rint(d) ? Long.toString((long) d) : Double.toString(d)); }

  // ---- progress
  /** Stars won on a level, as bits: 1 finished, 2 in time, 4 without a fall. */
  public int stars(int i) { return get("star." + i); }
  public double best(int i) { return num("time." + i); }
  public static int count(int bits) { return (bits & 1) + (bits >> 1 & 1) + (bits >> 2 & 1); }
  public int total() { int n = 0; for (int i = 0; i < Data.LEVELS.length; i++) n += count(stars(i)); return n; }
  public static int need(int i) { return i % 10 == 0 ? Data.GATES[i / 10] : 0; }
  public boolean open(int i) { return stars(i) > 0 || i == 0 || stars(i - 1) > 0 && total() >= need(i); }
  /** The level to play next: the first open one not finished yet. */
  public int next() { for (int i = 0; i < Data.LEVELS.length; i++) if (open(i) && stars(i) == 0) return i; return Data.LEVELS.length - 1; }
  /** Notes a finished run; true if it is the best time so far. */
  public boolean finish(int i, double t, int falls) { double was = best(i); boolean better = was == 0 || t < was; set("star." + i, stars(i) | 1 | (t <= Data.LEVELS[i].t ? 2 : 0) | (falls == 0 ? 4 : 0)); if (better) set("time." + i, t); return better; }
  /** Best time on a mountain trail, 0 if never at the top; the bike it was done on is bike.. of the same name. */
  public double summit(int i) { return num("hi.time." + i); }
  public int summits() { int n = 0; for (int i = 0; i < Data.TRAILS.length; i++) if (summit(i) > 0) n++; return n; }
  public int coins() { return get("coins"); }
  public void earn(int n) { set("coins", coins() + n); }
  public boolean owns(int bike, int paint) { return paint == 0 || get("own." + bike + "." + paint) == 1; }
  public boolean buy(int bike, int paint) { int p = Bikes.PAINT[paint].price; if (owns(bike, paint) || coins() < p) return false; earn(-p); set("own." + bike + "." + paint, 1); return true; }
}
