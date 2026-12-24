import { SeededRng } from '../prng.js';
import { PALETTE, contourHatchingLines } from '../hatching.js';

function drawFlorentineSword(cx: number, cy: number, angleDeg: number, scale = 1): string {
  return `
  <g transform="translate(${cx}, ${cy}) rotate(${angleDeg}) scale(${scale})">
    <!-- Blade -->
    <path d="M 0 -240 L 10 -215 L 8 90 L -8 90 L -10 -215 Z" fill="${PALETTE.ivory}" stroke="${PALETTE.nero}" stroke-width="2" />
    <line x1="0" y1="-235" x2="0" y2="88" stroke="${PALETTE.nero}" stroke-width="1.2" />
    <!-- Crossguard -->
    <path d="M -46 90 C -30 102, 30 102, 46 90 C 32 94, -32 94, -46 90 Z" fill="${PALETTE.gold}" fill-opacity="0.75" stroke="${PALETTE.nero}" stroke-width="1.8" />
    <!-- Grip & Pommel -->
    <rect x="-6" y="96" width="12" height="54" rx="3" fill="${PALETTE.bordeaux}" stroke="${PALETTE.nero}" stroke-width="1.7" />
    <circle cx="0" cy="160" r="11" fill="${PALETTE.pergamena}" stroke="${PALETTE.nero}" stroke-width="1.8" />
  </g>`;
}

export function renderSwords03Svg(seed = 303): string {
  const rng = new SeededRng(seed);
  const windArcs: string[] = [];
  for (let i = 0; i < 8; i++) {
    const y = 260 + i * 75;
    windArcs.push(
      `<path d="M 110 ${y} Q 360 ${(y - 45 + rng.range(-12, 12)).toFixed(1)} 610 ${y}" stroke="${PALETTE.nero}" stroke-width="1.1" fill="none" opacity="0.32" />`
    );
  }

  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 1200" width="720" height="1200">
    <!-- Elevated Marble Loggia Horizon -->
    <path d="M 95 860 L 625 860 L 625 1030 L 95 1030 Z" fill="${PALETTE.pergamena}" stroke="${PALETTE.nero}" stroke-width="1.5" />
    <path d="M 140 860 L 140 620 A 220 180 0 0 1 580 620 L 580 860" fill="none" stroke="${PALETTE.nero}" stroke-width="1.4" opacity="0.45" />
    ${windArcs.join('\n')}
    <!-- Curved Geometric Vessel / Shield Emblem -->
    <path d="M 360 360 C 485 360, 520 510, 360 695 C 200 510, 235 360, 360 360 Z"
      fill="${PALETTE.bordeaux}" fill-opacity="0.18" stroke="${PALETTE.nero}" stroke-width="2" />
    <path d="M 360 390 C 455 390, 482 510, 360 660 C 238 510, 265 390, 360 390 Z"
      fill="none" stroke="${PALETTE.gold}" stroke-width="1.3" opacity="0.85" />
    ${contourHatchingLines(270, 470, 315, 600, 10, rng, 6, 0.35)}
    <!-- 3 Engraved Florentine Rapiers (Exact symbolic object count = 3) -->
    ${drawFlorentineSword(255, 530, -24, 0.92)}
    ${drawFlorentineSword(465, 530, 24, 0.92)}
    ${drawFlorentineSword(360, 505, 0, 1.0)}
  </svg>`;
}
