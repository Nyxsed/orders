// Rasterizes Corvus Belli sectorial/faction logos into Android drawables.
// Requires: npm install @resvg/resvg-js, then NODE_PATH=<node_modules> node tools/generate_sectorial_icons.cjs
const { Resvg } = require('@resvg/resvg-js');
const fs = require('fs');
const path = require('path');

const headers = {
  Origin: 'https://infinityuniverse.com',
  Referer: 'https://infinityuniverse.com/'
};

(async () => {
  const metaResp = await fetch('https://api.corvusbelli.com/army/infinity/en/metadata', { headers });
  const meta = await metaResp.json();
  const outDir = path.resolve(__dirname, '..', 'app', 'src', 'main', 'res', 'drawable-nodpi');
  fs.mkdirSync(outDir, { recursive: true });

  let ok = 0;
  const failed = [];
  for (const faction of meta.factions || []) {
    try {
      const resp = await fetch(faction.logo);
      if (!resp.ok) {
        failed.push(`${faction.id}: HTTP ${resp.status}`);
        continue;
      }
      const svg = await resp.text();
      const resvg = new Resvg(svg, {
        fitTo: { mode: 'width', value: 96 },
        background: 'rgba(0,0,0,0)'
      });
      const png = resvg.render().asPng();
      fs.writeFileSync(path.join(outDir, `sectorial_${faction.id}.png`), png);
      ok++;
    } catch (e) {
      failed.push(`${faction.id}: ${e.message}`);
    }
  }
  console.log(`Generated ${ok} sectorial icons`);
  if (failed.length) console.log(`Skipped: ${failed.join('; ')}`);
})();
