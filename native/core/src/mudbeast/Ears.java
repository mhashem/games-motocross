package mudbeast;

/**
 * Listens to the physics and says, in every step of it, how loud each sound of the ride is: tyres, skids, suspension, brakes, wind, and landings, which happen once.
 * It only reads. Numbers go in and out in arrays that are made once, so it takes no memory while riding. The same sums as `ears` in web/ears.js, where they are explained: change both, then run `node tools/sounds.mjs`.
 */
public final class Ears extends EarsData {
  /** Places in `in`. For the rear wheel; the front wheel's are WHEEL further on. */
  static final int LOAD = 0, GOING = 1, SKID = 2, GROUND = 3, SLIP = 4, WET = 5, DIP = 6, DEEP = 7, BRAKE = 8, WHEEL = 9, SPEED = 18, WEIGHT = 19, TOP = 20;
  static final int ROLLS = 0, TEARS = 10, SPRING = 20, BRAKES = 21, WIND = 22, N = 23, BED = 8;
  /** Places in `hits`: how many there were (a new one is a new sound), and how loud the last one is, 0..1. The loudness of a landing goes on rising with the force for a moment. */
  public static final int LANDS = 0, WHERE = 1, HARD = 2, STOPS = 3, STOP = 4, SPLASHES = 5, SPLASH = 6;
  private static final int FREE = 0, SINCE = 1, PEAK = 2, OPEN = 3, KNOCK = 4, DRY_ = 5, SPLASHED = 6, OUT = 7;
  public final double[] in = new double[21], level = new double[N], rate = new double[N], hits = new double[7]; private final double[] want = new double[N], turn = new double[N], t = new double[8], vol = new double[N]; private final double tone, land, stop;

  /** my: this bike's own numbers, `ears` in web/physics.js: tyre, skid, land, spring, stop, brake, wind, tone. */
  public Ears(double[] my) { land = my[2]; stop = my[4]; tone = my[7]; for (int k = 0; k < N; k++) { rate[k] = 1; vol[k] = SPECS[k].vol * my[k < TEARS ? 0 : k < SPRING ? 1 : k == SPRING ? 3 : k == BRAKES ? 5 : 6]; } reset(); }
  private void add(int k, double v, double r) { double p = v * v; want[k] += p; turn[k] += p * r; }
  /** The bike was put somewhere else. */
  public void reset() { for (int i = 0; i < t.length; i++) t[i] = 9; t[FREE] = t[PEAK] = t[OPEN] = 0; }
  /** The bike has run into water, v 0..1. fell: into deep water, which ends the ride. */
  void splash(double v, boolean fell) { if (t[SPLASHED] < WET_FOR || hits[WHERE] == BED && t[SINCE] < WET_FOR || !fell && t[DRY_] < DRY) return; t[SPLASHED] = 0; hits[SPLASHES]++; hits[SPLASH] = .45 + .55 * v; }
  void step(double d) {
    double[] I = in; double W = I[WEIGHT], loads = 0, deep = 0, wet = 0; int on = -1; for (int k = 0; k < N; k++) want[k] = turn[k] = 0;
    for (int w = 0; w < 2 * WHEEL; w += WHEEL) { double load = I[w + LOAD], go = I[w + GOING], slid = I[w + SKID], face = go + slid, far = Math.abs(go), in_ = I[w + WET]; int g = (int) I[w + GROUND];
      deep = Math.max(deep, I[w + DEEP]); wet = Math.max(wet, in_);
      if (in_ > 0) add(ROLLS + BED, vol[ROLLS + BED] * Math.min(1, in_ * 2) * (1 - Math.exp(-Math.max(0, far - STILL) / FAST)), LOW + (HIGH - LOW) * Math.min(1, far / RACE));
      if (load > 0) { if (on < 0 || load > loads) on = g; loads += load; double press = Math.sqrt(Math.min(load / W, SQUASH) / PRESS), roll = go * face > 0 ? Math.min(far, Math.abs(face)) : 0;
        if (g != BED || in_ <= 0) add(ROLLS + g, vol[ROLLS + g] * (g == BED ? BED_DRY : 1) * press * (1 - Math.exp(-Math.max(0, roll - STILL) / FAST)), tone * (LOW + (HIGH - LOW) * Math.min(1, roll / RACE)));
        double over = Math.max(0, Math.abs(slid) - FREE_SLIP * I[w + SLIP] * Math.max(Math.max(far, Math.abs(face)), 2)), k = 1 - Math.exp(-over / TEAR); add(TEARS + g, vol[TEARS + g] * press * k, tone * (slid < 0 ? LOCK : 1) * (LOW + (HIGH - LOW) * k)); }
      add(SPRING, vol[SPRING] * Math.min(1, Math.max(0, Math.abs(I[w + DIP]) - DIP_FROM) / QUICK), 1);
      if (I[w + BRAKE] > 0) add(BRAKES, vol[BRAKES] * Math.min(1, Math.sqrt(I[w + BRAKE] / (W * I[TOP] * HEAT))), LOW + (HIGH - LOW) * Math.min(1, far / RACE)); }
    double blow = Math.max(0, I[SPEED] - CALM) / (GALE - CALM); if (blow > 0) add(WIND, vol[WIND] * Math.min(1.3, blow * blow), LOW + (HIGH - LOW) * Math.min(1.2, blow));
    double all = 0; for (int k = 0; k < N; k++) { double p = want[k]; if (p > 0) rate[k] = turn[k] / p; double v = Math.sqrt(p); level[k] += (v - level[k]) * Math.min(1, d / (v > level[k] ? UP : DOWN)); if (v == 0 && level[k] < .002) level[k] = 0; all += level[k] * level[k]; }
    if (all > MOST * MOST) { double cut = MOST / Math.sqrt(all); for (int k = 0; k < N; k++) level[k] *= cut; }
    // events
    t[SINCE] += d; t[KNOCK] += d; t[SPLASHED] += d; t[DRY_] = wet > 0 ? 0 : t[DRY_] + d; t[OPEN] -= d;
    if (loads > 0) { if (t[FREE] >= JUMP && (t[SINCE] >= AGAIN || t[FREE] >= FAR) && !(on == BED && t[SPLASHED] < WET_FOR)) { hits[LANDS]++; hits[WHERE] = on; hits[HARD] = 0; t[SINCE] = 0; t[PEAK] = 0; t[OPEN] = HEAR; }
      t[FREE] = 0; if (t[OPEN] > 0) { t[PEAK] = Math.max(t[PEAK], loads / W); hits[HARD] = Math.min(1, t[PEAK] / PEAK_AT) * land; } } else t[FREE] += d;
    if (deep >= KNOCK_AT && t[OUT] > 0 && t[KNOCK] >= REST) { hits[STOPS]++; hits[STOP] = 0; t[KNOCK] = 0; t[OUT] = 0; } if (deep < .05) t[OUT] = 1; if (t[KNOCK] < HEAR) hits[STOP] = Math.max(hits[STOP], deep * stop);
  }
}
