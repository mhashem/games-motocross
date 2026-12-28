// The ninth machine as data: a big 4x4 quad. This file is the source for both games: tools/export-data.mjs copies it to QuadArt.java.
window.QUADART = (() => {
const BOX = { body: [-300, -260, 600, 300] };
const parts = { body: ['f|M-200 -60L-220 -130L200 -130L220 -60L140 0H-140Z|#22242b'] };
const BIKE = { id: 'quad', n: 'فهد', L: 69.5, r: 17.85, sound: 'utility675', pose: { hip: [-13, -34], foot: [2, -4], hand: [12, -47] }, pal: ['#08090c', '#23262e', '#8b93a2'], suit: ['#2a2d35', '#101217', '#e0202a', '#23262e', '#17191f', '#23262e', '#e0202a'], parts };
return { ORDER: 'DML', BOX, BIKE }; })();
