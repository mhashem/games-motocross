package mudbeast;

/**
 * Makes the sounds of the ride from sums: no recordings. Tyres on ten grounds, skids, suspension, brakes, wind, landings. Ears says when and how loud they are heard, Synth plays them.
 * The same sums as `loop` and `hit` in web/ears.js: change both, then run `node tools/sounds.mjs`; `Check sound` compares them. The numbers of each sound are explained there and copied to EarsData. See docs/SOUNDS.md.
 */
final class Grit {
  static final int RATE = EarsData.RATE; private static final int LONG = 2 * RATE;
  /** One sound. lump, vol: only endless ones. len, thump, fade: only those that happen once. */
  static final class Spec { final double hush, lump, lid, vol, len, fade; final double[][] bands; final double[] grains, thump;
    Spec(double hush, double[][] bands, double[] grains, double lid, double lump, double vol, double len, double[] thump, double fade) { this.hush = hush; this.bands = bands; this.grains = grains; this.lid = lid; this.lump = lump; this.vol = vol; this.len = len; this.thump = thump; this.fade = fade; } }
  /** First the endless sounds, then the others; null until they are made. */ private static volatile float[][] made; private static boolean busy;
  static float[][] made() { return made; }
  /** Makes them now, on the thread that asks. */
  static void make() { int n = EarsData.SPECS.length; float[][] m = new float[n + EarsData.ONES.length][]; for (int i = 0; i < m.length; i++) m[i] = i < n ? loop(i) : hit(i - n); made = m; }
  /** Makes them on a thread of their own, once. */
  static synchronized void prepare() { if (made != null || busy) return; busy = true; Thread t = new Thread("ground sounds") { @Override public void run() { make(); } }; t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY + 1); t.start(); }

  private static double pass(double hz) { return 1 - Math.exp(-2 * Math.PI * hz / RATE); } private static double fall(double ms) { return Math.exp(-1000 / (ms * RATE)); }
  /** Nearly a sine, from two parabolas. p: turns. */
  private static double wave(double p) { double q = p - Math.floor(p) - .5; return q * (16 * Math.abs(q) - 8); }
  /** Grains, laid over x. round: past the end they go on at the start. crowd: 1 spreads them over all of it, more puts most of them at the start. */
  private static void strew(double[] x, double[] g, Motor.Noise r, int n, boolean round, double crowd) {
    double lo = g[1], hi = g[2], ring = g[3], loud = g[4], crack = g[5], glide = g[6], even = g[7], down = fall(ring); int len = x.length, W = (int) Math.min(len, Math.round(ring * 5 * RATE / 1000));
    for (int k = 0; k < n; k++) { double p = (k + .5) / n + r.next() * .5 * (1 - even); p -= Math.floor(p); int at = (int) Math.floor(Math.pow(p, crowd) * len); double s = (r.next() + 1) / 2, hz = lo * Math.pow(hi / lo, (r.next() + 1) / 2), e = loud * (.25 + .75 * s * s), up = 0, ph = 0, air = 0;
      for (int i = 0; i < W; i++) { int j = at + i; if (j >= len && !round) break; up += (1 - up) * .25; ph += hz * (1 + (glide - 1) * i / W) / RATE; air += (r.next() - air) * .5; x[j % len] += e * up * ((1 - crack) * wave(ph) + crack * 1.4 * air); e *= down; } } }
  /** The colour of the hush: through the resonances, in a circle if it has to close. */
  private static double[] colour(double[] h, double[][] bands, int run) {
    int len = h.length, B = bands.length; double[] c0 = new double[B], c1 = new double[B], c2 = new double[B], z1 = new double[B], z2 = new double[B], y = new double[len]; for (int b = 0; b < B; b++) { double w = 2 * Math.PI * bands[b][0] / RATE, al = Math.sin(w) / (2 * bands[b][1]); c0[b] = bands[b][2] * al / (1 + al); c1[b] = -2 * Math.cos(w) / (1 + al); c2[b] = (1 - al) / (1 + al); }
    for (int j = -run; j < len; j++) { int i = j < 0 ? j + len : j; double u = h[i], s = 0; for (int b = 0; b < B; b++) { double o = c0[b] * u + z1[b]; z1[b] = z2[b] - c1[b] * o; z2[b] = -c0[b] * u - c2[b] * o; s += o; } y[i] = s; } return y; }
  private static void even(double[] y, double to) { double s = 0; for (double v : y) s += v * v; double k = to / Math.sqrt(s / y.length); for (int i = 0; i < y.length; i++) y[i] *= k; }
  /** Soft clip, then nothing under 170 Hz, which a phone cannot play, and nothing over the lid. Back come the loudness (of what is over 300 Hz) and the peak. */
  private static double[] finish(double[] x, double lid, int run, float[] out) {
    int len = x.length; double lo = pass(170), hi = pass(lid), ear = pass(300), a1 = 0, a2 = 0, h1 = 0, h2 = 0, q = 0, loud = 0, peak = 0;
    for (int j = -run; j < len; j++) { int i = j < 0 ? j + len : j; double v = x[i]; v /= Math.sqrt(1 + v * v); a1 += (v - a1) * lo; v -= a1; a2 += (v - a2) * lo; v -= a2; h1 += (v - h1) * hi; h2 += (h1 - h2) * hi; q += (h2 - q) * ear; if (j < 0) continue; loud += (h2 - q) * (h2 - q); peak = Math.max(peak, Math.abs(h2)); out[i] = (float) h2; }
    return new double[] {Math.sqrt(loud / len), peak}; }

  private static final int[] SLOW = {2, 5, 11, 17};
  /** An endless sound, two seconds long. */
  static float[] loop(int k) {
    Spec s = EarsData.SPECS[k]; Motor.Noise r = new Motor.Noise(k * 7919 + 4711); double[] x = new double[LONG], hush = new double[LONG], ph = new double[SLOW.length]; for (int n = 0; n < ph.length; n++) ph[n] = r.next();
    for (int i = 0; i < LONG; i++) { double w = 0; for (int n = 0; n < ph.length; n++) w += 1 / Math.sqrt(SLOW[n]) * wave((double) SLOW[n] * i / LONG + ph[n]); hush[i] = r.next() * Math.max(.05, 1 + s.lump * w); }
    double[] y = colour(hush, s.bands, 4000); even(y, .3 * s.hush); strew(x, s.grains, r, (int) Math.round(s.grains[0] * LONG / RATE), true, 1); for (int i = 0; i < LONG; i++) x[i] = x[i] * .8 + y[i];
    float[] out = new float[LONG]; double[] m = finish(x, s.lid, 4000, out); double vol = Math.min(.1 / m[0], .9 / m[1]); for (int i = 0; i < LONG; i++) out[i] = (float) (out[i] * vol); return out; }
  /** A sound that happens once. Its loudest tenth of a second is as loud in all of them. */
  static float[] hit(int k) {
    Spec s = EarsData.ONES[k]; int len = (int) Math.round(s.len * RATE); Motor.Noise r = new Motor.Noise(k * 7919 + 91813); double[] x = new double[len], hush = new double[len]; double fade = fall(s.fade), f0 = s.thump[0], f1 = s.thump[1], gone = fall(s.thump[2]), loud = s.thump[3], e = 1, u = 1, ph = 0;
    for (int i = 0; i < len; i++) hush[i] = r.next(); double[] y = colour(hush, s.bands, 0); even(y, .8 * s.hush); strew(x, s.grains, r, (int) Math.round(s.grains[0] * s.len), false, 2.2);
    for (int i = 0; i < len; i++) { ph += (f1 + (f0 - f1) * u) / RATE; x[i] = 1.3 * (x[i] * .7 + y[i] * e + 1.6 * loud * u * wave(ph)); e *= fade; u *= gone; }
    float[] out = new float[len]; finish(x, s.lid, 0, out); int W = (int) Math.round(.1 * RATE), end = (int) Math.round(.06 * RATE); double sum = 0, top = 0, peak = 0;
    for (int i = 0; i < len; i++) { double left = Math.min(1, (len - 1 - i) / (double) end) * Math.min(1, i / 24.0); out[i] = (float) (out[i] * left); sum += (double) out[i] * out[i] - (i >= W ? (double) out[i - W] * out[i - W] : 0); top = Math.max(top, sum); peak = Math.max(peak, Math.abs(out[i])); }
    double vol = Math.min(.2 / Math.sqrt(top / W), .85 / peak); for (int i = 0; i < len; i++) out[i] = (float) (out[i] * vol); return out; }
  private Grit() {}
}
