// How each bike rides. The only place for these numbers: `node tools/export-data.mjs` copies them to Phys.java for the native game.
// docs/BIKES.md tells for every number whether it comes from a source, is worked out from one, or is our own judgement.
//
// max: top speed, px/s. gears: share of the top speed at which each gear reaches the sound's top rpm; none = belt drive.
// power: strongest pull times speed, for one kg of bike (so already divided by weight). pull: torque at 0, 20, 40, 60, 80 and 100% of the top rpm; only its shape counts.
// mass: weight with a rider against a 450 with a rider. com: height of the centre of mass above the axles, px. agile: how fast the rider can tip the bike. steady: how much it resists tipping by itself, 0..1.
// sag: how far the bike sinks on its springs standing still, px. damp: damping of the springs. stop: travel before the firm stop, px. belly: how much higher (+) or lower (-) the engine hangs, px. scrape: friction of the belly.
// brake: strength of the front brake. grip: share of the ground's grip that the tyres use. drag: how deep they sink, in mud and in sand.
window.PHYS = {
  // friction of the ground itself. grass: earth with grass on it. bed: the bottom of a stream. scree: loose stones on a mountain; tyres hold on it as they do on sand
  GROUND: { hard: 1.4, grass: 1.4, snow: 1.4, rock: 1.2, scree: 1.1, mud: .85, sand: 1, ice: .3, bed: 1.05, wood: 1.25 },
  BIKES: [
    { id: 'trail', max: 640, gears: [.26, .38, .51, .66, .83, 1.03], power: 95, pull: [.45, .75, .96, 1, .87, .62], mass: 1.06, com: 18.5, agile: .98, steady: .6, sag: 8.6, damp: .42, stop: 11, belly: 0, scrape: .4, brake: 1, grip: { hard: 1, grass: 1.01, rock: 1, mud: .99, sand: .97, snow: 1.01 }, drag: [1, 1] },
    { id: 'scram', max: 645, gears: [.27, .42, .59, .79, 1.04], power: 93, pull: [.6, .92, 1, .96, .85, .66], mass: 1.32, com: 18.5, agile: .88, steady: .45, sag: 7, damp: .45, stop: 9.2, belly: 0, scrape: .45, brake: 1, grip: { hard: 1.05, grass: .97, rock: .97, mud: .87, sand: .87, snow: .92 }, drag: [1.15, 1.15] },
    { id: 'maxi', max: 620, gears: [], power: 70, pull: [.6, .85, 1, .98, .9, .75], mass: 1.31, com: 16, agile: .84, steady: .8, sag: 7.6, damp: .5, stop: 9.2, belly: -1, scrape: .45, brake: 1, grip: { hard: 1.05, grass: .93, rock: .9, mud: .85, sand: .84, snow: .9 }, drag: [1.05, 1.1] },
    { id: 'red', max: 655, gears: [.32, .455, .61, .787, 1.03], power: 108, pull: [.32, .48, .68, .99, .95, .78], mass: 1, com: 17.5, agile: 1, steady: .2, sag: 8.4, damp: .4, stop: 11.5, belly: 0, scrape: .4, brake: 1, grip: { hard: .98, grass: 1.03, rock: 1.02, mud: 1.06, sand: 1.05, snow: 1.04 }, drag: [.94, .92] },
    { id: 'green', max: 645, gears: [.32, .455, .61, .787, 1.03], power: 102, pull: [.42, .66, .86, 1, .93, .74], mass: 1, com: 17, agile: 1, steady: 1, sag: 8.4, damp: .44, stop: 11.5, belly: 0, scrape: .4, brake: 1, grip: { hard: .98, grass: 1.03, rock: 1.03, mud: 1.07, sand: 1.06, snow: 1.04 }, drag: [.94, .92] },
    { id: 'orange', max: 650, gears: [.32, .455, .61, .787, 1.03], power: 104, pull: [.3, .45, .68, .95, 1, .82], mass: .965, com: 17.5, agile: 1.14, steady: .3, sag: 8.4, damp: .42, stop: 11.5, belly: 1, scrape: .4, brake: 1, grip: { hard: .98, grass: 1.03, rock: 1.03, mud: 1.06, sand: 1.05, snow: 1.04 }, drag: [.92, .9] },
    { id: 'blue', max: 638, gears: [.32, .455, .61, .787, 1.03], power: 99, pull: [.6, 1, 1, .95, .84, .6], mass: .995, com: 17.5, agile: .98, steady: .2, sag: 8.2, damp: .44, stop: 11.7, belly: 0, scrape: .4, brake: 1, grip: { hard: .98, grass: 1.03, rock: 1.03, mud: 1.07, sand: 1.06, snow: 1.04 }, drag: [.94, .92] },
    { id: 'moto', max: 700, gears: [.267, .417, .586, .749, .888, 1.03], power: 104, pull: [.5, .8, .97, 1, .92, .72], mass: 1.12, com: 19, agile: .93, steady: .3, sag: 7.4, damp: .5, stop: 10, belly: 0, scrape: .45, brake: 1.15, grip: { hard: 1.12, grass: .95, rock: .93, mud: .72, sand: .74, snow: .85 }, drag: [1.3, 1.35] }],
};
// For the garage, from the numbers above: three bars (speed, power, grip; 0..1), and how well the bike does on hard ground, mud, sand, rock and snow (1 to 3 dots)
for (const b of window.PHYS.BIKES) { const g = b.grip, n = v => +Math.max(.08, Math.min(1, v)).toFixed(2), dots = (v, two, three) => v >= three ? 3 : v >= two ? 2 : 1;
  b.bars = [n((b.max - 590) / 110), n((b.power - 50) / 58), n(((g.hard + g.grass + g.rock + g.mud + g.sand + g.snow) / 6 - .8) / .24)];
  b.likes = [dots(g.hard, .9, 1.1), dots(g.mud / b.drag[0], .7, .9), dots(g.sand / b.drag[1], .7, .9), dots(g.rock + b.belly * .02, .86, 1), dots(g.snow, .9, 1)]; }
