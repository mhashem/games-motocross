# Telemetry

Telemetry is a recording of what the physics did: every number that matters, at every step of 1/120 s. It is the measuring tool for the four physics issues ([#21](https://github.com/mhashem/games-motocross/issues/21) suspension, [#22](https://github.com/mhashem/games-motocross/issues/22) rider, [#23](https://github.com/mhashem/games-motocross/issues/23) tyres, [#24](https://github.com/mhashem/games-motocross/issues/24) sounds): record before, change, record again, compare.

In normal play there is no recorder. The engine then only asks a few times per step whether there is one; nothing is stored and no memory is taken.

## Parts

| Where | What |
| --- | --- |
| `web/telemetry.js` | the fields (the one source of their names, order, units and signs), the recorder, the overlay |
| `native/core/.../Telemetry.java`, `TeleView.java` | the same recorder and overlay in Java, by hand: change both. `TeleFields.java` is made by `node tools/export-data.mjs` |
| `telemetry/scenarios.txt` | the rides: track, start, inputs, seeds |
| `telemetry/v0/`, `v1/`, `v2/` | the baselines, never to be changed: v0 is the physics before the four issues, v1 the one with the [suspension](SUSPENSION.md) of #21, v2 the one with the [moving rider](RIDER.md) of #22 |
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
node tools/telemetry.mjs baseline v3 --why "what changed"
```

`--game web` or `--game java` takes one game. Java runs through Gradle; with compiled classes at hand, `TELE_JAVA="java -cp ... mudbeast.Check"` is faster.

**To look while riding:** open the browser game with `#telemetry` at the end of the address, or start the desktop game with `--telemetry` (`./gradlew :desktop:run --args=--telemetry`). The last five seconds of travel, slip, forces and energy are drawn over the ride, with the centre of mass; blue is the rear wheel, orange the front. No button or menu leads there.

### After a change to the physics

`check` fails, and that is its job. Look at the difference (`compare v0 now`), decide whether it is what you wanted, commit, then run `baseline v3 --why "..."` and `measure`. `v3` becomes the current baseline; the older ones stay and can always be compared with. CI fails if a file of any baseline is edited, removed or added.

## The fields

Units are metres, seconds, newtons, joules (50 px is 1 m). Masses are the game's own, not real ones: the 450 with its rider is 3.2 kg plus the wheels, and gravity is 13.5 m/s². So forces and energies are right among themselves, but a hundred times smaller than on a real motorcycle.

Schema version: see `VERSION` in `web/telemetry.js`. Version 2 (#21) added the tyres' squash and energy and the travel of the shock itself at the end. Version 3 (#22) added the rider's place, his push and work, and the turning of everything together. A new field goes to the end and raises it; a field never changes its meaning.

<!-- fields -->
| Field | Unit | What it is, and its sign | How it is obtained | Rounding |
| --- | --- | --- | --- | --- |
| `step` |  | number of the step, from 1 | counted | 1 |
| `time` | s | time since the recording began | step / 120 | 0.00001 |
| `x` | m | bike, along the track: the point halfway between the axles | body position | 0.00001 |
| `y` | m | the same point, height; up is + | body position | 0.00001 |
| `angle` | rad | how far the bike is turned; nose up is + | body angle | 0.00001 |
| `vx` | m/s | speed of the bike's centre of mass, forward is +. Since v2 without the rider | body velocity | 0.0001 |
| `vy` | m/s | the same, up is + | body velocity | 0.0001 |
| `turn` | rad/s | how fast the bike turns; nose rising is + | body angular velocity | 0.0001 |
| `rear_x` | m | rear wheel, along the track | body position | 0.00001 |
| `rear_y` | m | rear wheel, height | body position | 0.00001 |
| `rear_spin` | rad/s | how fast the rear wheel turns; rolling forward is - | body angular velocity | 0.001 |
| `rear_travel` | m | rear suspension: how far the wheel is pushed into the bike from where it hangs free; pushed in is + | wheel's place in the bike's own axes | 0.000001 |
| `rear_travel_v` | m/s | how fast that changes; going in is + | velocity of the wheel against the bike, along the bike's own up | 0.0001 |
| `rear_spring` | N | force of the spring with its damper, on the wheel, along the bike's own up; pushing wheel and bike apart is - | the joint's spring impulse / step, less the stops | 0.01 |
| `rear_stop` | N | force of the rubber stops at both ends of the travel, with their damping; same sign: the one at the end of the travel is - | the leg's own sums | 0.01 |
| `rear_touch` |  | 1: the wheel touches something fixed | the contact list, as the game asks it | 1 |
| `rear_ground` | code | ground under the wheel, a code from GROUNDS; also in the air | the zone, or wood under the wheel | 1 |
| `rear_grip` |  | largest friction allowed: force along the ground / force into it; 0 without contact | friction of the contact | 0.0001 |
| `rear_load` | N | force of the ground pressing on the wheel, 0 or more | sum of normal impulses / step | 0.01 |
| `rear_push` | N | force of the ground along the ground; pushing the bike forward is + | sum of tangent impulses / step | 0.01 |
| `rear_slip` | m/s | speed of the tyre's surface over the ground: spinning faster than the ground is +, locked is -; 0 without contact | -spin x radius - speed of the axle along the ground | 0.0001 |
| `rear_ratio` |  | slip / the larger of axle speed and surface speed, never less than 0.5 m/s, so it stays calm near standstill; 0 without contact | from the slip | 0.0001 |
| `front_x` | m | front wheel, along the track | body position | 0.00001 |
| `front_y` | m | front wheel, height | body position | 0.00001 |
| `front_spin` | rad/s | how fast the front wheel turns; rolling forward is - | body angular velocity | 0.001 |
| `front_travel` | m | front suspension: how far the wheel is pushed into the bike from where it hangs free; pushed in is + | wheel's place in the bike's own axes | 0.000001 |
| `front_travel_v` | m/s | how fast that changes; going in is + | velocity of the wheel against the bike, along the bike's own up | 0.0001 |
| `front_spring` | N | force of the spring with its damper, on the wheel, along the bike's own up; pushing wheel and bike apart is - | the joint's spring impulse / step, less the stops | 0.01 |
| `front_stop` | N | force of the rubber stops at both ends of the travel, with their damping; same sign: the one at the end of the travel is - | the leg's own sums | 0.01 |
| `front_touch` |  | 1: the wheel touches something fixed | the contact list, as the game asks it | 1 |
| `front_ground` | code | ground under the wheel, a code from GROUNDS; also in the air | the zone, or wood under the wheel | 1 |
| `front_grip` |  | largest friction allowed: force along the ground / force into it; 0 without contact | friction of the contact | 0.0001 |
| `front_load` | N | force of the ground pressing on the wheel, 0 or more | sum of normal impulses / step | 0.01 |
| `front_push` | N | force of the ground along the ground; pushing the bike forward is + | sum of tangent impulses / step | 0.01 |
| `front_slip` | m/s | speed of the tyre's surface over the ground: spinning faster than the ground is +, locked is -; 0 without contact | -spin x radius - speed of the axle along the ground | 0.0001 |
| `front_ratio` |  | slip / the larger of axle speed and surface speed, never less than 0.5 m/s, so it stays calm near standstill; 0 without contact | from the slip | 0.0001 |
| `body_load` | N | force of the ground pressing on the belly or the helmet | sum of normal impulses / step | 0.01 |
| `rider_mass` | kg | mass of the part of the rider that moves: hips, chest, arms, head. 0 before v2: he was part of the bike's mass | constant | 0.0001 |
| `rider_x` | m | where that mass is. Before v2: the centre of mass of bike and rider as one piece, without the wheels | the rider's place | 0.00001 |
| `rider_y` | m | the same, height | the rider's place | 0.00001 |
| `mass_x` | m | centre of mass of everything: bike, rider and wheels | weighted mean of the bodies | 0.00001 |
| `mass_y` | m | the same, height | weighted mean of the bodies | 0.00001 |
| `rpm` | rpm | engine speed | SOUND.motor | 0.1 |
| `gear` |  | gear, 1 is first; 0: belt drive | SOUND.motor | 1 |
| `offer` | Nm | the most torque the engine lets the rear wheel have now | largest torque of the rear motor, while it drives | 0.0001 |
| `drive` | Nm | torque of the engine on the rear wheel, forward is + | motor impulse of the rear joint / step, while it drives | 0.0001 |
| `rear_brake` | Nm | torque holding the rear wheel back: brake, or the engine's drag with nothing pressed; against rolling forward is + | the same impulse, while it does not drive | 0.0001 |
| `front_brake` | Nm | torque of the front brake, against rolling forward is + | motor impulse of the front joint / step | 0.0001 |
| `gas` |  | gas button, 0 or 1 | input | 1 |
| `brake` |  | brake button, 0 or 1 | input | 1 |
| `lean` |  | lean buttons: forward 1, back -1 | input | 1 |
| `mud` |  | mud stuck to the bike, 0 to 1; takes up to 20% of the engine's pull | game state | 0.0001 |
| `air` | s | time since a wheel last touched | game state | 0.0001 |
| `awake` |  | 0: the library has put the bike to sleep and moves nothing | body state | 1 |
| `e_move` | J | energy of moving, bike, wheels and rider | mass x speed² / 2 | 0.001 |
| `e_turn` | J | energy of turning, bike and wheels | inertia x turn² / 2 | 0.001 |
| `e_height` | J | energy of height, from y = 0 | mass x gravity x height | 0.001 |
| `e_spring` | J | energy stored in the springs and stops of the suspension | the sum of their force over the travel | 0.001 |
| `w_engine` | J | work of the engine since the start; + added | motor impulse x mean turning speed of the wheel against the bike | 0.001 |
| `l_damper` | J | lost in the suspension's dampers since the start; + lost | damping force x travel speed | 0.001 |
| `l_slip` | J | lost along the ground by the tyres: sliding and spinning | tangent impulse x mean speed at the contact | 0.001 |
| `l_hit` | J | lost into the ground by the tyres: what a squashed tyre does not give back. In v0 the tyres were hard, and every bump was a hit | normal impulse x mean speed at the contact, less what the tyre holds | 0.001 |
| `l_body` | J | lost by the belly or the helmet on the ground | both impulses x mean speed at the contact | 0.001 |
| `l_brake` | J | lost in the brakes, and in the engine's drag with nothing pressed | motor impulse x mean turning speed, while it does not drive | 0.001 |
| `l_drag` | J | lost in deep ground: mud, sand, loose stones; and in water, with its lift | the forces our step applies x mean speed | 0.001 |
| `l_air` | J | lost in the library's own damping of moving and turning | change of speed by the damping x mean speed | 0.001 |
| `l_guide` | J | lost in the sideways guide of the wheels | the joint's sideways impulse x mean speed | 0.001 |
| `h_hop` | J | added by the hop out of a trap | change of energy when speeds are set | 0.001 |
| `h_balance` | J | added by the help that rights the bike on the ground; - taken away | the torque our step applies x mean turning speed | 0.001 |
| `h_lean` | J | added by the rider leaning on the ground | the torque our step applies x mean turning speed | 0.001 |
| `h_air` | J | added by the control in the air, both of the rider's leaning and of the help | change of energy when the turning speed is set | 0.001 |
| `w_parts` | J | added by parts of the track: boost, spring, fan, wind | forces and set speeds | 0.001 |
| `w_moved` | J | added by the game moving the bike: back to a flag | jump of the energy between two steps | 0.001 |
| `e_rest` | J | balance error: energy that came (+) or went (-) and that no line above explains. It is made by the stepping itself: whole steps instead of smooth motion, and corrections of overlap | energy held - all the lines above | 0.001 |
| `e_miss` | J | the part of e_rest that is in the speeds: a force this recorder does not know. Should stay near 0 | change of motion energy - work of every known impulse | 0.001 |
| `rear_tyre` | m | how far the rear tyre was squashed in this step | the most the solver saw | 0.00001 |
| `front_tyre` | m | the same, front | the most the solver saw | 0.00001 |
| `rear_shaft` | m | how far the rear shock itself is pushed in: less than the wheel, by the lever | the leg's own sums | 0.00001 |
| `e_tyre` | J | energy stored in the squashed tyres | the sum of their force over the squash | 0.001 |
| `rider_dx` | m | how far the rider is from his seat, along the bike; forward is + | the rider's place in the bike's own axes | 0.00001 |
| `rider_dy` | m | the same, up from the seat is + | the rider's place in the bike's own axes | 0.00001 |
| `rider_hold` | N | force between the rider and the bike, through his legs and arms | the rider's own sums | 0.01 |
| `w_rider` | J | work of the rider's legs and arms on bike and rider since the start; + added by his muscles, - taken up, as in a landing | their force x mean speed, on both | 0.001 |
| `spin` | Nms | angular momentum of everything about its common centre of mass: how much turning there is in bike, wheels and rider together; nose rising is +. In the air only `spin_help` can change it | sum of inertia x turn and mass x place x speed | 0.0001 |
| `spin_help` | Nms | turning given from outside by the help since the start: balance, leaning and control in the air | the torque our step applies x step | 0.0001 |
<!-- /fields -->

Codes in `rear_ground` and `front_ground`: <!-- grounds -->
0 hard, 1 grass, 2 snow, 3 rock, 4 scree, 5 mud, 6 sand, 7 ice, 8 bed, 9 wood
<!-- /grounds -->

### How the energy is counted

Each step, the recorder notes the speeds of the three bodies (bike, two wheels) before and after, and every push they got in between: gravity, springs, engine, brakes, ground, our own extra forces. A push that takes a body from speed v to speed w does work of push × (v + w) / 2. That is exact, so the works of all pushes must add up to the change of motion energy. `e_miss` is what is left over. It is 0.000 J in the browser and at most about 0.01 J in Java, which has 32-bit numbers; `check` fails above 0.05 J. This proves that no force is forgotten and none is counted twice.

What cannot be told apart, and is therefore in `e_rest`:

- The library moves in whole steps: it changes the speed first and then moves with the new speed, which is not quite the smooth motion. Springs and the firm stop lose or gain a little by this.
- When a wheel sinks into the ground or leaves its guide, the library shifts it back. That changes its height with no force.

To be kept in mind when reading:

- Before v2 the rider was part of the bike's mass and could not move: `rider_mass` was 0, and `rider_x`, `rider_y` were the centre of mass of bike and rider as one piece. Since v2 they are his own, and `vx`, `vy` are those of the frame without him.
- In v0 the tyres were hard, and `l_hit` was what a real tyre would have swallowed. Since v1 it is what the tyre's damping takes.
- In v0 the sign of `rear_spring` and `rear_stop` was described the wrong way round. The numbers were always as the table says now: pushing wheel and bike apart is -.
- With nothing pressed, the engine's drag is a small torque on the rear wheel; it is counted under `rear_brake` and `l_brake`. Rolling back is done by the rear motor and counts as `drive`.
- Lean and balance help are torques from nowhere, not weight that moves. `h_lean`, `h_balance` and `h_air` say how much energy they add, `spin_help` how much turning. Before v2 all leaning was of this kind; now the help gives what the rider's weight does not. `w_rider` is the work of his legs and arms.

## The rides

`telemetry/scenarios.txt` holds them with a sentence each: rest, one bump, a row of bumps, a row of low waves (since v1), drops from 0.3, 1, 2 and 4 m, landings on the nose and the tail, hard start, full brake, rolling back, spinning in the air, rocks, long climbs on hard ground, mud, sand and loose stones, a jump with lean, 14 s of level 8 and 14 s of a mountain trail. All eight bikes ride all of them.

The inputs are fixed: the same buttons at the same step, whatever the bike does. For climbs, rocks and the two real tracks a simple rider made them once for each bike (`inputs`), because without leaning most bikes fall over. A ride ends early at a fall.

**Random numbers.** Mud, dust and stones flying about use random numbers. They get a fixed seed, the same in both games. They do not touch the ride, with one exception: in mud they decide when dirt sticks to the bike, and dirt takes engine power. Another seed moves the bike by about 2 cm after 6 s of mud, and by nothing in every other ride.

## A baseline

v0 is 3.1 MB. To keep later ones as small, only the bikes named under `trace` in `scenarios.txt` are stored step by step.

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

- Each ride has a time `agree` in `scenarios.txt`, up to which it is compared: the whole ride for most, 0.75 s to 3 s for bumps, rocks, climbs, the jump and the two real tracks. After that nothing is claimed.
- A hit may come up to 2 steps (17 ms) earlier or later in one game: each value is held against the range the other game had around that moment.
- There are two tolerances, for calm rides (rest, one bump, brake, rolling back) and for rides with landings or a slipping wheel, and a third, much tighter, for the mean of a ride.
- They were measured once more for v2, with the moving rider. Two rides are now compared for less time, rather than making the tolerances ten times wider for all: the rocks for 1 s instead of 1.5, where رعد (orange) touches a stone a step apart and rides on differently, and the jump for 2.2 s instead of all of it, because رعد lands it on its nose.
- `start` counts among the rides with hits since v1: its rear wheel spins, and its front wheel comes down from a wheelie. In v0 it was called calm.
- The tolerances were measured again for v1. Most got tighter. Some got wider, nearly all from two bikes on the rocks, where the two games now touch a stone a step apart a little earlier than before; the time compared there stayed the same.
- Allowed is twice the measured difference, rounded up to two digits. Twice, because the rides are always the same: the room is only for small changes to come, not for chance.

Each cell: measured / **allowed**. Fields left out are equal.

<!-- tolerance -->
| Field | Unit | Calm rides | Rides with hits | Means | Worst, with hits |
| --- | --- | --- | --- | --- | --- |
| `x` | m | 0.0037 / **0.0074** | 0.0608 / **0.13** | 0.0119 / **0.024** | rocks orange |
| `y` | m | 0.00035 / **0.0007** | 0.0549 / **0.11** | 0.00831 / **0.017** | jump orange |
| `angle` | rad | 0.0013 / **0.0026** | 0.0717 / **0.15** | 0.0128 / **0.026** | jump orange 2.19 s |
| `vx` | m/s | 0.00402 / **0.0081** | 0.322 / **0.65** | 0.0643 / **0.13** | rocks orange 0.68 s |
| `vy` | m/s | 0.0426 / **0.086** | 0.259 / **0.52** | 0.0422 / **0.085** | jump blue 2.19 s |
| `turn` | rad/s | 0.0417 / **0.084** | 0.387 / **0.78** | 0.0326 / **0.066** | jump blue 2.19 s |
| `rear_x` | m | 0.00352 / **0.0071** | 0.0649 / **0.13** | 0.019 / **0.038** | rocks orange |
| `rear_y` | m | 0.000347 / **0.0007** | 0.109 / **0.22** | 0.0143 / **0.029** | jump orange |
| `rear_spin` | rad/s | 0.0145 / **0.029** | 2.41 / **4.9** | 0.125 / **0.25** | rocks red 0.79 s |
| `rear_travel` | m | 0.000674 / **0.0014** | 0.0256 / **0.052** | 0.00119 / **0.0024** | jump blue 2.19 s |
| `rear_travel_v` | m/s | 0.0763 / **0.16** | 1.65 / **3.3** | 0.0131 / **0.027** | rocks orange |
| `rear_spring` | N | 1.14 / **2.3** | 37.8 / **76** | 0.48 / **0.96** | rocks orange 0.82 s |
| `rear_stop` | N | 5.67 / **12** | 43.6 / **88** | 0.16 / **0.32** | jump red 2.15 s |
| `rear_touch` |  | 0 / **0** | 1 / **1** | 0 / **0.023** | drop2 maxi 0.68 s |
| `rear_grip` |  | 0 / **0.0002** | 1.47 / **3** | 0.0151 / **0.031** | drop2 maxi 0.68 s |
| `rear_load` | N | 1.68 / **3.4** | 135 / **270** | 0.64 / **1.3** | rocks red |
| `rear_push` | N | 1.15 / **2.3** | 106 / **220** | 0.44 / **0.88** | jump red 2.15 s |
| `rear_slip` | m/s | 0.00754 / **0.016** | 9.75 / **20** | 0.0424 / **0.085** | jump blue 2.15 s |
| `rear_ratio` |  | 0.0067 / **0.014** | 1 / **2** | 0.0039 / **0.0078** | jump blue |
| `front_x` | m | 0.00399 / **0.008** | 0.0596 / **0.12** | 0.0148 / **0.03** | rocks orange |
| `front_y` | m | 0.000741 / **0.0015** | 0.0594 / **0.12** | 0.0116 / **0.024** | rocks orange |
| `front_spin` | rad/s | 0.0131 / **0.027** | 4.39 / **8.8** | 1.3 / **2.6** | rocks orange 0.68 s |
| `front_travel` | m | 0.00114 / **0.0023** | 0.0143 / **0.029** | 0.00316 / **0.0064** | rocks orange 0.69 s |
| `front_travel_v` | m/s | 0.0698 / **0.14** | 2.28 / **4.6** | 0.0055 / **0.011** | rocks orange 0.68 s |
| `front_spring` | N | 1.52 / **3.1** | 52.3 / **110** | 0.53 / **1.1** | rocks orange |
| `front_stop` | N | 8.86 / **18** | 32.5 / **65** | 0.14 / **0.28** | jump blue 1.73 s |
| `front_touch` |  | 0 / **0** | 1 / **1** | 0 / **0.075** | rocks orange 0.04 s |
| `front_grip` |  | 0 / **0.0002** | 1.47 / **3** | 0.0474 / **0.095** | hard scram 2.49 s |
| `front_load` | N | 3.58 / **7.2** | 201 / **410** | 0.78 / **1.6** | rocks blue |
| `front_push` | N | 0.212 / **0.43** | 45.6 / **92** | 0.43 / **0.86** | rocks orange |
| `front_slip` | m/s | 0.004 / **0.008** | 2.38 / **4.8** | 0.0688 / **0.14** | level scram 0.67 s |
| `front_ratio` |  | 0.00117 / **0.0024** | 0.27 / **0.54** | 0.0078 / **0.016** | level scram 0.67 s |
| `rider_mass` | kg | 0 / **0.0002** | 0 / **0.0002** | 0 / **0.0002** | bumps trail 0.00 s |
| `rider_x` | m | 0.00365 / **0.0073** | 0.0838 / **0.17** | 0.0216 / **0.044** | rocks orange |
| `rider_y` | m | 0.000473 / **0.00095** | 0.0538 / **0.11** | 0.00587 / **0.012** | jump orange 2.19 s |
| `mass_x` | m | 0.00363 / **0.0073** | 0.0682 / **0.14** | 0.0145 / **0.029** | rocks orange 0.99 s |
| `mass_y` | m | 0.000281 / **0.00057** | 0.0513 / **0.11** | 0.00605 / **0.013** | jump orange 2.19 s |
| `rpm` | rpm | 7.6 / **16** | 1080 / **2200** | 63.4 / **130** | mud orange 1.02 s |
| `offer` | Nm | 0 / **0.0002** | 2.9 / **5.8** | 0.0284 / **0.057** | rocks blue 0.48 s |
| `drive` | Nm | 0.13 / **0.26** | 7.89 / **16** | 0.16 / **0.32** | rocks orange 0.64 s |
| `rear_brake` | Nm | 0.462 / **0.93** | 0.462 / **0.93** | 0.0054 / **0.011** | start trail 0.00 s |
| `front_brake` | Nm | 0 / **0.0002** | 0 / **0.0002** | 0 / **0.0002** |  |
| `mud` |  | 0 / **0.0002** | 0.0181 / **0.037** | 0.0018 / **0.0036** | mud orange 0.96 s |
| `air` | s | 0 / **0.0002** | 0.0084 / **0.017** | 0.0029 / **0.0058** | jump blue |
| `awake` |  | 1 / **1** | 1 / **1** | 0 / **0.0048** | drop03 trail 2.83 s |
| `e_move` | J | 0.0382 / **0.077** | 7.44 / **15** | 1.88 / **3.8** | rocks orange |
| `e_turn` | J | 0.0151 / **0.031** | 5.81 / **12** | 1.52 / **3.1** | rocks blue 0.96 s |
| `e_height` | J | 0.0158 / **0.032** | 2.8 / **5.6** | 0.34 / **0.68** | jump orange |
| `e_spring` | J | 0.0115 / **0.023** | 0.828 / **1.7** | 0.111 / **0.23** | jump red 2.19 s |
| `w_engine` | J | 0.05 / **0.1** | 4.89 / **9.8** | 1.98 / **4** | rocks orange 0.87 s |
| `l_damper` | J | 0.0391 / **0.079** | 13.2 / **27** | 3.31 / **6.7** | rocks orange 0.99 s |
| `l_slip` | J | 0.0602 / **0.13** | 1.99 / **4** | 0.454 / **0.91** | jump red 2.19 s |
| `l_hit` | J | 0.201 / **0.41** | 17.8 / **36** | 5.26 / **11** | rocks orange 0.84 s |
| `l_brake` | J | 0.093 / **0.19** | 0.309 / **0.62** | 0.075 / **0.15** | jump green 2.19 s |
| `l_drag` | J | 0 / **0.002** | 1.46 / **3** | 0.25 / **0.5** | scree red 2.99 s |
| `l_air` | J | 0.002 / **0.004** | 0.281 / **0.57** | 0.051 / **0.11** | jump orange |
| `l_guide` | J | 0.00239 / **0.0048** | 2.65 / **5.3** | 0.402 / **0.81** | jump blue 2.17 s |
| `h_balance` | J | 0.00221 / **0.0045** | 0.983 / **2** | 0.061 / **0.13** | jump orange 2.17 s |
| `h_lean` | J | 0 / **0.002** | 0.667 / **1.4** | 0.244 / **0.49** | rocks orange |
| `h_air` | J | 0 / **0.002** | 1.33 / **2.7** | 0.373 / **0.75** | jump green |
| `e_rest` | J | 0.00266 / **0.0054** | 0.367 / **0.74** | 0.076 / **0.16** | rocks orange |
| `e_miss` | J | 0.001 / **0.002** | 0.005 / **0.01** | 0.003 / **0.006** | scree red |
| `rear_tyre` | m | 0.0000985 / **0.0002** | 0.019 / **0.038** | 0.00039 / **0.00078** | rocks orange 0.82 s |
| `front_tyre` | m | 0.0014 / **0.0028** | 0.0185 / **0.037** | 0.00024 / **0.00048** | rocks orange 0.68 s |
| `rear_shaft` | m | 0.000276 / **0.00056** | 0.00956 / **0.02** | 0.00045 / **0.0009** | jump blue 2.19 s |
| `e_tyre` | J | 0.239 / **0.48** | 6.46 / **13** | 0.137 / **0.28** | rocks orange |
| `rider_dx` | m | 0.000424 / **0.00085** | 0.0101 / **0.021** | 0.00224 / **0.0045** | jump green 2.19 s |
| `rider_dy` | m | 0.000202 / **0.00041** | 0.0143 / **0.029** | 0.00095 / **0.0019** | jump blue |
| `rider_hold` | N | 0.09 / **0.18** | 13.2 / **27** | 0.61 / **1.3** | jump blue |
| `w_rider` | J | 0.007 / **0.014** | 1.73 / **3.5** | 0.456 / **0.92** | rocks orange 0.99 s |
| `spin` | Nms | 0.0399 / **0.08** | 0.621 / **1.3** | 0.0752 / **0.16** | jump blue |
| `spin_help` | Nms | 0.00198 / **0.004** | 0.666 / **1.4** | 0.0875 / **0.18** | jump orange 2.17 s |
<!-- /tolerance -->

## What v0 did

This is the list the suspension was built from; what became of it is in [SUSPENSION.md](SUSPENSION.md#before-and-after).

Browser numbers; Java's are the same within the tolerances. Where a range is given, it goes over the eight bikes. All of it, bike by bike: `node tools/telemetry.mjs findings now --game web`, run on the commit named in `telemetry/v0/about.json`.

| What | Measured | What it means |
| --- | --- | --- |
| Bottoming out | A drop from 0.3 m already goes 38 to 47 mm past the firm stop; from 1 m 83 to 92, from 4 m 182 to 202 | The springs hold the standing bike and little more: 140 to 172 mm of the 184 to 234 mm are used up at rest. Every landing is caught by the stop |
| Hard landings | The ground pushes with 6 to 7 times the weight after 0.3 m, 11 to 12 after 1 m, 19 to 21 after 4 m | As above, and the tyres are hard |
| Bounce | After 1 m both wheels leave the ground again for 0.15 to 0.27 s, after 4 m for 0.7 to 1.1 s; the bike rises again by 16 to 28% of the drop | The stop throws the bike back; one damping number serves both directions |
| Slow to calm down | 1.3 to 1.7 s of rocking up and down after 0.3 m, 2.4 to 2.7 s after 4 m; 1.8 to 2.3 s after simply being put down | Damping is 0.4 to 0.5 of what would stop it without swinging |
| Nose and tail landings | The bike lands turning at about 1.1 rad/s and is whipped round at up to 5.1 (nose) or 3.9 (tail); the other wheel is off the ground again for 0.4 to 0.5 s after it came down | One end's hit is passed to the other |
| Bumps | On a row of low bumps each wheel is in the air for about half of the time (47 to 58%) | The wheel does not follow the ground; the body is shaken instead |
| The bikes hardly differ | Past the stop, 4 m: 182 mm for the best, 202 for the worst; front and rear are the same on every bike | A scooter lands like a motocross bike. There is one spring setting for both wheels |
| Wheelspin | On the start 21 to 32% of the engine's work goes into slip, up to 12.9 m/s of it. In mud 40 to 64%, with the wheel spinning 6.5 to 12.7 m/s faster than the ground all the way up | Friction is the same at any slip, so spinning costs no grip and easing off wins none |
| Full brake | The rear wheel is locked for 66 to 93% of the time (supermoto 25%), the front never; 87 to 91% of the load is on the front wheel, on the supermoto all of it | The supermoto stands on its front wheel |
| Air | Thrown up turning at 2 rad/s, every bike turns the other way at 0.71 after half a second, with no button pressed | The help in the air decides the turning, not the momentum |
| Energy | 12 to 20% of a 4 m drop, and 7% of the engine's work in level 8, disappear in the stepping (`e_rest`). In every ride the sum ends below zero | No ride ends with energy it did not earn, but the hard stop is too stiff for the step, so part of the damping is an accident of the arithmetic. During a landing the balance swung up by 22 to 33 J within 0.1 s. That swing was in the recorder, not in the bike: it took the damper's force from the wheel's speed after a hit in the middle of the step. Since v1 it uses the joint's own impulse, and the swing is gone. The energy really held never rose by more than 1.4 J without the engine |
| At rest | Moves by at most 0.25 mm after 3 s, and the library then puts the bike to sleep | No trembling. This is good and must stay |
| Sideways guide | Hits push the wheel back against its guide, which swallows 4% of the engine's work in level 8 | Real forks lean back and give way a little; ours cannot |

The first eight lines and the last but one were the targets for the suspension.
