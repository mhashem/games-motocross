package mudbeast.gdx;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.AudioDevice;
import com.badlogic.gdx.utils.GdxRuntimeException;
import java.io.InputStream;
import java.util.Calendar;
import mudbeast.Game;
import mudbeast.Synth;
import mudbeast.U;

/** The game as a libGDX application. The same class runs on every platform; a launcher only adds what libGDX lacks. */
public final class App extends InputAdapter implements ApplicationListener, Game.Host {
  /** What libGDX has no call for. */
  public interface Platform { void share(String text); }

  private final Platform platform; private volatile String message; private Preferences prefs; private Game game; private Stage stage; private volatile boolean sound, open; private double unit = 1;
  public App(Platform platform) { this.platform = platform; }

  /** Opens a message a friend sent. May be called from any thread, even before the game is up. */
  public void challenge(String text) { message = text; }

  // ---- measuring only
  private static long t0 = System.nanoTime(); private long w0, c0; private int frames; 
  private static long cpu() { try { return (Long) Class.forName("android.os.SystemClock").getMethod("currentThreadTimeMillis").invoke(null); } catch (Exception e) { return 0; } }
  private void say(String s) { long w = System.nanoTime() / 1000000, c = cpu(); if (w - w0 >= 25) Gdx.app.log("opening", "+" + (w - t0 / 1000000) + " " + s + ": " + (w - w0) + " ms, own cpu " + (c - c0)); w0 = System.nanoTime() / 1000000; c0 = cpu(); }
  private void threads() { StringBuilder b = new StringBuilder(); java.io.File[] f = new java.io.File("/proc/self/task").listFiles(); if (f != null) for (java.io.File t : f) try { java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(new java.io.File(t, "stat"))); String l = r.readLine(); r.close(); int e = l.lastIndexOf(')'); String[] q = l.substring(e + 2).split(" "); long ms = (Long.parseLong(q[11]) + Long.parseLong(q[12])) * 10; if (ms >= 50) b.append(l.substring(l.indexOf('('), e + 1)).append(ms).append(' '); } catch (Exception e) { } Gdx.app.log("opening", "+" + (System.nanoTime() - t0) / 1000000 + " cpu by thread: " + b); }

  @Override public void create() {
    U.drawing(); w0 = System.nanoTime() / 1000000; c0 = cpu(); U.note = new U.Note() { @Override public void at(String s) { say(s); } }; Gdx.app.log("opening", "+" + (System.nanoTime() - t0) / 1000000 + " create begins, app " + System.identityHashCode(this));
    prefs = Gdx.app.getPreferences("mudbeast"); game = new Game(this); game.slice = .15; born = System.nanoTime();
    stage = new Stage(game, new Stage.Files() { @Override public InputStream open(String name) { return Gdx.files.internal(name).read(); } });
    Gdx.input.setInputProcessor(this); Gdx.input.setCatchKey(Input.Keys.BACK, true); open = sound = true; listen(game.synth);
  }
  @Override public void render() {
    if (frames < 400) say("between frames " + frames); long at = System.nanoTime();
    int w = Gdx.graphics.getBackBufferWidth(), h = Gdx.graphics.getBackBufferHeight(); unit = Math.max(1, Gdx.graphics.getDensity()) * Math.max(1, w / (double) Math.max(1, Gdx.graphics.getWidth())); if (Math.min(w, h) / unit < 320) unit = Math.min(w, h) / 320.0;
    stage.frame(w, h, unit, Gdx.graphics.getSafeInsetLeft(), Gdx.graphics.getSafeInsetTop(), Gdx.graphics.getSafeInsetRight(), Gdx.graphics.getSafeInsetBottom(), Gdx.graphics.getDeltaTime()); String m = message; if (m != null && game.ready()) { message = null; if (!game.open(m)) game.say("ما في كود كامل بالرسالة"); } time();
    long ms = (System.nanoTime() - at) / 1000000; if (ms > 300 || frames < 3) Gdx.app.log("opening", "+" + (System.nanoTime() - t0) / 1000000 + " whole frame " + frames + ": " + ms + " ms"); if (told && ++frames == 5) threads();
  }
  private long born, last, longest; private boolean told;
  /** Writes down once how long the pictures took and the longest time the drawing thread was busy with one frame: Android closes the game if that comes near four seconds. The phone test prints it. */
  private void time() { long now = System.nanoTime(); if (last == 0) last = born; if (!told) { longest = Math.max(longest, now - last); if (game.ready()) { told = true; Gdx.app.log("mudbeast", "open after " + (now - born) / 1000000 + " ms, longest frame " + longest / 1000000 + " ms"); } } last = now; }
  @Override public void resize(int w, int h) { }
  @Override public void pause() { Gdx.app.log("opening", "+" + (System.nanoTime() - t0) / 1000000 + " pause reached the game"); sound = false; if (game != null) game.hidden(); }
  /** If the phone threw our pictures away meanwhile, Stage notices and draws them again. */
  @Override public void resume() { sound = true; if (game != null) game.shown(); }
  @Override public void dispose() { open = false; }
  /** For Android: the screen is away, and the drawing thread stands still. If that came while the game was opening, pause() was never called, and the loudspeaker would run on. */
  public void away() { sound = false; }

  /** Feeds the loudspeaker from its own thread, so a slow frame is never heard. */
  private void listen(final Synth s) {
    Thread t = new Thread("sound") { @Override public void run() {
      AudioDevice d = null; float[] b = new float[512];
      try { d = Gdx.audio.newAudioDevice(Synth.RATE, true); while (open) if (sound || !s.silent()) { s.render(b, b.length); d.writeSamples(b, 0, b.length); } else Thread.sleep(50); }
      catch (InterruptedException e) { Thread.currentThread().interrupt(); } catch (GdxRuntimeException e) { Gdx.app.error("mudbeast", "no sound", e); } finally { if (d != null) d.dispose(); } } };
    t.setDaemon(true); t.setPriority(Thread.MAX_PRIORITY); t.start();
  }

  // ---- fingers and keys
  private double x(int x) { return x * (double) Gdx.graphics.getBackBufferWidth() / Math.max(1, Gdx.graphics.getWidth()) / unit; } private double y(int y) { return y * (double) Gdx.graphics.getBackBufferHeight() / Math.max(1, Gdx.graphics.getHeight()) / unit; }
  @Override public boolean touchDown(int x, int y, int pointer, int button) { game.touch(pointer, 0, x(x), y(y)); return true; }
  @Override public boolean touchDragged(int x, int y, int pointer) { game.touch(pointer, 1, x(x), y(y)); return true; }
  @Override public boolean touchUp(int x, int y, int pointer, int button) { game.touch(pointer, 2, x(x), y(y)); return true; }
  @Override public boolean touchCancelled(int x, int y, int pointer, int button) { game.cancel(pointer); return true; }
  private static int pad(int k) { switch (k) { case Input.Keys.RIGHT: case Input.Keys.D: return 0; case Input.Keys.LEFT: case Input.Keys.A: return 1; case Input.Keys.UP: case Input.Keys.W: return 2; case Input.Keys.DOWN: case Input.Keys.S: return 3; default: return -1; } }
  @Override public boolean keyDown(int k) { if (k == Input.Keys.BACK || k == Input.Keys.ESCAPE) { game.back(); return true; } int p = pad(k); if (p < 0) return false; game.key(p, true); return true; }
  @Override public boolean keyUp(int k) { int p = pad(k); if (p < 0) return false; game.key(p, false); return true; }

  // ---- what the game asks for
  @Override public String load() { return prefs.getString("save", ""); }
  @Override public void save(String s) { prefs.putString("save", s); prefs.flush(); }
  @Override public void share(String text) { platform.share(text); }
  @Override public String clipboard() { String s = Gdx.app.getClipboard().getContents(); return s == null ? "" : s; }
  @Override public int today() { Calendar c = Calendar.getInstance(); return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH); }
  @Override public void quit() { Gdx.app.exit(); }
}
