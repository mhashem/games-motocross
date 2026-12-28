// Which vehicle suits which track, measured by the test rider, for the game to use later (a level may then offer only what suits it). Nothing in the game reads it yet. This file is the source for both games:
// tools/export-data.mjs copies it to Fit.java. The eight motorcycles are not here: they must finish everything (`ride.mjs levels`, `Check levels`), and the trails say themselves who gets up (`can` in levels.js).
// One letter for each level and each part of the mountain: y suits it, h hard, n does not. Measured with 20 tries of the test rider, who gives up after 20 falls at one flag or 420 s:
//   y: at least 9 of 10 tries reach the end, with at most 6 falls each. n: at most 1 of 4 reaches it. h: all between.
// why: for each level or part that is not y (part 1 is `m1`), what stops or holds up the vehicle, seen in the rides: loose crates or tyres that it pushes along in front of it, up a climb, to the edge of a gap or onto falling planks, or swinging hammers that it is too slow to get away from.
// The parts of the mountain were measured with 12 tries in Java.
// `node tests/ride.mjs fit` and `Check fit` measure again and compare. Both print the line to put here when the physics or a level changes.
window.FIT = {
  RULE: { tries: 20, falls: 20, time: 420, yes: .9, calm: 6, no: .25 },
  quad: {
    levels: 'yyyyyyyyyyyyyyyyyyyy' + 'yyyyyyyyyyyyyyhyyyyy' + 'yyyyyyyyyyyyyyyyyyyy' + 'yyyyyyyyyyyyyyyyyyyy' + 'yyyyyyyyyyyyyyyyhyyy',
    mountain: 'yynnyyhy',
    why: { 35: 'crates', 97: 'hammers', m3: 'tyres', m4: 'crates', m7: 'tyres' } } };
// 0..1 (y 1, h .5, n 0); 1 for a vehicle that is not in the table. i: level from 0
window.FIT.level = (id, i) => window.FIT[id] ? { y: 1, h: .5, n: 0 }[window.FIT[id].levels[i]] : 1;
