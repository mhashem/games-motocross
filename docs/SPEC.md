# Specification

State of the game on 28 December 2026.

## Product

- 2D motocross skill game in Arabic (Lebanese). Working title: وحش الوحل.
- Planned sale: about $1, paid once, on Google Play first. No ads.
- Release form: a browser game and a native app (Java, libGDX) for Android and the Mac from one shared core, iOS later. Both are in this repository and play alike: [NATIVE.md](NATIVE.md).

## Bikes

Every number of every bike is in [`web/physics.js`](../web/physics.js); [BIKES.md](BIKES.md) has the real classes behind them, the sources, and the test bench that shows who is better at what.

| Bike | Best at | Weak at |
| --- | --- | --- |
| سهم (trail) | Good everywhere, steady: the one to start on | Not the fastest anywhere |
| غزال (scrambler) | Pull at low rpm, hard ground | Heavy; mud, sand, rocks |
| ليل (maxi scooter) | Calm: the front wheel stays down | Slowest up a hill; rocks |
| جمر (450 motocross, red) | Long straights: the fastest 450 | Weaker at low rpm |
| ديب (450 motocross, green) | The easiest 450 to keep upright | Not the strongest anywhere |
| رعد (450 motocross, orange) | Lightest: turns fastest in the air | Mild at low rpm |
| قرش (450 motocross, blue) | Pulls out of corners | Less at the top |
| شرار (690 supermoto) | Hard ground: speed, start, braking | Mud, sand, loose climbs |
| فهد (4x4 quad, black) | In 4x4 steeper up mud, sand and stones than anything else; calm | Slowest; heavy to turn in the air; pushes loose crates before it |

The four 450s climb best on mud, sand and rock. The garage shows speed, power and grip as bars, and for five grounds (hard, mud, sand, rock, snow) a small picture with one to three dots; both are computed from the numbers.

Pull comes from the engine's rpm and gear, the same ones that are heard. Each world has a ground: grass in الغابة, الخريف and المستنقع, snow in التلج, hard ground in the others.

The five newer bikes: their drawing keeps the sizes of the real class at 18.5 mm a pixel (wheelbase 1480 mm): 21 inch front and 19 inch rear knobbly wheels, seat about 950 mm, clearance about 330 mm; the supermoto has 17 inch road wheels, seat about 900 mm, clearance about 285 mm. The physics uses one wheel size per bike (18.4 px, supermoto 16.5 px). The first three bikes are older drawings and stand taller.

