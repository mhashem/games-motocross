package mudbeast;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The whole game around the ride: screens, modes, results and saving. The platform calls frame(), touch() and back(). */
public final class Game implements Engine.Api {
  /** What each platform supplies. */
  public interface Host { String load(); void save(String s); /** Offer a message to other apps. */ void share(String text); String clipboard(); /** Today as 20261226. */ int today(); void quit(); }
  private static final int PORTRAIT_NAV = 72, SIDE_NAV = 84, LH = 1090;
  private static final String[] WORDS = {"الرئيسية", "المراحل", "الكراج", "طرقات"}, TAB = {"home", "levels", "garage", "mine"}, TABI = {"home", "map", "garage", "pen"};
  private static final Object[][] NEWS = {{"sand", "رمل! خلّي سرعتك"}, {"spring", "نابض! بينطّك لفوق"}, {"boost", "دعسة سرعة!"}, {"leap", "دعسة وقفزة طويلة"}, {"wind", "هوا بوجهك! ضل عالبنزين"}, {"drum", "بكرات بتلف لورا"}, {"lift", "استنّى المصعد"}, {"hammer", "شاكوش! امرق لما يبعد"}, {"fan", "مراوح بتحملك"}, {"ice", "جليد! خفّف بنزين"}, {"tunnel", "سقف واطي! ما تنط"}, {"elevator", "مصعد لفوق"}};

  private final Host host; public final Synth synth = new Synth(); public final Save sv; public final Engine e = new Engine(this); private final Ui ui = new Ui();
  /** For tuning: draws what the physics does over the ride. Only the desktop game can turn it on, with --telemetry. */ public static boolean telemetry;
  private Bikes bikes; private View view; private G g; private double W, H, sl, st, sr, sb, dpr = 1; private boolean wide;
  /** The best distance from before this ride: store() may move the saved one on in the middle of it. */ private int best; private int bike; public String seen = "home"; private Run cur; public boolean run; private boolean over, dirtyArt = true; private double time, slow, wait, msgT, clock, sinceStart; public int falls; private int got, lives, camp; private double far, endT; private String msg = ""; private boolean wasDead;
  private final ArrayList<double[]> rec = new ArrayList<double[]>(); private double recT; private G.Img shot; private final ArrayList<String> lastP = new ArrayList<String>(); private int sheet = -1, /** The mountain trail whose card is open. */ climb = -1; private Runnable later; private boolean[] tips;

  /** One ride: which mode, which track, and whose ghost to race. */
  private static final class Run { char kind; int i; Level l; Codes.Ghost gh; boolean friend, own; String code, last; /** l level, e endless, m mountain, d daily, t drawn, u mountain trail */ Run(char kind, Level l) { this.kind = kind; this.l = l; } }

  public Game(Host host) { this.host = host; sv = new Save(host.load()); bike = (int) U.clamp(sv.get("bike"), 0, Bikes.COUNT - 1); synth.mute = sv.get("mute") == 1; }
  /** The best distance is kept at every pause too, because the phone may close the game there. */
  private void store() { if (cur != null && cur.kind == 'e' && far > sv.num("far")) sv.set("far", Math.floor(far)); sv.set("bike", bike); sv.set("mute", synth.mute ? 1 : 0); host.save(sv.toString()); }

  // ================= what the engine asks
  @Override public Bikes.Bike bike() { return bikes == null ? new Bikes(null).all[bike] : bikes.all[bike]; }
  @Override public String more(double m) { return Bot.endless(m, new Pieces.Random() { @Override public double next() { return Math.random(); } }, lastP, e); }
  @Override public double night() { if (cur == null) return 0; if (cur.kind == 'e') return U.clamp((-Math.cos(far / 750 * Math.PI) - .1) * 1.6, 0, 1); return cur.kind == 'm' ? new double[] {0, 0, 1, .9, 0, 1, 0, .8}[cur.i] : 0; }
  @Override public void star(int n) { got += n; sv.earn(n); synth.beep(n > 1 ? 620 : 750, n > 1 ? 1700 : 1350, n > 1 ? .2 : .12, false); }
  @Override public void fall(boolean soft) { falls++; if (cur.kind == 'e' && !soft && --lives <= 0) endT = .8; if (cur.kind == 'u') { missN = e.cpI == missAt ? missN + 1 : 1; missAt = e.cpI; if (missN >= 3 && !cur.l.can(bike)) offer = true; } }
  /** Tries that failed at the same flag. After three on a bike that cannot get up a mountain trail, the ones that can are offered. */ private int missAt = -1, missN; private boolean offer;
  @Override public void say(String s) { msg = s; msgT = 1.3; }
  @Override public void crash() { synth.beep(220, 50, .4, true); synth.thump(.35, 900, .45); }
  @Override public void boost(boolean up) { synth.beep(up ? 240 : 180, up ? 920 : 640, up ? .28 : .35, !up); }

  // ================= platform side
  /** A new drawing surface: at the start, and again if the phone took the graphics away. */
  public void surface(G g) { this.g = ui.g = g; View.lost(); bikes = new Bikes(g); for (int i = 0; i < Bikes.COUNT; i++) if (paint(i) > 0) bikes.repaint(i, paint(i)); mini = new G.Img[Bikes.COUNT]; view = new View(g, bikes, e); drawn = false; fresh = true; shot = null; if (e.lvl != null) { view.reset(); } else dirtyArt = true; }
  private int paint(int k) { return k == Bikes.QUAD ? 0 : (int) U.clamp(sv.get("paint." + k), 0, Bikes.PAINT.length - 1); }
  /** Which control each finger holds: finger id, control. */
  private final java.util.LinkedHashMap<Integer, Integer> fingers = new java.util.LinkedHashMap<Integer, Integer>(); private int menuFinger = -1;
  /** The control at a place, or the nearest one within reach; -1 if none. */
  private int padAt(double x, double y, double reach) { int best = -1; double d = reach; for (int i = 0; i < 4; i++) { double[] p = pad(i); double q = Math.hypot(Math.max(Math.max(p[0] - x, 0), x - p[0] - p[2]), Math.max(Math.max(p[1] - y, 0), y - p[1] - p[3])); if (q < d) { d = q; best = i; } } return best; }
  /** phase: 0 down, 1 move, 2 up. Places are in screen units. A finger may slide from one control to the next. */
  public void touch(int id, int phase, double x, double y) {
    if (seen.equals("game") && run) {
      if (phase == 0 && on4(x, y, 7)) { flip4(); return; }
      if (phase == 0) { int i = padAt(x, y, 30); if (i >= 0) { fingers.put(id, i); pressPad(i); return; } }
      else if (fingers.containsKey(id)) { if (phase == 2) fingers.remove(id); else { int i = padAt(x, y, 1); if (i >= 0) fingers.put(id, i); } keys(); return; }
    } else fingers.remove(id);
    if (phase == 0) { if (!drawn || menuFinger >= 0 && menuFinger != id) return; // on the title there is nothing to tap yet
      menuFinger = id; ui.down(x, y); } else if (id == menuFinger) { if (phase == 1) ui.drag(x, y); else { ui.up(); menuFinger = -1; } }
  }
  /** The phone took the touch away (a call, a swipe from the edge): nothing was tapped. */
  public void cancel(int id) { fingers.remove(id); if (id == menuFinger) { menuFinger = -1; ui.held = false; } keys(); }
  private void pressPad(int i) { if (i == 0 && wasDead && slow <= 0 && endT <= 0 && e.dead > 0) e.back(); if (tips != null) { tips[i] = false; if (i == 0) { sv.set("tip", 1); store(); } } keys(); }
  // ---- the 4x4 button: only for the machine that has it
  /** Place and size of the 4x4 button. It stands over the two lean buttons, further away than their reach (30), so neither is hit for the other. */
  double[] pad4() { double[] l = pad(2), r = pad(3); double w = W < 350 ? 74 : W < 420 ? 82 : 86, h = W < 350 ? 52 : W < 420 ? 54 : 58; return new double[] {(l[0] + r[0] + r[2] - w) / 2, l[1] - 38 - h, w, h}; }
  boolean has4() { return bikes != null && bikes.all[bike].ph.four; }
  private boolean on4(double x, double y, double more) { if (!has4()) return false; double[] p = pad4(); return x > p[0] - more && x < p[0] + p[2] + more && y > p[1] - more && y < p[1] + p[3] + more; }
  /** The other way: two driven wheels or four. It answers to the first touch, so it works with the gas held by another finger; the choice is kept for the next ride. */
  public void flip4() { if (!run || !has4()) return; boolean on = !e.want4; e.want4 = on; need4 = 0; sv.set("four", on ? 1 : 0); store(); synth.thump(.07, 520, .5); synth.beep(on ? 280 : 420, on ? 420 : 280, .1, true); }
  /** Seconds that the machine has been held up in two-wheel drive with the gas on: the button then asks. */ private double need4;
  private void button4(double real) {
    double[] p = pad4(); boolean on = e.want4, in = on && e.in4 > .98; need4 = !on && e.key.gas && Math.abs(e.speed()) < 1.2 && e.onGround() && e.dead <= 0 ? need4 + real : 0; double x = p[0], y = p[1], w = p[2], h = p[3], cy = y + h / 2, k = h / 58;
    if (need4 > .7) { double q = 3 + 2.5 * Math.sin(clock * 9); g.ink(U.alpha(Ui.FIRE, .55)); g.round(x - q, y - q, w + q * 2, h + q * 2, 23); }
    g.ink(on ? Ui.RUST : U.c("#d0b287")); g.round(x, y + 5, w, h, 20 * k); g.ink(on ? Ui.FIRE : Ui.SAND); g.round(x, y, w, h, 20 * k); double tw = g.measure("4x4", 19 * k, G.BODY), x0 = x + (w - 32 * k - 5 - tw) / 2, a = in ? 1 : on ? .6 : .28;
    g.save(); g.translate(x0, cy - 22 * k); g.scale(k, k); axle(8, a); axle(36, 1); g.ink(Ui.INK); g.rect(14.5, 22, 3, 14); g.round(12, 18, 8, 8, 2); g.ink(U.alpha(Ui.INK, a)); g.rect(14.5, 8, 3, 10); g.restore();
    ui.text("4x4", x0 + 32 * k + 5, cy + 1, 19 * k, G.BODY, -1, U.alpha(Ui.INK, on ? 1 : .5)); double lx = x + w - 3, ly = y + 3; if (in) { g.ink(U.alpha(U.c("#35d07f"), .45)); g.disc(lx, ly, 11); } g.ink(Ui.SAND); g.disc(lx, ly, 7.5); g.ink(in ? "#35d07f" : "#8b7a63"); g.disc(lx, ly, 4.5);
  }
  private void axle(double y, double a) { g.ink(U.alpha(Ui.INK, a)); g.rect(8, y - 1.5, 16, 3); g.round(1, y - 7, 7, 14, 2.5); g.round(24, y - 7, 7, 14, 2.5); g.disc(16, y, 3.6); }

  private final boolean[] typed = new boolean[4];
  /** A keyboard, for computers: 0 gas, 1 brake, 2 lean back, 3 lean forward. */
  public void key(int i, boolean down) { typed[i] = down && run; if (typed[i]) pressPad(i); else keys(); }
  /** The key R: the same ride from the start. */
  public void restart() { if (run && later == null) again(); }
  /** The wheel of a mouse, or two fingers on a trackpad: moves the lists. Steps of the wheel, down is positive. */
  public void wheel(double steps) { if (sheet >= 0 || climb >= 0) return; if (seen.equals("levels")) { scroll += steps * 60; speed = 0; } else if (seen.equals("trails")) { trailY += steps * 60; trailV = 0; } }
  private boolean holds(int i) { return typed[i] || run && fingers.containsValue(i); }
  private void keys() { e.key.gas = holds(0); e.key.brake = holds(1); e.key.back = holds(2); e.key.fwd = holds(3); }
  private void letGo() { fingers.clear(); for (int i = 0; i < 4; i++) typed[i] = false; e.key.clear(); }
  /** The phone's back button. */
  public void back() { if (loading > 0 || !drawn || later != null) return; // the ride is just starting, or the result is about to show
    if (sheet >= 0 || climb >= 0) sheet = climb = -1; else if (run) pause(); else if (seen.equals("stop")) resume(); else if (seen.equals("end")) leave(); else if (seen.equals("draw") || seen.equals("code") || seen.equals("trails")) show("mine"); else if (!seen.equals("home")) show("home"); else { store(); host.quit(); } }
  /** The game went to the background. */
  public void hidden() { letGo(); away = true; if (run) pause(); synth.hush(); store(); }
  private boolean away;
  /** Back in front. */
  public void shown() { away = false; }

