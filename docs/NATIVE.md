# The native game (Android, Mac, Windows, Linux, later iOS)

The same game as the browser version in `web/`, written in Java. libGDX opens the window, reads touches and plays samples; everything else is our own code, shared by all platforms.

```
native/
  physics/   Box2D in plain Java (jbox2d), kept as source, with soft tyres that slip added (Tyre.java, Grip.java)
  core/      the game: tracks, engine, drawing, screens, sounds, saving. No libGDX, no Android
  gdx/       App (libGDX side), Stage and GlCanvas (drawing on the graphics chip)
  android/   MainActivity, icon, manifest     desktop/  window for Mac, Windows, Linux
  tests/     automatic rider and phone script assets/   letter pictures, made by tools/bake-fonts.py
```

## How the parts meet

- `core/G` is a drawing surface in the style of the web canvas. `gdx/GlCanvas` turns its paths into triangles; shapes with holes are cut out with the stencil buffer. The core never sees OpenGL.
- `core/Game` is every screen and mode. A platform calls `frame`, `touch`, `key`, `back` and `hidden`, and supplies `Game.Host` (load, save, share, clipboard, date, quit).
- Physics runs at a fixed step of 1/120 s, so a ride is the same on a slow and a fast phone.
- If Android takes the graphics memory away in the background, `Stage` notices on the next frame and draws every picture again.
- Pictures are made in short pieces (`View.make`, `View.slice`, `Bikes.piece`). When Android wants to pause the game it waits for the drawing thread, and libGDX closes the game itself if that takes 4 seconds. So the drawing thread stops after the piece at hand as soon as Android asks (`MainActivity.onPause`, `Game.hurry`), and after a second in any case; the title is shown until all is ready. Keep a piece well under half a second on a slow phone, and never make a new kind of picture in one go while the game opens or a ride loads. Pictures that are only sums are computed ahead on a second thread.
- `android:configChanges` lists every change we handle without a new screen, also `assetsPaths`: Android 12 and later send it when the look of the whole phone changes (a new wallpaper, or shortly after a phone starts), and would otherwise throw the screen away and open the game again.
- Letters are distance fields: sharp at any size from one small picture. `Arabic` joins the letters and puts them in reading order.

## One source for levels

`web/levels.js` is still the source. `node tools/export-data.mjs` writes `core/.../Data.java`; CI fails if they differ. `tests/data/golden.txt` holds 152 tracks as the browser builds them, and the Java tracks must match them point by point. `web/rider.js` is the source of the rider's drawing in the same way: the same command writes `RiderArt.java`. The poses are in `Rider.java`, by hand. `web/bikeart.js` becomes `BikeArt.java` too; `web/quadart.js` becomes `QuadArt.java` and `web/fit.js` becomes `Fit.java` in the same way; `quad()` and `flag()` live twice, in `web/bikes.js` and `Bikes.java`: change both. `Art.java` draws the steps of all of them. `web/physics.js`, how each bike rides, becomes `Phys.java`. The bikes' moving parts are in `ride()` of `web/bikes.js` and again in `Bikes.java`: change both.

After changing a track rule in `web/engine.js`, make the same change in `Track.java` and run `node tools/golden.mjs`.

## Physics

`Engine.java` has the same step as `web/engine.js`: change both. Then `node tests/ride.mjs bench --write` writes the browser's bench to `tests/data/bench.txt`, and `Check bench` compares Java with it and checks who is better at what. See [BIKES.md](BIKES.md).

The suspension is in `Leg.java` and `suspend()`, the soft tyre in the library's `ContactSolver.java`; the browser has both in `web/suspension.js`: change both. See [SUSPENSION.md](SUSPENSION.md).

How the tyres hold and slip is in the library's `Grip.java`, `Tyre.java` and `ContactSolver.java` and in `left()` of `Engine.java`; the browser has it in `web/suspension.js` and `web/engine.js`: change both. `node tools/tyres.mjs` measures the browser's tyre in a rig and writes `tests/data/tyres.txt`; `Check tyre` compares Java with it. See [TYRES.md](TYRES.md).

The rider's weight is in `Weight.java`, the browser's in `web/weight.js`: change both. See [RIDER.md](RIDER.md). `node tools/poses.mjs` writes the poses of the drawn rider to `tests/data/poses.txt`, and `Check tracks` compares `Rider.java` with them.

Both games can record every step of the physics, and must ride the same rides alike: see [TELEMETRY.md](TELEMETRY.md). `Telemetry.java` does the same sums as `web/telemetry.js`: change both.

## Engine sound

`Motor.java` is the same code as `web/sound.js`, explained in [ARCHITECTURE.md](ARCHITECTURE.md). `node tools/sounds.mjs` writes `tests/data/sounds.txt` from the browser's version, and `Check sound` compares Java with it. Loops are made on a thread of their own, so neither drawing nor the loudspeaker waits; `Synth` mixes them with the other sounds. `Ears.java` and `Grit.java` are the sounds of the ride, the browser's `web/ears.js`: see [SOUNDS.md](SOUNDS.md).

`./gradlew :tests:run --args="sound out/wav"` measures the engines and writes a short ride of each to a WAV file (idle, all gears, gas shut, jump on the limiter, idle), a tour of all grounds and a ride through a level.

The app icon is drawn by the game itself: `node tools/icon.mjs` writes it for Android, the Mac, the store and the browser.

## Build

Needs Java 21; the phone app also needs the Android SDK.

```
cd native
./gradlew :android:assembleTrial      # android/build/outputs/apk/trial: put it on a phone
./gradlew :android:bundleRelease      # the file for Google Play; needs the MUDBEAST_* signing variables
./gradlew :desktop:run                # play on this computer
./gradlew :tests:run --args="levels 1/4 3"
```

The trial build is signed with `android/try.keystore`, which is public: never use it for the store. The app id `io.github.mhashem.mudbeast` can be changed until the first upload to Google Play, and never after it.

GitHub Actions keeps the newest build of every kind on the `builds` branch:

| File | For |
| --- | --- |
| `mud-beast-web.zip` | the browser; drop it on Netlify |
| `mud-beast.apk` | an Android phone |
| `mud-beast-unsigned.aab` | Google Play, after signing |
| `mud-beast-mac-apple.zip`, `mud-beast-mac-intel.zip` | a Mac |

If one kind fails to build, its last good file stays, and the list there says which commit each file came from. An APK that failed on the emulated phones is not kept.

## What CI proves

`.github/workflows/native.yml`: the automatic rider in Java (100 levels, mountain, endless, daily and drawn tracks, and which bikes get up the mountain trails); the test bench, compared with the browser's; the suspension, held against the first baseline; the engine sounds, by measurement; the APK builds, installs and is played on emulated Android 7 and Android 15 phones (start; leave, turn the phone or change its theme at eight moments while the game opens, and come back to the same game; menus, ride, turn the phone, leave and return, back button, a shared challenge); the desktop game is played on Linux; the Mac apps are packed. GitHub's Macs have no graphics chip, so the Mac app is only seen running on a real Mac.

Libraries are kept between runs, with a store of its own for each kind of job, because each needs others. If Maven Central still refuses a download ("429 Too Many Requests"), `tools/again.sh` waits and builds again; any other failure counts at once.
