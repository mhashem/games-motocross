# Tyres that slip

How a tyre holds, lets go and finds its grip again, for [issue #23](https://github.com/mhashem/games-motocross/issues/23). The numbers are in [`web/physics.js`](../web/physics.js) (`GROUND`, `TRACTION`, `TREADS`, `HELP`, and `grip`, `tread`, `ease`, `wheel`, `drag` of each bike); the sums are in `web/suspension.js` and `left()` of `web/engine.js`, and again in the library's `Grip.java`, `Tyre.java` and `ContactSolver.java` and in `Engine.java`: change both. How the tyre gives way up and down is in [SUSPENSION.md](SUSPENSION.md).

## The words

| Word | What it is |
| --- | --- |
| Load | How hard the wheel is pressed on the ground. All grip is a share of it |
| Friction | The largest share: with friction 1.5 a tyre under 40 N can push with 60 N along the ground |
| Slip | How much faster (+) or slower (-) the tyre's surface moves than the ground under it, as a share of the faster of the two. 0 rolls freely, 1 spins on the spot, -1 is locked. A tyre that pushes always slips a little |
| Best slip | Where a tyre holds best: 12% on hard ground, 22 to 26% in mud and sand, where it has to dig a little first |
| Sliding | More slip than that. The tyre tears loose and holds less: 92% of its best on hard ground, 75% in mud |
| Digging in | Sliding for so long on loose ground that the grip is gone and the bike slows down, although the wheel works hard |
| Wind-up | The tread is rubber: it twists against the rim before it pulls with all its force. That takes 10 to 15 cm of road |
| Rolling resistance | Tyre and ground give way under the wheel and do not spring all the way back. That holds a rolling wheel back, most in deep ground |

## The curve

For each ground: friction times

- slip / best slip, up to the best slip;
- beyond it: `slide` + (1 - `slide`) / (1 + u²), with u = (slip - best slip) / `fade`.

| Ground | Friction | Best slip | Left when sliding | Rolling resistance | Pushing through |
| --- | --- | --- | --- | --- | --- |
| hard | 1.55 | 12% | 92% | 0.7% | |
| grass | 1.56 | 14% | 88% | 1.5% | |
| snow | 1.56 | 15% | 76% | 1.5% | |
| rock | 1.232 | 12% | 85% | 0.7% | |
| scree (loose stones) | 1.18 | 24% | 76% | 3.2% | 0.22 |
| mud | 0.938 | 22% | 75% | 5% | 1.15 |
| sand | 1.09 | 26% | 78% | 6% | 0.6 |
| ice | 0.42 | 8% | 70% | 0.5% | |
| bed (of a stream) | 1.13 | 20% | 80% | 3.5% | the water |
| wood | 1.42 | 12% | 90% | 0.7% | |

All of these are our judgement (j): no numbers we could trust were found, and friction is the game's own scale. They were set so that every bike still gets up what it got up before. The snow world takes 18% off its friction, rain 6%. "Pushing through" is a force that grows with speed, in N for each m/s and wheel of a 450.

The tyre does its part on top: `grip` of each bike multiplies the friction, and its `tread` the curve. `knobbly` (سهم and the 450s) holds best at more slip on firm ground and keeps more when it slides on loose ground; `road` (ليل, شرار) grips early on firm ground and loses more on loose; `dual` (غزال) is in between.

## One force

The tyre is worked out inside the libraries' contact solver, in the same eight rounds as the suspension, the engine and the other wheel. In each round: first the load, then the push along the ground, then the rolling resistance.

- **Load first.** The push is limited by the load of this very step, so it can never be more than the ground can hold.
- **The push is a spring that rolls off.** The tread winds up as the wheel slips and unwinds as it rolls on. A steady slip so gives a steady force, exactly the first part of the curve, and it builds up over `build` metres. A standing wheel does not roll, so the spring simply holds: nothing creeps and nothing trembles. No division by the speed is needed, so standstill and reverse are nothing special.
- **The limit follows the slip late,** over `dig` metres (0.3 on hard ground, 0.6 to 0.7 on loose): a tyre has to dig itself loose, and to roll on clean ground to hold again.
- **Below 2 m/s** the slip counts against 2 m/s. Otherwise the first turn of the wheel at a start would be "100% slip".
- **Rolling resistance** turns the wheel back with at most its share of the load times the radius, and can only slow a wheel down.

With four driven wheels each axle has its share of the engine, and the help against spinning looks at each tyre for itself.

So the wheel's speed comes from four things: engine or brake (the motor of the wheel's joint), the push of the ground, rolling resistance, and how hard the wheel is to turn (`wheel`). Each acts once. The old friction of the libraries is no longer used for wheels; everything else in the world still has it.

The top speed is a speed over the ground. A pulling tyre slips by a few percent, so the wheel may turn that much faster than before; otherwise every bike would lose its slip from its top speed.

## The load decides

Nothing special was added for steep climbs. Gas moves weight to the rear and squats the suspension, leaning back moves the rider's 50 kg: both press on the driven wheel, and its limit rises with it. On a mud climb of 14 degrees leaning back puts 2.5 to 3.6 times the load of leaning forward on the rear wheel, and it pushes 1.8 to 4.2 times as hard.

## The help against spinning

