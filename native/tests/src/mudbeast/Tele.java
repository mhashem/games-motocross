package mudbeast;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;

/**
 * Replays the scenarios of telemetry/scenarios.txt, step by step, and writes each recording as it is: a few lines of text, an empty line, then every number as 8 bytes.
 * Beside each, in a file ending in .ears, what the sounds of the ride were told (tests/sounds.mjs reads them). The same for the browser: tests/telemetry.js. tools/telemetry.mjs reads the files and does all the comparing.
 */
final class Tele {
  static final class Scenario { String id, track, /** The one bike that rides it, or null: all. */ only; /** Whether a bike rides it: it has inputs for it. */ boolean has(String bike) { return (only == null || only.equals(bike)) && (drives.containsKey("") || drives.containsKey(bike)); } int world = 5, steps, /** Steps a second; the counts in the file stay in 1/120 s. */ hz = 120; double help = .5, dice; long seed = 1; double[] start; final HashMap<String, String[]> drives = new HashMap<String, String[]>(); }
  /** The same random numbers as in the browser's runs. */
  static final class Dice extends java.util.Random { private static final long serialVersionUID = 1; private long q; Dice(long seed) { q = seed; } @Override public double nextDouble() { return (double) (q = q * 16807 % 2147483647L) / 2147483647L; } }

  /** The rides of the baseline that the physics must equal now. */
  static String current() throws Exception { return "telemetry/" + new String(Files.readAllBytes(new File("telemetry/CURRENT").toPath()), StandardCharsets.UTF_8).trim() + "/scenarios.txt"; }

  static List<Scenario> read(String file) throws Exception {
    List<Scenario> all = new ArrayList<Scenario>(); Scenario s = null;
    for (String l : Files.readAllLines(new File(file).toPath(), StandardCharsets.UTF_8)) { l = l.trim(); int i = l.indexOf(' '); if (l.isEmpty() || l.charAt(0) == '#' || i < 0) continue; String k = l.substring(0, i), v = l.substring(i + 1);
      if (k.equals("scenario")) { all.add(s = new Scenario()); s.id = v; } else if (k.equals("world")) s.world = Integer.parseInt(v); else if (k.equals("help")) s.help = Double.parseDouble(v); else if (k.equals("dice")) s.dice = Double.parseDouble(v); else if (k.equals("seed")) s.seed = Long.parseLong(v); else if (k.equals("track")) s.track = v; else if (k.equals("only")) s.only = v; else if (k.equals("hz")) s.hz = Integer.parseInt(v); else if (k.equals("steps")) s.steps = Integer.parseInt(v);
      else if (k.equals("start")) { String[] p = v.split(" "); s.start = new double[6]; for (int j = 0; j < p.length; j++) s.start[j] = Double.parseDouble(p[j]); } else if (k.startsWith("drive")) s.drives.put(k.length() > 5 ? k.substring(6) : "", v.split(" ")); }
    return all;
  }
  static void place(Engine e, double[] s) {
    double x = s[0], a = Math.toRadians(s[2]), dx = Math.cos(a) * e.L / 2, dy = Math.sin(a) * e.L / 2, y = Math.max(e.hAt(x - dx) + dy, e.hAt(x + dx) - dy) + e.r + s[1] * 50; Body[] b = {e.c, e.a, e.b};
    // the wheels keep their place in the bike: hanging free, as they were just built
    Vec2 p0 = new Vec2(e.c.getLocalPoint(e.a.getPosition())), p1 = new Vec2(e.c.getLocalPoint(e.b.getPosition())); double low = (p0.y + p1.y) / 2; e.c.setTransform(new Vec2((float) (x / 50 + Math.sin(a) * low), (float) (y / 50 - Math.cos(a) * low)), (float) a);
    e.a.setTransform(new Vec2(e.c.getWorldPoint(p0)), (float) a); e.b.setTransform(new Vec2(e.c.getWorldPoint(p1)), (float) a); Vec2 c = new Vec2(e.c.getWorldCenter());
    for (Body q : b) { Vec2 p = q.getWorldCenter(); q.setLinearVelocity(Engine.VM(s[3] - s[5] * (p.y - c.y), s[4] + s[5] * (p.x - c.x))); q.setAngularVelocity((float) (q == e.c ? s[5] : -s[3] / (e.r / 50))); } e.seat();
  }
  /** on: false leaves the recorder off, to prove that it changes nothing; path then holds the bike's places, else null. */
  static Bot run(Scenario s, int k, boolean on, List<float[]> path, StringBuilder meta) { return run(s, k, on, path, null, meta); }
  /** heard: how loud each sound of the ride was in every step, and what happened, as in Ears. */
  static Bot run(Scenario s, int k, boolean on, List<float[]> path, List<double[]> heard, StringBuilder meta) {
    Bot b = new Bot(Check.BIKES.all[k]); Engine e = b.e; Level l = new Level(); l.n = s.id; l.p = s.track; l.w = s.world; l.help = s.help; l.seed = s.dice; String id = Check.BIKES.all[k].ph.id; String[] drive = s.drives.containsKey(id) ? s.drives.get(id) : s.drives.get(""); b.start(l, 1); e.set4(drive[0].indexOf('x') >= 0); e.rnd = new Dice(s.seed); double fine = s.hz / 120.0; int steps = (int) (s.steps * fine); Telemetry t = on ? e.record(steps, false) : null; if (s.start != null) place(e, s.start);
    long h = 0; for (double x = 0; x < e.tr.end + 900; x += 35) { h = (h * 31 + Pieces.jsRound(e.hAt(x) * 100)) % 1000000007L; if (h < 0) h += 1000000007L; }
    String end = "steps"; int n = 0, i = 0, left = 0;
    while (n < steps) { if (left == 0) { String w = drive[i++]; int j = w.length(); while (Character.isDigit(w.charAt(j - 1))) j--; left = (int) (Integer.parseInt(w.substring(j)) * fine); w = w.substring(0, j); e.key.gas = w.indexOf('g') >= 0; e.key.brake = w.indexOf('b') >= 0; e.key.back = w.indexOf('<') >= 0; e.key.fwd = w.indexOf('>') >= 0; e.want4 = w.indexOf('x') >= 0; }
      left--; e.step(1.0 / s.hz, true); n++; if (path != null) for (Body q : new Body[] {e.c, e.a, e.b}) path.add(new float[] {q.getPosition().x, q.getPosition().y, q.getAngle(), q.getLinearVelocity().x, q.getLinearVelocity().y, q.getAngularVelocity()}); if (heard != null) { double[] now = java.util.Arrays.copyOf(e.ears.level, Ears.N + e.ears.hits.length); System.arraycopy(e.ears.hits, 0, now, Ears.N, e.ears.hits.length); heard.add(now); } if (b.falls > 0 || e.dead > 0) { end = "fall"; break; } if (b.over) { end = "finish"; break; } }
    meta.append("scenario ").append(s.id).append("\nbike ").append(id).append("\nrows ").append(n).append("\nend ").append(end).append("\nground ").append(h).append("\nL ").append(Check.BIKES.all[k].L).append("\nr ").append(Check.BIKES.all[k].r).append('\n'); return b;
  }

