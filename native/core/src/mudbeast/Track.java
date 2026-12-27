package mudbeast;

import java.util.ArrayList;
import java.util.Arrays;

/** The road: heights, and everything standing on it, built from a level's list of pieces. */
public final class Track {
  public static final class Zone { public String t; public double a, b; Zone(String t, double a, double b) { this.t = t; this.a = a; this.b = b; } }
  public static final class Pool { public double a, b, l; public int n; public boolean deep; double[] y, v; Pool(double a, double b, double l, int n, boolean deep) { this.a = a; this.b = b; this.l = l; this.n = n; this.deep = deep; y = new double[n]; v = new double[n]; } }
  public static final class Pit { public double a, b, y; Pit(double a, double b, double y) { this.a = a; this.b = b; this.y = y; } }
  public static final class Star { public double x, y, up; public int v = 1; public boolean got; Star(double x, double y, double up) { this.x = x; this.y = y; this.up = up; } }
  static final class Prop { final boolean tree; final int i; final double x, s; Prop(boolean tree, int i, double x, double s) { this.tree = tree; this.i = i; this.x = x; this.s = s; } }
  static final class Bridge { double x0, x1, y, w; ArrayList<org.jbox2d.dynamics.Body> pl = new ArrayList<org.jbox2d.dynamics.Body>(); Bridge(double x0, double x1, double y) { this.x0 = x0; this.x1 = x1; this.y = y; } }

  static final double ST = U.ST, NO = Double.NaN;
  public double[] h = new double[2048]; public int hn;
  public ArrayList<Zone> zones = new ArrayList<Zone>(); public ArrayList<Pool> pools = new ArrayList<Pool>(); public ArrayList<Pit> pits = new ArrayList<Pit>(); public ArrayList<Ob> obs = new ArrayList<Ob>(); public ArrayList<Star> stars = new ArrayList<Star>();
  ArrayList<Prop> props = new ArrayList<Prop>(); ArrayList<Bridge> bridges = new ArrayList<Bridge>(); public ArrayList<Double> cps = new ArrayList<Double>();
  public double end, /** Height of the summit, on a mountain trail. */ top; private double e, sd, propX = -300;

  public double hAt(double x) { return heightAt(h, hn, 0, x); }
  static double heightAt(double[] h, int hn, int first, double x) { double i = U.clamp(x / ST - first, 0, hn - 1.001); int j = (int) i; return U.mix(h[j], h[j + 1], i - j); }
  public double slope(double x) { return (hAt(x + 12) - hAt(x - 12)) / 24; }
  public Zone zoneAt(double x) { for (int i = 0; i < zones.size(); i++) { Zone z = zones.get(i); if (x >= z.a && x < z.b) return z; } return null; }
  public Pool poolAt(double x) { for (int i = 0; i < pools.size(); i++) { Pool p = pools.get(i); if (x > p.a && x < p.b) return p; } return null; }
  static double fade(Zone z, double x) { return U.ease(U.clamp(Math.min(x - z.a, z.b - x) / 46, 0, 1)); }

