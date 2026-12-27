package mudbeast;

/** How a world looks and feels. */
public final class World {
  public final String n, ground, tree; public final double dense, sun, clouds, grip, grav; public final boolean bare, rain, snow, lava, stars;
  public final int[] sky, fog, wave; public final int under; public final int[][] far, near, leaf, grass, soil, trail;
  /** Mountains: rock far under the road, and the sky at the top. */
  public boolean peak; public int deep; public int[] high; World peak(String deep, String... sky) { peak = true; this.deep = U.c(deep); high = U.cs(sky); return this; }
  World(String n, String ground, String tree, double dense, boolean bare, boolean rain, boolean snow, boolean lava, boolean stars, double sun, double clouds, double grip, double grav, int[] sky, String under,
      int[] fog, int[] a, int[] b, int[] c, int[] d, int[] e, int[] f, int[] g, int[] h, int[] i, int[] j, int[] k, int[] l, int[] wave) {
    this.n = n; this.ground = ground; this.tree = tree; this.dense = dense; this.bare = bare; this.rain = rain; this.snow = snow; this.lava = lava; this.stars = stars; this.sun = sun; this.clouds = clouds; this.grip = grip; this.grav = grav; this.sky = sky; this.under = U.c(under); this.fog = fog; this.wave = wave;
    far = new int[][] {a, b}; near = new int[][] {c, d}; leaf = new int[][] {e, f}; grass = new int[][] {g, h}; soil = new int[][] {i, j}; trail = new int[][] {k, l};
  }
}
