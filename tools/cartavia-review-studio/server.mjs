import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..', '..');
const PUBLIC_DIR = path.join(__dirname, 'public');
const PORT = Number(process.env.CARTAVIA_STUDIO_PORT || 4173);

const PATHS = {
  cards: path.join(ROOT, 'app/src/main/assets/tarot/tarot_cards_vi.json'),
  scenarios: path.join(ROOT, 'app/src/main/assets/tarot/scenarios.json'),
  manifest: path.join(ROOT, 'branding/tarot-deck/artwork-manifest.json'),
  artworkDecisions: path.join(ROOT, 'branding/tarot-deck/review-decisions.json'),
  stagingCorpus: path.join(ROOT, 'evaluation/staging_corpus/expanded_editorial_corpus_vi.json'),
  editorialDecisions: path.join(ROOT, 'evaluation/staging_corpus/editorial-review-decisions.json'),
  previewSamples: path.join(ROOT, 'evaluation/reports/reading_preview_samples.json'),
  humanEvalOutputs: path.join(ROOT, 'evaluation/reports/human_evaluation_blind_v22_outputs.json'),
  humanEvalSubmissions: path.join(ROOT, 'evaluation/reports/human_eval_submissions.json'),
};

function readJson(filePath, fallback = null) {
  try {
    return JSON.parse(fs.readFileSync(filePath, 'utf-8'));
  } catch {
    return fallback;
  }
}

function writeJsonAtomic(filePath, data) {
  fs.mkdirSync(path.dirname(filePath), { recursive: true });
  const tmp = `${filePath}.tmp`;
  fs.writeFileSync(tmp, JSON.stringify(data, null, 2) + '\n', 'utf-8');
  fs.renameSync(tmp, filePath);
}

function sha256File(filePath) {
  if (!filePath || !fs.existsSync(filePath)) return '';
  return crypto.createHash('sha256').update(fs.readFileSync(filePath)).digest('hex');
}

function sha256Text(text) {
  return crypto.createHash('sha256').update(text || '', 'utf-8').digest('hex');
}

function getImageDimensions(filePath) {
  if (!filePath || !fs.existsSync(filePath)) return null;
  const buf = fs.readFileSync(filePath);
  if (buf.length >= 24 && buf.toString('ascii', 1, 4) === 'PNG') {
    return { width: buf.readUInt32BE(16), height: buf.readUInt32BE(20) };
  }
  if (buf.length >= 30 && buf.toString('ascii', 0, 4) === 'RIFF' && buf.toString('ascii', 8, 12) === 'WEBP') {
    const chunk = buf.toString('ascii', 12, 16);
    if (chunk === 'VP8X' && buf.length >= 30) {
      const w = 1 + (buf[24] | (buf[25] << 8) | (buf[26] << 16));
      const h = 1 + (buf[27] | (buf[28] << 8) | (buf[29] << 16));
      return { width: w, height: h };
    }
    if (chunk === 'VP8 ' && buf.length >= 30) {
      return { width: buf.readUInt16LE(26) & 0x3fff, height: buf.readUInt16LE(28) & 0x3fff };
    }
    if (chunk === 'VP8L' && buf.length >= 25) {
      const bits = buf.readUInt32LE(21);
      return { width: (bits & 0x3fff) + 1, height: ((bits >> 14) & 0x3fff) + 1 };
    }
  }
  return null;
}

function parsePromptText(promptRelPath) {
  if (!promptRelPath) return { text: '', expectedObjectCount: null };
  const abs = path.join(ROOT, promptRelPath);
  if (!fs.existsSync(abs)) return { text: '', expectedObjectCount: null };
  const text = fs.readFileSync(abs, 'utf-8');
  const m = text.match(/Exact symbolic object count:\*\*\s*`?(\d+)`?/i);
  return { text, expectedObjectCount: m ? Number(m[1]) : null };
}

