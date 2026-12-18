let resTab = 'browse';
let cachedResources = [];
let pendingResourceFiles = [];

document.addEventListener('DOMContentLoaded', async () => {
  await initLayout('resources');
  await loadResourceCategories();

  const urlParams = new URLSearchParams(window.location.search);
  if (urlParams.get('q')) {
    document.getElementById('res-filter-kw').value = urlParams.get('q');
  }
  if (typeof initVoiceSearch === 'function') {
    initVoiceSearch({
      inputId: 'res-filter-kw',
      buttonId: 'res-voice-btn',
      statusId: 'res-voice-status'
    });
  }
  await loadResourceTab();

  document.getElementById('res-filter-kw').addEventListener('keydown', e => {
    if (e.key === 'Enter') loadResourceTab();
  });

  const dateInput = document.getElementById('borrow-return-date');
  if (dateInput) {
    dateInput.min = new Date().toISOString().split('T')[0];
  }

  document.querySelectorAll('#resTabs .nav-link').forEach(btn => {
    btn.addEventListener('click', () => {
      if (btn.dataset.tab !== 'browse' && !requireAuth()) return;
      document.querySelectorAll('#resTabs .nav-link').forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      resTab = btn.dataset.tab;
      document.getElementById('res-filter-bar').classList.toggle('d-none', resTab !== 'browse');
      loadResourceTab();
    });
  });

  document.getElementById('btn-search-res').addEventListener('click', loadResourceTab);
  document.getElementById('btn-open-new-res').addEventListener('click', () => {
    if (!requireAuth()) return;
    resetResourceModal();
    new bootstrap.Modal(document.getElementById('newResModal')).show();
  });

  const filesInput = document.getElementById('res-images');
  filesInput.addEventListener('change', () => {
    const chosen = Array.from(filesInput.files || []);
    for (const file of chosen) {
      const err = validateImageFile(file, 5);
      if (err) {
        showToast(err, 'danger');
        continue;
      }
      if (pendingResourceFiles.length >= 5) {
        showToast('Maximum 5 photos allowed per resource.', 'warning');
        break;
      }
      pendingResourceFiles.push(file);
    }
    filesInput.value = '';
    renderPendingResourcePreviews();
  });

  document.getElementById('create-res-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('res-submit-btn');
    const editId = document.getElementById('res-edit-id').value;
    setButtonLoading(btn, true, editId ? 'Saving...' : 'Publishing...');
    try {
      const payload = {
        title: document.getElementById('res-title').value,
        category: document.getElementById('res-category').value,
        itemCondition: document.getElementById('res-condition').value,
        borrowingDurationDays: Number(document.getElementById('res-duration').value) || 7,
        specialInstructions: document.getElementById('res-instructions').value,
        location: document.getElementById('res-location').value,
        description: document.getElementById('res-desc').value
      };

      const url = editId ? `/resources/${editId}` : '/resources';
      const method = editId ? 'PUT' : 'POST';

      if (pendingResourceFiles.length > 0) {
        const fd = new FormData();
        fd.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }));
        pendingResourceFiles.forEach(f => fd.append('images', f));
        await apiFetch(url, { method, body: fd });
      } else {
        await apiFetch(url, { method, body: JSON.stringify(payload) });
      }

      bootstrap.Modal.getInstance(document.getElementById('newResModal')).hide();
      resetResourceModal();
      showToast(editId ? 'Resource updated!' : 'Resource listed for community sharing!');
      await loadResourceTab();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });

  document.getElementById('borrow-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = e.target.querySelector('button[type="submit"]');
    const resId = document.getElementById('borrow-res-id').value;
    setButtonLoading(btn, true, 'Sending...');
    try {
      await apiFetch(`/resources/${resId}/borrow`, {
        method: 'POST',
        body: JSON.stringify({
          expectedReturnDate: document.getElementById('borrow-return-date').value,
          message: document.getElementById('borrow-msg').value
        })
      });
      bootstrap.Modal.getInstance(document.getElementById('borrowModal')).hide();
      e.target.reset();
      showToast('Borrowing request submitted!');
      await initLayout('resources');
      await loadResourceTab();
    } catch (err) {
      showToast(err.message, 'danger');
    } finally {
      setButtonLoading(btn, false);
    }
  });
});

