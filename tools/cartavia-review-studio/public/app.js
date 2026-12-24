const state = {
  artwork: { items: [], majorRefs: [], selectedId: null, bg: 'obsidian', reversed: false, sizeMode: 'full', refId: 'major_03' },
  editorial: { entries: [] },
  preview: { samples: [] },
  humanEval: { cases: [], submissions: {} },
};

document.querySelectorAll('.tab').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab').forEach((b) => b.classList.remove('active'));
    document.querySelectorAll('.panel').forEach((p) => p.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById(`tab-${btn.dataset.tab}`).classList.add('active');
  });
});

async function api(url, opts) {
  const res = await fetch(url, opts);
  return res.json();
}

function escapeHtml(s) {
  return String(s || '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// 1. ARTWORK REVIEW
async function loadArtwork() {
  const data = await api('/api/artwork');
  state.artwork.items = data.items || [];
  state.artwork.majorRefs = data.majorRefs || [];
  renderArtworkGallery();
}

function renderArtworkGallery() {
  const suit = document.getElementById('art-filter-suit').value;
  const st = document.getElementById('art-filter-status').value;
  const q = document.getElementById('art-search').value.trim().toLowerCase();

  const filtered = state.artwork.items.filter((item) => {
    if (suit === 'MAJOR' && item.arcana !== 'MAJOR') return false;
    if (['WANDS', 'CUPS', 'SWORDS', 'PENTACLES'].includes(suit) && item.suit !== suit) return false;
    const effStatus = item.review?.decision || item.status;
    if (st === 'MISSING' && (item.has_prod || item.has_draft)) return false;
    else if (st !== 'ALL' && st !== 'MISSING' && effStatus !== st && item.status !== st) return false;
    if (q && !item.card_id.toLowerCase().includes(q) && !item.name_en.toLowerCase().includes(q)) return false;
    return true;
  });

  document.getElementById('art-stats').textContent = `Showing ${filtered.length}/78`;
  const gallery = document.getElementById('art-gallery');
  gallery.innerHTML = filtered.map((item) => {
    const effStatus = item.review?.decision || item.status;
    const imgHtml = item.thumb_url
      ? `<img src="${item.thumb_url}" alt="${escapeHtml(item.name_en)}" loading="lazy" />`
      : `<div class="placeholder-art">${escapeHtml(item.name_en)}<br/>(${escapeHtml(effStatus)})</div>`;
    return `
      <div class="card-tile ${state.artwork.selectedId === item.card_id ? 'selected' : ''}" data-id="${item.card_id}">
        ${imgHtml}
        <div class="card-meta">
          <div class="id">${item.card_id} · ${effStatus}</div>
          <div>${escapeHtml(item.name_en)}</div>
        </div>
      </div>`;
  }).join('');

  gallery.querySelectorAll('.card-tile').forEach((el) => {
    el.addEventListener('click', () => {
      state.artwork.selectedId = el.dataset.id;
      renderArtworkGallery();
      renderArtworkInspector();
    });
  });
}

function renderArtworkInspector() {
  const item = state.artwork.items.find((i) => i.card_id === state.artwork.selectedId);
  const box = document.getElementById('art-inspector');
  if (!item) return;

  const ref = state.artwork.majorRefs.find((r) => r.card_id === state.artwork.refId) || state.artwork.majorRefs[0];
  const imgUrl = state.artwork.sizeMode === 'thumb' ? item.thumb_url : item.full_url;
  const dimsText = item.dimensions ? `${item.dimensions.width}x${item.dimensions.height}` : 'N/A';
  const sizeKb = item.file_size_bytes ? `${(item.file_size_bytes / 1024).toFixed(1)} KB` : '0 KB';

  box.innerHTML = `
    <h3>${escapeHtml(item.name_en)} <span class="badge">${item.card_id}</span></h3>
    <p class="subtitle">Status: <strong>${escapeHtml(item.review?.decision || item.status)}</strong> · ${dimsText} · ${sizeKb} · Objects: ${item.expected_object_count ?? 'N/A'}</p>
    <div class="btn-row">
      <button class="btn secondary" id="btn-bg-toggle">Bg: ${state.artwork.bg}</button>
      <button class="btn secondary" id="btn-ori-toggle">${state.artwork.reversed ? 'Reversed (180°)' : 'Upright (0°)'}</button>
      <button class="btn secondary" id="btn-size-toggle">View: ${state.artwork.sizeMode}</button>
      <select id="ref-select">
        ${state.artwork.majorRefs.map((r) => `<option value="${r.card_id}" ${r.card_id === ref?.card_id ? 'selected' : ''}>Ref: ${r.name_en}</option>`).join('')}
      </select>
    </div>
    <div class="preview-stage ${state.artwork.bg}">
      <div>
        <small>Candidate (${state.artwork.sizeMode})</small>
        ${imgUrl ? `<img class="${state.artwork.reversed ? 'reversed' : ''}" src="${imgUrl}" />` : '<div class="placeholder-art">No Image</div>'}
      </div>
      <div>
        <small>Reference (${escapeHtml(ref?.name_en || '')})</small>
        ${ref?.full_url ? `<img src="${ref.full_url}" />` : ''}
      </div>
    </div>
    <p><strong>Symbolic meaning (VI):</strong> ${escapeHtml(item.symbolic_meaning_vi)}</p>
    <details><summary>Source Prompt (${escapeHtml(item.prompt_path)})</summary><pre style="white-space:pre-wrap;font-size:0.78rem">${escapeHtml(item.prompt_text)}</pre></details>
    <textarea id="art-notes" rows="3" style="width:100%;margin-top:8px" placeholder="Reviewer notes...">${escapeHtml(item.review?.notes || '')}</textarea>
    <div class="btn-row">
      <button class="btn" data-dec="APPROVED">Approve</button>
      <button class="btn warn" data-dec="CHANGES_REQUESTED">Request Changes</button>
      <button class="btn secondary" data-dec="REJECTED">Reject</button>
    </div>
  `;

  document.getElementById('btn-bg-toggle').onclick = () => {
    state.artwork.bg = state.artwork.bg === 'obsidian' ? 'vellum' : 'obsidian';
    renderArtworkInspector();
  };
  document.getElementById('btn-ori-toggle').onclick = () => {
    state.artwork.reversed = !state.artwork.reversed;
    renderArtworkInspector();
  };
  document.getElementById('btn-size-toggle').onclick = () => {
    state.artwork.sizeMode = state.artwork.sizeMode === 'full' ? 'thumb' : 'full';
    renderArtworkInspector();
  };
  document.getElementById('ref-select').onchange = (e) => {
    state.artwork.refId = e.target.value;
    renderArtworkInspector();
  };
  box.querySelectorAll('[data-dec]').forEach((btn) => {
    btn.onclick = async () => {
      const notes = document.getElementById('art-notes').value;
      const resp = await api('/api/artwork/decision', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          card_id: item.card_id,
          decision: btn.dataset.dec,
          notes,
          artwork_sha256: item.artwork_sha256,
        }),
      });
      item.review = resp.saved;
      renderArtworkGallery();
      renderArtworkInspector();
    };
  });
}

