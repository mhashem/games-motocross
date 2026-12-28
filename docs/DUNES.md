# وحش الوحل: تطعيس (off-road dunes): design and architecture

First draft, 24 December 2026. A game of its own: the cars must not be merged into the motocross game (Mahdi, 27 Dec 2026). For now it lives only on the `offroad-dunes-draft` branch of the motocross repository, in [`dunes/`](../dunes); merged into `main` on 27 Dec and reverted the same minute. It moves to a repository of its own (see Splitting off).

![The cars, all drawn in code](img/dunes-cars.png)
![One car before upgrades, part-built and fully built](img/dunes-upgrades.png)
![Riding by day in the Riyadh red sands and by night on the red dune](img/dunes-play.png)

## The game in one paragraph

Side view, played sideways (landscape) on a phone. You drive a cartoon 4x4 up and over desert dunes (تطعيس): long climbs, a rounded crest, a steep slip face down the other side. Coins on the slopes and in the air pay for a garage where turbo, suspension, lift arms (مقصات) and tyres change both how the car drives and how it looks. Six maps inspired by Gulf dune areas and the Tuwaiq escarpment, some with stepped climbs (درج) that need upgrades, each with a day run, a night run with headlights, and an endless run that gets harder with distance. No ads.

## Principles

- **Every upgrade is felt on the next run and seen at once.** A bigger tyre is drawn bigger, a lift raises the body, a turbo adds a scoop, then a snorkel, then a light bar. A test proves that upgrades make the car faster and that the last dune needs one.
- **Original art, no brands.** Cars are drawn in code. Names use Gulf folk type words with invented names (see Names).
- **Logic apart from drawing.** The simulation has no DOM and no drawing, so the same code runs in Node tests and later on a server for multiplayer.
- **Landscape only.** If the phone is upright, the whole game is turned sideways in code, so it also works inside apps that don't rotate.

## Files

| File | What it holds |
| --- | --- |
| `dunes/index.html` | Screens and styles |
| `dunes/src/app.js` | Screens, landscape layout, touch and keys, saving, garage, sound, main loop |
| `dunes/src/data/cars.js` | `CARS`: every car's size, mass, power, grip, suspension and colours |
| `dunes/src/data/upgrades.js` | `UPGRADES`, prices, and `computeStats(car, levels)`, the one place that turns a car and its upgrades into physics numbers |
| `dunes/src/data/maps.js` | `MAPS`: dune sizes, slopes, sand softness, colours, rewards, the final climb |
| `dunes/src/core/terrain.js` | `makeCourse(map, mode)`: the course as a height list, coins and flags, from a seed |
| `dunes/src/core/sim.js` | `createSim(...)`: planck.js world, car, engine, sand drag, flips, coins, flags, finish |
| `dunes/src/render/car.js` | `drawCar`: body styles, wheels, arms, springs, upgrade parts, driver |
| `dunes/src/render/scene.js` | Sky, far dunes, sand, coins, flags, sand spray, night and headlights, camera |
| `dunes/tests/` | Node tests: upgrades, names, fixed courses, an automatic driver on the maps |
| `../planck.min.js` | planck.js 1.3.0 (Box2D in JavaScript, MIT), shared with the motocross game |

No build step. Scripts load in this order and share one global, `DUNES`:

```
planck.min.js → data/* → core/terrain.js → core/sim.js → render/* → app.js
```

## Architecture

```
            data (cars, upgrades, maps)
                      │  computeStats()
                      ▼
  input ──► core/sim.js ◄── core/terrain.js (course from a seed)
 (4 bools     │ fixed 1/120 s steps
  per step)   ▼
           state()  ──►  render/scene.js + render/car.js  ──► canvas
           events() ──►  app.js (sound, toasts, coins, saving, end screen)
```

- `core` never reads the screen, the clock or `Math.random`. Given the same course, stats and inputs it produces the same run. That is what a replay, a ghost or a server needs.
- `render` reads `state()` only. Particles (sand spray, smoke) are drawing-only and may use random numbers.
- `app` owns everything about the device: screens, layout, touch, sound and saving.