function resetResourceModal() {
  document.getElementById('create-res-form').reset();
  document.getElementById('res-edit-id').value = '';
  document.getElementById('res-duration').value = '7';
  document.getElementById('res-modal-title').innerHTML = '<i class="bi bi-box-seam text-sage me-2"></i>List a Resource to Lend';
  document.getElementById('res-submit-btn').textContent = 'Publish Item';
  document.getElementById('res-existing-images').innerHTML = '';
  pendingResourceFiles = [];
  renderPendingResourcePreviews();
}

function renderPendingResourcePreviews() {
  const box = document.getElementById('res-preview-images');
  box.innerHTML = pendingResourceFiles.map((f, idx) => {
    const src = URL.createObjectURL(f);
    return `
      <div class="position-relative border rounded-2 overflow-hidden" style="width:76px;height:76px;">
        <img src="${src}" class="w-100 h-100" style="object-fit:cover;" alt="Preview">
        <button type="button" class="btn btn-sm btn-danger position-absolute top-0 end-0 py-0 px-1" onclick="removePendingResImage(${idx})" title="Remove">&times;</button>
      </div>
    `;
  }).join('');
}

function removePendingResImage(idx) {
  pendingResourceFiles.splice(idx, 1);
  renderPendingResourcePreviews();
}

async function loadResourceCategories() {
  try {
    const cats = await apiFetch('/categories?moduleType=RESOURCE');
    const filterSel = document.getElementById('res-filter-cat');
    const formSel = document.getElementById('res-category');
    cats.forEach(c => {
      filterSel.insertAdjacentHTML('beforeend', `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`);
      formSel.insertAdjacentHTML('beforeend', `<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`);
    });
  } catch {}
}

async function loadResourceTab() {
  const area = document.getElementById('res-content-area');
  const me = AuthStorage.getUser();
  area.innerHTML = '<div class="col-12 text-center py-4 text-muted">Loading...</div>';

  try {
    if (resTab === 'browse') {
      const q = new URLSearchParams({
        keyword: document.getElementById('res-filter-kw').value.trim(),
        category: document.getElementById('res-filter-cat').value,
        availableOnly: document.getElementById('res-filter-avail').checked ? 'true' : ''
      });
      const list = await apiFetch(`/resources?${q.toString()}`);
      cachedResources = list;
      renderResourceGrid(list, area, me, false);
    } else if (resTab === 'mylistings') {
      const list = await apiFetch('/resources/mine');
      cachedResources = list;
      renderResourceGrid(list, area, me, true);
    } else if (resTab === 'borrowed') {
      const list = await apiFetch('/resources/borrowings/mine');
      renderBorrowCards(list, area, 'BORROWER');
    } else if (resTab === 'incoming') {
      const list = await apiFetch('/resources/borrowings/incoming');
      renderBorrowCards(list, area, 'OWNER');
    }
  } catch (err) {
    area.innerHTML = `<div class="col-12"><div class="alert alert-danger">${escapeHtml(err.message)}</div></div>`;
  }
}

