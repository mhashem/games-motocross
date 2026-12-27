package mudbeast;

import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.Fixture;

/** A thing on the track: a log, a rock, a lift, a hammer. Which numbers matter depends on k. */
public final class Ob {
  public final String k; public double x, y, x0, x1, a, b, r, w, h, s, ph, sp, l, y0, y1, f, an; public int i;
  /** own: handled by Parts; dyn: loose, pushed around by the bike; pulse: a fan that stops and starts; rock: a roof of rock. */
  public boolean own, dyn, on, pulse, wet, go, rock; public double t, at = -99; double[][] p; Fixture fx; public Body body; Body dy;
  Ob(String k, double x, double y) { this.k = k; this.x = x; this.y = y; }
  double left() { return b != 0 ? a : x1 != 0 ? x0 : x; }
  double right() { return b != 0 ? b : x1 != 0 ? x1 : x; }
}
