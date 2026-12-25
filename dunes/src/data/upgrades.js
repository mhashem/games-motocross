// Upgrades as data. Each level changes numbers the physics uses AND what is drawn,
// so every purchase is felt on the next run and seen at once in the garage.
(function (G) {
const D = G.DUNES = G.DUNES || {};

D.MAX_LEVEL = 5;

// price[i] is the cost of going from level i to i+1, before the car's price factor.
D.UPGRADES = [
  { id: 'turbo', name: 'تيربو', what: 'قوة أكثر وسرعة أعلى', price: [120, 260, 480, 800, 1250] },
  { id: 'susp', name: 'مساعدات', what: 'نزلة أنعم وثبات بالهوا', price: [100, 220, 400, 680, 1050] },
  { id: 'arms', name: 'مقصات', what: 'رفعة أعلى وشوط أطول', price: [110, 240, 430, 720, 1100] },
  { id: 'wheels', name: 'كفرات', what: 'كفرات أكبر ومسكة أقوى بالرمل', price: [130, 280, 500, 840, 1300] },
];

// Pricier cars cost more to upgrade, like a real garage.
D.priceFactor = car => 1 + car.price / 4000;
D.upgradePrice = (car, upId, level) => {
  const u = D.UPGRADES.find(x => x.id === upId);
  if (!u || level >= D.MAX_LEVEL) return null;
  return Math.round(u.price[level] * D.priceFactor(car) / 10) * 10;
};

// The single place that turns a car and its upgrade levels into physics numbers.
// Pure: no DOM, no physics library. Used by the simulation, the garage bars and the tests.
D.computeStats = (car, lv = {}) => {
  const t = lv.turbo | 0, s = lv.susp | 0, a = lv.arms | 0, w = lv.wheels | 0, b = car.body;
  const wheelR = b.wheelR * (1 + 0.075 * w);
  return {
    mass: car.mass,
    // total wheel torque, shared by four wheels (drawn as two). Bigger tyres come re-geared,
    // so they never cost pulling power.
    torque: car.torque * (1 + 0.16 * t) * (wheelR / b.wheelR),
    vmax: car.vmax * (1 + 0.06 * t),            // top speed, m/s
    boost: t,                                   // drawing and sound: scoop, snorkel, whistle
    wheelR,
    grip: car.grip * (1 + 0.05 * w),            // tyre friction on sand
    flotation: Math.min(0.75, 0.12 * w + 0.03 * s), // less sand drag with wider, bigger tyres
    // springs are sized in the simulation so a stock car at rest uses about a third of its
    // travel; each level makes them a little softer, with stronger dampers to match
    spring: 1 - 0.04 * s,
    damp: car.susp.damp + 0.07 * s,
    travel: car.susp.travel + 0.05 * a + 0.015 * s, // suspension travel each way, m
    lift: b.lift + 0.085 * a,                   // body raised above the axles, m
    air: car.air * (1 + 0.09 * s),              // how quickly you can tilt in the air
    len: b.len, h: b.h, wheelbase: b.wheelbase,
  };
};

// 0..1 bars for the garage. Fixed ranges so cars compare honestly.
D.statBars = st => {
  const n = (v, lo, hi) => Math.max(0, Math.min(1, (v - lo) / (hi - lo)));
  return [
    { id: 'power', name: 'قوة', v: n(st.torque / st.mass, 2.0, 7.5) },
    { id: 'speed', name: 'سرعة', v: n(st.vmax, 18, 36) },
    { id: 'grip', name: 'مسكة', v: n(st.grip * (1 + st.flotation * 0.5), 0.8, 1.45) },
    { id: 'lift', name: 'رفعة', v: n(st.lift + st.wheelR, 0.7, 1.75) },
    { id: 'control', name: 'ثبات', v: n(st.damp + st.air * 0.4, 0.75, 1.55) },
  ];
};
})(typeof window !== 'undefined' ? window : globalThis);
