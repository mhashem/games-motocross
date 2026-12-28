package mudbeast.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * What every drawing surface shares: one shader, one buffer of triangles waiting to be sent, and the colour ramps.
 * Shapes of any colour, gradient or picture go in the same buffer, so a frame needs few calls to the graphics chip.
 */
final class Gl {
  static final int SOLID = 0, IMAGE = 1, LINEAR = 2, RADIAL = 3, LETTER = 4; private static final int MAX = 9000, SIZE = 8, ROWS = 256;
  final GL20 gl = Gdx.gl20; private final int prog, vbo, ramps, white, uSize, uFlip; private final float[] v = new float[MAX * SIZE]; private int n; private final FloatBuffer buf = ByteBuffer.allocateDirect(MAX * SIZE * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
  private int tex; private Target now; private final IntBuffer one = ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asIntBuffer(); final int screenFbo; int calls;

  /** Somewhere to draw: the screen, or a texture with a helper buffer for cut-outs. */
  static final class Target { int fbo, tex, sten, w, h; boolean screen, busy; }
  static final class Font { int tex, w, h; float em, pad, cap; final float[][] at = new float[0x10000 >> 8][]; }
  final Font[] fonts = new Font[2]; private final ArrayList<Target> pool = new ArrayList<Target>();

  Gl(InputStream head, InputStream body) {
    prog = program(); gl.glUseProgram(prog); uSize = gl.glGetUniformLocation(prog, "size"); uFlip = gl.glGetUniformLocation(prog, "flip"); gl.glUniform1i(gl.glGetUniformLocation(prog, "pic"), 0); gl.glUniform1i(gl.glGetUniformLocation(prog, "ramp"), 1);
    vbo = gl.glGenBuffer(); one.clear(); gl.glGetIntegerv(GL20.GL_FRAMEBUFFER_BINDING, one); screenFbo = one.get(0);
    ramps = texture(256, ROWS, false, null); white = texture(1, 1, false, new int[] {-1}); tex = white; fonts[0] = font(head); fonts[1] = font(body);
  }
  private int shader(int kind, String src) { int s = gl.glCreateShader(kind); gl.glShaderSource(s, src); gl.glCompileShader(s); one.clear(); gl.glGetShaderiv(s, GL20.GL_COMPILE_STATUS, one); if (one.get(0) == 0) throw new IllegalStateException("shader: " + gl.glGetShaderInfoLog(s)); return s; }
  private int program() {
    int p = gl.glCreateProgram();
    gl.glAttachShader(p, shader(GL20.GL_VERTEX_SHADER, "attribute vec2 p; attribute vec4 c; attribute vec2 t; attribute vec2 m; uniform vec2 size; uniform float flip; varying vec4 vc; varying vec2 vt; varying vec2 vm;\nvoid main() { vc = c; vt = t; vm = m; vec2 q = p / size * 2.0 - 1.0; gl_Position = vec4(q.x, q.y * flip, 0.0, 1.0); }"));
    gl.glAttachShader(p, shader(GL20.GL_FRAGMENT_SHADER, "#ifdef GL_ES\n#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n#endif\nvarying vec4 vc; varying vec2 vt; varying vec2 vm; uniform sampler2D pic; uniform sampler2D ramp;\nvoid main() { vec4 a = texture2D(pic, vt); float q = vm.x > 2.5 ? length(vt) : vt.x; vec4 b = texture2D(ramp, vec2(clamp(q, 0.0, 1.0) * 0.99609375 + 0.001953125, vm.y));\n if (vm.x < 0.5) gl_FragColor = vc; else if (vm.x < 1.5) gl_FragColor = a * vc; else if (vm.x < 3.5) gl_FragColor = b * vc; else gl_FragColor = vc * smoothstep(0.5 - vm.y, 0.5 + vm.y, a.r); }"));
    String[] at = {"p", "c", "t", "m"}; for (int i = 0; i < 4; i++) gl.glBindAttribLocation(p, i, at[i]); gl.glLinkProgram(p); one.clear(); gl.glGetProgramiv(p, GL20.GL_LINK_STATUS, one); if (one.get(0) == 0) throw new IllegalStateException("shader: " + gl.glGetProgramInfoLog(p)); return p;
  }
  /** True while the graphics chip still has our things; phones can take them away when the game is in the background. */
  boolean alive() { return gl.glIsTexture(ramps); }

  // ---- textures; colours are stored already multiplied by how solid they are
  private static ByteBuffer bytes(int[] argb) { ByteBuffer b = ByteBuffer.allocateDirect(argb.length * 4).order(ByteOrder.nativeOrder()); for (int c : argb) { int a = c >>> 24; b.put((byte) ((c >> 16 & 255) * a / 255)).put((byte) ((c >> 8 & 255) * a / 255)).put((byte) ((c & 255) * a / 255)).put((byte) a); } b.flip(); return b; }
  int texture(int w, int h, boolean repeat, int[] argb) { flush(); int t = gl.glGenTexture(); gl.glActiveTexture(GL20.GL_TEXTURE0); gl.glBindTexture(GL20.GL_TEXTURE_2D, t); wrap(GL20.GL_LINEAR, repeat); gl.glPixelStorei(GL20.GL_UNPACK_ALIGNMENT, 1); gl.glTexImage2D(GL20.GL_TEXTURE_2D, 0, GL20.GL_RGBA, w, h, 0, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, argb == null ? null : bytes(argb)); return t; }
  private void wrap(int min, boolean repeat) { gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_MIN_FILTER, min); gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_MAG_FILTER, GL20.GL_LINEAR); int w = repeat ? GL20.GL_REPEAT : GL20.GL_CLAMP_TO_EDGE; gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_WRAP_S, w); gl.glTexParameteri(GL20.GL_TEXTURE_2D, GL20.GL_TEXTURE_WRAP_T, w); }
  void smaller(int t, int w, int h, boolean repeat) { if (Gdx.gl30 == null && ((w & w - 1) != 0 || (h & h - 1) != 0)) return; flush(); gl.glActiveTexture(GL20.GL_TEXTURE0); gl.glBindTexture(GL20.GL_TEXTURE_2D, t); gl.glGenerateMipmap(GL20.GL_TEXTURE_2D); wrap(GL20.GL_LINEAR_MIPMAP_LINEAR, repeat); }
  void drop(int t) { flush(); gl.glDeleteTexture(t); if (tex == t) tex = white; }
  private Font font(InputStream in) { try { DataInputStream d = new DataInputStream(in); Font f = new Font(); f.w = d.readInt(); f.h = d.readInt(); int k = d.readInt(); f.em = d.readInt(); f.pad = d.readFloat(); f.cap = d.readFloat(); for (int i = 0; i < k; i++) { int c = d.readInt(); float[] q = {d.readInt(), d.readInt(), d.readInt(), d.readInt(), d.readFloat(), d.readFloat(), d.readFloat()}; if (f.at[c >> 8] == null) f.at[c >> 8] = new float[256 * 7]; System.arraycopy(q, 0, f.at[c >> 8], (c & 255) * 7, 7); }
      byte[] px = new byte[f.w * f.h]; d.readFully(px); d.close(); 
      // the picture of a mark (shadda and the like) reaches down to the line of writing: only the mark itself is wanted, or it would stand far above its letter
      for (int c = 0x64B; c <= 0x652; c++) { float[] q = f.at[6]; int o = (c & 255) * 7, x = (int) q[o], y = (int) q[o + 1], w = (int) q[o + 2], h = (int) q[o + 3], low = h - 1; boolean ink = false; while (low > 0 && !ink) { for (int i = 0; i < w; i++) ink |= (px[(y + low) * f.w + x + i] & 255) > 127; if (!ink) low--; } if (ink) q[o + 3] = Math.min(h, low + 1 + (int) Math.ceil(f.pad)); }
      ByteBuffer b = ByteBuffer.allocateDirect(px.length); b.put(px).flip(); f.tex = gl.glGenTexture(); gl.glActiveTexture(GL20.GL_TEXTURE0); gl.glBindTexture(GL20.GL_TEXTURE_2D, f.tex); wrap(GL20.GL_LINEAR, false); gl.glPixelStorei(GL20.GL_UNPACK_ALIGNMENT, 1); gl.glTexImage2D(GL20.GL_TEXTURE_2D, 0, GL20.GL_LUMINANCE, f.w, f.h, 0, GL20.GL_LUMINANCE, GL20.GL_UNSIGNED_BYTE, b); return f;
    } catch (IOException e) { throw new IllegalStateException(e); } }

  // ---- places to draw
  Target take(int w, int h) {
    flush(); for (Target t : pool) if (!t.busy && t.w == w && t.h == h) { t.busy = true; use(t); wipe(); return t; }
    Target t = new Target(); t.w = w; t.h = h; t.tex = texture(w, h, false, null); t.fbo = gl.glGenFramebuffer(); t.sten = gl.glGenRenderbuffer(); gl.glBindRenderbuffer(GL20.GL_RENDERBUFFER, t.sten); gl.glRenderbufferStorage(GL20.GL_RENDERBUFFER, 0x88F0, w, h);
    gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, t.fbo); gl.glFramebufferTexture2D(GL20.GL_FRAMEBUFFER, GL20.GL_COLOR_ATTACHMENT0, GL20.GL_TEXTURE_2D, t.tex, 0); gl.glFramebufferRenderbuffer(GL20.GL_FRAMEBUFFER, GL20.GL_DEPTH_ATTACHMENT, GL20.GL_RENDERBUFFER, t.sten); gl.glFramebufferRenderbuffer(GL20.GL_FRAMEBUFFER, GL20.GL_STENCIL_ATTACHMENT, GL20.GL_RENDERBUFFER, t.sten);
    int s = gl.glCheckFramebufferStatus(GL20.GL_FRAMEBUFFER); if (s != GL20.GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("no drawing target " + w + "x" + h + ": " + s); now = null; t.busy = true; pool.add(t); use(t); wipe(); return t;
  }
  void give(Target t) { flush(); t.busy = false; int spare = 0; for (int i = pool.size() - 1; i >= 0; i--) if (!pool.get(i).busy && ++spare > 6) { Target q = pool.remove(i); if (now == q) now = null; gl.glDeleteFramebuffer(q.fbo); gl.glDeleteRenderbuffer(q.sten); drop(q.tex); } }
  private void wipe() { gl.glDisable(GL20.GL_SCISSOR_TEST); gl.glStencilMask(255); gl.glClearColor(0, 0, 0, 0); gl.glClearStencil(0); gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_STENCIL_BUFFER_BIT); }
  void use(Target t) { if (now == t) return; flush(); now = t; gl.glBindFramebuffer(GL20.GL_FRAMEBUFFER, t.screen ? screenFbo : t.fbo); gl.glViewport(0, 0, t.w, t.h); gl.glUseProgram(prog); gl.glUniform2f(uSize, t.w, t.h); gl.glUniform1f(uFlip, t.screen ? -1 : 1); }
  /** Call at the start of a frame: others may have changed the state. */
  void start(Target screen) { now = null; n = 0; calls = 0; gl.glDisable(GL20.GL_DEPTH_TEST); gl.glDisable(GL20.GL_CULL_FACE); gl.glEnable(GL20.GL_BLEND); gl.glBlendFunc(GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA); gl.glDisable(GL20.GL_STENCIL_TEST); use(screen); wipe(); }

  // ---- triangles
  private int warp = SOLID; private float row; // what the next points are filled with
  void room(int points) { if (n + points > MAX) flush(); }
  void pic(int t) { if (tex != t) { flush(); tex = t; } }
  void put(double x, double y, float col, double u, double w, float kind, float row) { int i = n++ * SIZE; v[i] = (float) x; v[i + 1] = (float) y; v[i + 2] = col; v[i + 3] = (float) u; v[i + 4] = (float) w; v[i + 5] = kind; v[i + 6] = row; }
  void flush() {
    if (n == 0) return; calls++; buf.clear(); buf.put(v, 0, n * SIZE).flip(); gl.glUseProgram(prog); gl.glActiveTexture(GL20.GL_TEXTURE1); gl.glBindTexture(GL20.GL_TEXTURE_2D, ramps); gl.glActiveTexture(GL20.GL_TEXTURE0); gl.glBindTexture(GL20.GL_TEXTURE_2D, tex);
    gl.glBindBuffer(GL20.GL_ARRAY_BUFFER, vbo); gl.glBufferData(GL20.GL_ARRAY_BUFFER, n * SIZE * 4, buf, GL20.GL_STREAM_DRAW); for (int i = 0; i < 4; i++) gl.glEnableVertexAttribArray(i);
    gl.glVertexAttribPointer(0, 2, GL20.GL_FLOAT, false, SIZE * 4, 0); gl.glVertexAttribPointer(1, 4, GL20.GL_UNSIGNED_BYTE, true, SIZE * 4, 8); gl.glVertexAttribPointer(2, 2, GL20.GL_FLOAT, false, SIZE * 4, 12); gl.glVertexAttribPointer(3, 2, GL20.GL_FLOAT, false, SIZE * 4, 20); gl.glDrawArrays(GL20.GL_TRIANGLES, 0, n); n = 0;
  }

  // ---- colour ramps: each gradient is one line of a texture
  private final long[] keys = new long[ROWS]; private int nextRow; private final java.util.HashMap<Long, Integer> known = new java.util.HashMap<Long, Integer>();
  float ramp(int[] cols, float[] at) {
    long k = 1125899906842597L; for (int c : cols) k = 31 * k + c; for (float f : at) k = 31 * k + Float.floatToIntBits(f); Integer have = known.get(k); if (have != null) return (have + .5f) / ROWS;
    int r = nextRow; nextRow = (nextRow + 1) % ROWS; if (r % 64 == 0) flush(); known.remove(keys[r]); keys[r] = k; known.put(k, r); int[] px = new int[256]; int j = 0;
    for (int i = 0; i < 256; i++) { float t = i / 255f; while (j < at.length - 2 && t > at[j + 1]) j++; float a = at.length < 2 || at[j + 1] <= at[j] ? 1 : Math.max(0, Math.min(1, (t - at[j]) / (at[j + 1] - at[j]))); int p = cols[j], q = cols[Math.min(j + 1, cols.length - 1)]; px[i] = lerp(p >>> 24, q >>> 24, a) << 24 | lerp(p >> 16 & 255, q >> 16 & 255, a) << 16 | lerp(p >> 8 & 255, q >> 8 & 255, a) << 8 | lerp(p & 255, q & 255, a); }
    gl.glActiveTexture(GL20.GL_TEXTURE1); gl.glBindTexture(GL20.GL_TEXTURE_2D, ramps); gl.glTexSubImage2D(GL20.GL_TEXTURE_2D, 0, 0, r, 256, 1, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, bytes(px)); return (r + .5f) / ROWS;
  }
  private static int lerp(int a, int b, float t) { return Math.round(a + (b - a) * t); }
}
