package mudbeast;

import java.util.ArrayList;
import java.util.Arrays;

/** The sounds of the ride, played by the real mixer from real rides and measured: nobody listens in a test. With a folder it also writes a tour of all grounds and a ride through a level, to listen to. */
final class Tour {
  private static final int R = Synth.RATE, F = R / 60; private static final double D = 1 / 120.0;
  /** What one ride sounds like. what: 1 engine, 2 sounds of the ride, 4 coins and falls. */
  static final class Tape { final Synth s = new Synth(); final int what; float[] all = new float[R * 4]; int n; double loudest; Tape(int what) { this.what = what; }
    void frame(Engine e, int coins, boolean fell) { if ((what & 4) != 0 && coins > 0) s.beep(coins > 1 ? 620 : 750, coins > 1 ? 1700 : 1350, coins > 1 ? .2 : .12, false); if ((what & 4) != 0 && fell) { s.beep(220, 50, .4, true); s.thump(.35, 900, .45); } if ((what & 1) != 0) s.motor(e.motor, e.pop(), true); if ((what & 2) != 0) s.ride(e.ears, true); render(F); }
    void render(int k) { float[] b = new float[k]; s.render(b, k); if (n + k > all.length) all = Arrays.copyOf(all, all.length * 2); System.arraycopy(b, 0, all, n, k); n += k; for (float v : b) loudest = Math.max(loudest, Math.abs(v)); }
    float[] cut() { return Arrays.copyOf(all, n); } }
  /** Loudness of what is over 300 Hz, four times as steep as a small loudspeaker's own loss. */
  static double[] ear(float[] s) { double[] o = new double[s.length]; double k = 1 - Math.exp(-2 * Math.PI * 300 / R), a = 0, b = 0; for (int i = 0; i < s.length; i++) { double v = s[i]; a += (v - a) * k; v -= a; b += (v - b) * k; o[i] = v - b; } return o; }
  static double loud(double[] s, int from, int to) { double p = 0; for (int i = from; i < to; i++) p += s[i] * s[i]; return Math.sqrt(p / Math.max(1, to - from)); }
  static double db(double v) { return 20 * Math.log10(v + 1e-9); }

  static final String[][] STOPS = {{"hard", "5", "flat 500 0"}, {"grass", "0", "flat 500 0"}, {"snow", "3", "flat 500 0"}, {"rock", "5", "slope 0 500 rock"}, {"scree", "5", "slope 0 500 scree"}, {"mud", "5", "slope 0 500 mud"}, {"sand", "5", "slope 0 500 sand"}, {"ice", "5", "slope 0 500 ice"}, {"water", "5", "flat 40 0|water 300 34|flat 60 0"}, {"wood", "5", "flat 30 0|bridge|bridge|bridge|bridge|bridge|bridge|flat 60 0"}};
  /** Rolling, full gas, rolling out, full brake. */
  static void lap(String[] g, int bike, double seconds, Tape... tapes) {
    Bot b = new Bot(Check.BIKES.all[bike]); Level l = new Level(); l.n = g[0]; l.w = Integer.parseInt(g[1]); l.p = g[2]; l.help = 1; l.seed = 1; b.start(l, 1); Engine e = b.e; e.rnd = new Tele.Dice(1); double x = g[0].equals("water") ? 700 : g[0].equals("wood") ? 480 : 2000; Tele.place(e, new double[] {x, 0, 0, 4, 0, 0}); for (Tape t : tapes) if ((t.what & 2) != 0) t.s.ride(e.ears, true);
    for (int i = 0; i < seconds * 120; i++) { double t = i * D; e.key.gas = t > .8 && t < (g[0].equals("wood") ? 1.3 : 2.6); e.key.brake = t > 3.4; e.step(D, true); if (i % 2 == 1) for (Tape p : tapes) p.frame(e, 0, false); } }

  static void all(String folder) throws Exception {
    long t0 = System.nanoTime(); Grit.make(); System.out.printf("sounds of the ride: %d made in %.0f ms, %.1f MB%n", Grit.made().length, (System.nanoTime() - t0) / 1e6, size() / 1e6);
    grounds(); beside(); full(); clicks(); pause(); cost(); same(); if (folder != null) { tour(folder); level(folder, 8, 6); }
  }

