# Working on this repository

Read `docs/ARCHITECTURE.md` (browser), `docs/NATIVE.md` (Java) and `docs/SPEC.md` (rules and numbers) first.

## How to work
- One branch and one pull request per issue. Never push to `main`. `release/1.0` is a saved good version: do not touch it.
- Use a separate agent for each issue, another for the review, another for testing after it, and another for issue comments, so each starts with a clean context.
- CI is a hard gate: merge only when every job of `CI` and `Native` is green. Do not weaken a check to make it pass; say why in the pull request if a limit has to move.

## Rules of the game code
- `native/core` uses no libGDX, Android or desktop code. New platform needs go through `Game.Host`.
- `web/levels.js` is the source of the levels; never edit `Data.java` by hand.
- `web/rider.js` is the source of the rider's drawing; never edit `RiderArt.java` by hand. The poses live twice, in `web/rider.js` and `Rider.java`: change both.
- Track rules live twice, in `web/engine.js` and `Track.java`: change both and refresh `golden.txt`.
- Engine sounds live twice, in `web/sound.js` and `Motor.java`: change both and run `node tools/sounds.mjs`.
- Java 8, no lambdas in `core` and `gdx` (keeps iOS and old Android simple).
- All art is drawn by our code. No brand names, logos or photos of real motorcycles.
- Coins never make a bike faster. No ads. Controls must be clear without words.

## Before a pull request
`npm run check`, `node tools/export-data.mjs --check`, `cd native && ./gradlew :tests:run --args="tracks"`, and the rider for any level you changed. After a drawing change, look at the pictures from the phone jobs.
