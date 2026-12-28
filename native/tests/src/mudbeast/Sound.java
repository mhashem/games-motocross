package mudbeast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/** Nobody listens in a test, so the engine sounds are measured: same as the browser's, no clicks, no clipping, pitch follows the engine and the resonances stay. */
final class Sound {
  private static final int R = Synth.RATE;
  static void all(String folder) throws Exception { same("native/tests/data/sounds.txt"); for (Motor.Kind k : Motor.KINDS) { long t = System.nanoTime(); k.make(); double ms = (System.nanoTime() - t) / 1e6; loops(k); steady(k); ride(k, folder); System.out.printf("     loops made in %.0f ms%n", ms); } Tour.all(folder); Play.sound(); }

  // ---- the script every kind rides, the same as in tools/sounds.mjs: idle, pull through the gears, shut the gas, jump with the gas held, land, idle
  static final double LONG = 9.3; static boolean gas(double t) { return t >= 1.3 && t < 5 || t >= 6.2 && t < 7.6; } static boolean ground(double t) { return t < 6.6 || t >= 7.9; }
  static double road(double t) { return t >= 6.6 && t < 7.9 ? .56 - (t - 6.6) * .12 : wheel(t); }
  static double wheel(double t) { if (t < 1.3) return 0; if (t < 5) { double u = 1 - (t - 1.3) / 3.7; return .98 * (1 - u * u); } if (t < 6.2) return .98 - (t - 5) * .45; if (t < 6.6) return .44 + (t - 6.2) * .3; if (t < 7.6) return 1; if (t < 7.9) return .8; return Math.max(0, .4 - (t - 7.9)); }

  /** Loops and engine behaviour, number by number, against the file the browser's code wrote. */
  static void same(String file) throws Exception {
    List<String> want = Files.readAllLines(Paths.get(file)); int n = 0; double worst = 0;
    for (String w : want) { if (w.isEmpty()) continue; String[] p = w.split(" "); boolean engine = p[0].equals("loop") || p[0].equals("ride"); Motor.Kind k = null; for (Motor.Kind q : Motor.KINDS) if (q.n.equals(p[1])) k = q; if (engine && k == null) { Check.fail("no such engine in Java: " + p[1]); continue; } double off = 0;
      if (p[0].equals("noise") || p[0].equals("once")) { int z = Integer.parseInt(p[1]); float[] l = p[0].equals("noise") ? Grit.loop(z) : Grit.hit(z); if (l.length != Integer.parseInt(p[2])) { Check.fail("length differs: " + w.substring(0, 20)); continue; } for (int i = 3; i < p.length; i++) off = Math.max(off, Math.abs(l[(int) ((i - 3) * 7919L % l.length)] - Double.parseDouble(p[i]))); }
      else if (p[0].equals("ears")) { int b = Integer.parseInt(p[1]), at = 2; Ears e = new Ears(Phys.BIKES[b].ears); Motor.Noise r = new Motor.Noise(4242 + b); for (int i = 0; i < 1500; i++) { scene(e, r, i); if (i % 25 == 10) for (double[] a : new double[][] {e.level, e.rate, e.hits}) for (double v : a) off = Math.max(off, Math.abs(v - Double.parseDouble(p[at++]))); } }
      else if (p[0].equals("loop")) { float[] l = Motor.loop(k, Integer.parseInt(p[2]), p[3].equals("1")); if (l.length != Integer.parseInt(p[4])) { Check.fail("loop length differs: " + w.substring(0, 40)); continue; } for (int i = 5; i < p.length; i++) off = Math.max(off, Math.abs(l[(int) ((i - 5) * 7919L % l.length)] - Double.parseDouble(p[i]))); }
      else { Motor m = new Motor(k); int at = 2; for (int i = 0; i < LONG * 60; i++) { double t = i / 60.0; m.go(1 / 60.0, road(t), wheel(t), gas(t), ground(t), false); if (i % 6 == 0) { double[] g = {m.rpm / 10000, m.load, m.vol, m.gear}; for (double v : g) off = Math.max(off, Math.abs(v - Double.parseDouble(p[at++]))); } } }
      worst = Math.max(worst, off); if (off > 2e-5) Check.fail("differs from the browser by " + off + ": " + w.substring(0, Math.min(40, w.length()))); n++; }
    System.out.printf("%d sounds and rides compared with the browser, largest difference %.7f%n", n, worst); if (n != Motor.KINDS.length * 15 + EarsData.SPECS.length + EarsData.ONES.length + 3) Check.fail("compared only " + n);
  }