function renderResourceGrid(list, area, me, isMine) {
  if (!list.length) {
    area.innerHTML = '<div class="col-12"><div class="kl-empty-state">No resources found matching your filters.</div></div>';
    return;
  }

  area.innerHTML = list.map(r => {
    const own = me && me.id === r.ownerId;
    const statusLabel = r.resourceStatus || (r.available ? 'AVAILABLE' : 'BORROWED');
    const photoCount = (r.images && r.images.length) ? r.images.length : (r.imageUrl ? 1 : 0);
    const cover = (r.images && r.images.length) ? r.images[0].imageUrl : r.imageUrl;

    const imgHtml = cover
      ? `<div class="position-relative" style="cursor:pointer" onclick="openResourceDetail(${r.id})">
           <img src="${escapeHtml(resolveMediaUrl(cover))}" class="kl-resource-img" alt="${escapeHtml(r.title)}">
           ${photoCount > 1 ? `<span class="badge bg-dark bg-opacity-75 position-absolute bottom-0 end-0 m-2"><i class="bi bi-images me-1"></i>${photoCount}</span>` : ''}
         </div>`
      : `<div class="kl-resource-placeholder" style="cursor:pointer" onclick="openResourceDetail(${r.id})"><img src="./assets/images/illus-resource-tools.svg" alt="Community tool illustration"></div>`;

    return `
      <div class="col-md-6 col-lg-4">
        <div class="kl-card kl-card-hover h-100 d-flex flex-column overflow-hidden">
          ${imgHtml}
          <div class="p-3 d-flex flex-column flex-grow-1">
            <div class="d-flex justify-content-between align-items-center mb-2">
              <span class="badge bg-sage-soft text-forest">${escapeHtml(r.category)}</span>
              <span class="badge-status status-${statusLabel}">${statusLabel}</span>
            </div>
            <h5 class="fw-bold mb-1">${escapeHtml(r.title)}</h5>
            <p class="small text-muted-kl flex-grow-1 mb-2">${escapeHtml(r.description)}</p>
            <div class="small text-muted-kl mb-3">
              <div><i class="bi bi-tag me-1"></i>Condition: <strong>${escapeHtml(r.itemCondition)}</strong> &bull; Max ${r.borrowingDurationDays || 7}d</div>
              <div class="d-flex align-items-center gap-2 mt-1">
                ${renderAvatar(r.ownerName, r.ownerAvatarUrl, 26)}
                <span><a href="#" class="fw-semibold text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${r.ownerId})">${escapeHtml(r.ownerName)}</a> &bull; <i class="bi bi-geo-alt me-1"></i>${escapeHtml(r.location)}</span>
              </div>
            </div>
            <div class="d-flex flex-wrap justify-content-between align-items-center pt-2 border-top gap-2">
              <button class="btn btn-sm btn-outline-sage" onclick="openResourceDetail(${r.id})">Details</button>
              ${!own ? (r.available ? `
                <button class="btn btn-sm btn-sage" onclick="openBorrowModal(${r.id})">Borrow (-5)</button>
              ` : `<span class="small text-muted">${statusLabel}</span>`) : `
                <button class="btn btn-sm btn-outline-teal" onclick="openEditResourceModal(${r.id})">Edit</button>
                <button class="btn btn-sm btn-outline-secondary" onclick="toggleResAvail(${r.id})">${r.available ? 'Unavailable' : 'Available'}</button>
                ${r.active ? `<button class="btn btn-sm btn-outline-danger" onclick="removeRes(${r.id})">Remove</button>` : ''}
              `}
              ${me ? `<button class="btn btn-sm btn-light border" onclick="toggleBookmark('RESOURCE', ${r.id}, this)" title="Save listing"><i class="bi bi-bookmark"></i></button>` : ''}
              ${me && !own ? `<button class="btn btn-sm btn-link text-danger text-decoration-none ms-auto" onclick="openReportModal('RESOURCE', ${r.id}, ${r.ownerId})"><i class="bi bi-flag"></i></button>` : ''}
            </div>
          </div>
        </div>
      </div>
    `;
  }).join('');
}