  static void all(String file, String out) throws Exception {
    File dir = new File(out); dir.mkdirs(); int runs = 0; long steps = 0, before = System.nanoTime();
    for (Scenario s : read(file)) for (int k = 0; k < Bikes.COUNT; k++) { if (!s.has(Check.BIKES.all[k].ph.id)) continue;
      StringBuilder meta = new StringBuilder(); List<float[]> with = new ArrayList<float[]>(), without = new ArrayList<float[]>(); List<double[]> heard = new ArrayList<double[]>(); Telemetry t = run(s, k, true, with, heard, meta).e.tele; run(s, k, false, without, new StringBuilder());
      boolean same = with.size() == without.size(); for (int i = 0; same && i < with.size(); i++) same = java.util.Arrays.equals(with.get(i), without.get(i)); if (!same) Check.fail("telemetry: the ride " + s.id + " on " + Check.BIKES.all[k].ph.id + " changes when it is recorded");
      ByteBuffer b = ByteBuffer.allocate(t.rows() * Telemetry.N * 8).order(ByteOrder.LITTLE_ENDIAN); for (int i = 0; i < t.rows() * Telemetry.N; i++) b.putDouble(t.data[i]);
      OutputStream w = new BufferedOutputStream(new FileOutputStream(new File(dir, s.id + "." + Check.BIKES.all[k].ph.id + ".raw"))); w.write((meta + "schema " + TeleFields.VERSION + "\njava " + System.getProperty("java.version") + "\n\n").getBytes(StandardCharsets.UTF_8)); w.write(b.array()); w.close(); b = ByteBuffer.allocate(heard.size() * heard.get(0).length * 8).order(ByteOrder.LITTLE_ENDIAN); for (double[] h : heard) for (double v : h) b.putDouble(v); Files.write(new File(dir, s.id + "." + Check.BIKES.all[k].ph.id + ".ears").toPath(), b.array()); runs++; steps += t.rows(); }
    System.out.printf("%d rides, %d steps, each ridden with and without the recorder: %.1f s, written to %s%n", runs, steps, (System.nanoTime() - before) / 1e9, out);
  }
}