  // ---- laying helpers
  private double R() { return U.hash(sd++, 41); }
  private double X() { return hn * ST; }
  private void put(double v, double r) { if (hn == h.length) h = Arrays.copyOf(h, hn * 2); h[hn] = v + r * (2.4 * Math.sin(hn * .9) + 2.2 * (U.hash(hn, 42) - .5)); hn++; }
  private void flat(double n, double r) { for (int i = 0; i < n; i++) put(e, r); }
  private void to(double d, double n) { double s = e; for (int i = 1; i <= n; i++) { e = s + d * U.ease(i / n); put(e, 1); } }
  private void star(double x, double y) { stars.add(new Star(x, y, NO)); }
  private void row(double x, int n, double up) { for (int i = 0; i < n; i++) stars.add(new Star(x + i * 40, NO, up)); }
  private void rowAt(double x, int n, double y) { for (int i = 0; i < n; i++) stars.add(new Star(x + i * 40, y, NO)); }
  private Ob ob(String k, double x, double y) { Ob o = new Ob(k, x, y); obs.add(o); return o; }
  private Ob part(String k, double x, double y) { Ob o = ob(k, x, y); o.own = true; return o; }
  private Pit pit(double w, double deep) { double x0 = X(); int n = (int) Math.round(w / ST); for (int i = 0; i < n; i++) put(e - deep, 2); Pit p = new Pit(x0 - ST, X(), e); pits.add(p); return p; }
  private void gap(double a, double w) { flat(20, .2); for (int i = 1; i <= 18; i++) put(e + a * Math.pow(i / 18.0, 1.8), .2); double x = X(); pit(w, 230); for (int i = 0; i < 4; i++) star(x + w * (.1 + i * .27), e + a + 52 + 44 * Math.sin(Math.PI * (.2 + i * .2))); for (int i = 1; i <= 5; i++) put(e + 12, .2); for (int i = 1; i <= 12; i++) put(e + 12 * (1 - i / 12.0), .4); flat(5, .4); }
  private void pad() { part("boost", X(), 0).w = 98; }
  private void piles(String k, double x) { for (int i = 0; i < 6; i++) ob(k, x + i % 3 * 31 + (i > 2 ? 15 : 0) + (i > 4 ? 15 : 0), 16 + (i > 4 ? 60 : i > 2 ? 30 : 0)).dyn = true; }

  public static final String[] PIECES = {"flat", "hill", "to", "slope", "drop", "step", "logs", "mud", "water", "rocks", "whoops", "jump", "ramp", "gap", "bridge", "crumble", "seesaw", "lift", "stones", "loose", "cp", "coins", "ice", "sand", "boost", "leap", "spring", "fan", "wind", "tunnel", "hammer", "drum", "elevator", "rise", "ledges", "chasm", "crack", "gate", "rope"};
  /** How deep a chasm between two rocks is, px. */
  static final double DEEP = 460;
  /** A number in a piece, or what it is when left out. */
  private static double num(String[] t, int i, double or) { return t.length > i ? Double.parseDouble(t[i]) : or; }

