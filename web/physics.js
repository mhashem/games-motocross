// How each bike rides. The only place for these numbers: `node tools/export-data.mjs` copies them to Phys.java for the native game.
// docs/BIKES.md tells for every number whether it comes from a source, is worked out from one, or is our own judgement.
//
// max: top speed, px/s. gears: share of the top speed at which each gear reaches the sound's top rpm; none = belt drive.
// power: strongest pull times speed, for one kg of bike (so already divided by weight). pull: torque at 0, 20, 40, 60, 80 and 100% of the top rpm; only its shape counts.
// mass: weight with a rider against a 450 with a rider. com: height of the centre of mass of the bike with its rider in his seat, px. agile: how fast the rider can tip the bike. steady: how much it resists tipping by itself, 0..1.
// stand: how high the axles are above the axle line of the drawing when the bike stands, px; it decides the clearance under the engine. belly: how much higher (+) or lower (-) the engine hangs, px. scrape: friction of the belly.
// front, rear: the suspension, explained in docs/SUSPENSION.md. All measured at the wheel: mm, N, s. Forces are the game's own: a 450 with its rider weighs 56 N
//   mass: share of the whole weight that moves with the wheel (wheel, brake, lower fork or swingarm). travel: how far the wheel can move, mm. rate: spring, N/m. pre: preload, how far the spring is squeezed before the wheel moves, mm.
//   compress, rebound: damping on the way in and on the way out, N per m/s, near the place where the bike stands. hold: how much stronger the damping gets towards the end of the travel; 3 is four times as strong.
//   stop: the rubber at the end: length, mm; stiffness once it is all squeezed, N/m; its damping then. top: the one that ends the way out: N/m, N per m/s.
//   lever: mm of the wheel for 1 mm of the shock, at the start and at the end of the travel. A smaller second number makes spring and damper harder on the way in.
// tyre: stiffness, N/m; damping, N per m/s; squash at which the rim is reached, mm; stiffness of the rim, N/m.
// rider: the part of him that moves (hips, chest, arms, head) as a weight of its own, explained in docs/RIDER.md
//   mass: share of the whole weight. at: where it is when he sits, px from the middle of the frame. back, fwd: how far he goes when he leans on the ground, px. up: how far he stands up on rough ground and in the air.
//   pull: how far he pulls the bike to him, or pushes it away, when he leans in the air; tuck: how low he gets then. quick: how fast he moves, 1/s.
//   legs, arms: how he holds on, up and down and along the bike: N/m, N per m/s, and how far they give before they are at their end: mm (legs: down, up)
// help: what is given from outside so that riding stays easy. All of it is measured: h_lean, h_air and spin_help in the telemetry
//   back, fwd: turning force of leaning on the ground, with what his weight gives; the help is only what is missing, N m for a 450. spin: turning speed that a held lean goes to in the air, rad/s; turn: how quickly, 1/s;
//   ease: how quickly this turning is taken back when the button is let go, 1/s. level: how quickly the bike is levelled when he does not lean, at full balance help, 1/s; falls with the square of the level's help, down to the next three.
//   calm: how quickly the bike stops turning in the air when he does not lean, however little the level helps, 1/s; even: turning speed towards the slope ahead for each radian that the bike is crooked, 1/s; most: the most of it, rad/s, so a big fault stays one.
//   loop: how far the front may come up against level before the engine gives way, rad; a bike falls over backwards at about 1.3. nose: how far the nose may go down against the ground before the front brake gives way, rad
// tread: which of TREADS. ease: the help against spinning: how much of its pull the engine takes back at most when the rear wheel slips far more than is good for its hold, 0..1.
// wheel: how hard the front and the rear wheel are to spin, g m² of the game's masses
// ears: how loud this bike's own sounds are against the usual, 1: tyre (rolling), skid (sliding, spinning), land, spring (oil in the dampers), stop (end of the travel), brake, wind; tone: pitch of the tyre sounds. Only heard: they never touch the ride. docs/SOUNDS.md
// head: where the helmet is that must not touch the ground, px; left out: [-3, 80]
// four: only a machine with four driven wheels has it. loss: share of the engine's force that turning the front axle as well takes. top: how much top speed that costs, share. time: seconds until the front axle is in or out.
//   lock: how hard the shaft between the axles holds them to the same speed, Nm for each rad/s they are apart
// brake: strength of the front brake. grip: share of the ground's grip that the tyres use. drag: how deep they sink, in mud and in sand.
window.PHYS = {
  // friction of the ground itself. grass: earth with grass on it. bed: the bottom of a stream. scree: loose stones on a mountain; tyres hold on it as they do on sand
  GROUND: { hard: 1.55, grass: 1.56, snow: 1.56, rock: 1.232, scree: 1.18, mud: .938, sand: 1.09, ice: .42, bed: 1.13, wood: 1.42 },
  // How a tyre lets go, explained in docs/TYRES.md. Slip: how much faster or slower its surface moves than the ground, as a share of the faster of the two; 1 spins on the spot, -1 is locked
  //   slip: where it holds best. slide: share of that hold left when it slides. fade: how much more slip takes it half of the way there. dig: metres it slides to dig itself loose, or rolls to find its grip again. roll: rolling resistance, share of the load. plough: what pushing through deep ground takes, N for each m/s and wheel of a 450; the bike's `drag` times it
  TRACTION: {
    hard: { slip: .12, slide: .92, fade: .3, dig: .3, roll: .007 }, grass: { slip: .14, slide: .88, fade: .3, dig: .35, roll: .015 }, snow: { slip: .15, slide: .76, fade: .3, dig: .4, roll: .015 }, rock: { slip: .12, slide: .85, fade: .3, dig: .3, roll: .007 }, scree: { slip: .24, slide: .76, fade: .35, dig: .6, roll: .032, plough: .22 },
    mud: { slip: .22, slide: .75, fade: .35, dig: .6, roll: .05, plough: 1.15 }, sand: { slip: .26, slide: .78, fade: .4, dig: .7, roll: .06, plough: .6 }, ice: { slip: .08, slide: .7, fade: .2, dig: .3, roll: .005 }, bed: { slip: .2, slide: .8, fade: .3, dig: .4, roll: .035 }, wood: { slip: .12, slide: .9, fade: .3, dig: .3, roll: .007 } },
  // The help against spinning (`ease` of each bike): it begins at `from` times the best slip and is all there at `to` times; it never leaves the tyre less than `keep` of what it could pull. cost: where sliding costs this share of the hold or more, all of `ease` is taken; where it costs less, as on hard ground, less in proportion. calm: below this speed, m/s, slip is counted against this speed, or the first touch of the gas would count as spinning
  HELP: { from: 1, to: 2.5, keep: .97, cost: .15 }, CALM: 2,
  // Crates and loose tyres. slides: their friction on the ground. holds: the share of its grip that a bike's tyre has on them. With more, a turning tyre presses a crate down, it jams, and the bike pushes it along instead of knocking it away
  LOOSE: { slides: .35, holds: .4 },
  // The tyre's part, on firm and on loose ground (scree, mud, sand, bed): slip and slide of the ground times this. build: metres the tread winds up before it pulls with all its force. settle: damping of the tread while the wheel stands, seconds
  TREADS: { knobbly: { slip: [1.15, 1], slide: [.98, 1.04], build: .15, settle: .05 }, dual: { slip: [1, 1], slide: [1, 1], build: .12, settle: .05 }, road: { slip: [.85, .9], slide: [1.02, .94], build: .1, settle: .05 }, balloon: { slip: [1.2, 1.05], slide: [.98, 1.06], build: .17, settle: .05 } },
  BIKES: [
    { id: 'trail', max: 640, gears: [.26, .38, .51, .66, .83, 1.03], power: 95, pull: [.45, .75, .96, 1, .87, .62], mass: 1.06, com: 18.5, agile: .98, steady: .6, stand: 8.6, belly: 0, scrape: .4, brake: 1.25, grip: { hard: 1, grass: 1.01, rock: 1, mud: 1.02, sand: .95, snow: 1.01 }, drag: [1, 1], tread: 'knobbly', ease: .68, wheel: [38.3, 38.3], ears: { tyre: 1.05, wind: .85, tone: .97 },
      front: { mass: .09, travel: 305, rate: 190, pre: 20, compress: 17, rebound: 11, hold: 3, stop: [80, 8500, 190] },
      rear: { mass: .115, travel: 300, rate: 190, pre: 20, compress: 16.5, rebound: 11, hold: 2.6, stop: [80, 8500, 190], lever: [2.9, 2.5] },
      rider: { mass: .255, at: [-10, 50], back: 9, up: 4, pull: 8 },
      tyre: [4200, 42, 50, 30000] },
    { id: 'scram', max: 645, gears: [.27, .42, .59, .79, 1.04], power: 93, pull: [.6, .92, 1, .96, .85, .66], mass: 1.32, com: 18.5, agile: .88, steady: .45, stand: 7, belly: 0, scrape: .45, brake: 1.24, grip: { hard: 1.02, grass: .97, rock: .955, mud: .915, sand: .855, snow: .92 }, drag: [1.15, 1.15], tread: 'dual', ease: .74, wheel: [36.6, 36.6], ears: { tyre: .95, spring: 1.1 },
      front: { mass: .09, travel: 245, rate: 295, pre: 20, compress: 30, rebound: 17, hold: 3, stop: [80, 6500, 150] },
      rear: { mass: .115, travel: 240, rate: 300, pre: 20, compress: 24, rebound: 17, hold: 3.2, stop: [80, 6500, 150], lever: [2.6, 2.4] },
      rider: { mass: .205, at: [-11, 49], back: 9, up: 4, pull: 8 },
      tyre: [5200, 48, 50, 36000] },
    { id: 'maxi', max: 620, gears: [], power: 71, pull: [.6, .85, 1, .98, .9, .75], mass: 1.31, com: 16, agile: .84, steady: .8, stand: 7.6, belly: -1, scrape: .45, brake: 1.05, grip: { hard: .99, grass: .93, rock: .93, mud: .905, sand: .85, snow: .9 }, drag: [1.05, 1.1], tread: 'road', ease: .8, wheel: [22.4, 22.4], ears: { tyre: .8, skid: .9, spring: .8, stop: 1.15, brake: .85, wind: .7, tone: 1.08 },
      front: { mass: .08, travel: 230, rate: 312, pre: 20, compress: 26, rebound: 16, hold: 3, stop: [80, 9000, 220] },
      rear: { mass: .15, travel: 225, rate: 300, pre: 20, compress: 25, rebound: 16, hold: 2.8, stop: [80, 9000, 220], lever: [2.2, 2.1] },
      help: { calm: 2.6 }, rider: { mass: .205, at: [-9, 46], back: 7, up: 3, pull: 6 },
      tyre: [5200, 45, 50, 36000] },
    { id: 'red', max: 655, gears: [.32, .455, .61, .787, 1.03], power: 109, pull: [.32, .48, .68, .99, .95, .78], mass: 1, com: 17.5, agile: 1, steady: .2, stand: 8.4, belly: 0, scrape: .4, brake: 1.12, grip: { hard: .98, grass: 1.03, rock: 1.02, mud: 1.055, sand: 1.02, snow: 1.04 }, drag: [.94, .92], tread: 'knobbly', ease: .65, wheel: [33.1, 33.1], ears: { tyre: 1.1, tone: .95 },
      front: { mass: .085, travel: 320, rate: 190, pre: 20, compress: 18, rebound: 11, hold: 3.2, stop: [80, 8000, 180] },
      rear: { mass: .11, travel: 320, rate: 185, pre: 20, compress: 17, rebound: 11, hold: 2.6, stop: [80, 8000, 180], lever: [2.9, 2.4] },
      rider: { mass: .27, at: [-10, 44] },
      tyre: [4000, 40, 50, 30000] },
    { id: 'green', max: 652, gears: [.32, .455, .61, .787, 1.03], power: 103.5, pull: [.42, .66, .86, 1, .93, .74], mass: 1, com: 15.5, agile: 1, steady: 1, stand: 8.4, belly: 0, scrape: .4, brake: 1.18, grip: { hard: .98, grass: 1.03, rock: 1.03, mud: 1.085, sand: 1.045, snow: 1.04 }, drag: [.94, .92], tread: 'knobbly', ease: .65, wheel: [33.1, 33.1], ears: { tyre: 1.1, tone: .95 },
      front: { mass: .085, travel: 315, rate: 180, pre: 20, compress: 17, rebound: 11, hold: 3.2, stop: [80, 8000, 180] },
      rear: { mass: .11, travel: 315, rate: 195, pre: 20, compress: 16.5, rebound: 11, hold: 2.6, stop: [80, 8000, 180], lever: [2.9, 2.4] },
      help: { calm: 2.8 }, rider: { mass: .27, at: [-10, 44] },
      tyre: [4000, 40, 50, 30000] },
    { id: 'orange', max: 650, gears: [.32, .455, .61, .787, 1.03], power: 105.5, pull: [.3, .45, .68, .95, 1, .82], mass: .965, com: 17.5, agile: 1.14, steady: .3, stand: 8.4, belly: 1, scrape: .4, brake: 1.14, grip: { hard: .98, grass: 1.03, rock: 1.03, mud: 1.035, sand: 1.005, snow: 1.04 }, drag: [.92, .9], tread: 'knobbly', ease: .65, wheel: [32.0, 32.0], ears: { tyre: 1.1, tone: .97 },
      front: { mass: .083, travel: 320, rate: 182, pre: 20, compress: 17, rebound: 10.5, hold: 3.2, stop: [80, 7800, 175] },
      rear: { mass: .108, travel: 310, rate: 180, pre: 20, compress: 16.5, rebound: 10.5, hold: 2.6, stop: [80, 7800, 175], lever: [2.9, 2.5] },
      help: { calm: 1.7 }, rider: { mass: .28, at: [-10, 44] },
      tyre: [4000, 40, 50, 30000] },
    { id: 'blue', max: 638, gears: [.32, .455, .61, .787, 1.03], power: 98, pull: [.6, 1, 1, .95, .84, .6], mass: .995, com: 17.5, agile: .98, steady: .2, stand: 8.2, belly: 0, scrape: .4, brake: 1.2, grip: { hard: .98, grass: 1.03, rock: 1.03, mud: 1.11, sand: 1.045, snow: 1.04 }, drag: [.94, .92], tread: 'knobbly', ease: .62, wheel: [33.0, 33.0], ears: { tyre: 1.1, tone: .94 },
      front: { mass: .085, travel: 320, rate: 188, pre: 20, compress: 18, rebound: 11, hold: 3.2, stop: [80, 8000, 180] },
      rear: { mass: .11, travel: 325, rate: 180, pre: 20, compress: 17, rebound: 11, hold: 2.6, stop: [80, 8000, 180], lever: [2.9, 2.4] },
      rider: { mass: .27, at: [-10, 44] },
      tyre: [4000, 40, 50, 30000] },
    { id: 'moto', max: 700, gears: [.267, .417, .586, .749, .888, 1.03], power: 105, pull: [.5, .8, .97, 1, .92, .72], mass: 1.12, com: 19, agile: .93, steady: .3, stand: 7.4, belly: 0, scrape: .45, brake: 1.36, grip: { hard: 1.1, grass: .95, rock: .93, mud: .74, sand: .745, snow: .85 }, drag: [1.3, 1.35], tread: 'road', ease: .85, wheel: [24.0, 24.0], ears: { tyre: .8, skid: 1.1, stop: 1.1, brake: 1.2, wind: 1.05, tone: 1.1 },
      front: { mass: .08, travel: 265, rate: 265, pre: 20, compress: 24, rebound: 15, hold: 3.8, stop: [75, 5800, 130] },
      rear: { mass: .1, travel: 265, rate: 255, pre: 20, compress: 22, rebound: 14, hold: 3.7, stop: [75, 5800, 130], lever: [2.8, 2.4] },
      rider: { mass: .24, at: [-10, 44.5], up: 8 },
      tyre: [5000, 42, 40, 34000] },
    { id: 'quad', max: 560, gears: [.46, .69, 1.03], power: 62, pull: [.7, .97, 1, .92, .78, .6], mass: 2.1, com: 7, agile: .72, steady: .95, stand: 3, belly: -7, scrape: .38, brake: 1.1, grip: { hard: .93, grass: 1, rock: .98, mud: .96, sand: .92, snow: 1 }, drag: [.85, .8], tread: 'balloon', ease: .6, wheel: [72, 78], ears: { tyre: 1.15, skid: .9, land: .85, spring: .9, stop: 1.15, brake: .9, wind: .85, tone: .84 }, head: [-1, 72], four: { loss: .04, top: .05, time: .35, lock: 2.5 },
      front: { mass: .092, travel: 175, rate: 630, pre: 20, compress: 68, rebound: 30, hold: 4, stop: [60, 10000, 250] },
      rear: { mass: .105, travel: 203, rate: 560, pre: 20, compress: 68, rebound: 29, hold: 2.2, stop: [60, 10000, 250], lever: [1.6, 1.5] },
      help: { calm: 2.6 }, rider: { mass: .128, at: [-8, 37], back: 9, fwd: 9, up: 6, pull: 5, tuck: 4 },
      tyre: [4600, 55, 110, 40000] }],
};
// What a bike's entry leaves out. An older entry has `sag`, `damp` and `stop` for both wheels: sag becomes `stand`, and each leg gets a travel, a spring and dampers in proportion to them and to the weight.
// 22.7 N: what one leg of a 450 carries. The bike stands at .31 of its travel. The other numbers are those of the 450s
window.PHYS.fill = b => { const { sag = 8.4, damp = .42, stop = 11.5, ...n } = b, m = b.mass || 1, round = v => +v.toFixed(1), travel = Math.round((stop + 4.5) * 20), c = damp / .42 * m,
  leg = (l, mass) => ({ mass, travel, rate: Math.round(22.7 * m / (travel * .31 + 20) * 1000), pre: 20, compress: round(17 * c), rebound: round(11 * c), hold: 3, stop: [80, Math.round(8000 * m), Math.round(180 * m)], top: [3000, 20], lever: [1, 1], ...l });
  const rider = { back: 13, fwd: 13, up: 10, pull: 12, tuck: 6, quick: 9, legs: [450, 50, 220, 240], arms: [700, 45, 330], mass: .27 / m, at: [-10, 44], ...b.rider }, tread = b.tread || 'dual', t = window.PHYS.TREADS[tread], hold = {}, help = { back: 21, fwd: 24, spin: 8.4, turn: 5.5, ease: 3, level: 8, calm: 2, even: 1.2, most: 1.2, loop: .9, nose: .35, ...b.help };
  // slip, slide, fade, dig, build, settle, roll on every ground
  for (const [k, g] of Object.entries(window.PHYS.TRACTION)) { const i = +['scree', 'mud', 'sand', 'bed'].includes(k), cut = v => +v.toFixed(3); hold[k] = [cut(g.slip * t.slip[i]), cut(Math.min(1, g.slide * t.slide[i])), g.fade, g.dig, t.build, t.settle, g.roll]; }
  return { ...n, ears: { tyre: 1, skid: 1, land: 1, spring: 1, stop: 1, brake: 1, wind: 1, tone: 1, ...b.ears }, stand: b.stand ?? sag, rider, help, front: leg(b.front, .085), rear: leg(b.rear, .11), tyre: b.tyre || [Math.round(4000 * m), Math.round(40 * m), 50, 30000], wheel: b.wheel || [round(33 * m), round(33 * m)], tread, ease: b.ease ?? .6, hold }; };