  /** Numbers as the physics could give them, but wilder. The same in tools/sounds.mjs. */
  private static double u(Motor.Noise r) { return (r.next() + 1) / 2; }
  static void scene(Ears e, Motor.Noise r, int i) { double[] I = e.in; if (i % 20 == 0) { boolean fly = r.next() < -.3; for (int w = 0; w < 18; w += 9) { I[w] = fly ? 0 : 130 * u(r); I[w + 1] = 14 * r.next(); I[w + 2] = 8 * r.next() * u(r); I[w + 3] = Math.min(9, Math.floor(10 * u(r))); I[w + 4] = .1 + .15 * u(r); I[w + 5] = Math.max(0, r.next()); I[w + 6] = 3 * r.next(); I[w + 7] = Math.max(0, r.next()); I[w + 8] = Math.max(0, 500 * r.next()); } I[18] = 18 * u(r); I[19] = 56; I[20] = 13; } if (i % 50 == 25) { double v = u(r); e.splash(v, r.next() > .7); } e.step(1 / 120.0); }

  static void loops(Motor.Kind k) {
    double lo = 99, hi = -99, seam = 0, peak = 0, share = 1;
    for (int i = 0; i < Motor.LAYERS * 2; i++) { float[] l = k.loops()[i]; int n = l.length; double sum = 0, step = 0; for (int j = 0; j < n; j++) { sum += l[j] * l[j]; peak = Math.max(peak, Math.abs(l[j])); if (j > 0) step = Math.max(step, Math.abs(l[j] - l[j - 1])); }
      double db = 10 * Math.log10(sum / n), join = Math.abs(l[0] - l[n - 1]) / step, bend = Math.abs(l[1] - 2 * l[0] + l[n - 1]) / (step * 2); seam = Math.max(seam, Math.max(join, bend)); lo = Math.min(lo, db); hi = Math.max(hi, db); double[] p = power(l, 0, 15); double all = 0, up = 0; for (int f = 1; f < p.length; f++) { all += p[f]; if (f * (double) R / 32768 > 200) up += p[f]; } share = Math.min(share, up / all); }
    System.out.printf("%-12s loops: loudness %.1f to %.1f dB, peak %.2f, step at the seam %.2f of the largest inside, energy over 200 Hz at least %.0f%%%n", k.n, lo, hi, peak, seam, share * 100);
    if (hi - lo > 5) Check.fail(k.n + ": loops differ by " + (hi - lo) + " dB"); if (peak > .95) Check.fail(k.n + ": a loop peaks at " + peak); if (seam > .8) Check.fail(k.n + ": a click where a loop closes"); if (share < .75) Check.fail(k.n + ": too deep for a phone, " + share);
  }

