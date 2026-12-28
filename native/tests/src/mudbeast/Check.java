package mudbeast;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Tests with no screen: tracks match the browser game, and an automatic rider can finish them.
 *   java -cp ... mudbeast.Check tracks | levels [shard/of] [seeds] | fit [shard/of] [tries] | climb | mountain | endless | extra | long [1/1] [seeds] | trails [shard/of] [seeds] | fair [shard/of] | bench | tyre | play | sound [folder for WAV files] | telemetry [scenarios] [folder for recordings]
 */
public final class Check {
  static int bad; static void fail(String s) { bad++; System.out.println((System.getenv("GITHUB_ACTIONS") != null ? "::error::" : "FAIL  ") + s); }
  static final Bikes BIKES = new Bikes(null); /** The motorcycles, which must finish everything. The quad after them has a table of what suits it: Fit. */ static final int EIGHT = 8;

  public static void main(String[] a) throws Exception {
    String m = a.length > 0 ? a[0] : "tracks"; int[] sh = {1, 1}; if (a.length > 1 && !m.equals("sound") && !m.equals("telemetry")) { String[] p = a[1].split("/"); sh = new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1])}; } int seeds = a.length > 2 && !m.equals("telemetry") ? Integer.parseInt(a[2]) : 2;
    if (m.equals("tracks")) tracks(a.length > 3 ? a[3] : "native/tests/data/golden.txt"); else if (m.equals("levels")) levels(sh, seeds); else if (m.equals("mountain")) mountain(sh); else if (m.equals("climb")) Climb.all(a.length > 3 ? a[3] : "native/tests/data/climb.txt"); else if (m.equals("fit")) fit(sh, a.length > 2 ? seeds : Fit.TRIES); else if (m.equals("endless")) endless(seeds); else if (m.equals("extra")) extra(); else if (m.equals("long")) longRide(a.length > 2 ? seeds : 1); else if (m.equals("play")) Play.all(); else if (m.equals("fair")) fair(sh); else if (m.equals("trails")) trails(sh, seeds); else if (m.equals("tyre")) TyreRig.all(a.length > 3 ? a[3] : "native/tests/data/tyres.txt"); else if (m.equals("bench")) Bench.all(a.length > 3 ? a[3] : "native/tests/data/bench.txt"); else if (m.equals("telemetry")) Tele.all(a.length > 1 ? a[1] : Tele.current(), a.length > 2 ? a[2] : "native/out/telemetry"); else if (m.equals("sound")) Sound.all(a.length > 1 ? a[1] : null); else { System.err.println("unknown: " + m); System.exit(2); }
    System.out.println(bad == 0 ? "all good" : bad + " problems"); System.exit(bad == 0 ? 0 : 1);
  }

  static void tracks(String file) throws Exception {
    List<String> want = Files.readAllLines(Paths.get(file)); int n = 0;
    for (String w : want) { if (w.isEmpty()) continue; String id = w.substring(0, w.indexOf(' ')); int k = id.equals("drawn") ? 0 : Integer.parseInt(id.replaceAll("\\D", "")); Level l = id.startsWith("level") ? Data.LEVELS[k] : id.startsWith("mountain") ? Pieces.mountain(k) : id.startsWith("daily") ? Pieces.daily(k) : id.startsWith("trail") ? Data.TRAILS[k] : Codes.level(Codes.fresh());
      Track t = new Track(l, null); long s = 0; int c = 0; for (double x = 0; x < t.end + 900; x += 35) { s = (s * 31 + Pieces.jsRound(t.hAt(x) * 100)) % 1000000007L; if (s < 0) s += 1000000007L; c++; }
      String got = id + " " + Math.round(t.end) + " " + c + " " + s + " " + t.obs.size() + " " + t.cps.size() + " " + t.pits.size() + " " + t.zones.size(); if (!got.equals(w)) fail("track differs from the browser: " + w + "  got " + got); n++; }
    System.out.println(n + " tracks compared with the browser game"); if (n < 152) fail("only " + n + " tracks compared");
    poses(file.replace("golden", "poses"));
    String run = Codes.ghost(1, 12.3, java.util.Arrays.asList(new double[] {250, 40, 0}, new double[] {300, 44, .2})); Codes.Ghost g = Codes.ghost(run); if (g.bike != 1 || Math.abs(g.t - 12.3) > 1e-9 || Math.abs(g.p.get(1)[0] - 300) > 1 || Math.abs(g.p.get(1)[2] - .2) > .01) fail("ghost code");
    for (int k = 0; k < Bikes.COUNT; k++) if (Codes.ghost(Codes.ghost(k, 5, new java.util.ArrayList<double[]>())).bike != k) fail("ghost code of bike " + k); try { Codes.ghost("9" + run.substring(1)); fail("a ghost on a bike that does not exist"); } catch (IllegalArgumentException e) { /* right */ }
    Codes.Drawing d = Codes.fresh(); if (!Codes.encode(Codes.decode(Codes.encode(d))).equals(Codes.encode(d))) fail("track code");
  }

  /** The drawn rider bends the same way in both games. */
  private static void poses(String file) throws Exception {
    int n = 0; double most = 0; for (String l : Files.readAllLines(Paths.get(file))) { String[] w = l.split(" "); Rider.Joints j = new Rider.Joints(); j.ride(BIKES.all[Integer.parseInt(w[0])].seat, Double.parseDouble(w[1]), Double.parseDouble(w[2]), .1); double[][] all = {j.hip, j.sh, j.head, j.el, j.hand, j.kn, j.ank, j.sh2, j.hip2, j.el2, j.hand2, j.kn2, j.ank2, {j.turn, j.ft}};
      for (int i = 0; i < 28; i++) most = Math.max(most, Math.abs(all[i / 2][i % 2] - Double.parseDouble(w[3 + i]))); n++; }
    System.out.printf("%d poses of the rider compared, at most %.4f px apart%n", n, most); if (n < 200 || most > .002) fail("the rider is drawn in another way than in the browser: run node tools/poses.mjs, and change web/rider.js and Rider.java together"); }

  /** The letter for so many tries: see web/fit.js. */
  private static char letter(int ok, int all, double falls) { return ok <= all * Fit.NO ? 'n' : ok >= all * Fit.YES && falls <= Fit.CALM ? 'y' : 'h'; }
  /** Measures again how the quad suits every level and every part of the mountain, and compares it with the table. */
  static void fit(int[] sh, int tries) {
    StringBuilder now = new StringBuilder(), far = new StringBuilder(); int k = Bikes.QUAD; long stars = 0;
    for (int i = 0; i < 100; i++) { if (i % sh[1] != sh[0] - 1) { now.append('.'); continue; } int ok = 0, falls = 0; double t = 0, best = 1e9; java.util.TreeMap<Integer, Integer> hard = new java.util.TreeMap<Integer, Integer>();
      for (int n = 0; n < tries; n++) { Bot b = new Bot(BIKES.all[k]); b.most = Fit.FALLS; b.start(Data.LEVELS[i].copy(), n * 31 + i * 7 + k + 1); if (b.ride(Fit.TIME)) { ok++; falls += b.falls; t += b.time; best = Math.min(best, b.time); } for (java.util.Map.Entry<Integer, Integer> h : b.hard.entrySet()) hard.put(h.getKey(), h.getValue() + (hard.containsKey(h.getKey()) ? hard.get(h.getKey()) : 0)); }
      double f = falls / (double) Math.max(1, ok); char c = letter(ok, tries, f); now.append(c); judge("level " + (i + 1) + " (" + Data.LEVELS[i].n + ")", Fit.QUAD_LEVELS.charAt(i), ok, tries, f); if (best <= Data.LEVELS[i].t) stars++; if (c != 'y' || Fit.QUAD_LEVELS.charAt(i) != 'y') System.out.printf(java.util.Locale.ROOT, "level %3d  %c  %d/%d finished, %.1f falls, %.0f s, best %.1f of %d; falls at flag: %s%n", i + 1, c, ok, tries, f, t / Math.max(1, ok), best, Data.LEVELS[i].t, hard); }
    for (int p = 0; p < 8; p++) { if (p % sh[1] != sh[0] - 1) { far.append('.'); continue; } int ok = 0, falls = 0, all = Math.min(tries, 4), flags = 1; for (int n = 0; n < all; n++) { Bot b = new Bot(BIKES.all[k]); b.most = Fit.FALLS; b.start(Pieces.mountain(p), n * 31 + p * 7 + k + 1); flags = b.e.tr.cps.size(); if (b.ride(6000)) { ok++; falls += b.falls; } else System.out.println("mountain part " + (p + 1) + ": " + b.where); }
      double f = falls / (double) Math.max(1, ok) / flags; far.append(letter(ok, all, f)); System.out.printf(java.util.Locale.ROOT, "mountain part %d  %d/%d finished, %.1f falls a camp%n", p + 1, ok, all, f); judge("mountain part " + (p + 1), Fit.QUAD_MOUNTAIN.charAt(p), ok, all, f); }
    System.out.println("levels:   " + now + "\nmountain: " + far + "\n" + stars + " levels finished within the target time by a rider who does not hurry");
  }
  /** A table made from 20 tries must not fail on the luck of the tries, but it must fail when the vehicle has become another: y at least 7 of 10 and at most twice the falls; n at most half; h neither all of them with few falls nor none at all. */
  private static void judge(String what, char said, int ok, int all, double falls) { boolean good = said == 'y' ? ok >= all * .7 && falls <= Fit.CALM * 2 : said == 'n' ? ok <= all * .5 : ok > 0 && (all < 8 || ok < all || falls > Fit.CALM / 2); /* four tries of a part of the mountain are too few to say that a hard one is easy */ if (!good) fail(what + ": the table in web/fit.js says " + said + " for the quad, but " + ok + " of " + all + " tries finished, with " + String.format("%.1f", falls) + " falls"); }

  /** The first three bikes ride every seed. The five newer ones ride once, and again only if they did not finish. */
  static void levels(int[] sh, int seeds) {
    for (int i = 0; i < 100; i++) { if (i % sh[1] != sh[0] - 1) continue; int ok = 0, all = 0; StringBuilder falls = new StringBuilder(); double best = 1e9;
      for (int k = 0; k < EIGHT; k++) { int mine = 0; String at = ""; for (int n = 0; n < seeds && (k < 3 || mine == 0); n++) { Bot b = new Bot(BIKES.all[k]); b.start(Data.LEVELS[i].copy(), n * 31 + i * 7 + k + 1); boolean f = b.ride(420); all++; if (f) { ok++; mine++; best = Math.min(best, b.time); } else at += b.where + " / "; falls.append(b.falls).append(','); } if (mine == 0) fail("level " + (i + 1) + " (" + Data.LEVELS[i].n + "), bike " + k + " never finished: " + at); }
      System.out.printf("%3d  %d/%d finished  falls %s  best %.1f (target %d)  %s%n", i + 1, ok, all, falls, best, Data.LEVELS[i].t, Data.LEVELS[i].n); if (ok < all * .6) fail("level " + (i + 1) + ": only " + ok + " of " + all + " finished"); if (best > Data.LEVELS[i].t * 1.7) fail("level " + (i + 1) + ": target time is out of reach, best " + best); }
  }
  /** The star for the time must be within reach of most bikes: a rider in a hurry gets up to 60 tries on each. */
  static void fair(int[] sh) {
    int[] miss = new int[EIGHT]; for (int i = 0; i < 100; i++) { if (i % sh[1] != sh[0] - 1) continue; int T = Data.LEVELS[i].t, ok = 0; StringBuilder no = new StringBuilder();
      for (int k = 0; k < EIGHT; k++) { boolean done = false; for (int n = 0; n < 60 && !done; n++) { Bot b = new Bot(BIKES.all[k]); b.quick = true; b.start(Data.LEVELS[i].copy(), 500 + n * 31 + i * 7 + k); done = b.ride(T) && b.time <= T; } if (done) ok++; else { miss[k]++; no.append(' ').append(BIKES.all[k].ph.id); } }
      if (no.length() > 0) System.out.println("level " + (i + 1) + ", target " + T + ": not in 60 tries with" + no); if (ok < 5) fail("level " + (i + 1) + ": only " + ok + " of " + EIGHT + " bikes beat the target time of " + T); }
    System.out.println("levels where a bike did not get the star for the time: " + java.util.Arrays.toString(miss));
  }
  /** The ground decides which bikes get up a mountain trail: those shown as able finish at least 4 of 5 rides, the others none in as many honest tries (20 falls at one flag). */
  static void trails(int[] sh, int seeds) {
    for (int i = 0; i < Data.TRAILS.length; i++) { if (i % sh[1] != sh[0] - 1) continue; Level l = Data.TRAILS[i]; StringBuilder row = new StringBuilder(); if (Integer.bitCount(l.can) < 2) fail("trail " + (i + 1) + " is for fewer than two bikes");
      for (int k = 0; k < Bikes.COUNT; k++) { int ok = 0; double t = 0, falls = 0; String at = ""; for (int n = 0; n < seeds; n++) { Bot b = new Bot(BIKES.all[k]); b.climb = true; b.most = 20; b.start(l.copy(), n * 31 + i * 7 + k + 1); if (b.ride(1200)) { ok++; t += b.time; falls += b.falls; } else at += b.where + " / "; }
        String id = BIKES.all[k].ph.id; row.append(String.format("%-20s", (l.can(k) ? "*" : " ") + id + " " + ok + "/" + seeds + (ok > 0 ? String.format(" %.0fs %.1f", t / ok, falls / ok) : ""))); if (l.can(k) ? ok < seeds * .8 : ok > 0) fail("trail " + (i + 1) + " (" + l.n + "): " + id + " should " + (l.can(k) ? "" : "not ") + "get up, and finished " + ok + " of " + seeds + ": " + at); }
      System.out.printf("%2d  %s%.0f m up  %s%n", i + 1, row, new Track(l, null).top / 50, l.n); }
  }
  static void mountain(int[] sh) { for (int p = 0; p < 8; p++) { if (p % sh[1] != sh[0] - 1) continue; for (int k : new int[] {0, 1, 2, 3 + p % 5}) { Bot b = new Bot(BIKES.all[k]); b.start(Pieces.mountain(p), p * 7 + k + 1); boolean f = b.ride(6000); System.out.printf("part %d  bike %d  %s  %.0f s  %d falls%n", p + 1, k, f ? "finished" : "STUCK", b.time, b.falls); if (!f) fail("mountain part " + (p + 1) + ", bike " + k + ": " + b.where); } } }
  static void endless(int seeds) { for (int k = 0; k < Bikes.COUNT; k++) for (int n = 0; n < (k < 3 ? seeds : 1); n++) { Bot b = new Bot(BIKES.all[k]); Level l = new Level(); l.n = "e"; l.w = (n * 3 + k) % 8; l.help = 1; l.endless = true; l.seed = n * 77 + k; b.start(l, n * 31 + k + 1); int still = 0; double last = 0; StringBuilder s = new StringBuilder(); for (int t = 60; t <= 1200; t += 60) { b.ride(t); double m = b.e.x() / 50; if (m - last < 5) still++; last = m; s.append((int) m).append(' '); } System.out.println("bike " + k + "  " + s + "m  " + b.falls + " falls  " + b.e.tr.obs.size() + " objects"); if (still > 3) fail("endless, bike " + k + " seed " + n + ": stuck for " + still + " minutes at " + b.where); if (b.e.tr.obs.size() > 400) fail("endless keeps " + b.e.tr.obs.size() + " objects"); } }
  /** Ten minutes of the endless road on every bike, looked at on every step: no bad number, no wheel out of its place, no unknown force; then drops on the belly. The same as `ride.mjs long`, where the limits are explained. Always the same rides. */
  static void longRide(int seeds) {
    long[] marks = new long[Bikes.COUNT]; for (int n = 0; n < seeds; n++) for (int k = 0; k < Bikes.COUNT; k++) { long mark = tenMinutes(k, n, true); if (n == 0) marks[k] = mark; }
    // the same rides once more, the other way round
    int same = 0; for (int k = Bikes.COUNT - 1; k >= 0; k--) { long again = tenMinutes(k, 0, false); if (again == marks[k]) same++; else fail("bike " + k + ": the same ride once more gave the mark " + Long.toHexString(again) + ", not " + Long.toHexString(marks[k]) + ". Something from outside the ride gets into it"); } System.out.println("the first " + Bikes.COUNT + " rides once more: " + same + " the same to the last bit");
    int ms = TeleFields.at("e_miss"); for (int k = 0; k < Bikes.COUNT; k++) { int drops = 0; double worst = 0; String at = "";
      for (int x = 800; x < 2600; x += 97) for (int turned = -150; turned <= 180; turned += 30) { Bot b = new Bot(BIKES.all[k]); Level l = new Level(); l.n = "drop"; l.p = "flat 30 0|rocks 30|step 20|logs 3 9|flat 30 0"; l.w = 5; l.help = .5; l.seed = 1; b.start(l, k + 1); Telemetry t = b.e.record(120, false); Tele.place(b.e, new double[] {x, 1, turned, 4, -6, 0});
        double last = 0; for (int i = 0; i < 120; i++) { b.e.step(1 / 120.0, true); double m = t.data[i * Telemetry.N + ms]; if (!(Math.abs(m - last) <= worst)) { worst = Math.abs(m - last); at = "place " + x + ", turned " + turned + ", step " + (i + 1); } last = m; } drops++; }
      System.out.printf("bike %d  dropped %d times, %.4f J%n", k, drops, worst); if (!(worst <= .03)) fail("bike " + k + ", dropped at " + at + ": " + worst + " J of motion in one step come from a force the recorder does not know"); }
  }
  /** One ride. Back comes a sum over places and speeds of every step, to the last bit. */
  private static long tenMinutes(int k, int n, boolean say) {
    long mark = 0; int[] felt = {TeleFields.at("x"), TeleFields.at("y"), TeleFields.at("angle"), TeleFields.at("vx"), TeleFields.at("vy"), TeleFields.at("turn")};
    int rt = TeleFields.at("rear_travel"), ft = TeleFields.at("front_travel"), ry = TeleFields.at("rear_tyre"), fy = TeleFields.at("front_tyre"), ms = TeleFields.at("e_miss"), bl = TeleFields.at("body_load");
    { Bot b = new Bot(BIKES.all[k]); Phys p = BIKES.all[k].ph; Level l = new Level(); l.n = "long"; l.w = (k + n) % 8; l.help = 1; l.endless = true; l.seed = k + 5 + n * 97; b.start(l, k + 5 + n * 1000); Telemetry t = b.e.record(240, true); double deep = 0, flat = 0, miss = 0, last = 0; int seen = 0, steps = 0, free = 0; String bad = "";
      for (int s = 2; s <= 600; s += 2) { b.ride(s); int rows = Math.min(t.count - seen, 240); for (int i = 0; i < rows; i++) { int o = t.row(t.rows() - rows + i); double[] d = t.data; for (int f : felt) { long v = Double.doubleToLongBits(d[o + f]); mark = mark * 31 + (v ^ v >>> 32); } for (int f = 0; f < Telemetry.N; f++) if ((Double.isNaN(d[o + f]) || Double.isInfinite(d[o + f])) && bad.isEmpty()) bad = TeleFields.NAMES[f] + " is no number at step " + d[o];
          free = d[o + bl] > 0 ? 0 : free + 1; if (free > 30) { deep = Math.max(deep, Math.max(Math.max(d[o + rt] - p.rear.travel, d[o + ft] - p.front.travel), -.01 - Math.min(d[o + rt], d[o + ft]))); flat = Math.max(flat, Math.max(d[o + ry], d[o + fy])); } miss = Math.max(miss, Math.abs(d[o + ms] - last)); last = d[o + ms]; } steps += rows; seen = t.count; }
      if (!say) return mark; System.out.printf("bike %d%s  %d steps, %.0f m, past the travel by at most %.0f mm, tyre squashed by %.0f mm, %.4f J, mark %x%n", k, n > 0 ? " seed " + n : "", steps, b.e.x() / 50, deep * 1000, flat * 1000, miss, mark); if (!bad.isEmpty()) fail("bike " + k + ": " + bad); if (steps < 70000) fail("bike " + k + ": only " + steps + " steps"); if (deep > .12) fail("bike " + k + ": a wheel was " + Math.round(deep * 1000) + " mm out of its place"); if (flat > .25) fail("bike " + k + ": a tyre was squashed by " + Math.round(flat * 1000) + " mm"); if (miss > .03) fail("bike " + k + ": " + miss + " J of motion in one step come from a force the recorder does not know"); }
    return mark;
  }
  private static boolean quad(Level l, long seed) { Bot b = new Bot(BIKES.all[Bikes.QUAD]); b.start(l, seed); return b.ride(300); }
  static void extra() {
    int own = 0, drawn = 0; for (int d = 20270101; d < 20270132; d++) { Bot b = new Bot(BIKES.all[d % EIGHT]); b.start(Pieces.daily(d), d % 997); if (!b.ride(300)) fail("daily " + d + ": " + b.where); if (quad(Pieces.daily(d), d % 997)) own++; else System.out.println("daily " + d + ": not on the quad"); } int done = 0, N = 40;
    for (int n = 0; n < N; n++) { U.Rnd R = new U.Rnd(n * 7919L + 3); Codes.Drawing d = new Codes.Drawing(); d.w = n % 8; double v = 24; for (int i = 0; i < Codes.NP; i++) { v = Math.max(3, Math.min(60, v + (R.next() - .5) * 9)); d.h[i] = (int) Math.round(v); } for (int i = 0; i < 6; i++) d.s.add(new int[] {"mwblrc".charAt((int) (R.next() * 6)), 14 + i * 21 + (int) (R.next() * 6)}); Bot b = new Bot(BIKES.all[n % EIGHT]); b.start(Codes.level(d), n + 1); if (b.ride(300)) done++; else System.out.println("drawing " + n + ": " + b.where); if (quad(Codes.level(d), n + 1)) drawn++; }
    System.out.println("31 daily tracks, " + done + "/" + N + " drawings finished"); if (done < N * .85) fail("only " + done + " of " + N + " drawings can be finished");
    // the quad need not suit everything (web/fit.js), so this is only told
    System.out.println("the quad finished " + own + " of the 31 daily tracks and " + drawn + " of " + N + " drawings");
  }
}