window.PHYS.BIKES = window.PHYS.BIKES.map(window.PHYS.fill);
// For the garage, from the numbers above: three bars (speed from half of the fastest, power for each kilo from nothing, so half a bar is half the power; grip; 0..1), and how well the bike does on hard ground, mud, sand, rock and snow (1 to 3 dots)
for (const b of window.PHYS.BIKES) { const g = b.grip, n = v => +Math.max(.08, Math.min(1, v)).toFixed(2), dots = (v, two, three) => v >= three ? 3 : v >= two ? 2 : 1;
  b.bars = [n((b.max - 350) / 350), n(b.power / 109), n(((g.hard + g.grass + g.rock + g.mud + g.sand + g.snow) / 6 - .8) / .24)];
  b.likes = [dots(g.hard, .9, 1.1), dots(g.mud / b.drag[0], .7, .9), dots(g.sand / b.drag[1], .7, .9), dots(g.rock + (b.four ? -2 : b.belly) * .02 /* the quad's belly is measured from another drawing: it hangs 2 px lower than that of the 450s */, .86, 1), dots(g.snow, .9, 1)]; }
// Small pictures of these five grounds, 32 x 20: [path, colour] on a light sky
window.PHYS.LOOKS = [
  [['M0 11H32V20H0Z', '#c08a55'], ['M0 11H32V13H0Z', '#e8bb86'], ['M3 16H9V17.5H3ZM13 16H19V17.5H13ZM23 16H29V17.5H23Z', '#8a5a30']],
  [['M0 9H32V20H0Z', '#7a4f2c'], ['M0 12Q4 9 8 12T16 12T24 12T32 12V20H0Z', '#3f2412'], ['M6 15Q9 13.5 12 15Q9 16.5 6 15ZM19 16.5Q22 15 25 16.5Q22 18 19 16.5Z', '#8a6240'], ['M14 9A2 2 0 0 1 18 9A2 2 0 0 1 14 9ZM21 5A1.3 1.3 0 0 1 23.6 5A1.3 1.3 0 0 1 21 5Z', '#3f2412']],
  [['M0 12Q8 4 17 11T32 9V20H0Z', '#f0c46c'], ['M0 17Q9 10 18 15T32 13V20H0Z', '#d99a3c']],
  [['M0 15H32V20H0Z', '#6d675c'], ['M2 16L5 8L11 5L15 9L16 16Z', '#a39a88'], ['M5 8L11 5L12 10Z', '#cfc6b2'], ['M15 16L18 10L24 8L29 11L31 16Z', '#8b8373'], ['M18 10L24 8L23 12Z', '#c0b7a3']],
  [['M0 11Q9 6 18 10T32 9V20H0Z', '#ffffff'], ['M0 16Q10 12 20 15T32 14V20H0Z', '#c3dcf0'], ['M5 3H7V5H5ZM14 5H16V7H14ZM24 2H26V4H24Z', '#ffffff']]];
