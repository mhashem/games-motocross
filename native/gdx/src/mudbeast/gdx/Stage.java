package mudbeast.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import mudbeast.Game;
import mudbeast.U;

/** Joins the game to the graphics chip: builds the drawing surface, rebuilds it if the phone took it away, and draws each frame. */
public final class Stage {
  /** Where the letter shapes come from. */
  public interface Files { InputStream open(String name); }
  private final Game game; private final Files files; private Gl gl; private final Gl.Target screen = new Gl.Target(); private GlCanvas g;
  public Stage(Game game, Files files) { this.game = game; this.files = files; screen.screen = true; }

  /** Throw away what the graphics chip held; the next frame builds it again. */
  public void lost() { gl = null; }
  /** w and h in dots, dpr dots per unit, and the edges to keep clear in dots. */
  public void frame(int w, int h, double dpr, double left, double top, double right, double bottom, double dt) {
    if (w < 1 || h < 1) return; screen.w = w; screen.h = h; boolean first = gl == null || !gl.alive();
    if (first) { gl = new Gl(files.open("lalezar.sdf"), files.open("cairo-bold.sdf")); g = new GlCanvas(gl, screen, null); }
    U.at("Gl"); GlCanvas.forget(); gl.start(screen); if (first) game.surface(g); U.at("surface");
    g.save(); g.scale(dpr, dpr); game.frame(g, w / dpr, h / dpr, left / dpr, top / dpr, right / dpr, bottom / dpr, dt, dpr); g.restore(); gl.flush(); U.at("game.frame");
    Gdx.gl20.glDisable(GL20.GL_SCISSOR_TEST); Gdx.gl20.glDisable(GL20.GL_STENCIL_TEST); Gdx.gl20.glBindBuffer(GL20.GL_ARRAY_BUFFER, 0);
  }
  /** Times the graphics chip was called for the last frame. */
  public int calls() { return gl == null ? 0 : gl.calls; }
  /** What is on the screen now, as rows of red, green, blue, from the top. For tests. */
  public byte[] grab() { int w = screen.w, h = screen.h; ByteBuffer b = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder()); Gdx.gl20.glReadPixels(0, 0, w, h, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, b); byte[] o = new byte[w * h * 3]; for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) for (int c = 0; c < 3; c++) o[(y * w + x) * 3 + c] = b.get(((h - 1 - y) * w + x) * 4 + c); return o; }
}
