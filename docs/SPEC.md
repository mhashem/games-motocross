# Specification

State of the game on 24 December 2026.

## Product

- 2D motocross skill game in Arabic (Lebanese). Working title: وحش الوحل.
- Planned sale: about $1, paid once, on Google Play first. No ads.
- Planned release form: native app with a core shared by Android, iOS, Windows and Mac. This repository is the browser version, which defines how the game plays.

## Bikes

| Bike | Power | Top speed (px/s) | Grip | Wheelbase (px) |
| --- | --- | --- | --- | --- |
| سهم (trail) | 640 | 640 | 1.00 | 80 |
| غزال (scrambler) | 600 | 620 | 0.97 | 80 |
| ليل (maxi scooter) | 540 | 680 | 0.94 | 86 |

50 px is one metre. All bikes are open from the start.

Paints, bought per bike: ناري 150, بحري 150, ليموني 250, بنفسجي 350, ليلي 500, دهبي 800 coins.

## Levels

A level opens when the previous one is finished; the last three also need a total number of stars. Three stars each: finish, beat the target time, no falls. Stars add up over several runs.

| # | Name | World | Target | Help | Stars needed |
| --- | --- | --- | --- | --- | --- |
| 1 | أول كبسة | الغابة | 19 s | 1 | - |
| 2 | وحل وضحك | الغابة | 20 s | 0.95 | - |
| 3 | الجسر | الغابة | 24 s | 0.9 | - |
| 4 | الدرج | الخريف | 25 s | 0.75 | - |
| 5 | الميزان | الخريف | 29 s | 0.7 | - |
| 6 | لا توقف | الخريف | 29 s | 0.65 | - |
| 7 | المصعد | الغروب | 38 s | 0.55 | - |
| 8 | حجارة النهر | الغروب | 32 s | 0.5 | - |
| 9 | راس الجبل | الغروب | 32 s | 0.45 | - |
| 10 | التلج | التلج | 36 s | 0.35 | 14 |
| 11 | خبير | التلج | 52 s | 0.25 | 17 |
| 12 | التحدي الأخير | التلج | 62 s | 0.15 | 20 |

## Endless road

- Three helmets. A crash costs one; being rescued when stuck does not. The run ends at zero.
- Every 1000 m gives a helmet back, up to three.
- Difficulty is `metres / 2400`, up to 1.3. Balance help falls from 1 to 0.12.
- Four pieces are added at a time, each followed by a flag. Night comes and goes every 1500 m.
- Some coins are worth 5; the chance rises with distance to 30%.
- The best distance is saved and marked on the road with a flag.

## Mountain

- 8 parts of 10 camps, 80 in total. Reaching a camp saves progress.
- Six pieces between camps. Difficulty 0.65 to 1.35; help 0.42 down to 0.07.
- 100 coins for each finished part. After the top, the climb starts again.
- Intended length: about two hours for a player. This is an estimate: the automatic rider needs roughly 45 to 80 minutes depending on the bike, falls included.

## Coins, falls and rescue

- A coin gives 1 or 5; a full flip landed upright gives 5.
- A fall is any of: helmet hits the ground, dropping into a pit or deep water, or lying over for 0.8 s.
- Seven seconds of gas without progress puts the bike back at the last flag.
- Mud slows the bike by up to 20%; water washes it off.

## Extra tracks

- **Daily**: seven different pieces chosen from the date.
- **Drawn**: a line drawn with a finger, plus up to 16 objects (mud, river, falling planks, log, rocks, crates). It can only be shared after its author finishes it. Three save slots.
- **Challenge**: a finished level, daily or drawn run can be sent as a text code. The other player rides against its ghost.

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
| `cp` (flag) | none | | |

## Test status

- The automatic rider finished all 12 levels and all 8 mountain parts with each of the three bikes.
- Screens were walked through by simulated touch at 390x844, 844x390 and 320x568 in Chromium, with no page errors.
- Not tested: a real phone, Safari.

## Open work

- Test on real phones and tune the controls and mountain length.
- Choose the native core: libGDX (Java) or Rust.
- Prepare the Google Play release.