async function openResourceDetail(resId) {
  const modal = new bootstrap.Modal(document.getElementById('resDetailModal'));
  const body = document.getElementById('rd-body');
  body.innerHTML = '<div class="text-center py-4 text-muted">Loading resource...</div>';
  modal.show();
  try {
    const r = await apiFetch(`/resources/${resId}`);
    const me = AuthStorage.getUser();
    const own = me && me.id === r.ownerId;
    const statusLabel = r.resourceStatus || (r.available ? 'AVAILABLE' : 'BORROWED');
    document.getElementById('rd-title').textContent = r.title;

    const gallery = (r.images && r.images.length)
      ? `<div class="row g-2 mb-3">${r.images.map(img => `
          <div class="col-6 col-md-4"><a href="${escapeHtml(resolveMediaUrl(img.imageUrl))}" target="_blank"><img src="${escapeHtml(resolveMediaUrl(img.imageUrl))}" class="img-fluid rounded-3 border" style="height:140px;width:100%;object-fit:cover;" alt="Resource photo"></a></div>
        `).join('')}</div>`
      : '<div class="alert alert-light border small mb-3">No photos uploaded for this item.</div>';

    body.innerHTML = `
      ${gallery}
      <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 p-3 rounded-3 bg-cream-soft mb-3">
        <div class="d-flex align-items-center gap-2">
          ${renderAvatar(r.ownerName, r.ownerAvatarUrl, 44)}
          <div>
            <a href="#" class="fw-bold text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${r.ownerId})">${escapeHtml(r.ownerName)}</a>
            <div class="small text-muted-kl">&#9733; ${r.ownerRating.toFixed(1)} &bull; <i class="bi bi-geo-alt me-1"></i>${escapeHtml(r.location)}</div>
          </div>
        </div>
        <div class="d-flex gap-2">
          ${!own ? `<button class="btn btn-sm btn-outline-sage" onclick="openChatWith(${r.ownerId}, 'RESOURCE', ${r.id})"><i class="bi bi-chat-dots me-1"></i>Message Owner</button>` : ''}
          ${!own && r.available ? `<button class="btn btn-sm btn-sage" onclick="bootstrap.Modal.getInstance(document.getElementById('resDetailModal')).hide();openBorrowModal(${r.id})">Request to Borrow (-5)</button>` : ''}
        </div>
      </div>
      <div class="d-flex flex-wrap gap-2 mb-3">
        <span class="badge bg-sage-soft text-forest">${escapeHtml(r.category)}</span>
        <span class="badge-status status-${statusLabel}">${statusLabel}</span>
        <span class="badge bg-light text-dark border">Condition: ${escapeHtml(r.itemCondition)}</span>
        <span class="badge bg-light text-dark border">Max Duration: ${r.borrowingDurationDays || 7} days</span>
      </div>
      <p class="small text-muted-kl">${escapeHtml(r.description)}</p>
      ${r.specialInstructions ? `<div class="alert alert-warning small py-2 mb-0"><strong>Special Instructions:</strong> ${escapeHtml(r.specialInstructions)}</div>` : ''}
    `;
  } catch (err) {
    body.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}

function openEditResourceModal(resId) {
  const r = cachedResources.find(x => x.id === resId);
  if (!r) return;
  resetResourceModal();
  document.getElementById('res-edit-id').value = r.id;
  document.getElementById('res-modal-title').innerHTML = '<i class="bi bi-pencil-square text-sage me-2"></i>Edit Resource &amp; Photos';
  document.getElementById('res-submit-btn').textContent = 'Save Changes';
  document.getElementById('res-title').value = r.title || '';
  document.getElementById('res-category').value = r.category || '';
  document.getElementById('res-condition').value = r.itemCondition || 'GOOD';
  document.getElementById('res-duration').value = r.borrowingDurationDays || 7;
  document.getElementById('res-instructions').value = r.specialInstructions || '';
  document.getElementById('res-location').value = r.location || '';
  document.getElementById('res-desc').value = r.description || '';

  const existingBox = document.getElementById('res-existing-images');
  if (r.images && r.images.length) {
    existingBox.innerHTML = r.images.filter(i => i.id).map(img => `
      <div class="position-relative border rounded-2 overflow-hidden" style="width:76px;height:76px;" id="ex-img-${img.id}">
        <img src="${escapeHtml(resolveMediaUrl(img.imageUrl))}" class="w-100 h-100" style="object-fit:cover;" alt="Saved photo">
        <button type="button" class="btn btn-sm btn-danger position-absolute top-0 end-0 py-0 px-1" onclick="deleteSavedResImage(${r.id}, ${img.id})" title="Delete">&times;</button>
      </div>
    `).join('');
  }
  new bootstrap.Modal(document.getElementById('newResModal')).show();
}

async function deleteSavedResImage(resId, imageId) {
  try {
    await apiFetch(`/resources/${resId}/images/${imageId}`, { method: 'DELETE' });
    const el = document.getElementById(`ex-img-${imageId}`);
    if (el) el.remove();
    showToast('Photo removed.');
    loadResourceTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

function renderBorrowCards(list, area, viewerRole) {
  if (!list.length) {
    area.innerHTML = '<div class="col-12"><div class="kl-empty-state">No borrowing records yet.</div></div>';
    return;
  }

  area.innerHTML = list.map(b => {
    let actions = '';
    if (viewerRole === 'OWNER') {
      if (b.status === 'PENDING') {
        actions += `<button class="btn btn-sm btn-sage" onclick="borrowAction(${b.id}, 'approve')">Approve &amp; Confirm Handover</button>`;
        actions += `<button class="btn btn-sm btn-outline-danger" onclick="borrowAction(${b.id}, 'reject')">Decline</button>`;
      }
      if (b.status === 'BORROWED' || b.status === 'RETURN_PENDING') {
        actions += `<button class="btn btn-sm btn-sage" onclick="borrowAction(${b.id}, 'confirm-return')">Confirm Safe Return (+${b.creditReward} Credits)</button>`;
      }
    } else {
      if (b.status === 'BORROWED' && !b.borrowerHandoverConfirmed) {
        actions += `<button class="btn btn-sm btn-outline-sage" onclick="borrowAction(${b.id}, 'confirm-handover')"><i class="bi bi-bag-check me-1"></i>Confirm Pickup Handover</button>`;
      }
      if (b.status === 'BORROWED') {
        actions += `<button class="btn btn-sm btn-teal" onclick="borrowAction(${b.id}, 'mark-returned')">Mark Item Returned</button>`;
      }
    }
    if (b.status === 'APPROVED' || b.status === 'BORROWED' || b.status === 'RETURN_PENDING' || b.status === 'RETURNED') {
      const chatPartner = viewerRole === 'OWNER' ? b.borrowerId : b.ownerId;
      const partnerName = viewerRole === 'OWNER' ? b.borrowerName : b.ownerName;
      const partnerAvatar = viewerRole === 'OWNER' ? b.borrowerAvatarUrl : b.ownerAvatarUrl;
      const cmpCat = b.overdue ? 'MISSING_OR_UNRETURNED_RESOURCE' : 'DAMAGED_RESOURCE';
      const cmpLabel = b.overdue ? 'Report Non-Return' : 'Report Issue / Damage';
      actions += `<button class="btn btn-sm btn-outline-sage" onclick="openChatWith(${chatPartner}, 'RESOURCE', ${b.resourceId})"><i class="bi bi-chat-dots me-1"></i>Chat with Participant</button>`;
      actions += `<button class="btn btn-sm btn-outline-teal" onclick="startAudioCall('RESOURCE', ${b.id}, '${escapeHtml(partnerName)}', '${escapeHtml(partnerAvatar || '')}')"><i class="bi bi-telephone me-1"></i>Audio Call</button>`;
      actions += `<a class="btn btn-sm btn-outline-danger" href="./complaints.html?type=RESOURCE&id=${b.id}&cat=${cmpCat}"><i class="bi bi-exclamation-triangle me-1"></i>${cmpLabel}</a>`;
    }
    if (b.status === 'RETURNED') {
      const partner = viewerRole === 'OWNER' ? b.borrowerName : b.ownerName;
      actions += `<button class="btn btn-sm btn-outline-sage" onclick="openReviewModal('RESOURCE', ${b.id}, '${escapeHtml(partner)}')"><i class="bi bi-star me-1"></i>Leave Review</button>`;
    }

    const handoverHtml = (b.status === 'BORROWED' || b.status === 'RETURN_PENDING' || b.status === 'RETURNED')
      ? `<div class="mt-1 small">
           <span class="badge bg-light text-dark border me-1">Pre-Lend: ${escapeHtml(b.preLendCondition || 'GOOD')}</span>
           <span class="badge ${b.borrowerHandoverConfirmed ? 'bg-sage-soft text-forest' : 'bg-warning-subtle text-dark'}">Handover: Owner &#10003; &bull; Borrower ${b.borrowerHandoverConfirmed ? '&#10003;' : 'Pending'}</span>
           <span class="badge ${b.ownerConfirmedReturn ? 'bg-sage-soft text-forest' : 'bg-light text-dark border'} ms-1">Return: Borrower ${b.borrowerReturned ? '&#10003;' : 'Pending'} &bull; Owner ${b.ownerConfirmedReturn ? '&#10003;' : 'Pending'}</span>
         </div>`
      : '';

    return `
      <div class="col-md-6">
        <div class="kl-card p-4 h-100">
          <div class="d-flex justify-content-between align-items-start mb-2">
            <div>
              <span class="badge bg-sage-soft text-forest mb-1">${escapeHtml(b.resourceCategory)}</span>
              <h5 class="fw-bold mb-0">${escapeHtml(b.resourceTitle)}</h5>
            </div>
            <div class="d-flex gap-1">
              ${b.overdue ? '<span class="badge-status status-OVERDUE">OVERDUE</span>' : ''}
              <span class="badge-status status-${b.status}">${b.status}</span>
            </div>
          </div>
          <div class="small text-muted-kl my-2">
            <div class="d-flex align-items-center gap-2 mb-1">
              ${renderAvatar(b.ownerName, b.ownerAvatarUrl, 24)}
              <span><strong>Owner:</strong> <a href="#" class="text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${b.ownerId})">${escapeHtml(b.ownerName)}</a></span>
              <span>&bull;</span>
              ${renderAvatar(b.borrowerName, b.borrowerAvatarUrl, 24)}
              <span><strong>Borrower:</strong> <a href="#" class="text-forest text-decoration-none" onclick="event.preventDefault();openUserProfileModal(${b.borrowerId})">${escapeHtml(b.borrowerName)}</a></span>
            </div>
            <div><i class="bi bi-calendar-check me-1"></i><strong>Expected Return:</strong> ${escapeHtml(b.expectedReturnDate)}</div>
            ${handoverHtml}
            ${b.handoverConditionNote ? `<div class="mt-1 text-muted"><i class="bi bi-clipboard-check me-1"></i>${escapeHtml(b.handoverConditionNote)}</div>` : ''}
            <div class="mt-1">${escapeHtml(b.message)}</div>
          </div>
          <div class="d-flex flex-wrap gap-2 pt-2 border-top">
            ${actions || `<span class="small text-muted">Status: ${b.status}</span>`}
          </div>
        </div>
      </div>
    `;
  }).join('');
}

function openBorrowModal(resId) {
  if (!requireAuth()) return;
  document.getElementById('borrow-res-id').value = resId;
  new bootstrap.Modal(document.getElementById('borrowModal')).show();
}

async function toggleResAvail(id) {
  try {
    await apiFetch(`/resources/${id}/toggle-availability`, { method: 'PATCH' });
    showToast('Availability updated!');
    loadResourceTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function removeRes(id) {
  try {
    await apiFetch(`/resources/${id}`, { method: 'DELETE' });
    showToast('Resource removed.');
    loadResourceTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}

async function borrowAction(borrowId, action) {
  try {
    await apiFetch(`/resources/borrowings/${borrowId}/${action}`, { method: 'POST' });
    showToast('Borrowing status updated!');
    await initLayout('resources');
    await loadResourceTab();
  } catch (err) {
    showToast(err.message, 'danger');
  }
}
