export function buildHtmlWrapper(title: string, svgMarkup: string, seed: number): string {
  return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<title>${title}</title>
<style>
  html, body { margin: 0; padding: 0; width: 720px; height: 1200px; overflow: hidden; background: #F5F0E6; }
  .stage { position: relative; width: 720px; height: 1200px; }
  canvas { position: absolute; inset: 0; width: 720px; height: 1200px; }
  svg { position: absolute; inset: 0; width: 720px; height: 1200px; }
</style>
</head>
<body>
<div class="stage">
  <canvas id="parchment" width="720" height="1200"></canvas>
  ${svgMarkup}
</div>
<script>
(function() {
  const c = document.getElementById('parchment');
  const ctx = c.getContext('2d');
  const grad = ctx.createRadialGradient(360, 560, 80, 360, 600, 740);
  grad.addColorStop(0, '#F5F0E6');
  grad.addColorStop(1, '#E9DFC9');
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, 720, 1200);
  let s = ${seed >>> 0};
  function rand() { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; }
  for (let i = 0; i < 6500; i++) {
    const x = rand() * 720;
    const y = rand() * 1200;
    const alpha = 0.018 + rand() * 0.03;
    ctx.fillStyle = rand() > 0.5 ? 'rgba(37,37,34,' + alpha + ')' : 'rgba(177,138,74,' + (alpha * 0.8) + ')';
    ctx.fillRect(x, y, 1 + rand() * 1.8, 1 + rand() * 1.8);
  }
})();
</script>
</body>
</html>`;
}