  private void show(String s) { seen = s; sheet = climb = -1; if (!s.equals("game")) { run = false; letGo(); msg = ""; } if (s.equals("levels")) goTo = sv.next(); }

  // ================= rides
  public Level level(int i) { Level l = Data.LEVELS[i].copy(); l.n = (i + 1) + ". " + l.n; return l; }
  public void start(int i) { Run r = new Run('l', level(i)); r.i = i; r.gh = ghost(sv.str("ghost." + i)); play(r); }
  private static Codes.Ghost ghost(String s) { try { return s.isEmpty() ? null : Codes.ghost(s); } catch (RuntimeException e) { return null; } }
  public void endless() { store(); lastP.clear(); Level l = new Level(); l.n = "بلا نهاية"; l.w = (int) (Math.random() * 8); l.help = 1; l.endless = true; l.seed = Math.floor(Math.random() * 9999); play(new Run('e', l)); }
  public void mountain() { if (sv.get("mt.part") >= Pieces.PARTS) for (String k : new String[] {"mt.part", "mt.camp", "mt.falls", "mt.time"}) sv.set(k, 0); Run r = new Run('m', Pieces.mountain(sv.get("mt.part"))); r.i = sv.get("mt.part"); play(r); }
  /** A mountain trail, from 0. */
  public void trail(int i) { Run r = new Run('u', Data.TRAILS[i].copy()); r.i = i; r.gh = ghost(sv.str("hi.ghost." + i)); play(r); }
  /** The list of mountain trails with the card of one of them open. */
  public void trails(int i) { show("trails"); climb = i; trailTo = i; }
  private void daily() { int d = host.today(); Run r = new Run('d', Pieces.daily(d)); r.i = d; if (sv.get("day.date") == d) r.gh = ghost(sv.str("day.ghost")); play(r); }
  private int loading;
  private final Slice slice = new Slice(); private boolean drawn, fresh;
  /** Seconds a frame may go on making pictures before it lets the phone have its say; then the title is shown, and the next frame goes on. Without it everything is made at once. */ public void slice(double most) { slice.most = most; }
  /** The phone waits for the drawing thread, or no longer: while it does, a frame ends after the piece of a picture at hand. From any thread. */ public void hurry(boolean on) { slice.asked = on; }
  /** Nothing is being made or loaded: what is asked now happens at once. */
  public boolean ready() { return drawn && loading == 0; }
  private void play(Run r) { later = null; cur = r; loading = 2; show("game"); }
  private void begin() {
    Run r = cur; if (dirtyArt) dirtyArt = false; e.want4 = has4() && sv.get("four") == 1; e.build(r.l); view.reset(); drawn = false; time = far = endT = recT = slow = 0; falls = got = camp = 0; lives = 3; missAt = -1; missN = 0; offer = false; over = wasDead = false; best = sv.get("far"); rec.clear(); if (shot != null) { shot.free(); shot = null; } if (r.kind == 'm') { camp = sv.get("mt.camp"); e.goCp(camp); } run = true; sinceStart = 0; tips = null; letGo();
    String n = r.kind == 'l' ? news(r.i) : ""; say(r.friend ? "اسبق " + trim(r.gh.t) + " ثانية!" : r.kind == 'e' ? "لوين بتوصل؟" : r.kind == 'm' ? "مخيم " + (r.i * Pieces.CAMPS + camp) : n.isEmpty() ? r.l.n : n); if (!n.isEmpty()) msgT = 2.4; if (r.kind == 'l' && sv.get("tip") == 0) tips = new boolean[] {true, true, true, true};
  }
  private static final int[] FIRST = new int[NEWS.length]; static { for (int k = 0; k < NEWS.length; k++) { FIRST[k] = -1; for (int i = 0; i < 100 && FIRST[k] < 0; i++) for (String p : Data.LEVELS[i].p.split("\\|")) if (p.trim().split(" ")[0].equals(NEWS[k][0])) { FIRST[k] = i; break; } } }
  /** What is new in a level, if anything. */
  static String news(int i) { for (int k = 0; k < NEWS.length; k++) if (FIRST[k] == i) return (String) NEWS[k][1]; return Data.LEVELS[i].chase > 0 ? "في شي وراك! ما توقف" : ""; }
  private void pause() { if (!run || endT > 0) return; show("stop"); synth.hush(); store(); }
  private void resume() { show("game"); run = true; }
  private void leave() { if (cur == null) { show("home"); return; } store(); if (cur.kind == 'l') { show("levels"); goTo = cur.i; } else if (cur.kind == 'u') trails(cur.i); else if (cur.own) show("draw"); else show(cur.kind == 'd' || cur.kind == 't' ? "mine" : "home"); }
  private void again() { if (cur.kind == 'l' && !cur.friend) start(cur.i); else if (cur.kind == 'u' && !cur.friend) trail(cur.i); else if (cur.kind == 'e') endless(); else if (cur.kind == 'm') mountain(); else play(cur); }
  static String fmt(double t) { return t >= 60 ? (int) (t / 60) + ":" + (t % 60 < 10 ? "0" : "") + (int) (t % 60) : trim(t) + " ث"; }
  private static String trim(double t) { long q = Math.round(t * 10); return q / 10 + "." + q % 10; }

  // ---- the end of a ride
  private String eTitle, eBig, eNote, eGo; private String[] eRows; private int eStars; private Runnable eNext; private boolean eSend;
  private void ending(String title, String big, String note, int stars, String go, Runnable next, boolean send, double delay, String... rows) { over = true; run = false; letGo(); store(); eTitle = title; eBig = big; eNote = note; eStars = stars; eGo = go; eNext = next; eSend = send; eRows = rows; wait = delay; later = new Runnable() { @Override public void run() { show("end"); clockEnd = 0; } }; }
  private double clockEnd;
  private void snap() { if (shot == null && g != null) shot = view.photo(400, 250, Math.min(2.4, Math.max(1, dpr))); }
  @Override public void finish() {
    snapNow = true; double t = Math.round(time * 10) / 10.0; double[] tune = {520, 660, 790, 1050}; for (int i = 0; i < 4; i++) synth.later(tune[i], i * .13); String f = falls > 0 ? "عدد الوقعات: " + falls : "ولا وقعة!", go = "عيدها", title = "وصلت!"; String[] rows = {f}; Runnable next = null; int stars = -1; final Run r = cur;
    if (r.kind == 'm') { int p = r.i + 1; sv.set("mt.part", p); sv.set("mt.camp", 0); sv.set("mt.falls", sv.get("mt.falls") + falls); sv.set("mt.time", sv.num("mt.time") + time); got += 100; sv.earn(100); final boolean top = p >= Pieces.PARTS; ending(top ? "وصلت للقمة!" : "خلّصت قسم!", top ? "وحش حقيقي" : p + " من " + Pieces.PARTS + " أقسام", bikes.all[bike].n, -1, top ? "الرئيسية" : "كمّل طلوع", new Runnable() { @Override public void run() { if (top) show("home"); else mountain(); } }, false, .8, "وقتك عالجبل " + fmt(sv.num("mt.time")), "عدد الوقعات: " + sv.get("mt.falls")); return; }
    r.last = Codes.ghost(bike, t, rec);
    if (r.kind == 'l') { final int i = r.i; Level l = Data.LEVELS[i]; double was = sv.best(i); boolean first = sv.stars(i) == 0, better = sv.finish(i, t, falls); if (better) sv.set("ghost." + i, r.last);
      if (!r.friend) { stars = 1 | (t <= l.t ? 2 : 0) | (falls == 0 ? 4 : 0); if (stars == 7) title = "مثالي!"; if (l.boss) { title = i == 99 ? "كسّرت اللعبة كلها!" : "خلّصت " + Data.WORLDS[l.w].n + "!"; if (first) { got += 50; sv.earn(50); } } rows = new String[] {better && was > 0 ? "رقم جديد! كان " + fmt(was) : t <= l.t ? "لحقت الوقت!" : "الهدف " + l.t + " ثانية", f};
        if (i < 99 && sv.open(i + 1)) { go = "اللي بعدها"; next = new Runnable() { @Override public void run() { start(i + 1); } }; } else if (i < 99) rows = new String[] {rows[0], f, "العالم الجاي بدو " + Save.need(i + 1) + " نجمة، ومعك " + sv.total()}; } }
    else if (r.kind == 'u') { final int i = r.i; double was = sv.summit(i); title = i == Data.TRAILS.length - 1 ? "وصلت لسقف الدني!" : "وصلت عالقمة!"; if (was == 0) { got += r.l.pay; sv.earn(r.l.pay); } boolean better = was > 0 && t < was; if (was == 0 || better) { sv.set("hi.time." + i, t); sv.set("hi.bike." + i, bike); sv.set("hi.ghost." + i, r.last); }
      rows = new String[] {better ? "رقم جديد! كان " + fmt(was) : "طلعت " + shape(i).high + " م", f}; if (i < Data.TRAILS.length - 1) { go = "اللي بعدها"; next = new Runnable() { @Override public void run() { trails(i + 1); } }; } }
    else if (r.kind == 'd' && r.i == host.today()) /* a friend's track of another day is no result of today */ { double was = sv.get("day.date") == r.i ? sv.num("day.time") : 0; if (was == 0 || t < was) { sv.set("day.date", r.i); sv.set("day.time", t); sv.set("day.ghost", r.last); if (was > 0) rows = new String[] {"رقم جديد! كان " + fmt(was), f}; } }
    else if (r.own && !r.friend) { proof.put(r.code, r.last); rows = new String[] {"الطريق بينلعب. فيك تبعته هلق!", f}; }
    if (r.friend) { title = t < r.gh.t ? "سبقت رفيقك!" : "رفيقك أسرع!"; rows = new String[] {"وقته " + fmt(r.gh.t), f}; }
    ending(title, fmt(t), r.l.n, stars, go, next, true, .8, rows);
  }
  private boolean snapNow;
  private void gameOver() { int m = (int) far, was = best; boolean b = m > was; ending(b && was > 0 ? "رقم جديد!" : "خلصت الخوذات!", m + " م", bikes.all[bike].n, -1, "عيدها", null, false, 0, b ? was > 0 ? "كان رقمك " + was + " م" : "أول رقم إلك!" : "رقمك " + was + " م، ناقصك " + (was - m + 1) + " م"); }
  private final java.util.HashMap<String, String> proof = new java.util.HashMap<String, String>();
  private String message(Run r) { String h = r.kind == 'l' ? "M" + Codes.e(r.i, 2) : r.kind == 'u' ? "P" + Codes.e(r.i, 2) : r.kind == 'd' ? "D" + Codes.e(r.i, 5) : "T" + r.code + "."; return "وحش الوحل: فيك تسبق وقتي؟\nWW1:" + h + "~" + r.last + ":"; }
  private String codeNote = "";
  /** Opens a message a friend sent. False if there is no whole code in it. */
  public boolean open(String text) {
    try { Matcher m = Pattern.compile("WW1:([^:]+):").matcher(text == null ? "" : text.replaceAll("\\s+(?=[A-Za-z0-9_~.-]*:)", "")); if (!m.find()) return false; String[] q = m.group(1).split("~"); String a = q[0]; Codes.Ghost gh = q.length > 1 ? Codes.ghost(q[1]) : null; Run r; String b = a.substring(1);
      switch (a.charAt(0)) { case 'M': case 'L': { int i = a.charAt(0) == 'M' ? (int) Codes.d(b) : Codes.OLD[(int) Codes.d(b)]; r = new Run('l', level(i)); r.i = i; break; } case 'P': { int i = (int) Codes.d(b); r = new Run('u', Data.TRAILS[i].copy()); r.i = i; break; } case 'D': { int d = (int) Codes.d(b); r = new Run('d', Pieces.daily(d)); r.i = d; break; } case 'T': { String c = b.replace(".", ""); r = new Run('t', Codes.level(Codes.decode(c))); r.code = c; break; } default: return false; }
      r.gh = gh; r.friend = gh != null; play(r); return true; } catch (RuntimeException e) { return false; }
  }