  // ---- the sounds alone, as a small loudspeaker plays them: only what is over 300 Hz
  /** The outline from 315 to 6300 Hz in thirds of an octave, dB of the whole. */
  private static double[] shape(float[] l) { double[] p = Sound.power(l, 0, 15), o = new double[14]; double all = 0; for (int i = 0; i < 14; i++) { double f = 315 * Math.pow(2, i / 3.0); int from = (int) Math.round(f * Math.pow(2, -1 / 6.0) * 32768 / Grit.RATE), to = (int) Math.round(f * Math.pow(2, 1 / 6.0) * 32768 / Grit.RATE); for (int j = from; j < to; j++) o[i] += p[j]; all += o[i]; } for (int i = 0; i < 14; i++) o[i] = Math.max(-30, 10 * Math.log10(o[i] / all)); return o; }
  private static double apart(double[] a, double[] b) { double s = 0; for (int i = 0; i < a.length; i++) s += (a[i] - b[i]) * (a[i] - b[i]); return Math.sqrt(s / a.length); }
  /** Each ground must be told apart by its colour alone. In one band an ear notices about 1.5 dB; asked is twice that as the mean over all bands (measured: 3.6 or more). */
  private static void grounds() {
    String[] what = {"rolling", "sliding", "landing"}; int[] from = {0, 10, EarsData.SPECS.length}; double low = 1;
    for (int w = 0; w < 3; w++) { double least = 99; String at = ""; double[][] s = new double[10][]; for (int i = 0; i < 10; i++) s[i] = shape(Grit.made()[from[w] + i]); for (int i = 0; i < 10; i++) for (int j = 0; j < i; j++) { double d = apart(s[i], s[j]); if (d < least) { least = d; at = TeleFields.GROUNDS[j] + " and " + TeleFields.GROUNDS[i]; } } double limit = 3; System.out.printf("%s: the two grounds most alike over 300 Hz are %s, %.1f dB apart%n", what[w], at, least); if (least < limit) Check.fail(what[w] + ": " + at + " sound alike, " + least + " dB"); }
    for (int k = 0; k < Grit.made().length; k++) { float[] l = Grit.made()[k]; double[] p = Sound.power(l, 0, 15); double all = 0, up = 0, sharp = 0, peak = 0, most = 0; for (int f = 1; f < p.length; f++) { double hz = f * (double) Grit.RATE / 32768; all += p[f]; if (hz > 300) up += p[f]; if (hz > 7000) sharp += p[f]; } for (int i = 0; i < l.length; i++) { peak = Math.max(peak, Math.abs(l[i])); if (i > 0) most = Math.max(most, Math.abs(l[i] - l[i - 1])); } low = Math.min(low, up / all); String id = k < Ears.N ? EarsData.IDS[k] : EarsData.HITS[k - Ears.N];
      if (up / all < (k < Ears.N ? .75 : .45)) Check.fail(id + ": only " + up / all + " of it is over 300 Hz"); if (sharp / all > .1) Check.fail(id + ": shrill, " + sharp / all + " of it over 7 kHz"); if (peak > .92) Check.fail(id + ": peaks at " + peak); if (k < Ears.N ? Math.abs(l[0] - l[l.length - 1]) > most * .8 : Math.abs(l[0]) > .01 || Math.abs(l[l.length - 1]) > .001) Check.fail(id + ": a click at its ends"); }
    System.out.printf("of every sound at least %.0f%% is over 300 Hz%n", low * 100);
  }
  /** The engine stays on top, and the coin as clear as before. */
  private static void beside() {
    System.out.println("engine and ride over 300 Hz, dB: rolling | full gas | rolling out | full brake. Peak of everything, of the engine alone. Coin over the rest in its band: before, now");
    for (String[] g : STOPS) { Tape en = new Tape(1), ri = new Tape(2), both = new Tape(3); lap(g, 3, 4.4, en, ri, both); double[] a = ear(en.cut()), b = ear(ri.cut()), c = coin(g); double[][] parts = {{.4, .8}, {1.0, g[0].equals("wood") ? 1.3 : 2.6}, {2.9, 3.4}, {3.5, 4.1}}; /* on the bridges the gas is let go sooner, see lap() */ StringBuilder s = new StringBuilder(); double over = 99; for (int i = 0; i < 4; i++) { double e = db(loud(a, (int) (parts[i][0] * R), (int) (parts[i][1] * R))), v = db(loud(b, (int) (parts[i][0] * R), (int) (parts[i][1] * R))); s.append(String.format("%6.1f %6.1f |", e, v)); if (i == 1) over = e - v; }
      System.out.printf("%-7s %s %.2f %.2f | %.1f %.1f%n", g[0], s, both.loudest, en.loudest, c[0], c[1]); if (over < 4) Check.fail(g[0] + ": on full gas the engine is only " + over + " dB over the ride"); if (c[1] < c[0] - 1) Check.fail(g[0] + ": the coin is harder to hear by " + (c[0] - c[1]) + " dB"); if (ri.loudest < .02) Check.fail(g[0] + ": nothing to hear"); }
  }
  private static Motor held(Motor.Kind k, double rpm) { Motor m = new Motor(k); m.rpm = rpm; m.load = 1; m.vol = 1; return m; }
  /** Everything at once, louder than any ride: nothing may clip. */
  private static void full() {
    double top = 0, lone = 0; for (Motor.Kind k : Motor.KINDS) { Tape t = new Tape(7), one = new Tape(1); Ears e = new Ears(Phys.BIKES[0].ears); Motor m = held(k, k.top * .97); one.s.motor(m, 0, true); one.render(R / 2); lone = Math.max(lone, one.loudest); t.s.motor(m, 0, true); t.s.ride(e, true); t.render(R / 4); for (int i = 0; i < Ears.N; i++) e.level[i] = EarsData.MOST / Math.sqrt(Ears.N) * 1.5;
      e.hits[Ears.HARD] = e.hits[Ears.STOP] = e.hits[Ears.SPLASH] = 1; for (int g = 0; g < 10; g++) { e.hits[Ears.LANDS]++; e.hits[Ears.WHERE] = g; e.hits[Ears.STOPS]++; e.hits[Ears.SPLASHES]++; t.s.motor(m, 1, true); t.s.ride(e, true); t.s.beep(750, 1350, .12, false); t.s.beep(220, 50, .4, true); t.s.thump(.35, 900, .45); t.render(R / 8); } top = Math.max(top, t.loudest); }
    System.out.printf("everything at once: peak %.2f, the engine alone %.2f%n", top, lone); if (top > .985) Check.fail("clips when everything sounds at once: " + top);
  }
  /** The most of what a click is made of: the third difference between samples. It passes very high sounds, of which ours have next to nothing, more than 20 times as well as those of 5 kHz and below. */
  private static double snap(float[] s, int from, int to) { double m = 0; for (int i = Math.max(3, from); i < to; i++) m = Math.max(m, Math.abs(s[i] - 3.0 * s[i - 1] + 3.0 * s[i - 2] - s[i - 3])); return m; }
  /** Each endless sound switched on and off, suddenly and at its loudest: no edge may be sharper than those inside the sound itself. */
  private static void clicks() {
    double worst = 0; String at = ""; for (int k = 0; k < Ears.N; k++) { Ears e = new Ears(Phys.BIKES[0].ears); Tape on = new Tape(2), cut = new Tape(2); e.level[k] = .4; on.s.ride(e, true); on.render(R * 2); e.rate[k] = .82; double own = snap(on.cut(), R / 10, on.n); e.rate[k] = 1.24; for (int i = 0; i < 120; i++) { e.level[k] = i / 7 % 2 == 0 ? .4 : 0; e.rate[k] = i / 11 % 2 == 0 ? 1 : .82; cut.s.ride(e, true); cut.render(F); } double j = snap(cut.cut(), 1, cut.n) / own; if (j > worst) { worst = j; at = EarsData.IDS[k]; } }
    System.out.printf("switched on and off: the sharpest edge is %.2f of the sharpest inside the sound (%s)%n", worst, at); if (worst > 1.3) Check.fail("a click when " + at + " starts or stops: " + worst);
  }
  /** The pause in the middle of everything: silent within 20 ms, for good, and without a click. */
  private static void pause() {
    double longest = 0, step = 0; for (int w = 0; w < 3; w++) { Tape t = new Tape(7); Ears e = new Ears(Phys.BIKES[3].ears); Motor m = held(Motor.MOTO450, 8000); t.s.ride(e, true); for (int i = 0; i < 20; i++) { e.level[0] = e.level[15] = .3; if (i == 18) { e.hits[Ears.LANDS]++; e.hits[Ears.HARD] = 1; e.hits[Ears.SPLASHES]++; e.hits[Ears.SPLASH] = 1; t.s.beep(620, 1700, .2, false); } t.s.motor(m, 0, true); t.s.ride(e, true); t.render(F); }
      int from = t.n; double own = snap(t.all, from - F * 10, from); if (w == 0) t.s.hush(); else if (w == 1) t.s.mute = true; else { t.s.hush(); t.s.hush(); } for (int i = 0; i < 60; i++) { t.render(F); if (i > 1) { t.s.motor(m, .8, false); t.s.ride(e, false); } } int last = from; for (int i = from; i < t.n; i++) if (t.all[i] != 0) last = i; longest = Math.max(longest, (last - from) * 1000.0 / R); step = Math.max(step, snap(t.all, from, t.n) / own); if (!t.s.silent()) Check.fail("after the pause the mixer still has something to play"); }
    System.out.printf("pause: silent after %.0f ms, sharpest edge %.2f of the sharpest before it%n", longest, step); if (longest > 20) Check.fail("sounds go on after the pause for " + longest + " ms"); if (step > 1.1) Check.fail("a click at the pause: " + step);
  }
  /** Time and memory. */
  private static void cost() {
    double[] time = new double[2]; for (int turn = 0; turn < 3; turn++) for (int w = 0; w < 2; w++) { Tape t = new Tape(w == 0 ? 1 : 3); Ears e = new Ears(Phys.BIKES[0].ears); Motor m = held(Motor.MOTO450, 8000); for (int k : new int[] {0, 5, 10, 15, 20, 21, 22}) e.level[k] = .15; float[] b = new float[F]; long a = System.nanoTime(); for (int i = 0; i < 1200; i++) { t.s.motor(m, 0, true); if (w > 0) t.s.ride(e, true); t.s.render(b, F); } time[w] = (System.nanoTime() - a) / 1e9 / 20 * 100; }
    Bot b = new Bot(Check.BIKES.all[3]); b.start(Data.LEVELS[8].copy(), 1); b.ride(5); Synth s = new Synth(); s.ride(b.e.ears, true); float[] out = new float[F]; com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean(); long id = Thread.currentThread().getId(), had = 0, ns = 0; int N = 100000;
    for (int turn = 0; turn < 4; turn++) { long m0 = mx.getThreadAllocatedBytes(id), t0 = System.nanoTime(); for (int i = 0; i < N; i++) b.e.listen(D, true); ns = System.nanoTime() - t0; for (int i = 0; i < 2000; i++) { s.ride(b.e.ears, true); s.render(out, F); } had = mx.getThreadAllocatedBytes(id) - m0; }
    System.out.printf("mixing takes %.2f%% of one processor with the engine alone, %.2f%% with seven sounds of the ride. Listening to the physics: %.0f ns a step, %d bytes of memory in %d steps and 2000 frames%n", time[0], time[1], ns / (double) N, had, N); if (had > 4096) Check.fail("listening takes memory: " + had + " bytes");
  }
  /** How loud a bike is must never touch how it rides: the same rides with other numbers, to the last bit. */
  private static void same() throws Exception {
    int n = 0; for (Tele.Scenario s : Tele.read(Tele.current())) { if (!s.has(Check.BIKES.all[3].ph.id)) continue; double[] my = Phys.BIKES[3].ears, was = my.clone(); ArrayList<float[]> a = new ArrayList<float[]>(), b = new ArrayList<float[]>(); Tele.run(s, 3, false, a, new StringBuilder()); for (int i = 0; i < my.length; i++) my[i] = i * .37 + .01; Tele.run(s, 3, false, b, new StringBuilder()); System.arraycopy(was, 0, my, 0, my.length); boolean ok = a.size() == b.size(); for (int i = 0; ok && i < a.size(); i++) ok = Arrays.equals(a.get(i), b.get(i)); if (!ok) Check.fail("the ride " + s.id + " changes with the loudness of the bike"); n++; }
    System.out.println(n + " rides with other loudness: the same to the last bit"); if (n < 20) Check.fail("only " + n + " rides");
  }

