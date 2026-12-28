# The bikes

What the real classes can do, where each number comes from, and what the game makes of it. The game's own numbers are in [`web/physics.js`](../web/physics.js); this page explains them. Real model names appear here as sources only, never in the game.

Marks: **[n]** has a source, below. **(c)** is worked out from sourced numbers. **(j)** is our judgement.

## The real classes

| Our bike | Class it follows | Power | Torque | Weight | Wheelbase | Clearance | Travel front / rear | Tyres |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| سهم | 450 trail bike with lights | not published | not published | 132 kg [4] | 1496 mm [4] | 320 mm [4] | 305 / 300 mm [4] | 80/100-21, 120/80-18 [4] |
| غزال | classic scrambler, 900 cc | 64.1 bhp at 7250 [5] | 80 Nm at 3250 [5] | 223 kg [5] | 1445 mm [5] | not found | 120 / 120 mm [5] | 100/90-19, 150/70-17 [5] |
| ليل | maxi scooter, 400 cc | not found | not found | 218 kg [6] | 1580 mm [7] | 125 mm [7] | 109 / 99 mm [7] | 120/70-15, 150/70-13 [7] |
| جمر | 450 motocross (red) | 53.3 hp at 9800 [1] | 32.2 lb-ft at 6900 [1] | 112 kg [1] | 1481 mm [1] | 328 mm [1] | 310 / 310 mm [1] | 21 in front, 19 in rear [1] |
| ديب | 450 motocross (green) | 52.6 hp at 9480 [1] | 32.8 lb-ft at 6730 [1] | 109 to 112 kg [1] | 1485 mm [1] | 340 mm [1] | 305 / 307 mm [1] | same [1] |
| رعد | 450 motocross (orange) | 55 hp, 2022 model [1] | 34.3 lb-ft, 2022 model [1] | 106 kg [1] | 1485 mm [1] | 370 mm claimed [1] | 310 / 300 mm [1] | same [1] |
| قرش | 450 motocross (blue) | 48.9 hp at 9700 [1] | 29.3 lb-ft at 7100 [1] | 111 kg [1] | 1485 mm [1] | 330 mm [1] | 310 / 317 mm [1] | same [1] |
| شرار | 690 supermoto | 66 hp claimed, at the engine [1] | 73 Nm, 2026 model [1] | 140.5 kg without fuel [1] | 1480 mm [1] | 270 mm [1] | 250 / 250 mm [1] | 17 in road tyres [1] |

The red, green and blue 450 were measured by the same magazine and may be compared with each other. The orange figure is from another year, and the 690 and the 900 are makers' claims at the engine, which read higher than a wheel dyno.

Character of the 450s, from the testers listed in [1]: red revs most freely and is strongest; orange is the lightest and mild at the bottom; blue pulls hardest low down in feel, less at the top; green is not the strongest anywhere but easy at every speed.

### Gears and top speed

- 450 motocross: gears 2.133, 1.706, 1.421, 1.211, 1.043; primary 2.357, final 3.769 [2]. At 11000 rpm on a 120/80-19 tyre (2.12 m round) that is 151 km/h (c). No measured top speed was found.
- 690 single: primary 36:79; gears 14:35, 16:28, 21:28, 21:23, 23:22 [3]. The page does not show sixth; we assume 23:20 (j).
- Trail bike: six wide gears, 13/51 chain [4]; the ratios are not published. Scrambler: five gears [5], no ratios. Scooter: belt drive [7].
- No measured top speeds were found for any of them, so the order of top speeds in the game is judgement (j).

## What stops a motorcycle on a climb

1. **Grip.** The rear tyre can push with its load times the friction. At the moment the front wheel is about to lift, the whole weight is on the rear tyre, so the steepest slope is the one whose tangent equals the friction (c). Mud and sand have little friction, so grip ends the climb there.
2. **Tipping over backwards.** Pushing hard, or a steep slope, moves the load to the rear wheel until the front lifts; past that point more gas only turns the bike over. A higher centre of mass makes it come sooner [8]. For wheels L apart and a centre of mass h above the ground, halfway between them, it comes at a slope with tangent (L/2)/h (c). The rider leaning forward moves the limit.
3. **Power for the weight.** Climbing at speed v costs weight × v × sine of the slope (c). A weak or heavy bike still climbs, only slower.
4. **Tyres and clearance.** Knobbly tyres dig in; road tyres slide on loose ground but hold best on hard ground. A low belly catches on rocks and logs.

