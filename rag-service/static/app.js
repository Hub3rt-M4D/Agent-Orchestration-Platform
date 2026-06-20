// RAG Service UI — vanilla JS, no build step.
// Talks to /v1/* on the same origin so no CORS config is needed.

const API = "/v1";
const POLL_INTERVAL_MS = 2000;

// ── DOM refs ─────────────────────────────────────────────────────────
const $ = (id) => document.getElementById(id);
const els = {
  apiStatus: $("api-status"),
  apiStatusText: $("api-status").querySelector(".status-text"),
  refreshDocs: $("refresh-docs"),
  uploadForm: $("upload-form"),
  fileInput: $("file-input"),
  fileName: $("file-name"),
  uploadBtn: $("upload-btn"),
  uploadError: $("upload-error"),
  docList: $("doc-list"),
  askForm: $("ask-form"),
  queryInput: $("query-input"),
  threshold: $("threshold"),
  topK: $("top-k"),
  askBtn: $("ask-btn"),
  askError: $("ask-error"),
  askLoading: $("ask-loading"),
  answer: $("answer-container"),
  answerText: $("answer-text"),
  answerTokens: $("answer-tokens"),
  answerCitations: $("answer-citations"),
  citationList: $("citation-list"),
};

// In-memory tracking of which docs are still being polled, so we don't
// stack up duplicate timers on refresh.
const polling = new Set();

// ── Health check ─────────────────────────────────────────────────────

async function checkHealth() {
  try {
    const r = await fetch("/health");
    if (r.ok) {
      els.apiStatus.dataset.state = "up";
      els.apiStatusText.textContent = "Service up";
      return;
    }
  } catch (_) {
    // fall through
  }
  els.apiStatus.dataset.state = "down";
  els.apiStatusText.textContent = "Service unreachable";
}

// ── Documents ────────────────────────────────────────────────────────

async function listDocs() {
  const r = await fetch(`${API}/documents?limit=100`);
  if (!r.ok) throw new Error(`list failed: ${r.status}`);
  return r.json();
}

async function uploadDoc(file) {
  const fd = new FormData();
  fd.append("file", file);
  const r = await fetch(`${API}/documents`, { method: "POST", body: fd });
  if (!r.ok) {
    const detail = await safeReadError(r);
    throw new Error(detail);
  }
  return r.json();
}

async function deleteDoc(id) {
  const r = await fetch(`${API}/documents/${id}`, { method: "DELETE" });
  if (!r.ok && r.status !== 204) {
    throw new Error(`delete failed: ${r.status}`);
  }
}

async function getStatus(id) {
  const r = await fetch(`${API}/documents/${id}`);
  if (!r.ok) throw new Error(`status failed: ${r.status}`);
  return r.json();
}

async function renderDocs() {
  let docs;
  try {
    docs = await listDocs();
  } catch (e) {
    els.uploadError.textContent = e.message;
    els.uploadError.classList.remove("hidden");
    return;
  }

  if (!docs.length) {
    els.docList.innerHTML = '<li class="empty">No documents indexed yet.</li>';
    return;
  }

  els.docList.innerHTML = "";
  for (const d of docs) {
    const li = document.createElement("li");
    li.className = "doc-item";
    li.dataset.id = d.id;
    li.innerHTML = `
      <div>
        <div class="doc-name" title="${escapeHtml(d.filename)}">${escapeHtml(d.filename)}</div>
        <div class="doc-meta">${formatBytes(d.size_bytes)} · ${formatDate(d.uploaded_at)}</div>
      </div>
      <span class="doc-status" data-status="${d.status}">${d.status}</span>
      <button class="doc-delete" title="Delete" aria-label="Delete">×</button>
    `;
    li.querySelector(".doc-delete").addEventListener("click", async () => {
      if (!confirm(`Delete "${d.filename}"?`)) return;
      await deleteDoc(d.id);
      renderDocs();
    });
    els.docList.appendChild(li);

    // If still working, start polling.
    if ((d.status === "queued" || d.status === "processing") && !polling.has(d.id)) {
      pollUntilDone(d.id);
    }
  }
}