  // ================= one frame
  /** w x h screen units; insets keep clear of notches; dpr is dots per unit. */
  public void frame(G g, double w, double h, double left, double top, double right, double bottom, double dt, double dpr) {
    this.g = ui.g = g; W = w; H = h; sl = left; st = top; sr = right; sb = bottom; this.dpr = dpr; wide = h < 480 && w > h; dt = Math.min(.05, dt); double real = dt; clock += dt;
    slice.begin(); if (loading > 0) { splash(); if (--loading == 0) { begin(); if (away) pause(); } ui.endFrame(); return; }
    if (fresh) { fresh = false; if (slice.over() || slice.most < 5) { splash(); ui.endFrame(); return; } } // getting the graphics chip ready was enough for one frame
    if (e.lvl == null) { cur = null; e.build(level(sv.next())); view.reset(); if (slice.over()) { splash(); ui.endFrame(); return; } }
    if (!drawn) { view.bike = bike; if (!view.ready(w, h, zoom(), dpr, slice) || !bikes.ready(bike, slice)) { splash(); ui.endFrame(); return; } drawn = true; }
    if (run) dt = ride(dt, real); if (msgT > 0 && (msgT -= real) <= 0) msg = "";
    if (later != null && (wait -= real) <= 0) { Runnable r = later; later = null; r.run(); }
    boolean over3d = seen.equals("home") || seen.equals("game") || seen.equals("stop") || seen.equals("end");
    if (over3d) { if (!seen.equals("stop") && !seen.equals("end")) e.update(dt, run); // a paused or finished ride stands still
      if (run && endT > 0) { endT -= real; if (shot == null && endT < .5) snap(); if (endT <= 0) { endT = 0; gameOver(); } } if (snapNow) { snapNow = false; snap(); }
      view.bike = bike; view.hideBike = seen.equals("home"); view.mark = cur != null && cur.kind == 'e' && best > 60 ? best * 50 : -1e9; view.ghost = cur != null && cur.gh != null && (run || over) ? cur.gh.at(time) : null; if (view.ghost != null) view.ghostBike = cur.gh.bike; view.draw(g, w, h, zoom(), dpr); if (telemetry) { if (e.tele == null) e.record(600, true); TeleView.draw(g, e.tele, w, h); } }
    else { g.ink(Ui.SAND); g.rect(0, 0, w, h); }
    synth.motor(e.motor, e.pop(), run); synth.ride(e.ears, run);
    ui.blocked = sheet >= 0 || climb >= 0; boolean tab = seen.equals("trails"); for (String t : TAB) tab |= t.equals(seen);
    switch (seen) { case "home": home(); break; case "levels": levels(); break; case "garage": garage(); break; case "mine": mine(); break; case "trails": trails(); break; case "draw": board(); break; case "code": code(); break; case "game": hud(real); break; case "stop": stop(); break; default: end(real); }
    if (tab) nav(); ui.blocked = false; if (sheet >= 0) card(); if (climb >= 0) climbCard();
    if (!msg.isEmpty() && (seen.equals("game") || !over3d)) { double s = wide ? 36 : 44, y = H * .24, tw = g.measure(msg, s, G.HEAD); if (tw > W - 32) s *= (W - 32) / tw; ui.text(msg, W / 2, y + 2, s, G.HEAD, 0, U.alpha(Ui.INK, .9)); for (int i = 0; i < 8; i++) ui.text(msg, W / 2 + Math.cos(i * .785) * 2.2, y + Math.sin(i * .785) * 2.2, s, G.HEAD, 0, U.alpha(Ui.INK, .55)); ui.text(msg, W / 2, y, s, G.HEAD, 0, Ui.SAND); }
    ui.endFrame();
  }
  private double zoom() { return U.clamp(Math.min(W / 800, H / 520), .62, 1.25); }
  private double ride(double dt, double real) {
    boolean dead = e.dead > 0; if (dead && !wasDead) slow = .42; wasDead = dead; if (slow > 0) { slow -= dt; dt *= .25; } time += dt; sinceStart += real; while (recT <= time && rec.size() < 900) { rec.add(new double[] {e.x(), e.y(), e.angle()}); recT += .2; }
    if (cur.kind == 'e') { double m = e.x() / 50 - 4; if (m > far) { if ((int) (m / 1000) > (int) (far / 1000) && lives < 3) { lives++; say("خوذة زيادة!"); } else if (best > 60 && far <= best && m > best) say("كسرت رقمك!"); far = m; } }
    if (cur.kind == 'm' && e.cpI > camp) { camp = e.cpI; sv.set("mt.camp", camp); sv.set("mt.time", sv.num("mt.time") + time); sv.set("mt.falls", sv.get("mt.falls") + falls); time = 0; falls = 0; store(); say("مخيم " + (cur.i * Pieces.CAMPS + camp) + "، انحفظ!"); synth.beep(660, 990, .25, false); }
    return dt;
  }
  private void splash() { g.ink(Ui.INK); g.rect(0, 0, W, H); g.ink(Ui.FIRE); g.width(11); g.dash(9, 8); g.begin(); g.circle(W / 2, H / 2 - 50, 27); g.stroke(); g.dash(); ui.text("وحش الوحل", W / 2, H / 2 + 26, 52, G.HEAD, 0, Ui.SAND); }

  // ---- riding
  /** Place and size of a control: gas, brake, back, forward. */
  double[] pad(int i) { double s = W < 350 ? 62 : W < 420 ? 74 : 86, b = W < 350 ? 84 : W < 420 ? 94 : 112, m = W < 420 ? 10 : 16, y = H - sb - 26, gap = W < 420 ? 10 : 16; if (i == 0) return new double[] {W - sr - m - b, y - b, b, b}; if (i == 1) return new double[] {W - sr - m - b - gap - s, y - s, s, s}; return new double[] {sl + m + (i - 2) * (s + gap), y - s, s, s}; }
  private void hud(double real) {
    double y = st + 10, x0 = sl + 12, x1 = W - sr - 12; if (ui.icon("pause", x0 + 23, y + 23, 23, Ui.SAND)) { pause(); return; } if (ui.icon(synth.mute ? "mute" : "sound", x1 - 23, y + 23, 23, Ui.SAND)) { synth.mute = !synth.mute; store(); }
    double a = x0 + 56, b = x1 - 56; if (b - a > 460) { double m = (a + b) / 2; a = m - 230; b = m + 230; } ui.box(a, y, b - a, 46, 23, Ui.SAND, Ui.LIP, 3); double my = y + 23; char k = cur.kind; String t = k == 'e' ? (int) far + " م" : k == 'm' ? "مخيم " + (cur.i * Pieces.CAMPS + camp) : trim(time); ui.text(t, a + 16, my, 18, G.BODY, -1, Ui.INK); double p = a + 28 + Math.max(k == 'm' ? 70 : 42, g.measure(t, 18, G.BODY)), q = b - 16;
    if (W >= 350) { double d = e.mud(); g.ink(U.alpha(Ui.INK, .14)); g.save(); g.translate(q - 18, my - 13); drop(g, 1); g.fill(); if (d > .02) { g.save(); g.window(q - 20, my + 12 - 25 * d, 22, 26 * d); drop(g, 1); g.ink("#6b4122"); g.fill(); g.endWindow(); g.restore(); } g.restore(); q -= 30; }
    if (k == 'u') { String m = Math.max(0, Math.round(e.y() / 50)) + " م"; double hw = g.measure(m, 15, G.BODY); ui.draw("high", p, my, 15, Ui.INK); ui.text(m, p + 12, my, 15, G.BODY, -1, Ui.INK); p += 24 + Math.max(34, hw); if (e.cpI > missAt) offer = false; if (offer) offers(y + 58); }
    String cs = "" + got; double cw = g.measure(cs, 17, G.BODY); ui.text(cs, q, my, 17, G.BODY, 1, Ui.INK); ui.coin(q - cw - 15, my, 10); q -= cw + 34;
    if (k == 'e') { p = a + 22 + g.measure(t, 18, G.BODY); q += 6; double each = Math.min(30, (q - p) / 3); for (int i = 0; i < 3; i++) ui.helmet((p + q) / 2 + (i - 1.5) * each, my - each * .4, each * .87, i < lives); } else if (q - p > (k == 'u' ? 24 : 20)) { double f = U.clamp(e.progress(), 0, 1); g.ink(Ui.DUNE); g.round(p, my - 4, q - p, 8, 4); g.ink(Ui.FIRE); g.round(p, my - 4, Math.max(8, (q - p) * f), 8, 4); g.ink(Ui.SAND); g.disc(p + (q - p) * f, my, 10); g.ink(Ui.FIRE); g.disc(p + (q - p) * f, my, 7); }
    if (has4()) button4(real); String[] names = {"بنزين", "فرام ورجوع", "ميّل لورا", "ميّل لقدّام"}; if (sinceStart > 9) tips = null;
    for (int i = 0; i < 4; i++) { double[] r = pad(i); boolean on = i == 0 ? e.key.gas : i == 1 ? e.key.brake : i == 2 ? e.key.back : e.key.fwd; double d = on ? 5 : 0, cx = r[0] + r[2] / 2, cy = r[1] + r[3] / 2 + d, rr = r[2] * .33; g.ink(i == 0 ? Ui.RUST : U.c("#d0b287")); g.round(r[0], r[1] + 7, r[2], r[3], rr); g.ink(i == 0 ? U.c(on ? "#ff9447" : "#ff7a1a") : on ? Ui.WHITE : Ui.SAND); g.round(r[0], r[1] + d, r[2], r[3], rr); if (i < 2) ui.draw(i == 0 ? "gas" : "brake", cx, cy, r[2] * .54, Ui.INK); else ui.lean(cx, cy, r[2] * .72, i == 2, has4());
      if (tips != null && tips[i]) { double up = i == 0 || i == 2 && !has4() || i == 1 && W < 420 ? 48 : 12, /* on the quad the 4x4 button is over the lean buttons */ tw = g.measure(names[i], 14, G.BODY) + 20, tx = U.clamp(cx - tw / 2, 6, W - tw - 6), ty = r[1] - up - 30; g.ink(Ui.SAND); g.round(tx, ty, tw, 30, 11); g.begin(); g.move(cx - 7, ty + 29); g.line(cx + 7, ty + 29); g.line(cx, ty + 37); g.close(); g.fill(); ui.text(names[i], tx + tw / 2, ty + 15, 14, G.BODY, 0, Ui.INK); } }
  }
  private static void drop(G g, double s) { g.svg("M9 1C13 8 17 12 17 17C17 21.4 13.4 25 9 25C4.600 25 1 21.4 1 17C1 12 5 8 9 1Z"); }
  private void stop() {
    shade(.65); double[] b = panel(400, wide ? 250 : 380); double x = b[0], y = b[1], w = b[2]; ui.text("وقفة", W / 2, y + 40, 38, G.HEAD, 0, Ui.INK); ui.fit(cur.l.n + (cur.l.t > 0 ? " · الهدف " + cur.l.t + " ثانية" : cur.kind == 'm' ? " · تقدّمك محفوظ" : ""), W / 2, y + 74, 15, G.BODY, 0, Ui.SOFT, w - 40); y += 96; ArrayList<String> n = new ArrayList<String>(); n.add("كمّل"); if (cur.kind != 'e') n.add("من آخر علم"); if (cur.kind != 'm') n.add("من الأول"); n.add("اطلع"); int hit = -1; double bh = wide ? 50 : 56, step = bh + 13;
    for (int i = 0; i < n.size(); i++) { boolean two = wide; double bw = two ? (w - 52) / 2 : w - 40, bx = two ? x + 20 + (1 - i % 2) * (bw + 12) : x + 20, by = y + (two ? i / 2 : i) * step; if (ui.button(n.get(i), null, bx, by, bw, bh, i == 0)) hit = i; }
    if (hit < 0) return; String c = n.get(hit); if (hit == 0) resume(); else if (c.equals("من آخر علم")) { falls++; e.back(); resume(); } else if (c.equals("من الأول")) again(); else leave();
  }
  private void shade(double a) { g.ink(U.alpha(Ui.INK, a)); g.rect(0, 0, W, H); }
  private double[] panel(double w, double h) { w = Math.min(wide ? 560 : w, W - 32); double x = (W - w) / 2, y = Math.max(st + 8, (H - h) / 2); g.ink(Ui.SAND); g.round(x, y, w, h, 28); return new double[] {x, y, w, h}; }