## Data model

**Car** (`cars.js`): `id`, `name`, `style` (body drawing: `pickup`, `short`, `suv`, `long`, `wide`), `price`, `body` (length, height, wheelbase, wheel radius, lift in metres), `mass` (kg), `torque` (N·m at the wheels), `vmax` (m/s), `grip`, `air` (tilt strength), `susp` (spring Hz, damping, travel), `look` (colours). A car is one object; adding the remaining 13 cars of the planned 20 is data only.

**Upgrade** (`upgrades.js`): `id`, Arabic `name`, short `what`, `price` per level (5 levels). Price is multiplied by `1 + carPrice / 4000`.

| Upgrade | Per level | Seen on the car |
| --- | --- | --- |
| تيربو (turbo) | +16% torque, +6% top speed | Hood scoop (1), snorkel (3), roof light bar and longer headlight beam (5), smoke and whistle when on the gas |
| مساعدات (suspension) | 4% softer springs, more damping, more travel, +9% tilt control, slight flotation | Spring colour goes grey, blue, green, yellow, orange, red |
| مقصات (lift arms) | Body 8.5 cm higher, 5 cm more travel each way | Body rises, longer arms show under it |
| كفرات (tyres) | 7.5% bigger, +5% grip, less sand drag; re-geared so pulling power stays | Bigger tyres with more, deeper knobs |

`computeStats(car, levels)` returns the numbers the simulation uses. The garage bars (قوة، سرعة، مسكة، رفعة، ثبات) come from the same numbers, on fixed ranges so cars compare honestly.

**Map** (`maps.js`): `id`, `name`, `place`, `seed`, number of `dunes`, height range `h`, windward `slope` at the start and end (degrees), `lee` slope, `gap` between dunes, flag spacing `cpEvery`, sand softness `soft`, sand friction `sandGrip`, `reward`, star `time`, optional `finale` (one giant climb), and colours for sand and for day and night sky.

## Physics

- Metres, seconds, y up. Gravity 12.5 m/s² (a little more than Earth for snappier jumps). Fixed step 1/120 s.
- The ground is a height list, one point every 0.5 m, built into 80 m chain pieces. The endless road builds ahead and deletes pieces far behind.
- A dune is a flat gap, a cosine climb whose steepest point matches the map's slope, a short crest, and a steeper slip face down.
- The car is a box body, a roof sensor, and two wheels on spring joints with limits (Box2D `WheelJoint`). Both wheels are driven: four-wheel drive, drawn as two wheels.
- Spring stiffness comes from the car's weight: at rest each spring sinks about a third of its travel, whatever the car weighs. (The first draft used one fixed spring frequency, which left heavy cars sitting on their bump stops with the wheels pushed up into the body; a test now checks every car at rest.)
- Soft sand drags each wheel that touches it; flotation from tyres and suspension reduces the drag.
- Leaning (back, forward) is strong in the air and weak on the ground.
- A flip is the roof touching sand, or lying upside down for 0.6 s. Seven seconds without progress counts as stuck (the dune is too steep for this car).

## Maps

| Map | Inspired by | Dunes | Steepest climb | What it asks |
| --- | --- | --- | --- | --- |
| رمال الرياض الحمرا | Red sands near Riyadh, Saudi Arabia | 10, 3 to 9 m | 24° | Learning; the starter car finishes |
| التل الأحمر | Big Red, UAE | 12, 6 to 16 m | 30° | Speed, landings and airtime |
| رمال وهيبة | Wahiba Sands, Oman | 14, 8 to 22 m | 35°, softest sand | Momentum; tyres help |
| حافة طويق | Tuwaiq escarpment, Saudi Arabia | 9 dunes, stepped climbs every 3 dunes, then 6 steps up to 0.72 m | steps | The last steps need tyres level 2 and lift arms level 2 |
| تل مرعب | Tal Moreeb, Liwa, UAE | 8 dunes, then one 90 m climb at 35° | 35° | The final climb needs at least turbo level 2 |
| الدرج الكبير | Tuwaiq escarpment, Saudi Arabia | 10 dunes, steps every 2, then 8 steps from 0.75 to 1.1 m | steps | The big steps need turbo, tyres and arms at level 3 |

