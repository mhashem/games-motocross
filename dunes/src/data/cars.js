// Cars as data. Names follow the Gulf nickname research (Dec 2026): a well-sourced folk type word
// (شاص pickup, ربع short 2-door, ونيت pickup, جيب 4x4) plus an invented name, so no name points at a
// brand or a real person. Change `name` here and nothing else changes. No brand names or logos anywhere.
// nameStatus 'draft' = to be checked by someone from the Gulf before release.
// Units: metres, kilograms, newton-metres, metres per second.
(function (G) {
const D = G.DUNES = G.DUNES || {};

// style picks the body drawing: pickup, short, suv, long, wide.
// look: body colour, darker trim, window tint, rim colour.
D.CARS = [
  { id: 'shas', name: 'شاص الصقر', nameStatus: 'draft', like: 'pickup, Land Cruiser 70 pickup-style', style: 'pickup', price: 0,
    body: { len: 4.5, h: 1.15, wheelbase: 2.9, wheelR: 0.48, lift: 0.28 },
    mass: 1250, torque: 3400, vmax: 21, grip: 0.86, air: 1.0, susp: { hz: 3.0, damp: 0.45, travel: 0.22 },
    look: { body: '#f4f1ea', trim: '#b9b1a1', glass: '#3c5a6b', rim: '#c8ccd2', stripe: '#d9402b' } },

  { id: 'rub', name: 'ربع الرمال', nameStatus: 'draft', like: 'short 2-door 4x4', style: 'short', price: 600,
    body: { len: 3.9, h: 1.4, wheelbase: 2.35, wheelR: 0.48, lift: 0.3 },
    mass: 1150, torque: 3600, vmax: 21, grip: 0.88, air: 1.25, susp: { hz: 3.1, damp: 0.45, travel: 0.24 },
    look: { body: '#d8c24a', trim: '#8f7d1f', glass: '#2c3b44', rim: '#efefef', stripe: '#2b2b2b' } },

  { id: 'runner', name: 'جيب الغزال', nameStatus: 'draft', like: 'mid SUV, 4Runner-style', style: 'suv', price: 900,
    body: { len: 4.6, h: 1.35, wheelbase: 2.8, wheelR: 0.5, lift: 0.3 },
    mass: 1400, torque: 4300, vmax: 22, grip: 0.88, air: 1.0, susp: { hz: 3.0, damp: 0.5, travel: 0.24 },
    look: { body: '#2f6f8f', trim: '#1f4a60', glass: '#25363f', rim: '#2b2b2b', stripe: '#f2c14e' } },

  { id: 'aneed', name: 'ونيت العنيد', nameStatus: 'draft', like: 'sport pickup, Tacoma-style', style: 'pickup', price: 1400,
    body: { len: 4.7, h: 1.2, wheelbase: 3.0, wheelR: 0.52, lift: 0.34 },
    mass: 1350, torque: 4700, vmax: 24, grip: 0.9, air: 1.1, susp: { hz: 2.8, damp: 0.55, travel: 0.28 },
    look: { body: '#e0662b', trim: '#9e3f12', glass: '#2a2f35', rim: '#1d1d1d', stripe: '#1d1d1d' } },

  { id: 'cruiser', name: 'جيب الذيب', nameStatus: 'draft', like: 'big SUV, Land Cruiser-style', style: 'suv', price: 2200,
    body: { len: 4.95, h: 1.45, wheelbase: 2.95, wheelR: 0.52, lift: 0.3 },
    mass: 1750, torque: 6400, vmax: 25, grip: 0.9, air: 0.9, susp: { hz: 2.8, damp: 0.55, travel: 0.26 },
    look: { body: '#f2f2ef', trim: '#8f9499', glass: '#30414d', rim: '#b8bcc2', stripe: '#c9a227' } },

  { id: 'taweel', name: 'جيب الطويل', nameStatus: 'draft', like: 'long SUV, Tahoe-style', style: 'long', price: 3200,
    body: { len: 5.3, h: 1.45, wheelbase: 3.25, wheelR: 0.52, lift: 0.3 },
    mass: 1900, torque: 7200, vmax: 27, grip: 0.88, air: 0.85, susp: { hz: 2.7, damp: 0.55, travel: 0.26 },
    look: { body: '#202326', trim: '#101214', glass: '#3d4f5c', rim: '#c3c6ca', stripe: '#8a8f95' } },

  { id: 'areed', name: 'العريض', nameStatus: 'draft', like: 'wide military-style truck, Hummer-style', style: 'wide', price: 4800,
    body: { len: 4.9, h: 1.4, wheelbase: 3.2, wheelR: 0.6, lift: 0.42 },
    mass: 2100, torque: 8600, vmax: 24, grip: 0.95, air: 0.8, susp: { hz: 2.6, damp: 0.6, travel: 0.32 },
    look: { body: '#c9b27c', trim: '#8d7a4f', glass: '#2e3a3f', rim: '#5b5b4e', stripe: '#5b5b4e' } },
];

D.carById = id => D.CARS.find(c => c.id === id) || D.CARS[0];
})(typeof window !== 'undefined' ? window : globalThis);