  private void end(double dt) {
    clockEnd += dt; shade(.8); double pop = U.clamp(clockEnd / .35, 0, 1), cx = W / 2, pw, y; boolean small = !wide && H < 720; double colW, colX;
    if (wide) { pw = Math.max(120, Math.min(Math.min(W * .42, (H - st - sb - 80) * 1.55), W - sl - sr - 62 - 330)); colW = Math.min(W - sl - sr - 62 - pw, 380); double tot = pw + 30 + colW, x0 = (W - tot) / 2; cx = x0 + tot - pw / 2 - 6; colX = x0; polaroid(cx, H / 2, pw, pop); cx = colX + colW / 2; y = Math.max(st + 16, H / 2 - 150); ui.fit(eTitle, cx, y + 20, 36, G.HEAD, 0, Ui.SAND, colW); y += 48; }
    else { double rest = 68 + 74 + (eStars >= 0 ? small ? 58 : 70 : 0) + eRows.length * (small ? 23 : 26) + 40 + (small ? 54 : 64) * 2 + 16 + 10; /* the picture gets smaller until everything has room */ pw = Math.max(120, Math.min(Math.min(small ? 280 : 380, W - 44), (H - st - sb - 16 - rest) / .625)); colW = Math.min(W - 32, 440); colX = (W - colW) / 2; double need = rest + pw * .625; y = Math.max(st + 6, (H - sb + st - need) / 2); ui.fit(eTitle, cx, y + 26, small ? 36 : 46, G.HEAD, 0, Ui.SAND, W - 40); y += 68; polaroid(cx, y + (pw * .625 + 58) / 2, pw, pop); y += pw * .625 + 74; }
    if (eStars >= 0) { double r = wide || small ? 22 : 28; for (int i = 0; i < 3; i++) { double k = U.clamp((clockEnd - .3 - i * .18) / .2, 0, 1), big = (eStars >> i & 1) == 1 ? 1 + .5 * Math.sin(k * Math.PI) : 1; ui.star(cx + (i - 1) * r * 2.5, y + r - (i == 1 ? 6 : 0), r * big, (eStars >> i & 1) == 1 && k > 0, U.alpha(Ui.SAND, .25)); } y += r * 2 + 14; }
    for (String s : eRows) { ui.fit(s, cx, y + 10, small || wide ? 15 : 17, G.BODY, 0, Ui.SAND, colW); y += small || wide ? 23 : 26; } String c = "+" + got; double cw = g.measure(c, 22, G.BODY); ui.text(c, cx - 14, y + 16, 22, G.BODY, 0, Ui.SAND); ui.coin(cx + cw / 2 + 4, y + 16, 13); y += 40;
    double bh = wide || small ? 54 : 64; ArrayList<String> sq = new ArrayList<String>(); if (eNext != null) sq.add("again"); if (eSend) sq.add("send"); sq.add("map"); double sw = sq.size() * (bh + 12) - 12; int hit = -1;
    if (wide) { double room = colW - sw - 12; if (ui.button(eGo, "play", colX + sw + 12, y, room, bh, true)) hit = 9; } else { if (ui.button(eGo, "play", colX, y, colW, bh, true)) hit = 9; y += bh + 16; }
    double sx = wide ? colX : cx - sw / 2; for (int i = 0; i < sq.size(); i++) { double x = sx + i * (bh + 12), d = ui.box(x, y, bh, bh, 20, Ui.SAND, U.c("#d0b287"), 5); ui.draw(sq.get(i), x + bh / 2, y + bh / 2 + d, 32, Ui.INK); if (ui.tap(x, y, bh, bh)) hit = i; }
    if (hit < 0) return; if (hit == 9) { if (eNext != null) eNext.run(); else again(); } else if (sq.get(hit).equals("again")) again(); else if (sq.get(hit).equals("send")) host.share(message(cur)); else leave();
  }
  private void polaroid(double cx, double cy, double w, double pop) { double h = w * .625, k = 1 + (1 - U.ease(pop)) * .5; g.save(); g.translate(cx, cy); g.rotate(U.mix(.16, -.044, U.ease(pop))); g.scale(k, k); double H2 = h + 58; g.ink(U.alpha(0, .35)); g.round(-w / 2 - 6, -H2 / 2 + 4, w + 16, H2 + 4, 8); g.ink(Ui.WHITE); g.round(-w / 2 - 10, -H2 / 2 - 6, w + 20, H2 + 6, 6); g.ink("#8fd0f2"); g.rect(-w / 2, -H2 / 2 + 4, w, h); if (shot != null) g.image(shot, -w / 2, -H2 / 2 + 4, w, h); double y = -H2 / 2 + h + 30; ui.text(eBig, w / 2 - 2, y, 28, G.HEAD, 1, Ui.INK); ui.fit(eNote, -w / 2 + 2, y + 1, 15, G.BODY, -1, Ui.INK, w - g.measure(eBig, 28, G.HEAD) - 16); g.restore(); }

  // ================= menus
  private double navL() { return sl + 16; } private double navR() { return W - sr - (wide ? SIDE_NAV + 12 : 16); } private double navB() { return H - sb - (wide ? 12 : PORTRAIT_NAV + 12); }
  private void nav() {
    double w = wide ? SIDE_NAV : W - sl - sr, x = wide ? W - sr - w : sl, y = wide ? 0 : H - sb - PORTRAIT_NAV, h = wide ? H : PORTRAIT_NAV + sb; g.ink(Ui.DUNE); if (wide) g.rect(x - 2, 0, w + sr + 2, H); else g.rect(0, y - 2, W, h + 2); g.ink(Ui.SAND); if (wide) g.rect(x, 0, w + sr, H); else g.rect(0, y, W, h);
    for (int i = 0; i < 4; i++) { double cw = wide ? w : w / 4, ch = wide ? (H - st - sb) / 4 : PORTRAIT_NAV, cx = wide ? x : x + (3 - i) * cw, cy = wide ? st + i * ch : y; boolean on = TAB[i].equals(seen) || i == 3 && seen.equals("trails"); double mx = cx + cw / 2, my = cy + ch / 2; if (on) { g.ink(Ui.FIRE); g.round(mx - 27, my - 29, 54, 32, 16); } ui.draw(TABI[i], mx, my - 13, 26, on ? Ui.INK : U.c("#7a5b3c")); ui.text(WORDS[i], mx, my + 17, 13, G.BODY, 0, on ? Ui.INK : U.c("#7a5b3c")); if (ui.tap(cx, cy, cw, ch)) { show(TAB[i]); return; } }
  }
  /** Title on the right, something in a pill on the left. Returns where the next row starts. */
  private double top(String title, int c) { ui.fit(title, navR(), st + 36, 34, G.HEAD, 1, c, navR() - navL() - 130); return st + 70; }
  /** Buttons are light over a picture and darker on the plain pages. */
  private int face() { return seen.equals("home") ? Ui.SAND : Ui.DUNE; }
  private double purse(double x) { String s = "" + sv.coins(); double w = g.measure(s, 17, G.BODY) + 52; ui.box(x, st + 13, w, 46, 23, face(), Ui.LIP, 3); ui.coin(x + 24, st + 36, 10); ui.text(s, x + 40, st + 36, 17, G.BODY, -1, Ui.INK); return x + w + 10; }
  private void hero(double x, double y, double w, double h) { double s = Math.min(w / 145, h / 106); s = Math.min(s, 4.200); g.save(); g.translate(x + w / 2 + 2 * s, y + h / 2 + 34 * s); g.scale(s, s); g.ink(U.alpha(Ui.INK, .3)); g.begin(); g.ellipse(0, 19, 62, 5, 0); g.fill(); still.noRider = true; bikes.paint(g, bike, still.at(bikes.all[bike], .3)); g.restore(); }
  private final Bikes.Pose still = new Bikes.Pose();
  private void swap(int d) { bike = (bike + d + Bikes.COUNT) % Bikes.COUNT; miniTo = true; store(); }
  // ---- small pictures of all bikes to choose from. At most one is painted each frame, and it may take a few frames
  private G.Img[] mini = new G.Img[Bikes.COUNT]; private final int[] miniPaint = new int[Bikes.COUNT]; private double miniX; private boolean miniTo = true; private final Bikes.Pose small = new Bikes.Pose();
  /** Small pictures in a row where they stand in rows: nine machines in two. */ static final int ROW = (Bikes.COUNT + 1) / 2;
  private boolean rows() { return !wide && H >= 700 && W < H; }
  int made() { return bikes.made(); }
  private double miniH() { return wide ? 50 : rows() ? 128 : 66; }
  private void needMini() { int n = Bikes.COUNT; double k = Math.min(3, Math.max(1, dpr)); for (int j = 0; j < n; j++) { int i = (bike + j) % n; /* the chosen one first: its pictures are there already */ if (mini[i] == null || miniPaint[i] != paint(i)) { if (!bikes.ready(i, slice)) break; if (mini[i] != null) mini[i].free(); mini[i] = g.make((int) (84 * k), (int) (56 * k)); miniPaint[i] = paint(i); small.noRider = small.bare = true; bikes.need(i); G p = mini[i].pen(); p.save(); p.scale(k, k); p.translate(41.5, 39.5); p.scale(.68, .68); bikes.paint(p, i, small.at(bikes.all[i], .3)); p.restore(); mini[i].done(); break; } } }
  private void minis(double x, double y, double w) {
    int n = Bikes.COUNT; boolean two = rows(); double gap = wide ? 6 : 8, cw = two ? Math.min(92, (w - gap * (ROW - 1)) / ROW) : wide ? 62 : 76, ch = wide ? 44 : 54, tot = (two ? ROW : n) * (cw + gap) - gap, lim = Math.max(0, tot - w);
    needMini();
    if (miniTo) { miniTo = false; miniX = bike * (cw + gap) - (w - cw) / 2; } if (!two && ui.from(x, y, w, ch)) miniX -= ui.dx; miniX = U.clamp(miniX, 0, lim); double x0 = x + Math.max(0, (w - tot) / 2) - (two ? 0 : miniX); int hit = -1;
    if (lim > 0) g.window(x, y - 3, w, ch + 6);
    for (int i = 0; i < n; i++) { double q = x0 + (two ? i % ROW : i) * (cw + gap), v = y + (two ? i / ROW : 0) * (ch + gap), s = Math.min((cw - 6) / 84, (ch - 6) / 56); if (q > x + w || q + cw < x) continue; boolean on = i == bike; if (on) { g.ink(Ui.FIRE); g.round(q - 3, v - 3, cw + 6, ch + 6, 18); } g.ink(on ? Ui.WHITE : seen.equals("home") ? U.alpha(Ui.SAND, .9) : Ui.DUNE); g.round(q, v, cw, ch, 15); if (mini[i] != null) g.image(mini[i], q + cw / 2 - 42 * s, v + ch / 2 - 28 * s, 84 * s, 56 * s); if (ui.tap(Math.max(x, q), v, Math.min(cw, x + w - q), ch)) hit = i; }
    if (lim > 0) g.endWindow(); if (hit >= 0 && hit != bike) swap(hit - bike);
  }
  private double swipe; private void arrows(double x, double y, double w, double h) { if (ui.icon("left", x + 24, y + h / 2, 24, Ui.SAND)) swap(-1); if (ui.icon("right", x + w - 24, y + h / 2, 24, Ui.SAND)) swap(1); if (ui.from(x, y, w, h)) swipe += ui.dx; else { if (Math.abs(swipe) > 50) swap(swipe < 0 ? 1 : -1); swipe = 0; } }
  private boolean mode(String icon, String t, String s, double x, double y, double w, double h, boolean main) { double d = ui.box(x, y, w, h, 22, main ? Ui.FIRE : face(), main ? Ui.RUST : U.c("#d0b287"), 5), is = main && !wide ? 46 : W < 420 || wide ? 30 : 38, r = x + w - 14; ui.draw(icon, r - is / 2, y + h / 2 + d, is, main ? Ui.INK : Ui.FIRE); r -= is + 10; double room = r - x - 10, a = main && !wide ? 32 : W < 420 || wide ? 21 : 24; ui.fit(t, r, y + h * .36 + d, a, G.HEAD, 1, Ui.INK, room); ui.fit(s, r, y + h * .7 + d, main && !wide ? 16 : 13, G.BODY, 1, main ? Ui.INK : Ui.SOFT, room); return ui.tap(x, y, w, h); }
  private void home() {
    g.linear(0, 0, 0, H, new int[] {U.alpha(Ui.INK, .25), U.alpha(Ui.INK, 0), U.alpha(Ui.INK, 0), U.alpha(Ui.INK, .5)}, new float[] {0, .3f, .55f, 1}); g.rect(0, 0, W, H); double x = navL(), r = navR(), w = Math.min(r - x, 640), x0 = x + (r - x - w) / 2; if (ui.icon(synth.mute ? "mute" : "sound", x + 24, st + 36, 23, Ui.SAND)) { synth.mute = !synth.mute; store(); } double px = purse(x + 58); double s = W < 350 ? 32 : 44, tw = g.measure("وحش الوحل", s, G.HEAD), room = r - px; if (tw > room) s *= room / tw; ui.text("وحش الوحل", r, st + 39, s, G.HEAD, 1, U.alpha(Ui.INK, .8)); ui.text("وحش الوحل", r, st + 36, s, G.HEAD, 1, Ui.SAND);
    int n = sv.next(), c = sv.get("mt.part") * Pieces.CAMPS + sv.get("mt.camp"), f = sv.get("far"); String a = "المرحلة " + (n + 1) + " · " + Data.LEVELS[n].n, b = f > 0 ? "رقمك " + f + " م" : "لوين بتوصل؟", d = c >= 80 ? "وصلت للقمة!" : "مخيم " + c + " من 80"; double bot = navB();
    if (wide) { double gap = 12, cw = (r - x - gap * 2) / 3.4, y = bot - 68, hh = y - st - 74 - miniH(); hero(x, st + 66, r - x, hh); arrows(x, st + 66, r - x, hh); minis(x, y - miniH(), r - x); if (mode("play", "العب", a, r - cw * 1.4, y, cw * 1.4, 62, true)) start(n); if (mode("infinity", "بلا نهاية", b, r - cw * 2.4 - gap, y, cw, 62, false)) endless(); if (mode("peak", "جبل الوحش", d, x, y, cw, 62, false)) mountain(); }
    else { double y = bot - 178, hw = (w - 12) / 2, hh = y - st - 86 - miniH(); hero(x + 30, st + 74, r - x - 60, hh); arrows(x, st + 74, r - x, hh); minis(x, y - miniH(), r - x); if (mode("play", "العب", a, x0, y, w, 84, true)) start(n); if (mode("infinity", "بلا نهاية", b, x0 + hw + 12, y + 100, hw, 74, false)) endless(); if (mode("peak", "جبل الوحش", d, x0, y + 100, hw, 74, false)) mountain(); }
  }