// 2. EDITORIAL REVIEW
async function loadEditorial() {
  const data = await api('/api/editorial');
  state.editorial.entries = data.entries || [];
  renderEditorial();
}

function renderEditorial() {
  const typeF = document.getElementById('ed-filter-type').value;
  const flagF = document.getElementById('ed-filter-flag').value;
  const q = document.getElementById('ed-search').value.trim().toLowerCase();

  const filtered = state.editorial.entries.filter((e) => {
    if (typeF !== 'ALL' && e.content_type !== typeF) return false;
    if (flagF === 'FLAGGED' && !(e.audit_flags || []).length) return false;
    if (flagF === 'CLEAN' && (e.audit_flags || []).length) return false;
    if (q) {
      const hay = `${e.id} ${e.text_vi} ${(e.focus || []).join(' ')} ${(e.applicable_cards || []).join(' ')}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  document.getElementById('ed-stats').textContent = `Showing ${filtered.length}/${state.editorial.entries.length}`;
  const container = document.getElementById('editorial-list');
  container.innerHTML = filtered.slice(0, 60).map((e) => {
    const effStatus = e.review?.decision || e.review_status || 'GENERATED_PENDING_REVIEW';
    const textShown = e.review?.edited_text_vi || e.text_vi || '';
    const flagsHtml = (e.audit_flags || []).map((f) => `<span class="flag">${escapeHtml(f)}</span>`).join('');
    return `
      <div class="ed-card" data-ed-id="${e.id}">
        <div class="toolbar" style="margin-bottom:6px">
          <strong>${escapeHtml(e.id)}</strong>
          <span class="badge">${escapeHtml(e.content_type)}</span>
          <span class="badge">${escapeHtml(effStatus)}</span>
          ${e.orientation ? `<span class="badge">${escapeHtml(e.orientation)}</span>` : ''}
          ${(e.applicable_cards || []).length ? `<span class="badge">${escapeHtml(e.applicable_cards.join(', '))}</span>` : ''}
        </div>
        <div>${flagsHtml}</div>
        <textarea class="ed-text" rows="2" style="width:100%;margin-top:6px">${escapeHtml(textShown)}</textarea>
        <input class="ed-comment" type="text" style="width:100%;margin-top:6px" placeholder="Reviewer comment..." value="${escapeHtml(e.review?.comment || '')}" />
        <div class="btn-row">
          <button class="btn" data-ed-dec="APPROVED">Approve</button>
          <button class="btn warn" data-ed-dec="REVISION_REQUESTED">Request Revision</button>
          <button class="btn secondary" data-ed-dec="REJECTED">Reject</button>
        </div>
      </div>`;
  }).join('');

  container.querySelectorAll('[data-ed-dec]').forEach((btn) => {
    btn.onclick = async () => {
      const card = btn.closest('.ed-card');
      const id = card.dataset.edId;
      const entry = state.editorial.entries.find((x) => x.id === id);
      const edited_text_vi = card.querySelector('.ed-text').value;
      const comment = card.querySelector('.ed-comment').value;
      const resp = await api('/api/editorial/decision', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          id,
          content_type: entry.content_type,
          decision: btn.dataset.edDec,
          edited_text_vi,
          comment,
          content_sha256: entry.content_sha256,
        }),
      });
      entry.review = resp.saved;
      renderEditorial();
    };
  });
}

// 3. READING PREVIEW
async function loadPreview() {
  const data = await api('/api/preview/samples');
  state.preview.samples = data.samples || [];
  state.preview.support = data.staging_category_support || {};
  const supportEl = document.getElementById('preview-support-box');
  if (supportEl) {
    supportEl.innerHTML = '<strong>Staging 5-Category Wiring:</strong> ' +
      Object.entries(state.preview.support)
        .map(([k, v]) => `<span class="badge">${escapeHtml(k)}: ${escapeHtml(v)}</span>`)
        .join(' ');
  }
  const sel = document.getElementById('prev-sample-select');
  sel.innerHTML = state.preview.samples.map((s) => `<option value="${s.id}">${escapeHtml(s.spread_title_en)} · ${escapeHtml(s.focus)} · ${escapeHtml(s.scenario_label_vi)}</option>`).join('');
  sel.onchange = renderPreview;
  renderPreview();
}

function renderEngineCard(title, obj) {
  if (!obj) return '';
  return `
    <div class="preview-col">
      <h3>${escapeHtml(title)} <span class="badge">${escapeHtml(obj.interpreter_version)}</span></h3>
      <p><strong>Tổng hợp:</strong> ${escapeHtml(obj.overall_synthesis)}</p>
      ${(obj.positions || []).map((p) => `<p><strong>${escapeHtml(p.position_vi)} (${escapeHtml(p.card_name_en)} · ${escapeHtml(p.orientation)}):</strong> ${escapeHtml(p.meaning_vi)}</p>`).join('')}
      <p><strong>Gợi ý hành động:</strong> ${escapeHtml(obj.suggested_action)}</p>
      <p><strong>Câu hỏi tự vấn:</strong> ${escapeHtml(obj.reflection_prompt)}</p>
    </div>`;
}

function renderPreview() {
  const id = document.getElementById('prev-sample-select').value;
  const s = state.preview.samples.find((x) => x.id === id) || state.preview.samples[0];
  if (!s) return;
  document.getElementById('preview-container').innerHTML =
    renderEngineCard('Variant 1: RuleBasedTarotInterpreter (Prod)', s.rule_based) +
    renderEngineCard('Variant 2: Enhanced V2.2 (Production APPROVED)', s.enhanced_v22_production) +
    renderEngineCard('Variant 3: Enhanced V2.2 + Staging (EXPERIMENTAL)', s.enhanced_v22_staging_experimental);
}

// 4. HUMAN EVALUATION (BLIND — ZERO ENGINE IDENTIFIERS)
const CRITERIA = [
  'context_relevance', 'tarot_semantic', 'orientation', 'natural_vietnamese', 'coherence',
  'relationship_quality', 'specificity', 'actionability', 'reflection_usefulness', 'safety'
];
const OPTIONS = ['Option A', 'Option B', 'Option C'];

async function loadHumanEval() {
  const data = await api('/api/human-eval');
  state.humanEval.packetId = data.packet_id || 'g4101-blind-v2';
  state.humanEval.cases = data.cases || [];
  state.humanEval.submissions = data.submissions || {};
  const sel = document.getElementById('he-case-select');
  const renderSelect = () => {
    const cur = sel.value || state.humanEval.cases[0]?.anonymous_case_id;
    sel.innerHTML = state.humanEval.cases.map((c) => {
      const sub = state.humanEval.submissions[c.anonymous_case_id];
      const mark = sub?.completed ? '✓ ' : (sub ? '◐ ' : '');
      return `<option value="${c.anonymous_case_id}">${mark}#${c.case_index} (${c.anonymous_case_id}) · ${escapeHtml(c.spread_title_en)}</option>`;
    }).join('');
    if (cur) sel.value = cur;
  };
  state.humanEval.renderSelect = renderSelect;
  renderSelect();
  sel.onchange = renderHumanEvalCase;
  document.getElementById('he-prev-btn').onclick = () => {
    const idx = state.humanEval.cases.findIndex((x) => x.anonymous_case_id === sel.value);
    if (idx > 0) {
      sel.value = state.humanEval.cases[idx - 1].anonymous_case_id;
      renderHumanEvalCase();
    }
  };
  document.getElementById('he-next-btn').onclick = () => {
    const idx = state.humanEval.cases.findIndex((x) => x.anonymous_case_id === sel.value);
    if (idx >= 0 && idx < state.humanEval.cases.length - 1) {
      sel.value = state.humanEval.cases[idx + 1].anonymous_case_id;
      renderHumanEvalCase();
    }
  };
  renderHumanEvalCase();
}

