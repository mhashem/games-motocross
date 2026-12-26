package mudbeast.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import mudbeast.gdx.App;

/** Windows, Mac and Linux. Sharing a challenge copies it, ready to paste into a chat. */
public final class Desktop {
  public static void main(String[] args) {
    Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration(); c.setTitle("وحش الوحل"); c.setWindowedMode(1100, 620); c.setHdpiMode(HdpiMode.Logical); c.useVsync(true); c.setForegroundFPS(60); c.setBackBufferConfig(8, 8, 8, 8, 16, 8, 4); c.setPreferencesConfig(".mudbeast", Files.FileType.External);
    new Lwjgl3Application(new App(new App.Platform() { @Override public void share(String text) { Gdx.app.getClipboard().setContents(text); } }), c);
  }
}