  /** A coin in the middle of full gas on every ground: how far it stands out of everything else in its own band, 700 to 1400 Hz, before these sounds and with them. */
  static double[] coin(String[] g) { double[] out = new double[2]; for (int w = 0; w < 2; w++) { Tape with = new Tape(w == 0 ? 5 : 7), only = new Tape(4); for (final Tape t : new Tape[] {with, only}) { final int[] n = {0}; Bot b = new Bot(Check.BIKES.all[3]); Level l = new Level(); l.n = g[0]; l.w = Integer.parseInt(g[1]); l.p = g[2]; l.help = 1; l.seed = 1; b.start(l, 1); Tele.place(b.e, new double[] {g[0].equals("water") ? 700 : g[0].equals("wood") ? 480 : 2000, 0, 0, 4, 0, 0}); for (int i = 0; i < 300; i++) { b.e.key.gas = i > 60; b.e.step(D, true); if (i % 2 == 1) t.frame(b.e, i > 120 && i % 60 == 1 ? 1 : 0, false); } }
      double[] a = band(with.cut()), c = band(only.cut()); double s = 0, m = 0; for (int i = 121; i < 300; i++) if (i % 60 == 1) { int at = i / 2 * F; for (int j = at; j < at + R / 16; j++) { m += (a[j] - c[j]) * (a[j] - c[j]); s += c[j] * c[j]; } } out[w] = 10 * Math.log10(s / m); } return out; }
  private static double[] band(float[] s) { double[] o = new double[s.length]; double lo = 1 - Math.exp(-2 * Math.PI * 700 / R), hi = 1 - Math.exp(-2 * Math.PI * 1400 / R), a = 0, b = 0, c = 0, d = 0; for (int i = 0; i < s.length; i++) { double v = s[i]; a += (v - a) * lo; v -= a; b += (v - b) * lo; v -= b; c += (v - c) * hi; d += (c - d) * hi; o[i] = d; } return o; }
  private static double size() { double n = 0; for (float[] l : Grit.made()) n += l.length * 4; return n; }

