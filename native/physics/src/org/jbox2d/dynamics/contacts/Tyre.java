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
  public float depth;
  /** The directions, away from the wheel, in which it has pushed in this step. */
  private final float[] side = new float[16]; private int sides;

  public Tyre(double rate, double damp, double most, double rim) { this.rate = (float) rate; this.damp = (float) damp; this.most = (float) most; this.rim = (float) rim; }
  /** Before every step of the game. */
  public void start() { depth = 0; sides = 0; }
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
