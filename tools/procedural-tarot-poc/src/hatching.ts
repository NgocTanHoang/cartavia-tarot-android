import { SeededRng } from './prng.js';

export const PALETTE = {
  ivory: '#F5F0E6',
  pergamena: '#E9DFC9',
  nero: '#252522',
  bordeaux: '#702F3B',
  olive: '#747B65',
  gold: '#B18A4A',
};

export function variableStrokePath(
  d: string,
  width = 1.8,
  color = PALETTE.nero,
  fill = 'none',
  opacity = 1
): string {
  return `<path d="${d}" stroke="${color}" stroke-width="${width}" stroke-linecap="round" stroke-linejoin="round" fill="${fill}" opacity="${opacity}" />`;
}

export function contourHatchingLines(
  x1: number,
  y1: number,
  x2: number,
  y2: number,
  count: number,
  rng: SeededRng,
  curveBias = 8,
  opacity = 0.45
): string {
  const parts: string[] = [];
  for (let i = 0; i < count; i++) {
    const t = i / Math.max(1, count - 1);
    const sx = x1 + (x2 - x1) * t + rng.range(-1.2, 1.2);
    const sy = y1 + (y2 - y1) * t + rng.range(-1.2, 1.2);
    const ex = sx + rng.range(18, 36);
    const ey = sy + rng.range(6, 16);
    const cx = (sx + ex) / 2 + curveBias;
    const cy = (sy + ey) / 2 - curveBias * 0.4;
    const w = rng.range(0.65, 1.15).toFixed(2);
    parts.push(
      `<path d="M ${sx.toFixed(1)} ${sy.toFixed(1)} Q ${cx.toFixed(1)} ${cy.toFixed(1)} ${ex.toFixed(1)} ${ey.toFixed(1)}" stroke="${PALETTE.nero}" stroke-width="${w}" fill="none" opacity="${opacity}" />`
    );
  }
  return parts.join('\n');
}

export function botanicalLeaf(
  cx: number,
  cy: number,
  angleDeg: number,
  scale: number,
  rng: SeededRng
): string {
  const len = 34 * scale;
  const wid = 11 * scale;
  const jitter = rng.range(-1.5, 1.5);
  return `
  <g transform="translate(${cx.toFixed(1)}, ${cy.toFixed(1)}) rotate(${(angleDeg + jitter).toFixed(1)})">
    <path d="M 0 0 C ${(len * 0.35).toFixed(1)} ${(-wid).toFixed(1)}, ${(len * 0.75).toFixed(1)} ${(-wid * 0.7).toFixed(1)}, ${len.toFixed(1)} 0 C ${(len * 0.75).toFixed(1)} ${(wid * 0.7).toFixed(1)}, ${(len * 0.35).toFixed(1)} ${wid.toFixed(1)}, 0 0 Z"
      fill="${PALETTE.olive}" fill-opacity="0.65" stroke="${PALETTE.nero}" stroke-width="1.4" />
    <path d="M 2 0 Q ${(len * 0.5).toFixed(1)} -1.2 ${(len * 0.92).toFixed(1)} 0" stroke="${PALETTE.nero}" stroke-width="0.9" fill="none" />
  </g>`;
}
