package mudbeast.android;

import android.content.Intent;
import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import mudbeast.gdx.App;

/** The Android side: starts the game, and passes messages to and from other apps. */
public final class MainActivity extends AndroidApplication {
  private App app;

  @Override protected void onCreate(Bundle state) {
    super.onCreate(state); AndroidApplicationConfiguration c = new AndroidApplicationConfiguration(); c.useAccelerometer = c.useCompass = false; c.useImmersiveMode = true; c.renderUnderCutout = true; c.useWakelock = true; c.stencil = 8; c.numSamples = 4; c.useGL30 = true;
    app = new App(new App.Platform() { @Override public void share(final String text) { runOnUiThread(new Runnable() { @Override public void run() { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, text); startActivity(Intent.createChooser(i, getString(R.string.send))); } }); } });
    if (state == null) read(getIntent()); initialize(app, c);
  }
  @Override protected void onPause() { app.leaving(); super.onPause(); app.away(); }
  /** libGDX tells the game only if it is finished for good. If Android makes this screen anew, the old game must let go of the loudspeaker too. */
  @Override protected void onDestroy() { super.onDestroy(); app.dispose(); }
  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); read(i); }
  /** A challenge shared to the game from a chat. */
  private void read(Intent i) { if (i != null && Intent.ACTION_SEND.equals(i.getAction())) { String s = i.getStringExtra(Intent.EXTRA_TEXT); if (s != null) app.challenge(s); } }
}