Friction by ground: a table [9] gives 0.72 for a car tyre on dry asphalt and 0.35 on grass. We found no trustworthy numbers for mud, sand and rock, so those in the game are judgement (j): they are the game's old ones, which its levels were built on.

## From the real numbers to the game

The game is not a simulator: 50 px is a metre, gravity is 13.5 m/s² and the top speeds are about a third of the real ones. The real differences are kept in order but made smaller, so that every bike can finish every track.

| Number | How it was scaled |
| --- | --- |
| `mass` | (weight + 75 kg rider) / the red bike's 187 kg, to the power 0.6 (c). The rider's 75 kg and the 9 kg of fuel for the 690 are ours (j) |
| `power` | 108 for the red bike, times the square root of (power / weight with rider) against the red bike (c), engine claims first cut by 12% for the drive (j); then moved by up to 7% for the testers' words and after riding (j). Trail bike and scooter: judgement, there was no source (j) |
| `pull` | Six points of the torque curve. The rpm of the peaks follow the dyno figures [1]; the lower half follows the testers' words, not a measurement (j). Blue is stronger at the bottom and weaker at the top than its dyno figure alone says |
| `gears` | Each gear's share of the top speed, from the real ratios (c), then to the power 1.6 for the 450s and 1.25 for the 690 (j), because the game is ridden mostly between a fifth and four fifths of the top speed. Trail bike and scrambler: judgement (j) |
| `max` | Judgement (j): 620 for the scooter to 655 for red, 700 for the supermoto |
| `stand` | Height of the drawing above the ground when the bike stands (j). It is what `sag` was |
| `front`, `rear`, `tyre` | The [suspension](#suspension) |
| `belly` | Real clearances differ more than the game shows; with the real 125 mm the scooter would hang on every log. Its small wheels already bring it lower; `belly` adds a pixel (j) |
| `rider` | The moving part is two thirds of a 75 kg rider, 50 kg (j): 27% of a 450 with its rider, less on the heavier bikes (c). His place is judged from the drawing (j); how far he goes is what the drawn arms and legs allow (c). See [RIDER.md](RIDER.md) |
| `help` | The leaning force is what it was before the rider moved (j); the rest is judgement, found by riding (j) |
| wheel size | 18.4 px for the 450s, 16.5 px for the supermoto, 18.8, 17.6 and 15.6 px for the first three: from their drawings |
| `com`, `agile`, `steady`, `scrape`, `brake` | Judgement (j), in the order that weight, seat height and the testers suggest. No measured centre of mass was found |
| `grip`, `drag` | Judgement (j), from the kind of tyre: knobbly, dual purpose, road |
| `tread`, `ease` | The kind of tyre from the makers' sheets [1] [4] [5] [7]; what it does to the curve, and how much the help against spinning takes, is judgement (j), found by riding. See [TYRES.md](TYRES.md) |
| `ears` | How loud and how high the bike's own sounds are: judgement (j). Only heard, never felt. See [SOUNDS.md](SOUNDS.md) |
| `wheel` | How hard a wheel is to turn: half of its old mass × radius² (c), the same as before; front and rear can now differ |

### Suspension

Explained, with all the words, in [SUSPENSION.md](SUSPENSION.md). Front / rear; lengths in mm of the game (50 px is a metre), forces in the game's newtons.

| Bike | Real travel | Travel | Spring, N/m | Compression | Rebound | Hold | Moves with the wheel | Lever |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| سهم | 305 / 300 [4] | 305 / 300 | 190 / 190 | 17 / 16.5 | 11 / 11 | 3 / 2.6 | 9% / 11.5% | 2.9 to 2.5 |
| غزال | 120 / 120 [5] | 245 / 240 | 295 / 300 | 26 / 25.5 | 17 / 17 | 3 / 2.8 | 9% / 11.5% | 2.6 to 2.4 |
| ليل | 109 / 99 [7] | 230 / 225 | 312 / 300 | 26 / 25 | 16 / 16 | 3 / 2.8 | 8% / 15% | 2.2 to 2.1 |
| جمر | 310 / 310 [1] | 320 / 320 | 190 / 185 | 18 / 17 | 11 / 11 | 3.2 / 2.6 | 8.5% / 11% | 2.9 to 2.4 |
| ديب | 305 / 307 [1] | 315 / 315 | 180 / 195 | 17 / 16.5 | 11 / 11 | 3.2 / 2.6 | 8.5% / 11% | 2.9 to 2.4 |
| رعد | 310 / 300 [1] | 320 / 310 | 182 / 180 | 17 / 16.5 | 10.5 / 10.5 | 3.2 / 2.6 | 8.3% / 10.8% | 2.9 to 2.5 |
| قرش | 310 / 317 [1] | 320 / 325 | 188 / 180 | 18 / 17 | 11 / 11 | 3.2 / 2.6 | 8.5% / 11% | 2.9 to 2.4 |
| شرار | 250 / 250 [1] | 265 / 265 | 265 / 255 | 24 / 22 | 15 / 14 | 3 / 2.6 | 8% / 10% | 2.8 to 2.4 |

- **Travel:** the order is the real one (c), the differences are smaller (j). With a real 100 mm the scooter would bottom out on every jump of the game.
- **Spring and preload:** chosen so that the bike stands at 27 to 35% of its travel (c), as real ones are set up (j: a common rule of thumb, no source collected).
- **Compression, rebound, hold, rubber:** judgement (j), found by measuring landings from 0.3 to 4 m, waves and climbs on every bike, and then the 100 levels. The heavy bikes need more of everything.
- **Moves with the wheel:** share of the bike with its rider, front / rear (j). Highest at the rear of the scooter, whose engine swings with the wheel. Before, each wheel was 11.7% on every bike.
- **Lever:** judgement (j), typical of a rear linkage: 2.9 mm of the wheel for 1 mm of the shock at the start, less at the end. The scooter has nearly none.
- **Tyre:** 4000 to 5200 N/m, about 20 times the spring (j); a standing 450 squashes it by 7 mm. The rim is reached at 50 mm, on the low road tyres of the supermoto at 40.

Some older numbers moved with it. `brake` went up by 5 to 10% on all bikes but the scooter, so that braking straight out of full gas is as short as before while the nose dives. ديب got 1.1% more top speed (645 to 652), or it would no longer be sure of the last mountain trail, and a lower centre of mass (17 to 15.5 px), so that it still is the 450 whose front wheel stays down best. Two grips went down, because wheels that stay on the ground climb better, and these bikes got up a trail now and then that is not theirs: شرار in mud from 0.72 to 0.66 (trails 4 and 7), so that it again takes about 5% more grip than it has to get up, غزال in sand and loose stones from 0.87 to 0.845 (trail 9). No bike got more power.

The mass is the same for everything that turns the bike, so a heavy bike is not harder to balance; `agile` alone says how fast it leans. That is on purpose: controls stay friendly.

The engine's rpm and gear are the ones you hear (`SOUND.motor`): the pull comes from the torque curve at that rpm and gear, and drops for a moment at each gear change. The bike changes down late, so out of a corner you feel what the engine has at low rpm.

Two helps apply to every bike. The clutch lets through at most 24 m/s² of push, so no start is wild. A bike caught between logs or stones with the gas held for 1.6 s is hopped out by its rider; this never happens on a climb.

### After the rider got a weight of his own

Issue #22. Every bike weighs the same as before and has its weight in the same place while the rider sits. Two numbers moved:

- `brake` went up by 4 to 16% on all bikes. With the rider moving forward on his own, braking had become up to 8% longer; now it is as short as before, on قرش 5% shorter.
- قرش got 1.5% less power (99 to 97.5). In the air the bike no longer loses speed to the library's own drag, so jumps are a little longer, and it had come within 1% of clearing the split of trail 11, which is not its trail. Before it was 3%.

No bike got more power (قرش got less). Steepest climbs on rock, mud and sand end 1 to 3 degrees earlier on some bikes.

### After the tyres learned to slip

Issue #23. Grip is no longer one number but a curve, so the numbers of grip were set again, bike by bike, until each climbed mud, sand, loose stones and rock as steeply as before (within a degree, measured to a quarter of a degree). What changed for the bikes:

- `grip` in mud and sand moved by up to 7%, for شرار in mud 12%, against new numbers for the ground. On hard ground غزال, ليل and شرار got 3, 6 and 2% less: with the ground's own higher peak the first two would have climbed steeper than the supermoto, whose road tyres should be best there. On rock ليل got 3% more and غزال 1.5% less.
- `power` went up by 0.5 to 1.5% on six bikes (not سهم and غزال): this pays for the rolling resistance, which was not there before. Without it ديب and رعد had no room left on trails 10 and 12. On hard ground the times on the bench moved by less than 1% over 120 m; flat mud and sand are crossed 3 to 19% faster, because less is spun away.
- Pushing through mud, sand and loose stones takes less (1.35 to 1.15, 0.8 to 0.6, 0.35 to 0.22), because rolling resistance does the rest.

## The test bench

Every bike on the same made-up roads in the desert, with half of the balance help. Browser: `node tests/ride.mjs bench`. Java: `Check bench`. Both assert who is better at what.

| Bike | `start` | `corner` | `straight` | `top` | `brake` | `hard` | `rock` | `mud` | `sand` | `hill` | `bog` | `dune` | `stones` | `turn` | `lift` |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| سهم | 0.42 | 0.55 | 9.85 | 12.8 | 3.3 | 57 | 49 | 29 | 37 | 4.11 | 4.10 | 3.56 | 3.02 | 0.46 | 9.0 |
| غزال | 0.42 | 0.54 | 9.79 | 12.9 | 3.2 | 57 | 47 | 25 | 31 | 4.08 | 4.59 | 3.59 | 3.65 | 0.51 | 10.2 |
| ليل | 0.54 | 0.66 | 10.31 | 12.3 | 3.0 | 56 | 42 | 23 | 29 | 4.68 | 4.80 | 3.90 | 3.73 | 0.53 | 4.7 |
| جمر | 0.45 | 0.56 | 9.65 | 13.1 | 3.7 | 57 | 50 | 31 | 40 | 3.89 | 3.88 | 3.44 | 2.98 | 0.44 | 10.8 |
| ديب | 0.48 | 0.55 | 9.72 | 13.0 | 3.5 | 57 | 49 | 31 | 39 | 3.97 | 3.90 | 3.48 | 3.17 | 0.44 | 9.9 |
| رعد | 0.45 | 0.61 | 9.72 | 13.0 | 3.7 | 57 | 50 | 31 | 40 | 3.95 | 3.91 | 3.47 | 3.07 | 0.38 | 11.1 |
| قرش | 0.45 | 0.50 | 9.92 | 12.7 | 3.3 | 56 | 49 | 32 | 40 | 4.08 | 3.97 | 3.53 | 2.98 | 0.45 | 10.1 |
| شرار | 0.39 | 0.54 | 9.06 | 14.0 | 2.9 | 58 | 46 | 19 | 25 | 3.83 | 6.58 | 3.96 | 3.38 | 0.47 | 10.7 |

- `start`: seconds to 6 m/s. `corner`: braked to 3.5 m/s, then seconds to 9 m/s. `straight`: seconds for 120 m. `top`: m/s at its end. `brake`: metres from 10 m/s.
- `hard`, `rock`, `mud`, `sand`: steepest climb in degrees, arriving at 3 m/s; the hill is 14 m long along the ground.
- `hill`: seconds for 40 m at 24 degrees. `bog`, `dune`: 40 m of flat mud and sand. `stones`: 16 m of rocks.
- The last two rows are the quad, with two and with four driven wheels.
- `turn`: seconds in the air to turn 69 degrees back. `lift`: degrees the front wheel comes up on full gas with the hands still.

The Java game must agree with this table: within 1 degree for climbs and `lift`, 10% for `corner`, `brake` and `stones` (a bounce more or less), 4% for the rest. The physics libraries round differently, so they cannot be equal.

Before issue #21 climbs in mud and sand ended one degree earlier on most bikes and `lift` was 2 to 3 degrees higher: the wheels now stay on the ground. قرش is 9% faster out of corners and over stones. Braking is up to 10% shorter (سهم) and up to 6% longer (جمر); the other times moved by less than 6%.

Read it with care: on hard ground the supermoto's sticky tyres also climb steepest. On everything loose the 450s do.

## The quad

فهد, number nine (index 8, `quad`): a big utility quad with a button for four-wheel drive, for [issue #37](https://github.com/mhashem/games-motocross/issues/37). It comes in black only. Our own bodywork, no brand, name or logo; the numbers are those of a real 700 class machine.

| | Real | Game | Mark |
| --- | --- | --- | --- |
| Engine | 675 cc single, 102 x 82.6 mm [10] | voice `utility675`: 1300 to 6900 rpm, deep and muffled | sound (j) |
| Power, top speed | about 38 hp, 63 mph: from a magazine, quoted in the issue; the maker gives neither. The gears give 62 mph at 6500 rpm on 25 inch tyres (c) | `power` 62 (red 450: 109), `max` 560 px/s = 11.2 m/s (red: 13.1) | power by the formula of the table above (c); `max` (j): low, but not a third below the others as in reality |
| Gearbox | automatic, torque converter, three gears: 2.052, 1.375, 0.933; primary 1.333, secondary 2.000, final 3.154 rear and 3.231 front [11] | gears .46, .69, 1.03 of the top speed; it changes by itself, as every bike here | order of the ratios (c) |
| Pull at a standstill | 52 Nm (j) x 17.3 in first (c) x 1.8 in the converter (j), less 15% (j): about as much as it weighs | 15 m/s² against a gravity of 13.5 | (c) from guesses |
| Weight | 699 to 701 lb with all fluids [10] [12] = 317 kg, and 75 kg of rider | `mass` 2.1: the real ratio to a 450, 392 / 187, not softened by the power 0.6 as for the others | (c) |
| Wheelbase | 50.6 in = 1285 mm [10] [12] | 69.5 px (450: 80) | (c) |
| Tyres | 26x8-12 and 26x10-12 [10] [12] at 4.4 and 3.6 psi [11] | radius 17.85 px; stiffness for its load half of a 450's, rim at 110 mm; one wheel stands for the two of an axle | size (c), stiffness (j) |
| Suspension | double wishbones; travel 6.9 in front, 8.0 in rear [10] [12] | 175 and 203 mm, the real travel | springs for a third of sag (c), dampers by the 450's ratio (c) |
| Brakes | two 180 mm discs in front, one 170 mm in the rear [10] [12] | `brake` 1.1: 3.6 m from 10 m/s, like a 450 | (j) |
| Seat, length, clearance | 34.8 in, 86.5 in, 9.5 in [12] | drawn so; `belly` -7 gives 14 px = 256 mm | (c) |
| Centre of mass | not published. Four machines of 430 to 710 lb, measured with a rider: 22.8 to 24.1 in = 580 to 613 mm high, 49 to 52% of the weight in front [13] | `com` 7: at 81% of the height of a 450 with its rider (610 mm against about 750, our estimate), as the game's 450 is drawn low too | height (c), the 450's (j) |
| Rider | sits on a wide seat, feet on boards, weight counts less | 50 of 392 kg (13%, on a 450 27%), moves 9 px instead of 13 | (c), way (j) |
| Grip | | hard .93, mud .96, sand .92, rock .98: a little under the knobbly tyres of the 450s; it sinks less (`drag` .85, .8). `tread` balloon | (j) |

### Two wheels or four

Real ones have a switch: two-wheel drive turns the rear axle, four-wheel drive both, through shafts. Every start of the engine puts it back to two [11]. In the game (`four` in `physics.js`, `front()` in `engine.js` and `Engine.java`):

- **One engine.** Its torque is shared by the axles, never doubled. The shaft holds both to one speed. Two tyres that slip alike pull in proportion to what each can hold, so the torque splits that way; a wheel that runs ahead of the other gives its part away (`lock`).
- **What it brings:** in two-wheel drive the front half of the weight presses on wheels that do not pull. In four-wheel drive all of it does.
- **What it costs:** 4% of the force (`loss`) and 5% of the top speed (`top`), for turning the second axle. Judgement (j): the maker only says that steering is lighter in 2WD.
- **It takes 0.35 s** (`time`) to come in or out, while riding.
- The start is in two-wheel drive, as in reality. Over the 100 levels it makes no clear difference to the test rider: 5 tries each took 3265 s with 63 falls in two-wheel drive and 3221 s with 52 in four, without the three levels where luck decides most. It matters on loose climbs and when stuck. The choice is kept from ride to ride. When the machine is held up in two-wheel drive with the gas on, the button blinks.

### Steepest climbs

Degrees, on 18 m of an even climb with half of the balance help: from a standstill / arriving at 3 m/s. The last column is the highest step (px) out of mud. Browser: `node tests/ride.mjs climb`; Java: `Check climb`, the same within 2 on loose ground and 6 on firm ground.

| | hard | grass | snow | rock | loose stones | mud | sand | ice | step |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| سهم | 55 / 57 | 55 / 57 | 51 / 57 | 45 / 48 | 38 / 41 | 26 / 28 | 33 / 36 | 15 / 15 | 24 |
| غزال | 55 / 57 | 55 / 56 | 49 / 55 | 45 / 46 | 33 / 36 | 23 / 24 | 28 / 30 | 14 / 15 | 20 |
| ليل | 54 / 56 | 53 / 51 | 49 / 52 | 39 / 42 | 31 / 33 | 21 / 22 | 25 / 28 | 14 / 13 | 20 |
| جمر | 53 / 56 | 56 / 58 | 53 / 58 | 48 / 49 | 40 / 45 | 27 / 31 | 35 / 39 | 15 / 14 | 24 |
| ديب | 53 / 56 | 55 / 58 | 52 / 58 | 43 / 48 | 40 / 44 | 27 / 30 | 35 / 38 | 15 / 15 | 24 |
| رعد | 53 / 56 | 54 / 58 | 52 / 58 | 48 / 49 | 39 / 44 | 26 / 30 | 36 / 39 | 15 / 15 | 24 |
| قرش | 54 / 56 | 56 / 58 | 51 / 57 | 40 / 51 | 37 / 44 | 29 / 31 | 35 / 39 | 15 / 15 | 26 |
| شرار | 59 / 59 | 55 / 56 | 48 / 53 | 43 / 45 | 27 / 30 | 19 / 19 | 22 / 24 | 13 / 13 | 16 |
| فهد, two driven wheels | 53 / 55 | 57 / 57 | 56 / 57 | 44 / 45 | 35 / 38 | 24 / 26 | 29 / 33 | 15 / 15 | 22 |
| **فهد, four** | 54 / 55 | 56 / 57 | 56 / 57 | 50 / 50 | 46 / 47 | 37 / 39 | 42 / 43 | 19 / 22 | 38 |

- **On loose ground four driven wheels climb steeper than anything else:** 9 to 13 degrees more than two. With two the quad is a little worse than a 450.
- **On firm ground** nothing changes: there every vehicle ends by tipping over backwards, not by sliding.
- **Against the real one:** we found no measured climbing angle. Another maker allows 25 degrees for its quads [14]; this one gives no number and warns that opening the gas suddenly on a hill can flip it over backwards [11]. Standing still it would tip at about 46 degrees (half the wheelbase over 610 mm, c). So the game's 50 to 57 degrees on firm ground are as generous as those of the motorcycles, and the order between the vehicles is what counts.
- **Calm:** full gas from standing on 30 degrees of hard ground, hands still: its front comes up by 7 degrees; red, orange and blue go over backwards.

### What suits it

It does not have to suit every level. [`web/fit.js`](../web/fit.js) has a letter for each of the 100 levels and the 8 parts of the mountain (`y` suits it, `h` hard, `n` does not), measured with 20 tries each, and what holds it up. Java has the same in `Fit.java`. Nothing in the game reads it yet; it is there for a later version that offers a vehicle only where it suits.

- **98 levels and 5 of the 8 parts of the mountain suit it.** Riding for the clock (20 tries) it gets the star for the time in 98 levels. It misses 46 by a second (39.8 s, target 39) and 87 by seven (105.9, target 99).
- **Hard are levels 35 and 97** (9 of 20 tries, and all 20 but with 9 falls each) **and part 7** (9 of 12). **Parts 3 and 4 it hardly ever gets through** (1 and 3 of 12). What stops it is not the big jumps but loose crates and tyres: a motorcycle hops over them; the low, heavy quad pushes them along, up the next climb, to the edge of a gap or onto falling planks, and loses its run-up. In level 97 it is slow to get away from the hammers.
- A rider who throws in the front axle at the wrong moment has a harder time: on level 20 the test rider first did so in the middle of the climb, pushing crates, and then only 4 of 20 tries came through; with two driven wheels there, all do.
- The big jumps are no trouble: speed pads and ramps throw it as far as the others.
- Daily and drawn tracks: all of 31 and of 40.
- Mountain trails 1 to 4, 8 and 9; on the others it cannot jump the splits (224 px and more across a climb), with two wheels or four. Trail 9, loose stones at 39 degrees, it climbs only with four.

## Mountains

`scree` (loose stones) is our own judgement (j): friction 1.18, tyres hold as on sand, and drag 0.22 against 0.6 for sand.

What stops a bike on a long climb in the game, found with the automatic rider on full gas (17 to 28 m long; about the last angle it still climbs):

| Ground | سهم | غزال | ليل | 450s | شرار |
| --- | --- | --- | --- | --- | --- |
| mud | 28 | 23 | 21 | 31 | 19 |
| sand | 34 | 30 | 27 | 36 or more | 25 |
| scree | 41 | 35 | 33 | 43 or more | 31 |

A `crack` across a hard climb sorts by power instead: at the end of a long climb of 30 degrees the trail bike clears about 415 px, the scrambler and the blue 450 about 430, green and orange 465, red 480 and the supermoto 490 or more; the scooter does not clear 200. The [trails](SPEC.md#mountain-trails-طلعات-الجرد) are built on these gaps.

## Fair times

The star for the time must be within reach of most bikes; `Check fair` proves it with a rider in a hurry, 60 tries on each. Four levels were made easier for this, all four full of hammers or lifts, where a rider who misses one swing waits for the next: 48 (70 to 73 s), 75 (36 to 55 s), 85 (39 to 45 s) and 90 (65 to 72 s). Level 75 was already out of reach for most bikes before this change. Some levels still suit some bikes better: on the supermoto the test rider gets the time star of level 51, which is nearly all mud, only once in 60 tries (28.7 s against 30). Before the tyres learned to slip he never did.

## Sources

1. Collected with their links in [issue #9](https://github.com/mhashem/games-motocross/issues/9): Dirt Rider dyno tests, makers' sheets and comparison tests. We did not open these again.
2. 450 motocross owner's manual, 2022: [manualslib.com](https://www.manualslib.com/manual/2423458/Honda-Crf450r-2022.html?page=78)
3. 690 supermoto manual: [manualsdir.com](https://www.manualsdir.com/manuals/161826/ktm-supermoto-690.html?page=139). An older 690 than the one in the table.
4. 450 trail bike, maker's sheet: [hondanews.com](https://hondanews.com/en-US/powersports/releases/2022-honda-crf450rl-specifications)
5. Scrambler, maker's sheet: [triumphmotorcycles.co.uk](https://www.triumphmotorcycles.co.uk/motorcycles/classic/bonneville-scrambler-900/specification)
6. Scooter, maker's page: [globalsuzuki.com](https://www.globalsuzuki.com/motorcycle/smgs/products/2023burgman400/)
7. Scooter: [ultimatespecs.com](https://www.ultimatespecs.com/motorcycles-specs/suzuki/suzuki-burgman-400-2023); wheelbase and clearance also in the maker's [leaflet](https://www.suzuki.hu/motor/files/document/document/2410/BURGMAN400info.pdf)
8. Wheelie limit: [cycleworld.com](https://cycleworld.com/blogs/ask-kevin/motorcycle-wheelie-limit-explained)
9. Friction table: [engineeringtoolbox.com](https://www.engineeringtoolbox.com/friction-coefficients-d_778.html)
10. Quad, maker's brochure 2026: [powersports.honda.com](https://powersports.honda.com/-/media/products/family/fourtrax-rubicon-4x4/brochure/2026/2026-fourtrax-rubicon-700-4x4-automatic-brochure.pdf)
11. Owner's manual of its forerunner with the same engine and gearbox, 2023: [cdn.powersports.honda.com](https://cdn.powersports.honda.com/documentum/MWOM/ml.remawmom.ahs22323omen.pdf)
12. Maker's press sheet, 2024: [hondanews.com](https://hondanews.com/en-US/releases/release-c28e8d1efb94e520fef21ff3f80c5d05-2024-honda-fourtrax-rubicon-4x4-automatic-specifications)
13. Measurements of quads for the US Consumer Product Safety Commission: [cpsc.gov](https://www.cpsc.gov/s3fs-public/SEA_Report_to_CPSC_Vehicle_Characteristics_Measurements_of_All_Terrain_Vehicles.pdf). The makes are not named; we read the first four of twelve, and the columns of the height are hard to tell apart there
14. Riding uphill, another maker's manual: [publications.polaris.com](https://publications.polaris.com/owner/owners-manuals/0000734099.xml/$/0000631930)