// Small pictures of these five grounds, 32 x 20: [path, colour] on a light sky
window.PHYS.LOOKS = [
  [['M0 11H32V20H0Z', '#c08a55'], ['M0 11H32V13H0Z', '#e8bb86'], ['M3 16H9V17.5H3ZM13 16H19V17.5H13ZM23 16H29V17.5H23Z', '#8a5a30']],
  [['M0 9H32V20H0Z', '#7a4f2c'], ['M0 12Q4 9 8 12T16 12T24 12T32 12V20H0Z', '#3f2412'], ['M6 15Q9 13.5 12 15Q9 16.5 6 15ZM19 16.5Q22 15 25 16.5Q22 18 19 16.5Z', '#8a6240'], ['M14 9A2 2 0 0 1 18 9A2 2 0 0 1 14 9ZM21 5A1.3 1.3 0 0 1 23.6 5A1.3 1.3 0 0 1 21 5Z', '#3f2412']],
  [['M0 12Q8 4 17 11T32 9V20H0Z', '#f0c46c'], ['M0 17Q9 10 18 15T32 13V20H0Z', '#d99a3c']],
  [['M0 15H32V20H0Z', '#6d675c'], ['M2 16L5 8L11 5L15 9L16 16Z', '#a39a88'], ['M5 8L11 5L12 10Z', '#cfc6b2'], ['M15 16L18 10L24 8L29 11L31 16Z', '#8b8373'], ['M18 10L24 8L23 12Z', '#c0b7a3']],
  [['M0 11Q9 6 18 10T32 9V20H0Z', '#ffffff'], ['M0 16Q10 12 20 15T32 14V20H0Z', '#c3dcf0'], ['M5 3H7V5H5ZM14 5H16V7H14ZM24 2H26V4H24Z', '#ffffff']]];