The gas is a button: a player cannot give a little. So the engine takes back some of its pull when the rear wheel spins, as traction control does on a road bike:

- It begins past the best slip and is all there at 2.5 times that slip. Then it takes `ease` of the pull: 62 to 68% for the bikes with knobbly tyres, 74% for غزال, 80 and 85% for ليل and شرار with their road tyres.
- Where sliding costs little, it takes less: on hard ground about half of that (sliding costs 8% there, and `cost` in `HELP` is 15%).
- It never leaves less than 97% of what the tyre could pull, so it does not cost a start.
- It works only forward, and not when gas and brake are held together to spin the wheel on purpose.

It is not a wall. In deep mud and too steep sand the wheel still digs in. Letting go of the gas for a moment is then the answer, and works on every bike.

It is outside help, kept apart and measured: `eased` in the telemetry. In the first two seconds of full gas in mud it takes 32 to 75% of what the engine offers.

## Before and after

Browser, the same buttons on the same roads, range over the eight bikes. Everything: `node tests/tyres.mjs --print`.

| What | v2 | v3 |
| --- | --- | --- |
| Engine's work lost in slip, 2 s of full gas: hard ground / grass | 20 to 37 / 29 to 36% | 10 to 14 / 10 to 13% |
| ... snow / rock | 39 to 43 / 36 to 41% | 14 to 19 / 15 to 18% |
| ... mud / sand / loose stones | 52 to 77 / 37 to 66 / 34 to 54% | 29 to 44 / 25 to 40 / 21 to 34% |
| ... ice | 74 to 78% | 73 to 76% |
| Way in the first second of full gas, hands still, against v2: hard ground, grass | 1 | 0.94 to 0.98 |
| ... mud, sand / ice | 1 | 1.00 to 1.10 / 1.00 to 1.04 |
| ... snow / rock | 1 | 0.95 to 0.99 / 0.86 to 0.93 |
| What a locked rear tyre holds, of its best | 100% | 70 to 94%, by ground and tyre |
| Mud climb, gas held: hold left at the least | 100% | 88 to 92% |
| ... gas let go: the slip is below the best one again after | | 0.01 to 0.27 s |
| Sand too steep to climb: hold left after digging in | 100% | 76 to 85% |
| Rolling back on rock, then full gas: most slip | 11.7 to 14.2 m/s | 3.0 to 4.6 m/s |
| Way to a stop from 10 m/s: hard ground | 2.5 to 3.2 m | the same, 1% shorter |
| ... mud / sand | 2.1 to 2.6 / 2.4 to 2.8 m | 2.1 to 2.8 / 2.4 to 3.1 m |
| Rolling out for 1.5 s from 4 m/s: speed lost on hard ground / sand | 1.1 to 1.4 / 2.3 to 2.6 m/s | 1.2 to 1.5 / 2.9 to 3.1 m/s |
| Wheels at rest | turn by up to 0.28 mrad/s | 0 |
| Push past what the load can hold | up to 1.2% | 0 |

A start with the hands still covers 2 to 6% less in the first second on hard ground: a wheel that spins wildly used to press the bike down at the rear, and that push is gone. A rider who leans loses 1 to 3%. On bare rock the start is slower, by about a tenth.

## The tyre alone

`tools/tyres.mjs` and `TyreRig.java` hold one wheel at a steady speed and slip and measure what it does: twelve slips from locked to spinning, on ten grounds, for eight bikes. It follows the curve within 3.4% of the friction at 3 m/s and 1% at 12 m/s, never pushes more than friction times load, and both games agree within 0.03%.

## The test rider

He rode all 100 levels ten times on every bike, with the same seeds, in Java:

| | v2 | v3 |
| --- | --- | --- |
| Falls | 7894 | 7759 |
| Seconds for everything | 269,800 | 272,000 |

By world, 1 to 10: 0, 265, 109, 197, 1380, 270, 553, 1452, 1706, 1962 before, and 1, 286, 112, 158, 1301, 261, 596, 1308, 1809, 1927 now. That is no more than chance: the difference of the sums is 135, and 190 would come up by chance alone, because most falls are at swinging hammers, where one missed swing is followed by more. No world differs by more than twice what chance gives it. So the tyres change how riding feels, not how hard the game is.

A rider who never leans still finishes levels 1 to 30 on every bike. A step of the physics takes as long as before: 8 µs in Java, about 30 µs in the browser.

## Weak spots

- Starting from a standstill in the middle of a steep loose climb is harder: the wheel digs in at once. With the gas held all the time the steepest such start is up to 2 degrees less in sand and up to 4 degrees less in mud and loose stones than in v2 (a 450 in mud: 26 to 28 degrees, before 29 to 30). Arriving with a little speed, everything is as steep as before, within a degree.
- Road tyres need up to 18% more way to stop on loose stones, 14% in sand.
- The curve and the help react within a few steps, so the length of a step matters more than before: with 240 instead of 120 steps a second a bike gets 2 to 7% further in the first two seconds of mud (v2: 0.4%). The game always uses 120.
- The curves are judgement. Nobody has measured tyres in this game's units.
- A wheel in a ditch between two slopes touches in two places. Both share one slip and one wind-up.
- The engine's sound does not follow the slip; the tyres have sounds of their own since issue #24: see [SOUNDS.md](SOUNDS.md).