  /** Held at one rpm after another, also between the loops: the firing rate must be right and the resonances must not move. */
  static void steady(Motor.Kind k) {
    double[] first = null; double pitch = 0, move = 0, lo = 99, hi = -99, beat = 1; int n = 0;
    for (double rpm = k.idle * 1.05; rpm < k.top; rpm *= 1.13, n++) { float[] raw = hold(k, rpm, 1), s = beats(raw); double per = 120.0 * R / rpm, best = -1, at = 0, zero = 0; for (int j = 0; j < 40000; j++) zero += s[j] * s[j]; double power = 0; for (float v : raw) power += v * v;
      for (int lag = (int) (per * .7); lag < per * 1.45; lag++) { double c = 0; for (int j = 0; j < 40000; j++) c += s[j] * s[j + lag]; if (c > best) { best = c; at = lag; } }
      pitch = Math.max(pitch, Math.abs(at / per - 1)); beat = Math.min(beat, best / zero); double db = 10 * Math.log10(power / raw.length); lo = Math.min(lo, db); hi = Math.max(hi, db); double[] e = shape(raw); if (System.getenv("SOUND") != null) System.out.printf("  %.0f rpm: repeats %.2f, off %.3f, %.1f dB%n", rpm, best / zero, at / per - 1, db); if (first == null) first = e; else move = Math.max(move, Math.abs(shift(first, e))); }
    // the old way, for comparison: the idle loop played faster
    double tape = 0; { float[] l = k.loops()[0], s = new float[R * 2]; for (int j = 0; j < s.length; j++) s[j] = l[(int) (j * 2L % l.length)]; tape = shift(first, shape(s)); }
    System.out.printf("%-12s %d speeds: firing rate off by at most %.1f%%, repeats itself by %.2f or more, loudness %.1f to %.1f dB, resonances moved at most %.0f%% while the rpm rose %.1f times (played like a tape at 2x they move %.0f%%)%n", k.n, n, pitch * 100, beat, lo, hi, (Math.pow(2, move) - 1) * 100, k.top / k.idle, (Math.pow(2, tape) - 1) * 100);
    if (pitch > .03) Check.fail(k.n + ": the pitch does not follow the engine"); if (move > .17) Check.fail(k.n + ": the resonances move with the rpm, " + move + " octaves"); if (tape < .7) Check.fail(k.n + ": the resonance measure is blind"); if (hi - lo > 5) Check.fail(k.n + ": loudness jumps between speeds"); if (beat < .2) Check.fail(k.n + ": only noise, no engine");
  }
  private static float[] hold(Motor.Kind k, double rpm, double load) { Synth s = new Synth(); Motor m = new Motor(k); m.rpm = rpm; m.load = load; m.vol = 1; s.motor(m, 0, true); float[] b = new float[R * 2]; s.render(b, R / 2); s.render(b, b.length); return b; }
  /** How strongly it sounds from moment to moment: the beat of the firings, without the tone inside each. */
  private static float[] beats(float[] s) { float[] o = new float[s.length]; double a = 0, b = 0, m = 0; for (float v : s) m += Math.abs(v) / s.length; for (int i = 0; i < s.length; i++) { a += (Math.abs(s[i]) - m - a) * .04; b += (a - b) * .04; o[i] = (float) b; } return o; }
  /** The outline of the spectrum in dB from 200 to 4000 Hz, 24 points an octave, wide enough to pass over single harmonics. */
  private static double[] shape(float[] s) {
    double[] p = null; for (int w = 0; w < 4; w++) { double[] q = power(s, w * 16000, 15); if (p == null) p = q; else for (int i = 0; i < q.length; i++) p[i] += q[i]; } double[] e = new double[104]; double hz = R / 32768.0, mean = 0;
    for (int i = 0; i < e.length; i++) { double f = 200 * Math.pow(2, i / 24.0), a = 0, wide = 60 + f * .12; int n = 0; for (int j = (int) ((f - wide) / hz); j <= (f + wide) / hz; j++, n++) a += p[j]; e[i] = 10 * Math.log10(a / n + 1e-12); mean += e[i] / e.length; } for (int i = 0; i < e.length; i++) e[i] -= mean; return e;
  }
  /** How many octaves b must slide to lie on a. */
  private static double shift(double[] a, double[] b) { double best = 1e9; int at = 0; for (int d = -30; d <= 30; d++) { double s = 0; int n = 0; for (int i = 0; i < a.length; i++) if (i + d >= 0 && i + d < b.length) { double x = a[i] - b[i + d]; s += x * x; n++; } if (s / n < best) { best = s / n; at = d; } } return at / 24.0; }