Each has day and night. Shapes are made up from a seed; only the colours and the idea come from the real places.

**Stepped climbs (درج):** short steep risers (62°) with flat landings, a flag just before each flight. A riser close to the tyre's radius stops the car unless it has bigger tyres (to roll onto the edge), lift arms (so the body doesn't catch on the edge) and torque. Measured with the starter car on four steps of one height: up to 0.45 m any car gets up; 0.6 m needs tyres 2 and arms 2; 0.75 m also turbo 2; 0.9 m and above needs tyres 4, arms 3 and turbo 3. The endless road adds a flight of steps every fifth piece after 600 m, taller with distance.

## Modes and coins

- **Level (day or night)**: reach the checkered flag. Stars: finish, beat the target time, no flips. A flip returns you to the last flag. First finish pays the map's reward (night x1.5), later finishes 30%.
- **تطعيس حر (endless)**: dunes get taller and steeper with distance. A flip or getting stuck ends the run. One coin per 50 m on top of what you collect. Best distance saved per map.
- **Airtime**: when all wheels leave the sand for 0.8 s or more and the car lands upright, it pays `round(2.6 × seconds^1.9)`: 2 for 0.8 s, 6 for 1.5 s, 15 for 2.5 s, 36 for 4 s. A counter shows the time and the pay while you fly.
- **New distance bonus**: the first time you reach 100, 250, 500, 750, 1000, 1500, 2000 m and so on (up to 10,000) on a map, in any mode, you get half the distance in coins (1000 m pays 500).
- Coins you collect are kept even if you quit mid-run.
- A new player starts with 2000 coins for now, so the garage can be tried at once. Saves from the first draft are topped up to 2000 once.

## Controls and screen

- Landscape only. Right side: gas (largest), brake that becomes reverse when stopped. Left side: lean back, lean forward. Keyboard: arrows or WASD, `R` restarts, `Esc` pauses.
- If the phone is held upright, the game draws itself turned 90° so it appears sideways when the phone is turned. Installed as a web app (`manifest.json`), it locks to landscape. The full-screen button also asks the browser to lock landscape where allowed (Android Chrome).
- Drawing resolution drops a step if frames run long.

## Saving

`localStorage.dunebash`, one JSON object, separate from the motocross save.

| Key | Content |
| --- | --- |
| `v` | Save version (1) |
| `c` | Coins |
| `car` | Chosen car |
| `own` | Owned cars |
| `up` | Upgrade levels per car: `{turbo, susp, arms, wheels}` |
| `lv` | Per map and time of day (`riyadh-d`, `riyadh-n`): `m` stars as bits, `t` best time |
| `en` | Best endless distance per map |
| `far` | Best distance reached per map in any mode, for the distance bonus |
| `g2k` | The 2000-coin start was applied |
| `snd` | Sound on or off |

## Ready for multiplayer later

- Courses come from a seed, so every player gets the same dunes with no download.
- The simulation is deterministic for one machine and one build: same inputs, same run. A race can be checked by replaying inputs (4 bits per step).
- Plan for racing: each player simulates their own car locally; others are shown from snapshots of `state()` (position, angle, wheels) sent a few times a second, as the motocross game already does with ghosts. Cars do not collide, so there is no need for lockstep physics.
- Cross-device exact replay would need fixed-point or a native core; ghosts and live racing don't.

## Native route: Java and libGDX (chosen 26 Dec 2026)

The motocross game is now Java with libGDX in its `native/` folder: our own core (`native/core`, no libGDX), Box2D as plain Java (`native/physics`, jbox2d), and a canvas-like drawing surface (`core/G`). The dunes game uses the same kind of stack in its own repository, sharing the general parts as a library (see Splitting off), not living inside the motocross code. The web draft stays the place to design and tune it until the port starts.

How each part of this draft gets there:

