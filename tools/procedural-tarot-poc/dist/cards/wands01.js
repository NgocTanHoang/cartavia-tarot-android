import { SeededRng } from '../prng.js';
import { PALETTE, botanicalLeaf, contourHatchingLines, variableStrokePath } from '../hatching.js';
export function renderWands01Svg(seed = 101) {
    const rng = new SeededRng(seed);
    const grainLines = [];
    for (let i = 0; i < 14; i++) {
        const gx = 342 + i * 2.6 + rng.range(-0.6, 0.6);
        const midX = gx + rng.range(-4, 4);
        grainLines.push(`<path d="M ${gx.toFixed(1)} 230 Q ${midX.toFixed(1)} 560 ${(gx - 2).toFixed(1)} 900" stroke="${PALETTE.nero}" stroke-width="${rng.range(0.7, 1.3).toFixed(2)}" fill="none" opacity="0.55" />`);
    }
    const rays = [];
    for (let a = -150; a <= -30; a += 12) {
        const rad = (a * Math.PI) / 180;
        const x1 = 360 + Math.cos(rad) * 44;
        const y1 = 210 + Math.sin(rad) * 44;
        const x2 = 360 + Math.cos(rad) * (88 + rng.range(-10, 14));
        const y2 = 210 + Math.sin(rad) * (88 + rng.range(-10, 14));
        rays.push(`<line x1="${x1.toFixed(1)}" y1="${y1.toFixed(1)}" x2="${x2.toFixed(1)}" y2="${y2.toFixed(1)}" stroke="${PALETTE.gold}" stroke-width="1.4" opacity="0.85" />`);
    }
    const leaves = [
        botanicalLeaf(344, 300, -145, 1.0, rng),
        botanicalLeaf(376, 335, -35, 1.05, rng),
        botanicalLeaf(344, 410, -142, 0.95, rng),
        botanicalLeaf(376, 460, -30, 1.0, rng),
        botanicalLeaf(344, 545, -148, 0.9, rng),
        botanicalLeaf(376, 610, -28, 0.85, rng),
        botanicalLeaf(346, 730, -145, 0.82, rng),
    ].join('\n');
    const limestoneParapet = `
    <g id="limestone-cloister" opacity="0.88">
      <path d="M 90 885 L 630 885 L 630 1050 L 90 1050 Z" fill="${PALETTE.pergamena}" stroke="${PALETTE.nero}" stroke-width="1.6" />
      <line x1="90" y1="915" x2="630" y2="915" stroke="${PALETTE.nero}" stroke-width="1.2" />
      <line x1="180" y1="885" x2="180" y2="915" stroke="${PALETTE.nero}" stroke-width="1" />
      <line x1="310" y1="885" x2="310" y2="915" stroke="${PALETTE.nero}" stroke-width="1" />
      <line x1="450" y1="885" x2="450" y2="915" stroke="${PALETTE.nero}" stroke-width="1" />
      <line x1="560" y1="885" x2="560" y2="915" stroke="${PALETTE.nero}" stroke-width="1" />
      ${contourHatchingLines(110, 930, 140, 1020, 12, rng, 10, 0.35)}
      ${contourHatchingLines(490, 930, 520, 1020, 12, rng, -8, 0.35)}
      <!-- Pedestal supporting the single olive-wood staff -->
      <path d="M 295 885 L 425 885 L 435 940 L 285 940 Z" fill="${PALETTE.ivory}" stroke="${PALETTE.nero}" stroke-width="1.8" />
      <path d="M 310 885 L 410 885 L 410 865 L 310 865 Z" fill="${PALETTE.bordeaux}" fill-opacity="0.22" stroke="${PALETTE.nero}" stroke-width="1.5" />
    </g>`;
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 720 1200" width="720" height="1200">
    <!-- Tuscan Arch Backdrop (inside safe area 82%x84%) -->
    <path d="M 130 885 L 130 520 A 230 230 0 0 1 590 520 L 590 885" fill="none" stroke="${PALETTE.nero}" stroke-width="1.5" opacity="0.45" />
    <path d="M 155 885 L 155 525 A 205 205 0 0 1 565 525 L 565 885" fill="none" stroke="${PALETTE.nero}" stroke-width="1" opacity="0.35" />
    ${limestoneParapet}
    <!-- Single Olive-Wood Staff (Exact symbolic object count = 1) -->
    <g id="ace-of-wands-staff">
      ${rays.join('\n')}
      <path d="M 342 215 C 340 400, 344 650, 340 885 L 380 885 C 376 650, 378 400, 376 215 C 366 205, 352 205, 342 215 Z"
        fill="#C9B393" stroke="${PALETTE.nero}" stroke-width="2.2" />
      ${grainLines.join('\n')}
      ${variableStrokePath('M 358 360 C 350 375, 368 395, 356 410', 1.4, PALETTE.nero)}
      ${variableStrokePath('M 362 590 C 354 605, 370 622, 360 638', 1.4, PALETTE.nero)}
      ${leaves}
    </g>
  </svg>`;
}
