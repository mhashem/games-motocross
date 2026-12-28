package mudbeast;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import org.jbox2d.callbacks.ContactImpulse;
import org.jbox2d.callbacks.ContactListener;
import org.jbox2d.collision.Manifold;
import org.jbox2d.collision.shapes.CircleShape;
import org.jbox2d.collision.shapes.EdgeShape;
import org.jbox2d.collision.shapes.MassData;
import org.jbox2d.common.Vec2;
import org.jbox2d.dynamics.Body;
import org.jbox2d.dynamics.BodyDef;
import org.jbox2d.dynamics.BodyType;
import org.jbox2d.dynamics.FixtureDef;
import org.jbox2d.dynamics.World;
import org.jbox2d.dynamics.contacts.Contact;
import org.jbox2d.dynamics.contacts.Grip;
import org.jbox2d.dynamics.contacts.Tyre;

/** The tyre alone, in a rig, held at a steady speed and slip on every ground. The same as tools/tyres.mjs, which wrote the browser's numbers to tests/data/tyres.txt; tests/data.test.mjs holds those against the curve itself. */
final class TyreRig {
  private static final double LOAD = 28, H = 1 / 120.0, R = .368;
  static double most;
  static double hold(Phys b, int ground, double mu, double slip, double speed, int steps) {
    double m = 200, P = 0, N = 0; final double[] sum = new double[2]; final Grip grip = b.hold[ground]; final float friction = (float) mu; World world = new World(new Vec2(0, (float) (-LOAD / m))); Body floor = world.createBody(new BodyDef()); BodyDef d = new BodyDef(); d.type = BodyType.DYNAMIC; d.bullet = true; d.allowSleep = false; d.position = new Vec2(0, (float) (R + .01 - LOAD / b.tyre[0])); Body w = world.createBody(d);
    EdgeShape e = new EdgeShape(); e.set(new Vec2(-100, 0), new Vec2(100, 0)); floor.createFixture(e, 0); CircleShape c = new CircleShape(); c.m_radius = (float) R; FixtureDef f = new FixtureDef(); f.shape = c; f.density = 1; w.createFixture(f); MassData md = new MassData(); md.mass = (float) m; md.I = 1e4f; w.setMassData(md); w.m_tyre = new Tyre(b.tyre[0], b.tyre[1], b.tyre[2] / 1000, b.tyre[3]);
    world.setContactListener(new ContactListener() { @Override public void beginContact(Contact k) {} @Override public void endContact(Contact k) {} @Override public void preSolve(Contact k, Manifold o) { k.setFriction(friction); k.m_grip = grip; } @Override public void postSolve(Contact k, ContactImpulse i) { sum[0] += i.tangentImpulses[0]; sum[1] += i.normalImpulses[0]; } });
    double axle = slip == 1 ? 0 : speed, face = slip == 1 ? speed : slip > 0 ? speed / (1 - slip) : speed * (1 + slip); most = 0;
    for (int i = 0; i < steps; i++) { w.setLinearVelocity(new Vec2((float) axle, w.getLinearVelocity().y)); w.setAngularVelocity((float) (-face / (R - LOAD / b.tyre[0] / 2))); w.m_tyre.start(H); sum[0] = sum[1] = 0; world.step((float) H, 8, 4); if (sum[1] > 0) most = Math.max(most, Math.abs(sum[0]) / sum[1]); if (i >= steps - 60) { P += sum[0]; N += sum[1]; } }
    return P / N;
  }
  static void all(String file) throws Exception {
    double[] MU = {Phys.HARD, Phys.GRASS, Phys.SNOW, Phys.ROCK, Phys.SCREE, Phys.MUD, Phys.SAND, Phys.ICE, Phys.BED, Phys.WOOD}; List<String> l = Files.readAllLines(Paths.get(file)); String[] z = l.get(0).split(" "); double worst = 0; String where = ""; int n = 0;
    for (int i = 1; i < l.size(); i++) { String[] p = l.get(i).split(" "); Phys b = null; for (Phys q : Phys.BIKES) if (q.id.equals(p[0])) b = q; int g = TeleFields.ground(p[1]);
      for (int j = 2; j < p.length; j++) { double got = hold(b, g, MU[g], Double.parseDouble(z[j]), 6, 240), off = Math.abs(got - Double.parseDouble(p[j])) / MU[g]; n++; if (off > worst) { worst = off; where = p[0] + " on " + p[1] + ", slip " + z[j]; } if (off > .01) Check.fail(String.format(Locale.ROOT, "tyre: %s on %s at slip %s holds %.4f here and %s in the browser", p[0], p[1], z[j], got, p[j])); if (most > MU[g] * 1.0001) Check.fail("tyre: " + p[0] + " on " + p[1] + " pushes " + most + " times its load, the ground holds " + MU[g]); } }
    if (n != Bikes.COUNT * 10 * (z.length - 2)) Check.fail("tyre: only " + n + " places in " + file); System.out.printf(Locale.ROOT, "%d slips on every ground agree with the browser; the furthest apart is %.3f%% of the grip: %s%n", n, worst * 100, where);
  }
}