| Part | Files | Into Java | Why |
| --- | --- | --- | --- |
| Cars, upgrades, maps | `src/data/*.js` | **As data.** Keep the JS as the source and generate Java from it, as PR 2 does for `levels.js` | Plain numbers and names; one source means no drift |
| Upgrade maths, airtime pay, distance bonuses | `computeStats`, `airPay`, `MILES` | **Port line for line** | A few pure functions |
| Course generator | `src/core/terrain.js` | **Port line for line**, then check point by point against the browser (a golden file, as PR 2 does with 140 tracks) | Pure maths; the seeded random generator works the same with Java `int` arithmetic, so every player gets the same dunes |
| Simulation | `src/core/sim.js` | **Port**, with one change | jbox2d has the same chain ground, wheel joint, motor, sensor and contact events. Its wheel joint has **no travel limits**, so the suspension needs bump-stop forces, as the Java motocross engine already does. The spring formula carries over |
| Car and scene drawing | `src/render/car.js`, `scene.js` | **Port, almost line for line** | `core/G` has the same calls: paths, curves, arcs, ellipses, gradients, layers and blend modes (for the night and headlights) |
| Screens, garage, touch, sound, saving | `index.html`, `src/app.js` | **Rebuild** in the native screen code | HTML and CSS have no Java equivalent; PR 2 already has screens, Arabic text, sound and saving to build on |
| Tests | `tests/*.mjs` | **Rebuild** as Java tests with the same checks, plus the shared golden file for courses | The Java automatic rider in PR 2 is the model |

Two things will differ from the browser: jbox2d uses 32-bit floats where planck uses 64-bit, so a ride is not identical across the two (courses are), and car feel needs one tuning pass after the port. Neither matters for ghosts or live racing, which send positions, not inputs.

By size of the draft's code: data and the course generator are about a fifth and move cheaply; the simulation about an eighth; drawing about a quarter, ported closely; screens and tests the remaining two fifths, rebuilt.

## Splitting off into its own repository

The dunes game is a game of its own (Mahdi, 27 Dec 2026), so it leaves the motocross repository. Nothing is moved until Mahdi picks the repository and its name.

**What moves.** Everything this draft added, with its history (`git subtree split --prefix dunes` keeps the commits): `dunes/` (game, data, tests), this file and its three pictures, the `npm run dunes` script, and the CI step that runs the dune tests. The motocross repository keeps none of it, and its `main` already has none of it since the revert.

**How the browser draft keeps its physics library.** Today `dunes/index.html` loads `../planck.min.js` from the motocross repository's root, which has since moved to `web/`. The new repository gets its own copy, `web/vendor/planck.min.js` (planck.js 1.3.0, MIT, byte for byte the file published on npm), with its licence beside it. No build step, as now.

**What Java code both games share, and how.** The general parts of the motocross `native/` folder are not about motorcycles:

| Shared part | Today in the motocross repository | Used by the dunes game for |
| --- | --- | --- |
| Box2D in Java | `native/physics` (jbox2d) | Chain ground, wheel joints, sensors |
| Drawing surface | `core/G`, `gdx/GlCanvas`, `gdx/Stage` | Cars, dunes, night, the garage |
| Arabic text | `core/Arabic`, `native/fonts`, the font tool | Every screen |
| Sound maker | `core/Synth` | Engine, turbo whistle, coins |
| Saving, platform glue | `core/Save`, the `Game.Host` idea, `android/`, `desktop/` shells | Same jobs |
| Build and CI | Gradle setup, Android signing, release branches to Netlify | Same release flow |

Three ways to share them, with a lean:

| Way | For | Against |
| --- | --- | --- |
| **A shared library repository** (for example `games-kit`), published as Maven packages on GitHub Packages, each game pinning a version | One copy; a fix reaches every game when it updates; fits a studio with several games at once; GitHub Packages already holds the motocross apps | The parts must first be lifted out of the motocross code into their own package, and released before a game can use a change |
| Copy the parts into each game once | Fastest start; each game free to change them | Copies drift apart; a fix has to be made twice or more |
| Git submodule | One copy without publishing | Easy to get wrong when cloning and in CI |

