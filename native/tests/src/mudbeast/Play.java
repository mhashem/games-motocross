package mudbeast;

import java.util.Random;
import java.util.TreeMap;

/** Plays the whole app by touch, without a screen: pause, several fingers, and thousands of careless touches. */
final class Play {
  private final Blank g = new Blank(); String saved = "tip=1\ncoins=900\n", shared, clip = ""; Game game; double w, h; private static final double DT = 1 / 60.0;
  private Play(double w, double h) { this.w = w; this.h = h; StringBuilder s = new StringBuilder(saved); for (int i = 0; i < 43; i++) s.append("star.").append(i).append("=7\ntime.").append(i).append("=30\n"); saved = s.toString(); open(); }
  private void open() { game = new Game(new Game.Host() { @Override public String load() { return saved; } @Override public void save(String s) { saved = s; } @Override public void share(String t) { shared = t; } @Override public String clipboard() { return clip; } @Override public int today() { return 20261227; } @Override public void quit() { } }); game.surface(g); }
  private void run(double seconds) { for (int i = 0; i < Math.max(1, (int) Math.round(seconds / DT)); i++) { game.frame(g, w, h, 0, 0, 0, 0, DT, 2); g.check(); } }
  private void tap(int id, double x, double y) { game.touch(id, 0, x, y); run(DT); game.touch(id, 2, x, y); run(DT); }
  private String place() { Engine e = game.e; return e.x() + " " + e.y() + " " + e.angle() + " " + e.cpI + " " + e.dead + " " + game.falls + " " + game.seen; }
  private void frozen(String what) { if (!game.seen.equals("stop")) { Check.fail(what + ": not paused but in " + game.seen); return; } String a = place(); run(3); if (!place().equals(a)) Check.fail(what + ": moved while paused, " + a + " to " + place()); }
  private String keys() { Engine.Keys k = game.e.key; return (k.gas ? "g" : "") + (k.brake ? "b" : "") + (k.back ? "l" : "") + (k.fwd ? "r" : ""); }
  private void keys(String want, String what) { if (!keys().equals(want)) Check.fail(what + ": holds '" + keys() + "', not '" + want + "'"); }
  private double[] pad(int i) { double[] p = game.pad(i); return new double[] {p[0] + p[2] / 2, p[1] + p[3] / 2}; }

  /** The engine is heard on a ride and nowhere else. */
  static void sound() {
    Play p = new Play(390, 844); p.game.start(0); p.run(.1); double[] stop = {35, 33}, gas = p.pad(0); for (Motor.Kind k : Motor.KINDS) k.make();
    p.game.touch(1, 0, gas[0], gas[1]); p.hears("riding"); p.tap(2, stop[0], stop[1]); p.quiet("paused"); p.game.back(); p.hears("riding again");
    p.game.synth.mute = true; p.quiet("sound off"); p.game.synth.mute = false; p.hears("sound on again"); p.game.hidden(); p.heard(.3); if (!p.game.synth.silent()) Check.fail("still sounds after leaving the game"); p.game.shown(); p.quiet("back, still paused"); p.game.back(); p.hears("riding after coming back");
    p.game.finish(); p.quiet("the end"); p.game.back(); p.quiet("menu"); System.out.println("the engine is heard on a ride and silent when paused, muted, away, at the end and in menus");
  }
  /** Runs the game and its sound together; returns the loudest sample of the last fifth. */
  private double heard(double seconds) { float[] b = new float[735]; int n = (int) Math.round(seconds * 60); double top = 0; for (int i = 0; i < n; i++) { if (!game.synth.silent() || game.run) run(DT); game.synth.render(b, b.length); for (float v : b) { if (Math.abs(v) >= 1 || v != v) Check.fail("clipped"); if (i >= n * 4 / 5) top = Math.max(top, Math.abs(v)); } } return top; }
  private void hears(String when) { double v = heard(1); if (v < .05) Check.fail("no engine, " + when + ": " + v); }
  private void quiet(String when) { run(DT); double v = heard(2.5); if (v != 0) Check.fail("not silent, " + when + ": " + v); }