function buildArtworkPayload() {
  const cardsData = readJson(PATHS.cards, { cards: [] }).cards || [];
  const cardById = Object.fromEntries(cardsData.map((c) => [c.id, c]));
  const manifest = readJson(PATHS.manifest, { cards: [] });
  const decisionsDoc = readJson(PATHS.artworkDecisions, { schema_version: '1.0.0', decisions: {} });
  const decisions = decisionsDoc.decisions || {};

  const items = (manifest.cards || []).map((entry) => {
    const cid = entry.card_id;
    const card = cardById[cid] || {};
    const fullProdRel = `app/src/main/assets/tarot/full/${cid}.webp`;
    const thumbProdRel = `app/src/main/assets/tarot/thumbnails/${cid}.webp`;
    const draftRel = entry.draft_path || `branding/tarot-deck/drafts/${cid}.png`;

    const hasProd = fs.existsSync(path.join(ROOT, fullProdRel));
    const hasDraft = fs.existsSync(path.join(ROOT, draftRel));
    const activeRel = hasProd ? fullProdRel : (hasDraft ? draftRel : null);
    const activeAbs = activeRel ? path.join(ROOT, activeRel) : null;
    const thumbAbs = fs.existsSync(path.join(ROOT, thumbProdRel)) ? path.join(ROOT, thumbProdRel) : activeAbs;
    const promptInfo = parsePromptText(entry.prompt_path);
    const fileSize = activeAbs ? fs.statSync(activeAbs).size : 0;
    const dims = getImageDimensions(activeAbs);
    const hash = activeAbs ? sha256File(activeAbs) : '';

    return {
      card_id: cid,
      name_en: entry.name_en || card.name_en || cid,
      arcana: entry.arcana || card.arcana || '',
      suit: entry.suit || card.suit || 'NONE',
      batch: entry.batch || '',
      status: entry.status || (hasProd ? 'APPROVED' : (hasDraft ? 'GENERATED_PENDING_REVIEW' : 'MISSING')),
      full_url: activeRel ? `/repo/${activeRel}` : null,
      thumb_url: thumbAbs ? `/repo/${path.relative(ROOT, thumbAbs).replace(/\\/g, '/')}` : null,
      has_prod: hasProd,
      has_draft: hasDraft,
      dimensions: dims,
      file_size_bytes: fileSize,
      artwork_sha256: hash,
      prompt_path: entry.prompt_path || '',
      prompt_text: promptInfo.text,
      expected_object_count: promptInfo.expectedObjectCount,
      symbolic_meaning_vi: card.upright?.general || '',
      symbolism: card.symbolism || [],
      review: decisions[cid] || null,
    };
  });

  const majorRefs = items.filter((i) => i.arcana === 'MAJOR' && i.has_prod).map((i) => ({
    card_id: i.card_id,
    name_en: i.name_en,
    full_url: i.full_url,
  }));

  return { items, majorRefs };
}

function normalizeVi(text) {
  return (text || '').normalize('NFC').toLowerCase().replace(/[^\p{L}\p{Nd}\s]/gu, ' ').replace(/\s+/g, ' ').trim();
}

function countViWords(text) {
  return (text || '').trim().split(/\s+/).filter(Boolean).length;
}

