# The rider's weight

How the rider moves and what that does to the bike, for [issue #22](https://github.com/mhashem/games-motocross/issues/22). His numbers for each bike are in [`web/physics.js`](../web/physics.js) (`rider`, `help`); the sums are in `web/weight.js` and `hold()` of `web/engine.js`, and again in `Weight.java` and `Engine.java`: change both.

## The words

| Word | What it is |
| --- | --- |
| Centre of mass | The point where all the weight can be thought to sit. Behind it or in front of it decides whether the bike tips |
| Load transfer | Weight that moves from one wheel to the other. Speeding up presses the rear wheel, braking the front one, although nothing on the bike has moved |
| Inertia | How hard something is to turn. Weight far from the middle makes it harder: a skater turns faster with the arms in |
| Angular momentum | How much turning there is in bike, wheels and rider together: turning speed times inertia. In the air nothing outside can change it. If one part turns one way, the rest must turn the other |
| Balance point | The angle at which the bike stands on its rear wheel and falls neither way |

## The rider

The part of him that moves (hips, chest, arms, head) is a weight of its own: 50 of his 75 kg, 20 to 28% of everything. Feet and shins stay with the bike. The whole weighs what it did before, and has its centre of mass and its inertia where they were while he sits still.

He is held by a spring and a damper along the bike (arms) and one up and down (legs), with a soft end where they are stretched or folded. The push goes both ways: what the bike does to him, he does to the bike, at the same point. So he can move weight and turning around, but not make any. Each step this push is worked out with the speeds at the end of the step, which keeps it calm at 120 steps a second.

Where he wants to be:

| When | He goes |
| --- | --- |
| Lean button, on the ground | Back 7 to 13 px (14 to 26 cm) or forward 13 px, as far as the drawn arms and legs reach |
| Gas, no button | Forward by a quarter of that |
| Rough ground, or in the air | Up: he stands |
| Lean button, in the air | He pulls the bike up to him, or pushes its nose down, and gets low. For that his body goes the *other* way in the bike: if the bike turns one way, he must turn the other |

## What is real and what is help

A rider's weight alone is too weak for a game with buttons. So there is help, kept apart and measured:

| Help | What it does | Size |
| --- | --- | --- |
| Leaning on the ground | Fills up what his weight does not give yet, to the turning force that leaning always had. So a lean acts from the first moment | His weight gives about a fifth of a held lean on the 450s, the help the rest |
| Leaning in the air | Turns the bike while the button is held. When it is let go, the help takes back what it gave, and the turning that the jump itself had is left | His own movement gives about 3 of the 66 degrees in the first 0.3 s. Flips live from this help |
| Levelling in the air, no button | Turns the bike towards the ground ahead, and with the gas a little nose up, with the brake nose down | Full in the first levels, as before. It falls with the square of the level's balance help: a quarter at half help, 1.4% on the Moon |
| Balance on the ground | Catches the bike before it tips over | As before |

Telemetry shows each: `h_lean`, `h_balance`, `h_air` in joules, `spin_help` as turning. `spin` less `spin_help` stays the same during a jump.

Without help, the gas in the air still lifts the nose and the brake drops it, because a wheel that speeds up or stops turns the bike the other way. The brake does more: two wheels stop.

The quad's rider sits on a wide seat with his feet on boards: he moves 9 px instead of 13, and his 50 kg are 13% of everything. Its helmet circle has a place of its own (`head`), because he sits lower.

## Before and after

Browser, the same buttons on the same roads, range over the eight bikes. Everything: `node tests/rider.mjs --print`.

| What | v1 | v2 |
| --- | --- | --- |
| Thrown up turning at 2 rad/s, nothing pressed, no help: turning after 1 s | -0.85, the other way | 1.6 to 1.8 (he stands up, so everything turns a little slower) |
| The same at half help, after 0.5 s | -0.74 (red 450) | 0.57 to 0.60 |
| Brake in the air drops the nose by | 0.10 to 0.24 rad/s | 0.5 to 0.83 rad/s |
| Gas in the air, wheel slow, lifts it by | 0.27 to 0.36 rad/s | 0.28 to 0.42 rad/s |
| Lean back 0.3 s in the air turns the bike | 44 to 79 degrees | 50 to 81 degrees |
| Gas and lean back: nose 10 degrees up after | 0.20 to 0.25 s | 0.21 to 0.25 s |
| Front wheel's load rolling / speeding up / braking | 47 to 49 / 39 to 42 / 67 to 74% | 47 to 49 / 40 to 43 / 68 to 75% |
| ... against mass x acceleration x height / wheelbase | within 1.4% | within 2% |
| Balance point on the rear wheel | 73 to 77 degrees | 73 to 77 degrees, within 2 of the geometry |
| Landing from 4 m: energy taken by legs and arms | none | 17 to 22% |
| Landing from 4 m: hardest push of the ground, against v0 | 0.84 to 1.20 | 0.69 to 0.94 |

Steepest climb on hard ground: leaning back all the time 36 degrees at most, and رعد not even 12 (it tips over backwards), leaning forward all the time 32 to 40 (the rear wheel loses its load and slides), hands still 44 to 56, and a rider who balances 55 to 58.

The test rider rode all 100 levels ten times on every bike, with the same seeds, in Java:

| Falls | v1 | v1 with the spring pad put right | v2 |
| --- | --- | --- | --- |
| All | 9357 | 8188 | 7894 |
| Moon | 3033 | 1864 | 1962 |
| جمر (red 450) | 1222 | 1089 | 1028 |
| Seconds for everything | 284,600 | 270,300 | 269,800 |

**The spring pad:** most of the gain has nothing to do with the rider. The pad threw the bike forward at the same speed whatever the gravity. On the Moon, where it rises more slowly, the front wheel then hit the edge of the ledge just below its top. Now the arc has the same shape everywhere. The rider's own part is about 4% fewer falls, spread over the other worlds; on the Moon he does not help the test rider.

## Weak spots

- In the air most of a lean is still help, not weight.
- When the help is weak, a bike that lands crooked lands more crooked than before, because nothing levels it: 27 to 29 degrees where v1 had made 9 to 13 out of 30. It then swings round faster. This is meant (the turning is the player's), but later worlds ask for more care in the air.
- The frame alone has its centre of mass lower than a real one, because the game's bikes always were low, and the rider is now taken out of that.
- The helmet that must not touch the ground is still fixed to the frame, not to the moving rider, so low roofs are as hard as before.
- On سهم, غزال and ليل, whose drawn legs are nearly straight when seated, the drawn weight can be up to 7 px beside the simulated one; on the others up to 4.5.
