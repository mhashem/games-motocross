# Architecture

This page is about the browser game, in `web/`. The Android and desktop version is in [NATIVE.md](NATIVE.md).

A static page with no build step, server, account or runtime dependency apart from planck.js and two web fonts. Scripts load in this order and share plain globals:

```
planck.min.js  physics library        -> planck
rider.js       rider: parts, poses    -> RIDER
bikeart.js     five bikes as data     -> BIKEART
quadart.js     the quad as data       -> QUADART
physics.js     how each bike rides    -> PHYS
bikes.js       bikes, paint           -> BIKES
levels.js      tracks as data         -> LEVELS, WORLDS, PIECES, MOUNTAIN
parts.js       moving track parts     -> makeParts(helpers)
suspension.js  forks, shocks, tyres   -> LEG
weight.js      the rider's weight     -> WEIGHT
telemetry.js   recorder for tuning    -> TELE
engine.js      game core              -> makeEngine(api)
sound.js       engine sounds           -> SOUND
ears.js        sounds of the ride      -> EARS
index.html     app: screens, input, sound, saving, codes, modes, main loop
```

The engine knows nothing about screens, saving or modes. It asks the app for what it needs through `api`, and the app drives it through the object it returns. That split is what a native port would keep.

## The app calls the engine

| Call | What it does |
| --- | --- |
| `build(level)` | Builds the track, the physics world and the scenery, and puts the bike at the start |
| `update(dt, running)` | Advances physics, particles, water and camera |
| `draw(g, W, H, zoom, dpr)` | Paints one frame |
| `back()` | Returns to the last flag |
| `goCp(i)` | Moves to flag `i` (resuming on the mountain) |
| `four(on)`, `in4()` | Switches four-wheel drive (quad only; without a value it only tells); how far the front axle is in, 0..1 |
| `help(v)` | Changes the balance help during a run |
| `photo(w, h, scale)` | Returns a canvas framed on the bike (end screen) |
| `progress()` | 0..1 along the track; 0 on the endless road |
| `sound()` | The engine at work (rpm, load, loudness), the pop of its exhaust, and `ears`: how loud each sound of the ride is, and which landings and splashes there were |
| `state()` | Position, angle, speed, flag, fall state and mud, for the HUD and ghosts |

`step()` and `info()` are also returned, for the automatic rider in `tests/`.

