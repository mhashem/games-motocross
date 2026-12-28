package mudbeast.android;

import android.content.Intent;
import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import mudbeast.gdx.App;

/** The Android side: starts the game, and passes messages to and from other apps. */
public final class MainActivity extends AndroidApplication {
  private App app;

  // ---- measuring only: which change restarted the screen, and what the drawing thread does while Android waits for the pause
  private static android.content.res.Configuration was; private static void log(String s) { android.util.Log.i("opening", s); }
  @Override protected void onPause() {
    final long t = System.nanoTime(); final boolean[] done = {false}; log("onPause asked");
    Thread w = new Thread("watch") { @Override public void run() { for (int i = 0; i < 12; i++) { try { sleep(i == 0 ? 100 : 500); } catch (InterruptedException e) { return; } if (done[0]) return; StringBuilder b = new StringBuilder("pause waits " + (System.nanoTime() - t) / 1000000 + " ms;"); for (java.util.Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()) if (e.getKey().getName().startsWith("GLThread") || e.getKey().getName().equals("main")) { b.append(" [").append(e.getKey().getName()).append(' ').append(e.getKey().getState()).append("]"); int n = 0; for (StackTraceElement s : e.getValue()) if (n++ < 14) b.append(' ').append(s.getClassName().replaceAll(".*[.]", "")).append('.').append(s.getMethodName()).append(':').append(s.getLineNumber()); } log(b.toString()); } } };
    w.setDaemon(true); w.start(); super.onPause(); app.away(); done[0] = true; log("onPause took " + (System.nanoTime() - t) / 1000000 + " ms");
  }
  @Override protected void onDestroy() { log("onDestroy, finishing " + isFinishing() + ", changing " + Integer.toHexString(getChangingConfigurations())); super.onDestroy(); app.dispose(); }
  @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); log("onConfigurationChanged " + c); }

  @Override protected void onCreate(Bundle state) {
    android.content.res.Configuration now = new android.content.res.Configuration(getResources().getConfiguration()); if (was != null) log("made again, difference " + Integer.toHexString(was.diff(now)) + " from " + was + " to " + now); was = now; log("onCreate, state " + (state != null));
    super.onCreate(state); AndroidApplicationConfiguration c = new AndroidApplicationConfiguration(); c.useAccelerometer = c.useCompass = false; c.useImmersiveMode = true; c.renderUnderCutout = true; c.useWakelock = true; c.stencil = 8; c.numSamples = 4; c.useGL30 = true;
    app = new App(new App.Platform() { @Override public void share(final String text) { runOnUiThread(new Runnable() { @Override public void run() { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, text); startActivity(Intent.createChooser(i, getString(R.string.send))); } }); } });
    if (state == null) read(getIntent()); initialize(app, c);
  }
  /** libGDX tells the game only if it is finished for good. If Android makes this screen anew, the old game must let go of the loudspeaker too. */
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); read(i); }
  /** A challenge shared to the game from a chat. */
  private void read(Intent i) { if (i != null && Intent.ACTION_SEND.equals(i.getAction())) { String s = i.getStringExtra(Intent.EXTRA_TEXT); if (s != null) app.challenge(s); } }
}
