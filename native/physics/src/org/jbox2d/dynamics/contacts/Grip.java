package org.jbox2d.dynamics.contacts;

/**
 * Added for this game, not part of jbox2d: how one kind of tyre holds on one kind of ground. The largest friction itself is the contact's `friction`; this tells how much of it is left at a given slip.
 * Slip is how much faster (+) or slower (-) the tyre's surface moves than the ground under it, as a share of the faster of the two: 0 rolls freely, 1 spins on the spot, -1 is locked.
 * The same sums as in web/suspension.js: change both. Explained in docs/TYRES.md.
 */
public final class Grip {
  /** Slip at which the tyre holds best; share of that hold which is left when it slides; how much more slip takes it half of the way there. */ public final float slip, slide, fade;
  /** Metres the tyre must slide to dig itself loose, or roll to find its grip again. */ public final float dig;
  /** Metres it winds up before it pulls with all its force; seconds of damping while it stands still. */ public final float build, settle;
  /** Rolling resistance, as a share of the load on the wheel. */ public final float roll;
  /** Below this speed, m/s, slip is counted against this one, or it would be endless at standstill. */ public final float calm;
  /** At this speed, m/s, half of the damping of a standing wheel is left. */ static final float REST = .5f;

  public Grip(double slip, double slide, double fade, double dig, double build, double settle, double roll, double calm) { this.slip = (float) slip; this.slide = (float) slide; this.fade = (float) fade; this.dig = (float) dig; this.build = (float) build; this.settle = (float) settle; this.roll = (float) roll; this.calm = (float) calm; }
  /** Share of the largest friction that is there at this slip: all of it up to the best slip, then less and less. */
  public float left(float z) { float u = (Math.abs(z) - slip) / fade; return u <= 0 ? 1 : slide + (1 - slide) / (1 + u * u); }
}