  /** Chooses, paints and rides every bike; old saves open. */
  private static void bikes() {
    for (double[] z : new double[][] {{390, 844}, {844, 390}, {320, 568}}) { Play p = new Play(z[0], z[1]); boolean wide = z[0] > z[1], rows = z[1] >= 700; p.run(.3); if (!p.game.bike().n.equals("سهم")) Check.fail("an old save opens on " + p.game.bike().n);
      double y = wide ? z[1] - 12 - 68 - 28 : rows ? z[1] - 84 - 178 - 101 : z[1] - 84 - 178 - 39; boolean[] had = new boolean[Bikes.COUNT];
      for (int k = 0; k < Bikes.COUNT; k++) { if (wide) p.tap(1, (16 + z[0] - 96) / 2 + (k - (Bikes.COUNT - 1) / 2.0) * 68, y); else if (rows) p.tap(1, 16 + (k % Game.ROW + .5) * (z[0] - 32 + 8) / Game.ROW - 4, y + k / Game.ROW * 62); else if (k > 0) p.tap(1, z[0] - 40, 70 + (z[1] - 84 - 178 - 66 - 70) / 2 + 4); // the arrow
        int b = new Save(p.saved).get("bike"); if (b != k) Check.fail("chose bike " + k + " at " + z[0] + "x" + z[1] + " and got " + b); had[b] = true; p.game.start(2); p.run(.1); p.game.key(0, true); p.run(2.5); p.game.key(0, false); if (!(p.game.e.x() > 300)) Check.fail("bike " + k + " does not move"); p.game.finish(); p.run(1.2); if (!new Save(p.saved).str("ghost.2").matches("[0-8].*")) Check.fail("no ghost on bike " + k); if (p.game.made() > 3) Check.fail("keeps " + p.game.made() + " bikes in memory"); p.game.back(); p.game.back(); p.run(.1); if (!p.game.seen.equals("home")) Check.fail("not home but " + p.game.seen); }
      p.saved = p.saved.replaceAll("bike=\\d+", "bike=6").replace("coins=900", "coins=2000") + "own.6.2=1\npaint.6=2\n"; p.open(); p.run(.3); if (!p.game.bike().n.equals("قرش")) Check.fail("after opening again: " + p.game.bike().n); p.game.start(2); p.run(1); p.game.back(); p.game.back(); }
    System.out.println("all " + Bikes.COUNT + " bikes chosen by touch and ridden");
  }

