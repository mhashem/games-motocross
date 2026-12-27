# وحش الوحل (Mud Beast)

![CI](https://github.com/mhashem/games-motocross/actions/workflows/ci.yml/badge.svg)

A 2D motocross game for the phone browser: canvas drawing, rigid-body physics, no build step and no ads.

## Run

Open `index.html`, or serve the folder to try it on a phone in the same network:

```
python3 -m http.server 8000
```

## Modes

- **Levels**: 100 levels in 10 worlds, three stars each (finish, beat the time, no falls).
- **Endless**: three helmets, collect coins; gets harder with distance, with day and night. A lost helmet comes back every 1000 m.
- **Mountain**: 8 parts x 10 camps, progress saved at each camp.
- **Extra tracks**: a new track every day, draw your own, and challenge codes that carry a ghost rider.
- **Garage**: coins buy paint only; it never changes how a bike rides.

## Off-road dunes (draft)

A second game, «وحش الوحل: تطعيس», lives in [`dunes/`](dunes): cartoon 4x4s on Gulf dunes, with an upgrade garage. See [docs/DUNES.md](docs/DUNES.md).

## Documentation

- [Architecture](docs/ARCHITECTURE.md): how the parts fit, engine interface, physics, saving, share codes
- [Design](docs/DESIGN.md): principles, look, controls, screens, difficulty
- [Specification](docs/SPEC.md): every rule and number in the game
- [Testing](docs/TESTING.md): what is tested and how to run it

## Files

| File | What it holds |
| --- | --- |
| `index.html` | Screens, controls, sound, saving, codes, game modes |
| `engine.js` | Track building, physics, camera, scenery, water and mud, end photo |
| `parts.js` | Springs, fans, hammers, elevators and the other moving parts |
| `bikes.js` | The three bikes, rider and paint colours, all drawn in code |
| `levels.js` | `LEVELS`, `WORLDS`, `PIECES` (random track pieces by difficulty) and `MOUNTAIN` |
| `planck.min.js` | planck.js 1.3.0, a JavaScript port of the Box2D physics engine (MIT) |
| `tests/` | Data checks, touch tests and the automatic rider |

Tracks are text: pieces separated by `|`, each a name and its numbers, for example `flat 20|jump 80|cp|mud 40 2`. `cp` is a checkpoint flag. The pieces are listed in `PIECE` in `engine.js`.

Progress is stored in the browser under the `localStorage` key `mudbeast`. Keep its existing fields readable when changing it, or players lose their progress.

## Test

```
npm ci && npx playwright install chromium
npm test
```

[docs/TESTING.md](docs/TESTING.md) has the details. Not yet tested on a real iPhone.
