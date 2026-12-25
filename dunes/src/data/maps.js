// Maps as data, inspired by well-known Gulf dune areas. Shapes are made up from a seed,
// so the same map is the same course for every player (and for multiplayer later).
// dunes: how many dunes a level has. h: dune height range (m). slope: steepest windward slope
// at the start and end of the level (degrees). soft: sand drag, 0 firm .. 1 very soft.
(function (G) {
const D = G.DUNES = G.DUNES || {};

D.MAPS = [
  { id: 'riyadh', name: 'رمال الرياض الحمرا', place: 'السعودية', stars: 1, seed: 11,
    dunes: 10, h: [3, 9], slope: [14, 24], lee: [26, 38], gap: [10, 22], cpEvery: 3, soft: 0.35, sandGrip: 0.95,
    reward: 120, time: 95,
    sand: { top: '#e9884a', mid: '#cf6a33', deep: '#9c4521', ripple: '#f6a46c', far: ['#f0a56f', '#e38d58'] },
    sky: { day: ['#7cc4ef', '#cfe9f5', '#ffe2b8'], night: ['#0b1430', '#1c2a55', '#4a3a5f'] } },

  { id: 'bigred', name: 'التل الأحمر', place: 'الإمارات', stars: 2, seed: 23,
    dunes: 12, h: [6, 16], slope: [20, 30], lee: [30, 42], gap: [9, 18], cpEvery: 3, soft: 0.45, sandGrip: 0.93,
    reward: 200, time: 120,
    sand: { top: '#ef7d44', mid: '#d7602e', deep: '#a3401c', ripple: '#ff9f6a', far: ['#f59a63', '#e57d48'] },
    sky: { day: ['#6fb8ea', '#c7e5f4', '#ffd9a8'], night: ['#0a1129', '#1a2550', '#503a58'] } },

  { id: 'tuwaiq', name: 'حافة طويق', place: 'السعودية', stars: 2, seed: 71,
    dunes: 9, h: [4, 11], slope: [16, 25], lee: [26, 36], gap: [10, 18], cpEvery: 3, soft: 0.3, sandGrip: 0.95,
    reward: 260, time: 120,
    // stepped climbs between the dunes; the last one needs tyres, lift and turbo
    steps: { every: 3, n: [3, 5], rise: [0.3, 0.55], land: [3.5, 5.5] },
    stairFinale: { n: 6, rise: [0.45, 0.55, 0.6, 0.65, 0.7, 0.72], land: 4 },
    sand: { top: '#ecc48e', mid: '#d29f66', deep: '#93643a', ripple: '#f8dcae', far: ['#dcb88d', '#c99d6f'] },
    sky: { day: ['#6db8ea', '#cbe6f4', '#ffe7bf'], night: ['#09132c', '#192653', '#45395d'] } },

  { id: 'wahiba', name: 'رمال وهيبة', place: 'عُمان', stars: 3, seed: 37,
    dunes: 14, h: [8, 22], slope: [24, 35], lee: [28, 40], gap: [6, 14], cpEvery: 4, soft: 0.62, sandGrip: 0.92,
    reward: 300, time: 150,
    sand: { top: '#f0c27a', mid: '#dba35a', deep: '#a8763a', ripple: '#fbd89a', far: ['#f6d197', '#e9b977'] },
    sky: { day: ['#5fb0e6', '#c2e3f3', '#fff0c8'], night: ['#08122a', '#172452', '#3d3c62'] } },

  { id: 'moreeb', name: 'تل مرعب', place: 'ليوا، الإمارات', stars: 4, seed: 53,
    dunes: 8, h: [10, 22], slope: [22, 29], lee: [30, 40], gap: [8, 14], cpEvery: 2, soft: 0.6, sandGrip: 0.92,
    reward: 500, time: 150,
    // The final climb: one giant dune with the finish flag on top.
    finale: { h: 90, slope: 35 },
    sand: { top: '#f3b865', mid: '#de9a47', deep: '#a8692c', ripple: '#ffd28e', far: ['#f6c983', '#eab06a'] },
    sky: { day: ['#58aee8', '#bfe2f4', '#ffe6b5'], night: ['#060f26', '#15204a', '#433a5c'] } },
  { id: 'daraj', name: 'الدرج الكبير', place: 'طويق، السعودية', stars: 5, seed: 89,
    dunes: 10, h: [6, 14], slope: [20, 29], lee: [28, 38], gap: [8, 14], cpEvery: 2, soft: 0.4, sandGrip: 0.94,
    reward: 700, time: 150,
    steps: { every: 2, n: [4, 6], rise: [0.45, 0.75], land: [3.5, 5] },
    stairFinale: { n: 8, rise: [0.75, 0.85, 0.9, 0.95, 1.0, 1.0, 1.05, 1.1], land: 3.5 },
    sand: { top: '#e6b47c', mid: '#c88a52', deep: '#83552f', ripple: '#f4cf9a', far: ['#d4a87a', '#be8c5d'] },
    sky: { day: ['#5aaae4', '#c0e0f2', '#ffe0b0'], night: ['#070f26', '#151f4a', '#43385a'] } },
];

D.mapById = id => D.MAPS.find(m => m.id === id) || D.MAPS[0];
})(typeof window !== 'undefined' ? window : globalThis);