  /** Lays one piece, such as "mud 40 2". */
  private void piece(String q) {
    String[] t = q.trim().split(" "); String k = t[0]; double[] v = {NO, NO}; for (int i = 1; i < t.length && i < 3; i++) if (!Character.isLetter(t[i].charAt(0))) v[i - 1] = Double.parseDouble(t[i]);
    double a = v[0], b = v[1], x, x0; Pit p; Ob o; int n = a != a ? 0 : (int) a;
    switch (k) {
      case "flat": flat(a, b != b ? 1 : b); break;
      case "to": to(a, b); break;
      // an even climb of so many degrees, for the test bench and for mountains
      case "slope": { x = X(); double up = Math.tan(Math.toRadians(a)) * ST; for (int i = 1; i <= b; i++) put(e += up * Math.min(1, i / 6.0), .3); if (t.length > 3 && !t[3].equals("hard")) zones.add(new Zone(t[3], x, X())); break; }
      case "cp": flat(16, .5); cps.add(X() - 120); break;
      case "coins": row(X() + 60, n, 46); break;
      case "hill": x = X(); for (int i = 1; i <= b; i++) put(e + a * Math.pow(Math.sin(Math.PI * i / b), 2), 1); row(x + b * ST * .32, 4, 50); break;
      case "drop": for (int i = 1; i <= 7; i++) put(e - a * U.ease(i / 7.0), .4); e -= a; break;
      case "step": flat(5, .2); e += a; put(e, 0); flat(3, .2); break;
      case "logs": for (int i = 0; i < n; i++) { flat(b != b ? 12 : b, .5); x = X(); ob("log", x, 0).r = 12 + R() * 4; } flat(8, .5); break;
      case "mud": x = X(); row(x + 60, 5, 44); for (int i = 1; i <= n; i++) put(e - 26 * Math.sqrt(Math.max(0, Math.sin(Math.PI * i / n))), .8); zones.add(new Zone("mud", x, X())); if (b == b) for (int i = 1; i <= b; i++) ob("log", x + (X() - x) * i / (b + 1), 0).r = 12.5; break;
      case "water": x = X(); for (int i = 1; i <= n; i++) put(e - b * U.ease(Math.min(1, 2.4 * Math.sin(Math.PI * i / n))), .8); x0 = X(); zones.add(new Zone("water", x, x0)); pools.add(new Pool(x, x0, e - 7, (int) Math.ceil((x0 - x) / 9) + 1, false)); row(x + (x0 - x) * .35, 4, 62); break;
      case "rocks": x = X(); for (int i = 0; i < n; i++) { flat(1, 1.4); if (i > 2 && i < n - 3 && R() < .42) { o = ob("rock", X(), 0); o.r = 8 + R() * 9; o.s = R() * 99; } } zones.add(new Zone("rock", x, X())); row(x + 120, 5, 56); break;
      case "whoops": for (int i = 1; i <= n * 9; i++) put(e + b * (1 - Math.cos(i / 9.0 * U.TAU)), .4); break;
      case "jump": for (int i = 1; i <= 20; i++) put(e + a * Math.pow(i / 20.0, 2), .3); x = X(); for (int i = 1; i <= 9; i++) put(e + a * (1 - i / 9.0 * .55), .6); for (int i = 1; i <= 24; i++) put(e + a * .45 * (1 - U.ease(i / 24.0)), .6); for (int i = 0; i < 5; i++) star(x + 30 + i * 52, e + a + 44 + 52 * Math.sin(Math.PI * (.15 + i * .17))); break;
      case "ramp": flat(14, .3); x = X(); o = ob("ramp", x - 150, e - 3); o.w = 150; o.h = 56; for (int i = 1; i <= 4; i++) put(e - 62 * U.ease(i / 4.0), 1); x0 = X() - 30; for (int i = 0; i < 6; i++) put(e - 62, 1); for (int i = 1; i <= 11; i++) put(e - 62 * (1 - U.ease(i / 11.0)), 1); zones.add(new Zone("mud", x0, x0 + 130)); for (int i = 0; i < 4; i++) star(x + 10 + i * 52, e + 96 + 34 * Math.sin(Math.PI * i / 3)); break;
      case "gap": gap(a, b); break;
      case "bridge": flat(6, 1); flat(4, 0); x0 = X(); for (int i = 1; i <= 3; i++) put(e - 170 * i / 3.0, 1); for (int i = 0; i < 28; i++) put(e - 170, 2); for (int i = 1; i <= 3; i++) put(e - 170 * (1 - i / 3.0), 1); x = X(); bridges.add(new Bridge(x0 - 14, x, e)); zones.add(new Zone("water", x0 + 14, x - 14)); pools.add(new Pool(x0 + 10, x - 10, e - 118, (int) Math.ceil((x - x0) / 9), true)); rowAt(x0 + 120, 6, e + 48); flat(6, .3); break;
      case "crumble": { flat(12, .2); p = pit(a, 230); int m = (int) Math.round((p.b - p.a) / 38); double w = (p.b - p.a) / m; for (int i = 0; i < m; i++) { o = ob("plank", p.a + w * (i + .5), e - 5); o.w = w; o.i = i; } rowAt(p.a + a * .3, 4, e + 46); flat(8, .3); break; }
      case "seesaw": flat(14, .1); x = X(); for (int i = 0; i < 22; i++) put(e, 0); ob("saw", x + 11 * ST, e + 34).w = 270; star(x + 11 * ST, e + 96); star(x + 11 * ST + 60, e + 92); flat(12, .3); break;
      case "lift": flat(14, .2); p = pit(a, 230); o = ob("lift", 0, e - 7); o.x0 = p.a + 82; o.x1 = p.b - 82; o.w = 150; star((p.a + p.b) / 2, e + 70); flat(12, .3); break;
      case "stones": { flat(12, .2); double tot = n * (62 + b) + b; x0 = X(); int m = (int) Math.round(tot / ST); for (int i = 0; i < m; i++) put(e - 120, 2); double A = x0 - ST, B = X(); zones.add(new Zone("water", A + 12, B - 12)); pools.add(new Pool(A + 8, B - 8, e - 46, (int) Math.ceil((B - A) / 9), true)); double w = (B - A - b) / n; for (int i = 0; i < n; i++) { o = ob("pillar", A + b + w * i + (w - b) / 2, e); o.w = w - b; o.s = i; } for (int i = 0; i < 4; i++) star(A + (B - A) * (.2 + .2 * i), e + 50); flat(10, .3); break; }
      case "loose": flat(8, .3); piles(t[1], X()); flat(14, .3); break;
      // special parts: see Parts
      case "ice": { x = X(); double s = e, d = b != b ? 0 : b; row(x + 70, 4, 44); for (int i = 1; i <= n; i++) { e = s + d * U.ease(i / (double) n); put(e, .12); } zones.add(new Zone("ice", x, X())); flat(6, .4); break; }
      case "sand": x = X(); row(x + 60, 5, 56); for (int i = 1; i <= n; i++) put(e + (b != b ? 6 : b) * (1 - Math.cos(i / 11.0 * U.TAU)) * Math.min(1, (n - i) / 6.0), .7); zones.add(new Zone("sand", x, X())); flat(4, .4); break;
      case "boost": flat(6, .2); pad(); flat(9, .1); break;
      case "leap": flat(4, .2); pad(); flat(7, .1); gap(46, a); flat(8, .3); break;
      case "spring": flat(12, .2); o = part("spring", X(), e); o.w = 84; o.h = a; x = X() + 42; flat(15, 0); e += a; put(e, 0); for (int i = 0; i < 4; i++) star(x + 40 + i * 48, e + 48 + 34 * Math.sin(Math.PI * (.2 + i * .2))); flat(24, .2); break;
      case "fan": { flat(16, .2); p = pit(a, 230); o = part("fan", (p.a + p.b) / 2, e); o.a = p.a; o.b = p.b; o.pulse = b == 1; int m = Math.max(3, (int) Math.round(a / 90)); for (int i = 0; i < m; i++) star(p.a + a * (i + .7) / m, e + 118); flat(18, .2); break; }
      case "wind": x = X(); row(x + 90, 5, 50); for (int i = 1; i <= n; i++) put(e + 16 * (1 - Math.cos(i / a * U.TAU * Math.max(1, Math.round(a / 20)))), .6); o = part("wind", X(), 0); o.a = x; o.b = X(); o.f = b; break;
      case "tunnel": flat(8, .3); x = X(); for (int i = 1; i <= n; i++) put(e + 4.5 * (1 - Math.cos(i / 8.0 * U.TAU)) * Math.min(1, (n - i) / 5.0), .3); o = part("roof", X(), e + 141); o.x0 = x + 16; o.x1 = X() - 16; row(x + 80, 5, 40); flat(8, .3); break;
      case "hammer": for (int i = 0; i < n; i++) { flat(i > 0 ? 21 : 26, .3); o = part("hammer", X(), e + 306); o.l = 226; o.ph = R() * U.TAU; o.sp = 1.55 + R() * .3; } flat(16, .3); break;
      case "drum": flat(8, .2); for (int i = 0; i < n; i++) { o = part("drum", X() + 7, e - 19); o.r = 34; o.sp = i % 2 == 1 ? 2.2 : 3.6; flat(8, .2); } flat(4, .3); break;
      case "elevator": flat(14, .2); p = pit(168, 250); o = part("elev", (p.a + p.b) / 2, 0); o.y0 = e - 7; o.y1 = e + a - 7; o.w = 158; star(o.x, e + a * .5 + 50); star(o.x, e + a + 60); e += a; flat(18, .2); break;
      // mountains
      // a climb (or a way down) with a rounded top, on its own ground, with k fallen trunks or rocks lying on it
      case "rise": { x = X(); double up = Math.tan(Math.toRadians(a)) * ST; for (int i = 1; i <= b; i++) put(e += up * Math.min(1, Math.min(i / 6.0, (b - i + 1) / 5)), .3); if (t.length > 3 && !t[3].equals("hard")) zones.add(new Zone(t[3], x, X())); if (t.length > 5) { x0 = X(); int m = (int) num(t, 5, 0); for (int i = 1; i <= m; i++) { o = ob(t[4], x + (x0 - x) * i / (m + 1), 0); o.r = (t[4].equals("log") ? 11 : 8) + R() * 5; o.s = R() * 99; } } else row(x + b * ST * .4, 4, 48); break; }
      // steps cut in the rock: each goes up h, then on at so many degrees
      case "ledges": { x = X(); double up = Math.tan(Math.toRadians(num(t, 3, 0))) * ST; for (int i = 0; i < n; i++) { for (int j = 0; j < 9; j++) put(e += up, .3); e += b; put(e, 0); } for (int j = 0; j < 4; j++) put(e, .2); zones.add(new Zone(t.length > 4 ? t[4] : "rock", x, X())); break; }
      // a chasm to jump: width, height of the lip, and how much higher the other side is
      case "chasm": { double lip = num(t, 2, 0), up = num(t, 3, 0); flat(8, .2); for (int i = 1; i <= 12; i++) put(e + lip * Math.pow(i / 12.0, 1.8), .2); x = X(); p = pit(a, DEEP); p.y = Math.min(e, e + up); for (int i = 0; i < 4; i++) star(x + a * (.1 + i * .27), e + lip + up * i / 3 + 48 + 34 * Math.sin(Math.PI * (.2 + i * .2))); e += up; flat(10, .2); break; }
      // a split across a climb: width, and how much higher the other side is. It takes speed, and so power
      case "crack": { x = X(); p = pit(a, DEEP); e += b; for (int i = 0; i < 4; i++) star(x + a * (.1 + i * .27), e + 44); flat(12, .2); break; }
      // a low arch in the rock
      case "gate": flat(5, .2); x = X(); flat(8, .2); o = part("roof", X(), e + (a != a ? 136 : a)); o.x0 = x + 8; o.x1 = X() - 8; o.rock = true; row(x + 20, 2, 40); flat(6, .3); break;
      // a rope bridge over a chasm
      case "rope": { flat(6, .2); flat(4, 0); x0 = X(); for (int i = 0; i < 34; i++) put(e - DEEP, 2); x = X(); bridges.add(new Bridge(x0 - 14, x, e)); pits.add(new Pit(x0 - 14, x, e - 60)); rowAt(x0 + 120, 6, e + 48); flat(6, .3); break; }
      default: throw new IllegalArgumentException("unknown track piece: " + k);
    }
  }
  private void run(String s) { for (String q : s.split("\\|")) piece(q); }
  private void settle(boolean more) { for (Star s : stars) if (s.y != s.y) { Pool p = poolAt(s.x); s.y = Math.max(hAt(s.x), p == null ? -1e9 : p.l) + s.up; } trees(more); }
  private void trees(boolean more) {
    double x = propX; next:
    for (; x < X() + (more ? -250 : 900); x += 60 + U.hash(x, 51) * 150) {
      for (Pit p : pits) if (x > p.a - 30 && x < p.b + 30) continue next; for (Bridge b : bridges) if (x > b.x0 - 20 && x < b.x1 + 20) continue next; for (Pool p : pools) if (x > p.a - 10 && x < p.b + 10) continue next;
      boolean t = U.hash(x, 52) < .5; props.add(new Prop(t, (int) (U.hash(x, 53) * (t ? 5 : 3)), x, t ? .62 + U.hash(x, 54) * .55 : .55 + U.hash(x, 54) * .6)); }
    propX = x;
  }
  /** Endless mode: more road at the end. */
  void extend(String s) { run(s); settle(true); }

