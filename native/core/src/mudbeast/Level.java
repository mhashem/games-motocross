package mudbeast;

/** One track: a world, how much the game balances for the rider (help 1..0), a target time and a list of pieces. */
public final class Level {
  public String n, p; public int w, t; public double help, chase, night; public boolean rain, boss, endless; public double seed;
  /** Only for a track drawn by hand: heights, and things put on it. */
  public double[] draw; public char[] stampKind; public int[] stampAt;
  public Level() {}
  Level(String n, int w, double help, int t, double chase, double night, boolean rain, boolean boss, String p) { this.n = n; this.w = w; this.help = help; this.t = t; this.chase = chase; this.night = night; this.rain = rain; this.boss = boss; this.p = p; }
  public Level copy() { Level l = new Level(n, w, help, t, chase, night, rain, boss, p); l.endless = endless; l.seed = seed; l.draw = draw; l.stampKind = stampKind; l.stampAt = stampAt; return l; }
}