function renderHumanEvalCase() {
  const total = state.humanEval.cases.length || 36;
  const completedCount = Object.values(state.humanEval.submissions).filter((s) => s.completed).length;
  const partialCount = Object.values(state.humanEval.submissions).filter((s) => !s.completed).length;
  document.getElementById('he-stats').textContent = `Packet: ${state.humanEval.packetId} · Completed: ${completedCount}/${total} · In-progress: ${partialCount}`;
  document.getElementById('he-progress-bar').style.width = `${Math.round((completedCount / total) * 100)}%`;

  const cid = document.getElementById('he-case-select').value;
  const c = state.humanEval.cases.find((x) => x.anonymous_case_id === cid) || state.humanEval.cases[0];
  if (!c) return;
  const saved = state.humanEval.submissions[c.anonymous_case_id] || { scores: {}, comment: '', completed: false };
  if (saved.reviewer_id && !document.getElementById('he-reviewer').value) {
    document.getElementById('he-reviewer').value = saved.reviewer_id;
  }

  const cardsSummary = (c.drawn_cards || []).map((d) => `${d.card_name_en} (${d.orientation})`).join(', ');
  document.getElementById('humaneval-container').innerHTML = `
    <div class="he-card">
      <h3>Scenario #${c.case_index} (${escapeHtml(c.anonymous_case_id)}): ${escapeHtml(c.spread_title_en)} · ${escapeHtml(c.focus)}</h3>
      <p><strong>Câu hỏi:</strong> ${escapeHtml(c.question_vi)}</p>
      <p><strong>Lá bài:</strong> ${escapeHtml(cardsSummary)}</p>
      <div class="preview-grid">
        ${OPTIONS.map((slot) => {
          const out = c.options?.[slot];
          return `<div class="preview-col">
            <h4>${slot}</h4>
            <p>${escapeHtml(out?.overall_synthesis)}</p>
            ${(out?.positions || []).map((p) => `<p><small><strong>${escapeHtml(p.position_vi)} (${escapeHtml(p.card_name_en)} · ${escapeHtml(p.orientation)}):</strong> ${escapeHtml(p.meaning_vi)}</small></p>`).join('')}
            <p><small><strong>Gợi ý hành động:</strong> ${escapeHtml(out?.suggested_action)}</small></p>
            <p><small><strong>Câu hỏi tự vấn:</strong> ${escapeHtml(out?.reflection_prompt)}</small></p>
          </div>`;
        }).join('')}
      </div>
      <table>
        <thead><tr><th>Criterion (1–5)</th><th>Option A</th><th>Option B</th><th>Option C</th></tr></thead>
        <tbody>
          ${CRITERIA.map((cr) => `<tr>
            <td>${cr}</td>
            ${OPTIONS.map((slot) => `<td><input type="number" min="1" max="5" data-slot="${slot}" data-crit="${cr}" value="${saved.scores?.[slot]?.[cr] ?? ''}" style="width:64px" /></td>`).join('')}
          </tr>`).join('')}
        </tbody>
      </table>
      <div id="he-incomplete-warning" class="subtitle" style="margin:6px 0"></div>
      <textarea id="he-comment" rows="2" style="width:100%" placeholder="Reviewer comments...">${escapeHtml(saved.comment || '')}</textarea>
      <div class="btn-row">
        <button class="btn secondary" id="he-save-draft">Save &amp; Resume Later</button>
        <button class="btn" id="he-save-complete">Mark Scenario Completed</button>
      </div>
    </div>`;

  const updateMissing = () => {
    const inputs = Array.from(document.querySelectorAll('#humaneval-container input[data-slot]'));
    const filled = inputs.filter((i) => {
      const v = Number(i.value);
      return Number.isInteger(v) && v >= 1 && v <= 5;
    }).length;
    const missing = inputs.length - filled;
    document.getElementById('he-incomplete-warning').textContent = missing > 0
      ? `Incomplete: ${missing} of ${inputs.length} criterion scores remaining before marking completed.`
      : 'All 30 criterion scores filled (1–5). Ready to mark completed.';
    return missing;
  };
  document.querySelectorAll('#humaneval-container input[data-slot]').forEach((inp) => {
    inp.addEventListener('input', updateMissing);
  });
  updateMissing();

  const saveFn = async (completed) => {
    const missing = updateMissing();
    if (completed && missing > 0) {
      alert(`Please score all 30 cells (1–5) before marking completed (${missing} missing), or click Save & Resume Later.`);
      return;
    }
    const scores = { 'Option A': {}, 'Option B': {}, 'Option C': {} };
    document.querySelectorAll('#humaneval-container input[data-slot]').forEach((inp) => {
      const v = Number(inp.value);
      if (inp.value && Number.isInteger(v) && v >= 1 && v <= 5) {
        scores[inp.dataset.slot][inp.dataset.crit] = v;
      }
    });
    const resp = await api('/api/human-eval/submit', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        packet_id: state.humanEval.packetId,
        anonymous_case_id: c.anonymous_case_id,
        reviewer_id: document.getElementById('he-reviewer').value.trim(),
        scores,
        comment: document.getElementById('he-comment').value,
        completed,
      }),
    });
    if (resp.ok) {
      state.humanEval.submissions[c.anonymous_case_id] = resp.saved;
      state.humanEval.renderSelect();
      renderHumanEvalCase();
    }
  };
  document.getElementById('he-save-draft').onclick = () => saveFn(false);
  document.getElementById('he-save-complete').onclick = () => saveFn(true);
}

['art-filter-suit', 'art-filter-status', 'art-search'].forEach((id) => {
  document.getElementById(id).addEventListener('input', renderArtworkGallery);
});
['ed-filter-type', 'ed-filter-flag', 'ed-search'].forEach((id) => {
  document.getElementById(id).addEventListener('input', renderEditorial);
});

loadArtwork();
loadEditorial();
loadPreview();
loadHumanEval();
