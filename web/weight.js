// The rider as a weight of its own: the part of him that moves (hips, chest, arms, head), held to the bike by his legs and arms. The same sums as in Weight.java: change both. Explained in docs/RIDER.md.
window.WEIGHT = (() => {
const STOP = 4000, STOP_DAMP = 40; // the end of legs and arms: N/m, N per m/s
// a rider of physics.js, whose lengths are px (his places) and mm (his limbs), in metres
const of = r => { const m = v => v / 50; return { mass: r.mass, atX: m(r.at[0]), atY: m(r.at[1]), back: m(r.back), fwd: m(r.fwd), up: m(r.up), pull: m(r.pull), tuck: m(r.tuck), quick: r.quick, legs: r.legs[0], legsDamp: r.legs[1], down: r.legs[2] / 1000, high: r.legs[3] / 1000, arms: r.arms[0], armsDamp: r.arms[1], reach: r.arms[2] / 1000 }; };
// where he is and how he moves. x, y, vx, vy: in the world. gx, gy: where he wants to be, from his seat, in the bike's axes, with its speed. fx, fy: push of the bike on him in this step. dx, dy: where he is from his seat, in the bike's axes
const now = () => ({ x: 0, y: 0, vx: 0, vy: 0, gx: 0, gy: 0, gvx: 0, gvy: 0, fx: 0, fy: 0, dx: 0, dy: 0 });
// his own movement: he goes to X, Y without swinging past it
const aim = (n, w, X, Y, h) => { const q = w.quick; n.gvx += (q * q * (X - n.gx) - 2 * q * n.gvx) * h; n.gvy += (q * q * (Y - n.gy) - 2 * q * n.gvy) * h; n.gx += n.gvx * h; n.gy += n.gvy * h; };
// The push of legs and arms for the coming step of h seconds: a spring and a damper along and across the bike, worked out with the speeds at the end of the step, so it stays calm however stiff it is.
// m: his mass. The bike: its origin (ox, oy), its axes (c, s), its centre of mass (zx, zy) with its speed, turning speed, 1/mass, 1/inertia; g: gravity, which he holds himself up against
const hold = (n, w, m, ox, oy, c, s, zx, zy, ux, uy, turn, im, ii, g, h) => {
  const qx = n.x - ox, qy = n.y - oy; n.dx = qx * c + qy * s - w.atX; n.dy = -qx * s + qy * c - w.atY; const ex = n.dx - n.gx, ey = n.dy - n.gy, px = n.x - zx, py = n.y - zy, lx = px * c + py * s, ly = -px * s + py * c;
  const rvx = n.vx - ux + turn * py, rvy = n.vy - uy - turn * px, a = rvx * c + rvy * s - n.gvx, b = -rvx * s + rvy * c - n.gvy;
  let kx = w.arms, cx = w.armsDamp, ky = w.legs, cy = w.legsDamp, sx = 0, sy = 0; const over = Math.max(0, Math.abs(n.dx) - w.reach), low = Math.max(0, -n.dy - w.down), top = Math.max(0, n.dy - w.high);
  if (over > 0) { sx = -STOP * over * Math.sign(n.dx); kx += STOP; cx += STOP_DAMP; } if (low > 0 || top > 0) { sy = STOP * (low - top); ky += STOP; cy += STOP_DAMP; }
  const Dx = cx + h * kx, Dy = cy + h * ky, bx = h * (-w.arms * ex + sx - Dx * a + m * g * s), by = h * (-w.legs * ey + sy - Dy * b + m * g * c), inv = 1 / m + im;
  const A = 1 + h * Dx * (inv + ii * ly * ly), B = -h * Dx * ii * lx * ly, C = -h * Dy * ii * lx * ly, D = 1 + h * Dy * (inv + ii * lx * lx), det = A * D - B * C, jx = (bx * D - B * by) / det, jy = (A * by - C * bx) / det;
  n.fx = (jx * c - jy * s) / h; n.fy = (jx * s + jy * c) / h; };
return { of, now, aim, hold }; })();
