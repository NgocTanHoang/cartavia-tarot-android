import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { spawn } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..', '..');
const PORT = 4179;
const BASE = `http://127.0.0.1:${PORT}`;
const SUBMISSIONS_FILE = path.join(ROOT, 'evaluation/reports/human_eval_submissions.json');

const FORBIDDEN_KEYS = new Set([
  'interpreter_version', 'knowledge_base_version', 'engine_source_label',
  'engine_id', 'engine_name', 'variant', 'fallback', 'provider', 'source_badge'
]);
const FORBIDDEN_SUBSTRINGS = [
  'rule-based', 'enhanced-offline', 'rulebasedtarotinterpreter',
  'enhancedtarotinterpreter', '2.2.0-staging-preview', 'variant_rule_based',
  'variant_enhanced_v22'
];

function scanRecursive(node, curPath = '$') {
  if (Array.isArray(node)) {
    node.forEach((item, idx) => scanRecursive(item, `${curPath}[${idx}]`));
    return;
  }
  if (node && typeof node === 'object') {
    for (const [k, v] of Object.entries(node)) {
      assert.ok(!FORBIDDEN_KEYS.has(k.toLowerCase()), `Forbidden key "${k}" at ${curPath}`);
      scanRecursive(v, `${curPath}.${k}`);
    }
    return;
  }
  if (typeof node === 'string') {
    const lower = node.toLowerCase();
    for (const sub of FORBIDDEN_SUBSTRINGS) {
      assert.ok(!lower.includes(sub), `Forbidden substring "${sub}" at ${curPath}`);
    }
  }
}

async function main() {
  const hadSub = fs.existsSync(SUBMISSIONS_FILE);
  const prevSub = hadSub ? fs.readFileSync(SUBMISSIONS_FILE, 'utf-8') : null;

  const proc = spawn('node', [path.join(__dirname, 'server.mjs')], {
    env: { ...process.env, CARTAVIA_STUDIO_PORT: String(PORT) },
    stdio: ['ignore', 'pipe', 'pipe'],
  });

  try {
    await new Promise((r) => setTimeout(r, 1200));

    const art = await (await fetch(`${BASE}/api/artwork`)).json();
    assert.equal(art.items.length, 78);

    const ed = await (await fetch(`${BASE}/api/editorial`)).json();
    assert.equal(ed.total, 343);

    const prev = await (await fetch(`${BASE}/api/preview/samples`)).json();
    assert.equal(prev.samples.length, 4);
    assert.ok(prev.staging_category_support?.transitions);

    // 1. Blind Human Eval leakage check
    const he = await (await fetch(`${BASE}/api/human-eval`)).json();
    assert.equal(he.cases.length, 36);
    assert.ok(he.packet_id);
    scanRecursive(he);

    // 2. Private key must NEVER be reachable via static /repo/ route
    const keyRes = await fetch(`${BASE}/repo/evaluation/private/blind_eval_key_g4101.json`);
    assert.equal(keyRes.status, 404);

    // 3. Incomplete submission rejected for completed=true; partial save succeeds
    const partialRes = await fetch(`${BASE}/api/human-eval/submit`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        packet_id: he.packet_id,
        anonymous_case_id: 'CASE_01',
        reviewer_id: '',
        scores: { 'Option A': { context_relevance: 4 } },
        comment: 'test partial',
        completed: true,
      }),
    });
    const partialJson = await partialRes.json();
    assert.equal(partialJson.ok, true);
    assert.equal(partialJson.saved.incomplete, true);
    assert.equal(partialJson.saved.completed, false);

    // 4. Packet mismatch returns 409 Conflict
    const mismatchRes = await fetch(`${BASE}/api/human-eval/submit`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ packet_id: 'old-invalid-packet', anonymous_case_id: 'CASE_01', scores: {} }),
    });
    assert.equal(mismatchRes.status, 409);

    // 5. Export JSON & CSV leakage check
    const expJson = await (await fetch(`${BASE}/api/human-eval/export?format=json`)).json();
    scanRecursive(expJson);
    const expCsv = await (await fetch(`${BASE}/api/human-eval/export?format=csv`)).text();
    for (const sub of FORBIDDEN_SUBSTRINGS) {
      assert.ok(!expCsv.toLowerCase().includes(sub), `CSV leaked "${sub}"`);
    }

    console.log('Review Studio Integrity Test PASSED:', {
      artwork: art.items.length,
      editorial: ed.total,
      blind_cases: he.cases.length,
      packet_id: he.packet_id,
      leakage_hits: 0,
    });
  } finally {
    proc.kill();
    if (hadSub && prevSub !== null) fs.writeFileSync(SUBMISSIONS_FILE, prevSub, 'utf-8');
    else if (!hadSub && fs.existsSync(SUBMISSIONS_FILE)) fs.unlinkSync(SUBMISSIONS_FILE);
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