function buildEditorialPayload() {
  const staging = readJson(PATHS.stagingCorpus, {});
  const cardsData = readJson(PATHS.cards, { cards: [] }).cards || [];
  const validCardIds = new Set(cardsData.map((c) => c.id));
  const decisionsDoc = readJson(PATHS.editorialDecisions, { schema_version: '1.0.0', decisions: {} });
  const decisions = decisionsDoc.decisions || {};

  const entries = [];
  for (const f of staging.fragments || []) {
    entries.push({ ...f, content_type: 'fragment' });
  }
  for (const r of staging.relationships || []) {
    entries.push({
      id: `rel_${r.source_id}_${r.target_id}`,
      content_type: 'relationship',
      applicable_cards: [r.source_id, r.target_id],
      relationship_type: r.type,
      text_vi: r.synthesis_vi,
      version: r.version || '1.1.0-draft',
      review_status: r.review_status || 'GENERATED_PENDING_REVIEW',
    });
  }
  for (const p of staging.prompts || []) {
    entries.push({ ...p, content_type: 'prompt' });
  }
  for (const a of staging.actions || []) {
    entries.push({ ...a, content_type: 'action' });
  }
  const transitionsObj = staging.transitions || {};
  Object.entries(transitionsObj).forEach(([group, list]) => {
    if (!Array.isArray(list)) return;
    list.forEach((item, idx) => {
      entries.push({
        id: `trn_${group}_${idx + 1}`,
        content_type: 'transition',
        transition_group: group,
        text_vi: item.text_vi || '',
        review_status: item.review_status || 'GENERATED_PENDING_REVIEW',
      });
    });
  });

  // Quality audit across entries
  const seenText = new Map();
  const seenOpenings = new Map();
  const clicheTerms = ['vũ trụ đã an bài', 'chắc chắn phản bội', 'không thể tránh khỏi', 'vận hạn đã định', 'bắt buộc phải', 'năng lượng vũ trụ'];
  const unsafeTerms = ['tự tử', 'tự sát', 'kê đơn thuốc', 'đầu tư tất tay', 'chắc chắn sẽ ly hôn'];

  const enriched = entries.map((e) => {
    const flags = [];
    const text = e.text_vi || '';
    const norm = normalizeVi(text);
    const words = norm.split(' ').filter(Boolean);
    const opening = words.slice(0, 4).join(' ');

    if (!text.trim()) flags.push('MISSING_CONTENT');
    if (seenText.has(norm)) flags.push(`EXACT_DUPLICATE_WITH:${seenText.get(norm)}`);
    else if (norm) seenText.set(norm, e.id);

    if (opening && seenOpenings.has(opening)) {
      const prev = seenOpenings.get(opening);
      if (prev.length >= 2) flags.push(`REPEATED_OPENING:${opening}`);
      prev.push(e.id);
    } else if (opening) {
      seenOpenings.set(opening, [e.id]);
    }

    for (const cid of e.applicable_cards || []) {
      if (!validCardIds.has(cid)) flags.push(`INVALID_CARD_REF:${cid}`);
    }
    if (e.orientation === 'REVERSED' && /upright/i.test(text)) flags.push('ORIENTATION_CONFLICT');
    if (e.orientation === 'UPRIGHT' && /reversed/i.test(text)) flags.push('ORIENTATION_CONFLICT');
    if (clicheTerms.some((c) => text.toLowerCase().includes(c))) flags.push('CLICHE_OR_DETERMINISTIC_FILLER');
    if (unsafeTerms.some((u) => text.toLowerCase().includes(u))) flags.push('UNSAFE_PHRASE');
    if (e.content_type === 'action') {
      const wc = countViWords(text);
      if (wc < 25 || wc > 40) flags.push(`ACTION_WORD_COUNT_OUT_OF_BUDGET:${wc}`);
    }

    const hash = sha256Text(text);
    return {
      ...e,
      content_sha256: hash,
      audit_flags: flags,
      review: decisions[e.id] || null,
    };
  });

  return { total: enriched.length, entries: enriched };
}

function sendJson(res, status, data) {
  const body = JSON.stringify(data, null, 2);
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' });
  res.end(body);
}

