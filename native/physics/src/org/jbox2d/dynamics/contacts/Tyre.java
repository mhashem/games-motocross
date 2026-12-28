package org.jbox2d.dynamics.contacts;

/**
 * Added for this game, not part of jbox2d: a body with a tyre does not hit the ground hard, its contacts give way like a spring with a damper.
 * The solver works it out together with everything else, so the friction still is a share of the real force into the ground.
 * The browser game does the same to planck.js from outside: soften() in web/suspension.js. Change both.
 */
public final class Tyre {
  /** Force per metre of squash; force per m/s of squashing; squash at which the rim is reached, m; how stiff the rim is. */
  public final float rate, damp, most, rim;
  /** The largest squash in the last step, m. */
  public float depth; /** The same against things that cannot move. */ public float hard;
  /** The directions, away from the wheel, in which it has pushed in this step. */
  private final float[] side = new float[16]; private int sides;

  public Tyre(double rate, double damp, double most, double rim) { this.rate = (float) rate; this.damp = (float) damp; this.most = (float) most; this.rim = (float) rim; }
  /** Slip of the tread, a little late: digging loose and finding grip again both take some ground. See Grip. */ public float slip;
  /** The same with no delay. */ public float now;
  /** The most the ground could hold in the last step, Ns. */ public float could;
  /** How far the tread is wound up against the rim, m; pulling forward is +. */ public float wind;
  /** Turning that the ground's rolling resistance gave the wheel in this step, Nms. */ public float rolled;
  /** Only read, for the sounds. Push of the ground into the wheel in this step, Ns; speed of the axle over the ground; how much faster the tyre's surface moves than that, m/s. */ public float load, going, skid;
  /** The ground it stands on, or stood on last. */ public Grip grip;
  /** Of this step: whether the slip was counted, push of all contacts along the ground, their springs and dampers, and how far the wind has worn off by rolling. */
  boolean fresh; float pushed, stiff, soft, worn, h;
  /** Before every step of the game: what the last one left. In the air the tread springs back, and the slip is forgotten in a tenth of a second. */
  public void start(double d) {
    depth = hard = 0; sides = 0; rolled = now = could = load = 0;
    if (soft > 0) { float s = (pushed - worn * wind * stiff) / soft; wind = worn * (wind + h * s); } else { wind = 0; slip *= (float) Math.max(0, 1 - d * 10); }
    fresh = false; pushed = stiff = soft = 0; }
  void pushed(float x, float y) { if (sides < 8) { side[sides * 2] = x; side[sides * 2 + 1] = y; sides++; } }
  /** How much of the push in this direction has been given already: 1 is all of it. */
  float given(float x, float y) { float s = 0; for (int i = 0; i < sides; i++) s += Math.max(0, x * side[i * 2] + y * side[i * 2 + 1]); return Math.min(1, s); }
  /** Force of the tyre when it is squashed by so much and at rest. */
  public float force(float d) { return d <= 0 ? 0 : rate * d + (d > most ? rim * (d - most) : 0); }
  /** Energy held at that squash. */
  public float energy(float d) { return d <= 0 ? 0 : rate * d * d / 2 + (d > most ? rim * (d - most) * (d - most) / 2 : 0); }
  /** Damping for a step of h seconds, closing at v m/s. Never less than what the step needs to stay calm on the rim. */
  float damping(float d, float v, float h) { return Math.max(damp, (d + v * h > most ? rim : rate) * h / 2); }
}