  public Track(Level l, String first) {
    sd = l.seed * 1000; flat(40, .6); cps.add(200.0);
    if (l.draw != null) drawn(l); else run(l.endless ? first : l.p);
    if (l.endless) { end = Double.POSITIVE_INFINITY; settle(true); return; }
    flat(16, .4); end = X(); if (l.trail > 0) { top = e; flat(24, .5); to(-1500, 106); } else flat(130, .5); settle(false);
  }

  // ---- a track drawn with a finger
  private void drawn(Level l) {
    double[] H = l.draw; double x0 = X(), y0 = e; ArrayList<double[]> area = new ArrayList<double[]>();
    for (int i = 0; i < H.length - 1; i++) for (int k = 0; k < 3; k++) { e = y0 + U.mix(H[i], H[i + 1], U.ease(k / 3.0) * .4 + k / 3.0 * .6) - H[0]; put(e, .35); }
    e = y0 + H[H.length - 1] - H[0];
    for (int q = 0; q < l.stampKind.length; q++) {
      char k = l.stampKind[q]; int at = l.stampAt[q]; double x = x0 + at * 42, w = k == 'm' ? 330 : k == 'w' ? 380 : 340; int a = (int) Math.round((x - w / 2) / ST), b = (int) Math.round((x + w / 2) / ST); double A = a * ST, B = b * ST, L = b - a;
      if (k == 'm') { for (int j = a; j <= b; j++) h[j] -= 24 * Math.sqrt(Math.max(0, Math.sin(Math.PI * (j - a) / L))); zones.add(new Zone("mud", A, B)); area.add(new double[] {A, B}); row(A + 60, 5, 44); }
      else if (k == 'w') { double lv = Math.min(h[a], h[b]) - 6; for (int j = a; j <= b; j++) h[j] = U.mix(h[j], lv - 40, U.ease(Math.min(1, 2.2 * Math.sin(Math.PI * (j - a) / L)))); zones.add(new Zone("water", A, B)); pools.add(new Pool(A, B, lv, (int) Math.ceil((B - A) / 9) + 1, false)); area.add(new double[] {A, B}); row(A + 120, 4, 62); }
      else if (k == 'b') { double ya = h[a], yb = h[b], pw = (B - A) / 9; for (int j = 0; j < 9; j++) { Ob o = ob("plank", A + pw * (j + .5), U.mix(ya, yb, (j + .5) / 9) - 5); o.w = pw; o.i = j; o.an = Math.atan((yb - ya) / (B - A)); } for (int j = a + 1; j < b; j++) h[j] = Math.min(ya, yb) - 230 + 4 * U.hash(j, 42); pits.add(new Pit(A, B, Math.min(ya, yb))); for (int j = 0; j < 4; j++) star(A + 90 + j * 50, Math.max(ya, yb) + 50); area.add(new double[] {A, B}); }
      else if (k == 'l') { ob("log", x, 0).r = 13; area.add(new double[] {x - 40, x + 40}); }
      else if (k == 'r') { for (int j = 0; j < 4; j++) { Ob o = ob("rock", x - 48 + j * 32, 0); o.r = 9 + U.hash(at, j) * 6; o.s = at + j; } area.add(new double[] {x - 90, x + 90}); }
      else if (k == 'c') { piles("crate", x); area.add(new double[] {x - 60, x + 130}); }
    }
    up: for (int j = (int) Math.round(x0 / ST); j < hn - 1; j++) { for (Pit p : pits) if (j * ST > p.a - 30 && j * ST < p.b + 30) continue up; h[j + 1] = Math.min(h[j + 1], h[j] + 9); }
    java.util.Collections.sort(zones, new java.util.Comparator<Zone>() { @Override public int compare(Zone a, Zone b) { return Double.compare(a.a, b.a); } });
    for (double c = x0 + 900; c < X() - 500; c += 900) { double x = c; while (x < X() - 300 && (near(area, x) || Math.abs(hAt(x + 90) - hAt(x - 10)) > 26)) x += 20; if (x < X() - 300 && x > cps.get(cps.size() - 1) + 300) cps.add(x); }
  }
  private static boolean near(ArrayList<double[]> area, double x) { for (double[] r : area) if (x > r[0] - 330 && x < r[1] + 60) return true; return false; }
}