**The quad** has a button of its own above the lean buttons: two driven wheels or four, switched while riding (keyboard: `4` or `F`). It shows both axles, a light when the front one is in (the machine has the same green light), and blinks when the machine is held up in two-wheel drive. The game starts with two and then keeps the choice. The quad comes in black only and does not have to suit every level: [BIKES.md](BIKES.md#the-quad).

Bikes are numbered 0 to 8 in this order in saves, ghosts and codes. Never change the order; add at the end.

Engine sounds, all made by our code. A bike picks one by name.

| Sound | Idle / top rpm | Gears | Character |
| --- | --- | --- | --- |
| `moto450` (سهم and the four 450 bikes) | 1700 / 11000 | 5 (سهم 6) | Sharp, loud, high revving |
| `scrambler` (غزال) | 1350 / 8200 | 5 | Deeper, softer |
| `scooter` (ليل) | 1500 / 8500 | belt drive | Quiet; rpm stays high on the gas |
| `supermoto690` (شرار) | 1500 / 9000 | 6 | Deep and hard, more pops |
| `utility675` (فهد) | 1300 / 6900 | 3, automatic | Slow, deep, muffled |

Beside the engine the ride itself is heard: tyres on ten grounds, skids and wheelspin, suspension, brakes, wind, and one sound for each landing, by the ground and the real force. In the air the tyres are silent. The engine and the coin stay on top, and a pause silences everything at once. See [SOUNDS.md](SOUNDS.md).

50 px is one metre. All bikes are open from the start.

Paints, bought per bike (not for the quad): ناري 150, بحري 150, ليموني 250, بنفسجي 350, ليلي 500, دهبي 800 coins.

## Levels

100 levels: ten worlds of ten, played in this order. A level opens when the previous one is finished, and each world also asks for a number of stars. Three stars each: finish, beat the target time, no falls. Stars add up over several runs. The tenth level of a world is its final one and gives 50 coins the first time.

| World | Levels | Stars to enter | Balance help | What is new |
| --- | --- | --- | --- | --- |
| الغابة | 1-10 | 0 | 1 to 0.9 | Hills, logs, mud, water, bridge |
| الخريف | 11-20 | 12 | 0.88 to 0.76 | Steps, gaps, seesaw, falling planks, crates |
| الشط | 21-30 | 26 | 0.76 to 0.66 | Springs, sand, stones in water |
| الصحرا | 31-40 | 41 | 0.66 to 0.56 | Speed pads, long leaps, wind, a storm that chases |
| الغروب | 41-50 | 57 | 0.56 to 0.48 | Lifts, hammers, spinning drums |
| المستنقع | 51-60 | 74 | 0.48 to 0.42 | Heavy mud, fans, rain, a flood that chases |
| التلج | 61-70 | 92 | 0.42 to 0.35 | Ice, an avalanche that chases |
| المنجم | 71-80 | 110 | 0.35 to 0.28 | Low roofs, elevators, darkness |
| البركان | 81-90 | 129 | 0.28 to 0.2 | Lava, pulsing fans |
| القمر | 91-100 | 148 | 0.2 to 0.12 | Low gravity, everything together |

Seven levels have something chasing the rider, and some are dark or rainy. The full list, with each track and target time, is in [`levels.js`](../web/levels.js). A level says what is new in it on its card and at the start.

## Endless road

- Three helmets. A crash costs one; being rescued when stuck does not. The run ends at zero.
- Every 1000 m gives a helmet back, up to three.
- Difficulty is `metres / 2400`, up to 1.3. Balance help falls from 1 to 0.12.
- Uses the special parts too (springs, fans, hammers and the rest).
- Four pieces are added at a time, each followed by a flag. Night comes and goes every 1500 m.
- Some coins are worth 5; the chance rises with distance to 30%.
- The best distance is saved and marked on the road with a flag. It is saved at every pause too, so it is not lost when the game is closed there or the ride is started again.

## Mountain

- 8 parts of 10 camps, 80 in total. Reaching a camp saves progress.
- Six pieces between camps. Difficulty 0.65 to 1.35; help 0.42 down to 0.07.
- 100 coins for each finished part. After the top, the climb starts again.
- Intended length: about two hours for a player. This is an estimate: the automatic rider needs roughly 45 to 80 minutes depending on the bike, falls included.

## Mountain trails (طلعات الجرد)

Twelve trails that climb all the way, in the tab طرقات. All are open from the start. They have nothing to do with the mode جبل الوحش above.

- **The ground decides which bike gets up**, through grip, power and weight. There is no lock: a pale bike may be tried. Each trail has one or more places that stop the others (last column).
- **Before the start** the card shows all nine vehicles: those that get up are bright with a green flag, the others pale. One tap changes the bike.
- **After three failed tries at one flag** on a bike that cannot get up, up to three that can are offered as pictures. A tap goes on from that flag, with nothing lost. The record then belongs to the bike that reached the top.
- The bar shows the metres climbed, next to the progress.
- Kept per trail: best time, the bike it was done on, its ghost. Coins once, the first time at the top. A finished trail can be sent as a challenge.

Seconds of the test rider in the Java game, average of five rides, falls included; – means no finish in five rides.

| # | Trail | Up | سهم | غزال | ليل | جمر | ديب | رعد | قرش | شرار | فهد | What stops the others |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | درب الزعتر | 91 m | 40 | 40 | 44 | 40 | 40 | 41 | 41 | 40 | 50 | — |
| 2 | طلعة الأرز | 113 m | 53 | 55 | 60 | 52 | 52 | 53 | 51 | 52 | 65 | — |
| 3 | ضهر الجمل | 125 m | 50 | 51 | 57 | 49 | 50 | 50 | 49 | 51 | 64 | — |
| 4 | الزحليطة | 117 m | 60 | 71 | 81 | 62 | 59 | 62 | 59 | – | 79 | Wet mud, 21 degrees |
| 5 | درج الجن | 173 m | 61 | 67 | – | 60 | 61 | 64 | 63 | 69 | – | A split across a slab, 224 px at 35 degrees |
| 6 | خرم الإبرة | 185 m | 76 | 88 | – | 73 | 75 | 78 | 74 | – | – | Sand, 29 degrees; a split across a slab |
| 7 | حفّة الغيم | 188 m | 71 | 119 | – | 68 | 67 | 69 | 67 | – | – | Mud, 22 degrees; a split across a climb |
| 8 | رمل السما | 180 m | 81 | – | – | 78 | 78 | 85 | 76 | – | 103 | Sand, 33 degrees |
| 9 | البحص الهربان | 205 m | 86 | – | – | 82 | 79 | 89 | 76 | – | 105 | Loose stones, 39 degrees |
| 10 | شير النسر | 227 m | – | – | – | 95 | 110 | 130 | 137 | – | – | A split across loose stones, 336 px |
| 11 | نَفَس واحد | 248 m | – | – | – | 82 | 68 | 81 | – | 77 | – | A long hard climb with a split of 434 and one of 462 px |
| 12 | سقف الدني | 260 m | – | – | – | 153 | 178 | 166 | – | – | – | Mud and loose stones; a split of 462 px after a long climb |

فهد rides with its button, as a player would. With two driven wheels alone it does not get up trail 9; the splits stop it either way.

The automatic rider proves both sides in both games (`ride.mjs trails`, `Check trails`): a bike shown as able finishes at least 4 of 5 rides; one shown as unable finishes none, with 20 tries at every flag. The table also stayed the same with 1.5% more or less grip, and with 2% more or less power, on all bikes (tried by hand with the physics of issue #23, not in CI). The thinnest place is ديب on trail 12: with 2% less power it got up in two of three tries in the browser, in all in Java. With 3% the table begins to change: with less grip غزال no longer gets up trail 6.

## Coins, falls and rescue

- A coin gives 1 or 5; a full flip landed upright gives 5.
- A fall is any of: helmet hits the ground, dropping into a pit or deep water, or lying over for 0.8 s.
- Being caught by whatever chases you is also a fall.
- A bike caught between logs or stones with the gas held is hopped out by its rider after 1.6 s, never on a climb.
- Seven seconds of gas without progress puts the bike back at the last flag.
- Mud slows the bike by up to 20%; water washes it off.

## Extra tracks

- **Daily**: seven different pieces chosen from the date. The result of the day is kept; a friend's track of another day leaves it alone.
- **Drawn**: a line drawn with a finger, plus up to 16 objects (mud, river, falling planks, log, rocks, crates). It can only be shared after its author finishes it. Three save slots.
- **Challenge**: a finished level, mountain trail, daily or drawn run can be sent as a text code. The other player rides against its ghost.

## Track pieces

Pieces are separated by `|`; numbers follow the name. Lengths are in steps of 14 px, heights and widths in px.

| Piece | Numbers | Piece | Numbers |
| --- | --- | --- | --- |
| `flat` | length | `rocks` | length |
| `hill` | height, length | `whoops` | count, height |
| `to` (slope) | rise, length | `jump` | height |
| `drop`, `step` | height | `ramp`, `bridge`, `seesaw` | none |
| `logs` | count, gap | `gap` | kicker height, width |
| `mud` | length, logs | `crumble`, `lift` | width |
| `water` | length, depth | `stones` | count, gap |
| `coins` | count | `loose` | `tyre` or `crate`, count |
| `cp` (flag) | none | `slope` | degrees, length, ground (`hard`, `grass`, `mud`, `sand`, `rock`, `scree`, `snow`, `ice`) |

Special parts, in `parts.js`:

| Piece | Numbers | What it does |
| --- | --- | --- |
| `sand` | length, height | Slows the bike |
| `ice` | length, rise | Very little grip |
| `boost` | none | Pushes the bike to 14.6 m/s |
| `leap` | width | Speed pad, then a wide gap |
| `spring` | height | Throws the bike up to a ledge, in the same arc whatever the gravity |
| `wind` | length, force | Pushes back |
| `fan` | width, pulse | Pit crossed on rising air; with pulse 1 it stops and starts |
| `tunnel` | length | Low roof: a jump or a wheelie hits it |
| `hammer` | count | Swinging weight to pass at the right moment |
| `drum` | count | Rollers turning against you |
| `elevator` | height | Platform up to a higher road |

Mountain pieces, in `engine.js` and used by the trails only:

| Piece | Numbers | What it is |
| --- | --- | --- |
| `rise` | degrees, length, ground, `log` or `rock`, count | A climb, or a way down, with a rounded top; trunks or rocks may lie on it |
| `ledges` | count, height, degrees, ground | Steps cut in the rock |
| `chasm` | width, lip, rise of the far side | A jump over a deep chasm |
| `crack` | width, rise of the far side | A split across a `slope`: takes speed, so power |
| `gate` | height | A low arch of rock |
| `rope` | none | A rope bridge over a chasm |

In a level, `/` is short for a flag. `scree` is loose stones: more grip than sand and less drag, and tyres hold on it as they do on sand.

## Test status

- Everything below runs on GitHub for every push: see [TESTING.md](TESTING.md).
- Not tested: a real phone, and real players. The automatic rider balances better than most people.

## Open work

- Test on real phones and tune the controls and mountain length.
- Prepare the Google Play release.
