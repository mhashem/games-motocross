# Testing

GitHub Actions runs all of this on every push and pull request (`.github/workflows/ci.yml`), and once a week.

| Job | Command | What it proves |
| --- | --- | --- |
| Level data | `npm run check` | 100 levels, ten per world; names, target times and piece sizes are valid; no two levels are alike; help only goes down; star gates can be passed; the mountain has not changed under players' feet; the trails use known pieces |
| Touch tests | `node tests/ui.mjs chromium` (also `webkit`, `firefox`) | Every screen fits seven screen sizes, from 320x568 to a tablet, and riding, stars, saving, old saves, codes, drawing, garage, endless and mountain work. WebKit is the engine inside Safari. Also: a paused ride stands perfectly still in every mode; two and three real fingers, sliding between buttons, pausing with the gas held (Chromium); and 30,000 careless touches |
| Levels | `npm run ride` | An automatic rider finishes each of the 100 levels with each of the eight bikes (the first three with every seed, the newer five once) |
| Mountain | `npm run ride:mountain` | It finishes all 80 camps with each of the first three bikes, and each part with one of the newer five |
| Endless | `npm run ride:endless` | Distance keeps growing for 20 minutes a run, and old track is cleared from memory |
| Mountain trails | `node tests/ride.mjs trails` | Which bikes get up each trail, and which never do in as many honest tries: exactly what the card shows |
| Test bench | `node tests/ride.mjs bench` | Every bike on the same made-up roads: speed, braking, climbs, mud, sand, rocks, air. The numbers must be those in `native/tests/data/bench.txt`; the Java bench agrees with them and checks the order of the bikes ([BIKES.md](BIKES.md)) |
| Suspension | `node tests/suspension.mjs` | Landings from 0.3 to 4 m, on the nose and the tail, rest, bumps, waves, a rocky climb, energy, and the same rides at 60, 120 and 240 steps a second, on every bike in both games, held against baseline v0. The reason for each limit is next to it in the file. The physics before issue #21 fails more than 200 of its checks ([SUSPENSION.md](SUSPENSION.md)) |
| Rider | `node tests/rider.mjs` | The rider's weight: load moved between the wheels against the simple formula, turning in the air that nothing changes but the help, balance point on the rear wheel, steepest climb leaning back, straight and forward, landings, and controls no slower than in v1. In both games; the physics before issue #22 fails 85 of its checks, 21 of them on how the bike turns in the air, the others because it had no rider to look at ([RIDER.md](RIDER.md)) |
| Tyres | `node tests/tyres.mjs` | Starts, full brakes and rolling out on eight grounds, a mud climb with the gas let go in between, a climb too steep in sand, rolling back: slip costs hold and hold comes back, no push beyond the load, no brake that pushes backwards, no wheel that trembles at rest, a start no harder than in v2. In both games; the physics before issue #23 fails 206 of its checks: 118 because spinning cost no hold, wasted more work or hung on chance, 64 because wheels rolled without resistance, and 24 because it had no such help or slip to look at ([TYRES.md](TYRES.md)) |
| Sounds of the ride | `node tests/sounds.mjs` | 336 rides in each game, held against the telemetry of the same ride: each sound starts within a frame of what causes it, tyres are silent in the air, a landing is one sound, and both games hear the same ([SOUNDS.md](SOUNDS.md)) |
| Tyre in its rig | `npm run check`, `Check tyre` | One wheel at a steady slip, 12 slips on ten grounds for eight bikes: it follows the curve, and both games agree within 1% (measured: 0.03%) |
| Levels for the quad | `node tests/ride.mjs fit`, `Check fit` | How well the quad suits each level and each part of the mountain, measured again and held against [`web/fit.js`](../web/fit.js). The eight motorcycles must still finish everything ([BIKES.md](BIKES.md#what-suits-it)) |
| Steepest climbs | `node tests/ride.mjs climb`, `Check climb` | Every vehicle on eight grounds, from a standstill and with a run-up, the quad with two and with four driven wheels: 4x4 must be at least 3 degrees steeper on mud, sand and stones, and steeper than every motorcycle |
| The quad | `node tests/quad.mjs` | Four driven wheels against two with the same buttons: up where two dig in, torque shared and not doubled, no unknown force, both axles at one speed, switching without a jerk, out of the mud at the touch of the button, weight, sag, landings, and no motorcycle with a driven front wheel. In both games. `--broken none` and `--broken twice` spoil the recording to show that the checks fail then (5 and 1 of them) |
| Ten minutes | `node tests/ride.mjs long`, `Check long` | Every step of ten minutes on every bike: no broken number, no wheel out of its place, no unknown force; the same with 228 drops of each bike in every position; and a bike entry from before issue #21 still rides. The rides are the same on every run: each starts in a page that has not moved yet, and the `mark` in the output, a sum over all places and speeds, must come out the same when all eight are ridden once more in the other order. Between two browser versions the marks may differ, because they may round a sine differently. To search other rides: `node tests/ride.mjs long --seeds 20 --first 1`, `Check long 1/1 20` |
| Telemetry | `node tools/telemetry.mjs check` | 22 fixed rides on every bike are the same as in the current baseline, step for step; Java and the browser agree within written tolerances; no energy comes from an unknown force; no baseline file was changed ([TELEMETRY.md](TELEMETRY.md)) |
| Daily and drawn tracks | `npm run ride:extra` | A month of daily tracks, and at least 85% of random drawings, can be finished |

`npm run check` and `Check sound` (Java) also cover the engine sounds: same numbers in both games, the firing rate follows the rpm, the resonances stay, no clicks or clipping, silence when paused, muted or away; and the sounds of the ride: every ground has its own colour, the engine and the coin stay on top, listening takes no memory. Nobody has judged by ear in a test.

`Check fair` (Java) lets a rider in a hurry try each level up to 60 times on each bike: at least five of the eight bikes must beat the target time.

The 4x4 button has touch tests in both games: three screens, up to three fingers, sliding over it, none on a motorcycle, the keyboard, kept in the save, saves and codes from before it.

The Java game has the same checks without a screen: `cd native && ./gradlew :tests:run --args=play` runs the whole app, with pause and finger cases, the result of a ride on seven screens, kept records, and 72,000 careless touches. It also opens the game and rides 80 times, most of them with one piece of a picture in each frame, while leaving, touching, turning and losing the graphics memory: no frame may finish more than two pictures, and the first screen and the ride must be drawn exactly as when everything is made at once.

`native/tests/phone.sh` plays the real app on emulated phones. While the game opens it presses the home key after 0.2, 0.5, 1, 1.5, 2 and 3 seconds, turns the phone, and changes the theme of the phone; the same process must still be there and finish opening. It fails if one frame of opening takes 3.5 seconds or more, because Android's pause would then close the game (libGDX waits 4). It prints both times for each opening; the game before issue #36 took 3 to 10 seconds in one frame on the same phones.

## The automatic rider

`tests/bot.js` plays through the same controls as a person, at full computer speed. It picks a new pace after each fall and makes mistakes on purpose, from fixed seeds, so a failure can be repeated. For one level:

```
node tests/ride.mjs levels --only 44-44 --seeds 5
```

It shows that a track can be finished and where riders keep falling. It does not show whether a level is fun, or how hard it feels to a person.

When a touch test fails on GitHub, the run page has a picture of the screen under Artifacts.