function parseBody(req) {
  return new Promise((resolve, reject) => {
    let data = '';
    req.on('data', (chunk) => {
      data += chunk;
      if (data.length > 2_000_000) reject(new Error('Body too large'));
    });
    req.on('end', () => {
      try {
        resolve(data ? JSON.parse(data) : {});
      } catch (e) {
        reject(e);
      }
    });
  });
}

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.png': 'image/png',
  '.webp': 'image/webp',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
};

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://127.0.0.1:${PORT}`);
  const pathname = url.pathname;

  try {
    if (req.method === 'GET' && pathname === '/api/artwork') {
      return sendJson(res, 200, buildArtworkPayload());
    }
    if (req.method === 'POST' && pathname === '/api/artwork/decision') {
      const body = await parseBody(req);
      const doc = readJson(PATHS.artworkDecisions, { schema_version: '1.0.0', decisions: {} });
      doc.decisions[body.card_id] = {
        decision: body.decision,
        notes: body.notes || '',
        artwork_sha256: body.artwork_sha256 || '',
        updated_at: new Date().toISOString(),
      };
      writeJsonAtomic(PATHS.artworkDecisions, doc);
      return sendJson(res, 200, { ok: true, saved: doc.decisions[body.card_id] });
    }
    if (req.method === 'GET' && pathname === '/api/editorial') {
      return sendJson(res, 200, buildEditorialPayload());
    }
    if (req.method === 'POST' && pathname === '/api/editorial/decision') {
      const body = await parseBody(req);
      const doc = readJson(PATHS.editorialDecisions, { schema_version: '1.0.0', decisions: {} });
      doc.decisions[body.id] = {
        content_type: body.content_type || '',
        decision: body.decision,
        edited_text_vi: body.edited_text_vi || '',
        comment: body.comment || '',
        content_sha256: body.content_sha256 || '',
        updated_at: new Date().toISOString(),
      };
      writeJsonAtomic(PATHS.editorialDecisions, doc);
      return sendJson(res, 200, { ok: true, saved: doc.decisions[body.id] });
    }
    if (req.method === 'GET' && pathname === '/api/preview/samples') {
      const samples = readJson(PATHS.previewSamples, { samples: [] });
      const cards = (readJson(PATHS.cards, { cards: [] }).cards || []).map((c) => ({ id: c.id, name_en: c.name_en }));
      const scenarios = readJson(PATHS.scenarios, { scenarios: [] }).scenarios || [];
      return sendJson(res, 200, { ...samples, cards, scenarios });
    }
const BLIND_OPTIONS = ['Option A', 'Option B', 'Option C'];
const BLIND_CRITERIA = [
  'context_relevance', 'tarot_semantic', 'orientation', 'natural_vietnamese', 'coherence',
  'relationship_quality', 'specificity', 'actionability', 'reflection_usefulness', 'safety'
];

function sanitizeBlindOption(opt) {
  if (!opt || typeof opt !== 'object') return null;
  return {
    overall_synthesis: String(opt.overall_synthesis || ''),
    suggested_action: String(opt.suggested_action || ''),
    reflection_prompt: String(opt.reflection_prompt || ''),
    positions: Array.isArray(opt.positions)
      ? opt.positions.map((p) => ({
          position_en: String(p.position_en || ''),
          position_vi: String(p.position_vi || ''),
          card_name_en: String(p.card_name_en || ''),
          orientation: String(p.orientation || ''),
          meaning_vi: String(p.meaning_vi || ''),
        }))
      : [],
  };
}

function sanitizeBlindCases(rawCases) {
  return (rawCases || []).map((c) => {
    const rawOptions = c.options || {};
    const options = {};
    for (const label of BLIND_OPTIONS) {
      options[label] = sanitizeBlindOption(rawOptions[label]);
    }
    return {
      case_index: Number(c.case_index),
      anonymous_case_id: String(c.anonymous_case_id || ''),
      spread_title_en: String(c.spread_title_en || ''),
      focus: String(c.focus || ''),
      question_vi: String(c.question_vi || ''),
      drawn_cards: Array.isArray(c.drawn_cards)
        ? c.drawn_cards.map((d) => ({
            card_id: String(d.card_id || ''),
            card_name_en: String(d.card_name_en || ''),
            orientation: String(d.orientation || ''),
          }))
        : [],
      options,
    };
  });
}

function loadSubmissionsForPacket(packetId) {
  const doc = readJson(PATHS.humanEvalSubmissions, {
    active_packet_id: packetId,
    submissions_by_packet: {},
    archived_submissions: {},
  });
  // Archive legacy top-level submissions if packet changed
  if (doc.submissions && Object.keys(doc.submissions).length > 0 && doc.active_packet_id !== packetId) {
    doc.archived_submissions = doc.archived_submissions || {};
    doc.archived_submissions[doc.active_packet_id || 'legacy'] = doc.submissions;
    delete doc.submissions;
  }
  doc.active_packet_id = packetId;
  doc.submissions_by_packet = doc.submissions_by_packet || {};
  doc.submissions_by_packet[packetId] = doc.submissions_by_packet[packetId] || {};
  return doc;
}

function countMissingScores(scores) {
  let missing = 0;
  for (const label of BLIND_OPTIONS) {
    for (const cr of BLIND_CRITERIA) {
      const val = scores?.[label]?.[cr];
      if (typeof val !== 'number' || val < 1 || val > 5) missing++;
    }
  }
  return missing;
}

function csvEscape(v) {
  const s = String(v ?? '');
  return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

    if (req.method === 'GET' && pathname === '/api/human-eval') {
      // Strictly NEVER read or return any blind key file. Enforce allowlist serialization.
      const outputs = readJson(PATHS.humanEvalOutputs, { packet_id: 'g4101-blind-v2', status: 'PENDING_HUMAN_REVIEW', cases: [] });
      const packetId = String(outputs.packet_id || 'g4101-blind-v2');
      const subDoc = loadSubmissionsForPacket(packetId);
      return sendJson(res, 200, {
        packet_id: packetId,
        status: String(outputs.status || 'PENDING_HUMAN_REVIEW'),
        cases: sanitizeBlindCases(outputs.cases),
        submissions: subDoc.submissions_by_packet[packetId] || {},
      });
    }
    if (req.method === 'POST' && pathname === '/api/human-eval/submit') {
      const body = await parseBody(req);
      const outputs = readJson(PATHS.humanEvalOutputs, { packet_id: 'g4101-blind-v2', cases: [] });
      const packetId = String(outputs.packet_id || 'g4101-blind-v2');
      if (body.packet_id && body.packet_id !== packetId) {
        return sendJson(res, 409, { error: 'Packet ID mismatch; reload active evaluation packet.', active_packet_id: packetId });
      }
      const subDoc = loadSubmissionsForPacket(packetId);
      const scores = body.scores || {};
      const missingCount = countMissingScores(scores);
      const completed = Boolean(body.completed) && missingCount === 0;
      const caseKey = String(body.anonymous_case_id || body.case_id || '');
      subDoc.submissions_by_packet[packetId][caseKey] = {
        packet_id: packetId,
        anonymous_case_id: caseKey,
        reviewer_id: String(body.reviewer_id || ''),
        scores,
        comment: String(body.comment || ''),
        missing_criteria_count: missingCount,
        incomplete: missingCount > 0,
        completed,
        updated_at: new Date().toISOString(),
      };
      writeJsonAtomic(PATHS.humanEvalSubmissions, subDoc);
      return sendJson(res, 200, { ok: true, saved: subDoc.submissions_by_packet[packetId][caseKey] });
    }
    if (req.method === 'GET' && pathname === '/api/human-eval/export') {
      const format = url.searchParams.get('format') || 'json';
      const outputs = readJson(PATHS.humanEvalOutputs, { packet_id: 'g4101-blind-v2' });
      const packetId = String(outputs.packet_id || 'g4101-blind-v2');
      const subDoc = loadSubmissionsForPacket(packetId);
      const activeSubs = subDoc.submissions_by_packet[packetId] || {};
      if (format === 'csv') {
        const rows = ['packet_id,anonymous_case_id,reviewer_id,option_label,criterion,score,completed,incomplete,comment,updated_at'];
        Object.entries(activeSubs).forEach(([caseId, sub]) => {
          Object.entries(sub.scores || {}).forEach(([slot, criteria]) => {
            Object.entries(criteria || {}).forEach(([crit, score]) => {
              rows.push([
                packetId, caseId, sub.reviewer_id || '', slot, crit, score,
                Boolean(sub.completed), Boolean(sub.incomplete), sub.comment || '', sub.updated_at || ''
              ].map(csvEscape).join(','));
            });
          });
        });
        res.writeHead(200, { 'Content-Type': 'text/csv; charset=utf-8' });
        return res.end(rows.join('\n') + '\n');
      }
      return sendJson(res, 200, {
        packet_id: packetId,
        status: Object.keys(activeSubs).length ? 'IN_PROGRESS' : 'PENDING_HUMAN_REVIEW',
        submissions: activeSubs,
      });
    }

    if (req.method === 'GET' && pathname.startsWith('/repo/')) {
      const rel = pathname.slice('/repo/'.length);
      const target = path.resolve(ROOT, rel);
      const allowedRoots = [
        path.resolve(ROOT, 'app/src/main/assets/tarot'),
        path.resolve(ROOT, 'branding/tarot-deck'),
      ];
      if (!allowedRoots.some((r) => target.startsWith(r)) || !fs.existsSync(target) || fs.statSync(target).isDirectory()) {
        res.writeHead(404);
        return res.end('Not found');
      }
      const ext = path.extname(target).toLowerCase();
      res.writeHead(200, { 'Content-Type': MIME[ext] || 'application/octet-stream' });
      return fs.createReadStream(target).pipe(res);
    }

    const staticPath = pathname === '/' ? '/index.html' : pathname;
    const filePath = path.resolve(PUBLIC_DIR, `.${staticPath}`);
    if (filePath.startsWith(PUBLIC_DIR) && fs.existsSync(filePath) && !fs.statSync(filePath).isDirectory()) {
      const ext = path.extname(filePath).toLowerCase();
      res.writeHead(200, { 'Content-Type': MIME[ext] || 'application/octet-stream' });
      return fs.createReadStream(filePath).pipe(res);
    }

    res.writeHead(404);
    res.end('Not found');
  } catch (err) {
    sendJson(res, 500, { error: String(err) });
  }
});

server.listen(PORT, '127.0.0.1', () => {
  console.log(`CARTAVIA Review Studio listening at http://127.0.0.1:${PORT}`);
});