  static void tour(String folder) throws Exception { Tape t = new Tape(3); StringBuilder s = new StringBuilder(); for (String[] g : STOPS) { s.append(String.format("%s %d:%04.1f, ", g[0], (int) (t.n / (double) R / 60), t.n / (double) R % 60)); lap(g, 3, 4.4, t); t.s.hush(); t.render(R * 35 / 100); } Sound.wav(folder + "/tour.wav", t.cut(), t.n); System.out.println("tour: " + s); }
  static void level(String folder, int i, int seed) throws Exception { final Bot b = new Bot(Check.BIKES.all[3]); final Tape t = new Tape(7); final int[] n = {0, 0, 0, 0, 0}; final StringBuilder log = new StringBuilder(); final double[] was = new double[7]; b.each = new Runnable() { @Override public void run() { double[] h = b.e.ears.hits; String at = String.format("%.1f", b.time); if (h[0] != was[0]) log.append(at).append(" land ").append(TeleFields.GROUNDS[(int) h[1]]).append(", "); if (h[5] != was[5]) log.append(at).append(" splash, "); if (b.e.ears.level[Ears.BRAKES] > 0) n[3]++; if (b.e.ears.level[Ears.BED] > 0) n[4]++; System.arraycopy(h, 0, was, 0, 7); if (++n[0] % 2 == 0) { t.frame(b.e, b.coins - n[1], b.falls > n[2]); n[1] = b.coins; n[2] = b.falls; } } };
    b.start(Data.LEVELS[i].copy(), seed); b.ride(60); System.out.printf("level %d: %.1f s, %d falls, finished %b, peak %.2f, braking %.1f s, water %.1f s: %s%n", i + 1, b.time, b.falls, b.over, t.loudest, n[3] / 120.0, n[4] / 120.0, log); Sound.wav(folder + "/level.wav", t.cut(), t.n); }
}