async function pollUntilDone(id) {
  polling.add(id);
  try {
    while (true) {
      await sleep(POLL_INTERVAL_MS);
      const s = await getStatus(id);
      if (s.status === "ready" || s.status === "failed") {
        renderDocs();
        return;
      }
    }
  } finally {
    polling.delete(id);
  }
}

// ── Ask ──────────────────────────────────────────────────────────────

async function ask(query, threshold, topK) {
  const r = await fetch(`${API}/ask`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      query,
      similarity_threshold: threshold,
      top_k: topK,
    }),
  });
  if (!r.ok) {
    const detail = await safeReadError(r);
    throw new Error(detail);
  }
  return r.json();
}

function renderAnswer(resp) {
  els.answerText.textContent = resp.answer || "(empty)";
  els.answerTokens.textContent = `${resp.token_usage.total_tokens} tokens`;
  els.answerCitations.textContent = `${resp.cited_chunks.length} chunk(s) cited`;

  els.citationList.innerHTML = "";
  resp.cited_chunks.forEach((c, i) => {
    const li = document.createElement("li");
    li.innerHTML = `
      <div>${escapeHtml(c.content)}</div>
      <span class="citation-score">score ${c.score.toFixed(3)} · chunk ${c.chunk_index}</span>
    `;
    els.citationList.appendChild(li);
  });

  els.answer.classList.remove("hidden");
}

// ── Helpers ──────────────────────────────────────────────────────────

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function escapeHtml(str) {
  return String(str).replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c])
  );
}

function formatBytes(n) {
  if (n == null) return "—";
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`;
  return `${(n / 1024 / 1024).toFixed(1)} MB`;
}

function formatDate(iso) {
  if (!iso) return "—";
  const d = new Date(iso);
  return d.toLocaleString();
}

async function safeReadError(r) {
  try {
    const body = await r.json();
    return body.message || body.detail || `HTTP ${r.status}`;
  } catch (_) {
    return `HTTP ${r.status}`;
  }
}

function showError(el, msg) {
  el.textContent = msg;
  el.classList.remove("hidden");
  setTimeout(() => el.classList.add("hidden"), 6000);
}

// ── Wire up ──────────────────────────────────────────────────────────

els.fileInput.addEventListener("change", () => {
  const file = els.fileInput.files[0];
  if (file) {
    els.fileName.textContent = file.name;
    els.fileInput.parentElement.classList.add("has-file");
  } else {
    els.fileName.textContent = "Choose a PDF or text file…";
    els.fileInput.parentElement.classList.remove("has-file");
  }
});

els.uploadForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  els.uploadError.classList.add("hidden");
  const file = els.fileInput.files[0];
  if (!file) return;

  els.uploadBtn.disabled = true;
  els.uploadBtn.textContent = "Uploading…";
  try {
    await uploadDoc(file);
    els.fileInput.value = "";
    els.fileName.textContent = "Choose a PDF or text file…";
    els.fileInput.parentElement.classList.remove("has-file");
    await renderDocs();
  } catch (e) {
    showError(els.uploadError, e.message);
  } finally {
    els.uploadBtn.disabled = false;
    els.uploadBtn.textContent = "Upload";
  }
});

els.refreshDocs.addEventListener("click", () => renderDocs());

els.askForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  els.askError.classList.add("hidden");
  els.answer.classList.add("hidden");

  const query = els.queryInput.value.trim();
  if (!query) return;

  const threshold = parseFloat(els.threshold.value);
  const topK = parseInt(els.topK.value, 10);

  els.askBtn.disabled = true;
  els.askLoading.classList.remove("hidden");

  try {
    const resp = await ask(query, threshold, topK);
    renderAnswer(resp);
  } catch (e) {
    showError(els.askError, e.message);
  } finally {
    els.askBtn.disabled = false;
    els.askLoading.classList.add("hidden");
  }
});

// Cmd/Ctrl + Enter submits the ask form
els.queryInput.addEventListener("keydown", (e) => {
  if ((e.metaKey || e.ctrlKey) && e.key === "Enter") {
    e.preventDefault();
    els.askForm.requestSubmit();
  }
});

// ── Boot ─────────────────────────────────────────────────────────────

checkHealth();
renderDocs();
setInterval(checkHealth, 30000);
