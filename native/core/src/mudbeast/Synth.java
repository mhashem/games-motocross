package mudbeast;

import java.util.ArrayList;
import java.util.Random;

/** All the sounds, made from sums: engines, thuds, splashes and beeps. The platform asks for samples from its own thread. */
public final class Synth {
  public static final int RATE = 44100;
  private static final double[][] ENG = {{25, 155, .01, .5, 3.9, .2}, {15, 92, .018, .3, 3.6, .28}, {19, 84, .018, .2, 3.4, .26}}; // firing rate, tone, decay, noise, top speed, loudness
  private static final class Voice { boolean noise, saw; double t, d, f0, f1, v, phase, lp, lp2; }
  private final ArrayList<Voice> on = new ArrayList<Voice>(); private final Random rnd = new Random(); private final float[][] loop = new float[3][]; private int bike; private double at, rev = 1, speed = 1, want, loud; public volatile boolean mute;

  private float[] engine(int k) { if (loop[k] != null) return loop[k]; double[] m = ENG[k]; int per = (int) Math.round(RATE / m[0]); float[] d = new float[per * 8]; double lp = 0; for (int n = 0; n < 8; n++) { double a = .82 + rnd.nextDouble() * .18; int j = (int) (rnd.nextDouble() * per * .03); for (int i = 0; i < per * 3; i++) { double t = i / (double) RATE; lp += (rnd.nextDouble() * 2 - 1 - lp) * .35; d[(n * per + j + i) % d.length] += a * Math.exp(-t / m[2]) * (Math.sin(6.283 * m[1] * t) + .45 * Math.sin(13.2 * m[1] * t) + m[3] * lp * 2); } } return loop[k] = d; }
  /** A tone sliding from one pitch to another. */
  public void beep(double from, double to, double d, boolean saw) { Voice v = new Voice(); v.f0 = from; v.f1 = to; v.d = d; v.saw = saw; v.v = .06; add(v); }
  public void later(double f, double wait) { Voice v = new Voice(); v.f0 = v.f1 = f; v.d = .2; v.v = .06; v.t = -wait; add(v); }
  /** A burst of noise: low for a thud, high for a splash. */
  public void thump(double d, double f, double loud) { Voice v = new Voice(); v.noise = true; v.d = d; v.f0 = f; v.f1 = f * .18; v.v = loud; add(v); }
  private synchronized void add(Voice v) { if (!mute && on.size() < 24) on.add(v); }
  /** Called once a frame with what the engine is doing. */
  public synchronized void motor(int bike, double dt, double wheel, boolean gas, boolean ground, boolean skid, boolean playing) { this.bike = bike; double[] m = ENG[bike]; double v = Math.min(1, wheel), w = 1 + (m[4] - 1) * (gas ? .5 + .5 * v : .45 * v) + (gas && !ground ? .5 : 0) + (skid ? .9 : 0); rev += (w - rev) * Math.min(1, dt * (gas ? 5 : 2.6)); want = playing && !mute ? m[5] * (gas ? 1 : .5) : 0; }

  public synchronized void render(float[] out, int n) {
    float[] e = engine(bike); if (at >= e.length) at = 0;
    for (int i = 0; i < n; i++) { loud += (want - loud) * .0006; speed += (rev - speed) * .001; double s = 0; if (loud > 1e-4) { int k = (int) at; s = U.mix(e[k], e[(k + 1) % e.length], at - k) * loud; } at += speed; if (at >= e.length) at -= e.length;
      for (int j = on.size() - 1; j >= 0; j--) { Voice v = on.get(j); v.t += 1.0 / RATE; if (v.t < 0) continue; double q = v.t / v.d; if (q >= 1) { on.remove(j); continue; } double f = v.f0 * Math.pow(v.f1 / v.f0, q);
        if (v.noise) { double x = (rnd.nextDouble() * 2 - 1) * (1 - q) * (1 - q), c = 1 - Math.exp(-6.283 * f / RATE); v.lp += (x - v.lp) * c; v.lp2 += (v.lp - v.lp2) * c; s += v.lp2 * v.v * 1.6; } else { v.phase = (v.phase + f / RATE) % 1; double x = v.saw ? v.phase * 2 - 1 : 1 - 4 * Math.abs(v.phase - .5); s += x * v.v * Math.pow(.017, q); } }
      out[i] = (float) Math.tanh(s * 1.1); }
  }
}
