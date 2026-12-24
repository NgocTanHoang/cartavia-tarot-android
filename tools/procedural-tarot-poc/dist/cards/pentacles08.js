import { SeededRng } from '../prng.js';
import { PALETTE, botanicalLeaf, contourHatchingLines } from '../hatching.js';
function drawEngravedCoin(cx, cy, r) {
    const pts = [];
    for (let i = 0; i < 5; i++) {
        const idx = (i * 2) % 5;
        const angle = (-90 + idx * 72) * (Math.PI / 180);
        pts.push(`${(Math.cos(angle) * r * 0.72).toFixed(1)},${(Math.sin(angle) * r * 0.72).toFixed(1)}`);
    }
    return `
  <g transform="translate(${cx.toFixed(1)}, ${cy.toFixed(1)})">
    <circle cx="0" cy="0" r="${r}" fill="${PALETTE.gold}" fill-opacity="0.72" stroke="${PALETTE.nero}" stroke-width="2" />
    <circle cx="0" cy="0" r="${(r * 0.84).toFixed(1)}" fill="none" stroke="${PALETTE.nero}" stroke-width="1.1" />
    <polygon points="${pts.join(' ')}" fill="none" stroke="${PALETTE.nero}" stroke-width="1.5" stroke-linejoin="round" />
  </g>`;
}
export function renderPentacles08Svg(seed = 808) {
    const rng = new SeededRng(seed);
    // 8 coins arranged in a disciplined workshop column + workbench progression (no deformed human body)
    const positions = [
        [255, 250, 46],
        [255, 370, 46],
        [255, 490, 46],
        [255, 610, 46],
        [255, 730, 46],
        [465, 310, 46],
        [465, 450, 46],
        [465, 600, 52],
    ];
    const coins = positions.map(([x, y, r]) => drawEngravedCoin(x, y, r)).join('\n');
    const oliveSpray = [
        botanicalLeaf(150, 810, -45, 0.9, rng),
        botanicalLeaf(175, 780, -75, 0.85, rng),
        botanicalLeaf(560, 810, -135, 0.9, rng),
        botanicalLeaf(535, 780, -105, 0.85, rng),
    ].join('\n');
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 1200" width="720" height="1200">
    <!-- Florentine Artisan Terrace & Workshop Bench -->
    <path d="M 110 850 L 610 850 L 610 1030 L 110 1030 Z" fill="${PALETTE.pergamena}" stroke="${PALETTE.nero}" stroke-width="1.6" />
    <path d="M 135 815 L 585 815 L 585 850 L 135 850 Z" fill="${PALETTE.ivory}" stroke="${PALETTE.nero}" stroke-width="1.6" />
    <!-- Vertical Craftsmanship Pillar -->
    <rect x="200" y="185" width="110" height="630" fill="${PALETTE.ivory}" stroke="${PALETTE.nero}" stroke-width="1.6" />
    <rect x="410" y="245" width="110" height="570" fill="${PALETTE.ivory}" stroke="${PALETTE.nero}" stroke-width="1.6" />
    ${contourHatchingLines(125, 865, 165, 995, 14, rng, 8, 0.35)}
    ${contourHatchingLines(510, 865, 550, 995, 14, rng, -8, 0.35)}
    ${oliveSpray}
    <!-- 8 Engraved Geometric Coins (Exact symbolic object count = 8) -->
    ${coins}
    <!-- Artisan Chisel & Compass on Workbench (craft symbol without human figure) -->
    <line x1="280" y1="833" x2="440" y2="833" stroke="${PALETTE.bordeaux}" stroke-width="3" />
    <path d="M 355 865 L 330 935 M 355 865 L 380 935" stroke="${PALETTE.nero}" stroke-width="2" />
  </svg>`;
}
