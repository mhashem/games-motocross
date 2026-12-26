package mudbeast;

import java.util.ArrayList;
import java.util.List;

/** Writes tracks: for the endless road, the mountain and the daily track. The same seeds give the same tracks as in the browser. */
public final class Pieces {
  public interface Random { double next(); }
  public static final int PARTS = 8, CAMPS = 10;
  private static final String[] NAME = {"hill", "whoops", "jump", "mud", "water", "logs", "rocks", "bridge", "tyres", "climb", "step", "gap", "seesaw", "crumble", "stones", "lift", "stairs", "sand", "boost", "spring", "leap", "ice", "drum", "wind", "tunnel", "fan", "hammer", "elevator"};
  private static final double[] FROM = {0, 0, 0, 0, 0, .04, .06, .08, .1, .14, .18, .22, .28, .32, .42, .5, .6, .1, .12, .2, .26, .3, .34, .4, .45, .5, .55, .6};
  private static long n(double hard, double a, double b) { return jsRound(a + (b - a) * hard); }
  static long jsRound(double v) { return (long) Math.floor(v + .5); }

  /** One piece no harder than hard (0..1.35) and not among the last three. */
  public static String next(double h, Random R, List<String> last, boolean extra) {
    ArrayList<Integer> can = new ArrayList<Integer>(); for (int i = 0; i < (extra ? NAME.length : 17); i++) if (FROM[i] <= h + .001 && !last.contains(NAME[i])) can.add(i);
    int k = can.get((int) (R.next() * can.size())); last.add(NAME[k]); if (last.size() > 3) last.remove(0);
    switch (NAME[k]) {
      case "hill": return "coins " + n(h, 8, 4) + "|hill " + n(h, 40, 100) + " " + n(h, 34, 28);
      case "whoops": return "coins 6|whoops " + n(h, 2, 4) + " " + n(h, 6, 14);
      case "jump": return "jump " + n(h, 42, 104);
      case "mud": return "mud " + n(h, 30, 54) + " " + n(h, 0, 3) + "|flat 5";
      case "water": return "water " + n(h, 32, 46) + " " + n(h, 32, 54);
      case "logs": return "flat 6|logs " + n(h, 2, 5) + " " + n(h, 16, 7);
      case "rocks": return "rocks " + n(h, 22, 42);
      case "bridge": return "bridge";
      case "tyres": return "loose " + (R.next() < .5 ? "tyre" : "crate") + " 6|flat 10";
      case "climb": return "to " + n(h, 90, 230) + " 34|drop " + n(h, 60, 120) + "|flat 14";
      case "step": return "step " + n(h, 12, 27) + "|flat 8";
      case "gap": return "gap " + n(h, 40, 58) + " " + n(h, 130, 265) + "|flat 6";
      case "seesaw": return "seesaw|flat 16";
      case "crumble": return "crumble " + n(h, 220, 480);
      case "stones": return "stones " + n(h, 3, 7) + " " + n(h, 24, 36);
      case "lift": return "flat 8|lift " + n(h, 320, 450) + "|flat 8";
      case "stairs": return "step " + n(h, 14, 26) + "|flat 9|step " + n(h, 14, 26) + "|flat 9";
      case "sand": return "sand " + n(h, 34, 60) + " " + n(h, 5, 14);
      case "boost": return "boost|hill " + n(h, 50, 90) + " 32";
      case "spring": return "spring " + n(h, 100, 200) + "|flat 6";
      case "leap": return "leap " + n(h, 280, 370);
      case "ice": return "ice " + n(h, 30, 44) + " " + (R.next() < .5 ? n(h, -40, -110) : 0) + "|flat 6";
      case "drum": return "drum " + n(h, 2, 6) + "|flat 6";
      case "wind": return "wind 54 " + n(h, 5, 12);
      case "tunnel": return "tunnel " + n(h, 40, 66);
      case "fan": return "fan " + n(h, 280, 440);
      case "hammer": return "flat 12|hammer " + n(h, 1, 3);
      default: return "elevator " + n(h, 130, 230);
    }
  }
  static String join(List<String> s) { StringBuilder b = new StringBuilder(); for (String q : s) { if (b.length() > 0) b.append('|'); b.append(q); } return b.toString(); }
  static Random seeded(long seed) { final U.Rnd q = new U.Rnd(seed); return new Random() { @Override public double next() { return q.next(); } }; }

  /** The mountain: six hard pieces in a row between camps, less help the higher you get. */
  public static Level mountain(int k) {
    Random R = seeded(7919L * (k + 3)); ArrayList<String> last = new ArrayList<String>(), out = new ArrayList<String>();
    for (int c = 0; c < CAMPS; c++) { double hard = Math.min(1.35, .65 + .7 * (k * 10 + c) / 66); if (c > 0) out.add("cp"); for (int i = 0; i < 6; i++) out.add(next(hard, R, last, false)); if (R.next() < .7) out.add("to " + (60 + jsRound(R.next() * 90)) + " 26"); }
    Level l = new Level("جبل الوحش", new int[] {0, 1, 0, 1, 2, 2, 3, 3}[k], Math.max(.05, .42 - k * .05), 0, 0, 0, false, false, join(out)); l.seed = k + 1; return l;
  }

  /** Today's track: the same for everyone on the same date (20261226), with no server. */
  public static Level daily(int date) {
    Random R = seeded(date); for (int i = 0; i < 9; i++) R.next(); double h = .25 + .6 * R.next(); ArrayList<Integer> bag = new ArrayList<Integer>(); for (int i = 0; i < 16; i++) bag.add(i); ArrayList<String> out = new ArrayList<String>(); out.add("flat 6");
    for (int i = 0; i < 7; i++) { int k = bag.remove((int) (R.next() * bag.size())); String s;
      switch (k) { case 0: s = "hill " + n(h, 50, 90) + " 30"; break; case 1: s = "jump " + n(h, 50, 92); break; case 2: s = "mud " + n(h, 34, 50) + " " + n(h, 0, 2); break; case 3: s = "water " + n(h, 34, 44) + " " + n(h, 38, 50); break; case 4: s = "rocks " + n(h, 26, 38); break; case 5: s = "logs " + n(h, 2, 4) + " " + n(h, 14, 8); break; case 6: s = "bridge"; break; case 7: s = "seesaw"; break; case 8: s = "gap " + n(h, 42, 52) + " " + n(h, 150, 220); break; case 9: s = "crumble " + n(h, 260, 400); break; case 10: s = "stones " + n(h, 3, 5) + " " + n(h, 28, 36); break; case 11: s = "lift " + n(h, 320, 400); break; case 12: s = "whoops 3 " + n(h, 8, 12); break; case 13: s = "step " + n(h, 14, 24) + "|flat 8"; break; case 14: s = "loose crate 6"; break; default: s = "to " + n(h, 100, 170) + " 34|drop " + n(h, 50, 80) + "|flat 14"; }
      out.add(s); out.add("cp"); }
    int w = (int) Math.floor(R.next() * 4); return new Level("طريق اليوم", w, .85 - h * .35, 0, 0, 0, false, false, join(out) + "|hill 50 28");
  }
  private Pieces() {}
}