  // ---- the map: every world is a stretch of muddy road with ten stops
  private double scroll, speed, chipX; private int goTo = -1;
  private double stopX(int k, int j) { return .5 + .3 * Math.sin((j + k * 10) * 1.25 + .6) * (j % 3 == 2 ? .55 : 1); } private static double stopY(int j) { return 112 + j * 102; }
  private static final String[][] TREE = {{"pine", "M0 -26L3.4 -8H1.8L4 2H-4L-1.8 -8H-3.4Z"}, {"palm", "M-.4 2L.3 -17Q-3 -20 -5 -14Q-4.5 -22 0 -20Q-2 -25 1 -26Q1 -22 1 -20Q5 -22 5.5 -14Q3.5 -19 1 -17L.9 2Z"}, {"cactus", "M-1 2V-20Q0 -23 1 -20V-10H2.2V-15Q3 -17 3.6 -15V-7H1V2ZM-1 -6H-3.6V-13Q-3 -15 -2.3 -13V-9H-1Z"}, {"dead", "M-.5 2L-.3 -8L-3.5 -16L-3 -17L-.2 -11L0 -24L.5 -24L.6 -13L3.2 -20L3.8 -19L.8 -8L.9 2Z"}, {"crystal", "M-3 2L-4 -9L-2 -15L-.8 -8L.2 -24L2 -17L2.2 -8L3.6 -13L4 -8L3 2Z"}, {"spire", "M-4.5 2L-2.5 -10L-1 -15L0 -9L1.5 -21L3 -8L4.500 2Z"}};
  private double road(int k, double y) { int j = (int) Math.floor((y - 112) / 102); double y0 = j < 0 ? 0 : stopY(j), y1 = j >= 9 ? LH : stopY(j + 1), a = j < 0 ? .5 : stopX(k, j), b = j >= 9 ? .5 : stopX(k, j + 1), t = U.clamp((y - y0) / (y1 - y0), 0, 1); return U.mix(a, b, U.ease(t)); }
  private void levels() {
    double y0 = top("المراحل", Ui.INK), x = sl, w = (wide ? W - sr - SIDE_NAV : W - sr) - sl, bot = wide ? H : H - sb - PORTRAIT_NAV; String s = sv.total() + " / 300"; double pw = g.measure(s, 17, G.BODY) + 54; ui.box(navL(), st + 13, pw, 46, 23, face(), Ui.LIP, 3); ui.star(navL() + 25, st + 36, 11, true, 0); ui.text(s, navL() + 42, st + 36, 17, G.BODY, -1, Ui.INK);
    double listY = y0 + 58, listH = bot - listY, max = LH * 10 + 230 - listH; if (goTo >= 0) { scroll = goTo / 10 * LH + stopY(goTo % 10) - listH / 2; speed = 0; goTo = -1; } if (ui.from(x, listY, w, listH)) { scroll -= ui.dy; if (ui.dy != 0) speed = -ui.dy; } else { scroll += speed; speed *= .94; if (Math.abs(speed) < .1) speed = 0; } scroll = U.clamp(scroll, 0, max); int at = (int) U.clamp(Math.floor((scroll + 120) / LH), 0, 9);
    // buttons for the ten worlds
    double cx = navR() + chipX, tot = 0; for (int k = 0; k < 10; k++) { World q = Data.WORLDS[Data.TOUR[k]]; double cw = g.measure(q.n, 15, G.BODY) + 54; boolean on = k == at; g.alpha(sv.open(k * 10) ? 1 : .55); if (cx > -20 && cx - cw < W) { g.ink(on ? Ui.FIRE : Ui.DUNE); g.round(cx - cw, y0 + 4, cw, 42, 21); g.ink(Ui.WHITE); g.disc(cx - 22, y0 + 25, 11); g.ink(U.rgb(q.grass[1])); g.disc(cx - 22, y0 + 25, 9); g.ink(U.rgb(q.soil[1])); g.begin(); g.arc(cx - 22, y0 + 25, 9, 0, Math.PI); g.close(); g.fill(); ui.text(q.n, cx - 38, y0 + 25, 15, G.BODY, 1, Ui.INK); } g.alpha(1); if (ui.tap(cx - cw, y0, cw, 50)) { scroll = k * LH; speed = 0; } if (on && !ui.held) { double want = -tot - cw / 2 + (navR() - navL()) / 2; chipT = want; } cx += -cw - 8; tot -= cw + 8; }
    double lim = -tot - (navR() - navL()); if (ui.from(x, y0, w, 52)) chipX += ui.dx; else chipX += (U.clamp(tot(at), 0, Math.max(0, lim)) - chipX) * .2; chipX = U.clamp(chipX, 0, Math.max(0, lim));
    g.window(x, listY, w, listH); g.save(); g.translate(x, listY - scroll); int nx = sv.next(); for (int k = 0; k < 10; k++) if ((k + 1) * LH > scroll && k * LH < scroll + listH) world(k, w, nx, listY, listH); peak(w, listY, listH); g.restore(); g.endWindow();
  }
  private double chipT; private double tot(int at) { double t = 0; for (int k = 0; k <= at; k++) { double cw = g.measure(Data.WORLDS[Data.TOUR[k]].n, 15, G.BODY) + 62; t += k == at ? cw / 2 : cw; } return t - (navR() - navL()) / 2; }
  private void world(int k, double w, int nx, double listY, double listH) {
    World q = Data.WORLDS[Data.TOUR[k]]; double Y = k * LH, lo = scroll - Y - 40, hi = scroll + listH - Y + 60; if (q.bare) g.linear(0, Y, w * .3, Y + LH, q.sky[1], q.under); else g.linear(0, Y, w * .3, Y + LH, U.rgb(q.grass[1]), U.rgb(U.mix3(q.grass[0], q.grass[1], .45))); g.rect(0, Y, w, LH + 1); g.save(); g.translate(0, Y);
    int[] cols = {U.rgb(q.soil[0]), U.rgb(q.trail[1]), U.rgb(q.trail[0])}; double[] ws = {38, 29, 2.5}; for (int n = 0; n < 3; n++) { g.ink(cols[n]); g.width(ws[n]); g.round(false); if (n == 2) g.dash(7, 9); g.begin(); double a = n == 2 ? Math.max(0, Math.floor(lo / 16) * 16) : Math.max(-10, lo - 30); for (double y = a; y <= Math.min(LH + 10, hi); y += 8) g.line(road(k, y) * w, y); g.stroke(); g.dash(); }
    String tree = TREE[0][1]; for (String[] t : TREE) if (t[0].equals(q.tree)) tree = t[1]; int leaf = U.rgb(U.mix3(q.leaf[0], q.leaf[1], q.snow || q.tree.equals("crystal") ? .8 : .4)); U.Rnd R = new U.Rnd(k * 97 + 5); R.next(); int m = (int) ((q.dense < 1 ? 56 : 84) * w / 390); for (int i = 0; i < m; i++) { double tx = R.next(), ty = (i + R.next()) / m * (LH - 40) + 34; if (ty < lo || ty > hi + 90 || Math.abs(road(k, ty - 6) - tx) * w < 48) continue; boolean near = false; for (int j = 0; j < 10; j++) if (Math.abs(stopX(k, j) - tx) * w < 58 && Math.abs(stopY(j) - ty) < 58) near = true; if (near) continue; g.save(); g.translate(tx * w, ty); g.scale(4.2, 1.25); g.ink(U.alpha(0, .13)); g.begin(); g.ellipse(.6, 2, 3, 2.6, 0); g.fill(); g.ink(leaf); g.svg(tree); g.fill(); g.restore(); }
    boolean lf = stopX(k, 0) > .5; ui.text(q.n, lf ? 18 : w - 18, 32, 28, G.HEAD, lf ? -1 : 1, U.alpha(Ui.INK, .75)); ui.text(q.n, lf ? 18 : w - 18, 30, 28, G.HEAD, lf ? -1 : 1, Ui.WHITE);
    for (int j = 0; j < 10; j++) { int i = k * 10 + j; double x = stopX(k, j) * w, y = stopY(j); if (y < lo - 60 || y > hi + 60) continue; boolean ok = sv.open(i), now = i == nx && sv.stars(i) == 0, boss = Data.LEVELS[i].boss; double r = boss ? 41 : 35, ax = sl + x - r, ay = listY - scroll + Y + y - r; boolean in = ui.sy >= listY; double d = in && ui.pressed(ax, ay, r * 2, r * 2) ? 4 : 0; if (now) { g.ink(U.alpha(Ui.FIRE, .3)); double p = r + 6 + 4 * Math.sin(clock * 4); g.round(x - p, y - p, p * 2, p * 2, boss ? 32 : p); }
      double rr = boss ? 26 : r; g.ink(now ? Ui.RUST : U.c(ok ? "#cfae80" : "#b99e75")); g.round(x - r, y - r + 6, r * 2, r * 2, rr); g.ink(ok ? Ui.WHITE : U.c("#eadfca")); g.round(x - r, y - r + d, r * 2, r * 2, rr); g.ink(now ? Ui.FIRE : ok ? Ui.SAND : U.c("#d8c7aa")); g.round(x - r + 4, y - r + 4 + d, r * 2 - 8, r * 2 - 8, rr - 4); if (ok) ui.text("" + (i + 1), x, y + d + 1, boss ? 36 : 32, G.HEAD, 0, Ui.INK); else ui.draw("lock", x, y + d, 28, U.alpha(Ui.INK, .5));
      int b = sv.stars(i); if (b > 0) { g.ink(U.alpha(Ui.SAND, .9)); g.round(x - 32, y + r + 3, 64, 22, 11); for (int n = 0; n < 3; n++) ui.star(x + (n - 1) * 19, y + r + 14, 8.5, (b >> n & 1) == 1, U.alpha(Ui.INK, .22)); }
      if (i == nx) { double side = stopX(k, j) > .52 ? -1 : 1; g.save(); g.translate(x + side * (r + 46), y + 4); g.scale(.68, .68); still.noRider = false; bikes.paint(g, bike, still.at(bikes.all[bike], .3)); g.restore(); }
      if (in && ui.tap(ax, ay, r * 2, r * 2 + 20)) { sheet = i; } }
    g.restore();
  }
  private void peak(double w, double listY, double listH) { double Y = 10 * LH; if (Y > scroll + listH) return; g.linear(0, Y, 0, Y + 230, U.cs("#26375f", "#6f9ccf", "#cfe4f5"), new float[] {0, .7f, 1}); g.rect(0, Y, w, 230); g.save(); g.translate(w / 2, Y + 230); g.scale(1.1, 1.1); g.translate(-200, -200); g.ink("#33507f"); g.svg("M-300 200L-60 120L70 110 110 140 200 14 262 96 300 76 480 130L700 200Z"); g.fill(); g.ink("#26406b"); g.svg("M200 14L262 96 300 76 400 200H214Z"); g.fill(); g.ink(Ui.WHITE); g.svg("M200 14l-34 48 16 10 14-12 12 16 14-10 10 6z"); g.fill(); g.restore(); ui.text("جبل الوحش", w / 2, Y + 32, 34, G.HEAD, 0, Ui.WHITE); ui.text(sv.get("mt.part") * 10 + sv.get("mt.camp") + " من 80 مخيم", w / 2, Y + 64, 15, G.BODY, 0, Ui.WHITE); if (ui.sy >= listY && ui.tap(sl, listY - scroll + Y, w, 230)) mountain(); }
  private void card() {
    final int i = sheet; Level l = Data.LEVELS[i]; shade(.65); boolean ok = sv.open(i), send = ok && !sv.str("ghost." + i).isEmpty(); double h = wide ? 292 : 300 + (ok ? 72 : 0) + (send ? 72 : 0); double[] b = panel(400, h); double x = b[0], y = b[1], w = b[2]; int m = sv.stars(i); String n = !ok ? Save.need(i) > 0 && sv.stars(i - 1) > 0 ? "بدها " + Save.need(i) + " نجمة، ومعك " + sv.total() : "خلّص المرحلة اللي قبلها أول" : m > 0 ? "أحسن وقت: " + fmt(sv.best(i)) : !news(i).isEmpty() ? news(i) : l.boss ? "حارس " + Data.WORLDS[l.w].n + "! آخر مرحلة" : Data.WORLDS[l.w].n;
    ui.fit((i + 1) + ". " + l.n, W / 2, y + 42, 34, G.HEAD, 0, Ui.INK, w - 130); ui.fit(n, W / 2, y + 78, 15, G.BODY, 0, Ui.SOFT, w - 40); String[] goal = {"اوصل للنهاية", "خلّصها بأقل من " + l.t + " ثانية", "ولا وقعة"}; double gy = y + 98, gh = wide ? 34 : 50, step = wide ? 39 : 58; for (int k = 0; k < 3; k++) { double q = gy + k * step; g.ink(Ui.DUNE); g.round(x + 20, q, w - 40, gh, 14); ui.star(x + w - 44, q + gh / 2, wide ? 11 : 14, (m >> k & 1) == 1, U.alpha(Ui.INK, .2)); ui.fit(goal[k], x + w - 68, q + gh / 2, 16, G.BODY, 1, Ui.INK, w - 110); }
    double by = gy + 3 * step + 6; boolean play = false, share = false; if (ok) { if (wide) { double bw = send ? (w - 52) / 2 : w - 40; play = ui.button("العب", "play", x + w - 20 - bw, by, bw, 50, true); if (send) share = ui.button("تحدّى رفيقك", "send", x + 20, by, bw, 50, false); } else { play = ui.button("العب", "play", x + 20, by, w - 40, 58, true); if (send) share = ui.button("تحدّى رفيقك", "send", x + 20, by + 72, w - 40, 58, false); } }
    boolean shut = ui.icon("x", x + 38, y + 38, 23, Ui.DUNE) || ui.tapped && (ui.sy < y || ui.sy > y + h || ui.sx < x || ui.sx > x + w); if (play) start(i); else if (share) { Run r = new Run('l', l); r.i = i; r.last = sv.str("ghost." + i); host.share(message(r)); } else if (shut) sheet = -1;
  }

