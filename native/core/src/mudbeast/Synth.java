package mudbeast;

import java.util.ArrayList;
import java.util.Random;

/** Mixes all the sounds: the engine (see Motor), thuds, splashes and beeps. The platform asks for samples from its own thread. */
public final class Synth {
  public static final int RATE = Motor.RATE;
  private static final int N = Motor.LAYERS, STEP = 32; private static final double ENGINE = .7;
  private static final class Voice { boolean noise, saw; double t, d, f0, f1, v, phase, lp, lp2; }
  private final ArrayList<Voice> on = new ArrayList<Voice>(); private final Random rnd = new Random(); public volatile boolean mute;
  // engine: what it should do (from the game's thread), and where the sound is now
  Motor motor; private boolean want; private double rpm, load, loud, fire; private float[][] loops; private Motor.Kind kind; private final double[] was = new double[N * 2], now = new double[N * 2];

  /** A tone sliding from one pitch to another. */
  public void beep(double from, double to, double d, boolean saw) { Voice v = new Voice(); v.f0 = from; v.f1 = to; v.d = d; v.saw = saw; v.v = .06; add(v); }
  public void later(double f, double wait) { Voice v = new Voice(); v.f0 = v.f1 = f; v.d = .2; v.v = .06; v.t = -wait; add(v); }
  /** A burst of noise: low for a thud, high for a splash. */
  public void thump(double d, double f, double loud) { Voice v = new Voice(); v.noise = true; v.d = d; v.f0 = f; v.f1 = f * .18; v.v = loud; add(v); }
  private synchronized void add(Voice v) { if (!mute && on.size() < 24) on.add(v); }
  /** Called once a frame with what the bike is doing. The first call for a kind of engine starts making its loops, on another thread; the engine is heard when they are ready. */
  public void motor(Motor.Kind k, double dt, double road, double wheel, boolean gas, boolean ground, boolean skid, boolean playing) { if (k.loops() == null) k.prepare(); double pop = drive(k, dt, road, wheel, gas, ground, skid, playing && !mute); if (pop > 0) thump(.09, 1100, .55 * pop); }
  private synchronized double drive(Motor.Kind k, double dt, double road, double wheel, boolean gas, boolean ground, boolean skid, boolean playing) { if (motor == null || motor.m != k) motor = new Motor(k); want = playing; if (!playing) return 0; motor.go(dt, road, wheel, gas, ground, skid); return motor.pop; }
  /** No engine and nothing left ringing: the platform may stop asking for samples. */
  public synchronized boolean silent() { return loud == 0 && !want && on.isEmpty(); }
  /** The game left the screen: the engine fades out at once and nothing else goes on. */
  public synchronized void hush() { want = false; on.clear(); }

  public synchronized void render(float[] out, int n) {
    if (mute) on.clear(); for (int i = 0; i < n; i += STEP) engine(out, i, Math.min(STEP, n - i));
    for (int i = 0; i < n; i++) { double s = out[i];
      for (int j = on.size() - 1; j >= 0; j--) { Voice v = on.get(j); v.t += 1.0 / RATE; if (v.t < 0) continue; double q = v.t / v.d; if (q >= 1) { on.remove(j); continue; } double f = v.f0 * Math.pow(v.f1 / v.f0, q);
        if (v.noise) { double x = (rnd.nextDouble() * 2 - 1) * (1 - q) * (1 - q), c = 1 - Math.exp(-6.283 * f / RATE); v.lp += (x - v.lp) * c; v.lp2 += (v.lp - v.lp2) * c; s += v.lp2 * v.v * 1.6; } else { v.phase = (v.phase + f / RATE) % 1; double x = v.saw ? v.phase * 2 - 1 : 1 - 4 * Math.abs(v.phase - .5); s += x * v.v * Math.pow(.017, q); } }
      out[i] = s == 0 ? 0 : (float) Math.tanh(s * 1.1); }
  }
  /** A few samples of engine: the two loops nearest to the rpm, on and off the gas, all at the same firing, their loudness sliding from the last step's. */
  private void engine(float[] out, int from, int n) {
    java.util.Arrays.fill(out, from, from + n, 0); boolean go = want && motor != null && !mute; if (loud == 0) { if (!go || motor.m.loops() == null) return; kind = motor.m; loops = kind.loops(); rpm = motor.rpm; load = motor.load; java.util.Arrays.fill(was, 0); }
    go &= motor.m == kind; double c = n / (double) RATE; loud += ((go ? motor.vol : 0) - loud) * c / (go ? .03 : .018); if (!go && loud < 2e-4) loud = 0; if (go) { rpm += (motor.rpm - rpm) * c / .012; load += (motor.load - load) * c / .006; }
    double p = kind.place(rpm), hz = rpm / 120 / RATE; int k = Math.min(N - 2, (int) p); p -= k; for (int i = 0; i < N * 2; i++) now[i] = 0; double v = loud * ENGINE * (1 + 1.1 * p * (1 - p)); // two loops mixed are a little quieter than one
    now[k] = v * (1 - p) * load; now[k + 1] = v * p * load; now[N + k] = v * (1 - p) * (1 - load); now[N + k + 1] = v * p * (1 - load);
    for (int i = 0; i < N * 2; i++) { double g = was[i], add = (now[i] - g) / n; was[i] = now[i]; if (g == 0 && add == 0) continue; float[] l = loops[i]; int f = kind.firings(i % N), len = l.length; double per = len / (double) f, at = (fire % f) * per, by = hz * per;
      for (int j = 0; j < n; j++) { int q = (int) at; float a = l[q], b = l[q + 1 == len ? 0 : q + 1]; g += add; out[from + j] += (float) ((a + (b - a) * (at - q)) * g); at += by; if (at >= len) at -= len; } }
    fire = (fire + hz * n) % 1024;
  }
}
