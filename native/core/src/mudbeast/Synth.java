package mudbeast;

import java.util.ArrayList;
import java.util.Random;

/** Mixes all the sounds: the engine (see Motor), the sounds of the ride (see Ears and Grit), bursts of noise and beeps. The platform asks for samples from its own thread. */
public final class Synth {
  public static final int RATE = Motor.RATE;
  private static final int N = Motor.LAYERS, STEP = 32; private static final double ENGINE = .7;
  private static final class Voice { boolean noise, saw; double t, d, f0, f1, v, phase, lp, lp2; /** A sound from Grit, what it belongs to (a place in Ears.hits) and which one of those, and how loud it should be. */ float[] made; int kind, nth; double to; }
  private final ArrayList<Voice> on = new ArrayList<Voice>(); private final Random rnd = new Random(); public volatile boolean mute;
  // engine: what it should do (from the game's thread), and where the sound is now
  private Motor.Kind asked; private double toRpm, toLoad, toVol; private boolean want; private double rpm, load, loud, fire; private float[][] loops; private Motor.Kind kind; private final double[] was = new double[N * 2], now = new double[N * 2];

  // the sounds of the ride: how loud each endless one should be and is, how fast it runs, and where it is
  private static final int G = Ears.N, HITS = 7; /** Loudness of a landing, of the end of the travel, of a splash. */ private static final double LAND = .85, KNOCK = .5, SPLASH = .6; private final double[] toLevel = new double[G], toRate = new double[G], level = new double[G], rate = new double[G], place = new double[G]; private final int[] seen = new int[HITS]; private Ears heard; private boolean riding; /** Samples left in which a coin or another tone rings; the endless sounds step back for it, so it stays easy to hear. */ private int ring; private double back = 1;
  /** Everything that sounds now is fading out, quickly, and is then forgotten. */ private boolean closing; private double gate = 1;

  /** A tone sliding from one pitch to another. */
  public void beep(double from, double to, double d, boolean saw) { Voice v = new Voice(); v.f0 = from; v.f1 = to; v.d = d; v.saw = saw; v.v = .06; add(v); ring(d); }
  public void later(double f, double wait) { Voice v = new Voice(); v.f0 = v.f1 = f; v.d = .2; v.v = .06; v.t = -wait; add(v); }
  private synchronized void ring(double d) { ring = Math.max(ring, (int) ((d + .04) * RATE)); }
  /** A burst of noise: low for a thud, high for a splash. */
  public void thump(double d, double f, double loud) { Voice v = new Voice(); v.noise = true; v.d = d; v.f0 = f; v.f1 = f * .18; v.v = loud; add(v); }
  private synchronized void add(Voice v) { if (!mute && on.size() < 24) on.add(v); }
  /** Called once a frame with the engine at work and whether it should be heard. The first call for a kind of engine starts making its loops, on another thread; it is heard when they are ready. */
  public void motor(Motor m, double pop, boolean playing) { if (m.m.loops() == null) m.m.prepare(); hear(m, playing && !mute); if (playing && !mute && pop > 0) thump(.09, 1100, .55 * pop); }
  private synchronized void hear(Motor m, boolean playing) { asked = m.m; toRpm = m.rpm; toLoad = m.load; toVol = m.vol; want = playing; }
  /** Called once a frame with what the physics says about the other sounds, and whether they should be heard. */
  public void ride(Ears e, boolean playing) { if (Grit.made() == null) Grit.prepare(); listen(e, playing && !mute); }
  private synchronized void listen(Ears e, boolean playing) {
    boolean fresh = e != heard; heard = e; riding = playing; double[] h = e.hits; for (int k = 0; k < G; k++) { toLevel[k] = e.level[k] * EarsData.MIX; toRate[k] = e.rate[k]; }
    for (int k = Ears.LANDS; k <= Ears.SPLASHES; k += k == Ears.LANDS ? Ears.STOPS : 2) { int n = (int) h[k]; double v = k == Ears.LANDS ? h[Ears.HARD] * LAND : h[k + 1] * (k == Ears.STOPS ? KNOCK : SPLASH);
      if (n != seen[k] && !fresh && playing && Grit.made() != null) { Voice q = new Voice(); q.made = Grit.made()[G + (k == Ears.LANDS ? (int) h[Ears.WHERE] : k == Ears.STOPS ? 10 : 11)]; q.kind = k; q.nth = n; q.v = v; add(q); } seen[k] = n;
      for (int i = 0; i < on.size(); i++) { Voice q = on.get(i); if (q.made != null && q.kind == k && q.nth == n) q.to = v; } }
  }
  /** No engine and nothing left ringing: the platform may stop asking for samples. */
  public synchronized boolean silent() { if (closing || loud != 0 || want || riding || !on.isEmpty()) return false; for (double v : level) if (v != 0) return false; return true; }
  /** The ride was paused or the game left the screen: everything fades out within 15 ms, so there is no click, and nothing goes on after it. */
  public synchronized void hush() { want = riding = false; closing = true; }
  private void forget() { on.clear(); loud = 0; java.util.Arrays.fill(level, 0); closing = false; gate = 1; }