  // ---- garage
  /** Which ground the bike likes: five small pictures with one to three dots. */
  private void grounds(Phys p, double cx, double y) {
    double tw = 40, th = 25, gap = 5, x = cx - (tw * 5 + gap * 4) / 2; g.ink(U.alpha(Ui.SAND, .92)); g.round(x - 7, y - 6, tw * 5 + gap * 4 + 14, th + 20, 14);
    for (int i = 0; i < 5; i++, x += tw + gap) { g.save(); g.begin(); g.rrect(x, y, tw, th, 6); g.clip(); g.ink("#a9daf0"); g.rect(x, y, tw, th); g.translate(x, y); g.scale(tw / 32, th / 20); String[] a = Phys.LOOKS[i]; for (int k = 0; k < a.length; k += 2) { g.ink(a[k + 1]); g.svg(a[k]); g.fill(); } g.restore();
      for (int k = 0; k < 3; k++) { g.ink(k < p.likes[i] ? Ui.FIRE : U.alpha(Ui.INK, .16)); g.disc(x + tw / 2 + (k - 1) * 9, y + th + 7, 3); } }
  }
  private double paintX;
  private void garage() {
    double y = top("الكراج", Ui.INK), x = navL(), r = navR(), bot = navB(); purse(x); Bikes.Bike b = bikes.all[bike]; double foot = wide ? 134 : 222, h = bot - y - foot - 8 - miniH(); g.linear(0, y + 4, 0, y + 4 + h, U.cs("#8fd0f2", "#dff2f7", "#a8693a", "#7b4724"), new float[] {0, .7f, .702f, 1}); g.round(x, y + 4, r - x, h, 26); { double free = wide ? x + 306 : x + 50; /* sideways, the pictures of the grounds have the left of it */ hero(free, y + 4 + h * .02, r - 54 - free, h * .94); } arrows(x + 8, y + 4, r - x - 16, h); if (wide) grounds(b.ph, x + 68 + 117, y + 4 + h / 2 - 16); y += h + 14; minis(x, y, r - x); y += miniH();
    double[] v = b.ph.bars; String[] n = {"سرعة", "قوة", "تماسك"}; double sw = Math.min(r - x, 460), sx = r - (r - x - sw) / 2; if (wide) { ui.text(b.n, r - 4, y + 16, 26, G.HEAD, 1, Ui.INK); sw = r - x - 100; sx = r - 100; } else { double nw = g.measure(b.n, 32, G.HEAD), left = (x + r - nw - 16 - 234) / 2; grounds(b.ph, left + 117, y); ui.text(b.n, left + 250 + nw, y + 16, 32, G.HEAD, 1, Ui.INK); y += 46; } double bw = (sw - 24) / 3; for (int i = 0; i < 3; i++) { double q = sx - (i + 1) * bw - i * 12; ui.text(n[i], q + bw, y + 8, 13, G.BODY, 1, Ui.INK); g.ink(Ui.DUNE); g.round(q, y + 20, bw, 9, 4.5); g.ink(Ui.FIRE); double f = U.clamp(v[i], .05, 1) * bw; g.round(q + bw - f, y + 20, f, 9, 4.5); } y += wide ? 38 : 46;
    boolean only = bike == Bikes.QUAD; /* it wears only black: one colour, chosen, and nothing to buy */ int np = only ? 1 : Bikes.PAINT.length; double pw = only ? 120 : Math.max(74, (r - x - 60) / np), ph = wide ? only ? 62 : 82 : only ? 80 : 104, tot = np * (pw + 10) - 10, lim = Math.max(0, tot - (r - x)); if (ui.from(x, y, r - x, ph)) paintX += ui.dx; paintX = U.clamp(paintX, 0, lim);
    for (int i = 0; i < np; i++) { Bikes.Paint p = Bikes.PAINT[i]; double q = only ? (x + r - pw) / 2 : r - (i + 1) * pw - i * 10 + paintX, cx = q + pw / 2, rr = wide ? 14 : 20; boolean on = paint(bike) == i, own = sv.owns(bike, i); int[] c = p.c == null ? b.basePal : p.c; g.ink(on ? Ui.FIRE : Ui.DUNE); g.round(q, y, pw, ph, 18); g.ink(Ui.WHITE); g.disc(cx, y + rr + 9, rr + 2); g.linear(cx - rr, y + 9, cx + rr, y + 9 + rr * 2, c[2], c[1], c[0]); g.disc(cx, y + rr + 9, rr - 1); double ty = y + rr * 2 + 20; ui.text(only ? "أسود" : p.n, cx, ty, 14, G.BODY, 0, Ui.INK); if (!own) { String s = "" + p.price; double tw = g.measure(s, 13, G.BODY); ui.coin(cx - tw / 2 - 4, ty + 20, 7); ui.text(s, cx + 8, ty + 20, 13, G.BODY, 0, Ui.INK); }
      if (ui.tap(q, y, pw, ph)) { if (!own && !sv.buy(bike, i)) { say("بدك " + (p.price - sv.coins()) + " مصرية كمان"); return; } if (!own) synth.beep(500, 1500, .3, false); sv.set("paint." + bike, i); bikes.repaint(bike, i); store(); } }
  }
  private void mine() {
    double y = top("طرقات زيادة", Ui.INK) + 8, x = navL(), r = navR(), w = Math.min(560, r - x), q = x + (r - x - w) / 2; int d = host.today(), top = sv.summits(); String[][] m = {{"summit", "طلعات الجرد", top > 0 ? top + " من " + Data.TRAILS.length + " قمة" : "جبال عالية، ومش كل موتور بيطلعها"}, {"day", "طريق اليوم", sv.get("day.date") == d ? "وقتك اليوم " + fmt(sv.num("day.time")) : "طريق جديد كل يوم"}, {"pen", "ارسم طريقك", "ارسم بإصبعك، جرّبه وابعته"}, {"code", "عندي كود", "طريق أو تحدي من رفيقك"}}; double h = wide ? 70 : 82; if (wide) w = (r - x - 14) / 2; for (int i = 0; i < 4; i++) if (mode(m[i][0], m[i][1], m[i][2], wide ? r - w - i % 2 * (w + 14) : q, y + (wide ? i / 2 : i) * (h + 14), w, h, false)) { if (i == 0) { show("trails"); trailTo = -1; } else if (i == 1) daily(); else if (i == 2) { pick(); show("draw"); } else { codeNote = ""; show("code"); } return; }
  }
  // ---- mountain trails: a list with the shape of each one, and a card with the bikes that get up
  /** The picture of a trail: heights, 0 to 1, and its grounds. */
  private static final class Shape { final double[] h = new double[121]; int high; final ArrayList<double[]> at = new ArrayList<double[]>(); final ArrayList<String> ground = new ArrayList<String>(); }
  private static final Shape[] SHAPES = new Shape[Data.TRAILS.length];
  private static Shape shape(int i) {
    if (SHAPES[i] != null) return SHAPES[i]; Shape s = SHAPES[i] = new Shape(); Track t = new Track(Data.TRAILS[i], null); s.high = (int) Math.round(t.top / 50);
    for (int k = 0; k <= 120; k++) { double x = k / 120.0 * t.end, y = t.hAt(x); for (Track.Pit p : t.pits) if (x > p.a && x < p.b) y = p.y; s.h[k] = y / t.top; } for (Track.Zone z : t.zones) { s.at.add(new double[] {z.a / t.end, z.b / t.end}); s.ground.add(z.t); } return s;
  }
  private static int ground(String t) { switch (t) { case "grass": return 0xff7cb83c; case "mud": return 0xff4a2c17; case "sand": return 0xfff2c86e; case "rock": return 0xff6d675c; case "scree": return 0xffaaa294; case "snow": return -1; default: return 0; } }
  private void outline(int i, double x, double y, double w, double h, double r) {
    Level l = Data.TRAILS[i]; World q = Data.WORLDS[l.w]; Shape s = shape(i); g.save(); g.begin(); g.rrect(x, y, w, h, r); g.clip(); g.linear(0, y, 0, y + h, l.hi > .6 ? q.high : q.sky, G.even(3)); g.rect(x, y, w, h); g.save(); g.translate(x, y); g.scale(w / 400, h / 150);
    g.ink(U.rgb(q.far[1], .45)); g.svg("M0 150L40 84 66 104 120 40 158 92 196 66 250 120 300 58 344 104 400 80V150Z"); g.fill(); g.ink("rgba(255,255,255,.85)"); g.svg("M120 40L98 66 112 62 120 72 130 60 140 67ZM300 58L284 78 298 74 308 82 318 77ZM40 84L30 101 42 96 52 95Z"); g.fill(); g.restore();
    g.ink(U.rgb(U.mix3(q.soil[0], q.soil[1], .35))); g.begin(); g.move(x, y + h); line(s, x, y, w, h, 0, 120); g.line(x + w, y + h); g.close(); g.fill(); g.round(true); g.ink(U.rgb(q.trail[1])); g.width(5); g.begin(); line(s, x, y, w, h, 0, 120); g.stroke(); g.round(false);
    g.width(6); for (int k = 0; k < s.at.size(); k++) { int c = ground(s.ground.get(k)); if (c == 0) continue; g.ink(c); g.begin(); line(s, x, y, w, h, (int) Math.round(s.at.get(k)[0] * 120), (int) Math.round(s.at.get(k)[1] * 120)); g.stroke(); } g.restore();
  }
  private void line(Shape s, double x, double y, double w, double h, int a, int b) { for (int k = a; k <= b; k++) g.line(x + k / 120.0 * w, y + h * (.933 - s.h[k] * .66)); }
  private void shadow(String t, double x, double y, double size, int font, int align, double room) { double w = g.measure(t, size, font); if (w > room) size *= room / w; for (int i = 0; i < 6; i++) ui.text(t, x + Math.cos(i * 1.05) * 1.6, y + 1 + Math.sin(i * 1.05) * 1.6, size, font, align, U.alpha(Ui.INK, .45)); ui.text(t, x, y, size, font, align, Ui.WHITE); }
  private double trailY; private double trailV; private int trailTo = -1;
  private void trails() {
    double y = st + 78, x = navL(), r = navR(), bot = wide ? H : H - sb - PORTRAIT_NAV; if (ui.icon("right", r - 24, st + 36, 23, Ui.DUNE)) { show("mine"); return; } String c = sv.summits() + " / " + Data.TRAILS.length; double cw = g.measure(c, 16, G.BODY) + 52; ui.box(x, st + 13, cw, 46, 23, Ui.DUNE, Ui.LIP, 3); ui.text(c, x + 16, st + 36, 16, G.BODY, -1, Ui.INK); ui.draw("flag", x + cw - 22, st + 36, 17, Ui.INK); ui.fit("طلعات الجرد", r - 60, st + 36, 34, G.HEAD, 1, Ui.INK, r - 60 - x - cw - 10);
    needMini(); int n = Data.TRAILS.length, cols = r - x >= 560 ? 2 : 1; double w = (r - x - (cols - 1) * 12) / cols, h = 124, step = h + 14, listH = bot - y, max = Math.max(0, (n + cols - 1) / cols * step + 10 - listH);
    if (trailTo >= 0) { trailY = trailTo / cols * step - listH / 2 + h / 2; trailV = 0; trailTo = -1; } if (ui.from(sl, y, W, listH)) { trailY -= ui.dy; if (ui.dy != 0) trailV = -ui.dy; } else { trailY += trailV; trailV *= .94; if (Math.abs(trailV) < .1) trailV = 0; } trailY = U.clamp(trailY, 0, max); int hit = -1;
    g.window(sl, y, W - sl - sr, listH); for (int i = 0; i < n; i++) { double cx = r - w - i % cols * (w + 12), cy = y + 4 + i / cols * step - trailY; if (cy > bot || cy + h < y - 8) continue; double d = ui.pressed(cx, cy, w, h) ? 4 : 0; g.ink("#d0b287"); g.round(cx, cy + 5, w, h, 22); outline(i, cx, cy + d, w, h, 22); double best = sv.summit(i); boolean low = W < 350; shadow((i + 1) + ". " + Data.TRAILS[i].n, cx + w - 16, cy + 26 + d, 27, G.HEAD, 1, w - 32 - (best > 0 && !low ? 140 : 0)); String m = shape(i).high + " م"; shadow(m, cx + w - 36, cy + 54 + d, 15, G.BODY, 1, 200); ui.draw("high", cx + w - 24, cy + 54 + d, 15, Ui.WHITE);
      if (best > 0) { String t = fmt(best); double tw = g.measure(t, 15, G.BODY) + 92, by = low ? cy + h - 42 + d : cy + 10 + d; g.ink(Ui.SAND); g.round(cx + 12, by, tw, 32, 14); ui.draw("flag", cx + 12 + tw - 16, by + 16, 18, U.c("#19b36b")); ui.text(t, cx + 12 + tw - 30, by + 16, 15, G.BODY, 1, Ui.INK); G.Img b = mini[(int) U.clamp(sv.get("hi.bike." + i), 0, Bikes.COUNT - 1)]; if (b != null) g.image(b, cx + 16, by, 48, 32); }
      if (ui.sy >= y && ui.tap(cx, cy, w, h)) hit = i; } g.endWindow(); if (hit >= 0) climb = hit;
  }
  /** All bikes: those that get up are bright and carry a flag, the others are pale. One tap chooses. */
  private void riders(Level l, double x, double y, double w, double h) {
    needMini(); int hit = -1; for (int i = 0; i < Bikes.COUNT; i++) { double q = x + i % ROW * (w + 8), v = y + i / ROW * (h + 8), s = Math.min((w - 6) / 84, (h - 6) / 56); boolean on = i == bike, can = l.can(i); if (on) { g.ink(Ui.FIRE); g.round(q - 3, v - 3, w + 6, h + 6, 18); } g.ink(on ? Ui.WHITE : can ? Ui.DUNE : U.c("#f7ebd6")); g.round(q, v, w, h, 15); g.alpha(can ? 1 : .25); if (mini[i] != null) g.image(mini[i], q + w / 2 - 42 * s, v + h / 2 - 28 * s, 84 * s, 56 * s); g.alpha(1); if (can) { g.ink(Ui.SAND); g.disc(q + w - 5, v + 5, 12); g.ink("#19b36b"); g.disc(q + w - 5, v + 5, 10); ui.draw("flag", q + w - 4.5, v + 5, 13, Ui.WHITE); } spots[i][0] = q + w / 2; spots[i][1] = v + h / 2; if (ui.tap(q, v, w, h)) hit = i; } if (hit >= 0 && hit != bike) swap(hit - bike);
  }
  private void climbCard() {
    final int i = climb; Level l = Data.TRAILS[i]; shade(.65); double best = sv.summit(i); boolean send = !sv.str("hi.ghost." + i).isEmpty(), low = !wide && H < 600; double w = Math.min(wide ? 680 : 400, W - 32), ph = wide ? 104 : low ? 78 : 104, h = wide ? 260 : 90 + ph + 12 + 116 + 14 + 58 + (send ? 71 : 0) + 24, x = (W - w) / 2, y = Math.max(st + 8, (H - h) / 2); g.ink(Ui.SAND); g.round(x, y, w, h, 28);
    ui.fit((i + 1) + ". " + l.n, W / 2, y + 36, 32, G.HEAD, 0, Ui.INK, w - 130); String m = shape(i).high + " م", t = best > 0 ? fmt(best) + " · " + bikes.all[(int) U.clamp(sv.get("hi.bike." + i), 0, Bikes.COUNT - 1)].n : "" + l.pay; double mw = g.measure(m, 15, G.BODY), tw = g.measure(t, 15, G.BODY), rx = W / 2 + (mw + tw + 60) / 2; ui.draw("high", rx - 8, y + 68, 15, Ui.INK); ui.text(m, rx - 20, y + 68, 15, G.BODY, 1, Ui.INK); rx -= mw + 38; if (best > 0) ui.draw("flag", rx - 8, y + 68, 16, U.c("#19b36b")); else ui.coin(rx - 8, y + 68, 9); ui.text(t, rx - 22, y + 68, 15, G.BODY, 1, Ui.INK);
    double cw = wide ? (w - 46) / 2 : w - 32, by = y + 86; outline(i, wide ? x + 30 + cw : x + 16, by, cw, ph, 18); if (wide) riders(l, x + 16, by, (cw - 8 * (ROW - 1)) / ROW, 48); else riders(l, x + 16, by + ph + 12, (cw - 8 * (ROW - 1)) / ROW, 54); by += ph + (wide ? 12 : 12 + 116 + 14);
    boolean play, share = false; if (wide) { double bw = send ? cw : w - 32; play = ui.button("العب", "play", x + w - 16 - bw, by, bw, 48, true); if (send) share = ui.button("تحدّى رفيقك", "send", x + 16, by, bw, 48, false); } else { play = ui.button("العب", "play", x + 16, by, cw, 58, true); if (send) share = ui.button("تحدّى رفيقك", "send", x + 16, by + 71, cw, 58, false); }
    spots[Bikes.COUNT][0] = x + w * .75; spots[Bikes.COUNT][1] = by + 24;
    boolean shut = ui.icon("x", x + 36, y + 36, 23, Ui.DUNE) || ui.tapped && (ui.sy < y || ui.sy > y + h || ui.sx < x || ui.sx > x + w); if (play) trail(i); else if (share) { Run q = new Run('u', l); q.i = i; q.last = sv.str("hi.ghost." + i); host.share(message(q)); } else if (shut) climb = -1;
  }
  /** For tests: the open card, and the middle of its bikes and of the start button. */
  int openTrail() { return climb; } final double[][] spots = new double[Bikes.COUNT + 1][2];
  /** Up to three bikes that can get up here, to go on from the last flag. */
  private void offers(double y) {
    needMini(); ArrayList<Integer> all = new ArrayList<Integer>(); for (int i = 0; i < Bikes.COUNT; i++) if (cur.l.can(i)) all.add(i); int n = Math.min(3, all.size()); double w = 88, gap = 10, x = W / 2 - (n * (w + gap) - gap) / 2;
    for (int i = 0; i < n; i++) { int k = all.size() <= 3 ? all.get(i) : all.get(i == 0 ? 0 : i == 1 ? all.size() / 2 : all.size() - 1); double q = x + i * (w + gap), p = 2 + 2 * Math.sin(clock * 4); g.ink(U.alpha(Ui.FIRE, .45)); g.round(q - p, y - p, w + p * 2, 62 + p * 2, 20); g.ink(Ui.FIRE); g.round(q, y, w, 62, 18); g.ink(Ui.SAND); g.round(q + 3, y + 3, w - 6, 56, 15); if (mini[k] != null) g.image(mini[k], q + 5, y + 5, 78, 52); if (ui.tap(q, y, w, 62)) { offer = false; missN = 0; swap(k - bike); e.want4 = has4() && sv.get("four") == 1; e.swap(); return; } }
  }
  private void code() { shade(0); double[] b = panel(420, 300); double x = b[0], y = b[1], w = b[2]; ui.text("عندك كود؟", W / 2, y + 44, 34, G.HEAD, 0, Ui.INK); ui.fit("انسخ رسالة رفيقك كلها، وارجع لهون", W / 2, y + 84, 16, G.BODY, 0, Ui.SOFT, w - 40); ui.fit(codeNote, W / 2, y + 116, 15, G.BODY, 0, U.c("#b3261e"), w - 40); if (ui.button("الزق والعب", "play", x + 20, y + 140, w - 40, 58, true)) { if (!open(host.clipboard())) codeNote = "ما لقيت كود كامل. انسخ الرسالة كلها."; } else if (ui.button("رجوع", null, x + 20, y + 214, w - 40, 54, false)) show("mine"); }

