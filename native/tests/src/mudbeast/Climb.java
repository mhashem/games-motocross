package mudbeast;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/** The steepest climbs of every vehicle, and of the quad in two- and in four-wheel drive (row 9). The same for the browser, where each number is explained: tests/climb.js. */
final class Climb {
  static final String[] GROUNDS = {"hard", "grass", "snow", "rock", "scree", "mud", "sand", "ice"}; static final int ROWS = 10, N = GROUNDS.length * 2 + 1; private static final double D = 1 / 120.0;
  private final Bot b; private final Engine e; private final boolean four; private Climb(int row) { b = new Bot(Check.BIKES.all[Math.min(row, Bikes.QUAD)]); e = b.e; four = row == 9; }
  private void go(boolean gas, boolean brake, int lean) { e.key.gas = gas; e.key.brake = brake; e.key.fwd = lean > 0; e.key.back = lean < 0; e.step(D, true); }
  private void calm(boolean gas) { double x = U.wrap(e.angle() - Math.atan(e.tr.slope(e.x()))) + e.turn() * .16; go(gas, false, x > .28 ? 1 : x < -.28 ? -1 : 0); }
  private void road(String p) { Level l = new Level(); l.n = "climb"; l.p = p; l.w = 5; l.help = .5; e.want4 = four; b.start(l, 1); for (int i = 0; i < 60; i++) go(false, false, 0); }
  private boolean climbs(int deg, String g, boolean stand) {
    road("flat 30|slope " + deg + " 90 " + g + "|flat 30"); if (stand) { e.jump(1180); for (int i = 0; i < 40; i++) go(false, true, 0); } else for (int i = 0; i < 2400 && e.x() < 980; i++) calm(e.speed() < 3); double end = e.x() + 840; for (int i = 0; i < 2400 && b.falls == 0; i++) { calm(true); if (e.x() > end) return true; } return false; }
  private int[] row() {
    int[] r = new int[N]; int n = 0; for (String g : GROUNDS) for (int k = 0; k < 2; k++) { for (int d = 8, miss = 0; d <= 66 && miss < 2; d++) if (climbs(d, g, k == 0)) { r[n] = d; miss = 0; } else miss++; n++; }
    for (int h = 6, miss = 0; h <= 60 && miss < 2; h += 2) { road("flat 30 0|slope 0 30 mud|step " + h + "|flat 60 0"); double edge = 1456; e.jump(edge - e.L - e.r - 8); for (int i = 0; i < 40; i++) go(false, false, 0); boolean up = false; for (int i = 0; i < 180 && !up && b.falls == 0; i++) { calm(true); up = e.x() > edge + 60; } if (up) { r[n] = h; miss = 0; } else miss++; } return r; }
  static String name(int row) { return row == 9 ? "quad4" : Check.BIKES.all[row].ph.id; }
  /** What the switch is for, in both games: up loose ground four driven wheels climb clearly steeper than two, and steeper than any motorcycle; and with two the quad is no better there than a 450. The margins are half of what was measured (docs/BIKES.md). */
  static void character(int[][] r, String who) {
    for (int g = 4; g < 7; g++) for (int k = 0; k < 2; k++) { int i = g * 2 + k; String at = who + ": " + GROUNDS[g] + (k == 0 ? " from standing" : " with a run-up"); if (r[9][i] < r[8][i] + 3) Check.fail(at + ", four driven wheels climb " + r[9][i] + " degrees and two " + r[8][i]); for (int b = 0; b < 8; b++) if (r[9][i] <= r[b][i]) Check.fail(at + ", " + name(b) + " climbs " + r[b][i] + " degrees and the quad in 4x4 " + r[9][i]); if (r[8][i] > Math.max(Math.max(r[3][i], r[4][i]), Math.max(r[5][i], r[6][i])) + 1) Check.fail(at + ", the quad climbs steeper with two driven wheels than a 450"); }
    if (r[9][16] <= r[8][16]) Check.fail(who + ": four driven wheels get up a step of " + r[9][16] + " px and two up " + r[8][16]);
  }
  static void all(String file) throws Exception {
    List<String> want = Files.readAllLines(Paths.get(file)); int[][] r = new int[ROWS][], web = new int[ROWS][N]; int worst = 0; String at = "";
    for (int k = 0; k < ROWS; k++) { r[k] = new Climb(k).row(); StringBuilder s = new StringBuilder(String.format("%-7s", name(k))); String[] w = want.get(k + 1).split(" "); if (!w[0].equals(name(k))) Check.fail("other vehicles in " + file);
      for (int i = 0; i < N; i++) { web[k][i] = Integer.parseInt(w[i + 1]); s.append(String.format(i % 2 == 0 ? "%5d" : "/%-2d", r[k][i])); int d = Math.abs(r[k][i] - web[k][i]); if (d > worst) { worst = d; at = name(k) + " column " + (i + 1); } if (d > (i < 8 ? FIRM : LOOSE)) Check.fail(name(k) + ", " + (i < 16 ? GROUNDS[i / 2] + (i % 2 == 0 ? " standing" : " run-up") : "step") + ": " + r[k][i] + " here, " + web[k][i] + " in the browser"); } System.out.println(s); }
    character(r, "Java"); character(web, "browser"); System.out.println(ROWS * N + " climbs compared with the browser; at most " + worst + " apart: " + at);
  }
  /** Degrees (px for the step) that the two games may be apart. On firm ground a bike tips over backwards at the end, or just does not, and two misses in a row end the search: measured up to 5. On loose ground and ice it digs in, which is the same in both: measured up to 1. */ private static final int FIRM = 6, LOOSE = 2;
}