  static void ride(Motor.Kind k, String folder) throws Exception {
    Synth s = new Synth(); Motor m = new Motor(k); int f = R / 60, frames = (int) Math.round(LONG * 60); float[] b = new float[f], all = new float[f * (frames + 30)]; double peak = 0, start = 0, jump = 0, most = 0; StringBuilder rpm = new StringBuilder(); int cuts = 0; double was = 0; long t0 = System.nanoTime();
    for (int i = 0; i < frames + 30; i++) { double t = i / 60.0; if (i < frames) m.go(1 / 60.0, road(t), wheel(t), gas(t), ground(t), false); s.motor(m, m.pop, i < frames); s.render(b, f); System.arraycopy(b, 0, all, i * f, f); if (i % 30 == 0 && i < frames) rpm.append(Math.round(m.rpm / 100) / 10.0).append(' '); if (t > 6.6 && t < 7.6 && m.load < .5 && was >= .5) cuts++; was = m.load; }
    double cost = (System.nanoTime() - t0) / 1e9 / (all.length / (double) R); for (float[] l : k.loops()) for (int j = 1; j < l.length; j++) most = Math.max(most, Math.abs(l[j] - l[j - 1]));
    for (int i = 1; i < all.length; i++) { if (i < f * frames) peak = Math.max(peak, Math.abs(all[i])); if (i < 45) start = Math.max(start, Math.abs(all[i])); jump = Math.max(jump, Math.abs(all[i] - all[i - 1])); } double rest = 0; for (int i = f * (frames + 15); i < all.length; i++) rest = Math.max(rest, Math.abs(all[i]));
    System.out.printf("%-12s ride: rpm in thousands %s| peak %.2f, largest step %.2f, limiter cuts in the air %d, takes %.1f%% of one processor%n", k.n, rpm, peak, jump, cuts, cost * 100);
    if (peak > .97) Check.fail(k.n + ": clips, " + peak); if (start > .02) Check.fail(k.n + ": starts with a click, " + start); if (jump > most * 1.6) Check.fail(k.n + ": a click, step of " + jump + " against " + most); if (rest != 0) Check.fail(k.n + ": still sounds after the ride, " + rest); if (cuts < 4 && k.gears.length > 0) Check.fail(k.n + ": the limiter does not stutter");
    if (folder != null) { new File(folder).mkdirs(); wav(folder + "/" + k.n + ".wav", all, f * frames + R / 10); }
  }
  static void wav(String name, float[] s, int n) throws Exception { ByteBuffer b = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN); b.put("RIFF".getBytes("US-ASCII")).putInt(36 + n * 2).put("WAVEfmt ".getBytes("US-ASCII")).putInt(16).putShort((short) 1).putShort((short) 1).putInt(R).putInt(R * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes("US-ASCII")).putInt(n * 2); for (int i = 0; i < n; i++) b.putShort((short) Math.round(s[i] * 32767)); ByteArrayOutputStream o = new ByteArrayOutputStream(); o.write(b.array()); Files.write(Paths.get(name), o.toByteArray()); }

  /** Power at each frequency of 2^bits samples from a place on, going round if the sound is shorter. */
  static double[] power(float[] s, int from, int bits) {
    int n = 1 << bits; double[] re = new double[n], im = new double[n]; for (int i = 0; i < n; i++) { int j = Integer.reverse(i) >>> 32 - bits; re[j] = s[(from + i) % s.length] * (.5 - .5 * Math.cos(2 * Math.PI * i / n)); }
    for (int h = 1; h < n; h *= 2) { double wr = Math.cos(Math.PI / h), wi = -Math.sin(Math.PI / h); for (int i = 0; i < n; i += h * 2) { double cr = 1, ci = 0; for (int j = i; j < i + h; j++) { double xr = re[j + h] * cr - im[j + h] * ci, xi = re[j + h] * ci + im[j + h] * cr; re[j + h] = re[j] - xr; im[j + h] = im[j] - xi; re[j] += xr; im[j] += xi; double c = cr * wr - ci * wi; ci = cr * wi + ci * wr; cr = c; } } }
    double[] p = new double[n / 2]; for (int i = 0; i < n / 2; i++) p[i] = re[i] * re[i] + im[i] * im[i]; return p;
  }
}