  // ---- the drawing board
  private static final String[][] TOOLS = {{"d", "ارسم", "line"}, {"m", "وحل", "mud"}, {"w", "نهر", "river"}, {"b", "خشب", "planks"}, {"l", "جذع", "log"}, {"r", "صخور", "rocks"}, {"c", "صناديق", "crates"}, {"x", "محّي", "rub"}, {"u", "رجّع", "undo"}};
  private Codes.Drawing art; private int slot; private char tool = 'd'; private final ArrayList<Codes.Drawing> undo = new ArrayList<Codes.Drawing>(); private int[] pen; private boolean drawing;
  private static double wide(int k) { return k == 'm' ? 4 : k == 'w' ? 4.6 : k == 'b' ? 4.2 : k == 'l' ? 1 : 2; }
  private void pick() { slot = (int) U.clamp(sv.get("slot"), 0, 2); undo.clear(); try { art = Codes.decode(sv.str("track." + slot)); } catch (RuntimeException x) { art = Codes.fresh(); if (slot > 0) art.s.clear(); } }
  private void keep() { sv.set("track." + slot, Codes.encode(art)); sv.set("slot", slot); store(); }
  private void snapshot() { undo.add(art.copy()); if (undo.size() > 30) undo.remove(0); }
  private void board() {
    if (art == null) pick(); double x = sl + 14, r = W - sr - 14, y = st + 10; if (ui.icon("right", r - 24, y + 24, 23, Ui.DUNE)) { show("mine"); return; } ui.fit("ارسم طريقك", r - 62, y + 24, 26, G.HEAD, 1, Ui.INK, r - 62 - x - 3 * 46);
    for (int i = 0; i < 3; i++) { double q = x + (2 - i) * 46; boolean on = i == slot; g.ink(on ? Ui.FIRE : Ui.DUNE); g.round(q, y + 4, 40, 40, 14); ui.text("" + (i + 1), q + 20, y + 24, 20, G.HEAD, 0, Ui.INK); if (ui.tap(q - 3, y, 46, 48)) { sv.set("slot", i); pick(); } } y += 58;
    int cols = wide ? 9 : 5, rows = wide ? 1 : 2; double tw = (r - x - (cols - 1) * 8) / cols, th = wide ? 52 : 60, bh = wide ? 48 : 58, bot = H - sb - 12 - bh; double ph = Math.min(bot - y - rows * (th + 8) - 8 - 26, (r - x) * .95); World q = Data.WORLDS[art.w]; g.window(x, y, r - x, ph); g.linear(0, y, 0, y + ph, q.sky); g.rect(x, y, r - x, ph); double[] S = Codes.shape(art.h); double w = r - x; int NP = Codes.NP;
    for (int n = 0; n < 2; n++) { g.begin(); if (n == 0) g.move(x, y + ph); for (int i = 0; i < NP; i++) g.line(x + i / (NP - 1.0) * w, hy(S[i], y, ph)); if (n == 0) { g.line(r, y + ph); g.close(); g.ink(U.rgb(q.soil[1])); g.fill(); } else { g.ink(U.rgb(q.grass[1])); g.width(7); g.round(false); g.stroke(); } }
    for (int[] s : art.s) thing(s[0], s[1], S, x, y, w, ph); int[] flags = {1, NP - 3}; for (int k = 0; k < 2; k++) { double fx = x + flags[k] / (NP - 1.0) * w, fy = hy(S[flags[k]], y, ph); g.ink(Ui.INK); g.rect(fx - 1, fy - 34, 2, 34); g.ink(k == 0 ? "#19b36b" : "#ff7a1a"); g.rect(fx, fy - 34, 16, 11); } g.endWindow();
    drawOn(x, y, w, ph); y += ph + 15; String help = tool == 'd' ? "ارسم الطريق بإصبعك" : tool == 'x' ? "اكبس على غرض لتمحيه" : "اكبس عالطريق لتحطّه"; ui.fit(help, W / 2, y - 2, 14, G.BODY, 0, Ui.SOFT, w); y += 12;
    for (int i = 0; i < TOOLS.length; i++) { double tx = r - (i % cols + 1) * tw - i % cols * 8, ty = y + i / cols * (th + 8); char k = TOOLS[i][0].charAt(0); g.ink(k == tool ? Ui.FIRE : Ui.DUNE); g.round(tx, ty, tw, th, 16); ui.draw(TOOLS[i][2], tx + tw / 2, ty + th * .36, 24, Ui.INK); ui.fit(TOOLS[i][1], tx + tw / 2, ty + th * .78, 12.5, G.BODY, 0, Ui.INK, tw - 6); if (ui.tap(tx, ty, tw, th)) { if (k == 'u') { if (!undo.isEmpty()) { art = undo.remove(undo.size() - 1); keep(); } } else tool = k; } }
    double bw = (r - x - 24) / 3; String c = Codes.encode(art); if (ui.button("جرّبه", "play", r - bw, bot, bw, bh, true)) { keep(); Run n = new Run('t', Codes.level(art)); n.code = c; n.own = true; play(n); } else if (ui.button("ابعته", "send", r - bw * 2 - 12, bot, bw, bh, false)) { if (proof.containsKey(c)) { Run n = new Run('t', null); n.code = c; n.last = proof.get(c); host.share(message(n)); } else { say("خلّصه إنت أول!"); msgT = 2; } } else if (ui.button(q.n, null, x, bot, bw, bh, false)) { snapshot(); do art.w = (art.w + 1) % 10; while (Data.WORLDS[art.w].lava); keep(); }
  }
  private static double hy(double v, double y, double h) { return y + h * .93 - v / 63 * h * .78; }
  private void drawOn(double x, double y, double w, double h) {
    int i = (int) U.clamp(Math.round((ui.mx - x) / w * (Codes.NP - 1)), 0, Codes.NP - 1), v = (int) U.clamp(Math.round((y + h * .93 - ui.my) / (h * .78) * 63), 0, 63);
    if (tool == 'd') { if (ui.from(x, y, w, h)) { if (!drawing) { drawing = true; snapshot(); pen = new int[] {i, v}; } int n = Math.max(1, Math.abs(i - pen[0])); for (int k = 0; k <= n; k++) art.h[Math.round(pen[0] + (i - pen[0]) * k / (float) n)] = Math.round(pen[1] + (v - pen[1]) * k / (float) n); pen[0] = i; pen[1] = v; } else if (drawing) { drawing = false; keep(); } return; }
    if (!ui.tap(x, y, w, h)) return; if (tool == 'x') { int best = -1; for (int k = 0; k < art.s.size(); k++) if (best < 0 || Math.abs(art.s.get(k)[1] - i) < Math.abs(art.s.get(best)[1] - i)) best = k; if (best >= 0 && Math.abs(art.s.get(best)[1] - i) <= 6) { snapshot(); art.s.remove(best); keep(); } return; }
    i = Math.max(9, Math.min(Codes.NP - 9, i)); if (art.s.size() >= 16) { say("خلص، 16 غرض بكفّوا"); return; } for (int[] s : art.s) if (Math.abs(s[1] - i) < wide(s[0]) + wide(tool) + 2) { say("بعيد شوي عن اللي حدّه"); return; } snapshot(); art.s.add(new int[] {tool, i}); keep();
  }
  private void thing(int k, int i, double[] S, double x, double y, double w, double h) {
    int N = Codes.NP - 1; double X = x + i / (double) N * w, Y = hy(S[i], y, h), r = Math.max(9, w / 50);
    if (k == 'm' || k == 'w' || k == 'b') { int a = (int) Math.max(0, Math.round(i - wide(k))), b = (int) Math.min(N, Math.round(i + wide(k))); g.begin(); for (int j = a; j <= b; j++) g.line(x + j / (double) N * w, hy(S[j], y, h) - 3); for (int j = b; j >= a; j--) g.line(x + j / (double) N * w, hy(S[j], y, h) + (k == 'b' ? 46 : 16)); g.close(); g.ink(k == 'm' ? "#3f2412" : k == 'w' ? "#2c9cc4" : "#2a1a10"); g.fill(); if (k == 'b') { g.dash(6, 2); g.ink("#d19a5c"); g.width(5); g.begin(); for (int j = a; j <= b; j++) g.line(x + j / (double) N * w, hy(S[j], y, h)); g.stroke(); g.dash(); } }
    else if (k == 'l') { g.ink("#4b2f18"); g.disc(X, Y - r * .5, r * .75); g.ink("#c98b4a"); g.disc(X, Y - r * .5, r * .5); } else if (k == 'r') { g.ink("#8f8778"); g.begin(); g.move(X - r, Y); g.line(X - r * .5, Y - r * .8); g.line(X, Y - r * .4); g.line(X + r * .5, Y - r); g.line(X + r, Y); g.close(); g.fill(); }
    else for (int n = 0; n < 3; n++) { double q = r * .8, a = X + (n == 0 ? -q : n == 1 ? 0 : -q / 2), b = Y - q - (n == 2 ? q : 0); g.ink("#4b2f18"); g.rect(a, b, q, q); g.ink("#c98b4a"); g.rect(a + 1.5, b + 1.5, q - 3, q - 3); }
  }
}
