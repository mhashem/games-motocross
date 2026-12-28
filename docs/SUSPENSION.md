# Suspension and tyres

How the bike stands on its wheels, for [issue #21](https://github.com/mhashem/games-motocross/issues/21). The numbers of each bike are in [`web/physics.js`](../web/physics.js); the sums are in `web/suspension.js` and `suspend()` of `web/engine.js`, and again in `Leg.java`, `Engine.java` and the library's `Tyre.java` and `ContactSolver.java`: change both.

## The words

| Word | What it is |
| --- | --- |
| Travel | How far a wheel can move towards the frame. 0 is hanging free, as in the air |
| Sag | How much of the travel is used up when the bike just stands. About a third is normal: the wheel then has room to go down into a hole as well as up over a stone |
| Preload | The spring is already squeezed a little when the wheel hangs free, so it does not flop about |
| Damper | A piston in oil. It resists speed, not position, and turns motion into heat. Without it the bike would bounce on its springs like a ball |
| Compression, rebound | The damper's two directions: wheel going in, wheel coming out. They have different jobs, so each has its own number. Rebound decides whether the bike is thrown up again after a landing |
| Bump stop | A piece of rubber at the end of the travel. It gets hard gradually, so metal does not hit metal |
| Top-out stop | The same at the other end, where the wheel hangs free |
| Bottoming out | Reaching the end of the travel |
| Leverage ratio | A rear shock is shorter than the wheel's travel. The ratio says how many millimetres the wheel moves for one of the shock. When it falls along the travel, spring and damper get harder towards the end |
| Sprung, unsprung weight | What rests on the springs (frame, engine, rider), and what does not (wheel, brake, lower fork or swingarm). A light wheel can follow the ground quickly; a heavy one shakes the bike |

## One leg

Each end of each bike is a `leg` with its own numbers. With x the travel, all measured at the wheel:

- **Lever:** r(x) = 1 + g x / travel says how much faster the shock moves than at the start; g comes from `lever`. The shock's place in millimetres of the wheel is q(x) = x + g x² / (2 travel). A fork has no lever: r = 1, q = x.
- **Spring:** r (rate) (preload + q).
- **Damper:** speed × (compression or rebound) × r² × (1 + hold (x / travel)²). It is light where the bike rides, so small bumps do not reach the rider, and about four times as strong at the end, where landings are caught. Off-road dampers that work by position do the same.
- **Rubber:** for the last `stop` millimetres, force grows with the square of how deep it is squeezed. Its own damping keeps the energy instead of throwing the bike back.
- **Top-out:** a stiff short spring below x = 0.

## The tyre

The libraries only know hard contacts: a wheel that touches stops at once, and at 10 m/s that alone is 10 times the bike's weight. Here a wheel has a tyre: its contact gives way like a spring with a damper, up to the rim, which is much stiffer.

This is worked out inside the library's contact solver, not as a second force beside it. So there is one force from the ground, and nothing is counted twice; friction is still a share of that same force, so the grip rules were untouched (how a tyre holds along the ground came with issue #23: [TYRES.md](TYRES.md)); and it works on everything a wheel can touch, in whatever direction: ground, logs, planks, a seesaw. For planck.js this is done from outside (`soften()`, which wraps three methods of its contacts); for jbox2d in its source, which we keep. Without a tyre both do exactly what they did: with the change in place and no tyre set, all rides of baseline v0 came out the same to the last bit.

Two rules keep it honest on uneven ground:

- The ground is a chain of short pieces. Where two meet, a wheel touches both for a moment. Contacts that face the same way are one tyre and **share** its stiffness; contacts that face apart, as in the corner of a step, each have all of it. So the joints cannot be felt.
- When a wheel runs into something new in the middle of a step, the library goes back to that moment and solves the rest of the step again. A hard contact does nothing the second time, but a spring would push twice, which adds energy. So a tyre **remembers which way it has pushed** and gives that push only once a step.

A loaded tyre is a little flat, so it rolls on a slightly smaller circle. The gearing uses that radius; otherwise every bike would be 1% slower.

## How the force gets into the library

The wheel's joint in the library has a spring and a damper of its own: force = -(k C + d v), solved together with the ground and the other wheel, with the speed v at the end of the step. That is what keeps stiff dampers calm at 120 steps a second. Before each step we choose k, d and the place where C is zero so that the force is exactly the one of our leg at this travel, and d is its damping. So the library still does the solving, and our leg decides the force.

The travel used for the spring is the one at the start of the step. That way of stepping neither makes nor loses energy in a spring, and the damping is always on the side of losing.

## What a bike's entry may leave out

`PHYS.fill` completes every entry. An entry from before this change (`sag`, `damp`, `stop`) gets a travel, spring and dampers in proportion; a leg may also give only some of its numbers. Tested in `tests/data.test.mjs`, and ridden in `ride.mjs long`.

## Drawing

The fork legs, swingarm and wheels are drawn where the physics has the wheels, over the whole travel. The shock of the five newer bikes shortens by the leg's own shock travel, through the lever. A tyre is drawn as flat as the solver squashed it. On the three older bikes the shock is fixed to the drawn swingarm, so it follows the wheel by its own geometry, not by `lever`.

The quad (#37) has the short travel of the real one, 175 and 203 mm, on springs three times as hard for twice the weight, and tyres that give way twice as far. One leg and one wheel stand for both sides of an axle. The table below is about the eight motorcycles.

## Before and after

Browser, the same buttons on the same roads. Ranges go over the eight bikes. Everything: `node tests/suspension.mjs --print`.

| What | v0 | v1 |
| --- | --- | --- |
| Standing: share of the travel used | 70 to 83% of the way to the stop | 27 to 35% |
| Trembling at rest | up to 0.25 mm | under 0.01 mm |
| Put down on its wheels: stands still after | 1.8 to 2.3 s | 0.7 to 0.9 s |
| Drop from 0.3 m | 40 to 47 mm past the stop | 87 to 145 mm of travel left |
| Drop from 1 m | 83 to 92 mm past the stop | 47 to 66 mm left |
| Drop from 4 m | 187 to 202 mm past the stop | 13 mm left to 1 mm past the end |
| Both wheels up again after 1 m / 4 m | 0.15 to 0.27 / 0.68 to 1.07 s | 0 / 0.10 to 0.19 s |
| Comes back up after 1 m / 4 m, share of the drop | 16 to 21 / 22 to 28% | 1.6 to 2.2 / 0.6 to 1.9% |
| Calm after a landing | 1.3 to 2.7 s | 0.5 to 0.8 s |
| Landing on the nose: most turning after it | 4.5 to 5.1 rad/s | 3.0 to 3.9 rad/s |
| Landing on nose or tail: second wheel up again | 0.37 to 0.49 s | 0.01 to 0.09 s |
| Low waves at 7 m/s: bike goes up and down by | 67 to 121 mm (the waves: 60) | 63 to 74 mm |
| Row of bumps, 320 mm high: highest point of the bike | 1 | 0.5 to 0.9 of that |
| Ten minutes of endless road: worst moment past the end | 197 to 312 mm | 7 to 58 mm |
| Hardest push of the ground after 1 m / 2 m, against v0 | 1 | 0.86 to 0.94 / 0.59 to 0.87 |
| Same ride at 60, 120 and 240 steps: standing height apart | up to 2.5 mm | under 0.02 mm |

For the player: the test rider rode all 100 levels three times on every bike, with the same seeds, in Java. It fell 2768 times instead of 3154 (12% less) and was 0 to 13% faster, depending on the bike. Not everywhere: the last world, on the Moon, had 898 falls instead of 845, and the scooter gained most (261 falls instead of 426) while the red 450 lost a little (357 instead of 324).

Since issue #22 the rider's legs take part of a landing as well: see [RIDER.md](RIDER.md). The table above is v1. The bike also is no longer levelled in the air by the help, so `tests/suspension.mjs` starts its landings on nose and tail with the angle that v0 touched the ground with.

What did not get better, or got worse:

- **The hardest push of the ground in a 4 m drop** is lower for the trail bike and the 450s, but 6 to 20% higher for the bikes with short travel: scooter, scrambler and supermoto. v0 caught this landing with 200 mm of travel that was not there. A scooter that falls 4 m should feel it.
- **The big row of bumps:** each wheel is still in the air for about half of the time. At 7 to 10 m/s the ground falls away there at several g, and nothing holds a wheel on it. The bike flies lower and rocks less.
- **Small shaking on low waves:** the body's mean up-and-down acceleration is about 2.5 m/s² where v0 had 1.7. The bike moves less, but the dampers pass on more of the quick part.
- **Time:** a physics step takes about 9 µs more in Java and 25 µs more in the browser on the machine it was written on, with two steps in a frame of 16,700 µs. The browser's old physics took 45 µs, with the test rider included.
