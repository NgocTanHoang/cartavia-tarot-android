import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { chromium } from 'playwright-core';
import { buildHtmlWrapper } from './parchment.js';
import { renderWands01Svg } from './cards/wands01.js';
import { renderSwords03Svg } from './cards/swords03.js';
import { renderPentacles08Svg } from './cards/pentacles08.js';
const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..', '..', '..');
const OUT_DIR = path.join(ROOT, 'branding/tarot-deck/procedural-poc');
function findLocalBrowser() {
    const candidates = [
        'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
        'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    ];
    const found = candidates.find((p) => fs.existsSync(p));
    if (!found)
        throw new Error('No local Chrome or Edge binary found for headless rendering.');
    return found;
}
async function main() {
    fs.mkdirSync(OUT_DIR, { recursive: true });
    const cards = [
        { id: 'wands_01', title: 'Ace of Wands (Procedural PoC)', svg: renderWands01Svg(101), seed: 101 },
        { id: 'swords_03', title: 'Three of Swords (Procedural PoC)', svg: renderSwords03Svg(303), seed: 303 },
        { id: 'pentacles_08', title: 'Eight of Pentacles (Procedural PoC)', svg: renderPentacles08Svg(808), seed: 808 },
    ];
    const browser = await chromium.launch({
        executablePath: findLocalBrowser(),
        headless: true,
    });
    try {
        const page = await browser.newPage({ viewport: { width: 720, height: 1200 }, deviceScaleFactor: 1 });
        for (const c of cards) {
            const svgPath = path.join(OUT_DIR, `${c.id}.svg`);
            const htmlPath = path.join(OUT_DIR, `${c.id}.html`);
            const pngPath = path.join(OUT_DIR, `${c.id}_hires.png`);
            fs.writeFileSync(svgPath, c.svg, 'utf-8');
            const html = buildHtmlWrapper(c.title, c.svg, c.seed);
            fs.writeFileSync(htmlPath, html, 'utf-8');
            await page.setContent(html, { waitUntil: 'load' });
            await page.screenshot({ path: pngPath, type: 'png' });
            console.log(`Rendered ${pngPath}`);
        }
    }
    finally {
        await browser.close();
    }
}
main().catch((err) => {
    console.error(err);
    process.exit(1);
});
