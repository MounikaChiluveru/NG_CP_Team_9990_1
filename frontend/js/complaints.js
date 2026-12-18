document.addEventListener('DOMContentLoaded', async () => {
  if (!requireAuth()) return;
  await initLayout('complaints');

  const params = new URLSearchParams(window.location.search);
  if (params.get('type')) {
    document.getElementById('cmp-type').value = params.get('type').toUpperCase();
  }
  if (params.get('id')) {
    document.getElementById('cmp-exchange-id').value = params.get('id');
  }
  if (params.get('cat')) {
    const catEl = document.getElementById('cmp-category');
    const wanted = params.get('cat').toUpperCase();
    if (Array.from(catEl.options).some(o => o.value === wanted)) {
      catEl.value = wanted;
    }
  }

  const fileInput = document.getElementById('cmp-evidence');
  const preview = document.getElementById('cmp-preview');
  fileInput.addEventListener('change', () => {
    const file = fileInput.files[0];
    if (!file) {
      preview.classList.add('d-none');
      return;
    }
    const err = validateImageFile(file, 5);
    if (err) {
      showToast(err, 'danger');
      fileInput.value = '';
      preview.classList.add('d-none');
      return;
    }
    preview.src = URL.createObjectURL(file);
    preview.classList.remove('d-none');
  });

  document.getElementById('complaint-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('cmp-submit-btn');
    setButtonLoading(btn, true, 'Submitting...');
    try {
      const payload = {
        exchangeType: document.getElementById('cmp-type').value,
        exchangeId: Number(document.getElementById('cmp-exchange-id').value),
        category: document.getElementById('cmp-category').value,
        description: document.getElementById('cmp-desc').value
      };
      const file = fileInput.files[0];
      if (file) {
        const fd = new FormData();
        fd.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
        fd.append('evidence', file);
        await apiFetch('/complaints', { method: 'POST', body: fd });
      } else {
        await apiFetch('/complaints', { method: 'POST', body: JSON.stringify(payload) });
      }
      e.target.reset();
      preview.classList.add('d-none');
      showToast('Complaint submitted! You can track its status below.');
      await loadMyComplaints();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  await loadMyComplaints();
});

async function loadMyComplaints() {
  const box = document.getElementById('cmp-list');
  try {
    const list = await apiFetch('/complaints/mine');
    if (!list.length) {
      box.innerHTML = '<div class="kl-empty-state">You have not filed any complaints.</div>';
      return;
    }
    box.innerHTML = list.map(c => `
      <div class="border rounded-3 p-3 mb-3 small bg-cream-soft">
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-2">
          <div>
            <span class="badge bg-dark">${escapeHtml(c.trackingId)}</span>
            <strong class="ms-2">${escapeHtml(c.exchangeType)} #${c.exchangeId}</strong>
            <span class="text-muted ms-1">(${escapeHtml(c.category.replaceAll('_', ' '))})</span>
          </div>
          <span class="badge-status status-${c.status === 'RESOLVED' ? 'COMPLETED' : c.status === 'REJECTED' ? 'REJECTED' : 'PENDING'}">${c.status}</span>
        </div>
        <p class="mb-2">${escapeHtml(c.description)}</p>
        ${c.evidenceUrl ? `<div class="mb-2"><a href="${escapeHtml(resolveMediaUrl(c.evidenceUrl))}" target="_blank" class="btn btn-sm btn-light border"><i class="bi bi-image me-1"></i>View Evidence Photo</a></div>` : ''}
        <div class="text-muted">Submitted: ${formatDateTime(c.createdAt)} ${c.againstUserName ? `&bull; Against: ${escapeHtml(c.againstUserName)}` : ''}</div>
        ${c.adminNote ? `<div class="alert alert-info py-2 px-3 mt-2 mb-0"><strong>Admin Note:</strong> ${escapeHtml(c.adminNote)}</div>` : ''}
        ${c.statusHistory ? `<div class="mt-2 p-2 rounded-2 bg-white border text-muted" style="font-size:0.78rem;white-space:pre-line;"><strong>Audit Timeline:</strong>\n${escapeHtml(c.statusHistory)}</div>` : ''}
      </div>
    `).join('');
  } catch (err) {
    box.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}
