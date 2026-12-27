package mudbeast;

/** One track: a world, how much the game balances for the rider (help 1..0), a target time and a list of pieces. */
public final class Level {
  public String n, p; public int w, t; public double help, chase, night; public boolean rain, boss, endless; public double seed;
  /** Only for a track drawn by hand: heights, and things put on it. */
  public double[] draw; public char[] stampKind; public int[] stampAt;
  /** A mountain trail: its number from 1 (0: not a trail), coins for the first time at the top, the bikes that get up as bits, and which part of the mountain it is, 0 the valley to 1 the summit. */
  public int trail, pay, can; public double lo, hi;
  static Level trail(int k, String n, int w, double help, int pay, int can, double lo, double hi, String p) { Level l = new Level(n, w, help, 0, 0, 0, false, false, p); l.trail = k; l.pay = pay; l.can = can; l.lo = lo; l.hi = hi; l.seed = 39 + k; return l; }
  public boolean can(int bike) { return (can >> bike & 1) == 1; }
  public Level() {}
  Level(String n, int w, double help, int t, double chase, double night, boolean rain, boolean boss, String p) { this.n = n; this.w = w; this.help = help; this.t = t; this.chase = chase; this.night = night; this.rain = rain; this.boss = boss; this.p = p; }
  public Level copy() { Level l = new Level(n, w, help, t, chase, night, rain, boss, p); l.endless = endless; l.seed = seed; l.trail = trail; l.pay = pay; l.can = can; l.lo = lo; l.hi = hi; l.draw = draw; l.stampKind = stampKind; l.stampAt = stampAt; return l; }
}
