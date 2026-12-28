# وحش الوحل (Mud Beast)

![CI](https://github.com/mhashem/games-motocross/actions/workflows/ci.yml/badge.svg)

A 2D motocross game with rigid-body physics and no ads. It runs in the browser (`web/`) and as a native app for Android and desktop, written in Java with libGDX ([native/](docs/NATIVE.md)).

## Run

Open `web/index.html`, or serve the folder to try it on a phone in the same network:

```
python3 -m http.server 8000 -d web
```

## Modes

- **Levels**: 100 levels in 10 worlds, three stars each (finish, beat the time, no falls).
- **Endless**: three helmets, collect coins; gets harder with distance, with day and night. A lost helmet comes back every 1000 m.
- **Mountain**: 8 parts x 10 camps, progress saved at each camp.
- **Extra tracks**: a new track every day, draw your own, and challenge codes that carry a ghost rider.
- **Garage**: coins buy paint only; it never changes how a bike rides.

## Documentation

- [Architecture](docs/ARCHITECTURE.md): how the parts fit, engine interface, physics, saving, share codes
- [Design](docs/DESIGN.md): principles, look, controls, screens, difficulty
- [Specification](docs/SPEC.md): every rule and number in the game
- [Bikes](docs/BIKES.md): the real classes, their sources, and how each bike rides
- [Native app](docs/NATIVE.md): the Java version, how to build it, and what CI checks
- [Releases](docs/RELEASES.md): how a version goes out, to Netlify too
- [Testing](docs/TESTING.md): what is tested and how to run it
- [Telemetry](docs/TELEMETRY.md): recording and comparing what the physics does, step by step

## Folders

One repository holds every version, so a new level reaches all of them.

| Folder | What it holds |
| --- | --- |
| `web/` | The browser game: `index.html` (screens, saving, modes), `engine.js` (tracks, physics, scenery), `parts.js` (springs, fans, elevators), `bikes.js`, `physics.js` (how each bike rides), `suspension.js` and `weight.js` (springs, tyres, the rider's weight), `sound.js` and `ears.js` (all sounds), `bikeart.js`, `quadart.js`, `rider.js`, `levels.js`, and planck.js 1.3.0, a JavaScript port of the Box2D physics engine (MIT) |
| `native/core`, `native/physics`, `native/gdx` | The same game in Java, shared by every native version |
| `native/android` | The Android app |
| `native/desktop` | The Mac app (also Windows and Linux) |
| `tests/` | Data checks, touch tests and the automatic rider for the browser game |
| `telemetry/` | Recorded rides that the physics must repeat: the baselines |
| `tools/` | Copy levels from `web/` to Java, pack builds, publish |
| `docs/` | Architecture, design, specification, testing, releases |

Tracks are text: pieces separated by `|`, each a name and its numbers, for example `flat 20|jump 80|cp|mud 40 2`. `cp` is a checkpoint flag. The pieces are listed in `PIECE` in `web/engine.js`.

Progress is stored in the browser under the `localStorage` key `mudbeast`. Keep its existing fields readable when changing it, or players lose their progress.

## Test

```
npm ci && npx playwright install chromium
npm test
```

[docs/TESTING.md](docs/TESTING.md) has the details. Not yet tested on a real iPhone.
