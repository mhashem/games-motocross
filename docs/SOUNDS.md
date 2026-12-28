# Sounds that come from the physics

What is heard beside the engine, for [issue #24](https://github.com/mhashem/games-motocross/issues/24): tyres on ten grounds, skids and wheelspin, suspension, brakes, wind, landings and splashes. All of it is made by our code; there are no recordings. The engine's own sound is explained in [ARCHITECTURE.md](ARCHITECTURE.md) and was not changed.

| Part | Browser | Java |
| --- | --- | --- |
| Reads the physics after every step | `listen` in `engine.js` | `listen` in `Engine.java` |
| Decides how loud each sound is | `ears` in `ears.js` | `Ears.java` |
| Makes the sounds, once | `loop` and `hit` in `ears.js` | `Grit.java` |
| Numbers | the tables in `ears.js`, and `ears` of each bike in `physics.js` | made from them by `node tools/export-data.mjs` (`EarsData.java`, `Phys.java`) |
| Plays them | `rustle` and `hush` in `index.html` | `Synth.java` |

The code lives twice: change both, then run `node tools/sounds.mjs`. After a change of loudness rules also `node tests/sounds.mjs --write`.

## The words

| Word | What it is |
| --- | --- |
| Hz | Vibrations a second: how high a sound is. A phone's small loudspeaker plays hardly anything under 200 to 300 Hz |
| dB | Decibel, a measure of loudness. 1.5 dB is about the least an ear notices; 6 dB less is clearly quieter |
| Loop | A short piece of sound that ends where it began, so it can be played over and over without a seam |
| Hush | Steady noise, like wind or sand |
| Band | A part of the range from low to high that is made stronger. It gives a noise its colour |
| Grain | One stone, bubble or crunch: a tiny sound of its own. Hundreds of them make gravel or mud |
| Voice | One sound that is playing now |
| Click | The snap that is heard when a sound starts, stops or jumps in the middle of a vibration |
| Clipping | More than the loudspeaker can take: the tops are cut off and it rasps |

## What each sound follows

| Sound | Starts with | Loudness | Pitch |
| --- | --- | --- | --- |
| Tyre rolling, one for each ground | the first push of the ground on the wheel | speed over the ground, and the square root of the load on that wheel, up to 2.5 times the bike's weight | a little higher with speed |
| Tyre sliding, one for each ground, with stones or mud torn loose | the wheel slips more than 1.25 times its best slip (a pulling tyre always slips a little) | speed of the slip and the load | a dragged wheel is 14% deeper than a spinning one |
| Water | a wheel stands in water | how deep, and speed | with speed |
| Suspension | the wheel moves by more than 0.35 m/s against the bike | that speed, full at 2.1 m/s | |
| Brakes | a disc turns under the pads | work of the brake (torque × turning). A locked wheel makes none; then it skids | with speed |
| Wind | 4 m/s | square of the speed, also in the air | with speed |
| Landing, one for each ground | the first push of the ground after both wheels were free for 0.15 s | the hardest push within 0.09 s: all of it at 15 times the bike's weight. It starts at once and swells with the force | |
| End of the travel | 30% of the rubber is squeezed | how much of the rubber is squeezed | |
| Splash | the front wheel runs into water faster than 5 m/s, or a fall into deep water | speed | |

In the air both tyres have no load, so they fall silent in at most 0.12 s, and only engine and wind are left.

**One landing is one sound.** After a landing the next one needs 0.4 s, or a real jump of 0.3 s, so the second wheel and a small bounce add nothing. The end of the travel sounds at most once in 0.3 s. A splash and a landing in water within 0.35 s count as one. Bumps are no landings; they are heard in the tyres, whose loudness follows the load.

**What was replaced:** the old thud of a landing, which was mostly under 240 Hz and so hardly there on a phone, and the old splash, which came again every 0.55 s while the bike rode through water. The crash, the coin, the pop of the exhaust and the engine are as before.

## How a sound is made

An endless sound is a loop of two seconds: hush in its colour, and grains laid over it by chance (always the same chance). Everything runs in a circle, so the end flows into the start. Then a soft clip, and what is under 170 Hz and over its `lid` is taken away. All loops are made equally loud, measured over 300 Hz, and `vol` says how loud each is played. A landing is a short knock, hush that dies away, and grains that fly up and come down.

They are made at 22,050 samples a second, half of the engine's rate, because nothing here is higher than 7 kHz. 35 sounds take 4.5 MB. The browser makes one a frame on the first screen, after the engine's, and whoever starts a ride sooner waits for the rest behind the loading picture (at most 0.2 s on the machine this was written on); Java makes them on a thread of their own.

## Staying out of the way

- All endless sounds together are held under a fixed limit (`most`), and three quarters of that is played (`mix`). On full gas they are 4 to 8 dB under the engine.
- While a coin or another tone rings they step back to a quarter (`ring`).
- At most two grounds with two sounds each, suspension, brakes and wind can sound at once, with one or two fading out: about 9 voices. Java also keeps its old limit of 24 for things that happen once.
- Loudness slides over 8 ms, so nothing clicks.
- `hush()`: pause, sound off, or the game leaving the screen shuts everything within 15 ms, also a landing that rings, and forgets it.
- A browser gives sound only after a touch. Nothing is started before that, and nothing is made up for later.

## For each bike

`ears` in `physics.js`: `tyre`, `skid`, `land`, `spring`, `stop`, `brake`, `wind` (loudness against the usual, 1) and `tone` (pitch of the tyres). What is left out is 1. All judgement (j): knobbly tyres are 10% louder and lower, the road tyres of ليل and شرار quieter and higher, ليل has a screen against the wind, شرار a bigger brake. فهد rolls deeper and louder on its wide tyres and lands softer. Its button makes a dull knock and a short tone, up for four driven wheels, down for two.

These numbers never touch the ride. `Check sound` rides all rides of the telemetry with other numbers and asks for the same ride to the last bit. That is why the telemetry leaves them out when it compares the bikes with a baseline.

## Tests

| What | Where |
| --- | --- |
| Every sound starts within a frame of what causes it, silent tyres in the air, one landing one sound, the ground that is heard is the one under the wheel: 336 rides, against the telemetry | `node tests/sounds.mjs`, for both games |
| Both games say the same: on made-up numbers to 0.000001, on real rides within the limits at the end of that file | `Check sound`, `tests/sounds.mjs` against `native/tests/data/heard.txt` |
| Any two grounds are at least 3 dB apart over 300 Hz, as the mean over 14 bands; nothing too deep, too shrill or with a seam | `npm run check`, `Check sound` |
| Clipping, clicks, pause, engine and coin on top, time and memory | `Check sound`, on Java's mixer |
| Silent after pause, sound off, away, the end; put back at a flag is no landing; no memory taken | `node tests/ui.mjs chromium sound`, `... listening` |

`./gradlew :tests:run --args="sound out/wav"` also writes `tour.wav`, all grounds one after the other, and `level.wav`, a ride through level 9.

## Weak spots

- Nobody has judged these sounds by ear yet. That two grounds differ by so many dB does not say that one sounds like snow.
- On full gas the engine covers much: with it the grounds differ by 1 to 6 dB, and grass, snow and water are the closest. With the gas shut it is 2 to 6 dB.
- The colours, and how loudness follows speed, slip and load, are judgement.
- Clicks and clipping are measured in Java's mixer. The browser mixes the same sounds with the same times through its own audio parts; there only starting, stopping and silence are tested.
- What a phone adds between our samples and its loudspeaker cannot be measured here. Our part is at most one frame (17 ms) and one block of 512 samples (12 ms); after that Android's own buffer comes, whose size the phone decides. A pause is silent when that buffer has run out.
