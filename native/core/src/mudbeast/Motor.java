package mudbeast;

/**
 * Engine sounds, made from sums: no recordings. The same rules and numbers as web/sound.js, where each step is explained; `Check sound` compares the two.
 * A loop holds a few firings at one steady rpm, passed through resonances that stay where they are whatever the rpm. Each kind has 7 loops from idle to top rpm, on the gas and off it.
 */
public final class Motor {
  public static final int RATE = 44100, LAYERS = 7;

  public static final class Kind {
    public final String n; final double idle, top, slip, rise, hiss, pops; final double[] gears, pipe, pulse, burst, drive, lid, vol; final double[][] bands; final double step; private final int[] fire = new int[LAYERS];
    private volatile float[][] loops; private boolean busy;
    Kind(String n, double idle, double top, double[] gears, double slip, double rise, double[][] bands, double[] pipe, double[] pulse, double[] burst, double hiss, double[] drive, double[] lid, double[] vol, double pops) {
      this.n = n; this.idle = idle; this.top = top; this.gears = gears; this.slip = slip; this.rise = rise; this.bands = bands; this.pipe = pipe; this.pulse = pulse; this.burst = burst; this.hiss = hiss; this.drive = drive; this.lid = lid; this.vol = vol; this.pops = pops; step = Math.pow(top * 1.02 / idle, 1.0 / (LAYERS - 1)); for (int k = 0; k < LAYERS; k++) { int f = 8; while (f / (rpmAt(k) / 120) < .6) f *= 2; fire[k] = f; } }
    public double rpmAt(int k) { return idle * Math.pow(step, k); }
    /** Firings in a loop: a power of two, so one count of firings places every loop. */
    public int firings(int k) { return fire[k]; }
    /** Where an rpm lies between the loops: 2.3 is loop 2 with 30% of loop 3. */
    double place(double rpm) { return Math.max(0, Math.min(LAYERS - 1, Math.log(rpm / idle) / Math.log(step))); }
    /** The loops, first those on the gas, then those off it; null until they are made. */
    float[][] loops() { return loops; }
    /** Makes the loops now, on the thread that asks. */
    void make() { float[][] l = new float[LAYERS * 2][]; for (int i = 0; i < l.length; i++) l[i] = loop(this, i % LAYERS, i < LAYERS); loops = l; }
    /** Makes the loops on a thread of their own, once. */
    synchronized void prepare() { if (loops != null || busy) return; busy = true; Thread t = new Thread("engine " + n) { @Override public void run() { make(); } }; t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY + 1); t.start(); }
  }
  private static double[] a(double... v) { return v; }

  // name, idle, top, gears, slip, rise, bands, pipe, pulse, burst, hiss, drive, lid, vol, pops
  public static final Kind
    MOTO450 = new Kind("moto450", 1700, 11000, a(.24, .37, .52, .72, 1.04), .5, .13, new double[][] {{310, 2, .9}, {620, 2.8, 1}, {1150, 3, 1}, {1950, 3, .6}, {3100, 2.5, .25}}, a(1.5, .5), a(.12, 1.1), a(.5, 3.2), .03, a(1.4, .6), a(5000, 3000), a(1, .5), 7),
    SCRAMBLER = new Kind("scrambler", 1350, 8200, a(.26, .4, .57, .78, 1.06), .42, .2, new double[][] {{240, 2.2, 1.3}, {430, 2.8, 1.1}, {800, 2.8, 1}, {1400, 2.4, .6}, {2400, 2, .25}}, a(2.1, .5), a(.25, 2), a(.35, 5), .012, a(1.1, .55), a(3800, 2100), a(.95, .5), 5),
    SCOOTER = new Kind("scooter", 1500, 8500, a(), .5, .3, new double[][] {{260, 2, 1.2}, {480, 2.4, .7}, {900, 2.2, .55}, {1900, 2, .28}}, a(2, .3), a(.35, 1.9), a(.28, 5), .03, a(.7, .45), a(3000, 1900), a(.62, .36), 0),
    SUPERMOTO690 = new Kind("supermoto690", 1500, 9000, a(.21, .32, .44, .59, .78, 1.05), .45, .15, new double[][] {{260, 2.2, 1.2}, {520, 3, 1.15}, {950, 3, 1.15}, {1600, 3, .95}, {2600, 2.4, .4}}, a(1.9, .55), a(.16, 1.5), a(.45, 4), .016, a(1.6, .7), a(4400, 2600), a(1, .52), 9),
    UTILITY675 = new Kind("utility675", 1300, 6900, a(.46, .69, 1.03), .42, .19, new double[][] {{310, 2.8, 1.35}, {490, 2.9, 1.25}, {820, 2.9, 1.15}, {1350, 2.6, .75}, {2200, 2.2, .28}}, a(2.3, .5), a(.22, 1.7), a(.42, 5), .012, a(1.25, .6), a(3500, 2100), a(.92, .5), 3);
  public static final Kind[] KINDS = {MOTO450, SCRAMBLER, SCOOTER, SUPERMOTO690, UTILITY675};

  /** The same whole numbers as in JavaScript. Gives -1..1. */
  static final class Noise { private int s; Noise(int seed) { s = seed; } double next() { s ^= s << 13; s ^= s >>> 17; s ^= s << 5; return (s & 0xffffffffL) / 2147483648.0 - 1; } }
  private static int seed(int k, int on, int x) { return (k + 1) * 7919 + on * 104729 + x * 1299709 + 12345; }
  private static double fall(double ms) { return Math.exp(-1000 / (ms * RATE)); } private static double pass(double hz) { return 1 - Math.exp(-2 * Math.PI * hz / RATE); }

  public static float[] loop(Kind m, int k, boolean gas) {
    int n = m.firings(k), len = (int) Math.round(n * RATE * 120.0 / m.rpmAt(k)), g = gas ? 0 : 1; double[] x = new double[len]; Noise when = new Noise(seed(k, 0, 1)), r = new Noise(seed(k, gas ? 1 : 0, 2));
    double up = fall(m.pulse[0]), down = fall(m.pulse[1] * (gas ? 1 : .8)), fade = fall(m.burst[1]), nb = m.burst[0] * (gas ? 1 : .8), spread = gas ? .2 : .34, air = 0; int W = Math.min(len, (int) Math.round(RATE * .03));
    for (int i = 0; i < len; i++) { air += (r.next() - air) * .3; x[i] = m.hiss * air; }
    for (int f = 0; f < n; f++) { int at = (int) Math.round((f + .5 + .025 * when.next()) * len / n); double v = 1 + spread * when.next(), u = 1, d = 1, b = 1; for (int i = 0; i < W; i++) { air += (r.next() - air) * .3; x[(at + i) % len] += v * (d - u + nb * b * air); u *= up; d *= down; b *= fade; } }
    int run = Math.min(len, 9000), D = (int) Math.round(m.pipe[0] * RATE / 1000), B = m.bands.length, e = 0; double[] y = new double[len], echo = new double[D], z1 = new double[B], z2 = new double[B], c0 = new double[B], c1 = new double[B], c2 = new double[B]; double dull = 0, was = 0, sum = 0;
    for (int b = 0; b < B; b++) { double w = 2 * Math.PI * m.bands[b][0] / RATE, al = Math.sin(w) / (2 * m.bands[b][1]); c0[b] = m.bands[b][2] * al / (1 + al); c1[b] = -2 * Math.cos(w) / (1 + al); c2[b] = (1 - al) / (1 + al); }
    for (int j = -run; j < len; j++) { int i = j < 0 ? j + len : j; dull += (echo[e] - dull) * .16; double p = x[i] - m.pipe[1] * dull; echo[e] = p; if (++e == D) e = 0; double u = p - .93 * was; was = p; double s = u * .06; for (int b = 0; b < B; b++) { double o = c0[b] * u + z1[b]; z1[b] = z2[b] - c1[b] * o; z2[b] = -c0[b] * u - c2[b] * o; s += o; } if (j >= 0) { y[i] = s; sum += s * s; } }
    double push = m.drive[g] / Math.sqrt(sum / len), lo = pass(130), hi = pass(m.lid[g]), ear = pass(250), a1 = 0, a2 = 0, h1 = 0, h2 = 0, q = 0, loud = 0, peak = 0;
    for (int j = -run; j < len; j++) { int i = j < 0 ? j + len : j; double v = y[i] * push; v /= Math.sqrt(1 + v * v); a1 += (v - a1) * lo; v -= a1; a2 += (v - a2) * lo; v -= a2; h1 += (v - h1) * hi; h2 += (h1 - h2) * hi; q += (h2 - q) * ear; if (j < 0) continue; loud += (h2 - q) * (h2 - q); peak = Math.max(peak, Math.abs(h2)); y[i] = h2; } // the run-up has already read the end of y
    double vol = Math.min(.115 / Math.sqrt(loud / len), .92 / peak); float[] out = new float[len]; for (int i = 0; i < len; i++) out[i] = (float) (y[i] * vol); return out;
  }

  // ---- what the engine is doing: gears, clutch, limiter. go() is called once a frame with the speed over the road and of the driven wheel, 0..1 of the bike's top speed. The physics (Engine) runs it and takes the bike's pull from the same rpm, so what you hear is what you feel
  public final Kind m; /** The bike's own, or the kind's. */ private final double[] gears; public boolean shift; public double rpm, load, vol, pop; public int gear; private final Noise r = new Noise(777); private double wait, cut, limit, popT, drift, road; private boolean had;
  public Motor(Kind m) { this(m, m.gears); }
  public Motor(Kind m, double[] gears) { this.m = m; this.gears = gears; rpm = m.idle; vol = m.vol[1] * .7; }
  public void go(double dt, double v, double w, boolean gas, boolean ground, boolean skid) { pop = 0; double left = Math.min(dt, .1); while (left > 1e-9) { double d = Math.min(left, 1 / 120.0); left -= d; one(d, v, w, gas, ground, skid); } }
  private void one(double d, double now, double wheel, boolean gas, boolean ground, boolean skid) {
    boolean free = !ground || skid; double top = m.top, want, tau; int last = gears.length - 1; wait -= d; cut -= d; limit -= d; popT -= d; road += (Math.min(1.05, now) - road) * Math.min(1, d / .06); double w = road + (gas ? .12 * Math.max(0, Math.min(1.05, wheel) - road) : 0);
    if (free) { want = gas ? top * 1.25 : m.idle; tau = gas ? m.rise * 1.6 : .32; }
    else if (last < 0) { want = gas ? top * (m.slip + .34 * Math.min(1, w * 2.2) + .1 * w) : Math.max(m.idle, top * .66 * w); tau = gas ? m.rise : .3; }
    else { if (gas && wait <= 0 && gear < last && road > .93 * gears[gear]) { gear++; cut = .085; wait = .3; } while (gear > 0 && road < .42 * gears[gear - 1]) gear--;
      want = top * Math.min(1, w / gears[gear]); if (gas && gear == 0) want = Math.max(want, top * m.slip); want = Math.max(want, m.idle); tau = cut > 0 ? .035 : want > rpm ? .07 : .1; }
    if (rpm > top) { limit = .05; rpm = top; } if (limit > 0) { want = m.idle; tau = .55; }
    drift += (r.next() * .012 - drift) * d * 6; rpm += (want * (1 + drift) - rpm) * Math.min(1, d / tau); if (rpm < m.idle * .97) rpm = m.idle * .97;
    if (had && !gas && rpm > top * .55) popT = 1.2; had = gas; if (gas) popT = 0; if (popT > 0 && rpm > top * .35 && (r.next() + 1) / 2 < d * m.pops) { pop = .5 + .25 * (r.next() + 1); popT -= .05; }
    shift = cut > 0; boolean pull = gas && cut <= 0 && limit <= 0; load += ((pull ? 1 : 0) - load) * Math.min(1, d / (gas ? .012 : .04)); vol = (m.vol[1] + (m.vol[0] - m.vol[1]) * load) * (.66 + .34 * rpm / top);
  }
}
