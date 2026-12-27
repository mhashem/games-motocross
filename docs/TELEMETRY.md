# Telemetry

Telemetry is a recording of what the physics did: every number that matters, at every step of 1/120 s. It is the measuring tool for the four physics issues ([#21](https://github.com/mhashem/games-motocross/issues/21) suspension, [#22](https://github.com/mhashem/games-motocross/issues/22) rider, [#23](https://github.com/mhashem/games-motocross/issues/23) tyres, [#24](https://github.com/mhashem/games-motocross/issues/24) sounds): record before, change, record again, compare.

In normal play there is no recorder. The engine then only asks a few times per step whether there is one; nothing is stored and no memory is taken.

## Parts

| Where | What |
| --- | --- |
| `web/telemetry.js` | the fields (the one source of their names, order, units and signs), the recorder, the overlay |
| `native/core/.../Telemetry.java`, `TeleView.java` | the same recorder and overlay in Java, by hand: change both. `TeleFields.java` is made by `node tools/export-data.mjs` |
| `telemetry/scenarios.txt` | the rides: track, start, inputs, seeds |
| `telemetry/v0/` | the baseline: today's physics, never to be changed. Later ones lie beside it |
| `telemetry/CURRENT`, `telemetry/LOCK` | which baseline the physics must equal now; a checksum for each baseline |
| `telemetry/tolerance.json` | how far Java and the browser may be apart |
| `tools/telemetry.mjs` | all the commands |

## Commands

```
node tools/telemetry.mjs check                       # now against the current baseline, and Java against the browser
node tools/telemetry.mjs compare v0 now --scenario drop1,nose --bike red --field rear_travel,rear_load
node tools/telemetry.mjs plot v0 now drop1 red       # before and after as a picture
node tools/telemetry.mjs csv now mud maxi > mud.csv
node tools/telemetry.mjs findings now                # the table of findings below, for every bike
node tools/telemetry.mjs record out/mine --all       # every ride, every step, in a folder of its own
node tools/telemetry.mjs baseline v1 --why "front and rear suspension"
```

`--game web` or `--game java` takes one game. Java runs through Gradle; with compiled classes at hand, `TELE_JAVA="java -cp ... mudbeast.Check"` is faster.

**To look while riding:** open the browser game with `#telemetry` at the end of the address, or start the desktop game with `--telemetry` (`./gradlew :desktop:run --args=--telemetry`). The last five seconds of travel, slip, forces and energy are drawn over the ride, with the centre of mass; blue is the rear wheel, orange the front. No button or menu leads there.

### After a change to the physics

`check` fails, and that is its job. Look at the difference (`compare v0 now`), decide whether it is what you wanted, commit, then run `baseline v1 --why "..."` and `measure`. `v1` becomes the current baseline; `v0` stays and can always be compared with. CI fails if a file of any baseline is edited, removed or added.

## The fields

Units are metres, seconds, newtons, joules (50 px is 1 m). Masses are the game's own, not real ones: the 450 with its rider is 3.2 kg plus the wheels, and gravity is 13.5 m/s². So forces and energies are right among themselves, but a hundred times smaller than on a real motorcycle.

Schema version: see `VERSION` in `web/telemetry.js`. A new field goes to the end and raises it; a field never changes its meaning.

<!-- fields -->
<!-- /fields -->

Codes in `rear_ground` and `front_ground`: <!-- grounds -->
<!-- /grounds -->

### How the energy is counted

Each step, the recorder notes the speeds of the three bodies (bike, two wheels) before and after, and every push they got in between: gravity, springs, engine, brakes, ground, our own extra forces. A push that takes a body from speed v to speed w does work of push × (v + w) / 2. That is exact, so the works of all pushes must add up to the change of motion energy. `e_miss` is what is left over. It is 0.000 J in the browser and at most about 0.01 J in Java, which has 32-bit numbers; `check` fails above 0.05 J. This proves that no force is forgotten and none is counted twice.

What cannot be told apart, and is therefore in `e_rest`:

- The library moves in whole steps: it changes the speed first and then moves with the new speed, which is not quite the smooth motion. Springs and the firm stop lose or gain a little by this.
- When a wheel sinks into the ground or leaves its guide, the library shifts it back. That changes its height with no force.
- The library's spring gets its stiffness from the masses it feels, which depend a little on the travel, so the stored energy shifts slightly by itself.

True of today's physics, to be kept in mind when reading:

- The rider is part of the bike's mass and cannot move. `rider_mass` is 0, and `rider_x`, `rider_y` are the centre of mass of bike and rider as one piece.
- The tyres are hard. What a real tyre would swallow shows up in `l_hit`.
- With nothing pressed, the engine's drag is a small torque on the rear wheel; it is counted under `rear_brake` and `l_brake`. Rolling back is done by the rear motor and counts as `drive`.
- Lean and balance help are torques from nowhere, not weight that moves. `h_lean`, `h_balance` and `h_air` say how much energy they add.

## The rides

`telemetry/scenarios.txt` holds them with a sentence each: rest, one bump, a row of bumps, drops from 0.3, 1, 2 and 4 m, landings on the nose and the tail, hard start, full brake, rolling back, spinning in the air, rocks, long climbs on hard ground, mud, sand and loose stones, a jump with lean, 14 s of level 8 and 14 s of a mountain trail. All eight bikes ride all of them.

The inputs are fixed: the same buttons at the same step, whatever the bike does. For climbs, rocks and the two real tracks a simple rider made them once for each bike (`inputs`), because without leaning most bikes fall over. A ride ends early at a fall.

**Random numbers.** Mud, dust and stones flying about use random numbers. They get a fixed seed, the same in both games. They do not touch the ride, with one exception: in mud they decide when dirt sticks to the bike, and dirt takes engine power. Another seed moves the bike by about 2 cm after 6 s of mud, and by nothing in every other ride.

## A baseline

```
telemetry/v0/
  about.json      commit of the physics, commit of the recorder, schema, terrain, libraries, all numbers of every bike
  scenarios.txt   a copy, so the rides stay as they were
  web.txt, java.txt   every ride: smallest, largest, mean and last value of every field
  web/, java/     some rides step by step, *.tlm
  SHA256SUMS      checksum of every file; its own checksum is in telemetry/LOCK, and the one of v0 also in tests/data.test.mjs
```

In `web.txt` a ride starts with a line of its own: steps, how it ended, checksums of the ground, the inputs, the bike and the 64-bit data. After `|` come the same four numbers for the first seconds only, where Java and the browser are compared.

A `.tlm` file is a gzip file. Inside: one line of JSON with everything the ride came from (commits, bike, terrain, seed, inputs, libraries) and the list of fields, then the numbers, field by field. Each field starts with a byte k = 0, 1 or 2: how many times differences between neighbours were taken (whichever was smallest). Each number is value / rounding as a whole number, folded so that small negatives stay small (0, -1, 1, -2 become 0, 1, 2, 3), in groups of 7 bits, lowest first, with the top bit set when more follow. `unpack` in `tools/telemetry.mjs` is the reader.

## What CI checks

Both workflows ride everything again (`Telemetry` in CI, `Java ride telemetry` in Native):

1. No file of a baseline has changed.
2. The physics is the current baseline, to the last bit. If a machine rounds a sine differently, two units of the stored rounding are allowed.
3. Java agrees with the browser within the tolerances below; ground, bikes and inputs are identical.
4. No force is missing from the energy (`e_miss`), and no number is broken.
5. In Java: a ride is the same to the last bit with and without the recorder.

## Java against the browser

The browser's library counts in 64-bit numbers, Java's in 32-bit ones, and Java looks up sines in a table. So they drift apart: slowly on smooth ground, quickly after hits, where a wheel touching one step earlier changes what follows. Rides over rocks are chaotic: after a few seconds they are different rides. So:

- Each ride has a time `agree` in `scenarios.txt`, up to which it is compared: the whole ride for most, 0.75 s to 3 s for bumps, rocks, climbs and the two real tracks. After that nothing is claimed.
- A hit may come up to 2 steps (17 ms) earlier or later in one game: each value is held against the range the other game had around that moment.
- There are two tolerances, for calm rides (rest, one bump, start, brake, rolling back) and for rides with landings or a slipping wheel, and a third, much tighter, for the mean of a ride.
- Allowed is twice the measured difference, rounded up to 1, 2 or 5. Twice, because the rides are always the same: the room is only for small changes to come, not for chance.

Each cell: measured / **allowed**. Fields left out are equal.

<!-- tolerance -->
<!-- /tolerance -->

FINDINGS