`fit.js` tells which level suits which vehicle ([BIKES.md](BIKES.md#what-suits-it)). It is data for later: no page loads it yet.

`parts.js` holds every special part (springs, fans, hammers and so on). Each has a piece that lays it on the track, a body, a step and a drawing, so a new part is added in one file.

## The engine calls the app

| Callback | Meaning |
| --- | --- |
| `key` | Pressed controls: `gas`, `brake`, `back`, `fwd` |
| `bikes`, `worlds`, `bi()` | Bike data, world palettes, chosen bike |
| `paint()`, `rider()` | Draw the bike with its rider; draw the rider thrown off it |
| `more(metres)` | Next track pieces for the endless road |
| `night()` | Darkness, 0..1 |
| `mark()` | Position of the best-distance flag |
| `ghost()`, `hide()` | Ghost pose to draw; whether to hide the bike |
| `star(value)`, `finish()`, `fall(soft)` | Coin taken, finish crossed, fall. `soft` is a rescue of a stuck bike, which costs no helmet |
| `say()`, `crash()`, `boost(up)` | Message and sound events. Landings and splashes come through `sound()` |

## Main loop

`requestAnimationFrame` in `index.html`:

1. Limit the frame time to 0.05 s. A crash plays at a quarter of normal speed for 0.42 s.
2. Record a ghost sample every 0.2 s and update the mode (distance, helmets, camp).
3. `E.update`: physics in fixed steps of 1/120 s, whatever the screen's refresh rate.
4. `E.draw`, then the sounds.
5. If 60 frames in a row average more than 23.5 ms, lower the canvas resolution one step. It is resized just before drawing, so the screen never flashes empty.

## Physics

- World units are pixels with y up. planck.js works in metres, at 50 pixels a metre. Gravity is 13.5 m/s².
- The ground is a height list, one point every 14 pixels, turned into a chain of edges.
- The bike is a frame, two wheels on joints (`WheelJoint`) and a helmet circle fixed to the frame. The helmet touching the ground is a fall.
- The rider is a weight of his own, held by his legs and arms. Leaning moves him, and only what his weight does not give is added as a turning force. In the air the bike keeps its turning. See [RIDER.md](RIDER.md).
- Front and rear each have a leg of their own: spring with preload, damping for each direction, a rubber stop at both ends, a lever for the rear shock, and a share of the weight. The wheels have soft tyres. See [SUSPENSION.md](SUSPENSION.md).
- The tyres slip: grip rises to a best slip and falls when the wheel spins or locks, on every ground in its own way, and a mild help takes some of the engine's pull back when the rear wheel spins. See [TYRES.md](TYRES.md).
- The pull of the rear wheel comes from the bike's torque curve at the engine's rpm, times the gear (`force`). The engine is `SOUND.motor`, run by the physics step, so sound and pull share one rpm.
- Weight, centre of mass, suspension, tyres, belly and the grip on each ground differ by bike: `physics.js`, explained in [BIKES.md](BIKES.md). Everything that turns the bike grows with its weight, so a heavy bike is not harder to balance.
- The quad's engine can turn the front wheel as well (`front()`); every other bike leaves that alone. See [BIKES.md](BIKES.md#two-wheels-or-four).
- Extra forces sit on top of the library: the rider's push, the drag of deep ground, water drag and lift, and the help: for leaning, and for balance, scaled by the level's `help`.
- Rope bridges are hinged planks, the seesaw is a hinged board with limits, lifts are moved by the game, and falling planks drop 0.42 s after being touched.
- `record(steps)` turns on a recorder of every physics step, for tests and tuning; it is off in play. See [TELEMETRY.md](TELEMETRY.md).
- After a fall, planks, seesaws, crates and tyres go back to their place. Without that, a seesaw left tilted the wrong way blocks the track.

## Endless road

`grow()` runs when the bike is within 3200 pixels (64 m) of the end of the built track. It adds pieces from `api.more`, creates their physics, and deletes objects more than 1800 pixels behind the bike or its last flag, whichever is further back. The height list is kept, because positions index into it.

## Drawing

Everything is painted in code; there are no image files. Textures and trees are made once per world. The ground is painted into 420-pixel slices, with the last 14 kept.

The rider is seven jointed parts (helmet, torso, upper arm, forearm, thigh, shin, foot), written as data in `rider.js` and drawn once per bike and paint into small pictures; arms and legs have a second, darker picture for the far side. A pose puts the hip and shoulders in place, then finds elbows and knees so that hands stay on the grips and boots on the pegs. Each bike in `bikes.js` gives its own `pose` (seated hip, peg, grip) and `suit` (seven colours). The engine supplies `dx` and `dy`, how far the simulated rider's weight is from his seat, and `look` (the head stays level). The hip is then put where the drawn weight has moved just as far, as nearly as arms and legs allow. The drawing never touches the physics.

Bikes 4 to 8 are written as data in `bikeart.js`, in the same drawing steps as the rider, with a `rig` of points for the moving parts; `ride()` in `bikes.js` puts the parts where the physics has the wheels. A bike's pictures are made when it is first drawn, and only the last three bikes are kept. The small pictures for choosing are painted one a frame.

Night is a dark sheet at one third resolution with the headlight cut out of it.

The quad is data too, in `quadart.js`; `quad()` in `bikes.js` puts its parts together: far wheels, engine and frame, arms and shocks that follow the wheels, near wheels, body. It has one colour, so `repaint` leaves it alone.

**Its flag** is only a picture. `flutter()` in `engine.js` moves five numbers once a frame (bend of the whip as a spring that follows speeding up, bumps and wind; direction of the cloth; height and place of the wave) and `flag()` in `bikes.js` draws eight strips from them, with no memory taken. The physics never reads them; a test spoils the numbers in every frame and asks for the same ride.

### Mountains

A world with `peak` is drawn differently. `alt(y)` tells how high a place is: 0 the valley, 1 the highest summit; a trail covers the part in its `up`. Everything follows it: the sky goes from `sky` to `high`, the far summits (`alps`, `crag`) and the woods sink, the ride passes through the clouds at about 0.37 and leaves them below as a sea, trees give way to rocks near 0.56, and snow lies on bare ground from about 0.76. The face of the mountain is one tile of broken rock (`cliff`). A chasm is left unpainted, so the view shows through it. The first ten worlds are for levels: codes of drawn tracks hold one digit for the world, so mountain worlds come after them.

`profile(level)` gives the shape of a track for its picture, and `swap()` puts another bike at the last flag.

## Engine sound

`sound.js` makes the sound from sums; there are no recordings. For each kind of engine it computes 14 short loops: 7 engine speeds (rpm), each on the gas and off it. In a loop every firing is a pressure pulse with a burst of noise, a little uneven in time and strength, sent through an exhaust echo and fixed resonances. The two loops nearest to the current rpm are mixed and played slightly faster or slower, so the pitch follows the engine while the resonances stay in place, as in a real exhaust.

`SOUND.motor` decides the rpm from speed and gas, with the bike's own gears from `physics.js`: gears, a slipping clutch, a short cut at each gear change, engine braking with soft pops, and a stuttering limiter when the wheel turns freely. The scooter has a belt drive, so no gears.

One line in `KINDS` holds the whole character of an engine, and `sound:` on a bike in `bikes.js` picks it. A new engine needs its line here and in `Motor.java`, then `node tools/sounds.mjs`.

The loops are computed one per frame on the first screen and start with a ride. When the ride stops they fade out and are removed. Everything passes one soft limit, so it cannot clip.

## Sounds of the ride

Tyres, skids, suspension, brakes, wind, landings and splashes follow the physics: `listen` in `engine.js` reads each step, `ears.js` says how loud everything is and makes the sounds. Explained in [SOUNDS.md](SOUNDS.md). `hush()` shuts everything within 15 ms at a pause, when the sound is turned off, and when the game leaves the screen.

## Saving

`localStorage.mudbeast` holds one JSON object. Reads and writes are wrapped, so the game still runs when storage is blocked.

| Key | Content |
| --- | --- |
| `d` | Per level: `m` stars as bits (1 finish, 2 time, 4 no falls), `t` best time |
| `g` | Per level: best run as a ghost |
| `b`, `p`, `o` | Chosen bike, chosen paint per bike, owned paints (`bike-paint`) |
| `c` | Coins |
| `e` | Endless: `m` best metres |
| `mt` | Mountain: `p` part, `c` camp, `f` falls, `t` time |
| `h` | Mountain trails, per trail: `t` best time, `b` its bike, `g` its ghost |
| `y` | Daily track: `d` date, `t` time, `g` ghost |
| `r`, `k` | Three drawn tracks and the open one |
| `u`, `v` | Highest level opened by the upgrade; version of the save |
| `x` | The quad's four-wheel drive: 1 on, 0 off |
| `tip`, `q` | Control hints seen; sound off |

New keys need a default in `sv` and a line in `take()`, which reads a save and leaves out only what is damaged in it. Existing keys must keep their meaning. If the game is open in two tabs, each takes over what the other saves (`storage` event).

The first version had 12 levels. A save without `v` is upgraded on load: each old level's result moves to its new number (`OLD` in `index.html`).

## Share codes

A message contains `WW1:<track>~<ghost>:`, in 64 URL-safe characters:

- `M` + level index (`L` in codes from the 12-level version), `P` + mountain trail index, `D` + date, or `T` + drawn track + `.`
- Drawn track: world, 150 heights (0..63), then up to 16 objects of one letter and a position.
- Ghost: bike (one digit, 0 to 8), time in tenths, then 8 characters per sample (x, y, angle), 5 samples a second, 900 at most (3 minutes).

The daily track is generated from the date, so everyone gets the same one with no server. The mountain also uses fixed seeds. Changing `PIECES`, `MOUNTAIN` or `dayLevel` therefore changes tracks that players already know.

## Test hook

If a page defines `window.onGame` before the game starts, the game calls it with its internals. Only the tests do this.
