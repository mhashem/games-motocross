package mudbeast;

/**
 * The rider as a weight of its own: the part of him that moves (hips, chest, arms, head), held to the bike by his legs and arms. The same sums as in web/weight.js: change both. Explained in docs/RIDER.md.
 */
public final class Weight {
  /** Share of the whole weight. */ public final double mass; /** Where he is when he sits still, in the bike's own axes, m. */ final double atX, atY;
  /** How far he can move, m: back and forward, up when he stands; in the air, how far he pulls the bike towards him and how low he gets. */ final double back, fwd, up, pull, tuck; /** How fast he moves, 1/s. */ final double quick;
  /** Legs: N/m, N per m/s, m down and up until they are at their end. Arms: the same along the bike. */ final double legs, legsDamp, down, high, arms, armsDamp, reach;
  /** The help, see Engine: turning force of a lean on the ground, N m for a 450; in the air the turning speed a held lean goes to, and how quickly, and how quickly that turning is taken back when he lets go; how quickly the bike is levelled. */ final double helpBack, helpFwd, helpSpin, helpTurn, helpEase, helpLevel; /** In the air with no lean, however little the level helps: how quickly the turning goes, turning speed towards the slope ahead for each radian the bike is crooked, and the most of it. */ final double helpCalm, helpEven, helpMost; /** How far the front may come up against level before the engine gives way, and how far the nose may go down against the ground before the front brake does, radians. */ final double helpLoop, helpNose;
  Weight(double mass, double atX, double atY, double back, double fwd, double up, double pull, double tuck, double quick, double legs, double legsDamp, double down, double high, double arms, double armsDamp, double reach, double helpBack, double helpFwd, double helpSpin, double helpTurn, double helpEase, double helpLevel, double helpCalm, double helpEven, double helpMost, double helpLoop, double helpNose) {
    this.mass = mass; this.atX = atX / U.PPM; this.atY = atY / U.PPM; this.back = back / U.PPM; this.fwd = fwd / U.PPM; this.up = up / U.PPM; this.pull = pull / U.PPM; this.tuck = tuck / U.PPM; this.quick = quick;
    this.legs = legs; this.legsDamp = legsDamp; this.down = down / 1000; this.high = high / 1000; this.arms = arms; this.armsDamp = armsDamp; this.reach = reach / 1000; this.helpBack = helpBack; this.helpFwd = helpFwd; this.helpSpin = helpSpin; this.helpTurn = helpTurn; this.helpEase = helpEase; this.helpLevel = helpLevel; this.helpCalm = helpCalm; this.helpEven = helpEven; this.helpMost = helpMost; this.helpLoop = helpLoop; this.helpNose = helpNose; }

  static final double STOP = 4000, STOP_DAMP = 40;
  /** Where he is and how he moves: x, y, vx, vy in the world, m; goal: where he wants to be, from his seat, in the bike's axes, m, and its speed. */
  static final class Now {
    double x, y, vx, vy, gx, gy, gvx, gvy; /** Push of the bike on him in this step, N, in the world. */ double fx, fy; /** Where he is from his seat, in the bike's axes, m. */ double dx, dy;
    void aim(Weight w, double X, double Y, double h) { double q = w.quick; gvx += (q * q * (X - gx) - 2 * q * gvx) * h; gvy += (q * q * (Y - gy) - 2 * q * gvy) * h; gx += gvx * h; gy += gvy * h; }
    /**
     * The push of legs and arms for the coming step of h seconds: a spring and a damper along and across the bike, worked out with the speeds at the end of the step, so it stays calm however stiff it is.
     * m: his mass. The bike: its origin (ox, oy), its axes (c, s), its centre of mass (zx, zy) with its speed, turning speed, 1/mass, 1/inertia; g: gravity, which he holds himself up against.
     */
    void hold(Weight w, double m, double ox, double oy, double c, double s, double zx, double zy, double ux, double uy, double turn, double im, double ii, double g, double h) {
      double qx = x - ox, qy = y - oy; dx = qx * c + qy * s - w.atX; dy = -qx * s + qy * c - w.atY; double ex = dx - gx, ey = dy - gy, px = x - zx, py = y - zy, lx = px * c + py * s, ly = -px * s + py * c;
      double rvx = vx - ux + turn * py, rvy = vy - uy - turn * px, a = rvx * c + rvy * s - gvx, b = -rvx * s + rvy * c - gvy;
      double kx = w.arms, cx = w.armsDamp, ky = w.legs, cy = w.legsDamp, sx = 0, sy = 0, over = Math.max(0, Math.abs(dx) - w.reach), low = Math.max(0, -dy - w.down), top = Math.max(0, dy - w.high);
      if (over > 0) { sx = -STOP * over * Math.signum(dx); kx += STOP; cx += STOP_DAMP; } if (low > 0 || top > 0) { sy = STOP * (low - top); ky += STOP; cy += STOP_DAMP; }
      double Dx = cx + h * kx, Dy = cy + h * ky, bx = h * (-w.arms * ex + sx - Dx * a), by = h * (-w.legs * ey + sy - Dy * b), inv = 1 / m + im;
      double A = 1 + h * Dx * (inv + ii * ly * ly), B = -h * Dx * ii * lx * ly, C = -h * Dy * ii * lx * ly, D = 1 + h * Dy * (inv + ii * lx * lx), det = A * D - B * C, jx = (bx * D - B * by) / det, jy = (A * by - C * bx) / det;
      fx = (jx * c - jy * s) / h; fy = (jx * s + jy * c) / h + m * g; }
  }
}