Lean: start the dunes repository with a one-time copy, so the port is not held up, and lift the shared parts into the library repository when the second game needs a change in them. The motocross game moves to the library at the same time, so both end on one copy.

**Decision for Mahdi:** a repository of its own (recommended), and its name. Names that follow `games-motocross` and `games-airplane`: `games-dunes` (recommended), `games-tatees`, or `games-offroad` (could be mistaken for Red Clay Run, see below).

## Next to Red Clay Run 2D

Mahdi's other off-road game, Red Clay Run (3D, repository `games-redclay`), is getting a 2D version from a specification written on 28 Dec 2026. The two are different games:

| | This dunes game | Red Clay Run 2D |
| --- | --- | --- |
| Look | Cartoon, drawn in code, Gulf dunes by day and night | Realistic, red clay jungle track |
| Cars | Seven invented cartoon 4x4s, upgraded in a garage | Four trucks with real published figures (gears, power, weights) |
| Play | Arcade: coins, airtime, distance bonuses, step climbs | Slow simulation: gear choice, tyre pressure, diff lockers, axles that break |
| Physics | planck.js (Box2D) with two wheels in side view | A hand-written solver with four wheels on two strips of ground |
| Audience | Gulf and Arab players, Arabic | Off-road fans |

Little code can be shared as it is: the physics, the car model and the feel differ on purpose. What carries over is the way of working (data files, a seeded course, an automatic driver in tests, landscape touch controls), and possibly the 2D drawing helpers once both games move to Java. Its name should not suggest Red Clay Run either, which is why `games-offroad` is a weaker choice than `games-dunes`.

## Names

Following the nickname research (24 Dec 2026): most off-road models have no folk nickname in the Gulf, and the well-sourced folk words still point to a specific model. So each car uses a Gulf type word with an invented name: شاص الصقر, ربع الرمال, جيب الغزال, ونيت العنيد, جيب الذيب, جيب الطويل, العريض. Names of real people and brand-derived words (such as جمس) are avoided. All are marked `nameStatus: 'draft'` until someone from the Gulf reviews them. A test fails if a car name contains a brand word.

## Testing

`npm run dunes` (also on GitHub with the rest of CI), no browser needed:

- every upgrade level improves its number and costs more;
- car ids are unique, one car is free, no name contains a brand word;
- each map's course is identical every time;
- an automatic driver finishes the first map with the starter car;
- on Tal Moreeb the starter car is stopped by the final climb and turbo level 2 gets up it;
- every car, stock and fully built, rests on its springs rather than its bump stops;
- Tuwaiq stops the stock car at its last steps and lets tyres 2 and arms 2 through; the Big Steps stop level 2 and let level 3 through;
- airtime pays more the longer you fly, and a fast car earns some on the red dune;
- a fully upgraded car is faster than the stock one;
- the endless road keeps growing past 1500 m with a bounded amount of ground in memory.

Not yet tested: a real phone, touch in a real browser, and real players. The screens were checked by drawing frames in Node and by clicking through every screen in a simulated page.

## Open questions

1. **Name of the game.** «وحش الوحل: تطعيس» is a working title. A separate name (for example «وحش الرمل») may sell better in the Gulf.
2. **Steps look.** The steps are sand-coloured ledges with a dark edge. Should they look like rock (limestone) instead?
3. **Car list.** 7 of the planned 20 cars are in. Which body types and how many pickups versus SUVs?
4. **Gulf review of names**, and of words in the interface (the draft mixes Gulf words like تطعيس with Levantine phrases).
5. **Economy.** Coins per run and upgrade prices are first guesses. One full car costs about 11,000 coins.
6. **Flip penalty.** Levels send you back to the last flag; endless ends the run. Should endless keep three lives like the motocross game?
7. **Repository name.** The game gets its own repository; its name is still open (see Splitting off).
8. **Multiplayer shape**: ghost races (no server) first, or live races?