  public synchronized void render(float[] out, int n) {
    if (mute && (loud != 0 || !on.isEmpty())) closing = true; for (int i = 0; i < n; i += STEP) { engine(out, i, Math.min(STEP, n - i)); ground(out, i, Math.min(STEP, n - i)); }
    for (int i = 0; i < n; i++) { double s = out[i];
      for (int j = on.size() - 1; j >= 0; j--) { Voice v = on.get(j); v.t += 1.0 / RATE; if (v.t < 0) continue; if (v.made != null) { int p = (int) (v.phase += Grit.RATE / (double) RATE); if (p + 1 >= v.made.length) { on.remove(j); continue; } v.v += (v.to - v.v) * .006; s += (v.made[p] + (v.made[p + 1] - v.made[p]) * (v.phase - p)) * v.v; continue; } double q = v.t / v.d; if (q >= 1) { on.remove(j); continue; } double f = v.f0 * Math.pow(v.f1 / v.f0, q);
        if (v.noise) { double x = (rnd.nextDouble() * 2 - 1) * (1 - q) * (1 - q), c = 1 - Math.exp(-6.283 * f / RATE); v.lp += (x - v.lp) * c; v.lp2 += (v.lp - v.lp2) * c; s += v.lp2 * v.v * 1.6; } else { v.phase = (v.phase + f / RATE) % 1; double x = v.saw ? v.phase * 2 - 1 : 1 - 4 * Math.abs(v.phase - .5); s += x * v.v * Math.pow(.017, q); } }
      if (closing) { gate -= 1 / (.015 * RATE); if (gate <= 0) { forget(); java.util.Arrays.fill(out, i, n, 0); return; } s *= gate; }
      out[i] = s == 0 ? 0 : (float) Math.tanh(s * 1.1); }
  }
  /** A few samples of engine: the two loops nearest to the rpm, on and off the gas, all at the same firing, their loudness sliding from the last step's. */
  private void engine(float[] out, int from, int n) {
    java.util.Arrays.fill(out, from, from + n, 0); boolean go = want && asked != null && !mute; if (loud == 0) { if (!go || asked.loops() == null) return; kind = asked; loops = kind.loops(); rpm = toRpm; load = toLoad; java.util.Arrays.fill(was, 0); }
    go &= asked == kind; double c = n / (double) RATE; loud += ((go ? toVol : 0) - loud) * c / (go ? .03 : .018); if (!go && loud < 2e-4) loud = 0; if (go) { rpm += (toRpm - rpm) * c / .012; load += (toLoad - load) * c / .006; }
    double p = kind.place(rpm), hz = rpm / 120 / RATE; int k = Math.min(N - 2, (int) p); p -= k; for (int i = 0; i < N * 2; i++) now[i] = 0; double v = loud * ENGINE * (1 + 1.1 * p * (1 - p)); // two loops mixed are a little quieter than one
    now[k] = v * (1 - p) * load; now[k + 1] = v * p * load; now[N + k] = v * (1 - p) * (1 - load); now[N + k + 1] = v * p * (1 - load);
    for (int i = 0; i < N * 2; i++) { double g = was[i], add = (now[i] - g) / n; was[i] = now[i]; if (g == 0 && add == 0) continue; float[] l = loops[i]; int f = kind.firings(i % N), len = l.length; double per = len / (double) f, at = (fire % f) * per, by = hz * per;
      for (int j = 0; j < n; j++) { int q = (int) at; float a = l[q], b = l[q + 1 == len ? 0 : q + 1]; g += add; out[from + j] += (float) ((a + (b - a) * (at - q)) * g); at += by; if (at >= len) at -= len; } }
    fire = (fire + hz * n) % 1024;
  }
  /** A few samples of the ride's endless sounds, each sliding from the loudness it had to the one it should have. */
  private void ground(float[] out, int from, int n) {
    float[][] made = Grit.made(); if (made == null) return; boolean go = riding && !mute; double c = n / (double) RATE, was = back; back += ring > 0 ? (EarsData.RING - back) * c / .008 : (1 - back) * c / .02; ring = Math.max(0, ring - n); double turn = (back - was) / n;
    for (int k = 0; k < G; k++) { double g = level[k], to = go ? toLevel[k] : 0; if (g == 0) { if (to == 0) continue; rate[k] = toRate[k]; } double now = g + (to - g) * c / .008; if (to == 0 && now < 1e-3) now = 0; level[k] = now; rate[k] += (toRate[k] - rate[k]) * c / .03;
      float[] l = made[k]; double add = (now - g) / n, by = rate[k] * Grit.RATE / RATE, at = place[k]; int len = l.length; double w = was; for (int j = 0; j < n; j++) { int q = (int) at; float a = l[q], b = l[q + 1 == len ? 0 : q + 1]; g += add; w += turn; out[from + j] += (float) ((a + (b - a) * (at - q)) * g * w); at += by; if (at >= len) at -= len; } place[k] = at; }
  }
}
