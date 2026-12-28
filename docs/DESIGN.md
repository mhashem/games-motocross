# Design

![Home, level map, garage and end screen](img/app.jpg)
![Riding by day and by night](img/play.jpg)

Screenshots were taken without the web fonts, so the lettering differs slightly from the real game.

## Principles

- **Skill decides.** Coins buy paint only. No ads, no fuel, no waiting and no paying for power.
- **Failure is quick.** A fall returns to the last flag in about a second.
- **Original art.** Our own bikes, with no brand names or logos.
- **No server.** Daily tracks, ghosts and challenges need none. The apps never use the network. The browser game needs it to open, and takes its two fonts from Google.
- **Touch first.** Large controls, portrait and landscape.

## Look

| Role | Colour |
| --- | --- |
| Ink (text, icons) | `#2a1a10` |
| Sand (panels, buttons) | `#fff6e6` |
| Dune (secondary surfaces) | `#f0dfc2` |
| Fire (main action) | `#ff7a1a` |
| Rust (its lower edge) | `#c2540a` |

Lalezar for headings, Cairo Bold for text; Arabic, right to left. Buttons have a darker lower edge and sink when pressed. Orange marks the main action or the current item. Stars are results; round coins are money.

**The rider** wears motocross gear of our own design: a helmet with a long peak, chin bar and goggles, chest and back plates over a jersey, elbow and knee guards, gloves and tall buckled boots, in three suits that follow the bike's paint. About 1780 mm tall against an 80-unit (1480 mm) wheelbase. Large shapes and one bright accent keep it readable at 60 pixels.

**The motorcycles.** Eight, each with its own colour, and the same paints fit all. The four 450 motocross bikes share a class but not a drawing: red has an aluminium beam frame and one long silencer; green has bodywork in one sweep and a slimmer beam; orange has black steel tubes, a silver fork and a round header; blue has its cylinder leaning back, the intake in front and a stub of a silencer. The supermoto has a lattice frame, road tyres, a lamp mask and a plate holder. Only proportions, mechanics and main colour follow the real classes; panels, graphics and names are ours.

**The quad** is black and nothing else, so its parts are told apart by four blacks: gloss bodywork with a light edge from the sky, matt plastic, satin steel racks and bumper, dark machined metal. That edge keeps it readable at night. Balloon tyres with staggered lugs that run down the shoulder, rims with a bolted ring and a disc turning behind six forked spokes, the far wheels a little behind the near ones. The rider wears graphite with red. A small flag of our own, slanted black and red stripes with a cut end, flies from a whip behind the seat: it hangs when the machine stands and lies flat at speed, and the whip bends on starts and landings.

Everything that moves on a real one moves: the fork slides along its line, the swingarm turns on its pivot, the link shortens the shock, chain and sprockets run with the wheel. The mudguard stays on the upper fork.

## Controls

Icons only, with spoken labels for screen readers. On the first level run, a short word hint sits above each button until it is pressed, or for 9 seconds.

| Side | Button | Keyboard |
| --- | --- | --- |
| Right | Gas (largest) | Right arrow, D |
| Right | Brake, then reverse | Left arrow, A |
| Left | Lean back | Up arrow, W |
| Left | Lean forward | Down arrow, S |
| Left, above both | Quad only: four driven wheels on and off | 4 or F |

`R` restarts and `Esc` pauses, in the browser and on a computer. The wheel of a mouse or two fingers on a trackpad move the lists. Gas and brake together at low speed make a burnout.

## Screens

- **Home**: the chosen bike (arrows, a swipe or the small pictures of all nine change it), then three choices: play the next level, endless, mountain.
- **Levels**: a mud road winding through the ten worlds, with buttons to jump between them. Tapping a stop opens its goals and best time.
- **Garage**: bikes, with the same small pictures, and paint. The quad shows its one colour, already chosen, with no price. **Tracks**: mountain trails, daily track, drawing board, code entry.
- **Mountain trails**: a list with the real shape and grounds of each trail; its card has all nine vehicles, bright or pale, and the start.
- **End**: a tilted photo of the exact moment the run ended, then the result, coins and next action.

The four tabs are at the bottom in portrait and at the side in landscape.

## Difficulty

Three things rise together: the pieces, their sizes and how little the game balances for you (`help`, from 1 down to 0.07). Each level introduces or combines an obstacle, with flags between hard parts. The endless road adds night. The mountain puts six pieces between camps instead of one or two.

No two levels may share close to half of their layout, and a test enforces it. Tracks are checked with an automatic rider (`tests/bot.js`). It shows that a track can be finished and where it is unfairly hard. It balances better than a person, so its times are a lower bound.