  /** Mountain trails: the list, a card, another bike by one tap, a ride, the offer after three failed tries, the summit, coins once, a friend's code. */
  private static void trails() {
    for (double[] z : new double[][] {{390, 844}, {844, 390}, {320, 568}, {820, 1180}}) { Play p = new Play(z[0], z[1]); boolean wide = z[1] < 480; Game q = p.game; String at = " at " + (int) z[0] + "x" + (int) z[1]; p.run(.3); if (wide) p.tap(1, z[0] - 40, z[1] * 3.5 / 4); else p.tap(1, z[0] / 8, z[1] - 36); if (!q.seen.equals("mine")) Check.fail("not in the tracks but " + q.seen + at);
      p.tap(1, z[0] / 2 + (wide ? 150 : 0), 110); if (!q.seen.equals("trails")) Check.fail("no list of trails but " + q.seen + at); p.run(.3); q.touch(1, 0, z[0] / 3, 250); for (int i = 1; i < 10; i++) { q.touch(1, 1, z[0] / 3, 250 - i * 20); p.run(DT); } q.touch(1, 2, z[0] / 3, 70); p.run(1); if (q.openTrail() >= 0) Check.fail("scrolling opened a card" + at);
      q.trails(9); p.run(.2); double[] c = q.spots[6]; p.tap(1, c[0], c[1]); if (new Save(p.saved).get("bike") != 6 || q.openTrail() != 9) Check.fail("bike 6 not chosen on the card" + at); c = q.spots[2]; p.tap(1, c[0], c[1]); if (new Save(p.saved).get("bike") != 2) Check.fail("a pale bike cannot be chosen" + at);
      c = q.spots[Bikes.COUNT]; p.tap(1, c[0], c[1]); p.run(.2); if (!q.run) { Check.fail("the trail does not start" + at); continue; } q.key(0, true); p.run(1); q.key(0, false); for (int i = 0; i < 3; i++) q.fall(true); p.run(.1); p.tap(1, z[0] / 2, 90); if (new Save(p.saved).get("bike") == 2 || !Data.TRAILS[9].can(new Save(p.saved).get("bike"))) Check.fail("no other bike after three tries" + at); if (!q.run) Check.fail("the ride did not go on" + at); int coins = new Save(p.saved).coins(); q.finish(); p.run(1.2); Save s = new Save(p.saved);
      if (!(s.summit(9) > 0) || s.coins() != coins + Data.TRAILS[9].pay || s.str("hi.ghost.9").isEmpty() || s.get("hi.bike.9") != s.get("bike")) Check.fail("the summit was not saved" + at); q.trail(9); p.run(.5); q.finish(); p.run(1.2); if (new Save(p.saved).coins() != s.coins()) Check.fail("coins twice" + at); p.open(); p.run(.2); if (p.game.sv.summits() != 1) Check.fail("the summit is gone after opening again" + at);
      if (!p.game.open("WW1:P" + Codes.e(9, 2) + "~" + s.str("hi.ghost.9") + ":")) Check.fail("code of a trail" + at); p.run(.3); if (!p.game.run) Check.fail("a friend's trail does not start" + at); if (p.game.open("WW1:P__:")) Check.fail("a trail that does not exist" + at); p.game.back(); p.frozen("a trail" + at); }
    System.out.println("mountain trails: list, card, bikes, offer, summit and code");
  }
  /** The 4x4 button of the quad: size and place at every screen, several fingers, sliding over it, none on a motorcycle, the keyboard, kept in the save; one colour in the garage. */
  private static void four() {
    for (double[] z : new double[][] {{390, 844}, {844, 390}, {320, 568}, {820, 1180}}) { String at = " at " + (int) z[0] + "x" + (int) z[1]; Play p = new Play(z[0], z[1]); Game q = p.game; q.start(2); p.run(.2); double[] r = q.pad4(); double X = r[0] + r[2] / 2, Y = r[1] + r[3] / 2;
      if (q.has4()) Check.fail("a motorcycle has the 4x4 button" + at); p.tap(5, X, Y); q.flip4(); if (q.e.want4 || new Save(p.saved).get("four") != 0) Check.fail("4x4 on a motorcycle" + at);
      p.saved = p.saved.replaceAll("bike=\\d+\n", "") + "bike=8\n"; p.open(); q = p.game; q.start(2); p.run(.2); r = q.pad4(); X = r[0] + r[2] / 2; Y = r[1] + r[3] / 2; if (!q.has4() || q.e.want4) Check.fail("the quad does not start with two driven wheels" + at);
      for (int i = 0; i < 4; i++) { double[] b = q.pad(i); double d = Math.hypot(Math.max(Math.max(b[0] - r[0] - r[2], 0), r[0] - b[0] - b[2]), Math.max(Math.max(b[1] - r[1] - r[3], 0), r[1] - b[1] - b[3])); if (d < 30) Check.fail("the 4x4 button is only " + d + " from another" + at); } if (r[1] < 64 || r[0] < 0 || Math.min(r[2], r[3]) < 48) Check.fail("the 4x4 button is in a bad place" + at);
      double[] gas = p.pad(0), back = p.pad(2), fwd = p.pad(3); q.touch(1, 0, gas[0], gas[1]); q.touch(2, 0, X, Y); p.run(DT); p.keys("g", "4x4 with the gas held" + at); if (!q.e.want4) Check.fail("4x4 not at the first touch" + at); q.touch(2, 2, X, Y); p.run(.5); if (!q.e.want4 || q.e.in4 < 1) Check.fail("4x4 did not stay" + at);
      q.touch(2, 0, back[0], back[1]); q.touch(3, 0, X, Y); p.keys("gl", "three fingers" + at); q.touch(3, 2, X, Y); if (q.e.want4) Check.fail("the second touch did not switch back" + at); q.touch(2, 2, back[0], back[1]); q.touch(2, 0, fwd[0], fwd[1]); q.touch(2, 1, X, Y); p.keys("gr", "slid over the 4x4 button" + at); if (q.e.want4) Check.fail("sliding over it switched" + at); q.touch(2, 2, X, Y);
      q.touch(2, 0, X, Y); q.touch(2, 1, back[0], back[1]); p.keys("g", "slid off the 4x4 button" + at); q.touch(2, 2, back[0], back[1]); if (!q.e.want4) Check.fail("4x4 lost" + at); q.touch(1, 2, gas[0], gas[1]); p.run(.1); q.back(); p.frozen("4x4 paused" + at); boolean was = q.e.want4; q.flip4(); p.tap(4, X, Y); if (q.seen.equals("stop") && q.e.want4 != was) Check.fail("4x4 switched on the pause card" + at);
      p.open(); p.game.start(3); p.run(.2); if (!p.game.e.want4) Check.fail("4x4 is not kept" + at); if (new Save(p.saved).get("paint.8") != 0) Check.fail("a painted quad" + at); }
    // a save of the game with eight bikes opens as it was
    Play p = new Play(390, 844); p.saved = "bike=7\npaint.7=2\nown.7.2=1\nghost.0=7ABCAAAAAAAA\nstar.0=7\ntime.0=20\n"; p.open(); p.run(.3); if (!p.game.bike().n.equals("شرار")) Check.fail("a save with eight bikes opens on " + p.game.bike().n); p.game.start(0); p.run(.3); if (p.game.has4()) Check.fail("4x4 on the bike of an old save");
    System.out.println("the 4x4 button: four screens, up to three fingers, motorcycles, pause and saves");
  }
  /** Opens the game, or a ride, with one picture at most in each frame, as on a very slow phone, and looks at the first whole frame after it. meddle: what goes on meanwhile, once a frame. */
  private long slowly(String what, int least, Runnable meddle) { boolean pieces = least != 0;
    int n = 0; long s; do { int had = Blank.made; g.sum(); game.frame(g, w, h, 0, 0, 0, 0, DT, 2); g.check(); s = g.sum(); if (pieces && Blank.made - had > (game.ready() ? 4 : 2)) Check.fail(what + ": " + (Blank.made - had) + " pictures in one frame"); if (meddle != null && !game.ready()) meddle.run(); } while (!game.ready() && ++n < 2000); if (n < least || n >= 2000) Check.fail(what + ": ready after " + n + " frames"); return s; }
  /** The pictures are made in small pieces, so the phone can pause, turn or leave the game between any two of them; and they are the same pictures as if made at once. */
  private static void opening() {
    int n = 0; for (double[] z : new double[][] {{390, 844}, {844, 390}}) for (int i = 0; i < 100; i += 11) {
      StringBuilder save = new StringBuilder("tip=1\npaint.0=2\nown.0.2=1\n"); for (int k = 0; k < i; k++) save.append("star.").append(k).append("=7\n"); if (i % 33 == 22) save.append("bike=8\nfour=1\n"); /* the quad too */ long home = 0, ride = 0;
      for (int way = 0; way < 4; way++) { // 0 all at once, 1 in pieces, 2 leaving and touching in every frame, 3 turning, and the phone takes the graphics away
        String what = "opening at level " + (i + 1) + ", " + (int) z[0] + " wide, way " + way; final Play p = new Play(z[0], z[1]); final Game[] q = new Game[1]; p.saved = save.toString(); p.open(); q[0] = p.game; if (way == 1 || way == 3) p.game.slice(0); if (way == 2) p.game.hurry(true);
        Runnable leave = way != 2 ? null : new Runnable() { @Override public void run() { q[0].hidden(); q[0].back(); q[0].touch(1, 0, 40, 40); q[0].touch(1, 2, 40, 40); q[0].shown(); } };
        if (way == 3) { for (int k = 0; k < 90; k++) { double t = p.w; p.w = p.h; p.h = t; if (k % 20 == 13) p.game.surface(p.g); p.game.frame(p.g, p.w, p.h, 0, 0, 0, 0, DT, 2); p.g.check(); } p.game.surface(p.g); }
        long s = p.slowly(what, way == 0 ? 0 : 25, leave); if (way == 0) home = s; else if (s != home && way < 3) Check.fail(what + ": another picture of the first screen"); if (!p.game.seen.equals("home") || p.game.synth.mute) Check.fail(what + ": in " + p.game.seen);
        if (i % 2 == 0) p.game.start((i + 30) % 100); else p.game.trail(i / 9); s = p.slowly(what + ", a ride", way == 0 ? 0 : 1, leave); if (way == 0) ride = s; else if (way == 1 && s != ride) Check.fail(what + ": another picture of the ride");
        if (way == 2) { p.frozen(what + ", left while the ride loads"); p.game.back(); } if (!p.game.run) Check.fail(what + ": the ride does not start"); n++; } }
    System.out.println("opened " + n + " times, most of them picture by picture while leaving, turning and touching: the same screens as when made at once");
  }
  /** The result of a ride on small and large screens: nothing below the edge, and words that can be read. With the row about the next world, which makes it longest. */
  private static void results() {
    for (double[] z : new double[][] {{360, 640}, {320, 568}, {390, 844}, {820, 1180}, {640, 360}, {568, 320}, {844, 390}}) for (int way = 0; way < 3; way++) {
      Play p = new Play(z[0], z[1]); p.saved = way == 1 ? "tip=1\nstar.8=1\n" : "tip=1\n"; p.open(); if (way == 2) p.game.mountain(); else p.game.start(way == 1 ? 9 : 0); p.run(.5); p.game.finish(); p.run(2); String at = " on the result, way " + way + " at " + (int) z[0] + "x" + (int) z[1];
      if (!p.game.seen.equals("end")) Check.fail("no result" + at); if (p.game.ui.foot > z[1]) Check.fail("a button reaches " + (int) (p.game.ui.foot - z[1]) + " below the screen" + at); if (p.game.ui.tiny < 13) Check.fail("words of " + p.game.ui.tiny + " on a button" + at); }
    System.out.println("results fit on seven screens");
  }
  /** Records: the best distance is kept at a pause and when starting again; a friend's track of another day leaves today's result alone. And the key R and the wheel of a mouse. */
  private static void records() {
    for (int way = 0; way < 2; way++) { Play p = new Play(390, 844); p.saved = "tip=1\nfar=5\n"; p.open(); p.game.endless(); p.run(.1); p.game.e.jump(1000); p.run(.1); if (way == 0) p.game.hidden(); else p.game.restart(); p.run(.2); int far = new Save(p.saved).get("far"); if (far < 10) Check.fail("the best distance is lost, way " + way + ": " + far); if (way == 1 && !(p.game.e.x() < 500)) Check.fail("R does not start again"); }
    Play p = new Play(390, 844); int today = 20261227; p.saved = "tip=1\nday.date=" + today + "\nday.time=25.5\nday.ghost=0ABCAAAAAAAA\n"; p.open(); p.run(.1);
    if (!p.game.open("WW1:D" + Codes.e(20261220, 5) + "~0AB7AAAAAAAA:")) Check.fail("an old daily track does not open"); p.run(.5); p.game.finish(); p.run(1.2); Save s = new Save(p.saved); if (s.get("day.date") != today || s.num("day.time") != 25.5) Check.fail("a friend's track of another day wiped out today's result: " + s.get("day.date"));
    p.game.back(); p.run(.1); p.tap(1, 390 * 2.5 / 4, 844 - 36); if (!p.game.seen.equals("levels")) Check.fail("not on the map but in " + p.game.seen); p.run(.1); double was = p.game.scroll; p.game.wheel(3); p.run(.1); if (!(p.game.scroll > was + 100)) Check.fail("the wheel of the mouse does not move the map");
    System.out.println("records are kept at a pause, at a new start and beside a friend's old track");
  }
  static void all() {
    results(); records(); opening(); bikes(); trails(); four(); int n = 0; double[][] sizes = {{390, 844}, {844, 390}, {320, 568}};
    for (double[] z : sizes) { Play p = new Play(z[0], z[1]); double[] stop = {35, 33};
      for (int i : new int[] {0, 3, 12, 27, 44, 55, 77, 99}) for (double wait : new double[] {.5, 2.5}) { p.game.start(i); p.run(.1); p.game.touch(1, 0, p.pad(0)[0], p.pad(0)[1]); p.run(wait); p.tap(2, stop[0], stop[1]); p.frozen("level " + (i + 1)); p.keys("", "paused with the gas held"); p.game.back(); if (!p.game.run) Check.fail("does not go on after a pause"); p.game.touch(1, 2, 0, 0); n++; }
      p.game.start(4); p.run(.1); p.game.e.jump(p.game.e.tr.end - 90); p.game.key(0, true); p.run(.15); p.game.back(); p.frozen("just before the finish"); p.game.key(0, false); p.game.back(); n++;
      p.game.endless(); p.run(.6); p.game.back(); p.frozen("endless"); p.game.mountain(); p.run(.6); p.game.back(); p.frozen("mountain"); n += 2;
      p.game.start(4); p.run(.1); p.game.finish(); p.run(.2); p.game.back(); p.run(1); if (!p.game.seen.equals("end")) Check.fail("the back button lost the result, now in " + p.game.seen); p.game.back(); n++;
      p.game.start(2); p.game.hidden(); p.run(.3); p.frozen("left while loading"); p.game.shown(); n++;
      p.game.start(2); p.run(.1); double[] gas = p.pad(0), brake = p.pad(1), back = p.pad(2), fwd = p.pad(3); Game q = p.game;
      q.touch(1, 0, gas[0], gas[1]); q.touch(2, 0, back[0], back[1]); p.keys("gl", "two at once"); q.touch(2, 2, back[0], back[1]); p.keys("g", "one let go"); q.touch(1, 1, brake[0], brake[1]); p.keys("b", "slide to the brake"); q.touch(1, 1, gas[0], gas[1] - 90); p.keys("b", "slid off the edge"); q.touch(1, 1, gas[0], gas[1]); p.keys("g", "back to the gas"); q.touch(2, 0, gas[0], gas[1]); q.touch(1, 2, gas[0], gas[1]); p.keys("g", "a second finger on the same control"); q.touch(2, 2, gas[0], gas[1]); p.keys("", "all let go");
      q.touch(1, 0, (back[0] + fwd[0]) / 2, back[1]); if (p.keys().length() != 1) Check.fail("a touch between two controls holds '" + p.keys() + "'"); q.cancel(1); p.keys("", "touch taken away"); n += 8; }
    TreeMap<String, Integer> seen = new TreeMap<String, Integer>();
    for (int s = 1; s <= 6; s++) { Play p = new Play(sizes[s % 3][0], sizes[s % 3][1]); Random r = new Random(s); p.run(DT); boolean[] on = new boolean[4]; double[] at = new double[8];
      for (int i = 0; i < 12000; i++) { int id = r.nextInt(3); double x = r.nextDouble() * p.w, y = r.nextInt(2) == 0 ? p.h - r.nextDouble() * 130 : r.nextDouble() * p.h; if (on[id]) { if (r.nextInt(3) == 0) p.game.touch(id, 1, x, y); else { if (r.nextInt(12) == 0) p.game.cancel(id); else p.game.touch(id, 2, at[id * 2], at[id * 2 + 1]); on[id] = false; } } else { p.game.touch(id, 0, x, y); at[id * 2] = x; at[id * 2 + 1] = y; on[id] = true; }
        if (r.nextInt(400) == 0) p.game.back(); if (r.nextInt(900) == 0) { p.game.hidden(); p.game.shown(); } if (r.nextInt(1500) == 0) { double t = p.w; p.w = p.h; p.h = t; } if (r.nextInt(3000) == 0) { p.open(); p.run(DT); } if (i % 3 == 0) p.run(DT); String v = p.game.seen; seen.put(v, seen.containsKey(v) ? seen.get(v) + 1 : 1);
        if (p.game.run && !v.equals("game")) { Check.fail("riding behind " + v); return; } if (!v.equals("game") && !p.keys().isEmpty()) { Check.fail("a control is stuck in " + v); return; } if (Double.isNaN(p.game.e.x())) { Check.fail("the bike is lost"); return; } } }
    System.out.println(n + " pause and touch cases, 72000 careless touches in: " + seen); for (String v : new String[] {"home", "levels", "garage", "mine", "trails", "draw", "code", "game", "stop"}) if (!seen.containsKey(v)) Check.fail("never came to " + v);
  }
}
